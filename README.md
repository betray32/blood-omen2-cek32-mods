# Blood Omen 2 — CEK32 Mods

A Windows launcher and mod pack for **Blood Omen 2: Legacy of Kain** (PC, Steam, App ID 242960):
borderless fullscreen, the built-in Spanish text, the game settings and a switch for each mod, in one window.

![CEK32 Launcher set to borderless fullscreen with Spanish text](docs/launcher-borderless.png)

## Mods in the pack

| Mod | Author | What it does | State |
|---|---|---|---|
| Re-vamped | Classic REbirth | Stops the flickering; adds borderless, widescreen and a frame limit | Confirmed in game |
| Faster blood drinking | suloku (BO2 Retuner) | Drinking takes 1-2 seconds, Kain rarely wipes his mouth, fixes the lore overflow bug | Tested on a copy of the game files; not yet confirmed in game |
| Subtitles | Grupa Polonizacyjna Nosgothica | Switches on the game's hidden caption system | Confirmed in game. **Preview:** only 13 lines of the opening area have text |
| Skip intro logos | CEK32 | Skips the three logo videos; story cutscenes are kept | Confirmed in game |

Each mod has its own switch, and a tooltip that explains it. Switching a mod off restores the original
game files. See [Credits](#credits), and [docs/mods.md](docs/mods.md) for the rules to join the pack and
the other mods reviewed.

### Subtitles

With **Subtitles** on, start a new game: the first street, Umah and the two townspeople, has captions in
the selected text language. Later scenes have none yet. The launcher also draws them a little higher
than the game does, so the black bar of cutscenes does not cut through long lines.

## Features

**Display**
- Borderless fullscreen (needs Re-vamped), window, or exclusive fullscreen (flickered on the test PC).
- Only the display modes Direct3D 8 reports for your primary display, at 60 Hz when available.
  Resolution, colour depth and refresh rate are written together.
- Frame limit (Re-vamped), texture filter, VSync, anti-aliasing and motion blur.

**Game**
- English or the official Spanish text. Voices stay in English.
- Blocking style, music and effects volume, mouse inversion.

**Convenience**
- One **PLAY** button (or Enter). Close the window or press Escape to leave without playing. Nothing
  sits in the bottom right corner, where Steam shows its overlay message.
- Finds the game in any Steam library, or asks for `bo2.exe` and remembers it.
- Backs up the original registry settings before the first change.
- Can open the game's own setup dialog.
- Shows the cover art from your local Steam library.

## Status

| Feature | State |
|---|---|
| Launching from Steam | Confirmed in game |
| Spanish text | Confirmed in game |
| Flickering fix | Confirmed with Re-vamped in windowed mode |
| Window mode | Confirmed in game |
| Skipping intro logos | Confirmed in game |
| Subtitles (opening area) | Confirmed in game |
| Mod switches | Confirmed in game |
| Faster blood drinking, game settings, raised caption height | Built and unit tested; not yet confirmed in game |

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

Setting a valid video mode was not enough on the test PC; what worked was
[Re-vamped](https://classicrebirth.com/index.php/blood-omen-2-re-vamped/) in windowed mode.
The launcher includes it: leave **Re-vamped** on and choose **Borderless fullscreen** or
**Window**. Switching it off removes it from the game folder.

## Credits

**[Blood Omen 2: Re-vamped](https://classicrebirth.com/index.php/blood-omen-2-re-vamped/)** (v1.0.0)
is the work of **[Classic REbirth](https://classicrebirth.com/) (Gemini)**. All credit for the patch
is theirs: borderless and windowed modes, adaptive widescreen, Direct3D 8 to 9 support, SMAA, frame
rate options and fixes for crashes in the digital releases. This launcher only ships and installs it.

- It is included unmodified in [`third_party/revamped`](third_party/revamped/NOTICE.md).
- It is licensed under [CC BY-NC-ND 4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/):
  attribution required, no commercial use, no modified copies.
- Get the latest version from [its official page](https://classicrebirth.com/index.php/download/re-vamped-dll/).
- Re-vamped builds on [Direct3D8to9](https://github.com/crosire/d3d8to9).

**[Blood Omen 2 PL](https://github.com/Grupa-Polonizacyjna-Nosgothica/blood-omen-2-pl)** by
**Grupa Polonizacyjna Nosgothica** (MIT) found the caption system hidden in the PC game and made the
patch that switches it on. The PC game has the captions code but no text, so every line has to be
written. The launcher applies their patch, included unmodified in
[`third_party/blood-omen-2-pl`](third_party/blood-omen-2-pl/NOTICE.md). The English text of the opening
scene is also theirs.

**[Blood Omen 2 Retuner](https://github.com/suloku/BO2_patcher)** by **suloku** (GPL-3.0) is the source of
faster blood drinking, which is its "Faster Sucking" preset. The launcher applies the same values from a
small list generated for the retail PC game; the Retuner program is not included. The list and the script
that generates it are under the GPL-3.0, in [`third_party/retuner`](third_party/retuner/NOTICE.md).
For the other presets, use the original program.

This project is not affiliated with or endorsed by any of these authors.

## Uninstall

1. Switch every mod off, choose **English (original)** and press Play once. This restores the game files.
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

## Game files the launcher changes

| Switch or setting | Change | Undone by |
|---|---|---|
| Re-vamped | Adds its files to the game folder | Switching it off |
| Faster blood drinking | Values in `.big` files | Switching it off |
| Subtitles | Patches `bo2.exe` (copy kept as `bo2.exe.original`), adds `DATA\texts`, moves the caption height in `DATA\Code.big` | Switching it off |
| Skip intro logos | Three video names in `DATA\game.erg` | Switching it off |
| Text language | Two names in `DATA\Code.big` | Choosing English |

Steam's *Verify integrity of game files* also restores the original game files.

## Spanish text

The Steam release already ships the Spanish translation inside `DATA/Code.big`, but always asks for
English. The launcher swaps the names `english` and `spanish` in that file's symbol list (same length).
Choosing English swaps them back. No game data is stored in this repository.

## Custom cover

Put `cover.jpg` or `cover.png` next to `BO2Launcher.exe`. The screenshots in `docs/` show the
Steam library artwork; no other game artwork is stored in this repository.

## Known limitations

- Widescreen comes from Re-vamped; without it the image is stretched.
- Subtitles cover 13 lines so far; about 1,400 spoken lines remain. They need the known `bo2.exe`
  (SHA-256 `4abee85a…9ade`, shared by the Steam and GOG releases); other versions are left untouched.
- The game writes the speaker's name beside the last line of a caption, not the first.
- Only the primary display is considered.
- `ModeID` is written as the Direct3D 8 mode index. This is inferred, not documented.

## Development

    cd launcher
    mvn package

See [SPECIFICATION.md](SPECIFICATION.md) for the project goals.

## License

The code and documentation are released under the [MIT License](LICENSE).

The license does not cover Blood Omen 2 or its artwork (including what appears in the screenshots),
Re-vamped (CC BY-NC-ND 4.0), the Retuner files (GPL-3.0) or the subtitle patch (MIT). Those belong to their
respective owners, see [Credits](#credits). This project is not affiliated with them.
