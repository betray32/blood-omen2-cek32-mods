# Blood Omen 2 — CEK32 Mods

Ver [SPECIFICATION.md](SPECIFICATION.md).

## Launcher

Ventana previa al juego para elegir resolución e idioma de los textos.

### Instalación

1. En GitHub: **Actions → launcher → última ejecución → Artifacts → BO2Launcher-windows**.
   (O compílalo en Windows con `launcher\build.ps1`.)
2. Descomprime la carpeta `BO2Launcher` en, por ejemplo, `C:\Juegos\BO2Launcher`.
3. En Steam: clic derecho en Blood Omen 2 → **Propiedades → General → Parámetros de lanzamiento**:

       "C:\Juegos\BO2Launcher\BO2Launcher.exe" %command%

4. Pulsa **Jugar** en Steam.

Para desinstalarlo, elige **English**, pulsa Jugar una vez (restaura los textos),
borra el parámetro de lanzamiento y la carpeta.

### Qué hace

| Opción | Efecto |
|---|---|
| Resolución | Escribe `ScreenWidth`/`ScreenHeight` en `HKCU\Software\Crystal Dynamics\Blood Omen 2` |
| Idioma | Copia `languages\es\` sobre el juego; con English restaura los originales |
| Configuración original | Lanza `bo2.exe -setup` con las opciones extendidas |

Copias de seguridad y preferencias: `%LOCALAPPDATA%\BO2Launcher`
(el registro original queda en `video-original.reg`).

### Imagen

Usa la imagen de la biblioteca de Steam de tu equipo. Para usar otra,
pon `cover.jpg` o `cover.png` junto a `BO2Launcher.exe`. No se versionan imágenes del juego.

### Límites conocidos

- **Sin probar todavía con el juego real.**
- El paquete en español aún no existe.
- El launcher solo fija la resolución. Para 16:9 sin deformación hace falta
  [Re-vamped](https://classicrebirth.com/index.php/download/re-vamped-dll/) u otro parche panorámico.
