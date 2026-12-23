# Mods reviewed for the pack

A mod joins the pack only when all of these are true:

1. **Proven:** players have used it and the feedback is good.
2. **Allowed:** its license or its author permits redistribution. Credit alone is not permission.
3. **Compatible:** it works together with the mods already in the pack.
4. **Reversible:** switching it off restores the original game files.

Figures and permissions were read on 2026-12-23. Check them again before acting on them.

## In the pack

| Mod | Author | Status |
|---|---|---|
| [Re-vamped](https://classicrebirth.com/index.php/blood-omen-2-re-vamped/) | Classic REbirth | Confirmed in game. CC BY-NC-ND 4.0, included unmodified |
| [Blood Omen 2 Retuner](https://github.com/suloku/BO2_patcher), "Faster Sucking" preset | suloku | Added at the project owner's request; little public feedback. Applied and reverted on a copy of the game files, not yet confirmed in game. GPL-3.0 |
| [Subtitle patch](https://github.com/Grupa-Polonizacyjna-Nosgothica/blood-omen-2-pl) | Grupa Polonizacyjna Nosgothica | Preview at the project owner's request: 13 lines, off by default, confirmed in game. MIT |
| Skip intro logos | CEK32 | Confirmed in game |

## Not in the pack

| Mod | What it does | Nexus endorsements / downloads | Why not yet |
|---|---|---|---|
| [BO2 Remastered Texture Pack](https://www.nexusmods.com/legacyofkainbloodomen2/mods/1) by vargatomi | 478 improved textures, 35 MB | 33 / 1.1k | Best candidate. Re-uploading is not allowed, and it needs Texmod at every launch. The author offers to collaborate on an easier package |
| [Conceptual Edition](https://www.nexusmods.com/legacyofkainbloodomen2/mods/4) by smokernaruto | Characters closer to the concept art, restored content, 3.1 GB | 10 / 399 | Re-uploading, modifying and reusing its files are not allowed |
| [Antimicrox profile](https://www.nexusmods.com/legacyofkainbloodomen2/mods/2) by Bloodborne777 | Xbox and PlayStation controllers through AntiMicroX | 3 / 347 | Re-uploading is not allowed; needs another program |
| [Dexter.bo2.controller](https://www.nexusmods.com/legacyofkainbloodomen2/mods/5) by dexter12356 | DualSense support with the PS2 layout | 0 / 17 | Little feedback; needs the author's permission |
| [Blood Omen 2 Enhanced](https://www.nexusmods.com/legacyofkainbloodomen2/mods/6) by pyrociterwatz | Cutscene skip, autosave, new sound engine, crash fixes | 0 / 2 | Too new, no feedback. See below |
| [Creature of the Night](https://sfx.thelazy.net/games/preset/12642/) by Gemini | ReShade preset made for Re-vamped | Not on Nexus | No license stated |

### Blood Omen 2 Enhanced

The [source code](https://github.com/pyrociterwatz-mods/BO2-Enhanced) is MIT, so it could be included later.
Points to settle first:

- Released in November 2026, and tagged on Nexus as AI-generated code.
- Nexus reports "Some suspicious files". The author attributes this to false positives; not verified here.
- Its setup replaces `bo2.exe` and changes `Code.big`, and only accepts the original files. The subtitle
  patch and the Spanish text change the same two files, so they need to be adapted to work together.

## Planned: Xbox button prompts

Hints such as "press action to pull the lever" could show the button of an Xbox controller instead. Found so far:

- The PC game has gamepad support (DirectInput).
- The hints are plain text inside the level archives.
- The game font has cells for button icons, drawn as PlayStation buttons (codes 0xc8-0xd3).

Still needed: which physical button the game gives each action (test with a controller), Xbox art for those
cells, and a reversible patch of the hint texts.
