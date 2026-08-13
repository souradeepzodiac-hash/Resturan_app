$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (Test-Path "C:\Program Files\Java\jdk-21") {
    $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
} elseif (-not $env:JAVA_HOME) {
    throw "Set JAVA_HOME to a JDK 17+ that includes jpackage."
}
$env:PATH = "$env:JAVA_HOME\bin;" + $env:PATH

$mvn = "C:\Program Files\NetBeans-18\netbeans\java\maven\bin\mvn.cmd"
if (-not (Test-Path $mvn)) {
    $mvn = "mvn"
}

& $mvn -DskipTests package
if ($LASTEXITCODE -ne 0) { throw "Maven package failed" }

$dist = Join-Path $root "dist"
if (Test-Path $dist) { Remove-Item $dist -Recurse -Force }
New-Item -ItemType Directory -Path $dist | Out-Null

$icon = Join-Path $root "src\main\resources\icons\app.ico"
$iconArgs = @()
if (Test-Path $icon) { $iconArgs = @("--icon", $icon) }

$common = @(
    "--name", "TheGoldenFork",
    "--app-version", "1.0.0",
    "--vendor", "The Golden Fork",
    "--description", "Restaurant Management System",
    "--input", (Join-Path $root "target"),
    "--main-jar", "restaurant-management.jar",
    "--main-class", "com.restaurant.Main",
    "--dest", $dist
) + $iconArgs

& jpackage --type app-image @common
if ($LASTEXITCODE -ne 0) { throw "jpackage app-image failed" }

try {
    & jpackage --type msi @common --win-menu --win-shortcut --win-dir-chooser
} catch {
    Write-Host "MSI packaging skipped (WiX may be missing). The app-image in dist\TheGoldenFork still runs."
}

Write-Host "Packaged application is in $dist"
