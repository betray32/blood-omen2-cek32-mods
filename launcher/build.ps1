# Requiere JDK 17+ y Maven. Genera dist\BO2Launcher\BO2Launcher.exe (incluye su propio Java).
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

mvn -B clean package
if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación' }

Remove-Item -Recurse -Force dist, target\app -ErrorAction SilentlyContinue
New-Item -ItemType Directory target\app | Out-Null
Copy-Item target\bo2launcher-0.1.0.jar target\app\

jpackage --type app-image --name BO2Launcher --input target\app `
    --main-jar bo2launcher-0.1.0.jar --dest dist
if ($LASTEXITCODE -ne 0) { throw 'Falló jpackage' }
