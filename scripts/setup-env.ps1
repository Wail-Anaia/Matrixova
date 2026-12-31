# Matrixova Local Environment Setup Script (PowerShell)
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  MATRIXOVA LOCAL ENVIRONMENT SETUP     " -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# Set Java 21 environment
$javaPath = "C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot"
if (Test-Path $javaPath) {
    $env:JAVA_HOME = $javaPath
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
    Write-Host "[OK] Java 21 configured: $javaPath" -ForegroundColor Green
    & java -version
} else {
    Write-Host "[WARN] Java 21 not found at $javaPath. Please ensure JDK 21 is on PATH." -ForegroundColor Yellow
}

# Create .env if missing
if (-not (Test-Path ".env")) {
    Copy-Item ".env.example" ".env"
    Write-Host "[OK] Created .env from .env.example" -ForegroundColor Green
}

Write-Host "`nSetup completed successfully." -ForegroundColor Cyan
