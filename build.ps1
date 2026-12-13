$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root

if (-not (Test-Path "lib")) {
    throw "Folder lib not found. Run setup-libs.ps1 or restore the libraries."
}
$Libs = (Get-ChildItem -Path "lib\*.jar" | ForEach-Object { $_.FullName }) -join ";"
$Sources = @(Get-ChildItem -Path "src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
if ($Sources.Count -eq 0) {
    throw "No Java sources found in src."
}
New-Item -ItemType Directory -Force -Path "out\classes" | Out-Null

Write-Host "Compiling ORBITA (Java 17)..."
& javac --release 17 -encoding UTF-8 -cp $Libs -d "out\classes" $Sources
if ($LASTEXITCODE -ne 0) {
    throw "Compilation failed."
}
Write-Host "Build complete. Run run.cmd or .\run.ps1"
