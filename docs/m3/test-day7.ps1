# Run from any directory with PowerShell 7. Requires JDK 25, Maven and installed frontend dependencies.
$ErrorActionPreference = 'Stop'
$root = Resolve-Path "$PSScriptRoot/../.."
Push-Location "$root/backend"
try {
    mvn.cmd -B test '-Dtest=com.aicte.smartverify.anomaly.**.*Test'
    if ($LASTEXITCODE) { throw 'M3 backend tests failed' }
    Set-Location "$root/frontend"
    npm.cmd run build
    if ($LASTEXITCODE) { throw 'Frontend build failed' }
    node --test tests/anomalyReview.test.js tests/geminiBoundary.test.js
    if ($LASTEXITCODE) { throw 'M3 frontend tests failed' }
} finally {
    Pop-Location
}
