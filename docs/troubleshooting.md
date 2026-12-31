# Troubleshooting

## Installing

**"Could not download the launcher"**: check the connection and that
[the latest release](https://github.com/betray32/blood-omen2-cek32-mods/releases/latest) opens. You can also download
`BO2Launcher.zip` from there and run, in the project folder:

```powershell
powershell -ExecutionPolicy Bypass -File .\install.ps1 -Package "C:\path\to\BO2Launcher.zip"
```

**"Close the launcher and the game first"**: one of them is still open. If you cannot see it, end `BO2Launcher.exe` or
`bo2.exe` in the Task Manager.

**"Sharper textures or the full captions are not included"**: this is normal without your own files. See
[Another PC](install.md#another-pc-with-your-textures-and-captions).

**Steam still opens the game directly**: check the launch options [by hand](install.md#play-from-steam). The quotes and
`%command%` are both needed.

## In the launcher

**The game is not found**: choose `bo2.exe` yourself. In Steam, **Manage → Browse local files** shows where it is.

**A switch says "Not available for this copy of the game"**: that game file is not one the launcher knows, usually because
another mod changed it. Switch that mod off, or use Steam's **Verify integrity of game files**, and open the launcher again.
Subtitles only work with the `bo2.exe` sold on Steam and GOG (SHA-256 `4abee85a…9ade`).

**Sharper textures are greyed out**: they need Re-vamped switched on, their files installed, and no other mod's
`d3d9.dll` in the game folder.

## While playing

**The picture flickers or looks stretched**: switch **Re-vamped** on and choose **Borderless fullscreen**.

**Hints still say "press jump"**: in **Text & buttons**, choose **Automatic** and start the game from the launcher.
Automatic shows words while the game is set to the keyboard, so pick your controller in the game's controls page and
start again, or choose **Xbox** or **PlayStation**.

**Hints show the wrong brand of buttons**: choose **Xbox** or **PlayStation** instead of Automatic.

**Subtitles stop after the opening scene**: only that scene is included. The rest [has to be made](make-your-own.md#subtitles).

**A subtitle is wrong**: most were written by speech recognition. Please
[report it](https://github.com/betray32/blood-omen2-cek32-mods/issues) with the scene and what is really said.

**Mods disappeared after a Steam update or repair**: start the game from the launcher; it applies them again. Check the
switches first, as they show what is in the game now.

**I lost progress**: **Game → Restore saves…** has the last 20 different copies.
