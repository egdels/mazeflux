# Spielregeln und Balancing

Dieses Dokument beschreibt die Spielregeln von MazeFlux und die
Schwierigkeitskurve. Maßgeblich ist der Code in
`core/src/main/java/de/mazeflux/core/sim/` (`GameSimulation`,
`Player`, `Enemy`, `EnemyType`, `DifficultySettings`); die Zahlen hier
sind daraus abgeleitet.

## Ziel

Der Spieler (eine runde grüne Leuchtfigur) frisst alle Punkte eines
Labyrinths, um das Level abzuschließen. Jäger versuchen, ihn zu
berühren: in Level 1 zwei, in Level 2 drei, ab Level 3 vier. Energiekugeln drehen den Spieß für kurze Zeit um.

Ein Lauf geht ohne Unterbrechung von Level zu Level: Nach
„GESCHAFFT!“ zeigt eine Karte 3,0 s lang das Ergebnis (ein Tipp
überspringt sie, frühestens nach 1 s), dann beginnt das nächste Level
mit seinem Countdown; Punkte und Leben werden übernommen. Nach dem
zehnten Labyrinth wiederholen sich die Labyrinthe, und die
Schwierigkeit steigt langsam bis Level 16 weiter. Jede Runde durch die
Labyrinthe bringt Neues (`LevelVariants`, `DifficultySettings`): Ab
der zweiten Runde (ab Level 11) sieht der `DRIFTER` 12 statt 9 Kacheln
weit, und es gibt nur noch zwei Scatter-Phasen. In jeder zweiten Runde
(Level 11–20, 31–40 usw.) sind die Labyrinthe von oben nach unten
gespiegelt (der Zwinger behält sein Tor oben, der Spieler startet
weiter unten). Gespiegelt spielen sich die Labyrinthe anders, daher
kommen sie in diesen Runden in der
Reihenfolge ihrer gemessenen Schwierigkeit: 1, 8, 7, 6, 3, 4, 5, 2, 10,
9 (`DifficultySettings.mazeOf`). Ab der dritten Runde (ab Level 21)
liegen nur noch zwei Energiekugeln aus: die dem Spielerstart nächste
und die fernste (die übrigen Plätze tragen normale Punkte); der `DART`
schaut 6 statt 4 Kacheln voraus.

Nach einem Game-over bietet die Karte „Nochmal ab Level N“: Das startet
dieses Level mit 3 Leben und 0 Punkten. „Level neu starten“ in der
Pausenkarte beginnt das Level von vorn, mit den Leben, die man gerade
hat, und dem Punktestand vom Beginn des Levels.

## Simulation

* Die Simulation läuft in festen Schritten von 1/120 s und ist
  deterministisch: gleiches Level, gleiche Eingaben und gleicher Seed
  ergeben denselben Lauf. Der Zufall (Zufallsgenerator SplitMix64)
  steckt im Simulationszustand, sodass eine Kopie
  (`GameSimulation.copy()`) exakt so weiterläuft wie das Original.
* Zustände (`GameState`): `READY` (Countdown), `RUNNING`, `DYING`
  (Treffer-Animation), `LEVEL_CLEAR`, `GAME_OVER`, `PAUSED`.
* Zu Beginn jedes Levels läuft ein Countdown von 1,8 s, nach einem
  Lebensverlust ein kürzerer von 1,2 s (`GameSimulation.readySeconds()`).
  Alle Figuren stehen still; eine schon gewählte Richtung wird sofort
  übernommen, sodass die erste Bewegung mit dem Spielstart beginnt.

## Steuerung

* Der Spieler läuft mit 5,0 Kacheln/s (plus Flow-Bonus, siehe unten)
  und hält an Wänden an, an denen es nicht nur einen Weg weiter gibt.
* Ecken nimmt die Figur von selbst: Ist der Weg geradeaus zu und genau
  eine Seite offen, biegt sie ohne Wisch und ohne anzuhalten dorthin ab
  (wie bei einem Wisch schneidet sie die Kurve). Nur an einer
  T-Kreuzung vor einer Wand bleibt sie stehen und wartet auf eine
  Richtung.
* Richtungswünsche werden 0,6 s lang aufbewahrt (gut 3 Kacheln). Ein
  Wisch vor einer Kreuzung biegt dort ab. Der Wunsch gilt aber nur für
  die nächste echte Kreuzung (mindestens drei Ausgänge): Passiert die
  Figur die Mitte einer Kreuzung, an der er nicht ging, verfällt er,
  statt zwei Kacheln später an einer anderen Kreuzung abzubiegen.
  Gerade Gangstücke lassen den Wunsch bestehen; an einer Ecke verfällt
  ein Wunsch in Richtung ihrer geschlossenen Seite, damit die Figur
  hinter der Ecke nicht umkehrt.
* Abgebogen wird irgendwo innerhalb der Kreuzungskachel, vor oder nach
  ihrer Mitte. Die Figur schneidet dabei die Kurve: Sie läuft schon in
  die neue Richtung und gleitet gleichzeitig zurück auf die Mittellinie
  des Gangs.
* Später Wisch: Bis 0,7 Kacheln hinter der Mitte einer Kreuzung, an
  der die Richtung offen war, wird noch dort abgebogen; die Figur
  gleitet dabei mit doppeltem Tempo auf die Linie der Kreuzung zurück.
* Umkehren geht immer sofort, auch auf einem Tunnelende, aus dem die
  Figur gerade kam: Sie läuft dann gleich wieder durch den Tunnel.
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
  Lauf, trägt den Punktestand ein und führt ins Menü. Weiter geht es
  über die Schaltfläche der Pausenkarte; danach läuft ein Countdown von
  1,2 s, bevor sich die Figuren wieder bewegen. Ein Wisch setzt das
  Spiel nicht fort.

## Labyrinth

* Alle Labyrinthe sind 15×27 Kacheln groß (Hochformat) und werden von
  `tools/mazegen.py` erzeugt (siehe `docs/LEVEL_FORMAT.md`).
* Jedes Labyrinth hat seinen eigenen Grundriss: Lage und Größe des
  Zwingers, die Reihe des Tunnels, der Startplatz des Spielers und die
  Plätze der Energiekugeln wechseln von Level zu Level.
* Der Zwinger der Jäger liegt auf der Mittelachse und hat oben ein Tor
  (`=`), das nur Jäger passieren.
* Kein Gang ist länger als 7 Schritte von einer Kreuzung zur nächsten.
* Tunnel (`T`) an beiden Enden einer Reihe verbinden linken und
  rechten Rand. Spieler und Jäger nutzen sie; Jäger sind im Tunnel und
  kurz davor auf 55 % ihres Tempos gebremst.

## Die Jäger

Jeder Jäger ist eine eigene Figur mit eigener Farbe und Form
(`EnemyType`):

| Typ | Aussehen | Jagdverhalten |
| --- | -------- | ------------- |
| `BRUTE` | roter Kasten mit Augenbrauen | läuft auf dem kürzesten Weg (Breitensuche) auf den Spieler zu |
| `DART` | violetter Pfeil, zeigt in Laufrichtung | zielt auf die nächste Kreuzung vor dem Spieler (höchstens 4 Kacheln voraus, ab Level 21: 6) und schneidet ihm den Weg ab (`Enemy.isCuttingOff()`); ist er höchstens 3 Schritte Laufweg entfernt, läuft er direkt auf ihn zu |
| `PINCER` | bernsteinfarbene Krabbe | zielt auf den Punkt gegenüber dem nächsten anderen jagenden Jäger, gespiegelt am Spieler; zwei Jäger bilden so eine Zange |
| `DRIFTER` | blauer Stern, dreht sich | streift zufällig umher; sieht er den Spieler vor sich in einem geraden, freien Gang (höchstens 9 Kacheln, ab Level 11: 12; nie hinter seinem Rücken), holt er Anlauf (0,4 s in Level 1–3, danach 0,25 s) und stürmt dann auf ihn zu: mit 110 % seines Tempos in Level 1, je Level 4 Prozentpunkte mehr bis 130 % ab Level 6, höchstens aber mit 98 % des Spielertempos |

* Jäger entscheiden nur an Kachelmitten über die nächste Kachel und
  kehren nie von sich aus um. Bei einem Wechsel zwischen Scatter und
  Chase sowie beim Fressen einer Energiekugel drehen alle aktiven
  Jäger einmal um.
* Die übrigen Jäger (`DART`, `PINCER`) wählen an Kreuzungen die
  Richtung, die ihrem Ziel in Luftlinie am nächsten kommt. Steht der
  Spieler aber länger als 1,5 s still, laufen alle jagenden Jäger auf
  dem kürzesten Weg zu ihm: Es gibt kein sicheres Versteck.
* **Endspurt:** Sind nur noch 20 Punkte übrig, jagt der `BRUTE`
  (`GameSimulation.isHunting()`): Er macht keine Scatter-Phasen mehr
  mit und ist 0,15 Kacheln/s schneller als die anderen Jäger, höchstens
  aber 98 % des Spielertempos (`DifficultySettings.huntingSpeed()`).
  Nach einem Lebensverlust setzt die Jagd erst nach 4 s Spielzeit
  wieder ein. Für den Spieler gilt im Endspurt (siehe auch „Flow“):
  * Jeder der letzten 20 Punkte bringt pauschal 50 Punkte, unabhängig
    vom Flow.
  * Er läuft mindestens so schnell wie auf Flow-Stufe 2 (5,6 Kacheln/s).
  * Punkte in einer Nachbarkachel nimmt er im Vorbeilaufen mit, sobald
    er höchstens 1,06 Kacheln von ihnen entfernt ist, etwa den ersten
    Punkt eines Seitengangs beim Überqueren der Kreuzung.
  * Mit einem Punkt frisst er auch die folgenden Punkte desselben
    Gangstücks (auch um Ecken) bis zur nächsten Kreuzung, deren Punkt
    noch dazugehört; Tunnel unterbrechen das.
  * Diese drei Endspurt-Hilfen gelten nur in Labyrinthen mit mehr als
    40 Punkten (alle mitgelieferten Labyrinthe); ein winziges Labyrinth
    wäre sonst mit dem ersten Punkt leergefegt.
* **Wellen:** Die Jäger wechseln zwischen Scatter (jeder zieht sich in
  seine Ecke zurück) und Chase (Jagd). Es gibt vier Wellen aus Scatter
  und Chase (ab Level 11 nur zwei); danach jagen sie dauerhaft. Die Wellenuhr steht still,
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
  Kreuzungen zufällig. Sie werden dunkel mit einem Rand in der Farbe
  der Energiekugel des Levels und schwitzen; in den letzten 30 % der
  Zeit (mindestens 0,8 s) blinkt der Rand weiß. Wird die Kugel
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
* Ein Punkt bringt 10 × (1 + Flow-Stufe) Punkte, also 10 bis 50 (im
  Endspurt pauschal 50).
* Jede Flow-Stufe macht den Spieler 6 % schneller (bis 6,2
  Kacheln/s).
* Auf den Kacheln eines Tunnels (ohne Punkte) läuft die Flow-Uhr
  nicht weiter.
* Vergehen 0,7 s ohne gefressenen Punkt, geht eine Flow-Stufe verloren
  (nicht der ganze Flow), und das nächste Zeitfenster von 0,7 s
  beginnt; von Stufe 4 bis 0 dauert es also 2,8 s. Jeden Verlust meldet
  `GameEventListener.onFlowBroken(vorherigeStufe)`. Wie viel vom
  Zeitfenster noch bleibt, liefert `GameSimulation.flowWindowLeft()`
  (1 bis 0). Eine Energiekugel hält den Flow am Leben, zählt aber nicht
  als Punkt.
* Der Tempo-Bonus einer verlorenen Stufe klingt über 1 s aus, statt die
  Figur schlagartig abzubremsen.
* Auf der höchsten Stufe verlängert eine Energiekugel die
  Verängstigung um 1,5 s.

## Bonus-Edelstein

Nach 35 % und nach 75 % der gefressenen Punkte erscheint ein
Edelstein und bleibt 9 s liegen. Er bringt bis Level 3 1000 Punkte,
danach 200 mehr je Level, höchstens 3000 (ab Level 13). Er erscheint
etwas abseits des Wegs des Spielers: auf einer Kachel 6 bis 12
Schritte voraus (ohne umzukehren), deren Weg an mindestens einer
Kreuzung abbiegt, sodass der Spieler sich für ihn entscheiden muss;
mindestens 6 Schritte Laufweg und 6 Kacheln Luftlinie von jedem
gefährlichen Jäger entfernt (auch von einem, der gerade den Zwinger
verlässt), bevorzugt leer. Gibt es keine solche Kachel, nimmt er eine sichere
Kachel 6 bis 12 Schritte voraus; sonst nimmt er eine zufällige sichere Kachel mindestens
4 Schritte vom Spieler, bevorzugt leer, unterhalb des Zwingers und in
der Mitte. Geht ein Leben verloren, während ein Edelstein liegt,
erscheint er mit dem Neustart der Runde wieder (volle 9 s). Ein Ring
um den Edelstein schrumpft mit der verbleibenden Zeit; in den letzten
2 s blinkt er.

## Hilfen auf dem Bildschirm

* Sind höchstens 20 Punkte übrig, leuchten sie stärker und werden größer.
* Sind höchstens 20 Punkte übrig, zeigt ein goldener Pfeil neben dem
  Spieler zum nächsten Punkt (nach Laufweg), solange dieser mehr als
  2,5 Kacheln entfernt ist.
* Ein Jäger im Zwinger blinkt kurz, bevor er herauskommt.
* Bricht der Flow ab, blinkt die Flow-Anzeige rot.

## Punkte und Leben

| Ereignis | Punkte |
| -------- | ------ |
| Punkt | 10 × (1 + Flow-Stufe), im Endspurt 50 |
| Energiekugel | 50 |
| Jäger fressen (1./2./3./4. je Kugel) | 250 / 500 / 1000 / 2000 |
| Edelstein | 1000 bis Level 3, dann + 200 je Level, höchstens 3000 |

* Startleben: 3, Maximum: 5.
* Zusatzleben: alle 20 000 Punkte (solange das Maximum nicht erreicht
  ist).

## Schwierigkeitskurve

Das Spielertempo bleibt in allen Leveln gleich, damit sich die
Steuerung nie anders anfühlt. Pro Level ändern sich
(`DifficultySettings`, ab Level 16 konstant):

* Jägertempo: 3,75 Kacheln/s + 0,1 pro Level bis Level 10, danach
  + 0,035 pro Level bis 4,86 (0,97 × Spielertempo) in Level 16
* Tempo verängstigter Jäger: 2,5 Kacheln/s + 0,05 pro Level, höchstens
  2,6 (ab Level 3)
* Verängstigungszeit: 7,0 s − 0,35 s pro Level, mindestens 4,5 s
* Freigabeabstand im Zwinger: 4,0 s − 0,3 s pro Level bis Level 10,
  danach − 0,1 s pro Level bis 0,8 s
* Scatter: 7,0 s − 0,4 s pro Level, mindestens 3,0 s; in Level 1–10
  hat die dritte Welle 70 %, die vierte 50 % davon, ab Level 11 gibt es
  nur zwei Scatter-Phasen (100 % und 50 %)
* Chase: 18 s + 1 s pro Level

| Level | Jäger | Verängstigt-Tempo | Verängstigt (s) | Freigabe (s) | Scatter (s) | Chase (s) |
| ----- | ----- | ----------------- | --------------- | ------------ | ----------- | --------- |
| 1     | 3,75  | 2,50              | 7,00            | 4,0          | 7,0         | 18        |
| 2     | 3,85  | 2,55              | 6,65            | 3,7          | 6,6         | 19        |
| 3     | 3,95  | 2,60              | 6,30            | 3,4          | 6,2         | 20        |
| 4     | 4,05  | 2,60              | 5,95            | 3,1          | 5,8         | 21        |
| 5     | 4,15  | 2,60              | 5,60            | 2,8          | 5,4         | 22        |
| 6     | 4,25  | 2,60              | 5,25            | 2,5          | 5,0         | 23        |
| 7     | 4,35  | 2,60              | 4,90            | 2,2          | 4,6         | 24        |
| 8     | 4,45  | 2,60              | 4,55            | 1,9          | 4,2         | 25        |
| 9     | 4,55  | 2,60              | 4,50            | 1,6          | 3,8         | 26        |
| 10    | 4,65  | 2,60              | 4,50            | 1,3          | 3,4         | 27        |
| 11    | 4,69  | 2,60              | 4,50            | 1,2          | 3,0         | 28        |
| 12    | 4,72  | 2,60              | 4,50            | 1,1          | 3,0         | 29        |
| 13    | 4,76  | 2,60              | 4,50            | 1,0          | 3,0         | 30        |
| 14    | 4,79  | 2,60              | 4,50            | 0,9          | 3,0         | 31        |
| 15    | 4,83  | 2,60              | 4,50            | 0,8          | 3,0         | 32        |
| 16+   | 4,86  | 2,60              | 4,50            | 0,8          | 3,0         | 33        |

Kein gefährlicher Jäger ist je schneller als 98 % des Spielertempos
(4,9 Kacheln/s): Das gilt auch für den stürmenden `DRIFTER` und den
jagenden `BRUTE`. Auf einer Geraden
kann der Spieler also jedem Jäger davonlaufen.

**Welche Jäger mitspielen** (`DifficultySettings.roster`): Jedes Level
bringt einen neuen Jäger. Level 1 hat den `BRUTE` und den
umherstreifenden `DRIFTER`, Level 2 zusätzlich den `DART`, ab Level 3
spielen alle vier (`BRUTE`, `DART`, `PINCER`, `DRIFTER`). Die
Labyrinthdatei legt die Startplätze fest (`1`–`4`); Startplatz 1 (über
dem Tor) bekommt immer den `BRUTE`. Hat ein Labyrinth weniger
Startplätze als Jäger, setzt die Simulation die übrigen in freie
Kacheln des Zwingers.

Die zehn Labyrinthe sind nach ihrer gemessenen Schwierigkeit geordnet
(vorausschauender Testspieler gegen alle vier Jäger), das leichteste
zuerst. Die Energiekugeln liegen in jedem Labyrinth anders: eine je
Viertel, mindestens 8 Schritte vom Start des Spielers und 6 vom Tor
entfernt, mindestens 5 Schritte von den Ecken, nicht am Zwinger oder
auf der Mittelachse und an anderen Stellen als in den übrigen
Labyrinthen; kein Labyrinth spiegelt seine Kugeln.

## Prüfungen

* `./gradlew :core:test` prüft alle Leveldateien
  (`AssetLevelValidationTest`, `LevelSolvabilityTest`) und die Regeln
  oben (`GameSimulationTest`), darunter Abbiegen, Flow, Kette,
  Zwinger, Edelstein, Pause und Kopien der Simulation.
* `GameSimulationTest` lässt außerdem den Computerspieler
  (`AutoPlayer`) das erste Labyrinth spielen; er muss es in der Regel
  schaffen.
* `./gradlew :core:balanceTest` (unter einer Minute) lässt einen
  vorausschauenden Testspieler (`LookaheadPlayer`, probiert alle
  Richtungen auf Kopien der Simulation) die Level 1 bis 20 je zehnmal
  so, wie sie im Spiel vorkommen (also ab Level 11 gespiegelt),
  spielen. Er schlägt fehl, wenn ein Level seltener als achtmal
  geschafft wird oder mehr als 2,5 Leben je Lauf kostet, wenn ein
  Level mehr als 1,2 Leben je Lauf mehr kostet als das vorige
  (höchstens 5 Leben je Lauf gezählt), wenn die
  Level 1 bis 3 im Mittel mehr als 0,6 Leben kosten oder wenn sie nicht
  leichter sind als die Level 8 bis 10.
* Wie sich das Spiel anfühlt und aussieht, wird mit Probeläufen
  geprüft: `./gradlew desktop:trial` spielt das Spiel unsichtbar (auf
  Wunsch mit dem `AutoPlayer`) und speichert Bildschirmfotos, siehe
  `README.md`.
