# Using the launcher

Nothing changes in the game until you press **PLAY**. Hold the mouse over a mod to read more about it.
**EN / ES**, at the top, changes the launcher's language, and the subtitles' with it.

## Mods

| Switch | What it does |
|---|---|
| Re-vamped | Stops the flickering; adds borderless, widescreen and the frame limit. **Leave it on** |
| Faster blood drinking | Drinking takes 1-2 seconds and Kain rarely wipes his mouth |
| Skip intro logos | Goes straight to the menu; the story videos still play |
| Sharper textures, sharper letters | Experimental. Need Re-vamped and [your own files](make-your-own.md) |

## Text & buttons

**Text language** is for menus and on-screen text: English, or the official Spanish. Voices are always in English.

**Button hints** are messages such as "press jump to jump". The original ones rarely say which button that is:

| Choice | You see |
|---|---|
| Automatic (default) | The buttons of your controller, checked each time you play. The action's name if the game uses the keyboard |
| Xbox / PlayStation | Always the buttons of that controller |
| Text only | The action's name. Good for the keyboard |
| Original | What the game brings: in English and mostly without buttons |

They follow the text language, and show the buttons set in the game's own controls page. If you change those, start
the game again from the launcher.

**Subtitles** have their own language and letter size, with a preview.

## Display & sound

- **Borderless fullscreen** is the recommended mode and always uses your desktop's resolution.
- **Window** needs a resolution smaller than the desktop.
- **Exclusive fullscreen** flickered on the test PC.

The game always opens on the primary display.

## Game

- **Blocking** and **Invert mouse** are the game's own options.
- **Back up saves** copies your saves before and after playing, and keeps the last 20 different copies.
  **Restore saves…** goes back to one of them; the current ones are copied first. **Export saves…** puts a copy wherever you want.
- **Change…** picks another game folder.
- **Open its setup window when playing** shows the original configuration program.
- **Restore original game…** undoes everything.

For your own picture on the left, put a `cover.jpg` or `cover.png` beside `BO2Launcher.exe`.

## What each option changes

| Option | Change |
|---|---|
| Re-vamped | Adds `d3d8.dll` and its license to the game folder |
| Subtitles | Patches `bo2.exe` (keeps `bo2.exe.original`), adds `DATA\texts`, moves the captions in `DATA\Code.big` |
| Faster blood drinking | Values in the game's `.big` files |
| Skip intro logos | Three video names in `DATA\game.erg` |
| Spanish text | Two names in `DATA\Code.big` |
| Button hints | Texts in the levels' `.big` files and the button pictures in `DATA\Code.big`; keeps the originals in `DATA\cek32-hints.bin` |
| Sharper textures or letters | Adds `d3d9.dll` and a `cek32-textures` folder, with a note of where the images are |
| Back up saves | Copies `Documents\Blood Omen 2` to `%LOCALAPPDATA%\BO2Launcher\saves` |
| Display and game settings | `HKCU\Software\Crystal Dynamics\Blood Omen 2` in the registry |
