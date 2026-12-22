# Contexto para sesiones de Claude Code

Responder en español. Leer `SPECIFICATION.md` y `README.md`.

## Pendiente en el PC del usuario (sesión local en Windows)
- Juego: `C:\Program Files (x86)\Steam\steamapps\common\Blood Omen 2 Legacy of Kain`
- El usuario dice que "no le anda". Preguntar el síntoma (no abre, se cuelga, se ve estirado) antes de tocar nada.
- Respaldar la carpeta del juego. Luego `tools/set-1440p.ps1`.
- Si falla: evaluar Re-vamped y revisar el registro `HKCU\Software\Crystal Dynamics\Blood Omen 2`.
- Probar el launcher (`launcher/`) con `%command%` en Steam. Nunca se ha probado con el juego real.

## Desarrollo
`cd launcher && mvn package` (Java 17+).
