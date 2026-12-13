$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root

Write-Host "Building ORBITA..."
& powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $Root "build.ps1")
if ($LASTEXITCODE -ne 0) { throw "Build failed." }

$Dist = Join-Path $Root "dist"
$InputDir = Join-Path $Dist "input"
if (Test-Path $Dist) { Remove-Item $Dist -Recurse -Force }
New-Item -ItemType Directory -Force -Path $InputDir | Out-Null

$Jar = Join-Path $InputDir "Orbita.jar"
$LibNames = @(Get-ChildItem "lib\*.jar" | ForEach-Object { $_.Name } | Sort-Object)
$ClassPath = $LibNames -join " "

$ManifestLines = @("Manifest-Version: 1.0", "Main-Class: orbita.Main")
$Line = "Class-Path: "
foreach ($Name in $LibNames) {
    if ($Line.Length + $Name.Length + 1 -gt 68) {
        $ManifestLines += $Line.TrimEnd()
        $Line = " " + $Name + " "
    } else {
        $Line += $Name + " "
    }
}
$ManifestLines += $Line.TrimEnd()
$ManifestLines += ""
$ManifestPath = Join-Path $Dist "manifest.txt"
[IO.File]::WriteAllLines($ManifestPath, $ManifestLines, (New-Object System.Text.UTF8Encoding($false)))

& jar cfm $Jar $ManifestPath -C "out\classes" .
if ($LASTEXITCODE -ne 0) { throw "jar failed." }
foreach ($Name in $LibNames) {
    Copy-Item (Join-Path "lib" $Name) (Join-Path $InputDir $Name) -Force
}
Copy-Item "README.md" $InputDir -Force

& jpackage --type app-image --name ORBITA --input $InputDir --main-jar "Orbita.jar" --main-class orbita.Main --dest $Dist --app-version 1.0.0 --vendor "ORBITA" --description "ORBITA space program" --java-options "-Dfile.encoding=UTF-8"
if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }

Write-Host "App image: $Dist\ORBITA"
Write-Host "Run: $Dist\ORBITA\ORBITA.exe"
