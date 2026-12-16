# Changelog

All notable changes to this project are documented in this file. The
format is based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added (desktop release and icon)

* New app icon, drawn by `tools/Icon.java`: Flux in a neon maze bend
  with dots. Android gets adaptive layers in every density with a
  monochrome layer (a silhouette with the face cut out) for themed
  icons; the desktop gets PNG, ICO, ICNS and window icons; the store
  gets a new icon and feature graphic
* The desktop is now a release target: the window opens in landscape
  (`--portrait` imitates a phone), the assets are inside the .jar,
  progress is kept in `~/.mazeflux`
* Keyboard on the cards: the cursor keys (or WASD) choose a button on
  the pause and game-over cards, Enter or Space presses it; Enter also
  goes on from "Geschafft!" (cleared!)
* Desktop packages: own Java runtime
  (jlink), `.dmg`, `.msi` and `.deb` (jpackage), portable `.zip` and
  `.tar.gz`, one `.jar` package for every system, a CycloneDX list
  beside each installer, `THIRD-PARTY-NOTICES.md`
* GitHub workflows: build and test on Windows, Linux (x86_64, arm64)
  and macOS (arm64, x86_64); a version tag makes a release with all
  packages, checksums and a proof of origin, the APK signed in a job of
  its own; the version lives in `gradle.properties` (`appVersion`)
* Trial runs take key presses (`--key t:NAME`)
* `docs/konzept.md` (the original brief) is no longer part of the
  repository

### Changed (rebuild)

Game logic, graphics, mazes and sounds were rebuilt from scratch. The
three "review round" sections below follow the rebuild (the topmost
is the newest and wins where they contradict each other). The
sections from "Removed (rebuild)" onwards describe the state before
the rebuild; where they contradict it, this section wins.

* New simulation (`GameSimulation`, `Player`, `Enemy`) with a fixed
  step of 1/120 s; randomness lives as SplitMix64 state inside the
  simulation, so `GameSimulation.copy()` plays on exactly
* Controls: direction requests last 0.6 s, turns happen anywhere in
  the junction tile with corner cutting, reversing is immediate; the
  player runs at 5.0 tiles/s
* Swipe control (`SwipeTracker`, `SwipeInput`) reacts while the finger
  is still moving: one steering command every 14 dp in a clear
  direction, one stroke can steer several turns (replaces
  `SwipeDirectionListener`)
* Four hunters with their own hunting behavior (`EnemyType`): `BRUTE`
  (direct), `DART` (cuts off at the next junction), `PINCER` (pincer
  move with a second hunter), `DRIFTER` (roams, charges on line of
  sight); scatter/chase waves, then permanent chase
* Pen with a gate (`=`, hunters only) on the center axis; hunters are
  released one after another, eaten ones return as a core
* Energy orbs make hunters edible; chain of 250/500/1000/2000 points
  with a short pause after each eaten hunter
* Flow: dots without a break raise the flow level every 8 dots (up
  to 4), which multiplies the points per dot and makes the player a
  little faster; every 0.7 s without a dot the flow drops one level
* Bonus gem after 35 % and 75 % of the dots; extra life every
  20,000 points (at most 5 lives)
* A run goes on without interruption from level to level; after the
  tenth maze the mazes repeat, the difficulty keeps rising (by now
  up to level 16)
* New difficulty curve (`DifficultySettings`): faster hunters,
  shorter fright, faster release, shorter scatter phases
* Ten new portrait mazes (15×27), generated with
  `tools/mazegen.py`: mirror-symmetric, without dead ends, with a pen
  and, in nine of ten mazes, a tunnel pair in a varying row
* Graphics are painted entirely in code: `Painter` rasterises shapes
  from distance functions with anti-aliasing, `Art` builds all
  sprites from them at start-up; own figures (green round player
  figure, red box, violet arrow, amber crab, blue star), particles,
  score pop-ups, screen shake (`Effects`), new top bar with flow
  display (`Hud`); replaces `LevelRenderer`, `HudRenderer` and
  `MazeViewport`
* Menus with a glowing title, figure parade and pill buttons that
  trigger on release; pause, level cleared and game over as message
  cards
* Twelve new sound effects, generated with `tools/sfxgen.py`; the six
  old sounds are dropped
* New desktop task `./gradlew desktop:trial`: plays the game
  invisibly with a fixed frame time, optionally with a computer
  player (`AutoPlayer`), and saves screenshots

### Changed (third review round)

* Own look: dots are diamonds, energy orbs lime green or magenta
  (never blue walls with yellow orbs), edible hunters dark with a
  glowing rim; Flux stays round and munches with its cheeks
* Main menu: the hunters circle around Flux, with the record below;
  new illustrated guide directly in the main menu
* The flow display is called "Flow ×N" everywhere, the time until it
  breaks runs down as a bead clock around Flux; larger figures and a
  final-sprint arrow
* Cards: level end with "Edelsteine x/y" (gems x/y) and "Weiter:
  Level N" (next: level N); "Nochmal ab Level N" (play again from
  level N) starts with 0 points, "Level neu starten" (restart level)
  keeps the current lives; cards and menus without buttons adapt to
  small and landscape screens
* From level 11, repeated mazes in other colors
* Setting "Bildschirm wackeln" (screen shake); vibration only when a
  motor is present
* The level-end card waits while the notification shade is open
* Final sprint: an eaten dot takes the rest of its corridor along,
  the magnet reliably catches side corridors (only in mazes with
  more than 40 dots)
* Mazes regenerated, energy orbs further from the start and placed
  differently per maze; hunters edible for at least 4.5 s and at most
  2.6 tiles/s fast
* Chase speed: normal speed + 0.15, at most 98 % of the player speed;
  Funkel's charge gentler in the first levels
* Tunnels hold the flow timer; the gem lies behind a branch
* From level 11 mirrored mazes and sharper hunters, from level 21
  only two energy orbs
* New balance check (`./gradlew :core:balanceTest`,
  `LookaheadPlayer`) plays levels 1–20 ten times each
* The balance test plays the levels as in the game, counts at most
  5 lives per run and detects difficulty jumps
* Energy orbs no longer lie mirror-symmetric in any maze and are at
  least five steps away from the corners; maze 6 starts further away
  from the pen
* Second loop in the order of the measured difficulty of the
  mirrored mazes; from the third loop on, the energy orbs nearest to
  and furthest from the start remain, two scatter phases as in the
  second loop
* The gem also keeps a straight-line distance to hunters that are
  just leaving the pen

### Changed (second review round)

* Game: one new hunter per level (level 1 two, level 2 three, from
  level 3 all four), mazes sorted by difficulty and with different
  pen, tunnel, start and orbs; corridors without a junction at most
  7 tiles long
* The figure takes bends without a branch by itself; requests expire
  only at real junctions
* Fairer final sprint: chase only 4 s after a life lost, hunters
  never faster than the player, dots in the neighboring corridor are
  taken along, fixed points for the last 20 dots; the arrow to the
  nearest dot follows the corridors
* Flow drops level by level instead of to zero; a ring around the
  figure shows the remaining time; the display is called "Punkte ×N"
  (points ×N)
* Gem worth 1000–3000 points, appears on the path ahead of the
  player; extra life every 20,000 points
* Look: neon edges, ten different color themes, edible hunters in
  the color of the orb, orbs without a symbol, golden main buttons,
  hints for chase and cut-off, the catcher steps back on a hit
* Cards: "Geschafft!" (cleared!) with large level points, gem icons
  and tap to continue; game over with record and "Weiter ab Level N"
  (continue from level N); pause with sound and restart
* Menus: figures with roles, settings with switches and guide,
  leaderboard with medals, level select with best scores, about page
  with version; landscape with a side column
* Technical: card buttons also react to normal-length taps, canceled
  touches are discarded, the notification shade also stops the
  countdown, release APK without baseline profiles and commit info
  (reproducible), test switch per launch, font re-rasterized after a
  density change, fewer allocations per frame

### Changed (first review round)

* Walls as raised blocks with round corners, bevel and drop shadow
  (`MazePainter`); every level has its own color theme
* New figure drawing (`Figures`) with facial expressions: Flux
  (player), Klotz, Pfeil, Zwick and Funkel; frightened hunters keep
  their color, turn paler and sweat
* Pen as a swirl portal, tunnels as glowing rings; gem with a
  remaining-time ring; from 20 dots on, an arrow points to the
  nearest dot
* Main menu with logo and figure row, level select as tiles with
  maze preview and lock, new leaderboard with level per entry, back
  arrow at the top left instead of "Zurück" (back) buttons
* Top bar with a level chip; lives and flow display below the maze
  when there is room; a flow break flashes red
* Pause and game-over cards with buttons ("Weiter" (continue),
  "Hauptmenü" (main menu), "Nochmal" (again), "Neues Spiel ab Level 1"
  (new game from level 1)); after the pause a countdown runs down,
  swiping no longer resumes; back during "Geschafft!" (cleared!) is
  ignored
* "Geschafft!" card with points, best flow and gems, plus confetti;
  short freeze frame when caught
* Android: pause on focus loss (e.g. notification shade), the running
  score is saved on pause and added to the leaderboard on the next
  start, portrait locked, unlock test switch only in debug builds, no
  dependency metadata in the APK
* Game rules (hunters find hiding spots, final sprint, swipe curves,
  late turns, difficulty up to level 16): see
  `docs/GAMEPLAY_RULES.md`

### Removed (rebuild)

* Desktop solver (`SolverLauncher`, `AutoPilot`, task `runSolver`)
* Old simulation (`PlayerActor`, `EnemyActor`, `EnemyState`,
  `DistanceField`) together with its tests, including the balance
  check with `LookaheadPlayer`

### Changed (game feel)

* New game state `READY`: at the start of each level and after each
  life lost, all figures stand still for 2 s ("BEREIT", ready). A
  direction can already be chosen. Previously the game continued
  immediately after a hit, so enemies starting close by could cost
  several lives in a row (level 7: game over after ~1.5 s with no
  chance to react)
* Enemy starts in level 1 and level 7 further away from the player
  start; `AssetLevelValidationTest` now checks a minimum distance of
  6 tiles of walking path
* Player and enemies are drawn interpolated between two simulation
  steps; this removes micro-stutter (frames without movement followed
  by double jumps), especially on 90/120 Hz displays
* The pause freezes the remaining time in the accumulator instead of
  discarding it; pausing and resuming no longer make the figures
  jump

* Turning forgives imprecise timing: a swipe up to 0.3 tiles after a
  matching junction still turns there; a direction request that
  cannot be carried out expires after 2.5 tiles of walking path,
  instead of unexpectedly triggering at junctions later
* The back key and Escape pause the game first; only another back in
  the pause ends the run, enters the score into the high scores and
  leads to the main menu. Previously the run was lost without asking
* In the pause, any tap resumes the game
* Pause, level and game-over overlays dim the maze and show points,
  a new best score and hints about what tapping and back do. After
  level end and game over, taps are ignored for 0.6 s so that a tap
  from the game does not skip the result
* HUD and play area keep their distance from the display cutout
  (safe insets); the status bar shown when swiping down no longer
  covers points and lives
* Sharp text: instead of libGDX's upscaled 15 px default font, Lato
  (SIL Open Font License) is generated via FreeType at the required
  resolution
* Menus align spacing to the actual font height: menu entries start
  below the body text, and long texts (e.g. licenses in landscape)
  are scaled down instead of overlapping
* Large mazes no longer become tiny on tall portrait displays: tiles
  are at least 26 dp; if the maze then does not fit the width, the
  view scrolls horizontally with the player (level 10 on the test
  device: 73 instead of 51 px per tile). Enemies outside the visible
  area are shown with colored edge arrows
* Haptic feedback on hits, level completion and defeated enemies,
  switchable under "Einstellungen → Vibration" (settings →
  vibration). It uses the view haptics API and therefore needs no
  Android permission; devices without predefined click effects get a
  short vibration pulse instead
* Desktop build: overlay hints name the keyboard controls (space,
  Esc) instead of tap and back; the vibration switch appears only on
  platforms with haptics
* Desktop build: `./gradlew desktop:run --args="--landscape"` opens a
  large landscape window (1280×800) in which all levels fit without
  scrolling; without the option it stays phone portrait
* Level balance reworked, measured with simulated test players
  (`./gradlew :core:balanceTest`): previously the difficulty was a
  sawtooth (levels 4, 6 and 8 harder than their successors), and from
  level 4 on average players almost always failed. The main cause was
  dead ends up to 5 tiles deep, often with an energy object at the
  end. Now:
  * Dividing rows with only two passages additionally have passages
    at both edges; level 7 has a fully open teleporter row and edge
    passages, level 8 additional edge passages. No dead end is deeper
    than 2 tiles (newly checked in `AssetLevelValidationTest`)
  * After a life lost a scatter phase starts again instead of
    continuing a running chase phase
  * Vulnerability drops by 0.5 s per level (6.0 s to 1.5 s) instead
    of 0.4 s, so that the large late levels become noticeably harder
  * Result: lives lost rise evenly from 0.04 (level 1) to 1.10
    (level 10); skilled test players win every level in at least
    96 % of runs

### Fixed

* The back key in the game often closed the whole app on Android 13+
  instead of going to the menu: the libGDX backend reports a key
  press twice (key event and predictive back callback), and the
  second report already reached the main menu. Duplicate reports
  within 300 ms are now discarded (`BackKeyFilter`)
* Clipping of scrolled mazes uses `HdpiUtils.glScissor` so that it
  hits the right area on HiDPI desktops (macOS Retina)

### Changed (network design)

* New visual theme "digital network" in `LevelRenderer`: the maze now
  looks like a circuit board – walls are dark panels with glowing
  trace edges towards the corridors and small nodes (vias), corridors
  carry subtle data bus lines, teleporters are rotating ports with a
  pulsing core
* Collectibles are pulsing data bits (diamonds with glow, each with
  its own pulse phase), energy objects are rotating energy cores with
  a wide glow and a hot center
* The player figure is now a light pulse (data packet): soft glow,
  white-hot core, a leading spark in the direction of movement and a
  fading trail while moving – instead of the previous round figure
  with mouth and eye
* Enemies are now corrupt process nodes: smooth, slowly rotating
  hexagons with a soft glow, a round dark core and a sensor bar whose
  slit looks in the direction of movement – instead of the previous
  ghost-like silhouettes; a subtle rotation wobble and slight
  "breathing" make them look unstable without looking pixelated;
  vulnerable processes wobble more and show flickering round
  interference sparks, defeated processes shrink to the sensor spark,
  which streams back to the start point

### Fixed (network design)

* `SolverLauncher` (desktop debug tool) no longer compiled because it
  still used the old 5-parameter signature of
  `LevelRenderer.render`; the call now uses the current signature
  with an explicit drawing area

### Fixed (after session 8, landscape)

* Broken layout after rotating the device with the maze view open:
  the `ShapeRenderer` of the `LevelRenderer` initialized its
  projection matrix only once with the screen size at creation; it is
  now adjusted to the current resolution every frame, so that
  rotation lays out the game view correctly again

### Changed (after session 8, landscape)

* Android now supports portrait and landscape
  (`android:screenOrientation="fullUser"`); rotation happens without
  restarting the activity and respects the device's rotation lock
* Orientation-dependent HUD layout: in portrait the game reserves a
  top bar (points, lives) and a bottom strip (pause button); in
  landscape the HUD elements sit in side columns and the pause button
  moves to the right column
* The maze is only fitted into the remaining play area and no longer
  overlaps the HUD in any orientation (`HudRenderer.playArea`,
  `LevelRenderer` draws into a sub-area)
* Tests for pause button position and play area in both orientations
  including scaling with the display density

### Fixed (after session 8)

* Touch controls on Android: swipe gestures no longer trigger pause
  by accident. Once the finger has moved noticeably, no tap is
  triggered any more; slow but long swipes are recognized as a
  direction request by the distance covered; all thresholds (swipe
  speed, swipe distance, tap tolerance) now scale with the display
  density
* Crash when navigating back on Android (back key or back gesture):
  the predictive back callback runs on the UI thread; screen changes
  are now moved to the render thread via `Gdx.app.postRunnable`,
  since they create GL resources

### Changed (after session 8)

* Own pause button at the bottom center of the game HUD (pause or
  resume icon, scaled with the display density): pausing by tap now
  only works via this button instead of a tap anywhere on the screen;
  after level completion or game over a tap anywhere still continues
* Edge-to-edge display on Android: the game now also draws into the
  display cutout area (`windowLayoutInDisplayCutoutMode`
  `shortEdges`), no more black bars on devices with a notch
* Font size in menus and HUD now scales with the display density
  (`UiScale`), giving much larger, readable text on high-resolution
  devices; font texture with linear filtering for smoother scaling

### Added (session 8)

* Final review documented in `docs/RELEASE_REVIEW.md` (tests,
  reproducible rebuild, manifest, dependency, license and asset
  checks)
* Project version raised to 1.0.0 (preparation for version 1.0)

### Checked (session 8)

* All 89 unit tests green (`./gradlew test`)
* Two clean release builds produce a byte-identical APK (SHA-256
  documented in the review)
* Release manifest without network or system permissions
* Dependencies fully freely licensed (Apache-2.0), no proprietary or
  tracking components

### Open (session 8)

* Decision: `RELEASE_BLOCKED_WITH_FINDINGS` — testing on real
  devices, Fastlane graphics (screenshots, icon PNG, feature
  graphic), signing and human final approval are pending

### Added (session 7)

* Fastlane metadata for German and English (title, short and full
  description, changelog for version code 1)
* New documentation `docs/ARCHITECTURE.md` (modules, packages,
  architecture decisions) and `docs/FDROID_BUILD.md` (reproducible
  build instructions including notes for the F-Droid recipe and
  manifest verification)
* CI workflow (`.github/workflows/ci.yml`): unit tests and Android
  debug build on GitHub Actions
* README brought up to the current project state (release build,
  F-Droid instructions)

### Checked (session 7)

* Unsigned release APK built locally (`android:assembleRelease`,
  6.7 MB); the manifest contains no network or other system
  permissions (only the automatically generated app-own
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`)
* All unit tests green (`./gradlew test`)

### Open (session 7)

* Screenshots, icon PNG and feature graphic for the Fastlane metadata
  (need a real device or graphics export)
* Testing on real Android devices and various display sizes

### Added (session 6)

* Screen flow with main menu (play, select level, settings, about the
  game), level select, settings, high scores, about and license page;
  operated by tapping and on desktop by keyboard; the Android back
  key always goes back one level
* Local storage without permissions (libGDX Preferences behind a
  testable `KeyValueStore` abstraction): sound setting, high score
  list (the ten best completed runs) and highest unlocked level
* Level select: completed levels permanently unlock the next one;
  only unlocked levels can be started
* Six self-made sound effects (`assets/sounds/`): collect, energy
  object, enemy defeated, player hit, level completed, menu
  confirmation; can be switched off completely in the settings
* Event interface of the simulation (`GameEventListener`), through
  which the platform layer plays sounds and saves high scores and
  level progress; the game logic stays free of platform code
* From the game, Escape or the back key leads to the main menu; after
  a game over and after completing level 10 the score is added to the
  high score list automatically
* Tests for settings, high score and progress storage, the
  simulation events and the menu layout and touch mapping logic

### Added (session 5)

* Ten hand-made levels (`assets/levels/level01.txt` to
  `level10.txt`) with growing size (13x11 to 21x18), rising enemy
  count (2 to 4) and teleport pairs in levels 1, 3, 5, 7, 9 and 10
* Teleport mechanics in the simulation: the player appears on the
  connected portal and keeps running in its direction; the target
  portal stays inactive until it is left (no immediate jumping back)
* Documented difficulty curve (`DifficultySettings`): per level faster
  enemies, shorter vulnerability, shorter scatter and longer chase
  phases and shorter respawn waits; level 1 matches the previous
  values, enemies always stay slower than the player
* Level progress: after level completion the next level starts,
  points and lives are carried over; after game over the current
  level starts with a fresh score
* Extra life each time 2000 points are crossed (at most 5 lives)
* New documentation `docs/GAMEPLAY_RULES.md` with rules, point values
  and balancing table
* Automated run-through checks: exactly ten consecutively numbered
  levels, all collectibles and energy objects reachable including
  teleport connections, enemy count rising monotonically; tests for
  teleport travel, extra lives, life cap, carrying over points and
  the difficulty curve

### Added (session 4)

* Four clearly distinguishable enemy types in the `core` module
  (`EnemyActor`, `EnemyType`): Hunter (chases the player directly),
  Predictor (aims several tiles ahead of the player), Interceptor
  (mirrors the player at the first enemy) and Wanderer (seed-driven
  target choice preferring distant junctions)
* Deterministic enemy state machine (`EnemyState`: scatter, chase,
  vulnerable, return, respawn) with a global scatter/chase switch
  (7 s / 20 s)
* Pathfinding via BFS distance fields; at junctions the next step is
  chosen, immediate reversal only on state changes
* Energy objects make enemies vulnerable for a limited time (slower,
  fleeing); vulnerable enemies can be defeated (200 points) and
  return to the start point, where they rejoin after a short wait
* Collision rules: contact with dangerous enemies costs a life and
  resets player and enemies to their start points
* Enemy randomness exclusively via an injectable seed; equal seeds
  and inputs lead to identical runs
* Enemies drawn with a state display that does not rely on color
  alone (circle = dangerous, square = vulnerable, small dot =
  return/respawn)
* Tests for enemy target calculation of all types, no-reversal rule,
  vulnerability, return and respawn, mode switching, collision and
  scoring rules and determinism of complete runs

### Added (session 3)

* Central game state machine (`GameState`: running, paused, level
  cleared, game over) with all transitions in the simulation
* Collectibles and energy objects are collected when walked over and
  disappear from the display
* Scoring (10 points per collectible, 50 points per energy object)
* Lives (starting with 3) with the player figure reset to the start
  point on a life lost and game over on the last life
* Level completion as soon as all normal collectibles are collected
* Pause (P, Escape, space or tap) that stops the simulation
  completely; no waiting time is made up on resume; the app also
  pauses automatically when moving to the background
* Restart of the level after level completion or game over via the
  pause key or a tap
* Simple HUD with points, lives and state message (`HudRenderer`)
* Central tests for all state transitions, collecting, points, lives
  and complete pausing

### Added (session 2)

* Deterministic simulation with a fixed time step (1/60 s) in the
  `core` module (`GameSimulation`); movement is frame-rate
  independent
* Smooth player movement between tile centers with wall collision,
  direction changes at junctions and immediate reversal
  (`PlayerActor`, `Direction`)
* Input buffer: directions requested early are queued and applied
  automatically as soon as they are possible
* Swipe control for touch devices with minimum speed and an axis
  dominance check against unintended direction changes
* Desktop keyboard controls (arrow keys and WASD)
* Player figure drawn at its continuous position
* Unit tests for junctions, input buffer, wall collision, frame-rate
  independence and input mapping

### Added (session 1)

* Tile-based level model in the `core` module (`TileMap`, `TileType`,
  `Level`, `GridPosition`)
* Documented text level file format (`docs/LEVEL_FORMAT.md`)
* Strict level parser with precise error messages and complete
  validation (rectangularity, valid characters, player and enemy
  starts, teleport pairs, closed borders, reachability)
* First test level `assets/levels/level01.txt`
* Test validator that checks all level files in `assets/levels/`
* Simple debug rendering of the loaded level on all platforms

### Added (session 0)

* libGDX project structure with the modules `core`, `android`,
  `desktop` and a shared `assets` directory
* Empty Android and desktop application (placeholder screen)
* JUnit 5 test infrastructure in the `core` module
* CI skeleton (GitHub Actions: tests and Android debug build)
* License GPL-3.0-or-later plus project and architecture
  documentation
* Fastlane metadata skeleton for German and English
