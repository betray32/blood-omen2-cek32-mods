# Needs JDK 17+ and Maven. Builds dist\BO2Launcher\BO2Launcher.exe (bundles its own Java).
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

mvn -B clean package
if ($LASTEXITCODE -ne 0) { throw 'Build failed' }

Remove-Item -Recurse -Force dist, target\app -ErrorAction SilentlyContinue
New-Item -ItemType Directory target\app | Out-Null
Copy-Item target\bo2launcher-0.1.0.jar target\app\

jpackage --type app-image --name BO2Launcher --input target\app `
    --main-jar bo2launcher-0.1.0.jar --icon icon.ico --dest dist
if ($LASTEXITCODE -ne 0) { throw 'jpackage failed' }

# Re-vamped by Classic REbirth (CC BY-NC-ND 4.0), shipped unmodified with its license.
New-Item -ItemType Directory dist\BO2Launcher\revamped | Out-Null
Copy-Item ..\third_party\revamped\* dist\BO2Launcher\revamped\

# Caption texts, and the subtitle patch by Grupa Polonizacyjna Nosgothica (MIT) with its license.
Copy-Item -Recurse ..\subtitles dist\BO2Launcher\subtitles
Copy-Item ..\third_party\blood-omen-2-pl\* dist\BO2Launcher\subtitles\

# "Faster Sucking" preset of Blood Omen 2 Retuner by suloku (GPL-3.0) with its license and source.
Copy-Item -Recurse ..\third_party\retuner dist\BO2Launcher\retuner

# Experimental textures, only if they were made on this PC.
$dll = '..\textures\local\d3d9.dll'
if ((Test-Path $dll) -and -not (Select-String -Path $dll -Pattern 'cek32-textures' -SimpleMatch -Quiet)) {
    throw 'textures\local\d3d9.dll does not carry its name, so the launcher would not recognise it'
}
if (Test-Path ..\textures\local) { Copy-Item -Recurse ..\textures\local dist\BO2Launcher\textures }
