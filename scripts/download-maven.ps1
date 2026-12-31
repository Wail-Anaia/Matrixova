$ErrorActionPreference = "Stop"
$zipPath = "backend\.mvn\apache-maven-3.9.9-bin.zip"
$extractDir = "backend\.mvn"
$mvnCmd = "backend\.mvn\apache-maven-3.9.9\bin\mvn.cmd"

if (-not (Test-Path $mvnCmd)) {
    Write-Host "Downloading Apache Maven 3.9.9 from Maven Central..." -ForegroundColor Cyan
    $client = New-Object System.Net.WebClient
    $client.DownloadFile("https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip", $zipPath)
    Write-Host "Extracting Apache Maven 3.9.9..." -ForegroundColor Cyan
    Expand-Archive -Path $zipPath -DestinationPath $extractDir -Force
    Remove-Item $zipPath -Force
    Write-Host "Maven 3.9.9 ready." -ForegroundColor Green
} else {
    Write-Host "Maven 3.9.9 already exists." -ForegroundColor Green
}
