# Leveldateiformat

Level werden als einfache UTF-8-Textdateien im Verzeichnis
`assets/levels/` gespeichert (`levelNN.txt`). Jede Zeile beschreibt
eine Kachelreihe, jedes Zeichen genau eine Kachel. Der Ursprung (0,0)
liegt oben links.

Die zehn mitgelieferten Level werden nicht von Hand bearbeitet,
sondern von `tools/mazegen.py` erzeugt (siehe Abschnitt „Generator“).

## Zeichen

| Zeichen | Bedeutung                                      |
|---------|------------------------------------------------|
| `#`     | Wand                                           |
| `.`     | begehbar, normales Sammelobjekt                |
| `o`     | begehbar, besonderes Energieobjekt             |
| `P`     | Spielerstart (genau einmal)                    |
| `1`–`4` | Gegnerstart, fortlaufend ab `1` nummeriert     |
| `T`     | Tunnelende (genau ein Paar oder keines)        |
| `_`     | begehbarer leerer Raum ohne Objekt             |
| `=`     | Tor des Jäger-Zwingers: nur Jäger passieren es |

Zeilenenden dürfen `\n` oder `\r\n` sein. Leerzeilen sind nur am
Dateiende erlaubt.

## Validierungsregeln

Der Parser (`de.mazeflux.core.level.LevelParser`) lehnt Dateien mit
präziser Fehlermeldung ab, wenn eine der folgenden Regeln verletzt ist:

* Die Karte ist rechteckig und mindestens 3×3 Kacheln groß.
* Nur die oben aufgeführten Zeichen sind erlaubt.
* Es gibt genau einen Spielerstart `P`.
* Es gibt mindestens einen und höchstens vier Gegnerstarts,
  fortlaufend ab `1` nummeriert, ohne Duplikate.
* Es gibt mindestens ein normales Sammelobjekt `.`.
* Tunnelenden treten als genau ein Paar (`T` zweimal) oder gar nicht
  auf; die beiden Kacheln sind miteinander verbunden. Wer ein Ende in
  Richtung Rand verlässt, erscheint am anderen.
* Alle Kartenränder sind geschlossen: Randkacheln sind Wände oder
  Tunnelenden.
* Jede begehbare Kachel ist vom Spielerstart aus erreichbar
  (Breitensuche, Tunnel und Tor eingeschlossen); damit sind
  insbesondere alle Sammel- und Energieobjekte sowie alle Gegnerstarts
  im Zwinger erreichbar.

Der Spieler betritt Torkacheln (`=`) nie. Die Simulation erkennt den
Zwinger als die höchstens 40 Kacheln große Fläche direkt unter dem
Tor; Gegner, die dort starten, werden nacheinander freigelassen, ein
Gegnerstart außerhalb (z. B. direkt über dem Tor) ist sofort aktiv.
Ein Level ohne Tor ist erlaubt, hat dann aber keinen Zwinger.

Die Ziffern legen nur Startplätze und ihre Reihenfolge fest, nicht
den Jägertyp. Welcher Jäger an Startplatz *n* steht, entscheidet die
Simulation je Level (`DifficultySettings.roster`, siehe
`docs/GAMEPLAY_RULES.md`): normalerweise der *n*-te Typ, in Level 1
`BRUTE` und `DRIFTER`. Ab Level 11 spielen immer vier Jäger; hat das
Labyrinth weniger Startplätze, kommen die übrigen auf freie Kacheln
des Zwingers (bevorzugt zwei Kacheln rechts der Mitte, dann die Mitte,
dann links davon).

## Validator

Der Test `de.mazeflux.core.level.AssetLevelValidationTest` prüft bei
jedem Testlauf (`./gradlew :core:test`) alle Leveldateien in
`assets/levels/` gegen diese Regeln. Zusätzlich verlangt er für die
mitgelieferten Level, dass jeder Gegnerstart mindestens 6 Kacheln
Laufweg vom Spielerstart entfernt liegt und keine Sackgasse tiefer als
2 Kacheln ist. `LevelSolvabilityTest` verlangt genau zehn fortlaufend
nummerierte Level, erreichbare Punkte und Energiekugeln, eine nicht
fallende Gegneranzahl und alle vier Gegner im letzten Level.

## Generator

`tools/mazegen.py` erzeugt alle zehn Level (nur Python-Standardbibliothek):

```bash
python3 tools/mazegen.py           # alle Level ausgeben
python3 tools/mazegen.py --write   # nach assets/levels/ schreiben
```

Das Labyrinth ist ein Gitter: Gänge laufen entlang der ungeraden
Zeilen und Spalten. Ausgehend vom vollständigen Gitter schließt der
Generator zufällig Verbindungen, hält das Labyrinth dabei
spiegelsymmetrisch, zusammenhängend und frei von Sackgassen. In der
Mitte liegt der Zwinger mit Tor, auf Wunsch verbindet ein Tunnelpaar
in der mittleren Zeile den linken und rechten Rand. Je Level probiert
er 300 Varianten und wählt die mit etwa 30 Kreuzungen, ohne lange
Gänge ohne Abzweig und ohne Brücken: Kein Teil des Labyrinths darf nur
über einen einzigen Gang erreichbar sein, sonst könnten die Jäger ihn
von einer Seite abriegeln. Seed, Anteil geschlossener Verbindungen, Tunnel
und Gegneranzahl je Level stehen in der Liste `LEVELS`; gleiche Werte
ergeben immer dieselben Level.

## Beispiel

Level 1 (15×27, zwei Gegner, Tunnel):

```text
###############
#o..#.....#..o#
#.#.#.###.#.#.#
#.#.#.....#.#.#
#.#.#.###.#.#.#
#.#.........#.#
#.#####.#####.#
#.....#.#.....#
#.###.#.#.###.#
#...#.....#...#
#.#.#######.#.#
#.#....1....#.#
#.#.###=###.#.#
T___#2____#___T
#.#.#######.#.#
#.#.........#.#
#.#.###.###.#.#
#.#...#.#...#.#
#.###.#.#.###.#
#...#..P..#...#
###.#.###.#.###
#...#.....#...#
#.###########.#
#.............#
#.###.###.###.#
#o....###....o#
###############
```
