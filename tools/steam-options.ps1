# Reads and writes the launch options Steam keeps for Blood Omen 2. Used by install.ps1.
$SteamAppId = '242960'

function Get-SteamPath {
    $path = (Get-ItemProperty 'HKCU:\Software\Valve\Steam' -ErrorAction SilentlyContinue).SteamPath
    if ($path -and (Test-Path $path)) { $path.Replace('/', '\') }
}

# The settings of the account used last that has the game.
function Get-SteamConfig($steam) {
    Get-ChildItem "$steam\userdata\*\config\localconfig.vdf" -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending |
        Where-Object { (Find-SteamGame ([IO.File]::ReadAllText($_.FullName).Split("`n"))).Open -ge 0 } |
        Select-Object -First 1 -ExpandProperty FullName
}

# Line numbers of the game's opening brace and of its launch options, or -1.
function Find-SteamGame([string[]]$lines) {
    $path = New-Object Collections.Generic.List[string]
    $name = ''
    $found = @{ Open = -1; Options = -1; Value = '' }
    for ($i = 0; $i -lt $lines.Length; $i++) {
        $line = $lines[$i].Trim()
        if ($line -eq '{') {
            $path.Add($name)
            if (($path -join '/') -match "/Software/Valve/Steam/apps/$SteamAppId$") { $found.Open = $i }
        } elseif ($line -eq '}') {
            if ($path.Count) { $path.RemoveAt($path.Count - 1) }
        } elseif ($line -match '^"((?:[^"\\]|\\.)*)"(?:\s+"((?:[^"\\]|\\.)*)")?$') {
            $name = $Matches[1]
            $value = "$($Matches[2])"
            if ($name -eq 'LaunchOptions' -and ($path -join '/') -match "/Software/Valve/Steam/apps/$SteamAppId$") {
                $found.Options = $i
                $found.Value = $value.Replace('\"', '"').Replace('\\', '\')
            }
        }
    }
    $found
}

function Get-SteamOptions($config) {
    (Find-SteamGame ([IO.File]::ReadAllText($config).Split("`n"))).Value
}

# Steam must be closed: it writes this file again when it exits. A copy is kept beside it.
function Set-SteamOptions($config, $options) {
    $lines = [Collections.Generic.List[string]]([IO.File]::ReadAllText($config).Split("`n"))
    $game = Find-SteamGame $lines
    if ($game.Open -lt 0) { throw 'Steam has no settings for the game yet; open it once from Steam.' }
    $end = if ($lines[$game.Open].EndsWith("`r")) { "`r" } else { '' }
    $indent = $lines[$game.Open] -replace '\{\s*$', "`t"
    $line = $indent + "`"LaunchOptions`"`t`t`"" + $options.Replace('\', '\\').Replace('"', '\"') + '"' + $end
    if ($game.Options -ge 0) { $lines[$game.Options] = $line } else { $lines.Insert($game.Open + 1, $line) }
    Copy-Item $config "$config.bo2-backup" -Force
    [IO.File]::WriteAllText("$config.bo2-new", ($lines -join "`n"), (New-Object Text.UTF8Encoding $false))
    Move-Item "$config.bo2-new" $config -Force
}
