# Architektur

Dieses Dokument beschreibt den Modulaufbau und die wichtigsten
Architekturentscheidungen von MazeFlux (Stand Sitzung 7).

## Module

| Modul     | Aufgabe                                                        |
|-----------|----------------------------------------------------------------|
| `core`    | Gesamte Spiellogik, Rendering und Screens, plattformunabhängig |
| `android` | Nur Android-Einstiegspunkt und Plattformintegration            |
| `desktop` | Nur Desktop-Einstiegspunkt für Entwicklung und Debugging       |
| `assets`  | Gemeinsame Laufzeit-Assets (Level, Sounds)                     |

Regel: Die Module `android` und `desktop` enthalten keinerlei
Spielregeln (Gegnerverhalten, Kollisionen, Punkte, Levelzustände).
Sie initialisieren lediglich das libGDX-Backend und übergeben an
`de.mazeflux.core.MazeFluxGame`.

## Pakete im `core`-Modul

| Paket     | Inhalt                                                          |
|-----------|-----------------------------------------------------------------|
| `level`   | Levelmodell (`TileMap`, `TileType`, `Level`, `GridPosition`) und strikter Parser (`LevelParser`) |
| `sim`     | Deterministische Simulation (`GameSimulation`, `PlayerActor`, `EnemyActor`, `EnemyType`, `EnemyState`, `GameState`, `DifficultySettings`, `DistanceField`, `GameEventListener`) |
| `input`   | Eingabezuordnung (Tastatur, Wischgesten) über `DirectionListener` |
| `render`  | Darstellung von Level und HUD (`LevelRenderer`, `HudRenderer`)  |
| `screens` | Bildschirmfluss (Menü, Spiel, Levelauswahl, Einstellungen, Highscores, Über, Lizenzen) |
| `save`    | Lokale Speicherung hinter der `KeyValueStore`-Abstraktion (Einstellungen, Highscores, Fortschritt) |
| `audio`   | Soundeffekte hinter der `SoundPlayer`-Abstraktion               |

## Zentrale Entscheidungen

### Fester Simulationsschritt und Determinismus

Die Simulation läuft mit einem festen Zeitschritt von 1/60 s
(`GameSimulation`). Der Renderer akkumuliert die Frame-Zeit und führt
ganze Simulationsschritte aus; dadurch ist das Spielverhalten
framerateunabhängig. Zufall wird ausschließlich über injizierbare
Seeds verwendet, sodass gleiche Level, Eingaben und Seeds identische
Läufe erzeugen. Beides ist durch Unit-Tests abgesichert.

### Testbarkeit ohne Plattform

Die Spiellogik hängt nicht von laufendem libGDX oder Android ab:

* `KeyValueStore` abstrahiert die Speicherung; Tests verwenden
  `InMemoryKeyValueStore`, die Laufzeit `PreferencesKeyValueStore`
  (libGDX Preferences, keine Berechtigungen).
* `SoundPlayer` abstrahiert Audio; die Simulation meldet Ereignisse
  über `GameEventListener`, die Plattformschicht spielt Sounds und
  speichert Highscores/Fortschritt.
* Alle Regeln (Bewegung, Gegner, Punkte, Zustände) sind headless
  testbar (JUnit 5 im `core`-Modul).

### Zustandsverwaltung

Spielzustände (`GameState`: bereit, laufend, pausiert, Level
geschafft, Game-over) werden zentral in der Simulation verwaltet. Pause
hält die Simulation vollständig an; beim App-Fokusverlust pausiert das
Spiel automatisch (`GameScreen.pause()`).

Die Simulation läuft mit festem 60-Hz-Zeitschritt. Spieler und Gegner
merken sich ihre Position vor dem letzten Schritt; der `LevelRenderer`
interpoliert zwischen beiden Positionen mit
`GameSimulation.interpolationAlpha()`, damit die Bewegung auch bei
abweichender Bildwiederholrate (z. B. 90/120 Hz) gleichmäßig wirkt.

Haptisches Feedback läuft über die Schnittstelle `Haptics`; der
Android-Launcher liefert `AndroidHaptics` (View-Haptik, ohne
Berechtigung), Desktop und Tests verwenden `Haptics.NO_OP`.

`MazeViewport` bestimmt Kachelgröße und Position des Labyrinths:
Kleine Labyrinthe werden eingepasst und zentriert. Kacheln werden aber
nie kleiner als 26 dp, solange das Labyrinth entlang der anderen Achse
noch passt; die überstehende Achse scrollt dann zentriert auf den
Spieler. Der `LevelRenderer` beschneidet das gescrollte Labyrinth auf
die Spielfläche und zeigt Gegner außerhalb mit Randpfeilen an.

### Gegnerverhalten

Gegner sind deterministische Zustandsautomaten (`EnemyState`) mit
BFS-Distanzfeld-Wegfindung. Vier Typen (`EnemyType`) unterscheiden
sich in der Zielberechnung; sofortige Umkehr ist nur bei
Zustandswechseln erlaubt.

## Abhängigkeiten

* libGDX (Apache-2.0) als einzige Laufzeitbibliothek, inklusive der
  FreeType-Erweiterung `gdx-freetype` für die Schriftdarstellung
* JUnit 5 nur im Testumfang
* keine Netzwerk-, Analytics- oder proprietären Abhängigkeiten
