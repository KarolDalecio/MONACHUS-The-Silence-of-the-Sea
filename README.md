# MONACHUS — The Silence of the Sea

> *The sky holds the weight of loneliness. The ocean holds its depth. Where they meet, a storm is born.*

**MONACHUS** is an animated typographic artwork made with **Java 17, Swing, and Java2D**, inspired by the atmosphere of Caspar David Friedrich’s *The Monk by the Sea* (1808–1810).

A solitary monk stands before a vast, restless ocean. The clouds move, the sea grows turbulent, and a waterspout gradually connects sky and water. The storm is a visual metaphor for the immensity and intensity of isolation.

![MONACHUS — storm scene](previews/tempestade_proporcional.png)

[Watch the 15-second animation](previews/MONACHUS_Proporcional.mp4)

## The concept

The **sky** represents how vast loneliness can become. The **sea** represents its depth. The **waterspout**, joining the two, expresses the moment when that feeling becomes overwhelming.

The monk remains small and largely still against the landscape. Clouds, waves, and the loose edges of his robe provide the movement; his stillness is part of the composition.

## Visual modes

Choose among three independent rendering styles. **They do not cycle automatically.**

- **ASCII:** tonal shading constructed from monospaced characters.
- **Pointillism:** a dotted interpretation of the same scene.
- **Sand:** a granular, stippled interpretation.

Each mode supports a **dark, expressive color palette** or monochrome rendering. Colors are applied to the rendered marks rather than painted over a background image.

## Features

- 15-second animated scene with a progressively forming waterspout
- Independent motion for clouds, sea, and loose fabric
- Stable monk silhouette and adjustable character scale
- Three manually selectable visual styles
- Color / monochrome toggle
- PNG screenshots and MP4 export workflow
- Text-based luminance maps loaded as resources; no reference painting displayed at runtime

## Requirements

- **Java 17+** (JDK required to compile; JRE/runtime sufficient for the packaged JAR)
- **Windows PowerShell** for the included build/export scripts
- **FFmpeg** on your `PATH` only if you want to export MP4 videos

## Run

Download or clone the project and keep its directory structure intact, including the `assets/` folder.

From the project root:

```powershell
java -jar .\MONACHUS.jar
```

On Windows, you can also open `ABRIR_SEM_TERMINAL.vbs` to launch without a console window.

### Build from source

```powershell
.\compilar.ps1
java -jar .\MONACHUS.jar
```

The build script compiles `src/Monachus.java` with Java 17 compatibility and packages the maps from `assets/` into the JAR. Running `java Monachus.java` by itself may fail with `Mapa ausente: 0` because the data files are not on the classpath; prefer the packaged JAR.

## Controls

| Key | Action |
| --- | --- |
| `1` | ASCII style |
| `2` | Pointillism style |
| `3` | Sand style |
| `A` | Cycle through styles manually |
| `C` | Toggle color / monochrome |
| `Z` / `X` | Decrease / increase monk size |
| `Space` | Pause / resume |
| `R` | Restart |
| `S` | Save a PNG screenshot to `captures/` |
| `Esc` | Exit |

## Export video

With FFmpeg installed, run one of these commands from the project root:

```powershell
.\EXPORTAR_VIDEO.ps1 -Estilo ascii
.\EXPORTAR_VIDEO.ps1 -Estilo pontilhismo
.\EXPORTAR_VIDEO.ps1 -Estilo areia
```

To export in monochrome:

```powershell
.\EXPORTAR_VIDEO.ps1 -Estilo ascii -Monocromatico
```

The default render is **1666 × 1080**, **20 FPS**, and **15 seconds**. FFmpeg converts the exported PNG frames into MP4.

## Project structure

```text
MONACHUS/
├── src/
│   └── Monachus.java
├── assets/
│   ├── level_0.txt ... level_8.txt
│   ├── background_0.txt ... background_8.txt
│   └── monk_mask.txt
├── previews/
│   ├── tempestade_proporcional.png
│   └── MONACHUS_Proporcional.mp4
├── MONACHUS.jar
├── ABRIR_SEM_TERMINAL.vbs
├── compilar.ps1
├── EXPORTAR_VIDEO.ps1
└── README.md
```

## Implementation notes

The scene is rendered through Java2D using text-based tonal maps and a separate monk mask. The animated effects are stylized 2D deformations, **not** a physical fluid or cloth simulation. The artwork is an original reinterpretation inspired by a public-domain painting, not an exact reproduction.

---

*An exploration of solitude, scale, and emotion through code.*
