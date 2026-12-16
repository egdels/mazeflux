# F-Droid-Buildanleitung

Diese Anleitung beschreibt, wie MazeFlux reproduzierbar aus dem
Quellcode gebaut wird, insbesondere für den F-Droid-Buildprozess.

## Voraussetzungen

* JDK 17 (oder neuer)
* Android SDK mit Plattform 36 und aktuellen Build-Tools
* keine weiteren Werkzeuge; alle Abhängigkeiten kommen über Gradle
  aus Maven Central bzw. Google Maven

Den SDK-Pfad über `local.properties` (`sdk.dir=<pfad>`) oder die
Umgebungsvariable `ANDROID_HOME` setzen.

## Build

```bash
# Unit-Tests der Spiellogik
./gradlew test

# Unsigniertes Release-APK
./gradlew android:assembleRelease
```

Das Ergebnis liegt unter:

```text
android/build/outputs/apk/release/android-release-unsigned.apk
```

F-Droid signiert das APK im eigenen Buildprozess; das Projekt
enthält bewusst keine Signaturschlüssel.

## Hinweise für das F-Droid-Rezept

* Modul/Gradle-Task: `android:assembleRelease`
* Lizenz: `GPL-3.0-or-later`
* keine Netzwerkzugriffe während des Builds außer dem Laden der in
  `settings.gradle` deklarierten Maven-Repositories
* keine vorgebauten Binärartefakte im Quellbaum; die nativen
  libGDX-Bibliotheken unter `android/libs/` werden vom Task
  `copyAndroidNatives` aus den Maven-Artefakten
  `com.badlogicgames.gdx:gdx-platform` und
  `com.badlogicgames.gdx:gdx-freetype-platform` extrahiert und können vor dem
  Build gelöscht werden (`rm -rf android/libs`)
* keine proprietären Abhängigkeiten, keine Google-Play-Services
* das Manifest deklariert keinerlei Berechtigungen
* für reproduzierbare Builds enthält die Release-APK weder
  Versionsverwaltungs-Infos noch Abhängigkeits-Metadaten, und die
  ArtProfile-Tasks sind abgeschaltet (keine `baseline.prof`), siehe
  `android/build.gradle`

## Verifikation

Nach dem Build kann das Manifest des APK geprüft werden:

```bash
aapt dump permissions android/build/outputs/apk/release/android-release-unsigned.apk
```

Erwartete Ausgabe: keine Berechtigungen außer der von AGP/AndroidX
automatisch erzeugten, app-eigenen Signaturberechtigung
`de.mazeflux.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (kein
Nutzerzugriff, keine Systemberechtigung).
