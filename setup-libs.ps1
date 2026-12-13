$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root
New-Item -ItemType Directory -Force -Path "lib" | Out-Null

$Base = "https://repo1.maven.org/maven2"
$Files = @(
    "org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3.jar",
    "org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3-natives-windows.jar",
    "org/lwjgl/lwjgl-glfw/3.3.3/lwjgl-glfw-3.3.3.jar",
    "org/lwjgl/lwjgl-glfw/3.3.3/lwjgl-glfw-3.3.3-natives-windows.jar",
    "org/lwjgl/lwjgl-opengl/3.3.3/lwjgl-opengl-3.3.3.jar",
    "org/lwjgl/lwjgl-opengl/3.3.3/lwjgl-opengl-3.3.3-natives-windows.jar",
    "org/lwjgl/lwjgl-stb/3.3.3/lwjgl-stb-3.3.3.jar",
    "org/lwjgl/lwjgl-stb/3.3.3/lwjgl-stb-3.3.3-natives-windows.jar",
    "org/joml/joml/1.10.5/joml-1.10.5.jar"
)

foreach ($File in $Files) {
    $Name = Split-Path $File -Leaf
    $Target = Join-Path "lib" $Name
    if ((Test-Path $Target) -and ((Get-Item $Target).Length -gt 0)) {
        Write-Host "Skip $Name"
        continue
    }
    Write-Host "Download $Name"
    Invoke-WebRequest -Uri "$Base/$File" -OutFile $Target -UseBasicParsing
}
Write-Host "Libraries are ready."
