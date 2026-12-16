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
Tor (wo das Tor liegt, ist gleich; Jäger verlassen den Zwinger über
die Kachel direkt über dem Tor); Gegner, die dort starten, werden nacheinander freigelassen, ein
Gegnerstart außerhalb (z. B. direkt über dem Tor) ist sofort aktiv.
Ein Level ohne Tor ist erlaubt, hat dann aber keinen Zwinger.

Die Ziffern legen nur Startplätze und ihre Reihenfolge fest, nicht
den Jägertyp. Welcher Jäger an Startplatz *n* steht, entscheidet die
Simulation je Level (`DifficultySettings.roster`, siehe
`docs/GAMEPLAY_RULES.md`): Level 1 `BRUTE` und `DRIFTER`, Level 2
zusätzlich `DART`, ab Level 3 alle vier; Startplatz 1 bekommt immer
den `BRUTE`. Hat das Labyrinth weniger Startplätze als Jäger, kommen
die übrigen auf freie Kacheln des Zwingers (bevorzugt zwei Kacheln
rechts der Mitte, dann die Mitte, dann links davon); überzählige
Startplätze bleiben leer.

## Validator

Der Test `de.mazeflux.core.level.AssetLevelValidationTest` prüft bei
jedem Testlauf (`./gradlew :core:test`) alle Leveldateien in
`assets/levels/` gegen diese Regeln. Zusätzlich verlangt er für die
mitgelieferten Level, dass jeder Gegnerstart mindestens 6 Kacheln
Laufweg vom Spielerstart entfernt liegt, keine Sackgasse tiefer als
2 Kacheln ist, kein Gang mehr als 7 Schritte ohne Kreuzung läuft und
sich die Level in Zwinger, Tunnelreihe, Spielerstart und Lage der
Energiekugeln unterscheiden. `LevelSolvabilityTest` verlangt genau zehn fortlaufend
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
spiegelsymmetrisch, zusammenhängend und frei von Sackgassen, und kein
Gang darf mehr als 7 Schritte von einer Kreuzung zur nächsten laufen.
Auf der Mittelachse liegt der Zwinger mit Tor oben; Höhe, Breite und
Lage wechseln je Level. Auf Wunsch verbindet ein Tunnelpaar in einer
beliebigen ungeraden Zeile den linken und rechten Rand. Je Level
probiert er 400 Varianten und wählt die mit etwa 30 Kreuzungen, ohne
Brücken und mit möglichst wenigen Gangstücken, die nur einen Punkt
tragen (solche Stummel machen die letzten Punkte mühsam). Brücken: Kein Teil des Labyrinths darf nur über einen einzigen
Gang erreichbar sein, sonst könnten die Jäger ihn von einer Seite
abriegeln. Seed, Anteil geschlossener Verbindungen, Zwinger,
Tunnelreihe, gewünschter Spielerstart (mindestens 8 Schritte von
Startplatz 1) und Gegneranzahl je Level stehen in der Liste `LEVELS`,
geordnet nach gemessener Schwierigkeit; die Energiekugeln setzt der
Generator per Seed (je Viertel eine, siehe `place_orbs`). Gleiche Werte
ergeben immer dieselben Level.

## Beispiel

Level 1 (15×27, zwei Gegner, Tunnel):

```text
###############
#.............#
#.###.###.###.#
#.....###.....#
#.###########.#
#...#.....#...#
###.#.#.#.#.###
#.....#.#.....#
#.###.#.#.###.#
#..o..#.#.....#
#.#####.#####.#
#.#....1....#o#
#.#.###=###.#.#
#...#2____#...#
#.#.#######.#.#
#.#.........#.#
#o#####.#####.#
#.....#.#.....#
#.###.#.#.###.#
#.#....P....#.#
#.#.#.###.#.#o#
T___#.###.#___T
#.###.###.###.#
#.....###.....#
#.###.###.###.#
#.............#
###############
```
