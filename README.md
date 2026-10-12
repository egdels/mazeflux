# MazeFlux

MazeFlux is an open-source maze chase game for Android. You steer a
small autonomous unit through digital network mazes, collect energy
fragments and avoid corrupted system processes.

* fully offline, no ads, no telemetry, no in-app purchases
* no Android permissions required
* free assets only, documented in [ASSET_LICENSES.md](ASSET_LICENSES.md)
* built with Java, [libGDX](https://libgdx.com/) and Gradle
* intended for release on F-Droid

Project status: **Session 7 – Android hardening and F-Droid
preparation.** The game is feature complete: ten levels, four enemy
types, full screen flow, audio and local persistence. Remaining work
before 1.0: screenshots, real device testing and the final review.

## Modules

| Module    | Purpose                                                   |
|-----------|-----------------------------------------------------------|
| `core`    | All game logic, platform independent, unit tested         |
| `android` | Android launcher and platform integration only            |
| `desktop` | Desktop launcher for development, debugging and tests     |
| `assets`  | Shared runtime assets (graphics, audio, levels)           |

## Building

Requirements: JDK 17 (or newer), Android SDK (platform 36) for the
Android build. Create a `local.properties` file with `sdk.dir=<path>`
or set `ANDROID_HOME`.

```bash
# run unit tests
./gradlew test

# run the desktop build (development only); the window imitates a
# phone in portrait, --landscape opens a large landscape window instead
./gradlew desktop:run
./gradlew desktop:run --args="--landscape"

# check that every level is playable and the difficulty rises
# (simulated test players, takes several minutes)
./gradlew core:balanceTest

# watch the auto-solver play through all levels (development only)
# optional: -PsolverArgs="<startLevel> <speedFactor>"
./gradlew desktop:runSolver

# build the Android debug APK
./gradlew android:assembleDebug

# build the unsigned Android release APK
./gradlew android:assembleRelease
```

See [docs/FDROID_BUILD.md](docs/FDROID_BUILD.md) for the F-Droid
build instructions.

## Documentation

* [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) – module and code architecture
* [docs/LEVEL_FORMAT.md](docs/LEVEL_FORMAT.md) – level file format
* [docs/GAMEPLAY_RULES.md](docs/GAMEPLAY_RULES.md) – gameplay rules
* [docs/FDROID_BUILD.md](docs/FDROID_BUILD.md) – F-Droid build instructions
* [AI_POLICY.md](AI_POLICY.md) – policy on AI assistance
* [PRIVACY.md](PRIVACY.md) – privacy statement
* [CONTRIBUTING.md](CONTRIBUTING.md) – contribution guidelines

## License

MazeFlux is licensed under the GNU General Public License, version 3
or later (GPL-3.0-or-later). See [LICENSE](LICENSE).
