# Deja Blood Omen 2 en 2560x1440. Respalda antes el registro. Cierra el juego antes de usarlo.
$ErrorActionPreference = 'Stop'
$root = 'HKCU\Software\Crystal Dynamics\Blood Omen 2'
$psRoot = 'HKCU:\Software\Crystal Dynamics\Blood Omen 2'

$key = $null
if (Test-Path $psRoot) {
    $key = @(Get-Item $psRoot) + @(Get-ChildItem $psRoot -Recurse) |
        Where-Object { $_.GetValueNames() -contains 'ScreenWidth' } | Select-Object -First 1
}
if (-not $key) { throw 'No encuentro la configuración del juego. Ábrelo una vez (bo2.exe -setup) y repite.' }

$backup = Join-Path $env:LOCALAPPDATA 'BO2Launcher\video-original.reg'
if (-not (Test-Path $backup)) {
    New-Item -ItemType Directory -Force (Split-Path $backup) | Out-Null
    reg export $root $backup /y | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo respaldar el registro' }
}

reg add $key.Name /v ScreenWidth /t REG_DWORD /d 2560 /f | Out-Null
reg add $key.Name /v ScreenHeight /t REG_DWORD /d 1440 /f | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'No se pudo escribir la resolución' }

Write-Host "Listo: 2560x1440. Copia de seguridad en $backup"
Write-Host "Para volver atrás: reg import `"$backup`""
