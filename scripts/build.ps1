$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$frontendRoot = Join-Path $projectRoot "frontend"
$backendRoot = Join-Path $projectRoot "backend"
$warPath = Join-Path $backendRoot "target\course-share.war"

Push-Location $frontendRoot
try {
    npm install
    if ($LASTEXITCODE -ne 0) { throw "npm install failed with exit code $LASTEXITCODE" }
    npm run build
    if ($LASTEXITCODE -ne 0) { throw "frontend build failed with exit code $LASTEXITCODE" }
}
finally {
    Pop-Location
}

Push-Location $backendRoot
try {
    mvn clean package
    if ($LASTEXITCODE -ne 0) { throw "Maven package failed with exit code $LASTEXITCODE" }
}
finally {
    Pop-Location
}

if (-not (Test-Path -LiteralPath $warPath)) {
    throw "WAR file was not generated: $warPath"
}

$distPath = Join-Path $frontendRoot "dist"
Push-Location $distPath
try {
    jar uf $warPath .
    if ($LASTEXITCODE -ne 0) { throw "WAR update failed with exit code $LASTEXITCODE" }
}
finally {
    Pop-Location
}

Write-Host "Build complete: $warPath"

