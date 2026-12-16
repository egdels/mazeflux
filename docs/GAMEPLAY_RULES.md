# Gameplay rules and balancing

This document describes the gameplay rules of MazeFlux and the
difficulty curve. The code in
`core/src/main/java/de/mazeflux/core/sim/` (`GameSimulation`,
`Player`, `Enemy`, `EnemyType`, `DifficultySettings`) is authoritative;
the numbers here are derived from it.

## Goal

The player (a round green glowing figure) eats all dots of a maze to
complete the level. Chasers try to touch it: two in level 1, three in
level 2, four from level 3 on. Energy orbs turn the tables for a short
time.

A run goes from level to level without a break: after
"GESCHAFFT!" (done!) a card shows the result for 3.0 s (a tap skips
it, at the earliest after 1 s), then the next level starts with its
countdown; points and lives carry over. After the tenth maze the mazes
repeat, and the difficulty keeps rising slowly up to level 16. Every
loop through the mazes brings something new (`LevelVariants`,
`DifficultySettings`): from the second loop on (from level 11) the
`DRIFTER` sees 12 instead of 9 tiles far, and there are only two
scatter phases. In every second loop (levels 11–20, 31–40 and so on)
the mazes are mirrored top to bottom (the pen keeps its gate at the
top, the player starts further down). Mirrored mazes play differently,
so in these loops they come in the order of their measured difficulty:
1, 8, 7, 6, 3, 4, 5, 2, 10, 9 (`DifficultySettings.mazeOf`). From the
third loop on (from level 21) only two energy orbs are laid out: the
one nearest to the player start and the farthest one (the other spots
carry normal dots); the `DART` looks 6 instead of 4 tiles ahead.

After a game over the card offers "Nochmal ab Level N" (play again
from level N): this starts that level with 3 lives and 0 points.
"Level neu starten" (restart level) in the pause card starts the level
over, with the lives the player currently has and the score from the
start of the level.

## Simulation

* The simulation runs in fixed steps of 1/120 s and is deterministic:
  the same level, the same inputs and the same seed produce the same
  run. The randomness (random generator SplitMix64) lives in the
  simulation state, so a copy (`GameSimulation.copy()`) continues
  exactly like the original.
* States (`GameState`): `READY` (countdown), `RUNNING`, `DYING`
  (hit animation), `LEVEL_CLEAR`, `GAME_OVER`, `PAUSED`.
* At the start of each level a countdown of 1.8 s runs, after a lost
  life a shorter one of 1.2 s (`GameSimulation.readySeconds()`).
  All figures stand still; a direction already chosen is taken over
  immediately, so the first movement begins with the start of play.

## Controls

* The player moves at 5.0 tiles/s (plus Flow bonus, see below) and
  stops at walls where there is not just one way on.
* The figure takes corners by itself: if the way straight ahead is
  closed and exactly one side is open, it turns there without a swipe
  and without stopping (it cuts the corner as with a swipe). Only at a
  T-junction in front of a wall does it stop and wait for a direction.
* Direction requests are kept for 0.6 s (a good 3 tiles). A swipe
  before a junction turns there. The request only applies to the next
  real junction (at least three exits), though: if the figure passes
  the center of a junction where it did not go, the request expires,
  instead of turning two tiles later at another junction. Straight
  corridor sections keep the request; at a corner, a request towards
  its closed side expires, so the figure does not turn back behind the
  corner.
* The turn happens anywhere within the junction tile, before or after
  its center. The figure cuts the corner: it already moves in the new
  direction and at the same time glides back onto the center line of
  the corridor.
* Late swipe: up to 0.7 tiles past the center of a junction where the
  direction was open, the turn is still taken there; the figure glides
  back onto the junction's line at double speed.
* Reversing is always immediate, even on a tunnel end the figure just
  came out of: it then runs straight back through the tunnel.
* Swipe control (`SwipeTracker`) reacts while the finger is still
  moving: as soon as it has covered 14 dp in a clear direction (longer
  axis at least 1.15 times as long as the other), that direction is
  reported and the measurement starts again from there. A single
  stroke can thus steer several turns in a row (for example an
  L-shaped stroke). A different direction within the same stroke needs
  clearer evidence, though: 24 dp of travel and a 1.6 times longer
  axis, so that a curved thumb stroke does not report an unwanted
  second direction. The opposite of the last reported direction is
  ignored for 150 ms (the finger springs back after a flick). A touch
  with less than 10 dp of travel and no steering counts as a tap.
* The most recently placed finger always steers; a second finger takes
  over immediately.
* On desktop, the arrow keys or WASD steer.
* Pause via the pause button in the top bar, Space/P on desktop, or
  automatically when leaving the app. Back or Escape pauses first; a
  second Back ends the run, records the score and leads to the menu.
  Play resumes via the button of the pause card; after that a
  countdown of 1.2 s runs before the figures move again. A swipe does
  not resume the game.

## Maze

* All mazes are 15×27 tiles (portrait) and are generated by
  `tools/mazegen.py` (see `docs/LEVEL_FORMAT.md`).
* Every maze has its own layout: position and size of the pen, the
  tunnel row, the player's start spot and the spots of the energy orbs
  change from level to level.
* The chasers' pen lies on the center axis and has a gate at the top
  (`=`) that only chasers pass.
* No corridor is longer than 7 steps from one junction to the next.
* Tunnels (`T`) at both ends of a row connect the left and right edge.
  Player and chasers use them; chasers are slowed to 55 % of their
  speed in the tunnel and just before it.

## The chasers

Each chaser is a figure of its own with its own color and shape
(`EnemyType`):

| Type | Look | Chasing behavior |
| ---- | ---- | ----------------- |
| `BRUTE` | red box with eyebrows | runs to the player on the shortest path (breadth-first search) |
| `DART` | violet arrow, points in its direction of travel | aims at the next junction ahead of the player (at most 4 tiles ahead, from level 21: 6) and cuts off its way (`Enemy.isCuttingOff()`); if it is at most 3 steps of path away, it runs straight at it |
| `PINCER` | amber crab | aims at the point opposite the nearest other chasing chaser, mirrored at the player; two chasers thus form a pincer |
| `DRIFTER` | blue star, spins | roams at random; if it sees the player ahead in a straight, open corridor (at most 9 tiles, from level 11: 12; never behind its back), it winds up (0.4 s in levels 1–3, after that 0.25 s) and then charges at it: at 110 % of its speed in level 1, 4 percentage points more per level up to 130 % from level 6, but at most at 98 % of the player's speed |

* Chasers decide on the next tile only at tile centers and never turn
  around on their own. On a switch between scatter and chase and when
  an energy orb is eaten, all active chasers turn around once.
* The other chasers (`DART`, `PINCER`) choose at junctions the
  direction that brings them closest to their target as the crow
  flies. But if the player stands still for longer than 1.5 s, all
  chasing chasers run to it on the shortest path: there is no safe
  hiding place.
* **Endgame:** when only 20 dots are left, the `BRUTE` hunts
  (`GameSimulation.isHunting()`): it no longer takes part in scatter
  phases and is 0.15 tiles/s faster than the other chasers, but at
  most 98 % of the player's speed (`DifficultySettings.huntingSpeed()`).
  After a lost life the hunt only resumes after 4 s of play time. For
  the player, the endgame means (see also "Flow"):
  * Each of the last 20 dots is worth a flat 50 points, regardless of
    Flow.
  * It moves at least as fast as on Flow stage 2 (5.6 tiles/s).
  * It picks up dots on a neighboring tile in passing as soon as it is
    at most 1.06 tiles away from them, for example the first dot of a
    side corridor when crossing the junction.
  * With one dot it also eats the following dots of the same corridor
    section (around corners too) up to the next junction, whose dot is
    still included; tunnels interrupt this.
  * These three endgame aids only apply in mazes with more than 40
    dots (all bundled mazes); a tiny maze would otherwise be swept
    clean with the first dot.
* **Waves:** the chasers alternate between scatter (each retreats to
  its corner) and chase. There are four waves of scatter and chase
  (from level 11 only two); after that they chase permanently. The
  wave clock stands still while a chaser is scared.
* **Pen:** chasers that start in the pen are let out one after another,
  spaced by the release time, and run out through the gate. After a
  lost life the spacing is only 60 %. `Enemy.releaseIn()` tells when a
  chaser leaves the pen, so the display can warn shortly before.

## Energy orbs and eating chasers

* An energy orb (`o`, 50 points) makes all chasers that are not
  currently returning after being eaten edible for the level's scared
  time. Scared chasers are slower and choose at random at junctions.
  They turn dark with a rim in the color of the level's energy orb
  and sweat; in the last 30 % of the time (at least 0.8 s) the rim
  flashes white. If the orb is eaten on the highest Flow stage, the
  effect lasts 1.5 s longer.
* Eaten chasers are worth 250, 500, 1000 and 2000 points in turn
  (chain, restarts with every orb). After every eaten chaser the game
  pauses for 0.35 s.
* An eaten chaser becomes a glowing core that returns to the pen at 11
  tiles/s, rests there for 0.5 s and then runs out again.
* A scared chaser is eaten from 0.85 tiles of distance already, while
  a dangerous chaser only catches the player from 0.6 tiles; close
  encounters thus go in the player's favor. Being caught costs a
  life. After that the round starts over: player and chasers back to
  their start spots, waves from the beginning, Flow at 0; eaten dots
  stay eaten.

## Flow

Eating dots without a pause builds up *Flow*:

* Every 8 dots in a row raise the Flow by one stage, up to at most
  stage 4.
* A dot is worth 10 × (1 + Flow stage) points, i.e. 10 to 50 (in the
  endgame a flat 50).
* Each Flow stage makes the player 6 % faster (up to 6.2 tiles/s).
* On the tiles of a tunnel (without dots) the Flow clock does not run.
* If 0.7 s pass without an eaten dot, one Flow stage is lost (not the
  whole Flow), and the next time window of 0.7 s begins; going from
  stage 4 to 0 thus takes 2.8 s. Each loss is reported by
  `GameEventListener.onFlowBroken(previousLevel)`. How much of the
  time window is left is returned by `GameSimulation.flowWindowLeft()`
  (1 to 0). An energy orb keeps the Flow alive but does not count as a
  dot.
* The speed bonus of a lost stage fades out over 1 s instead of
  braking the figure abruptly.
* On the highest stage an energy orb extends the scared time by 1.5 s.

## Bonus gem

After 35 % and after 75 % of the dots have been eaten, a gem appears
and stays for 9 s. Up to level 3 it is worth 1000 points, after that
200 more per level, at most 3000 (from level 13). It appears a little
off the player's path: on a tile 6 to 12 steps ahead (without turning
back) whose path turns off at at least one junction, so the player has
to decide to go for it; at least 6 steps of path and 6 tiles as the
crow flies away from every dangerous chaser (including one that is
just leaving the pen), preferably empty. If there is no such tile, it
takes a safe tile 6 to 12 steps ahead; otherwise it takes a random
safe tile at least 4 steps from the player, preferably empty, below
the pen and in the middle. If a life is lost while a gem is out, it
reappears when the round restarts (full 9 s). A ring around the gem
shrinks with the remaining time; in the last 2 s it flashes.

## On-screen aids

* When at most 20 dots are left, they glow brighter and grow larger.
* When at most 20 dots are left, a golden arrow next to the player
  points to the nearest dot (by path), as long as it is more than
  2.5 tiles away.
* A chaser in the pen flashes briefly before it comes out.
* When the Flow breaks, the Flow display flashes red.

## Points and lives

| Event | Points |
| ----- | ------ |
| Dot | 10 × (1 + Flow stage), in the endgame 50 |
| Energy orb | 50 |
| Eating chasers (1st/2nd/3rd/4th per orb) | 250 / 500 / 1000 / 2000 |
| Gem | 1000 up to level 3, then + 200 per level, at most 3000 |

* Starting lives: 3, maximum: 5.
* Extra life: every 20,000 points (as long as the maximum is not
  reached).

## Difficulty curve

The player's speed stays the same in all levels, so the controls
never feel different. Per level these change (`DifficultySettings`,
constant from level 16):

* Chaser speed: 3.75 tiles/s + 0.1 per level up to level 10, after
  that + 0.035 per level up to 4.86 (0.97 × player speed) in level 16
* Speed of scared chasers: 2.5 tiles/s + 0.05 per level, at most
  2.6 (from level 3)
* Scared time: 7.0 s − 0.35 s per level, at least 4.5 s
* Release spacing in the pen: 4.0 s − 0.3 s per level up to level 10,
  after that − 0.1 s per level down to 0.8 s
* Scatter: 7.0 s − 0.4 s per level, at least 3.0 s; in levels 1–10
  the third wave has 70 %, the fourth 50 % of it, from level 11 there
  are only two scatter phases (100 % and 50 %)
* Chase: 18 s + 1 s per level

| Level | Chaser | Scared speed | Scared (s) | Release (s) | Scatter (s) | Chase (s) |
| ----- | ------ | ------------ | ---------- | ----------- | ----------- | --------- |
| 1     | 3.75   | 2.50         | 7.00       | 4.0         | 7.0         | 18        |
| 2     | 3.85   | 2.55         | 6.65       | 3.7         | 6.6         | 19        |
| 3     | 3.95   | 2.60         | 6.30       | 3.4         | 6.2         | 20        |
| 4     | 4.05   | 2.60         | 5.95       | 3.1         | 5.8         | 21        |
| 5     | 4.15   | 2.60         | 5.60       | 2.8         | 5.4         | 22        |
| 6     | 4.25   | 2.60         | 5.25       | 2.5         | 5.0         | 23        |
| 7     | 4.35   | 2.60         | 4.90       | 2.2         | 4.6         | 24        |
| 8     | 4.45   | 2.60         | 4.55       | 1.9         | 4.2         | 25        |
| 9     | 4.55   | 2.60         | 4.50       | 1.6         | 3.8         | 26        |
| 10    | 4.65   | 2.60         | 4.50       | 1.3         | 3.4         | 27        |
| 11    | 4.69   | 2.60         | 4.50       | 1.2         | 3.0         | 28        |
| 12    | 4.72   | 2.60         | 4.50       | 1.1         | 3.0         | 29        |
| 13    | 4.76   | 2.60         | 4.50       | 1.0         | 3.0         | 30        |
| 14    | 4.79   | 2.60         | 4.50       | 0.9         | 3.0         | 31        |
| 15    | 4.83   | 2.60         | 4.50       | 0.8         | 3.0         | 32        |
| 16+   | 4.86   | 2.60         | 4.50       | 0.8         | 3.0         | 33        |

No dangerous chaser is ever faster than 98 % of the player's speed
(4.9 tiles/s): this also applies to the charging `DRIFTER` and the
hunting `BRUTE`. On a straight, the player can thus outrun every
chaser.

**Which chasers take part** (`DifficultySettings.roster`): every level
brings a new chaser. Level 1 has the `BRUTE` and the roaming
`DRIFTER`, level 2 adds the `DART`, from level 3 all four play
(`BRUTE`, `DART`, `PINCER`, `DRIFTER`). The maze file sets the start
spots (`1`–`4`); start spot 1 (above the gate) always gets the
`BRUTE`. If a maze has fewer start spots than chasers, the simulation
puts the rest on free tiles of the pen.

The ten mazes are ordered by their measured difficulty (look-ahead
test player against all four chasers), the easiest first. The energy
orbs lie differently in every maze: one per quarter, at least 8 steps
from the player's start and 6 from the gate, at least 5 steps from the
corners, not at the pen or on the center axis, and at other places
than in the other mazes; no maze mirrors its orbs.

## Checks

* `./gradlew :core:test` checks all level files
  (`AssetLevelValidationTest`, `LevelSolvabilityTest`) and the rules
  above (`GameSimulationTest`), among them turning, Flow, chain, pen,
  gem, pause and copies of the simulation.
* `GameSimulationTest` also lets the computer player (`AutoPlayer`)
  play the first maze; as a rule it has to clear it.
* `./gradlew :core:balanceTest` (under a minute) lets a look-ahead
  test player (`LookaheadPlayer`, tries all directions on copies of
  the simulation) play levels 1 to 20 ten times each, as they occur in
  the game (i.e. mirrored from level 11). It fails if a level is
  cleared fewer than eight times or costs more than 2.5 lives per run,
  if a level costs more than 1.2 lives per run more than the previous
  one (at most 5 lives per run counted), if levels 1 to 3 cost more
  than 0.6 lives on average, or if they are not easier than levels 8
  to 10.
* How the game feels and looks is checked with trial runs:
  `./gradlew desktop:trial` plays the game invisibly (on request with
  the `AutoPlayer`) and saves screenshots, see `README.md`.
