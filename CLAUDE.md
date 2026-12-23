# Context for Claude Code sessions

Reply to the user in Spanish. Everything committed to the repository is in English.
Read `README.md` and `SPECIFICATION.md`.

## Open items
- Flickering was fixed with Re-vamped (`third_party/revamped`, never modify it) plus `Windowed=1`; keep both.
- Subtitles: texts live in `subtitles/<language>/*.cnv` (UTF-8, encoded on install). The opening
  scene is confirmed in game; the remaining lines still need transcription and translation.
- Only add mods that are proven, well reviewed and redistributable. Candidates: `docs/mods.md`.
- Check widescreen proportions and accented characters during longer play.

## Development
`cd launcher && mvn package` (Java 17+). `launcher/build.ps1` produces the Windows executable.
