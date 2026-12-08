<#
.SYNOPSIS
  Administers the NPV OpenBao instance: bring up, initialise, seed, grant, verify.

.DESCRIPTION
  Everything is driven from infra/openbao/secret-layout.json so policies, AppRoles
  and seeding cannot drift from the documented layout.

  Secret values are handled over the loopback HTTP API with a JSON body, never as
  command-line arguments, so no value appears in a process list, shell history or
  container argv. No command here prints a secret value; "verify" prints key names
  and a boolean only.

  Generated credentials (unseal key, root token, AppRole SecretIds) are written to
  infra/openbao/.local/, which is git-ignored. They are never written to the
  project knowledge files.

.EXAMPLE
  ./openbao-admin.ps1 up
  ./openbao-admin.ps1 init
  ./openbao-admin.ps1 seed
  ./openbao-admin.ps1 approle -Service cdn-service
  ./openbao-admin.ps1 verify
#>
[CmdletBinding()]
param(
  [Parameter(Mandatory = $true, Position = 0)]
  [ValidateSet('up', 'down', 'status', 'init', 'unseal', 'policies', 'approle', 'seed', 'verify', 'harvest')]
  [string]$Command,

  [string]$Service,
  [string]$Addr = 'http://127.0.0.1:8200'
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$Root = Split-Path -Parent $PSScriptRoot
$LocalDir = Join-Path $Root '.local'
$InitFile = Join-Path $LocalDir 'init.json'
$SecretsEnv = Join-Path $LocalDir 'secrets.env'
$LayoutFile = Join-Path $Root 'secret-layout.json'

if (-not (Test-Path $LocalDir)) { New-Item -ItemType Directory -Path $LocalDir | Out-Null }

$Layout = Get-Content $LayoutFile -Raw | ConvertFrom-Json
$Mount = $Layout.mount

function Get-LayoutPathNames {
  $Layout.paths.PSObject.Properties.Name
}
function Get-LayoutServiceNames {
  $Layout.services.PSObject.Properties.Name
}

$script:ComposeMode = $null

function Invoke-Compose {
  param([Parameter(ValueFromRemainingArguments = $true)][string[]]$ComposeArgs)
  # This host has the standalone docker-compose binary and no "docker compose"
  # plugin, so probe rather than assuming either one. The probe runs with
  # ErrorActionPreference relaxed because a native command writing to stderr
  # would otherwise be promoted to a terminating error.
  if ($null -eq $script:ComposeMode) {
    $script:ComposeMode = 'none'
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
      & docker compose version *> $null
      if ($LASTEXITCODE -eq 0) { $script:ComposeMode = 'plugin' }
    }
    catch { }
    finally { $ErrorActionPreference = $prev }
    if ($script:ComposeMode -eq 'none' -and (Get-Command docker-compose -ErrorAction SilentlyContinue)) {
      $script:ComposeMode = 'standalone'
    }
  }

  switch ($script:ComposeMode) {
    'plugin' { & docker compose @ComposeArgs }
    'standalone' { & docker-compose @ComposeArgs }
    default { throw "Neither 'docker compose' nor 'docker-compose' is available on this host." }
  }
  if ($LASTEXITCODE -ne 0) { throw "compose $($ComposeArgs -join ' ') failed with exit code $LASTEXITCODE." }
}

function Invoke-Bao {
  param(
    [string]$Method = 'GET',
    [Parameter(Mandatory = $true)][string]$Path,
    $Body,
    [string]$Token,
    [switch]$AllowFailure
  )
  $headers = @{}
  if ($Token) { $headers['X-Vault-Token'] = $Token }
  $uri = "$Addr/v1/$($Path.TrimStart('/'))"
  $args = @{ Method = $Method; Uri = $uri; Headers = $headers; ContentType = 'application/json'; UseBasicParsing = $true }
  if ($null -ne $Body) { $args['Body'] = ($Body | ConvertTo-Json -Depth 10 -Compress) }
  try {
    return Invoke-RestMethod @args
  }
  catch {
    if ($AllowFailure) { return $null }
    $detail = ''
    try {
      $stream = $_.Exception.Response.GetResponseStream()
      $detail = (New-Object System.IO.StreamReader($stream)).ReadToEnd()
    }
    catch { $detail = $_.Exception.Message }
    throw "OpenBao $Method /v1/$Path failed: $detail"
  }
}

function Test-Prop {
  # Strict mode turns a missing property into a terminating error, so existence
  # has to be asked rather than assumed.
  param($Object, [string]$Name)
  if ($null -eq $Object) { return $false }
  return [bool]($Object.PSObject.Properties.Name -contains $Name)
}

function Get-RootToken {
  if (-not (Test-Path $InitFile)) {
    throw "No $InitFile. Run './openbao-admin.ps1 init' first."
  }
  (Get-Content $InitFile -Raw | ConvertFrom-Json).root_token
}

function Wait-Responding {
  param([int]$TimeoutSeconds = 90)
  $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
  while ((Get-Date) -lt $deadline) {
    try {
      $s = Invoke-RestMethod -Uri "$Addr/v1/sys/seal-status" -UseBasicParsing -TimeoutSec 5
      return $s
    }
    catch {
      # 501 (uninitialised) still means the listener is answering.
      $code = $null
      try { $code = [int]$_.Exception.Response.StatusCode } catch {}
      if ($code -eq 501 -or $code -eq 503) { return $null }
      Start-Sleep -Seconds 2
    }
  }
  throw "OpenBao at $Addr did not start responding within $TimeoutSeconds seconds."
}

function Get-SealStatus {
  try { return Invoke-RestMethod -Uri "$Addr/v1/sys/seal-status" -UseBasicParsing -TimeoutSec 5 }
  catch { return $null }
}

function Get-BaoName {
  # Layout keys are module directory names, most of which already begin with
  # "npv-". Prefixing blindly would produce npv-npv-file-service.
  param([string]$ServiceName)
  if ($ServiceName.StartsWith('npv-')) { return $ServiceName }
  return "npv-$ServiceName"
}

function New-ServicePolicy {
  param([string]$ServiceName)
  $svc = $Layout.services.$ServiceName
  if (-not $svc) { throw "Unknown service '$ServiceName'. Known: $((Get-LayoutServiceNames) -join ', ')" }
  $lines = @(
    "# Generated from infra/openbao/secret-layout.json for $ServiceName.",
    "# Read-only, and only the paths this service actually needs.",
    ""
  )
  if ($svc.paths.Count -eq 0) {
    $lines += "# $ServiceName holds no secrets, so it is granted nothing."
  }
  foreach ($p in $svc.paths) {
    $lines += "path `"$Mount/data/$p`" {"
    $lines += "  capabilities = [`"read`"]"
    $lines += "}"
    $lines += "path `"$Mount/metadata/$p`" {"
    $lines += "  capabilities = [`"read`"]"
    $lines += "}"
    $lines += ""
  }
  # Needed so the service can renew and look up its own token.
  $lines += 'path "auth/token/renew-self" {'
  $lines += '  capabilities = ["update"]'
  $lines += '}'
  $lines += 'path "auth/token/lookup-self" {'
  $lines += '  capabilities = ["read"]'
  $lines += '}'
  return ($lines -join "`n")
}

switch ($Command) {

  'up' {
    Push-Location $Root
    try { Invoke-Compose up -d | Out-Host } finally { Pop-Location }
    Wait-Responding | Out-Null
    $s = Get-SealStatus
    if ($null -eq $s) { "OpenBao is responding but not initialised. Run: ./openbao-admin.ps1 init" }
    elseif ($s.sealed) { "OpenBao is sealed. Run: ./openbao-admin.ps1 unseal" }
    else { "OpenBao is up and unsealed at $Addr" }
  }

  'down' {
    Push-Location $Root
    try { Invoke-Compose down | Out-Host } finally { Pop-Location }
  }

  'status' {
    $s = Get-SealStatus
    if ($null -eq $s) { "not initialised (or not responding) at $Addr"; break }
    "initialised=$($s.initialized) sealed=$($s.sealed) version=$($s.version)"
  }

  'init' {
    Wait-Responding | Out-Null
    $s = Get-SealStatus
    if ($s -and $s.initialized) {
      "Already initialised."
    }
    else {
      # One share is correct for a local development instance and wrong for
      # production: deployment uses a real threshold, or a KMS auto-unseal seal.
      $res = Invoke-Bao -Method POST -Path 'sys/init' -Body @{ secret_shares = 1; secret_threshold = 1 }
      $res | ConvertTo-Json -Depth 5 | Set-Content -Path $InitFile -Encoding utf8
      # Restrict to the current user; these are the keys to everything.
      $acl = Get-Acl $InitFile
      $acl.SetAccessRuleProtection($true, $false)
      $acl.SetAccessRule((New-Object System.Security.AccessControl.FileSystemAccessRule(
            [System.Security.Principal.WindowsIdentity]::GetCurrent().Name, 'FullControl', 'Allow')))
      Set-Acl -Path $InitFile -AclObject $acl
      "Initialised. Unseal key and root token written to $InitFile (git-ignored, owner-only)."
    }

    # Unseal, then configure. All idempotent.
    & $PSCommandPath unseal -Addr $Addr | Out-Host
    $token = Get-RootToken

    $mounts = Invoke-Bao -Path 'sys/mounts' -Token $token
    if (-not (Test-Prop $mounts "$Mount/")) {
      Invoke-Bao -Method POST -Path "sys/mounts/$Mount" -Token $token -Body @{
        type        = 'kv'
        options     = @{ version = '2' }
        description = 'NPV application secrets'
      } | Out-Null
      "Enabled KV v2 at $Mount/"
    }
    else { "KV mount $Mount/ already present." }

    $auths = Invoke-Bao -Path 'sys/auth' -Token $token
    if (-not (Test-Prop $auths 'approle/')) {
      Invoke-Bao -Method POST -Path 'sys/auth/approle' -Token $token -Body @{ type = 'approle' } | Out-Null
      "Enabled AppRole auth."
    }
    else { "AppRole auth already enabled." }

    # The audit device cannot be enabled from here. OpenBao 2.7 refuses it over
    # the API ("use declarative, config-based audit device management instead"),
    # so it is declared in config/openbao.hcl and this only reports the result.
    $audits = Invoke-Bao -Path 'sys/audit' -Token $token -AllowFailure
    if (Test-Prop $audits 'file/') { "Audit device active (declared in config/openbao.hcl)." }
    else { "WARNING: no audit device active. Check the audit block in config/openbao.hcl." }

    & $PSCommandPath policies -Addr $Addr | Out-Host
  }

  'unseal' {
    $s = Get-SealStatus
    if ($s -and -not $s.sealed) { "Already unsealed."; break }
    if (-not (Test-Path $InitFile)) { throw "No $InitFile; cannot unseal. Was this instance initialised elsewhere?" }
    $key = (Get-Content $InitFile -Raw | ConvertFrom-Json).keys_base64[0]
    $res = Invoke-Bao -Method POST -Path 'sys/unseal' -Body @{ key = $key }
    "sealed=$($res.sealed)"
  }

  'policies' {
    $token = Get-RootToken
    foreach ($name in Get-LayoutServiceNames) {
      $svc = $Layout.services.$name
      if ($svc.paths.Count -eq 0) {
        "skipped $name (holds no secrets, gets no policy)"
        continue
      }
      $policy = New-ServicePolicy -ServiceName $name
      $pname = Get-BaoName $name
      Invoke-Bao -Method PUT -Path "sys/policies/acl/$pname" -Token $token -Body @{ policy = $policy } | Out-Null
      "policy $pname -> $($svc.paths.Count) path(s)"
    }
  }

  'approle' {
    if (-not $Service) { throw "-Service is required. Known: $((Get-LayoutServiceNames) -join ', ')" }
    $svc = $Layout.services.$Service
    if (-not $svc) { throw "Unknown service '$Service'." }
    if ($svc.paths.Count -eq 0) { throw "$Service holds no secrets and must not be given an AppRole." }
    $token = Get-RootToken
    $rname = Get-BaoName $Service

    Invoke-Bao -Method POST -Path "auth/approle/role/$rname" -Token $token -Body @{
      token_policies     = @($rname)
      token_ttl          = '1h'
      token_max_ttl      = '24h'
      secret_id_num_uses = 0
      secret_id_ttl      = '0'
    } | Out-Null

    $roleId = (Invoke-Bao -Path "auth/approle/role/$rname/role-id" -Token $token).data.role_id
    $secretId = (Invoke-Bao -Method POST -Path "auth/approle/role/$rname/secret-id" -Token $token).data.secret_id

    # RoleId is an identifier, not a credential. SecretId is a credential, which
    # is why both land in the git-ignored .local directory and nothing is echoed.
    $out = Join-Path $LocalDir "approle-$Service.env"
    @(
      "# AppRole credentials for $Service. Git-ignored. Do not commit or paste.",
      "BAO_ROLE_ID=$roleId",
      "BAO_SECRET_ID=$secretId"
    ) -join "`n" | Set-Content -Path $out -Encoding ascii
    "AppRole $rname created; credentials written to $out (not printed)."
  }

  'seed' {
    if (-not (Test-Path $SecretsEnv)) {
      throw @"
No $SecretsEnv.
Create it as KEY=VALUE lines (it is git-ignored), or run:
  ./openbao-admin.ps1 harvest
which builds it from the current local configuration without printing any value.
"@
    }
    $token = Get-RootToken

    # Parse KEY=VALUE, tolerating '=' inside values and ignoring comments.
    $values = @{}
    foreach ($line in Get-Content $SecretsEnv) {
      $t = $line.Trim()
      if ($t -eq '' -or $t.StartsWith('#')) { continue }
      $i = $t.IndexOf('=')
      if ($i -lt 1) { continue }
      $values[$t.Substring(0, $i).Trim()] = $t.Substring($i + 1)
    }

    $written = 0; $skipped = @()
    foreach ($p in Get-LayoutPathNames) {
      $data = @{}
      foreach ($k in $Layout.paths.$p.keys) {
        if ($values.ContainsKey($k)) { $data[$k] = $values[$k] }
      }
      if ($data.Count -eq 0) { $skipped += $p; continue }
      Invoke-Bao -Method POST -Path "$Mount/data/$p" -Token $token -Body @{ data = $data } | Out-Null
      # Key names only. Never the value.
      "wrote $Mount/$p [$(($data.Keys | Sort-Object) -join ', ')]"
      $written++
    }
    "seeded $written path(s)."
    if ($skipped.Count -gt 0) {
      "no value supplied for: $($skipped -join ', ')"
    }
  }

  'verify' {
    $token = Get-RootToken
    $missing = 0
    foreach ($p in Get-LayoutPathNames) {
      $res = Invoke-Bao -Path "$Mount/data/$p" -Token $token -AllowFailure
      foreach ($k in $Layout.paths.$p.keys) {
        $present = $false
        if ($res -and $res.data -and $res.data.data) {
          $v = $res.data.data.$k
          # Presence and non-emptiness only; the value itself is never emitted.
          $present = ($null -ne $v -and "$v".Length -gt 0)
        }
        if (-not $present) { $missing++ }
        "{0,-28} {1,-32} {2}" -f $p, $k, $(if ($present) { 'present' } else { 'MISSING' })
      }
    }
    if ($missing -eq 0) { "All layout keys present." } else { "$missing key(s) missing." }
    if ($missing -gt 0) { exit 1 }
  }

  'harvest' {
    node (Join-Path $PSScriptRoot 'harvest-local-secrets.cjs') --out $SecretsEnv
    if ($LASTEXITCODE -ne 0) { throw "harvest did not resolve every key; see output above." }
  }
}
