# Blood Omen 2 — CEK32 Mods

A Windows launcher to run **Blood Omen 2: Legacy of Kain** (PC, Steam, App ID 242960) comfortably on
modern hardware: borderless fullscreen, the built-in Spanish text and the game settings in one window.

![CEK32 Launcher set to borderless fullscreen with Spanish text](docs/launcher-borderless.png)

## Features

**Display**
- Borderless fullscreen (needs Re-vamped), window, or exclusive fullscreen (flickered on the test PC).
- Only the display modes Direct3D 8 reports for your primary display, at 60 Hz when available.
  Resolution, colour depth and refresh rate are written together.
- Frame limit (Re-vamped), texture filter, VSync, anti-aliasing and motion blur.

**Game**
- English or the official Spanish text. Voices stay in English.
- Blocking style, music and effects volume, mouse inversion.
- Skips the three logo videos at startup. Story cutscenes are kept.

**Convenience**
- Finds the game in any Steam library, or asks for `bo2.exe` and remembers it.
- Backs up the original registry settings before the first change.
- Can open the game's own setup dialog.
- Shows the cover art from your local Steam library.

![CEK32 Launcher set to window mode with English text](docs/launcher-window.png)

## Status

| Feature | State |
|---|---|
| Launching from Steam | Confirmed in game |
| Spanish text | Confirmed in game |
| Flickering fix | Confirmed with Re-vamped in windowed mode |
| Window mode, game settings, skipping logos | Built and unit tested; not yet confirmed in game |

Confirmed on one PC: Windows 11, GeForce RTX 5070, several monitors, 2560×1440 primary display.
The meaning of each settings number is inferred from the game's menus. Gamma and mouse sensitivity
stay in the in-game menu.

## Requirements

- Windows 10 or 11
- Blood Omen 2 installed through Steam, run at least once
- To build: JDK 17+ and Maven

## Install

1. Build the `BO2Launcher` folder: `powershell -ExecutionPolicy Bypass -File launcher\build.ps1`
   (output in `launcher\dist\BO2Launcher`). The repository's GitHub Actions workflow builds it too,
   when Actions is available for the account.
2. Copy the folder somewhere permanent, for example `C:\Games\BO2Launcher`.
3. In Steam: right-click Blood Omen 2 → **Properties → General → Launch options**:

       "C:\Games\BO2Launcher\BO2Launcher.exe" %command%

4. Press **Play** in Steam.

You can also run `BO2Launcher.exe` directly, without Steam launch options.

## Fixing screen flickering

Setting a valid video mode was not enough on the test PC. What worked:

1. Download Re-vamped from [its author's page](https://classicrebirth.com/index.php/download/re-vamped-dll/)
   (tested with v1.0.0). It is not included in this repository.
2. Extract `d3d8.dll` next to `bo2.exe`.
3. In the launcher, choose **Borderless fullscreen** or **Window**.

To undo, delete `d3d8.dll` and choose **Exclusive fullscreen**.
Re-vamped also adds adaptive widescreen and frame rate options.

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

Put `cover.jpg` or `cover.png` next to `BO2Launcher.exe`. The screenshots in `docs/` show the
Steam library artwork; no other game artwork is stored in this repository.

## Known limitations

- The launcher sets the video mode but does not fix aspect ratio or install Re-vamped.
- No subtitles. No subtitle system was found in the game files, and no mod that adds one.
- Only the primary display is considered.
- `ModeID` is written as the Direct3D 8 mode index. This is inferred, not documented.

## Development

    cd launcher
    mvn package

See [SPECIFICATION.md](SPECIFICATION.md) for the project goals.

## License

The code and documentation are released under the [MIT License](LICENSE).

The license does not cover Blood Omen 2, its artwork (including what appears in the screenshots) or
Re-vamped; those belong to their respective owners. This project is not affiliated with them.
