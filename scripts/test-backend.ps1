param(
    [string]$TestName
)

$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot"
$mvn = "backend\.mvn\apache-maven-3.9.9\bin\mvn.cmd"

Write-Host "Running Backend Unit & Context Tests with Java 21 LTS..." -ForegroundColor Cyan

if ($TestName) {
    & $mvn -f backend\pom.xml test "-Dtest=$TestName"
} else {
    & $mvn -f backend\pom.xml test
}
