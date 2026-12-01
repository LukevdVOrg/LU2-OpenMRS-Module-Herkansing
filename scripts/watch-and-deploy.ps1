
# ==========================================================
# Appointment Scheduling - Automatic Build & Deploy Watcher
# ==========================================================

$ErrorActionPreference = "Stop"

# ==========================================================
# Project paths
# ==========================================================

# Script is located in: LU2-OpenMRS/scripts/
$RootDir = Split-Path $PSScriptRoot -Parent

$RepoDir = Join-Path $RootDir "openmrs-module-appointmentscheduling-master"
$ComposeDir = Join-Path $RootDir "openmrs-distro-referenceapplication"

$OmodDir = Join-Path $RepoDir "omod\target"
$CustomModulesDir = Join-Path $ComposeDir "custom-modules"

# ==========================================================
# Read environment configuration
# ==========================================================

$EnvFile = Join-Path $ComposeDir ".env"

if (-not (Test-Path $EnvFile)) {
    throw ".env file not found: $EnvFile"
}

$Env = @{}

Get-Content $EnvFile | ForEach-Object {
    $line = $_.Trim()

    if ($line -and -not $line.StartsWith("#")) {
        $parts = $line -split "=", 2

        if ($parts.Count -eq 2) {
            $Env[$parts[0].Trim()] = $parts[1].Trim()
        }
    }
}

$ModuleName = $Env["MODULE_NAME"]

if (-not $ModuleName) {
    throw "MODULE_NAME missing from .env"
}

$OmodPath = Join-Path $OmodDir $ModuleName
$StableOmodPath = Join-Path $CustomModulesDir $ModuleName

# ==========================================================
# Directories ignored by watcher
# ==========================================================

$IgnoredDirectories = @(
    "\.git\",
    "\target\",
    "\.idea\",
    "\.vscode\"
)

# ==========================================================
# Source snapshot
# ==========================================================

function Get-SourceSnapshot {

    $files = Get-ChildItem -Path $RepoDir -Recurse -File |
        Where-Object {
            $path = $_.FullName

            -not ($IgnoredDirectories | Where-Object {
                $path.Contains($_)
            })
        }

    $snapshot = @{}

    foreach ($file in $files) {
        $snapshot[$file.FullName] =
            "$($file.Length):$($file.LastWriteTimeUtc.Ticks)"
    }

    return $snapshot
}

# ==========================================================
# Build and deploy
# ==========================================================

function Build-And-Deploy {

    Write-Host "`n========================================" -ForegroundColor Cyan
    Write-Host " APPOINTMENT SCHEDULING: BUILD & DEPLOY" -ForegroundColor Cyan
    Write-Host "========================================`n" -ForegroundColor Cyan

    Push-Location $RepoDir

    try {

        # Step 1: Maven build
        Write-Host "[1/4] Running Maven build..." -ForegroundColor Yellow

        & mvn clean install

        if ($LASTEXITCODE -ne 0) {
            throw "Maven build failed."
        }

        if (-not (Test-Path $OmodPath)) {
            throw "Expected OMOD not found: $OmodPath"
        }

        # Step 2: Copy OMOD
        Write-Host "`n[2/4] Copying OMOD to custom-modules..." -ForegroundColor Yellow

        New-Item -ItemType Directory -Force -Path $CustomModulesDir |
            Out-Null

        Copy-Item -LiteralPath $OmodPath `
            -Destination $StableOmodPath -Force

        # Step 3: Restart backend
        Write-Host "`n[3/4] Restarting OpenMRS backend..." -ForegroundColor Yellow

        Push-Location $ComposeDir

        try {

            & docker compose up -d backend

            if ($LASTEXITCODE -ne 0) {
                throw "Docker backend startup failed."
            }

            # Step 4: Verify mounted file
            Write-Host "`n[4/4] Checking deployment..." -ForegroundColor Yellow

            & docker compose exec -T backend ls `
                "/openmrs/distribution/openmrs_modules/$ModuleName"

            if ($LASTEXITCODE -ne 0) {
                throw "OMOD not visible in backend container."
            }

        }
        finally {
            Pop-Location
        }

        Write-Host "`nSUCCESS: OMOD built and deployed!" -ForegroundColor Green
        Write-Host "Check OpenMRS Manage Modules for module status." -ForegroundColor Green

    }
    finally {
        Pop-Location
    }
}

# ==========================================================
# Check prerequisites
# ==========================================================

if (-not (Test-Path $RepoDir)) {
    throw "Module repository not found: $RepoDir"
}

if (-not (Test-Path $ComposeDir)) {
    throw "Reference Application not found: $ComposeDir"
}

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    throw "Maven not available in PATH."
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw "Docker not available in PATH."
}

Write-Host "Appointment Scheduling watcher started." -ForegroundColor Cyan
Write-Host "Module: $RepoDir"
Write-Host "Compose: $ComposeDir"
Write-Host "Press Ctrl+C to stop.`n"

# ==========================================================
# Initial build
# ==========================================================

Build-And-Deploy

$previousSnapshot = Get-SourceSnapshot

# ==========================================================
# Watch for source changes
# ==========================================================

while ($true) {

    Start-Sleep -Seconds 2

    $currentSnapshot = Get-SourceSnapshot
    $changed = $false

    if ($previousSnapshot.Count -ne $currentSnapshot.Count) {
        $changed = $true
    }
    else {
        foreach ($key in $currentSnapshot.Keys) {

            if (
                -not $previousSnapshot.ContainsKey($key) -or
                $previousSnapshot[$key] -ne $currentSnapshot[$key]
            ) {
                $changed = $true
                break
            }
        }
    }

    if ($changed) {

        Write-Host "`nSource change detected..." -ForegroundColor Magenta

        # Wait until editor finishes saving
        Start-Sleep -Seconds 3

        try {
            Build-And-Deploy
        }
        catch {
            Write-Host "`nERROR: $($_.Exception.Message)" -ForegroundColor Red
            Write-Host "Watcher remains active." -ForegroundColor Yellow
        }

        $previousSnapshot = Get-SourceSnapshot
    }
}
