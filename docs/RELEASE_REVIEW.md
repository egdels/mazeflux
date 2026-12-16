# Final review for version 1.0 (session 8)

> **Note:** This review describes the state before the rebuild
> (see `CHANGELOG.md`). Figures such as the number of tests, the
> simulation step, the APK size and the checksum are outdated; a
> review of the new version is still pending.

This document summarizes the final review according to session 8 of
the implementation brief (`docs/konzept.md`).

## 1. Test run

* `./gradlew test`: **successful**, 89 unit tests in 13 test classes,
  0 failures.
* Covered: level parser and validation, solvability of all ten
  levels, movement/input buffer, state transitions, enemy behavior
  and determinism, teleport and scoring logic, persistence, menu
  layout and input mapping.

## 2. Release build and reproducibility

* `./gradlew clean android:assembleRelease`: **successful**
  (unsigned APK, approx. 7.0 MB).
* Two consecutive clean builds produce a byte-identical APK (SHA-256:
  `530a2d5cc8905e077264448ce23db9eb030525a7d2d5d7c1f9e2704a49d0ebf5`).
* Manifest check of the release APK (`aapt2 dump permissions`):
  no network or system permissions; only the automatically generated
  app-private `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.

## 3. Dependency check

* `core`: only `com.badlogicgames.gdx:gdx:1.13.1`
  (+ `gdx-jnigen-loader`), license Apache-2.0.
* `android`: additionally `gdx-backend-android:1.13.1` and,
  transitively, `androidx.core` (with AndroidX/Kotlin stdlib
  dependencies, each Apache-2.0) as well as
  `com.google.guava:listenablefuture:1.0` (Apache-2.0).
* No proprietary SDKs, no network, analytics, Firebase or Play
  Services dependencies.

## 4. License and asset check

* Project license: GPL-3.0-or-later (`LICENSE` present).
* `ASSET_LICENSES.md` documents all assets (icon, ten level files,
  six sound effects) as self-made under GPL-3.0-or-later; no assets
  of unclear origin.
* Required documents present: `README.md`, `CONTRIBUTING.md`,
  `AI_POLICY.md`, `PRIVACY.md`, `CHANGELOG.md`,
  `docs/ARCHITECTURE.md`, `docs/LEVEL_FORMAT.md`,
  `docs/GAMEPLAY_RULES.md`, `docs/FDROID_BUILD.md`.

## 5. Code review (sample / structure)

* Game logic entirely in the `core` module; the `android` module
  contains only the launcher and resources, no game rules.
* Fixed simulation step (1/60 s), randomness only via an injectable
  seed, state changes centralised in `GameSimulation`/`GameState`.
* No network access, no dynamically loaded code.

## 6. Version preparation

* Project version raised to `1.0.0` (`build.gradle`),
  `versionCode 1` unchanged; Fastlane changelogs (`1.txt`) present
  for German and English.

## 7. Open findings

The following points of the definition of done are still open and
block the release recommendation:

1. **Testing on real devices:** So far the game has only been
   verified on the JVM (unit tests); the required testing on at
   least two real Android devices is still pending.
2. **Fastlane graphics:** Screenshots (at least three), icon PNG and
   feature graphic are still missing (they need a real device or a
   graphics export).
3. **Signing:** Only an unsigned release APK exists; signing is done
   by the maintainer or by F-Droid.
4. **Final human approval:** The documented approval by the
   maintainer is still pending.

## 8. Decision

```text
RELEASE_BLOCKED_WITH_FINDINGS
```

All criteria that can be checked automatically are met. Once the
four open findings (device tests, graphics, signing, approval) are
resolved, the status can be set to `PRODUCT_1_0_READY_FOR_RELEASE`
without any further code changes.
