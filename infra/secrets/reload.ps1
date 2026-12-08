<#
.SYNOPSIS
  Materializes a service's secrets and tells the running service to re-read them,
  so a changed secret takes effect without a restart.

.DESCRIPTION
  Two steps, and the first one is the only provider-aware part:

    1. materialize.ps1 writes the config-tree directory from the selected
       provider (skipped with -ReloadOnly).
    2. POST /internal/secrets/reload on the service, which re-reads that
       directory and swaps in whatever changed.

  Step 2 is core Spring in the service itself. It is the replacement for Spring
  Cloud's /actuator/refresh, which is not available here because the Vault client
  that provides it was removed as provider lock-in. Changing secrets provider
  does not change this script.

  The endpoint is loopback-only and refuses anything that arrived through a proxy,
  so this must be run ON the host running the service. See the "Changing a secret
  without restarting the service" section of README.md.

  Services that implement reload today: cdn-service, npv-file-service.

  No secret value is printed, logged or passed as a command-line argument. The
  response names properties and says whether each changed.

.PARAMETER Service
  Service name as used in manifest.json, e.g. cdn-service.

.PARAMETER Port
  Service HTTP port. Defaults to the known port for the service.

.PARAMETER ReloadOnly
  Do not contact the provider; just make the service re-read what is already in
  its directory. Useful when the directory was written by something else, such as
  a Vault/OpenBao Agent template or a Kubernetes secret mount.

.PARAMETER Token
  Value for X-Npv-Secrets-Reload, when the service has app.secrets.reload-token
  set. Defaults to NPV_SECRETS_RELOAD_TOKEN.

.EXAMPLE
  ./reload.ps1 -Service cdn-service -Provider openbao
.EXAMPLE
  ./reload.ps1 -Service npv-file-service -ReloadOnly
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$Service,
    [string]$Provider,
    [int]$Port,
    [string]$OutDir,
    [switch]$ReloadOnly,
    [string]$Token
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

# Only services that actually hold a reloadable secret have the endpoint.
$knownPorts = @{ 'cdn-service' = 8900; 'npv-file-service' = 8591 }

if ($Port -le 0) {
    if (-not $knownPorts.ContainsKey($Service)) {
        throw "No default port known for '$Service'. Pass -Port. Services with a reload endpoint: $($knownPorts.Keys -join ', ')"
    }
    $Port = $knownPorts[$Service]
}

if (-not $ReloadOnly) {
    $materializeArgs = @{ Service = $Service }
    if (-not [string]::IsNullOrWhiteSpace($Provider)) { $materializeArgs['Provider'] = $Provider }
    if (-not [string]::IsNullOrWhiteSpace($OutDir)) { $materializeArgs['OutDir'] = $OutDir }
    & (Join-Path $PSScriptRoot 'materialize.ps1') @materializeArgs
}

if ([string]::IsNullOrWhiteSpace($Token)) { $Token = $env:NPV_SECRETS_RELOAD_TOKEN }

$headers = @{}
if (-not [string]::IsNullOrWhiteSpace($Token)) { $headers['X-Npv-Secrets-Reload'] = $Token }

# 127.0.0.1 explicitly: the endpoint requires a loopback peer, and "localhost"
# can resolve to ::1 or be intercepted by a proxy entry.
$uri = "http://127.0.0.1:$Port/internal/secrets/reload"

try {
    $response = Invoke-WebRequest -Uri $uri -Method Post -Headers $headers -UseBasicParsing -TimeoutSec 30
    $body = $response.Content | ConvertFrom-Json
    "reload   : $($body.status) (applied=$($body.applied))"
    foreach ($property in $body.properties.PSObject.Properties) {
        "  $($property.Name) : $($property.Value)"
    }
    "grace    : $($body.graceSeconds)s for the retired value on the verifying side"
    if ($body.status -eq 'unchanged') {
        "note     : nothing differed from what the service already had."
    }
} catch {
    $status = $null
    if ($_.Exception.PSObject.Properties.Name -contains 'Response' -and $_.Exception.Response) {
        $status = [int]$_.Exception.Response.StatusCode
    }

    if ($status -eq 422) {
        # The service read the directory, refused it as a whole, and is still
        # running on its previous secret. This is a failed rotation, not a
        # cosmetic error.
        $detail = ''
        try {
            $stream = $_.Exception.Response.GetResponseStream()
            $detail = (New-Object IO.StreamReader($stream)).ReadToEnd()
        } catch { }
        throw "ROTATION NOT APPLIED. The service refused the directory and is still using its previous secret. $detail"
    }
    if ($status -eq 404) {
        throw "The service refused this call (404). Run this on the host, directly against the service port, not through the gateway or nginx; and if app.secrets.reload-token is set, pass -Token. $uri"
    }
    throw "Could not reach $uri : $($_.Exception.Message). Check that $Service is running on port $($Port)."
}
