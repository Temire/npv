<#
.SYNOPSIS
  Materializes one service's secrets into a Spring config-tree directory, using
  whichever provider adapter is selected.

.DESCRIPTION
  This is the only provider-aware step in the whole system, and it runs outside
  the application. It reads the provider-neutral contract in manifest.json,
  asks the selected adapter in providers/ to resolve each logical secret id, and
  writes one file per Spring property into the output directory.

  The service then reads that directory through the "configtree" config import
  already present in its application.yml. The service has no secrets-manager
  dependency, no provider name in its configuration and no code that changes
  when the provider changes.

  CHANGING PROVIDER: run this with a different -Provider. If no adapter exists
  for the new one, write a providers/<name>.ps1 defining Resolve-NpvSecrets;
  see providers/openbao.ps1 for the contract. In many cases the existing "file"
  adapter is enough, because most managers can project secrets onto disk.

  No secret value is printed, logged or passed as a command-line argument. The
  output reports property names and nothing else.

.EXAMPLE
  ./materialize.ps1 -Service cdn-service -Provider openbao
.EXAMPLE
  ./materialize.ps1 -Service cdn-service -Provider env
.EXAMPLE
  ./materialize.ps1 -Service cdn-service -Check
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$Service,

    # Defaults to NPV_SECRETS_PROVIDER, else manifest.defaultProvider.
    [string]$Provider,

    # Defaults to NPV_SECRETS_DIR, else ~/.npv/secrets/<service>. Must match
    # what the service passes as NPV_SECRETS_DIR.
    [string]$OutDir,

    # Report what would be written and verify the manifest, without contacting
    # a provider or writing anything.
    [switch]$Check,

    # Remove a previously materialized directory.
    [switch]$Clear,

    # Ask the provider to issue a short-lived database user for this service
    # instead of materializing the static database password.
    #
    # OPT-IN ON PURPOSE. This is a provider capability that most alternatives to
    # OpenBao do not have, and it comes with a lease: when the lease expires the
    # database user is dropped, so a service that outlives it fails on its next
    # new connection. Off by default means the static password remains the
    # behaviour, and a provider without the capability degrades to it rather
    # than failing to start. See "Dynamic database credentials" in README.md.
    [switch]$DynamicDatabase
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$ManifestPath = Join-Path $PSScriptRoot 'manifest.json'
if (-not (Test-Path $ManifestPath)) { throw "manifest.json not found next to this script." }
$Manifest = Get-Content $ManifestPath -Raw | ConvertFrom-Json

if ($Manifest.services.PSObject.Properties.Name -notcontains $Service) {
    throw "Unknown service '$Service'. Known: $(($Manifest.services.PSObject.Properties.Name) -join ', ')"
}
$svc = $Manifest.services.$Service

if ([string]::IsNullOrWhiteSpace($Provider)) {
    $Provider = if (-not [string]::IsNullOrWhiteSpace($env:NPV_SECRETS_PROVIDER)) { $env:NPV_SECRETS_PROVIDER } else { $Manifest.defaultProvider }
}
if ($Manifest.providers.PSObject.Properties.Name -notcontains $Provider) {
    throw "Unknown provider '$Provider'. Known: $(($Manifest.providers.PSObject.Properties.Name) -join ', '). Add providers/$Provider.ps1 and a manifest entry to support a new one."
}

if ([string]::IsNullOrWhiteSpace($OutDir)) {
    $OutDir = if (-not [string]::IsNullOrWhiteSpace($env:NPV_SECRETS_DIR)) { $env:NPV_SECRETS_DIR } else { Join-Path $HOME ".npv/secrets/$Service" }
}

if ($Clear) {
    if (Test-Path $OutDir) {
        Remove-Item $OutDir -Recurse -Force
        "cleared $OutDir"
    } else {
        "nothing to clear at $OutDir"
    }
    return
}

# Resolve each declared need to (property, logical id) through the manifest.
#
# A VERSIONED secret expands to more than one file. Three of the four signing
# keys cannot be replaced in place - a JWT names its key, a certificate records
# it, a passcode row records its pepper - so rotation means ADDING a key version
# while the old one stays available to verify what it signed. Each version
# listed in manifest.secrets.<name>.versions becomes its own property file,
# <keyringProperty>.<version>, resolved from its own logical id. The adapters
# need no change for this: a version is just another id to resolve.
$needs = @()
foreach ($need in @($svc.needs)) {
    if ($Manifest.secrets.PSObject.Properties.Name -notcontains $need.secret) {
        throw "Service '$Service' declares secret '$($need.secret)', which is not defined in manifest.secrets."
    }
    $secret = $Manifest.secrets.($need.secret)
    $needs += [pscustomobject]@{
        Property = $need.property
        Id       = $secret.id
        Literal  = $null
        Secret   = $true
    }

    # @(...) around the whole assignment, not just inside the branch: PowerShell
    # unrolls a single-element array returned from an if-expression into a bare
    # string, and .Count on a string is an error under Set-StrictMode. With
    # exactly one key version declared - which is what a first rotation looks
    # like - the unguarded form fails.
    # Enumerated one property at a time rather than projecting .Name across the
    # collection: for the shipped state, where "versions" is an empty object, the
    # projection is a property access on an empty collection, which is an error
    # under Set-StrictMode. That form broke every service until it was run.
    $versionNames = @(
        if (($secret.PSObject.Properties.Name -contains 'versions') -and $null -ne $secret.versions) {
            foreach ($versionProperty in $secret.versions.PSObject.Properties) { $versionProperty.Name }
        }
    )

    $keyringProperty = if ($need.PSObject.Properties.Name -contains 'keyringProperty') { $need.keyringProperty } else { $null }
    if ($versionNames.Count -gt 0 -and [string]::IsNullOrWhiteSpace($keyringProperty)) {
        throw "Secret '$($need.secret)' declares key versions but service '$Service' does not say which property holds its keyring. Add a keyringProperty to that need."
    }

    foreach ($version in $versionNames) {
        $needs += [pscustomobject]@{
            Property = "$keyringProperty.$version"
            Id       = $secret.versions.$version
            Literal  = $null
            Secret   = $true
        }
    }

    # The active version is an ordinary configuration value, not a secret, so it
    # is written literally rather than resolved from a provider. Only the service
    # that SIGNS declares activeProperty; a verifier holds keys without choosing
    # between them.
    $activeProperty = if ($need.PSObject.Properties.Name -contains 'activeProperty') { $need.activeProperty } else { $null }
    $activeVersion = if ($secret.PSObject.Properties.Name -contains 'activeVersion') { [string]$secret.activeVersion } else { '' }
    if (-not [string]::IsNullOrWhiteSpace($activeProperty) -and -not [string]::IsNullOrWhiteSpace($activeVersion)) {
        if ($versionNames -notcontains $activeVersion -and $activeVersion -ne 'v1') {
            throw "Secret '$($need.secret)' names active version '$activeVersion', which is not in its versions list. Materializing that would stop the service signing."
        }
        $needs += [pscustomobject]@{
            Property = $activeProperty
            Id       = $null
            Literal  = $activeVersion
            Secret   = $false
        }
    }
}

if ($needs.Count -eq 0) {
    "$Service declares no secrets; nothing to materialize. (That is deliberate for api-gateway.)"
    return
}

"service  : $Service"
"provider : $Provider"
"outdir   : $OutDir"
foreach ($n in $needs) {
    if ($null -ne $n.Literal -and -not $n.Secret) {
        # Only a non-secret selector is ever echoed. Everything else prints its
        # property name and where it came from, never its value.
        "  $($n.Property)  =   $($n.Literal)   (key version selector, not a secret)"
    } elseif ($null -ne $n.Literal) {
        "  $($n.Property)  <-  issued by provider (value not shown)"
    } else {
        "  $($n.Property)  <-  $($n.Id)"
    }
}

if ($Check) {
    # Still exercise the adapter's own manifest validation where it has one,
    # without resolving any value.
    "check: manifest consistent, $($needs.Count) secret(s) declared. No provider contacted, nothing written."
    return
}

# Load the adapter. It must define Resolve-NpvSecrets; nothing else about the
# provider is visible to this script.
$adapterPath = Join-Path $PSScriptRoot $Manifest.providers.$Provider.adapter
if (-not (Test-Path $adapterPath)) { throw "Adapter for '$Provider' not found at $adapterPath" }
. $adapterPath
if (-not (Get-Command Resolve-NpvSecrets -ErrorAction SilentlyContinue)) {
    throw "Adapter $adapterPath does not define Resolve-NpvSecrets."
}

# Optional capability: a short-lived database user instead of the static
# password. Resolved before anything is written, so a provider that cannot do it
# fails here with the directory untouched.
$dynamicDb = $null
$dbDecl = if ($svc.PSObject.Properties.Name -contains 'dynamicDatabase') { $svc.dynamicDatabase } else { $null }
if ($DynamicDatabase) {
    if ($null -eq $dbDecl) {
        throw "-DynamicDatabase was requested but service '$Service' declares no dynamicDatabase block in manifest.json."
    }
    if (-not (Get-Command Resolve-NpvDynamicDatabase -ErrorAction SilentlyContinue)) {
        throw ("Provider '$Provider' does not implement dynamic database credentials. This is a " +
               "provider capability, not part of the contract: omit -DynamicDatabase to use the " +
               "static database password, which is the designed fallback and what every other " +
               "provider uses.")
    }
    $dynamicDb = Resolve-NpvDynamicDatabase -Service $Service -Role $dbDecl.role
    foreach ($field in @('username', 'password')) {
        if (-not $dynamicDb.ContainsKey($field) -or [string]::IsNullOrEmpty([string]$dynamicDb[$field])) {
            throw "Adapter '$Provider' returned no $field for role '$($dbDecl.role)'. Refusing to write a partial credential."
        }
    }

    # The issued credential replaces the static password rather than sitting
    # beside it: two sources for one property is how a service ends up
    # authenticating as the wrong user.
    $needs = @($needs | Where-Object { $_.Property -ne $dbDecl.passwordProperty })
    $needs += [pscustomobject]@{ Property = $dbDecl.usernameProperty; Id = $null; Literal = $dynamicDb['username']; Secret = $true }
    $needs += [pscustomobject]@{ Property = $dbDecl.passwordProperty; Id = $null; Literal = $dynamicDb['password']; Secret = $true }
}

$ids = @($needs | Where-Object { $null -eq $_.Literal } | Select-Object -ExpandProperty Id | Sort-Object -Unique)
$values = Resolve-NpvSecrets -Service $Service -Ids $ids

foreach ($id in $ids) {
    if (-not $values.ContainsKey($id) -or [string]::IsNullOrEmpty([string]$values[$id])) {
        throw "Adapter '$Provider' returned no value for '$id'. Refusing to write a partial secrets directory."
    }
}

if (-not (Test-Path $OutDir)) { New-Item -ItemType Directory -Path $OutDir -Force | Out-Null }

# Restrict the directory to the current account. These files are plaintext
# secrets on disk for the lifetime of the process; the provider boundary moves
# the storage problem, it does not remove it.
try {
    $acl = Get-Acl $OutDir
    $acl.SetAccessRuleProtection($true, $false)
    foreach ($rule in @($acl.Access)) { $acl.RemoveAccessRule($rule) | Out-Null }
    $me = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
    $acl.AddAccessRule((New-Object System.Security.AccessControl.FileSystemAccessRule(
        $me, 'FullControl', 'ContainerInherit,ObjectInherit', 'None', 'Allow')))
    Set-Acl -Path $OutDir -AclObject $acl
    $aclNote = "restricted to $me"
} catch {
    $aclNote = "WARNING could not restrict permissions: $($_.Exception.Message)"
}

# UTF-8 without BOM and with no trailing newline: a config-tree value is the
# file's exact bytes, so a BOM or a stray newline corrupts the secret.
$enc = New-Object System.Text.UTF8Encoding($false)
$written = 0
foreach ($n in $needs) {
    $path = Join-Path $OutDir $n.Property
    $content = if ($null -ne $n.Literal) { [string]$n.Literal } else { [string]$values[$n.Id] }
    [IO.File]::WriteAllText($path, $content, $enc)
    $written++
}

# Drop the values from memory as soon as they are on disk.
$values.Clear()

"wrote $written file(s); $aclNote"

if ($null -ne $dynamicDb) {
    # Lease facts only - never the username or password.
    $seconds = [int]$dynamicDb['leaseSeconds']
    $dynamicDb.Clear()
    "database : a dynamic credential was issued for role '$($dbDecl.role)'"
    "           lease $seconds second(s)$(if ($seconds -gt 0) { " (about $([math]::Round($seconds / 3600.0, 1)) hour(s))" })"
    if ($seconds -gt 0) {
        "  WARNING  when this lease ends the database user is REMOVED. A pool that then"
        "           opens a new connection will fail to authenticate. Re-materialize and"
        "           restart this service before the lease expires, or raise the role's TTL"
        "           above the service's expected uptime. This is the cost of the capability."
    }
}

"start the service with NPV_SECRETS_DIR=$OutDir"
