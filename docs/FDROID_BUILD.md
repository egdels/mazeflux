# F-Droid build guide

This guide describes how to build MazeFlux reproducibly from source,
in particular for the F-Droid build process.

## Requirements

* any JDK 17 or newer (no toolchain is fixed; the code is compiled for
  Java 17 with `options.release`)
* Android SDK with platform 36 and current build tools
* no other tools; all dependencies come via Gradle from Maven Central
  or Google Maven

Set the SDK path via `local.properties` (`sdk.dir=<path>`) or the
environment variable `ANDROID_HOME`.

## Build

```bash
# Unit tests of the game logic
./gradlew test

# Unsigned release APK
./gradlew android:assembleRelease
```

The result is located at:

```text
android/build/outputs/apk/release/android-release-unsigned.apk
```

F-Droid signs the APK in its own build process; the project
deliberately contains no signing keys.

## Notes for the F-Droid recipe

The recipe for fdroiddata is `metadata/de.mazeflux.yml`. The release
workflow (`.github/workflows/release.yml`) puts the APK signed by the
developer on the GitHub release; F-Droid builds the same tag and, as
the build is reproducible, ships that signature (`Binaries`,
`AllowedAPKSigningKeys`, the same digest as in
`android/certificate.sha256`). The versionCode comes from `appVersion`
in `gradle.properties` (major·10000 + minor·100 + patch) and is spelled
out there as `appVersionCode` for the update check.

* Module/Gradle task: `android:assembleRelease`
* License: `GPL-3.0-or-later`
* no network access during the build apart from fetching the Maven
  repositories declared in `settings.gradle`
* no prebuilt binary artifacts in the source tree; the native libGDX
  libraries under `android/libs/` are extracted by the
  `copyAndroidNatives` task from the Maven artifacts
  `com.badlogicgames.gdx:gdx-platform` and
  `com.badlogicgames.gdx:gdx-freetype-platform` and can be deleted
  before the build (`rm -rf android/libs`)
* no proprietary dependencies, no Google Play Services
* the manifest declares no permissions at all
* for reproducible builds the release APK contains neither
  version-control info nor dependency metadata, and the ArtProfile
  tasks are disabled (no `baseline.prof`), see `android/build.gradle`

## Verification

After the build, the APK's manifest can be checked:

```bash
aapt dump permissions android/build/outputs/apk/release/android-release-unsigned.apk
```

Expected output: no permissions except the app-private signature
permission generated automatically by AGP/AndroidX,
`de.mazeflux.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (no user
access, not a system permission).
