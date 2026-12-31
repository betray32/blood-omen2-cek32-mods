# Installs or updates the launcher on this PC. Needs no Java or Maven: it downloads the latest release.
#   -Target   where to install; by default where it already is, or C:\Games\BO2Launcher
#   -Package  a BO2Launcher.zip to use instead of downloading it
#   -Extras   a BO2Extras.zip with textures and captions made from your own game (tools\pack-extras.ps1)
#   -FilesOnly  no shortcut, no Steam settings, and the launcher is not opened
param([string]$Target, [string]$Package, [string]$Extras, [switch]$FilesOnly)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$repo = 'betray32/blood-omen2-cek32-mods'
# Private: only its owner can download from it. Everyone else makes their own (see README).
$extrasRepo = 'betray32/blood-omen2-cek32-extras'
$tar = Join-Path $env:SystemRoot 'System32\tar.exe'
$shortcut = Join-Path ([Environment]::GetFolderPath('Desktop')) 'Blood Omen 2 Launcher.lnk'

. "$PSScriptRoot\tools\steam-options.ps1"

function Find-Installed {
    if (Test-Path $shortcut) {
        $exe = (New-Object -ComObject WScript.Shell).CreateShortcut($shortcut).TargetPath
        if ($exe -and (Test-Path $exe)) { return Split-Path $exe }
    }
    $steam = Get-SteamPath
    $config = if ($steam) { Get-SteamConfig $steam }
    if ($config -and (Get-SteamOptions $config) -match '^"(.+)\\BO2Launcher\.exe"') {
        if (Test-Path "$($Matches[1])\BO2Launcher.exe") { return $Matches[1] }
    }
}

function Expand-Zip($zip, $to) {
    New-Item -ItemType Directory -Force $to | Out-Null
    & $tar -xf $zip -C $to
    if ($LASTEXITCODE -ne 0) { throw "Could not unpack $zip" }
}

function Copy-Folder($from, $to, [switch]$Exact) {
    $mode = if ($Exact) { '/MIR' } else { '/E' }
    robocopy $from $to $mode /R:2 /W:1 /NFL /NDL /NJH /NJS /NP | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "Could not copy to $to" }
}

if (-not $Target) { $Target = Find-Installed }
if (-not $Target) { $Target = 'C:\Games\BO2Launcher' }
$Target = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Target)
if (Get-Process BO2Launcher, bo2 -ErrorAction SilentlyContinue) { throw 'Close the launcher and the game first.' }

$work = Join-Path $env:TEMP ('bo2install-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory $work | Out-Null
try {
    # The launcher.
    if (-not $Package) {
        $Package = "$work\BO2Launcher.zip"
        Write-Host 'Downloading the launcher...'
        try {
            Invoke-WebRequest "https://github.com/$repo/releases/latest/download/BO2Launcher.zip" -OutFile $Package -UseBasicParsing
        } catch {
            throw "Could not download the launcher: $($_.Exception.Message)`nYou can build it instead: launcher\build.ps1"
        }
    }
    Expand-Zip $Package "$work\launcher"
    $new = "$work\launcher\BO2Launcher"
    if (-not (Test-Path "$new\BO2Launcher.exe")) { throw "$Package does not contain the launcher." }

    # Textures and captions: a file given or beside this script, those made in this folder, or the private release.
    $extrasFolder = $null
    if (-not $Extras -and (Test-Path "$PSScriptRoot\BO2Extras.zip")) { $Extras = "$PSScriptRoot\BO2Extras.zip" }
    $made = (Test-Path "$PSScriptRoot\textures\local") -or (Test-Path "$PSScriptRoot\subtitles\local")
    $have = (Test-Path "$Target\textures\d3d9.dll") -and (Test-Path "$Target\subtitles\local")
    if (-not $Extras -and -not $made -and -not $have -and (Get-Command gh -ErrorAction SilentlyContinue)) {
        # A failure here only means there is no access; Windows PowerShell must not stop at gh's messages.
        $ErrorActionPreference = 'Continue'
        gh release view extras --repo $extrasRepo *> $null
        if ($LASTEXITCODE -eq 0) {
            Write-Host 'Downloading your textures and captions (this takes a while)...'
            gh release download extras --repo $extrasRepo --pattern BO2Extras.zip --dir $work
            if ($LASTEXITCODE -eq 0) { $Extras = "$work\BO2Extras.zip" }
        }
        $ErrorActionPreference = 'Stop'
    }
    if ($Extras) {
        Expand-Zip $Extras "$work\extras"
        $extrasFolder = "$work\extras"
    }

    Write-Host "Installing in $Target"
    # Exact copies of the program itself; anything of yours in the folder, such as cover.jpg, stays.
    foreach ($part in 'app', 'runtime') { Copy-Folder "$new\$part" "$Target\$part" -Exact }
    Copy-Folder $new $Target
    if ($extrasFolder) { Copy-Folder $extrasFolder $Target }
    elseif ($made) {
        foreach ($pair in @('textures\local', 'textures'), @('subtitles\local', 'subtitles\local')) {
            if (Test-Path "$PSScriptRoot\$($pair[0])") { Copy-Folder "$PSScriptRoot\$($pair[0])" "$Target\$($pair[1])" }
        }
    }
} finally {
    Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue
}

Write-Host 'The launcher is installed.' -ForegroundColor Green
if (-not (Test-Path "$Target\textures\d3d9.dll") -or -not (Test-Path "$Target\subtitles\local")) {
    Write-Host 'Sharper textures or the full captions are not included; the rest works without them.' -ForegroundColor Yellow
    Write-Host 'If you have a BO2Extras.zip, put it beside install.cmd and run it again.'
}
if ($FilesOnly) { return }

$link = (New-Object -ComObject WScript.Shell).CreateShortcut($shortcut)
$link.TargetPath = "$Target\BO2Launcher.exe"
$link.WorkingDirectory = $Target
$link.Save()
Write-Host 'There is a shortcut on your desktop: Blood Omen 2 Launcher.'

# Steam: done here if the player agrees, otherwise explained.
$options = "`"$Target\BO2Launcher.exe`" %command%"
$steam = Get-SteamPath
$config = if ($steam) { Get-SteamConfig $steam }
$current = if ($config) { Get-SteamOptions $config } else { '' }
if ($steam -and $current -ne $options) {
    $done = $false
    # Options of the player's own are not replaced.
    if ($config -and (-not $current -or $current -match 'BO2Launcher\.exe')) {
        Write-Host ''
        Write-Host 'Steam can open the launcher when you press Play. To set that up, Steam has to close for a moment.'
        if ((Read-Host 'Set it up now? (Y/N)') -match '^\s*[ys]') {
            try {
                $open = [bool](Get-Process steam -ErrorAction SilentlyContinue)
                if ($open) {
                    & "$steam\steam.exe" -shutdown
                    for ($i = 0; $i -lt 30 -and (Get-Process steam -ErrorAction SilentlyContinue); $i++) { Start-Sleep 1 }
                    if (Get-Process steam -ErrorAction SilentlyContinue) { throw 'Steam did not close.' }
                }
                Set-SteamOptions $config $options
                $done = $true
                Write-Host 'Steam is set up.' -ForegroundColor Green
            } catch {
                Write-Host "Steam could not be set up: $($_.Exception.Message)" -ForegroundColor Yellow
            }
            if ($open) { Start-Process "$steam\steam.exe" }
        }
    }
    if (-not $done) {
        Set-Clipboard $options
        Write-Host ''
        Write-Host 'To open it from Steam: right-click Blood Omen 2 > Properties > General > Launch options,'
        Write-Host 'and paste this (already copied):'
        Write-Host "  $options"
    }
}

Write-Host ''
Write-Host 'Opening the launcher: confirm where your game is, choose your options and press PLAY.'
Start-Process "$Target\BO2Launcher.exe" -WorkingDirectory $Target
