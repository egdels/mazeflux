# MazeFlux – project rules

* Java 17, libGDX, Gradle. Modules: `core` (all game logic, rendering,
  screens), `desktop` (desktop game, its packages and trial runs), `android`
  (launcher only). No game rules outside `core`.
* Code, code comments and all docs in English. Only `docs/konzept.md`
  (the original brief) stays German; it is local only (in `.gitignore`)
  and must never be committed or published. Fastlane `de-DE` German,
  `en-US` English. The game's UI is German: quote UI labels in German.
* Tests: `./gradlew :core:test`; maze balance: `./gradlew :core:balanceTest`.
* Look at the game with trial runs, which save PNG screenshots:
  `./gradlew desktop:trial -Ptrial="--out DIR [--level N] [--auto M] [--seed S] [--shots 1,4,9] [--steer t:DIR,...] [--tap t:X:Y,...] [--size WxH] [--density D]"`
  (options in `README.md`).
* Mazes are generated, not hand-edited: `python3 tools/mazegen.py --write`.
  Sounds are synthesised: `python3 tools/sfxgen.py`. Figures are painted
  in code (`core/.../render/Art.java`); there are no image assets for them.
  Icons and the store banner are drawn by `java tools/Icon.java`.
* Figures must be own designs and must not resemble characters of any
  existing commercial game. Store texts name no other games or trademarks.
* Commit only locally on a work branch; push only when the owner says so.
  Never commit `.idea/`.
* No dates, timestamps, device names, personal names or emails in
  committed text.
* Never run device tests on the owner's personal phone without asking.
  Use an own headless emulator (AVD `MazeFlux_Test`).
