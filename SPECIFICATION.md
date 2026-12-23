# Blood Omen 2 — CEK32 Mods: specification

## Purpose

A package for the PC (Steam, App ID 242960) version of Blood Omen 2: Legacy of Kain with Spanish text,
visual improvements and modern display support. See [README.md](README.md) for what exists today.

## Agreed requirements

- Platform: Windows, Steam edition.
- Spanish text; original English voices kept.
- Target resolution: 2560×1440.
- 16:9 image without distortion.
- Visual improvements that respect the game's art style.
- Reversible install and uninstall.

The Spanish variant is not defined. The proposal is neutral vocabulary with a consistent glossary.

## Reference installation

Read-only inspection:

- Steam build 86203, English.
- Main files: `bo2.exe`, `binkw32.dll` and the `DATA` folder.
- Menu strings appear in the executable and in `DATA/Code.big`.
- `DATA/mainmenu.big` and `DATA/Code.big` have a `goefile` header.

Readable strings do not prove they can be replaced directly; some may be internal identifiers.
The text tables and their references must be identified before designing a patch.

## Translation

The game already includes the Spanish translation (see the README), so no new translation is needed.
The points below apply only to text found to be missing from it.

- Translate player-visible text: menus, options, messages, hints, names and descriptions.
  Inventory the resources first to determine real coverage.
- Keep voices, music and sound effects. Keep Legacy of Kain names and terms consistent.
- The engine has a caption system that is switched off and has no text. The launcher switches it on;
  the dialogue still has to be transcribed and translated.
- Separate visible text from identifiers, paths and internal symbols.
- Respect container references, limits and structure; keep format placeholders.
- Verify accents, ñ, inverted punctuation and font support, and that text fits its boxes.
- Avoid blind binary replacements.

## Display and graphics

- Run at 2560×1440 with correct proportions in scene, interface and videos, without unwanted cropping.
- Verify menus, transitions, cutscenes and cursor position.
- Offer borderless window if technically possible.

Candidate base: [Re-vamped](https://classicrebirth.com/index.php/blood-omen-2-re-vamped/) by
Gemini / Classic REbirth, whose author documents adaptive widescreen, Direct3D8to9, SMAA and
compatibility fixes. It is untested here. Check its version and distribution terms; if it cannot be
redistributed, point users to the original source.

Priorities: native resolution, anti-aliasing and stability. No HD textures, new models or art changes
in the first version.

## Installation design

1. Detect the game folder, or ask for it.
2. Identify the version and check the files to be modified.
3. Show components and check for conflicting mods.
4. Back up originals before any change.
5. Apply only compatible patches and settings.
6. Record changes so they can be verifiably restored.

Refuse unknown versions for operations that depend on specific offsets or structures. An error must not
leave a partial install. Uninstall must detect later changes and not overwrite them silently.
Saved games are never touched.

## Repository contents

Own code, documentation, tools, translations, manifests and tests. Never original executables, game
files, voices, videos, backups, saves, credentials or third-party resources without permission.
Prefer differential patches for modified resources.

## Phases

1. **Diagnosis:** inventory text resources, fonts and formats; evaluate subtitles and Re-vamped.
2. **Prototype:** translate one menu and validate it in a working copy.
3. **Translation:** extend coverage and review consistency and sizes.
4. **Graphics:** test 1440p and widescreen together with the translation.
5. **Packaging:** install, backup, restore and documentation.
6. **Validation:** in-game testing before declaring a usable version.

## Acceptance criteria

- In-scope text shows in Spanish with correct characters; original voices are intact.
- Translation exclusions and subtitle status are documented.
- The game runs at 2560×1440 without distortion caused by the package; cutscenes keep proportions.
- Start, new game, save, load, level transitions, combat and varied lighting are verified.
- Install and restore are verified on a working copy.
- No compatibility claims without testing. Dependencies, versions and known issues are recorded.

## Open decisions

- Real format of the text resources.
- Dialogue coverage and whether subtitles need a new system.
- Re-vamped compatibility with translated resources.
- Terms of use of any third-party translation or resource.
