# Blood Omen 2 — CEK32 Mods

## Estado y propósito

Especificación inicial. El mod todavía no está implementado ni probado dentro del juego.

Crear un paquete para Blood Omen 2: Legacy of Kain de PC (Steam) que incorpore textos en español, mejoras gráficas y soporte para pantallas modernas.

Repositorio privado: https://github.com/betray32/blood-omen2-cek32-mods

## Requisitos acordados

- Plataforma: Windows, edición de Steam, App ID 242960.
- Idioma: textos en español; conservar las voces originales en inglés.
- Resolución objetivo: 2560×1440 (QHD, denominada «2K» en esta solicitud).
- Imagen panorámica 16:9 sin deformaciones.
- Mejoras gráficas que respeten el aspecto artístico del juego.
- Instalación y desinstalación reversibles.
- Código, documentación y archivos propios del proyecto en el repositorio privado.

La variante regional del español no se ha definido. Como propuesta inicial, usar vocabulario comprensible en todo el ámbito hispanohablante y mantener un glosario coherente.

## Instalación de referencia

Inspección inicial de solo lectura:

- Steam indica la compilación 86203 y el idioma inglés.
- Archivos principales observados: `bo2.exe`, `binkw32.dll` y carpeta `DATA`.
- Se encontraron cadenas relacionadas con menús en el ejecutable y en `DATA/Code.big`.
- `DATA/mainmenu.big` y `DATA/Code.big` presentan la cabecera `goefile`.
- No se han modificado archivos ni se ha verificado el comportamiento en ejecución.

Encontrar cadenas legibles no demuestra que puedan reemplazarse directamente. Algunas pueden ser símbolos o identificadores internos. Habrá que identificar las tablas de texto y sus referencias antes de diseñar el parche.

## Traducción

### Alcance

Traducir los textos visibles al jugador: menús, opciones, mensajes, ayudas, nombres y descripciones cuando existan como recursos modificables. Inventariar primero los recursos para determinar la cobertura real.

Conservar voces, música y efectos de sonido. Mantener nombres propios y terminología de Legacy of Kain de forma consistente.

### Diálogos y subtítulos

Comprobar si esta edición dispone de un sistema de subtítulos aprovechable. La petición «solo textos» no implica que el juego ya permita subtitular todos los diálogos.

Si no existe ese sistema, documentar la limitación. Añadir subtítulos requeriría un diseño separado con sincronización, renderizado y cobertura de diálogos; su viabilidad queda pendiente.

### Restricciones técnicas

- Separar textos visibles de identificadores, rutas y símbolos internos.
- Respetar referencias, límites y estructura de los contenedores.
- Conservar marcadores de formato y parámetros.
- Validar tildes, ñ, signos de apertura y caracteres admitidos por las fuentes.
- Comprobar que las traducciones no se corten ni se salgan de botones y cuadros.
- Evitar sustituciones binarias globales sin conocer el formato.

## Pantallas modernas y gráficos

### Objetivo de presentación

- Ejecutar el juego a 2560×1440.
- Mantener proporciones correctas en escena, interfaz y vídeos.
- Evitar recortes involuntarios y estiramientos.
- Verificar menús, transiciones, cinemáticas y posición del cursor.
- Ofrecer modo ventana sin bordes si la solución técnica lo permite.

### Base gráfica candidata

Evaluar **Blood Omen 2: Re-vamped**, de Gemini / Classic REbirth:

https://classicrebirth.com/index.php/blood-omen-2-re-vamped/

El autor documenta soporte panorámico adaptativo, integración de Direct3D8to9, suavizado SMAA y mejoras de compatibilidad. Estos datos justifican evaluarlo como dependencia; no constituyen una prueba con esta instalación ni con la futura traducción.

Verificar su versión, condiciones de distribución e instrucciones antes de integrarlo. Si no se permite redistribuirlo, indicar al usuario cómo obtenerlo desde su fuente original.

### Mejoras previstas

Priorizar resolución nativa, suavizado y estabilidad. Evaluar filtrado de texturas y opciones de presentación que soporte la solución elegida.

No se comprometen texturas HD, nuevos modelos, efectos adicionales ni cambios artísticos en esta primera versión. Cualquier ampliación requerirá comprobar formatos, licencias, rendimiento y compatibilidad.

## Diseño de instalación propuesto

1. Detectar o solicitar la carpeta del juego.
2. Identificar la versión y comprobar los archivos que se vayan a modificar.
3. Mostrar los componentes y comprobar si hay otros mods que entren en conflicto.
4. Respaldar los originales antes de cualquier cambio.
5. Aplicar únicamente los parches y configuraciones compatibles.
6. Registrar los cambios para permitir una restauración verificable.

El instalador deberá rechazar versiones desconocidas para las operaciones que dependan de posiciones o estructuras concretas. Un error no deberá dejar la instalación parcialmente modificada.

La desinstalación deberá detectar modificaciones posteriores y evitar sobrescribirlas sin avisar. Las partidas guardadas quedarán fuera de los cambios.

## Contenido del repositorio

En esta fase se publica únicamente esta especificación.

En fases posteriores se podrán añadir herramientas, traducciones propias, manifiestos de compatibilidad, configuración, pruebas y documentación de instalación.

Excluir ejecutables originales, archivos completos del juego, voces, vídeos, copias de seguridad, partidas, credenciales y recursos de terceros sin permiso de redistribución. Para recursos modificados, preferir parches diferenciales cuando sea viable.

## Fases de trabajo

1. **Diagnóstico:** inventario, identificación de recursos de texto, fuentes y formato; evaluar subtítulos y Re-vamped.
2. **Prototipo:** traducir un menú y validar acentos, referencias y funcionamiento en una copia de trabajo.
3. **Traducción:** ampliar cobertura y revisar coherencia y tamaños.
4. **Gráficos:** configurar y probar 1440p y presentación panorámica junto con la traducción.
5. **Empaquetado:** preparar instalación, respaldo, restauración y documentación.
6. **Validación:** realizar pruebas dentro del juego antes de declarar una versión utilizable.

## Criterios de aceptación

- Los textos incluidos en el alcance final aparecen en español con caracteres correctos.
- Las voces originales permanecen intactas.
- Las exclusiones de traducción y la situación de los subtítulos están documentadas.
- El juego funciona a 2560×1440 sin deformaciones atribuibles al paquete.
- Los menús siguen siendo legibles y utilizables.
- Las cinemáticas mantienen sus proporciones.
- Se verifican inicio, nueva partida, guardado, carga y transiciones de nivel.
- Las pruebas incluyen combate y escenas con diferentes condiciones de iluminación.
- Instalación y restauración se verifican con una copia de trabajo.
- No se declara compatibilidad con otras versiones o mods sin pruebas.
- Se registran dependencias, versiones y problemas conocidos.

## Decisiones pendientes

- Viabilidad y formato real de los recursos de texto.
- Cobertura posible de diálogos y necesidad de un sistema nuevo de subtítulos.
- Compatibilidad de Re-vamped con los recursos traducidos.
- Opciones gráficas concretas y rendimiento en el equipo del usuario.
- Condiciones de uso de cualquier traducción o recurso de terceros.

La primera entrega funcional se definirá después del prototipo. Esta especificación no garantiza todavía una traducción completa ni mejoras visuales verificadas.
