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

## Mods

| Mod | Author | What it does | Tested in game |
|---|---|---|---|
| Re-vamped | Classic REbirth | Stops the flickering; borderless, widescreen, frame limit | ✅ |
| Subtitles | Grupa Polonizacyjna Nosgothica (engine), CEK32 (new lines) | English and Spanish captions for the story and boss fights ([how to build them](#more-subtitles)) | ✅ |
| Skip intro logos | CEK32 | Goes straight past the company logos | ✅ |
| Faster blood drinking | suloku | Drinking takes 1-2 seconds, Kain rarely wipes his mouth | Not yet |

The launcher has four tabs:

- **Mods**: one switch per mod, including two experimental ones, sharper textures and sharper letters, both
  [made on your PC](#sharper-textures-and-letters).
- **Text & buttons**: everything you read while playing. Text language (English or the official Spanish),
  [button hints](#button-hints) for Xbox or PlayStation, and the subtitles with their language, letter size and preview.
- **Display & sound**: mode, resolution, frame limit, texture filter, VSync, anti-aliasing, motion blur and volume.
- **Game**: blocking style and mouse inversion; your saves (automatic copies, restoring one, or exporting them to
  any folder); the game folder; the game's own setup window, and the way back to the original game.

<p align="center">
  <img src="docs/launcher-text.png" alt="The Text and buttons tab: button hints for Xbox or PlayStation, and subtitles" width="820">
</p>

**About**, at the top, lists authors, licenses and links.

Voices stay in English. The launcher itself speaks English and Spanish; switching it also switches the
subtitle language, which you can then change on its own.

## Install

You need Windows 10 or 11 and Blood Omen 2 from Steam, run at least once. Nothing else: no Java, no compiling.

1. Download this repository (**Code → Download ZIP**, unpacked, or `git clone`).
2. Double-click **`install.cmd`**. It downloads the launcher, installs it in `C:\Games\BO2Launcher`, leaves a
   shortcut on your desktop and offers to set up Steam. If you prefer to do that part yourself, it shows how.
3. The launcher opens, looks for the game and asks you to confirm its folder. Choose your options and press **PLAY**.

Run `install.cmd` again to update. **Change…**, in the Game tab, picks another game folder later.

Everything works this way except the sharper textures and the captions beyond the first 13 lines. Those come from
the game, so they are not published: you [make them](#more-subtitles) [once](#sharper-textures-and-letters).

### On your other PCs

`tools\pack-extras.ps1` packs the textures and captions you made into `BO2Extras.zip`. Put that file beside
`install.cmd` on the other PC and they are installed too. Keep it to yourself: its contents belong to the game's owners.

With `-Upload` it goes to a private GitHub repository instead (set yours in `$extrasRepo`, in both scripts), and
`install.cmd` downloads it wherever the [GitHub CLI](https://cli.github.com/) is signed in to your account.

### Build it yourself

With JDK 17+ and Maven, `launcher\build.ps1` leaves the launcher in `launcher\dist\BO2Launcher`. To open it from
Steam, set the game's **Properties → General → Launch options** to `"<folder>\BO2Launcher.exe" %command%`.
Pushing a tag such as `v0.1.0` publishes the package that `install.cmd` downloads.

Subtitles show from the start of a new game. For your own launcher art, put `cover.jpg` or `cover.png` next to
`BO2Launcher.exe`.

## More subtitles

**Status: subtitles work, in English and Spanish.** The story and boss fights are transcribed and translated.

The subtitle engine, and the English text of the opening scene, come from Grupa Polonizacyjna Nosgothica.
CEK32 is carrying the work on: transcribing the other voice lines and translating them into Spanish.
Most of the game's spoken lines are now transcribed and translated, including the story scenes and the boss
fights. Grunts, screams and some background chatter from townspeople have no caption. The text comes from
automatic speech recognition, so expect mistakes, and most areas are still to be checked in game.

The repository only carries 13 lines, because the script belongs to the game's owners. You can make captions
for the rest of the game from your own copy, with Python and an NVIDIA card:

    pip install faster-whisper "av<17" nvidia-cublas-cu12 nvidia-cudnn-cu12
    python tools\subtitles\extract.py "<game>\DATA" work sl sd lc[0-9a-z]* uc[0-9a-z]* wh iq_[0-9a-z]* ep cy[0-9a-z]* sk[0-9a-z]* dv hc_[0-9a-z]* [a-z]+arena[0-9]* devicesanctuary
    python tools\subtitles\transcribe.py work
    python tools\subtitles\make_cnv.py work .

Each argument is an area (`sl` is the Slums); list only the ones you want. `transcribe.py` expects the faster-whisper `large-v3` model in `work\models\large-v3`,
and `make_cnv.py` needs your translation in `work\es.txt` (one `key|text` per line). The result goes to
`subtitles\local`, which is never committed; build the launcher again to install it.

## Button hints

While you play, the game shows hints such as "press jump to jump". They were never translated, and on PC most of
them name the action instead of the button. **Text & buttons → Button hints** changes that:

| Choice | Hints show |
|---|---|
| Automatic (default) | Your controller's own buttons, checked each time you play; words if the game uses the keyboard |
| Xbox / PlayStation | The buttons of that controller |
| Text only | The names of the actions |
| Original | The original hints, untouched |

They follow the text language, so Spanish also translates them, and the buttons are the ones you set in the game's
controls page. Every replaced byte is kept and put back with **Original**. New: still to be checked in game.

## Sharper textures and letters

Experimental, and separate from the mods. `native/textures.c` is a small `d3d9.dll` that Re-vamped loads: it
recognises the game's textures and draws yours instead, without changing any game file. Sharper
textures and letters are confirmed in game in the opening levels; Kain, the weapons and the other areas are made but still to be checked.

| Original | Sharper |
|---|---|
| ![A stone yard with the original, blurry textures](docs/textures-original.jpg) | ![The same yard with clearer stone, rivets and cobbles](docs/textures-sharper.jpg) |
| ![The game's letters, blurry](docs/letters-original.png) | ![The same letters with crisp edges](docs/letters-sharper.png) |

The files take about 800 MB and stay in the launcher's folder; the game reads them from there.

The textures belong to the game's owners, so you make them from your own copy. You need a 32-bit GCC such as
[w64devkit](https://github.com/skeeto/w64devkit), Python with `numpy` and `av`, and
[Real-ESRGAN](https://github.com/xinntao/Real-ESRGAN) (ncnn version):

    gcc -O2 -shared -static -s -o textures\local\d3d9.dll native\textures.c native\textures.def -ldxguid -Wl,--enable-stdcall-fixup
    python tools\textures\upscale.py extract "<game>\DATA" work
    realesrgan-ncnn-vulkan -i work\in -o work\out -n realesrgan-x4plus -s 4
    python tools\textures\upscale.py pack work textures\local\cek32-textures
    python tools\textures\upscale.py skies "<game>\DATA" textures\local\cek32-textures
    python tools\textures\upscale.py font "<game>\DATA" textures\local\cek32-letters

The last line sharpens the game's font: its letters are redrawn at three times the resolution, with the same style and
size on screen, and the controller buttons are drawn anew. It does not use the model. Neither do
animated water, the skies and the textures the model makes worse: those get a plain sharpening that adds no new
detail. Pictures under 32 pixels, such as glows, keep the original. Build the launcher again to install them.

## Uninstall

In the **Game** tab choose **Restore original game…**. It switches every mod off and restores the English text and
your old video and sound settings; your saves are not touched. Then remove the launch option and delete the
launcher folder.

Steam's *Verify integrity of game files* also restores the original game files.

## What it changes

| Option | Change |
|---|---|
| Re-vamped | Adds its files to the game folder |
| Subtitles | Patches `bo2.exe` (keeps `bo2.exe.original`), adds `DATA\texts`, moves the captions in `DATA\Code.big`; captions are drawn smaller, 85% unless you pick another size |
| Faster blood drinking | Values in the game's `.big` files |
| Skip intro logos | Three video names in `DATA\game.erg` |
| Spanish text | Two names in `DATA\Code.big` |
| Button hints | Texts in the levels' `.big` files and the button pictures in `DATA\Code.big`; keeps the originals in `DATA\cek32-hints.bin` |
| Sharper textures or letters | Adds `d3d9.dll` and a `cek32-textures` folder, with a note of where the images are, to the game folder |
| Back up saves | Copies `Documents\Blood Omen 2` to `%LOCALAPPDATA%\BO2Launcher\saves` before and after playing; keeps the last 20 different copies |
| Display and game settings | `HKCU\Software\Crystal Dynamics\Blood Omen 2` |

## Good to know

- Tested on one PC: Windows 11, GeForce RTX 5070, several monitors. Only the primary display is used.
- Without Re-vamped the image is stretched on widescreen, and exclusive fullscreen flickered on the test PC.
- Subtitles only accept the known `bo2.exe` (SHA-256 `4abee85a…9ade`, Steam and GOG).
- The game writes the speaker's name beside the last line of a caption, and long speeches show as one block.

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

## More

- [Mods reviewed and rules to join the pack](docs/mods.md)
- [Project goals](SPECIFICATION.md)

## License

Code and documentation: [MIT](LICENSE). It does not cover Blood Omen 2 or its artwork (including what the
screenshots show), or the third-party files listed under [Credits](#credits), which keep their own licenses
and owners.
