# Spielregeln und Balancing

Dieses Dokument beschreibt die Spielregeln von MazeFlux und die
Schwierigkeitskurve. Maßgeblich ist der Code in
`core/src/main/java/de/mazeflux/core/sim/` (`GameSimulation`,
`Player`, `Enemy`, `EnemyType`, `DifficultySettings`); die Zahlen hier
sind daraus abgeleitet.

## Ziel

Der Spieler (eine runde grüne Leuchtfigur) frisst alle Punkte eines
Labyrinths, um das Level abzuschließen. Vier Jäger versuchen, ihn zu
berühren. Energiekugeln drehen den Spieß für kurze Zeit um.

Ein Lauf geht ohne Unterbrechung von Level zu Level: Nach
„GESCHAFFT!“ startet nach 2,2 s das nächste Level, Punkte und Leben
werden übernommen. Nach dem zehnten Labyrinth wiederholen sich die
Labyrinthe, die Schwierigkeit steigt bis Level 12 weiter und bleibt
danach gleich. Nach einem Game-over startet ein Tipp das aktuelle Level
neu, mit 3 Leben und 0 Punkten.

## Simulation

* Die Simulation läuft in festen Schritten von 1/120 s und ist
  deterministisch: gleiches Level, gleiche Eingaben und gleicher Seed
  ergeben denselben Lauf. Der Zufall (Zufallsgenerator SplitMix64)
  steckt im Simulationszustand, sodass eine Kopie
  (`GameSimulation.copy()`) exakt so weiterläuft wie das Original.
* Zustände (`GameState`): `READY` (Countdown), `RUNNING`, `DYING`
  (Treffer-Animation), `LEVEL_CLEAR`, `GAME_OVER`, `PAUSED`.
* Zu Beginn jedes Levels und nach jedem Lebensverlust läuft ein
  Countdown von 1,8 s. Alle Figuren stehen still; eine schon gewählte
  Richtung wird sofort übernommen, sodass die erste Bewegung mit dem
  Spielstart beginnt.

## Steuerung

* Der Spieler läuft mit 5,0 Kacheln/s (plus Flow-Bonus, siehe unten)
  und hält an Wänden an.
* Richtungswünsche werden 0,5 s lang aufbewahrt. Ein Wisch kurz vor
  einer Kreuzung biegt dort ab.
* Abgebogen wird irgendwo innerhalb der Kreuzungskachel, vor oder nach
  ihrer Mitte. Die Figur schneidet dabei die Kurve: Sie läuft schon in
  die neue Richtung und gleitet gleichzeitig zurück auf die Mittellinie
  des Gangs.
* Umkehren geht immer sofort.
* Wischsteuerung (`SwipeTracker`) reagiert, während der Finger sich
  noch bewegt: Sobald er 14 dp in einer klaren Richtung zurückgelegt
  hat (längere Achse mindestens 1,15-mal so lang wie die andere), wird
  diese Richtung gemeldet und die Messung beginnt von dort neu. Ein
  einziger Strich kann so mehrere Kurven nacheinander steuern. Eine
  Berührung mit weniger als 10 dp Weg ohne Lenkung gilt als Tipp.
* Am Desktop steuern Pfeiltasten bzw. WASD.
* Pause über die Pause-Schaltfläche in der oberen Leiste, die
  Leertaste/P am Desktop oder automatisch beim Verlassen der App.
  Zurück bzw. Escape pausiert zuerst; ein zweites Zurück beendet den
  Lauf, trägt den Punktestand ein und führt ins Menü. Ein Wisch in der
  Pause setzt das Spiel fort und lenkt zugleich.

## Labyrinth

* Alle Labyrinthe sind 15×27 Kacheln groß (Hochformat) und werden von
  `tools/mazegen.py` erzeugt (siehe `docs/LEVEL_FORMAT.md`).
* In der Mitte liegt der Zwinger der Jäger mit einem Tor (`=`), das
  nur Jäger passieren.
* Tunnel (`T`) an beiden Enden der mittleren Reihe verbinden linken und
  rechten Rand. Spieler und Jäger nutzen sie; Jäger sind im Tunnel und
  kurz davor auf 55 % ihres Tempos gebremst.

## Die Jäger

Jeder Jäger ist eine eigene Figur mit eigener Farbe und Form
(`EnemyType`):

| Typ | Aussehen | Jagdverhalten |
| --- | -------- | ------------- |
| `BRUTE` | roter Kasten mit Augenbrauen | läuft direkt auf den Spieler zu |
| `DART` | violetter Pfeil, zeigt in Laufrichtung | zielt auf die nächste Kreuzung vor dem Spieler (höchstens 7 Kacheln voraus) und schneidet ihm den Weg ab |
| `PINCER` | bernsteinfarbene Krabbe | zielt auf den Punkt gegenüber dem nächsten anderen jagenden Jäger, gespiegelt am Spieler; zwei Jäger bilden so eine Zange |
| `DRIFTER` | blauer Stern, dreht sich | streift zufällig umher; sieht er den Spieler in einem geraden, freien Gang (höchstens 9 Kacheln), stürmt er mit 130 % Tempo auf ihn zu |

* Jäger entscheiden nur an Kachelmitten über die nächste Kachel und
  kehren nie von sich aus um. Bei einem Wechsel zwischen Scatter und
  Chase sowie beim Fressen einer Energiekugel drehen alle aktiven
  Jäger einmal um.
* **Wellen:** Die Jäger wechseln zwischen Scatter (jeder zieht sich in
  seine Ecke zurück) und Chase (Jagd). Es gibt vier Wellen aus Scatter
  und Chase; danach jagen sie dauerhaft. Die Wellenuhr steht still,
  solange ein Jäger verängstigt ist.
* **Zwinger:** Jäger, die im Zwinger starten, werden nacheinander im
  Abstand der Freigabezeit entlassen und laufen durch das Tor hinaus.
  Nach einem Lebensverlust beträgt der Abstand nur 60 %.

## Energiekugeln und Jäger fressen

* Eine Energiekugel (`o`, 50 Punkte) macht alle Jäger, die nicht
  gerade gefressen zurücklaufen, für die Verängstigungszeit des Levels
  blau und fressbar. Verängstigte Jäger sind langsamer und wählen an
  Kreuzungen zufällig. In den letzten 2 s blinken sie.
* Gefressene Jäger bringen nacheinander 250, 500, 1000 und 2000
  Punkte (Kette, beginnt mit jeder Kugel neu). Nach jedem gefressenen
  Jäger hält das Spiel 0,35 s an.
* Ein gefressener Jäger wird zu einem leuchtenden Kern, der mit 11
  Kacheln/s in den Zwinger zurückkehrt, dort 0,5 s ruht und dann
  wieder hinausläuft.
* Berührung (Abstand unter 0,62 Kacheln) mit einem gefährlichen Jäger
  kostet ein Leben. Danach beginnt die Runde neu: Spieler und Jäger
  zurück auf ihre Startplätze, Wellen von vorn, Flow auf 0; gefressene
  Punkte bleiben gefressen.

## Flow

Punkte ohne Pause zu fressen baut *Flow* auf:

* Je 8 Punkte in Folge steigt der Flow um eine Stufe, höchstens bis
  Stufe 4.
* Ein Punkt bringt 10 × (1 + Flow-Stufe) Punkte, also 10 bis 50.
* Jede Flow-Stufe macht den Spieler 3,5 % schneller (bis 5,7
  Kacheln/s).
* Vergehen 0,55 s ohne gefressenen Punkt, endet der Flow. Eine
  Energiekugel hält den Flow am Leben, zählt aber nicht als Punkt.

## Bonus-Edelstein

Nach 35 % und nach 75 % der gefressenen Punkte erscheint ein
Edelstein auf dem Startplatz des Spielers und bleibt 9 s liegen. Er
bringt 300 + 200 × (Level − 1) Punkte.

## Punkte und Leben

| Ereignis | Punkte |
| -------- | ------ |
| Punkt | 10 × (1 + Flow-Stufe) |
| Energiekugel | 50 |
| Jäger fressen (1./2./3./4. je Kugel) | 250 / 500 / 1000 / 2000 |
| Edelstein | 300 + 200 × (Level − 1) |

* Startleben: 3, Maximum: 5.
* Zusatzleben: alle 10 000 Punkte (solange das Maximum nicht erreicht
  ist).

## Schwierigkeitskurve

Das Spielertempo bleibt in allen Leveln gleich, damit sich die
Steuerung nie anders anfühlt. Pro Level ändern sich
(`DifficultySettings`, ab Level 12 konstant):

* Jägertempo: 3,75 Kacheln/s + 0,1 pro Level
* Tempo verängstigter Jäger: 2,5 Kacheln/s + 0,05 pro Level
* Verängstigungszeit: 7,0 s − 0,55 s pro Level, mindestens 2,0 s
* Freigabeabstand im Zwinger: 4,0 s − 0,3 s pro Level, mindestens 1,2 s
* Scatter: 7,0 s − 0,4 s pro Level, mindestens 3,0 s; die dritte Welle
  hat 70 %, die vierte 50 % davon
* Chase: 18 s + 1 s pro Level

| Level | Jäger | Verängstigt-Tempo | Verängstigt (s) | Freigabe (s) | Scatter (s) | Chase (s) |
| ----- | ----- | ----------------- | --------------- | ------------ | ----------- | --------- |
| 1     | 3,75  | 2,50              | 7,00            | 4,0          | 7,0         | 18        |
| 2     | 3,85  | 2,55              | 6,45            | 3,7          | 6,6         | 19        |
| 3     | 3,95  | 2,60              | 5,90            | 3,4          | 6,2         | 20        |
| 4     | 4,05  | 2,65              | 5,35            | 3,1          | 5,8         | 21        |
| 5     | 4,15  | 2,70              | 4,80            | 2,8          | 5,4         | 22        |
| 6     | 4,25  | 2,75              | 4,25            | 2,5          | 5,0         | 23        |
| 7     | 4,35  | 2,80              | 3,70            | 2,2          | 4,6         | 24        |
| 8     | 4,45  | 2,85              | 3,15            | 1,9          | 4,2         | 25        |
| 9     | 4,55  | 2,90              | 2,60            | 1,6          | 3,8         | 26        |
| 10    | 4,65  | 2,95              | 2,05            | 1,3          | 3,4         | 27        |
| 11    | 4,75  | 3,00              | 2,00            | 1,2          | 3,0         | 28        |
| 12+   | 4,85  | 3,05              | 2,00            | 1,2          | 3,0         | 29        |

Jäger bleiben damit stets langsamer als der Spieler (5,0 Kacheln/s);
nur ein stürmender `DRIFTER` ist schneller. Zusätzlich steigt die Zahl
der Jäger über die Labyrinthe: Level 1 hat zwei, Level 2 und 3 haben
drei, ab Level 4 sind alle vier im Spiel.

## Prüfungen

* `./gradlew :core:test` prüft alle Leveldateien
  (`AssetLevelValidationTest`, `LevelSolvabilityTest`) und die Regeln
  oben (`GameSimulationTest`), darunter Abbiegen, Flow, Kette,
  Zwinger, Edelstein, Pause und Kopien der Simulation.
* `GameSimulationTest` lässt außerdem den Computerspieler
  (`AutoPlayer`) das erste Labyrinth spielen; er muss es in der Regel
  schaffen.
* `./gradlew :core:balanceTest` (etwa eine halbe Minute) lässt einen
  vorausschauenden Testspieler (`LookaheadPlayer`, probiert alle
  Richtungen auf Kopien der Simulation) jedes Labyrinth sechsmal
  spielen und meldet Labyrinthe, in denen er selten gewinnt oder viele
  Leben verliert.
* Wie sich das Spiel anfühlt und aussieht, wird mit Probeläufen
  geprüft: `./gradlew desktop:trial` spielt das Spiel unsichtbar (auf
  Wunsch mit dem `AutoPlayer`) und speichert Bildschirmfotos, siehe
  `README.md`.
