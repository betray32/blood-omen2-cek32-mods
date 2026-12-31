# Packs the textures and captions made from your own copy of the game, to install them on your other PCs.
# They belong to the game's owners: keep BO2Extras.zip private.
#   -Upload  also stores it in the private repository that install.ps1 downloads from
param([switch]$Upload)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$extrasRepo = 'betray32/blood-omen2-cek32-extras'
$zip = Join-Path $root 'BO2Extras.zip'
$stage = Join-Path $env:TEMP ('bo2extras-' + [Guid]::NewGuid().ToString('N'))
try {
    foreach ($pair in @('textures\local', 'textures'), @('subtitles\local', 'subtitles\local')) {
        if (-not (Test-Path "$root\$($pair[0])")) { Write-Host "$($pair[0]) is not there; left out."; continue }
        robocopy "$root\$($pair[0])" "$stage\$($pair[1])" /E /NFL /NDL /NJH /NJS /NP | Out-Null
        if ($LASTEXITCODE -ge 8) { throw "Could not copy $($pair[0])" }
    }
    if (-not (Test-Path $stage)) { throw 'There is nothing to pack yet; see docs\make-your-own.md.' }
    Remove-Item $zip -ErrorAction SilentlyContinue
    & "$env:SystemRoot\System32\tar.exe" -a -cf $zip -C $stage (Get-ChildItem $stage).Name
    if ($LASTEXITCODE -ne 0) { throw 'Could not pack the files' }
} finally {
    Remove-Item -Recurse -Force $stage -ErrorAction SilentlyContinue
}
'{0}: {1:N0} MB' -f $zip, ((Get-Item $zip).Length / 1MB)

if ($Upload) {
    # gh writes to the error stream even when all is well.
    $ErrorActionPreference = 'Continue'
    $visibility = gh repo view $extrasRepo --json visibility --jq .visibility 2>$null
    if (-not $visibility) {
        gh repo create $extrasRepo --private --add-readme --description 'Personal files for blood-omen2-cek32-mods'
        if ($LASTEXITCODE -ne 0) { throw 'Could not create the private repository' }
        $visibility = gh repo view $extrasRepo --json visibility --jq .visibility
    }
    if ($visibility -ne 'PRIVATE') { throw "$extrasRepo is not private; nothing was uploaded." }
    gh release view extras --repo $extrasRepo *> $null
    if ($LASTEXITCODE -ne 0) { gh release create extras --repo $extrasRepo --title 'Extras' --notes 'Made from my own copy of the game.' }
    gh release upload extras $zip --repo $extrasRepo --clobber
    if ($LASTEXITCODE -ne 0) { throw 'The upload failed' }
}
