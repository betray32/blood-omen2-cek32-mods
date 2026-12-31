# Installing

- [First install](#first-install)
- [Play from Steam](#play-from-steam)
- [Another PC, with your textures and captions](#another-pc-with-your-textures-and-captions)
- [Update](#update)
- [Uninstall](#uninstall)

## First install

**You need:** Windows 10 or 11, an internet connection, and Blood Omen 2 installed from Steam and opened at least once.

1. Get this project, either way:
   - **Code → Download ZIP** on GitHub, then right-click the file → **Extract all**. Do not run it from inside the ZIP.
   - `git clone https://github.com/betray32/blood-omen2-cek32-mods.git`
2. Double-click **`install.cmd`** in the extracted folder. Windows may ask whether you trust it, as it comes from the
   internet. A window shows the progress. It:
   - downloads the launcher (about 55 MB) and installs it in `C:\Games\BO2Launcher`;
   - puts **Blood Omen 2 Launcher** on your desktop;
   - asks whether to set up Steam ([details below](#play-from-steam)).
3. The launcher opens and shows the copies of the game it found. Confirm yours, or choose `bo2.exe` yourself.
   You are only asked once.
4. Pick your options and press **PLAY**. The mods are applied at that moment, and the game starts.

To check that it worked: the game opens without company logos if you chose to skip them, and Kain's first lines have
subtitles if you switched them on. If something is off, see [Troubleshooting](troubleshooting.md).

To install somewhere else, open PowerShell in the project folder and run:

```powershell
powershell -ExecutionPolicy Bypass -File .\install.ps1 -Target "D:\Games\BO2Launcher"
```

## Play from Steam

The desktop shortcut is enough to play. Setting up Steam makes its **Play** button open the launcher too.

**Automatically:** answer `Y` when `install.cmd` asks. Steam closes for a moment, its launch option is set, and it opens
again. The previous settings stay in `localconfig.vdf.bo2-backup`. Launch options of your own are never replaced; in
that case you get the steps instead.

**By hand:**

1. In your Steam library, right-click **Blood Omen 2** → **Properties** → **General**.
2. In **Launch options**, paste this, with your folder if it is another one:

   ```text
   "C:\Games\BO2Launcher\BO2Launcher.exe" %command%
   ```

3. Close the window and press **Play**.

## Another PC, with your textures and captions

The normal install has everything except the sharper textures and letters, and the captions after the opening scene.
Those are made from the game, so they cannot be published here. Once you have [made them](make-your-own.md) on one PC,
you can take them to the others.

**With a file:**

1. On the first PC, run this in the project folder. It creates `BO2Extras.zip` (about 470 MB):

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\tools\pack-extras.ps1
   ```

2. On the other PC, download this project and put `BO2Extras.zip` beside `install.cmd`.
3. Double-click `install.cmd`.

**With a private GitHub repository**, so the other PC downloads them by itself:

1. In your copy of the project, put your own repository name in `$extrasRepo`, in both `install.ps1` and
   `tools\pack-extras.ps1`.
2. On the first PC, with the [GitHub CLI](https://cli.github.com/) installed and signed in (`gh auth login`), run the
   command above with `-Upload` at the end. It creates the repository, and refuses to upload if it is not private.
   The file goes to that repository's **Releases**, not to its list of code, which looks empty.
3. On the other PC, install the GitHub CLI, sign in to the same account, and double-click `install.cmd`.

Keep the file and the repository to yourself: their contents belong to the game's owners.

Your saves are not included. In the launcher, **Game → Export saves…** makes a copy; put its contents in
`Documents\Blood Omen 2` on the other PC.

## Update

Close the game and the launcher, get the latest version of this project (`git pull`, or download the ZIP again) and
run `install.cmd`. It finds where the launcher is. Your options, saves, textures and captions stay.

Textures and captions already installed are not downloaded again. To replace them, put the new `BO2Extras.zip` beside
`install.cmd` first.

## Uninstall

1. In the launcher: **Game → Restore original game…**. This undoes every change to the game and brings back the video
   and sound settings you had before. Your saves are not touched.
2. In Steam, clear the launch options.
3. Delete `C:\Games\BO2Launcher` and the desktop shortcut.
4. Optional: delete `%LOCALAPPDATA%\BO2Launcher`. It holds your launcher options **and the copies of your saves**.

If you deleted the launcher first, use Steam's **Properties → Installed files → Verify integrity of game files**, and
delete `d3d8.dll`, `d3d9.dll` and the `cek32-textures` folder from the game folder.
