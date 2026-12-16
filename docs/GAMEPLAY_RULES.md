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
Labyrinthe; ab Level 11 sind immer alle vier Jäger dabei, und die
Schwierigkeit steigt langsam bis Level 16 weiter und bleibt danach
gleich. Nach einem Game-over startet ein Tipp das aktuelle Level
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
* Richtungswünsche werden 0,6 s lang aufbewahrt (gut 3 Kacheln). Ein
  Wisch vor einer Kreuzung biegt dort ab. Der Wunsch gilt aber nur für
  die nächste Kreuzung: Passiert die Figur die Mitte einer Kreuzung, an
  der er nicht ging, verfällt er, statt zwei Kacheln später an einer
  anderen Kreuzung abzubiegen.
* Abgebogen wird irgendwo innerhalb der Kreuzungskachel, vor oder nach
  ihrer Mitte. Die Figur schneidet dabei die Kurve: Sie läuft schon in
  die neue Richtung und gleitet gleichzeitig zurück auf die Mittellinie
  des Gangs.
* Später Wisch: Bis 0,7 Kacheln hinter der Mitte einer Kreuzung, an
  der die Richtung offen war, wird noch dort abgebogen; die Figur
  gleitet dabei mit doppeltem Tempo auf die Linie der Kreuzung zurück.
* Umkehren geht immer sofort.
* Wischsteuerung (`SwipeTracker`) reagiert, während der Finger sich
  noch bewegt: Sobald er 14 dp in einer klaren Richtung zurückgelegt
  hat (längere Achse mindestens 1,15-mal so lang wie die andere), wird
  diese Richtung gemeldet und die Messung beginnt von dort neu. Ein
  einziger Strich kann so mehrere Kurven nacheinander steuern (etwa
  ein L-förmiger Strich). Eine andere Richtung im selben Strich
  braucht aber deutlichere Belege: 24 dp Weg und eine 1,6-fach
  längere Achse, damit ein gebogener Daumenstrich keine ungewollte
  zweite Richtung meldet. Die Gegenrichtung der zuletzt gemeldeten
  Richtung wird 150 ms lang ignoriert (Finger federt nach einem
  Schnippen zurück). Eine Berührung mit weniger als 10 dp Weg ohne
  Lenkung gilt als Tipp.
* Es lenkt immer der zuletzt aufgesetzte Finger; ein zweiter Finger
  übernimmt sofort.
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
| `BRUTE` | roter Kasten mit Augenbrauen | läuft auf dem kürzesten Weg (Breitensuche) auf den Spieler zu |
| `DART` | violetter Pfeil, zeigt in Laufrichtung | zielt auf die nächste Kreuzung vor dem Spieler (höchstens 7 Kacheln voraus) und schneidet ihm den Weg ab |
| `PINCER` | bernsteinfarbene Krabbe | zielt auf den Punkt gegenüber dem nächsten anderen jagenden Jäger, gespiegelt am Spieler; zwei Jäger bilden so eine Zange |
| `DRIFTER` | blauer Stern, dreht sich | streift zufällig umher; sieht er den Spieler vor sich in einem geraden, freien Gang (höchstens 9 Kacheln, nie hinter seinem Rücken), holt er 0,25 s Anlauf und stürmt dann mit 130 % seines Tempos auf ihn zu, höchstens aber mit 105 % des Spielertempos |

* Jäger entscheiden nur an Kachelmitten über die nächste Kachel und
  kehren nie von sich aus um. Bei einem Wechsel zwischen Scatter und
  Chase sowie beim Fressen einer Energiekugel drehen alle aktiven
  Jäger einmal um.
* Die übrigen Jäger (`DART`, `PINCER`) wählen an Kreuzungen die
  Richtung, die ihrem Ziel in Luftlinie am nächsten kommt. Steht der
  Spieler aber länger als 1,5 s still, laufen alle jagenden Jäger auf
  dem kürzesten Weg zu ihm: Es gibt kein sicheres Versteck.
* **Jagd am Ende:** Sind nur noch 20 Punkte übrig, jagt der `BRUTE`
  (`GameSimulation.isHunting()`): Er macht keine Scatter-Phasen mehr
  mit und ist 8 % schneller. Nach einem Lebensverlust setzt die Jagd
  mit dem Spielbeginn wieder ein.
* **Wellen:** Die Jäger wechseln zwischen Scatter (jeder zieht sich in
  seine Ecke zurück) und Chase (Jagd). Es gibt vier Wellen aus Scatter
  und Chase; danach jagen sie dauerhaft. Die Wellenuhr steht still,
  solange ein Jäger verängstigt ist.
* **Zwinger:** Jäger, die im Zwinger starten, werden nacheinander im
  Abstand der Freigabezeit entlassen und laufen durch das Tor hinaus.
  Nach einem Lebensverlust beträgt der Abstand nur 60 %.
  `Enemy.releaseIn()` verrät, wann ein Jäger den Zwinger verlässt, damit
  die Anzeige kurz vorher warnen kann.

## Energiekugeln und Jäger fressen

* Eine Energiekugel (`o`, 50 Punkte) macht alle Jäger, die nicht
  gerade gefressen zurücklaufen, für die Verängstigungszeit des Levels
  fressbar. Verängstigte Jäger sind langsamer und wählen an
  Kreuzungen zufällig. Sie behalten ihre Farbe, werden blasser und
  schwitzen; im letzten Drittel der Zeit (mindestens 0,8 s) blinkt ihr
  Rand golden. Wird die Kugel
  auf der höchsten Flow-Stufe gefressen, hält die Wirkung 1,5 s länger.
* Gefressene Jäger bringen nacheinander 250, 500, 1000 und 2000
  Punkte (Kette, beginnt mit jeder Kugel neu). Nach jedem gefressenen
  Jäger hält das Spiel 0,35 s an.
* Ein gefressener Jäger wird zu einem leuchtenden Kern, der mit 11
  Kacheln/s in den Zwinger zurückkehrt, dort 0,5 s ruht und dann
  wieder hinausläuft.
* Gefressen wird ein verängstigter Jäger schon ab 0,85 Kacheln Abstand,
  ein gefährlicher Jäger erwischt den Spieler erst ab 0,6 Kacheln;
  knappe Begegnungen gehen so zugunsten des Spielers aus. Erwischt zu
  werden kostet ein Leben. Danach beginnt die Runde neu: Spieler und Jäger
  zurück auf ihre Startplätze, Wellen von vorn, Flow auf 0; gefressene
  Punkte bleiben gefressen.

## Flow

Punkte ohne Pause zu fressen baut *Flow* auf:

* Je 8 Punkte in Folge steigt der Flow um eine Stufe, höchstens bis
  Stufe 4.
* Ein Punkt bringt 10 × (1 + Flow-Stufe) Punkte, also 10 bis 50.
* Jede Flow-Stufe macht den Spieler 6 % schneller (bis 6,2
  Kacheln/s).
* Vergehen 0,7 s ohne gefressenen Punkt, endet der Flow; das meldet
  `GameEventListener.onFlowBroken(vorherigeStufe)`. Eine Energiekugel
  hält den Flow am Leben, zählt aber nicht als Punkt.
* Auf der höchsten Stufe verlängert eine Energiekugel die
  Verängstigung um 1,5 s.

## Bonus-Edelstein

Nach 35 % und nach 75 % der gefressenen Punkte erscheint ein
Edelstein und bleibt 9 s liegen. Er bringt 300 + 200 × (Level − 1)
Punkte. Sein Platz wechselt: eine zufällige erreichbare Kachel,
mindestens 4 Schritte vom Spieler und 6 Schritte Laufweg von jedem
gefährlichen Jäger entfernt, bevorzugt leer, unterhalb des Zwingers und
in der Mitte. Geht ein Leben verloren, während ein Edelstein liegt,
erscheint er mit dem Neustart der Runde wieder (volle 9 s). Ein Ring
um den Edelstein schrumpft mit der verbleibenden Zeit; in den letzten
2 s blinkt er.

## Hilfen auf dem Bildschirm

* Sind höchstens 15 Punkte übrig, leuchten sie stärker.
* Sind höchstens 12 Punkte übrig, zeigt ein goldener Pfeil neben dem
  Spieler zum nächsten Punkt (nach Laufweg), solange dieser mehr als
  2,5 Kacheln entfernt ist.
* Ein Jäger im Zwinger blinkt kurz, bevor er herauskommt.
* Bricht der Flow ab, blinkt die Flow-Anzeige rot.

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
(`DifficultySettings`, ab Level 16 konstant):

* Jägertempo: 3,75 Kacheln/s + 0,1 pro Level bis Level 10, danach
  + 0,035 pro Level bis 4,86 (0,97 × Spielertempo) in Level 16
* Tempo verängstigter Jäger: 2,5 Kacheln/s + 0,05 pro Level (bis
  Level 12)
* Verängstigungszeit: 7,0 s − 0,35 s pro Level, mindestens 3,5 s
* Freigabeabstand im Zwinger: 4,0 s − 0,3 s pro Level bis Level 10,
  danach − 0,1 s pro Level bis 0,8 s
* Scatter: 7,0 s − 0,4 s pro Level, mindestens 3,0 s; die dritte Welle
  hat 70 %, die vierte 50 % davon
* Chase: 18 s + 1 s pro Level

| Level | Jäger | Verängstigt-Tempo | Verängstigt (s) | Freigabe (s) | Scatter (s) | Chase (s) |
| ----- | ----- | ----------------- | --------------- | ------------ | ----------- | --------- |
| 1     | 3,75  | 2,50              | 7,00            | 4,0          | 7,0         | 18        |
| 2     | 3,85  | 2,55              | 6,65            | 3,7          | 6,6         | 19        |
| 3     | 3,95  | 2,60              | 6,30            | 3,4          | 6,2         | 20        |
| 4     | 4,05  | 2,65              | 5,95            | 3,1          | 5,8         | 21        |
| 5     | 4,15  | 2,70              | 5,60            | 2,8          | 5,4         | 22        |
| 6     | 4,25  | 2,75              | 5,25            | 2,5          | 5,0         | 23        |
| 7     | 4,35  | 2,80              | 4,90            | 2,2          | 4,6         | 24        |
| 8     | 4,45  | 2,85              | 4,55            | 1,9          | 4,2         | 25        |
| 9     | 4,55  | 2,90              | 4,20            | 1,6          | 3,8         | 26        |
| 10    | 4,65  | 2,95              | 3,85            | 1,3          | 3,4         | 27        |
| 11    | 4,69  | 3,00              | 3,50            | 1,2          | 3,0         | 28        |
| 12    | 4,72  | 3,05              | 3,50            | 1,1          | 3,0         | 29        |
| 13    | 4,76  | 3,05              | 3,50            | 1,0          | 3,0         | 30        |
| 14    | 4,79  | 3,05              | 3,50            | 0,9          | 3,0         | 31        |
| 15    | 4,83  | 3,05              | 3,50            | 0,8          | 3,0         | 32        |
| 16+   | 4,86  | 3,05              | 3,50            | 0,8          | 3,0         | 33        |

Jäger bleiben damit stets langsamer als der Spieler (5,0 Kacheln/s);
nur ein stürmender `DRIFTER` (höchstens 5,25) und der jagende `BRUTE`
(+8 %) können schneller sein.

**Welche Jäger mitspielen** (`DifficultySettings.roster`): Die
Labyrinthdatei legt die Startplätze fest (`1`–`4`); Startplatz *n*
bekommt normalerweise den *n*-ten Typ (`BRUTE`, `DART`, `PINCER`,
`DRIFTER`). Level 1 hat zwei Jäger, `BRUTE` und den umherstreifenden
`DRIFTER` (statt `DART`), damit das erste Labyrinth überall Gefahr
bietet; Level 2 und 3 haben drei, ab Level 4 sind alle vier im Spiel.
Ab Level 11 (zweiter Durchgang) sind es immer vier: Fehlen dem
Labyrinth Startplätze, setzt die Simulation die übrigen Jäger in freie
Kacheln des Zwingers.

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
