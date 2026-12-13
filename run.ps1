$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root

if (-not (Test-Path "out\classes\orbita\Main.class")) {
    & (Join-Path $Root "build.ps1")
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

& java "-Dfile.encoding=UTF-8" -cp "out\classes;lib\*" orbita.Main @args
