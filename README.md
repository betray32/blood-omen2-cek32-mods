<p align="center">
  <img src="launcher/src/main/resources/dev/cek32/bo2launcher/icon.png" alt="CEK32 Launcher icon" width="128">
</p>

<h1 align="center">Blood Omen 2 — CEK32 Mods</h1>

<p align="center">
  A launcher and mod pack for <b>Blood Omen 2: Legacy of Kain</b> on Steam.<br>
  <b>Subtitles in English and Spanish</b>, no more flickering, borderless fullscreen and one switch per mod.
</p>

<p align="center">
  <img src="docs/launcher.png" alt="CEK32 Launcher: artwork on the left, one switch per mod on the right" width="820">
</p>

<p align="center">
  <img src="docs/subtitles.jpg" alt="Kain speaking in the game, with a Spanish subtitle" width="820"><br>
  <sub>Spanish subtitles and sharper textures in game</sub>
</p>

## Quick start

You need Windows 10 or 11 and Blood Omen 2 from Steam, opened at least once. No Java, no compiling.

1. **[Download this project](https://github.com/betray32/blood-omen2-cek32-mods/archive/refs/heads/main.zip)** and
   extract the ZIP, or `git clone` it.
2. Double-click **`install.cmd`**. It installs the launcher, adds a desktop shortcut and offers to set up Steam.
3. Confirm where your game is, choose your options and press **PLAY**.

Every change can be undone from the launcher, and your saves are never touched unless you ask.

## Tutorials

| I want to… | Read |
|---|---|
| Install step by step, set up Steam, update or uninstall | [Installing](docs/install.md) |
| Take everything to another PC | [Another PC](docs/install.md#another-pc-with-your-textures-and-captions) |
| Know what each option does and changes | [Using the launcher](docs/launcher.md) |
| See Xbox or PlayStation buttons in the hints | [Text & buttons](docs/launcher.md#text--buttons) |
| Get the full subtitles and the sharper textures | [Making them](docs/make-your-own.md) |
| Fix a problem | [Troubleshooting](docs/troubleshooting.md) |

## What you get

| | Author | What it does | Included | Tested in game |
|---|---|---|---|---|
| Re-vamped | Classic REbirth | No flickering; borderless, widescreen, frame limit | Yes | ✅ |
| Subtitles | Grupa Polonizacyjna Nosgothica (engine), CEK32 (new lines) | English and Spanish captions for the story and boss fights | Opening scene; [the rest is made from your game](docs/make-your-own.md#subtitles) | ✅ |
| Spanish text | The game's own | Menus and on-screen text in the official Spanish | Yes | Partly |
| Button hints | CEK32 | "Press Ⓧ to jump" instead of "press jump to jump", for Xbox and PlayStation, in English and Spanish | Yes | Not yet |
| Skip intro logos | CEK32 | Goes straight to the menu | Yes | ✅ |
| Faster blood drinking | suloku | Drinking takes 1-2 seconds, Kain rarely wipes his mouth | Yes | Not yet |
| Sharper textures and letters | CEK32 | The game's own, at a higher resolution. Experimental | [Made from your game](docs/make-your-own.md#sharper-textures-and-letters) | Opening levels |

It also sets the resolution, volume and the game's other options, and keeps copies of your saves. Voices stay in English.

<p align="center">
  <img src="docs/launcher-text.png" alt="The Text and buttons tab: button hints for Xbox or PlayStation, and subtitles" width="820">
</p>

| Original | Sharper |
|---|---|
| ![A stone yard with the original, blurry textures](docs/textures-original.jpg) | ![The same yard with clearer stone, rivets and cobbles](docs/textures-sharper.jpg) |
| ![The game's letters, blurry](docs/letters-original.png) | ![The same letters with crisp edges](docs/letters-sharper.png) |

## Good to know

- Tested on one PC: Windows 11, GeForce RTX 5070, several monitors. Only the primary display is used.
- Most subtitles were written by speech recognition: expect mistakes, and most areas are still to be checked in game.
- The game writes the speaker's name beside the last line of a caption, and long speeches show as one block.
- Subtitles only accept the `bo2.exe` sold on Steam and GOG.

## Development

- `launcher\build.ps1` builds `launcher\dist\BO2Launcher`, with JDK 17+ and Maven. `cd launcher && mvn package` runs the tests.
- `install.ps1 -Package <zip>` installs a package without downloading it; the file explains its other options.
- Pushing a tag such as `v0.1.1` builds and publishes the package that `install.cmd` downloads.
- [Mods reviewed and rules to join the pack](docs/mods.md) · [Project goals](SPECIFICATION.md)

## Credits

All the credit for these mods goes to their authors. This project is not affiliated with or endorsed by them.

- **[Blood Omen 2: Re-vamped](https://classicrebirth.com/index.php/blood-omen-2-re-vamped/)** v1.0.0 by
  **[Classic REbirth](https://classicrebirth.com/) (Gemini)**, built on
  [Direct3D8to9](https://github.com/crosire/d3d8to9). Included unmodified under
  [CC BY-NC-ND 4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/): attribution, no commercial use, no
  modified copies. [Notice](third_party/revamped/NOTICE.md) ·
  [Latest version](https://classicrebirth.com/index.php/download/re-vamped-dll/)
- **[Blood Omen 2 PL](https://github.com/Grupa-Polonizacyjna-Nosgothica/blood-omen-2-pl)** by
  **Grupa Polonizacyjna Nosgothica** (MIT): the subtitle patch and the English text of the opening scene. The transcription and Spanish translation of
  the other lines are CEK32's work.
  [Notice](third_party/blood-omen-2-pl/NOTICE.md)
- **[Blood Omen 2 Retuner](https://github.com/suloku/BO2_patcher)** by **suloku** (GPL-3.0): the values of its
  "Faster Sucking" preset. [Notice](third_party/retuner/NOTICE.md)

## License

Code and documentation: [MIT](LICENSE). It does not cover Blood Omen 2 or its artwork (including what the
screenshots show), or the third-party files listed under [Credits](#credits), which keep their own licenses
and owners.
