# MazeFlux

MazeFlux is an open-source maze chase game for Android, Windows, macOS
and Linux. You steer a
round green glow through neon mazes, eat every dot and keep out of the
way of four chasers that each hunt in their own way. Energy orbs turn
the tables for a few seconds, and eating dots without a gap builds up
*flow*, which multiplies your points.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="MazeFlux in play" width="270">

Get it on F-Droid (Android) or from the
[releases](https://github.com/egdels/mazeflux/releases) (Android,
Windows, macOS, Linux).

* fully offline, no ads, no telemetry, no in-app purchases
* no Android permissions required
* free assets only, documented in [ASSET_LICENSES.md](ASSET_LICENSES.md)
* built with Java, [libGDX](https://libgdx.com/) and Gradle
* intended for release on F-Droid; desktop packages on the release page

Project status: the gameplay, art, mazes and sounds were rebuilt from
scratch for version 1.0 (see [CHANGELOG.md](CHANGELOG.md)). Ten
generated portrait mazes, four chasers, flow combo, bonus gem, extra
lives, full screen flow, audio and local persistence. All art is
painted in code at startup and all sounds are synthesised by a script
in this repository; there are no image files for the figures.

## Modules

| Module    | Purpose                                                   |
|-----------|-----------------------------------------------------------|
| `core`    | All game logic, platform independent, unit tested         |
| `android` | Android launcher and platform integration only            |
| `desktop` | Desktop game (Windows, macOS, Linux), its packages and trial runs |
| `assets`  | Shared runtime assets (levels, sounds, font)              |
| `tools`   | Scripts that generate the mazes, the sounds and the icons |

## Building

Requirements: any JDK 17 or newer to run Gradle (the code is compiled
for Java 17 with it), Android SDK (platform 36) for the Android build. Create a `local.properties` file with `sdk.dir=<path>`
or set `ANDROID_HOME`.

```bash
# run unit tests
./gradlew :core:test

# play every maze with a look-ahead test player (under a minute)
./gradlew :core:balanceTest

# play on the desktop; --portrait imitates a phone instead of the
# landscape window
./gradlew desktop:run
./gradlew desktop:run --args="--portrait"

# trial run: plays the game in a hidden window at a fixed frame time
# and saves PNG screenshots (development only, see below)
./gradlew desktop:trial -Ptrial="--out /tmp/shots --level 3 --auto 1 --shots 1,4,9"

# build the Android debug APK
./gradlew android:assembleDebug

# build the unsigned Android release APK
./gradlew android:assembleRelease
```

### Trial runs

`desktop:trial` (`de.mazeflux.desktop.TrialLauncher`) starts the real
game in an invisible window, advances it by exactly 1/60 s per frame
and writes screenshots named `shot_NN_TTT.Ts.png` into the output
directory. It exits after the last screenshot. Options, passed as one
string in `-Ptrial="..."`:

| Option | Meaning |
|--------|---------|
| `--out DIR` | output directory (required) |
| `--level N` | start a game at level N; without it the menu is shown |
| `--auto M` | the computer player (`AutoPlayer`) plays with caution margin M (0..3) |
| `--seed S` | seed for the chasers' random choices (default 1) |
| `--shots t1,t2,...` | game seconds at which screenshots are taken (default 1) |
| `--steer t:DIR,...` | direction wishes at given seconds, DIR is `UP`, `DOWN`, `LEFT` or `RIGHT` |
| `--tap t:X:Y[:HOLD],...` | taps at pixel positions (origin top left) at given seconds; the finger lifts after HOLD seconds (default 0.1) |
| `--key t:NAME,...` | key presses at given seconds, names as libGDX writes them (`Up`, `Down`, `Left`, `Right`, `Space`, `Enter`, `Escape`, `P`) |
| `--size WxH` | window size in pixels (default 1080x2340) |
| `--density D` | display density used for UI scaling (default 2.75) |

For testing, all ten levels can be unlocked: on desktop with the system
property `mazeflux.unlockAllLevels=true`
(`./gradlew desktop:run -Dmazeflux.unlockAllLevels=true`; for trial
runs `JAVA_TOOL_OPTIONS=-Dmazeflux.unlockAllLevels=true`), on Android
(debug builds only) with the boolean intent extra `unlockAllLevels`.

### Generated content

```bash
# regenerate the ten mazes into assets/levels/ (without --write: print only)
python3 tools/mazegen.py --write

# regenerate all sound effects into assets/sounds/
python3 tools/sfxgen.py

# redraw the app icon for Android (adaptive layers incl. monochrome),
# the desktop (PNG, ICO, ICNS, window icons) and the store
java tools/Icon.java
```

The Python scripts are deterministic (fixed seeds) and need only the
Python standard library; `Icon.java` needs only a JDK.

See [docs/FDROID_BUILD.md](docs/FDROID_BUILD.md) for the F-Droid
build instructions.

## Desktop

The desktop game is played with the cursor keys (or WASD); Space, P
or Escape pause, and on the cards (pause, game over) the cursor keys
choose a button and Enter or Space presses it. The mouse works like a
finger. Progress and settings are kept in the folder `.mazeflux` in
the user's home.

| System | Package | Without installing |
|--------|---------|--------------------|
| Windows | `MazeFlux-…-windows-x86_64.msi` | `MazeFlux-…-windows-x86_64.zip` |
| macOS | `MazeFlux-…-macos-arm64.dmg` (Apple silicon), `…-macos-x86_64.dmg` (Intel) | – |
| Linux | `mazeflux_…_amd64.deb`, `mazeflux_…_arm64.deb` | `MazeFlux-…-linux-x86_64.tar.gz`, `…-linux-arm64.tar.gz` |
| any | `MazeFlux-…-jar.zip`, for a Java 17 or newer of one's own: `MazeFlux.bat` or `mazeflux.sh` | |

The packages bring their own small Java runtime and are made only for
the system and processor the build runs on:

```bash
./gradlew :desktop:installer   # .dmg, .msi (needs WiX 3) or .deb (needs fakeroot)
./gradlew :desktop:portable    # .zip (Windows) or .tar.gz (Linux)
./gradlew :desktop:appImage    # the app folder (macOS: MazeFlux.app)
./gradlew :desktop:jars        # the .jar files for every system
```

Each installer has a `.cdx.json` (CycloneDX) beside it that lists what
is inside. The desktop packages are not signed: check them against the
`SHA256SUMS` of the release. So the systems warn at the first start:
on macOS open the game once, then choose "Open Anyway" in System
Settings → Privacy & Security; on Windows choose "More info" → "Run
anyway" in the SmartScreen window. What they bring along from others is in
[THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

**Releases.** The workflows in `.github/workflows` build and test every
push on all systems. Pushing a tag such as `v1.0.0` (it has to match
`appVersion` in `gradle.properties`) builds the packages for Android,
Windows, Linux and macOS and puts them on a GitHub release with
checksums; `v1.0.0-rc1` makes a pre-release (its files carry the plain version,
1.0.0, like the final release). The Android key is only
in the environment `release` and never in the same job as the build;
`android/certificate.sha256` names the certificate the APK has to
carry. The Java a package brings is checked against a minimum version
in `desktop/packaging/packaging.gradle`; raise it with every release.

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
