# Context for Claude Code sessions

Reply to the user in Spanish. Everything committed to the repository is in English.
Read `README.md` and `SPECIFICATION.md`.

## Open items
- Flickering was fixed with Re-vamped (`d3d8.dll`, not in the repo) plus `Windowed=1`; keep both.
- Check widescreen proportions and accented characters during longer play.

## Development
`cd launcher && mvn package` (Java 17+). `launcher/build.ps1` produces the Windows executable.
