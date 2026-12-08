# File adapter for the NPV secrets contract.
# See providers/openbao.ps1 for the contract this implements.
#
# THIS IS THE ESCAPE HATCH, and it is the reason the setup can survive losing
# OpenBao. Almost every secrets manager can project a secret onto disk:
#
#   OpenBao / Vault Agent    - template stanza writing a file
#   Kubernetes               - secret volume mount, or the Secrets Store CSI driver
#   Docker / Swarm           - /run/secrets
#   AWS Secrets Manager      - CSI provider, or `aws secretsmanager get-secret-value`
#   Azure Key Vault          - CSI provider, or the Key Vault extension
#   Google Secret Manager    - CSI provider, or `gcloud secrets versions access`
#   SOPS / age / git-crypt   - decrypt to a file
#   1Password / Infisical / Doppler - their CLI's `read`/`export` into a file
#
# Any of those can be adopted with no new adapter at all: point this one at the
# file or directory they produce. A dedicated adapter is only worth writing when
# you want the API called directly instead of going through a file.
#
# Id mapping for this provider, in order of preference:
#   1. A file whose relative path is the full id:  <source>/shared/cdn/CDN_LINK_SIGNING_SECRET
#   2. A file named after the id's last segment:   <source>/CDN_LINK_SIGNING_SECRET
#   3. A line in a dotenv file:                    CDN_LINK_SIGNING_SECRET=...
#
# Configure with NPV_SECRETS_SOURCE (a directory, or a dotenv file).

Set-StrictMode -Version Latest

function Resolve-NpvSecrets {
    param(
        [Parameter(Mandatory = $true)][string]$Service,
        [Parameter(Mandatory = $true)][string[]]$Ids
    )

    $source = $env:NPV_SECRETS_SOURCE
    if ([string]::IsNullOrWhiteSpace($source)) {
        throw "NPV_SECRETS_SOURCE is not set. Point it at the directory or dotenv file your provider writes."
    }
    if (-not (Test-Path $source)) {
        throw "NPV_SECRETS_SOURCE '$source' does not exist."
    }

    $isDir = (Get-Item $source).PSIsContainer
    $dotenv = @{}

    if (-not $isDir) {
        foreach ($line in Get-Content $source) {
            if ($line -match '^\s*#' -or $line.Trim() -eq '') { continue }
            if ($line -match '^\s*(?:export\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
                $k = $matches[1]
                $v = $matches[2]
                # Strip one layer of matching quotes; a secret may legitimately
                # contain '$' or '#', so nothing else is interpreted.
                if ($v.Length -ge 2 -and (($v[0] -eq '"' -and $v[-1] -eq '"') -or ($v[0] -eq "'" -and $v[-1] -eq "'"))) {
                    $v = $v.Substring(1, $v.Length - 2)
                }
                $dotenv[$k] = $v
            }
        }
    }

    $result = @{}
    $missing = @()

    foreach ($id in $Ids) {
        $leaf = $id.Substring($id.LastIndexOf('/') + 1)
        $value = $null

        if ($isDir) {
            $byPath = Join-Path $source ($id -replace '/', [IO.Path]::DirectorySeparatorChar)
            $byLeaf = Join-Path $source $leaf
            if (Test-Path $byPath -PathType Leaf) {
                $value = [IO.File]::ReadAllText($byPath)
            } elseif (Test-Path $byLeaf -PathType Leaf) {
                $value = [IO.File]::ReadAllText($byLeaf)
            }
            # A provider-written file commonly ends with a newline; that is
            # formatting, not part of the secret.
            if ($null -ne $value) { $value = $value -replace '(\r?\n)+$', '' }
        } elseif ($dotenv.ContainsKey($leaf)) {
            $value = $dotenv[$leaf]
        }

        if ([string]::IsNullOrEmpty($value)) { $missing += $id; continue }
        $result[$id] = $value
    }

    if ($missing.Count -gt 0) {
        throw "Not found in NPV_SECRETS_SOURCE for '$Service': $($missing -join ', ')"
    }

    $result
}
