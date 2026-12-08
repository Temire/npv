# Environment-variable adapter for the NPV secrets contract.
# See providers/openbao.ps1 for the contract this implements.
#
# Why this exists even though it manages nothing: it is what the repository did
# before any secrets manager, and routing it through the same contract proves
# the contract is not shaped around one provider. It is also the honest answer
# for CI, where a managed secrets instance is usually not reachable, and for a
# developer who wants no infrastructure at all.
#
# Id mapping for this provider: the last segment of the id is the environment
# variable name. "shared/cdn/CDN_LINK_SIGNING_SECRET" -> $env:CDN_LINK_SIGNING_SECRET.
# Path segments are ignored, which is correct here: each service is its own
# process with its own environment, so "user/db/NPV_DB_PASSWORD" and
# "document/db/NPV_DB_PASSWORD" are simply NPV_DB_PASSWORD in each.

Set-StrictMode -Version Latest

function Resolve-NpvSecrets {
    param(
        [Parameter(Mandatory = $true)][string]$Service,
        [Parameter(Mandatory = $true)][string[]]$Ids
    )

    $result = @{}
    $missing = @()

    foreach ($id in $Ids) {
        $name = $id.Substring($id.LastIndexOf('/') + 1)
        $value = [Environment]::GetEnvironmentVariable($name)
        if ([string]::IsNullOrEmpty($value)) { $missing += $name; continue }
        $result[$id] = $value
    }

    if ($missing.Count -gt 0) {
        throw "Environment variable(s) not set for '$Service': $($missing -join ', '). Set them, or use a provider that holds the values."
    }

    $result
}
