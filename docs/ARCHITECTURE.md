# Architecture

This document describes the module layout and the most important
architectural decisions of MazeFlux.

## Modules

| Module    | Purpose                                                        |
|-----------|----------------------------------------------------------------|
| `core`    | All game logic, rendering and screens, platform-independent    |
| `android` | Only the Android entry point and platform integration          |
| `desktop` | The desktop game (`DesktopLauncher`, landscape window, keyboard), its packages (`packaging/packaging.gradle`: jlink runtime, jpackage installers, portable and jar packages) and automated trial runs (`TrialLauncher`) |
| `assets`  | Shared runtime assets (levels, sounds, font)                   |
| `tools`   | Scripts that generate the mazes (`mazegen.py`), the sounds (`sfxgen.py`) and the icons (`Icon.java`) |

Rule: the `android` and `desktop` modules contain no game rules at
all (enemy behavior, collisions, points, level states). They only
initialize the libGDX backend and hand over to
`de.mazeflux.core.MazeFluxGame`.

## Packages in the `core` module

| Package   | Contents                                                        |
|-----------|-----------------------------------------------------------------|
| `level`   | Level model (`TileMap`, `TileType`, `Level`, `GridPosition`), strict parser (`LevelParser`, `LevelParseException`) and the variants of later rounds (`LevelVariants`: mirrored, only two energy orbs) |
| `sim`     | Deterministic simulation (`GameSimulation`, `Player`, `Enemy`, `EnemyType`, `GameState`, `DifficultySettings`, `Direction`, `GameEventListener`) and computer player (`AutoPlayer`) |
| `input`   | Swipe control (`SwipeTracker`, `SwipeInput`), keyboard (`KeyboardController`), back key (`BackKeyFilter`) |
| `render`  | Graphics painted in code (`Painter`, `Art`, `MazePainter`, `Figures`, `Palette`), drawing (`Brush`, `WorldRenderer`, `Hud`, `Effects`), font and scaling (`UiFont`, `UiScale`, `SafeInsets`) |
| `screens` | Screen flow (menu, game, level select, game guide, settings, high scores, about, licenses) |
| `save`    | Local storage behind the `KeyValueStore` abstraction (settings, high scores, progress) |
| `audio`   | Sound effects behind the `SoundPlayer` abstraction              |
| `haptics` | Haptic feedback behind the `Haptics` abstraction                |

## Key decisions

### Fixed simulation step and determinism

The simulation runs with a fixed time step of 1/120 s
(`GameSimulation.STEP`). `advance(delta)` accumulates the frame time
and runs whole steps; this makes the game behavior independent of
the frame rate. Randomness comes from a small SplitMix64 generator
whose state is part of the simulation; the same levels, inputs and
seeds produce identical runs, and `GameSimulation.copy()` returns an
independent copy that continues exactly like the original (for
look-ahead computer players).

Player and enemies remember their position before the last step;
the `WorldRenderer` interpolates with `GameSimulation.alpha()` so that
movement also looks smooth at 90/120 Hz.

### Testability without a platform

The game logic does not depend on a running libGDX or Android:

* `KeyValueStore` abstracts storage; tests use
  `InMemoryKeyValueStore`, the runtime uses `PreferencesKeyValueStore`
  (libGDX Preferences, no permissions).
* `SoundPlayer` abstracts audio, `Haptics` abstracts vibration
  (Android: view haptics without a permission; desktop and tests:
  `Haptics.NO_OP`).
* The simulation reports events (dot, orb, chaser eaten, hit, flow
  level, gem, extra life, level cleared, game over) through
  `GameEventListener`. The `GameScreen` turns them into sounds,
  effects, haptics, high scores and level progress.
* All rules can be tested headless with JUnit 5
  (`./gradlew :core:test`).

### State management

Game states (`GameState`: ready, running, hit, level cleared, game
over, paused) are managed centrally in the simulation. Pause stops the
simulation completely. When the app goes to the background,
`GameScreen.pause()` pauses and saves the running score; if the
window only loses focus (notification shade),
`AndroidLauncher.onWindowFocusChanged` reports this through
`MazeFluxGame.focusLost()`. Play resumes via the „Weiter“ ("Resume")
button with a countdown of 1.2 s. The
`GameScreen` carries a run on from level to level; after the tenth
maze the mazes repeat in altered form
(`DifficultySettings.mazeOf`, `LevelVariants.forLevel`), and the
difficulty (`DifficultySettings`) rises up to level 16.

### Controls

`SwipeTracker` evaluates the finger movement while the swipe is still
in progress: every 14 dp in a clear direction it reports a direction
wish, so one stroke can steer through several turns. `Player`
buffers wishes for 0.6 s, turns anywhere within the junction tile
and cuts the corner while doing so. Details in
`docs/GAMEPLAY_RULES.md`.

### Graphics without image files

There are no image files for figures or the maze. `Painter` is a
small software rasteriser that fills shapes from signed distance
functions (circle, ellipse, rounded rectangle, capsule, polygon,
union, difference, outline) with anti-aliasing. At start-up `Art`
uses it to paint all sprites once into 128×128 textures
(mipmaps, premultiplied alpha): player (ball), the four chasers
(box, arrow, crab, star), glow, sparks, ring, gem, dots (diamonds), leaf, eyebrows, teeth, claws, sweat drops, lock and more. The
shapes are white with baked-in shading and are tinted when drawn
(`Palette`, an own color theme per level).
`MazePainter` paints the maze once per level and tile size as a
texture: corridors are capsules between tile centers, a morphological
opening over exact Euclidean distance transforms rounds the corners,
and the walls appear as raised blocks with bevel and shadow. Painted
textures use `PaintedTextureData` and are repainted after a loss of
the GL context. `Figures` assembles the sprites into the figures with
faces, moods and animations (game and menus).

`Brush` draws sprites centered, tinted, scaled and rotated, normally
or additively (glow). `WorldRenderer` draws the maze, dots, orbs, gem,
chasers and player; `Effects` manages particles, rising scores,
screen shake and flashes; `Hud` draws the top bar (score, level, best
score, pause button), lives and flow (below the maze when there is
room) and the message cards with buttons. The maze is fitted into the
area below the bar and centered; `SafeInsets` keeps clear of display
cutouts.

### Sounds

All sound effects (`assets/sounds/*.wav`, 22,050 Hz, mono) are
generated by `tools/sfxgen.py` from simple waveforms; there are no
third-party recordings. `SoundEffect` maps each event to a file.

### Enemy behavior

Enemies decide on the next tile at tile centers; the decision logic
lives in `GameSimulation`. Four types (`EnemyType`) differ in how
they choose their target; the way back into the pen and the exit
through the gate use breadth-first-search distance fields.

### Automated trial runs

`desktop/src/main/java/de/mazeflux/desktop/TrialLauncher.java` starts
the real game in an invisible window with a fixed frame time
(1/60 s), optionally steers it via `AutoPlayer`, scheduled wishes or
taps, and saves screenshots as PNG
(`./gradlew desktop:trial -Ptrial="..."`, options in `README.md`).
For this, `MazeFluxGame` offers the hooks `autoPlayer()` and
`randomSeed()`.

## Dependencies

* libGDX (Apache-2.0) in the game logic, including the FreeType
  extension `gdx-freetype` for font rendering
* desktop: libGDX's LWJGL 3 backend with LWJGL, JLayer and JOrbis;
  Android: libGDX's Android backend with AndroidX and Kotlin libraries
  it pulls in; all of them in `THIRD-PARTY-NOTICES.md`
* JUnit 5 in test scope only
* Python 3 (standard library only) for the generator scripts in
  `tools/`; not needed for the build
* no network, analytics or proprietary dependencies
