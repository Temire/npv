# OpenBao / HashiCorp Vault adapter for the NPV secrets contract.
#
# THE CONTRACT. Every adapter in this directory defines exactly one function:
#
#     Resolve-NpvSecrets -Service <name> -Ids <string[]>  ->  hashtable id = value
#
# It returns values in process memory. It must never print, log or pass a value
# as a command-line argument. materialize.ps1 is the only thing that writes them
# to disk. Nothing else about the provider leaks past this file.
#
# AN ADAPTER MAY ALSO DEFINE, OPTIONALLY:
#
#     Resolve-NpvDynamicDatabase -Service <name> -Role <role>
#         ->  hashtable @{ username; password; leaseId; leaseSeconds; renewable }
#
# This is a provider *capability*, not part of the contract: issuing a database
# user on demand is something OpenBao and Vault can do and most alternatives
# cannot. An adapter that does not define it is not deficient - materialize.ps1
# falls back to the static database password, which is the designed behaviour.
# That is what keeps "we can leave OpenBao without incident" true: switching to
# a provider without this loses a feature, it does not break start-up.
#
# This adapter drives OpenBao and HashiCorp Vault identically: they share the
# HTTP API, so one adapter covers both. Auth is AppRole, not a static root
# token, so a service holds a credential scoped to only its own paths.
#
# Id mapping for this provider: "<kv/path>/<KEY>" -> read key KEY from KV v2
# path <kv/path> under the mount named in ../openbao/secret-layout.json.

Set-StrictMode -Version Latest

function Get-NpvOpenBaoLayout {
    $layoutPath = Join-Path $PSScriptRoot '..\..\openbao\secret-layout.json'
    if (-not (Test-Path $layoutPath)) {
        throw "OpenBao layout not found at $layoutPath. The openbao adapter needs it to know the mount name."
    }
    Get-Content $layoutPath -Raw | ConvertFrom-Json
}

function Get-NpvOpenBaoToken {
    param([string]$Service, [string]$Addr)

    $roleId = $env:BAO_ROLE_ID
    $secretId = $env:BAO_SECRET_ID

    # Fall back to the git-ignored local AppRole file written by
    # infra/openbao/scripts/openbao-admin.ps1 approle -Service <name>.
    if ([string]::IsNullOrWhiteSpace($roleId) -or [string]::IsNullOrWhiteSpace($secretId)) {
        $envFile = Join-Path $PSScriptRoot "..\..\openbao\.local\approle-$Service.env"
        if (Test-Path $envFile) {
            foreach ($line in Get-Content $envFile) {
                if ($line -match '^\s*BAO_ROLE_ID\s*=\s*(.+)$') { $roleId = $matches[1].Trim() }
                elseif ($line -match '^\s*BAO_SECRET_ID\s*=\s*(.+)$') { $secretId = $matches[1].Trim() }
            }
        }
    }

    if ([string]::IsNullOrWhiteSpace($roleId) -or [string]::IsNullOrWhiteSpace($secretId)) {
        throw "No AppRole credential for '$Service'. Set BAO_ROLE_ID and BAO_SECRET_ID, or run: infra/openbao/scripts/openbao-admin.ps1 approle -Service $Service"
    }

    # Credentials go in the request body, never on a command line, so they do
    # not appear in a process list or shell history.
    $body = @{ role_id = $roleId; secret_id = $secretId } | ConvertTo-Json -Compress
    try {
        $resp = Invoke-RestMethod -Method Post -Uri "$Addr/v1/auth/approle/login" `
            -ContentType 'application/json' -Body $body -TimeoutSec 15
    } catch {
        throw "AppRole login failed against $Addr : $($_.Exception.Message)"
    }
    if (-not $resp.auth -or [string]::IsNullOrWhiteSpace($resp.auth.client_token)) {
        throw "AppRole login returned no token from $Addr."
    }
    $resp.auth.client_token
}

<#
  Issues a short-lived database user for one service.

  OPTIONAL CAPABILITY - see the contract note at the top of this file. Reads
  <mount>/creds/<role>, which exists only if the database secrets engine has
  been enabled and that role configured on the OpenBao instance. If it has not
  been, this fails with a message saying so rather than inventing a credential.

  The returned username and password are a NEW database user with a lease. Read
  the lease warning in infra/secrets/README.md before using this: when the lease
  expires the user is dropped, and a pool that then opens a new connection fails
  to authenticate. The credential's lifetime must exceed the service's, or the
  service must be re-materialized and restarted before the lease ends.
#>
function Resolve-NpvDynamicDatabase {
    param(
        [Parameter(Mandatory = $true)][string]$Service,
        [Parameter(Mandatory = $true)][string]$Role
    )

    $addr = if ([string]::IsNullOrWhiteSpace($env:BAO_ADDR)) { 'http://127.0.0.1:8200' } else { $env:BAO_ADDR.TrimEnd('/') }
    $layout = Get-NpvOpenBaoLayout
    $mount = if ($layout.PSObject.Properties.Name -contains 'databaseMount' `
                 -and -not [string]::IsNullOrWhiteSpace($layout.databaseMount)) {
        $layout.databaseMount
    } else { 'database' }

    $token = Get-NpvOpenBaoToken -Service $Service -Addr $addr
    $headers = @{ 'X-Vault-Token' = $token }
    try {
        $resp = Invoke-RestMethod -Method Get -Uri "$addr/v1/$mount/creds/$Role" -Headers $headers -TimeoutSec 20
    } catch {
        throw ("Requesting a dynamic database credential at $mount/creds/$Role failed: " +
               "$($_.Exception.Message). A 404 means the database secrets engine is not enabled " +
               "or that role does not exist; a 403 means the AppRole policy for '$Service' does " +
               "not grant it. Omit -DynamicDatabase to use the static password instead.")
    } finally {
        try { Invoke-RestMethod -Method Post -Uri "$addr/v1/auth/token/revoke-self" -Headers $headers -TimeoutSec 10 | Out-Null } catch { }
    }

    if ($null -eq $resp.data -or [string]::IsNullOrWhiteSpace([string]$resp.data.username)) {
        throw "$mount/creds/$Role returned no username; refusing to write a half-formed credential."
    }

    @{
        username     = [string]$resp.data.username
        password     = [string]$resp.data.password
        leaseId      = [string]$resp.lease_id
        leaseSeconds = [int]$resp.lease_duration
        renewable    = [bool]$resp.renewable
    }
}

function Resolve-NpvSecrets {
    param(
        [Parameter(Mandatory = $true)][string]$Service,
        [Parameter(Mandatory = $true)][string[]]$Ids
    )

    $addr = if ([string]::IsNullOrWhiteSpace($env:BAO_ADDR)) { 'http://127.0.0.1:8200' } else { $env:BAO_ADDR.TrimEnd('/') }
    $layout = Get-NpvOpenBaoLayout
    $mount = $layout.mount

    # Drift guard. If the neutral manifest asks for an id this provider's layout
    # does not describe, fail here rather than materialize a half-populated
    # directory and let a service start with a silently missing secret.
    $knownPaths = @($layout.paths.PSObject.Properties.Name)
    foreach ($id in $Ids) {
        $kvPath = $id.Substring(0, $id.LastIndexOf('/'))
        $key = $id.Substring($id.LastIndexOf('/') + 1)
        if ($knownPaths -notcontains $kvPath) {
            throw "Manifest id '$id' maps to KV path '$kvPath', which is not in openbao/secret-layout.json. The neutral manifest and the OpenBao layout have drifted."
        }
        if (@($layout.paths.$kvPath.keys) -notcontains $key) {
            throw "Manifest id '$id' expects key '$key' at '$kvPath', which the OpenBao layout does not list."
        }
    }

    $token = Get-NpvOpenBaoToken -Service $Service -Addr $addr
    $headers = @{ 'X-Vault-Token' = $token }
    $cache = @{}
    $result = @{}

    foreach ($id in $Ids) {
        $kvPath = $id.Substring(0, $id.LastIndexOf('/'))
        $key = $id.Substring($id.LastIndexOf('/') + 1)

        if (-not $cache.ContainsKey($kvPath)) {
            try {
                $read = Invoke-RestMethod -Method Get -Uri "$addr/v1/$mount/data/$kvPath" -Headers $headers -TimeoutSec 15
            } catch {
                throw "Reading $mount/$kvPath failed: $($_.Exception.Message). If this is a 403 the AppRole policy for '$Service' does not grant that path."
            }
            $cache[$kvPath] = $read.data.data
        }

        $bag = $cache[$kvPath]
        if (-not $bag.PSObject.Properties.Name.Contains($key)) {
            throw "Key '$key' is absent at $mount/$kvPath. Seed it with: infra/openbao/scripts/openbao-admin.ps1 seed"
        }
        $result[$id] = [string]$bag.$key
    }

    # Best effort: give back the short-lived login token rather than leave it
    # usable for its whole TTL after this script exits.
    try { Invoke-RestMethod -Method Post -Uri "$addr/v1/auth/token/revoke-self" -Headers $headers -TimeoutSec 10 | Out-Null } catch { }

    $result
}
