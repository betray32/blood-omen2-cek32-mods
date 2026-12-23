# Blood Omen 2 — CEK32 Mods

A small Windows launcher and tools to run **Blood Omen 2: Legacy of Kain** (PC, Steam, App ID 242960)
comfortably on modern hardware.

## Status

| Feature | State |
|---|---|
| Launcher from Steam | Confirmed working in game |
| Spanish text | Confirmed working in game |
| Screen flickering | Gone with Re-vamped in windowed mode, see [below](#fixing-screen-flickering) |
| Game detection | Works with multiple Steam libraries, asks for `bo2.exe` otherwise |

Confirmed on one PC: Windows 11, GeForce RTX 5070, several monitors, 2560×1440 primary display.

## Fixing screen flickering

Setting a valid video mode was not enough on the test PC. What worked:

1. Download Re-vamped from [its author's page](https://classicrebirth.com/index.php/download/re-vamped-dll/)
   (tested with v1.0.0). It is not included in this repository.
2. Extract `d3d8.dll` next to `bo2.exe`.
3. Switch the game to windowed mode. At your desktop resolution Re-vamped shows it as a borderless window:

       reg add "HKCU\Software\Crystal Dynamics\Blood Omen 2" /v Windowed /t REG_DWORD /d 1 /f

To undo, delete `d3d8.dll` and run the same command with `/d 0`.
Re-vamped also adds adaptive widescreen and frame rate options.

## Features

- Finds the game in any Steam library. If it cannot, it asks you to select `bo2.exe` and remembers it.
- Offers only the display modes Direct3D 8 reports for your primary display, at 60 Hz when available.
- Writes resolution, colour depth and refresh rate together. A leftover unsupported mode
  (for example 16-bit at 56 Hz) can make the screen flicker.
- Backs up the original registry settings before the first change.
- Switches the on-screen text between English and the official Spanish translation. Voices stay in English.
- Display mode: borderless fullscreen (needs Re-vamped), window, or exclusive fullscreen, which
  flickered on the test PC. Window mode uses a resolution smaller than the desktop. Not yet confirmed
  from the launcher.
- Changes the game settings from a two-panel window: frame limit (Re-vamped), texture filter, VSync,
  anti-aliasing, motion blur, blocking style, music and effects volume, and mouse inversion.
  The meaning of each registry number is inferred from the game's menus and not yet confirmed in game.
  Gamma and mouse sensitivity stay in the in-game menu.
- Skips the three logo videos at startup, by renaming the `LogoMovie` keys in `DATA/game.erg`
  (reversible; story cutscenes are kept; not yet confirmed in game).
- Can open the game's own setup dialog with its extended options.
- Shows the cover art from your local Steam library.

## Requirements

- Windows 10 or 11
- Blood Omen 2 installed through Steam, run at least once
- To build: JDK 17+ and Maven

## Install

1. Get the `BO2Launcher` folder, either way:
   - GitHub **Actions → launcher → latest run → Artifacts → BO2Launcher-windows**, or
   - build it: `powershell -ExecutionPolicy Bypass -File launcher\build.ps1`
     (output in `launcher\dist\BO2Launcher`).
2. Copy the folder somewhere permanent, for example `C:\Games\BO2Launcher`.
3. In Steam: right-click Blood Omen 2 → **Properties → General → Launch options**:

       "C:\Games\BO2Launcher\BO2Launcher.exe" %command%

4. Press **Play** in Steam.

You can also run `BO2Launcher.exe` directly, without Steam launch options.

## Uninstall

1. Choose **English (original)** and press Play once, which switches the game text back.
2. Remove the Steam launch option and delete the launcher folder.
3. Optional: restore your old video settings:

       reg import "%LOCALAPPDATA%\BO2Launcher\video-original.reg"

## 1440p without the launcher

Close the game, then run from the repository folder:

    powershell -ExecutionPolicy Bypass -File tools\set-1440p.ps1

It sets 2560×1440, 32-bit colour, 60 Hz.

## Where things are stored

| What | Location |
|---|---|
| Game video settings | `HKCU\Software\Crystal Dynamics\Blood Omen 2` |
| Registry backup and preferences | `%LOCALAPPDATA%\BO2Launcher` |

## Spanish text

The Steam release already ships the Spanish translation inside `DATA/Code.big`, but always asks for
English. The launcher swaps the names `english` and `spanish` in that file's symbol list (same length,
nothing else changes). Choosing English swaps them back; Steam's *Verify integrity of game files* also
restores it. No game data is stored in this repository.

## Custom cover

Put `cover.jpg` or `cover.png` next to `BO2Launcher.exe`. No game artwork is stored in this repository.

## Known limitations

- The launcher sets the video mode but does not fix aspect ratio or install Re-vamped.
- No subtitles. No subtitle system was found in the game files, and no mod that adds one.
- Only the primary display is considered.
- `ModeID` is written as the Direct3D 8 mode index. This is inferred, not documented.

## Development

    cd launcher
    mvn package

See [SPECIFICATION.md](SPECIFICATION.md) for the project goals.
