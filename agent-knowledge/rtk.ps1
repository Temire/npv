# Explicit local launcher. Never pass secrets as command arguments.
$ErrorActionPreference = 'Stop'
$toolRoot = Join-Path $PSScriptRoot '../.agent-tools/rtk'
$previousDb = $env:RTK_DB_PATH
try {
    $env:RTK_DB_PATH = Join-Path $toolRoot 'usage.db'
    & (Join-Path $toolRoot 'rtk.exe') @args
    $toolExit = $LASTEXITCODE
} finally {
    $env:RTK_DB_PATH = $previousDb
}
exit $toolExit
