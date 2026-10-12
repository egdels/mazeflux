# Leveldateiformat

Level werden als einfache UTF-8-Textdateien im Verzeichnis
`assets/levels/` gespeichert (`levelNN.txt`). Jede Zeile beschreibt
eine Kachelreihe, jedes Zeichen genau eine Kachel. Der Ursprung (0,0)
liegt oben links.

## Zeichen

| Zeichen | Bedeutung                                      |
|---------|------------------------------------------------|
| `#`     | Wand                                           |
| `.`     | begehbar, normales Sammelobjekt                |
| `o`     | begehbar, besonderes Energieobjekt             |
| `P`     | Spielerstart (genau einmal)                    |
| `1`–`4` | Gegnerstart, fortlaufend ab `1` nummeriert     |
| `T`     | Teleport (genau ein Paar oder keiner)          |
| `_`     | begehbarer leerer Raum ohne Objekt             |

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
* Teleports treten als genau ein Paar (`T` zweimal) oder gar nicht auf;
  die beiden Teleportkacheln sind miteinander verbunden.
* Alle Kartenränder sind geschlossen: Randkacheln sind Wände oder
  Teleportkacheln.
* Jede begehbare Kachel ist vom Spielerstart aus erreichbar
  (Breitensuche, Teleportverbindungen eingeschlossen); damit sind
  insbesondere alle Sammel- und Energieobjekte sowie alle Gegnerstarts
  erreichbar.

## Validator

Der Test `de.mazeflux.core.level.AssetLevelValidationTest` prüft bei
jedem Testlauf (`./gradlew :core:test`) alle Leveldateien in
`assets/levels/` gegen diese Regeln. Zusätzlich verlangt er für die
mitgelieferten Level, dass jeder Gegnerstart mindestens 6 Kacheln
Laufweg (ohne Teleporter) vom Spielerstart entfernt liegt; sonst
erreicht ein Gegner den Spieler direkt nach dem Bereit-Countdown,
bevor dieser reagieren kann. Außerdem darf keine Sackgasse tiefer als
2 Kacheln sein (Teleporter zählen als Verbindung); siehe
`docs/GAMEPLAY_RULES.md`, Abschnitt „Levelaufbau“.

## Beispiel

```text
#############
#o...1#2...o#
#.###.#.###.#
#...........#
#.###.#.###.#
T..#.....#..T
#.###.#.###.#
#.....P.....#
#.###.#.###.#
#.....#.....#
#############
```
