# Sets Blood Omen 2 to 2560x1440, 32-bit colour, 60 Hz. Backs up the registry first.
# Close the game before running it.
$ErrorActionPreference = 'Stop'
$root = 'HKCU\Software\Crystal Dynamics\Blood Omen 2'
if (Get-Process bo2 -ErrorAction SilentlyContinue) { throw 'Close the game first.' }
if (-not (Test-Path "Registry::$($root -replace '^HKCU', 'HKEY_CURRENT_USER')")) {
    throw 'No game settings found. Run the game once (bo2.exe -setup) and try again.'
}

$ps32 = "$env:WINDIR\SysWOW64\WindowsPowerShell\v1.0\powershell.exe"
$modes = & $ps32 -NoProfile -ExecutionPolicy Bypass -File "$PSScriptRoot\..\launcher\src\main\resources\d3d8-modes.ps1"
$mode = $modes | ForEach-Object { , ($_ -split ' ') } |
    Where-Object { $_[1] -eq '2560' -and $_[2] -eq '1440' -and $_[3] -eq '60' } | Select-Object -First 1
if (-not $mode) { throw 'The primary display does not offer 2560x1440 at 60 Hz.' }

$backup = Join-Path $env:LOCALAPPDATA 'BO2Launcher\video-original.reg'
if (-not (Test-Path $backup)) {
    New-Item -ItemType Directory -Force (Split-Path $backup) | Out-Null
    reg export $root $backup /y | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not back up the registry' }
}

$values = @{ ModeID = $mode[0]; ScreenWidth = $mode[1]; ScreenHeight = $mode[2]; RefreshRate = $mode[3]; ScreenDepth = $mode[4] }
foreach ($name in $values.Keys) {
    reg add $root /v $name /t REG_DWORD /d $values[$name] /f | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "Could not write $name" }
}
reg query $root /v ScreenWidth
reg query $root /v ScreenHeight
Write-Host "Done. Backup: $backup"
Write-Host "To undo: reg import `"$backup`""
