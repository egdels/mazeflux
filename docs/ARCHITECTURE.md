# Architektur

Dieses Dokument beschreibt den Modulaufbau und die wichtigsten
Architekturentscheidungen von MazeFlux.

## Module

| Modul     | Aufgabe                                                        |
|-----------|----------------------------------------------------------------|
| `core`    | Gesamte Spiellogik, Rendering und Screens, plattformunabhängig |
| `android` | Nur Android-Einstiegspunkt und Plattformintegration            |
| `desktop` | Desktop-Einstiegspunkt für Entwicklung (`DesktopLauncher`) und automatisierte Probeläufe (`TrialLauncher`) |
| `assets`  | Gemeinsame Laufzeit-Assets (Level, Sounds, Schrift)            |
| `tools`   | Python-Skripte, die Labyrinthe (`mazegen.py`) und Sounds (`sfxgen.py`) erzeugen |

Regel: Die Module `android` und `desktop` enthalten keinerlei
Spielregeln (Gegnerverhalten, Kollisionen, Punkte, Levelzustände).
Sie initialisieren lediglich das libGDX-Backend und übergeben an
`de.mazeflux.core.MazeFluxGame`.

## Pakete im `core`-Modul

| Paket     | Inhalt                                                          |
|-----------|-----------------------------------------------------------------|
| `level`   | Levelmodell (`TileMap`, `TileType`, `Level`, `GridPosition`) strikter Parser (`LevelParser`, `LevelParseException`) und Varianten der späteren Runden (`LevelVariants`: gespiegelt, nur zwei Energiekugeln) |
| `sim`     | Deterministische Simulation (`GameSimulation`, `Player`, `Enemy`, `EnemyType`, `GameState`, `DifficultySettings`, `Direction`, `GameEventListener`) und Computerspieler (`AutoPlayer`) |
| `input`   | Wischsteuerung (`SwipeTracker`, `SwipeInput`), Tastatur (`KeyboardController`), Zurück-Taste (`BackKeyFilter`) |
| `render`  | In Code gemalte Grafik (`Painter`, `Art`, `MazePainter`, `Figures`, `Palette`), Zeichnen (`Brush`, `WorldRenderer`, `Hud`, `Effects`), Schrift und Skalierung (`UiFont`, `UiScale`, `SafeInsets`) |
| `screens` | Bildschirmfluss (Menü, Spiel, Levelauswahl, Spielanleitung, Einstellungen, Bestenliste, Über, Lizenzen) |
| `save`    | Lokale Speicherung hinter der `KeyValueStore`-Abstraktion (Einstellungen, Highscores, Fortschritt) |
| `audio`   | Soundeffekte hinter der `SoundPlayer`-Abstraktion               |
| `haptics` | Haptisches Feedback hinter der `Haptics`-Abstraktion            |

## Zentrale Entscheidungen

### Fester Simulationsschritt und Determinismus

Die Simulation läuft mit einem festen Zeitschritt von 1/120 s
(`GameSimulation.STEP`). `advance(delta)` sammelt die Frame-Zeit und
führt ganze Schritte aus; das Spielverhalten ist dadurch
framerateunabhängig. Der Zufall ist ein kleiner SplitMix64-Generator,
dessen Zustand Teil der Simulation ist; gleiche Level, Eingaben und
Seeds erzeugen identische Läufe, und `GameSimulation.copy()` liefert
eine unabhängige Kopie, die exakt wie das Original weiterläuft (für
vorausschauende Computerspieler).

Spieler und Gegner merken sich ihre Position vor dem letzten Schritt;
der `WorldRenderer` interpoliert mit `GameSimulation.alpha()`, damit
die Bewegung auch bei 90/120 Hz gleichmäßig wirkt.

### Testbarkeit ohne Plattform

Die Spiellogik hängt nicht von laufendem libGDX oder Android ab:

* `KeyValueStore` abstrahiert die Speicherung; Tests verwenden
  `InMemoryKeyValueStore`, die Laufzeit `PreferencesKeyValueStore`
  (libGDX Preferences, keine Berechtigungen).
* `SoundPlayer` abstrahiert Audio, `Haptics` die Vibration (Android:
  View-Haptik ohne Berechtigung; Desktop und Tests: `Haptics.NO_OP`).
* Die Simulation meldet Ereignisse (Punkt, Kugel, Jäger gefressen,
  Treffer, Flow-Stufe, Edelstein, Zusatzleben, Level geschafft,
  Game-over) über `GameEventListener`. Der `GameScreen` setzt sie in
  Sounds, Effekte, Haptik, Highscores und Levelfortschritt um.
* Alle Regeln sind headless mit JUnit 5 testbar
  (`./gradlew :core:test`).

### Zustandsverwaltung

Spielzustände (`GameState`: bereit, laufend, Treffer, Level geschafft,
Game-over, pausiert) werden zentral in der Simulation verwaltet. Pause
hält die Simulation vollständig an. Geht die App in den Hintergrund,
pausiert `GameScreen.pause()` und sichert den laufenden Punktestand;
verliert das Fenster nur den Fokus (Benachrichtigungsleiste), meldet
`AndroidLauncher.onWindowFocusChanged` das über
`MazeFluxGame.focusLost()`. Weiter geht es über den Knopf „Weiter“
mit einem Countdown von 1,2 s. Der
`GameScreen` führt einen Lauf von Level zu Level weiter; nach dem
zehnten Labyrinth wiederholen sich die Labyrinthe in veränderter Form
(`DifficultySettings.mazeOf`, `LevelVariants.forLevel`), die
Schwierigkeit (`DifficultySettings`) steigt bis Level 16.

### Steuerung

`SwipeTracker` wertet die Fingerbewegung schon während des Wischens
aus: Alle 14 dp in einer klaren Richtung wird ein Richtungswunsch
gemeldet, sodass ein Strich mehrere Kurven steuern kann. `Player`
puffert Wünsche 0,6 s, biegt überall innerhalb der Kreuzungskachel ab
und schneidet dabei die Kurve. Einzelheiten in
`docs/GAMEPLAY_RULES.md`.

### Grafik ohne Bilddateien

Es gibt keine Bilddateien für Figuren oder Labyrinth. `Painter` ist
ein kleiner Software-Rasterer, der Formen aus vorzeichenbehafteten
Distanzfunktionen (Kreis, Ellipse, abgerundetes Rechteck, Kapsel,
Polygon, Vereinigung, Differenz, Umriss) mit Kantenglättung füllt. `Art` malt
damit beim Start alle Sprites einmal in 128×128-Texturen
(Mipmaps, vormultipliziertes Alpha): Spieler (Kugel), die vier Jäger
(Kasten, Pfeil, Krabbe, Stern), Glühen, Funken, Ring, Edelstein, Punkte (Rauten), Blatt, Augenbrauen, Zähne, Scheren, Schweißtropfen, Schloss u. a. Die
Formen sind weiß mit eingebackener Schattierung und werden beim
Zeichnen eingefärbt (`Palette`, eigenes Farbthema je Level).
`MazePainter` malt das Labyrinth je Level und Kachelgröße einmal als
Textur: Gänge sind Kapseln zwischen Kachelmitten, eine morphologische
Öffnung über exakte euklidische Distanztransformationen rundet die
Ecken, die Wände erscheinen als erhabene Blöcke mit Fase und
Schatten. Gemalte Texturen nutzen `PaintedTextureData` und werden
nach einem Verlust des GL-Kontexts neu gemalt. `Figures` setzt aus den
Sprites die Figuren mit Gesichtern, Stimmungen und Animationen
zusammen (Spiel und Menüs).

`Brush` zeichnet Sprites zentriert, gefärbt, skaliert und gedreht,
normal oder additiv (Glühen). `WorldRenderer` zeichnet Labyrinth,
Punkte, Kugeln, Edelstein, Jäger und Spieler; `Effects` verwaltet
Partikel, aufsteigende Punktzahlen, Bildschirmwackeln und Blitze;
`Hud` zeichnet die obere Leiste (Punkte, Level, Bestwert,
Pause-Schaltfläche), Leben und Flow (unter dem Labyrinth, wenn Platz
ist) und die Meldungskarten mit Knöpfen. Das Labyrinth wird in die
Fläche unter der Leiste eingepasst und zentriert; `SafeInsets` hält
Abstand zu Display-Aussparungen.

### Sounds

Alle Soundeffekte (`assets/sounds/*.wav`, 22 050 Hz, mono) erzeugt
`tools/sfxgen.py` aus einfachen Wellenformen; es gibt keine fremden
Aufnahmen. `SoundEffect` ordnet jedem Ereignis eine Datei zu.

### Gegnerverhalten

Gegner entscheiden an Kachelmitten über die nächste Kachel; die
Entscheidungslogik liegt in `GameSimulation`. Vier Typen
(`EnemyType`) unterscheiden sich in der Zielwahl; Rückweg in den
Zwinger und Ausgang durch das Tor nutzen Breitensuche-Distanzfelder.

### Automatisierte Probeläufe

`desktop/src/main/java/de/mazeflux/desktop/TrialLauncher.java` startet
das echte Spiel in einem unsichtbaren Fenster mit fester Frame-Zeit
(1/60 s), steuert es auf Wunsch per `AutoPlayer`, geplanten Wünschen
oder Tipps und speichert Bildschirmfotos als PNG
(`./gradlew desktop:trial -Ptrial="..."`, Optionen in `README.md`).
Dazu bietet `MazeFluxGame` die Einhängepunkte `autoPlayer()` und
`randomSeed()`.

## Abhängigkeiten

* libGDX (Apache-2.0) als einzige Laufzeitbibliothek, inklusive der
  FreeType-Erweiterung `gdx-freetype` für die Schriftdarstellung
* JUnit 5 nur im Testumfang
* Python 3 (nur Standardbibliothek) für die Generatorskripte in
  `tools/`; nicht für den Build nötig
* keine Netzwerk-, Analytics- oder proprietären Abhängigkeiten
