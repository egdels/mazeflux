# Abschlussreview für Version 1.0 (Sitzung 8)

> **Hinweis:** Dieses Review beschreibt den Stand vor dem Neuaufbau
> (siehe `CHANGELOG.md`). Zahlen wie Testanzahl, Simulationsschritt,
> APK-Größe und Prüfsumme sind veraltet; ein Review der neuen Version
> steht noch aus.

Dieses Dokument fasst das Abschlussreview gemäß Sitzung 8 des
Umsetzungsauftrags (`docs/konzept.md`) zusammen.

## 1. Testausführung

* `./gradlew test`: **erfolgreich**, 89 Unit-Tests in 13 Testklassen,
  0 Fehlschläge.
* Abgedeckt: Levelparser und -validierung, Lösbarkeit aller zehn
  Level, Bewegung/Eingabepuffer, Zustandsübergänge, Gegnerverhalten
  und Determinismus, Teleport und Punktelogik, Persistenz,
  Menü-Layout und Eingabezuordnung.

## 2. Release-Build und Reproduzierbarkeit

* `./gradlew clean android:assembleRelease`: **erfolgreich**
  (unsigniertes APK, ca. 7,0 MB).
* Zwei aufeinanderfolgende Clean-Builds erzeugen ein byteidentisches
  APK (SHA-256:
  `530a2d5cc8905e077264448ce23db9eb030525a7d2d5d7c1f9e2704a49d0ebf5`).
* Manifestprüfung des Release-APK (`aapt2 dump permissions`):
  keine Netzwerk- oder Systemberechtigungen; nur die automatisch
  erzeugte app-eigene `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.

## 3. Abhängigkeitsprüfung

* `core`: ausschließlich `com.badlogicgames.gdx:gdx:1.13.1`
  (+ `gdx-jnigen-loader`), Lizenz Apache-2.0.
* `android`: zusätzlich `gdx-backend-android:1.13.1` und transitiv
  `androidx.core` (mit AndroidX-/Kotlin-stdlib-Abhängigkeiten,
  jeweils Apache-2.0) sowie `com.google.guava:listenablefuture:1.0`
  (Apache-2.0).
* Keine proprietären SDKs, keine Netzwerk-, Analytics-, Firebase-
  oder Play-Services-Abhängigkeiten.

## 4. Lizenz- und Assetprüfung

* Projektlizenz: GPL-3.0-or-later (`LICENSE` vorhanden).
* `ASSET_LICENSES.md` dokumentiert alle Assets (Icon, zehn
  Leveldateien, sechs Soundeffekte) als selbst erstellt unter
  GPL-3.0-or-later; keine Assets unklarer Herkunft.
* Erforderliche Dokumente vorhanden: `README.md`, `CONTRIBUTING.md`,
  `AI_POLICY.md`, `PRIVACY.md`, `CHANGELOG.md`,
  `docs/ARCHITECTURE.md`, `docs/LEVEL_FORMAT.md`,
  `docs/GAMEPLAY_RULES.md`, `docs/FDROID_BUILD.md`.

## 5. Code-Review (Stichprobe / Struktur)

* Spiellogik vollständig im `core`-Modul; das `android`-Modul enthält
  nur den Launcher und Ressourcen, keine Spielregeln.
* Fester Simulationsschritt (1/60 s), Zufall nur über injizierbaren
  Seed, Zustandswechsel zentral in `GameSimulation`/`GameState`.
* Keine Netzwerkzugriffe, kein dynamisch nachgeladener Code.

## 6. Versionsvorbereitung

* Projektversion auf `1.0.0` angehoben (`build.gradle`),
  `versionCode 1` unverändert; Fastlane-Changelogs (`1.txt`) für
  Deutsch und Englisch vorhanden.

## 7. Offene Findings

Die folgenden Punkte der Definition of Done sind noch offen und
blockieren die Release-Empfehlung:

1. **Prüfung auf realen Geräten:** Das Spiel wurde bislang nur auf
   der JVM (Unit-Tests) verifiziert; die geforderte Prüfung auf
   mindestens zwei realen Android-Geräten steht aus.
2. **Fastlane-Grafiken:** Screenshots (mindestens drei), Icon-PNG und
   Feature Graphic fehlen noch (benötigen ein reales Gerät bzw.
   Grafikexport).
3. **Signierung:** Es liegt nur ein unsigniertes Release-APK vor;
   die Signatur erfolgt beim Maintainer bzw. durch F-Droid.
4. **Menschliche Abschlussfreigabe:** Die dokumentierte Freigabe
   durch den Maintainer steht aus.

## 8. Entscheidung

```text
RELEASE_BLOCKED_WITH_FINDINGS
```

Alle automatisiert prüfbaren Kriterien sind erfüllt. Nach Erledigung
der vier offenen Findings (Gerätetests, Grafiken, Signierung,
Freigabe) kann der Status auf `PRODUCT_1_0_READY_FOR_RELEASE`
gesetzt werden, ohne dass weitere Codeänderungen erforderlich sind.
