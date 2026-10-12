# Spielregeln und Balancing

Dieses Dokument beschreibt die Spielregeln von MazeFlux und die
Schwierigkeitskurve der zehn mitgelieferten Level (Stand Sitzung 5).

## Grundregeln

* Der Spieler bewegt sich mit konstant 4,0 Kacheln/s durch das
  Labyrinth und sammelt alle normalen Sammelobjekte, um das Level
  abzuschließen.
* Richtungswünsche werden gepuffert und an der nächsten passenden
  Kreuzung ausgeführt. Ein Wunsch verfällt, wenn der Spieler seitdem
  mehr als 2,5 Kacheln gelaufen ist, ohne abbiegen zu können. Kommt
  ein Abbiegewunsch bis zu 0,3 Kacheln nach einer passenden Kreuzung,
  wird noch an dieser Kreuzung abgebogen.
* Kontakt mit einem gefährlichen Gegner kostet ein Leben; beim
  Verlust des letzten Lebens endet das Spiel (Game-over).
* Nach einem Lebensverlust beginnt das Spiel wieder mit einer
  Scatter-Phase, wie bei einem Levelstart. Eine unterbrochene
  Chase-Phase läuft nicht weiter, sonst würden die Gegner den
  Spieler direkt nach dem Neustart erneut jagen.
* Zu Beginn jedes Levels und nach jedem Lebensverlust läuft ein
  Bereit-Countdown von 2,0 s („BEREIT“): Spieler und Gegner stehen
  still, eine Richtung kann aber schon gewählt werden und wird mit dem
  Ende des Countdowns ausgeführt. Gegner starten mindestens 6 Kacheln
  Laufweg vom Spieler entfernt.
* Energieobjekte machen alle aktiven Gegner für begrenzte Zeit
  verwundbar; verwundbare Gegner sind langsamer, fliehen und können
  ausgeschaltet werden. Ausgeschaltete Gegner kehren mit 6,0
  Kacheln/s zu ihrem Startpunkt zurück und steigen nach einer kurzen
  Wartezeit wieder ein.
* Teleport-Paare (`T`) verbinden zwei Kacheln: Erreicht der Spieler
  ein Teleport-Feld, erscheint er auf dem verbundenen Feld und läuft
  in seiner bisherigen Richtung weiter. Das Zielportal ist erst
  wieder aktiv, wenn der Spieler es verlassen hat. Gegner nutzen
  Teleporter nicht; sie planen ihre Wege ausschließlich über das
  Labyrinth.

## Punkte

| Ereignis                          | Punkte |
| --------------------------------- | ------ |
| Normales Sammelobjekt             | 10     |
| Energieobjekt                     | 50     |
| Verwundbaren Gegner ausschalten   | 200    |

* Startleben: 3, Maximum: 5.
* Zusatzleben: jedes Mal, wenn der Punktestand ein Vielfaches von
  2000 überschreitet (bis zum Maximum von 5 Leben).
* Punkte und Leben werden beim Levelabschluss ins nächste Level
  übernommen. Nach einem Game-over startet das aktuelle Level mit
  frischem Punktestand und frischen Leben.

## Schwierigkeitskurve

Die Schwierigkeit steigt linear über die zehn Level. Level 1
entspricht den Werten der früheren Sitzungen. Pro Level ändern sich:

* Gegnergeschwindigkeit: +0,05 Kacheln/s
* Geschwindigkeit verwundbarer Gegner: +0,05 Kacheln/s
* Verwundbarkeitsdauer: -0,5 s
* Scatter-Phase: -0,3 s
* Chase-Phase: +1,0 s
* Respawn-Wartezeit: -0,05 s

| Level | Gegner-Tempo | Verwundbar-Tempo | Verwundbar (s) | Scatter (s) | Chase (s) | Respawn (s) | Gegneranzahl | Teleport |
| ----- | ------------ | ---------------- | -------------- | ----------- | --------- | ----------- | ------------ | -------- |
| 1     | 3,50         | 2,20             | 6,0            | 7,0         | 20,0      | 2,00        | 2            | ja       |
| 2     | 3,55         | 2,25             | 5,5            | 6,7         | 21,0      | 1,95        | 3            | nein     |
| 3     | 3,60         | 2,30             | 5,0            | 6,4         | 22,0      | 1,90        | 3            | ja       |
| 4     | 3,65         | 2,35             | 4,5            | 6,1         | 23,0      | 1,85        | 3            | nein     |
| 5     | 3,70         | 2,40             | 4,0            | 5,8         | 24,0      | 1,80        | 4            | ja       |
| 6     | 3,75         | 2,45             | 3,5            | 5,5         | 25,0      | 1,75        | 4            | nein     |
| 7     | 3,80         | 2,50             | 3,0            | 5,2         | 26,0      | 1,70        | 4            | ja       |
| 8     | 3,85         | 2,55             | 2,5            | 4,9         | 27,0      | 1,65        | 4            | nein     |
| 9     | 3,90         | 2,60             | 2,0            | 4,6         | 28,0      | 1,60        | 4            | ja       |
| 10    | 3,95         | 2,65             | 1,5            | 4,3         | 29,0      | 1,55        | 4            | ja       |

Die Tabelle wird aus `DifficultySettings.forLevel` abgeleitet
(lineare Formeln, gerundet auf zwei Nachkommastellen).

Zusätzlich wachsen die Labyrinthe von 13x11 (Level 1) auf 21x18
Kacheln (Level 10) und erhalten mehr Kreuzungen. Gegner bleiben in
allen Leveln langsamer als der Spieler (4,0 Kacheln/s), damit jedes
Level fair lösbar ist. Die Kurve wird durch
`DifficultySettingsTest` automatisiert geprüft; die Lösbarkeit aller
Level prüft `LevelSolvabilityTest`.

## Levelaufbau

Schwierigkeit soll aus Gegnertempo, Gegneranzahl und kürzerer
Verwundbarkeit entstehen, nicht aus Fallen. Deshalb gilt für alle
Level (geprüft durch `AssetLevelValidationTest`):

* Keine Sackgasse ist tiefer als 2 Kacheln. Tiefe Sackgassen, an
  deren Ende oft ein Energieobjekt lag, waren in Messungen die
  häufigste Todesursache und machten Level 4, 6 und 8 schwerer als
  ihre Nachfolger.
* Gegner starten mindestens 6 Kacheln Laufweg vom Spieler entfernt.

## Balance-Prüfung

`./gradlew :core:balanceTest` spielt jedes Level unter den echten
Regeln (3 Leben, Schwierigkeit des Levels) mit simulierten
Testspielern (`LookaheadPlayer`): Sie spielen an jeder Kreuzung jede
Richtung auf Kopien der Simulation voraus. Die Vorausschau steht für
das Können; zufällige Startverzögerung und gelegentliche
Fehlentscheidungen machen die Läufe unabhängig voneinander. Geprüft
wird:

* Spielbarkeit: Ein geübter Spieler (1 s Vorausschau) gewinnt jedes
  Level in der großen Mehrheit der Läufe.
* Steigende Schwierigkeit: Die verlorenen Leben eines schwächeren
  Spielers steigen mit der Levelnummer (Rangkorrelation, zweite
  Hälfte schwerer als erste).

Messung zum Stand dieser Kurve (80 Läufe je Level und Könnensstufe,
0,5 s / 0,75 s / 1 s Vorausschau gemittelt):

| Level | 1    | 2    | 3    | 4    | 5    | 6    | 7    | 8    | 9    | 10   |
| ----- | ---- | ---- | ---- | ---- | ---- | ---- | ---- | ---- | ---- | ---- |
| Verlorene Leben je Lauf | 0,04 | 0,17 | 0,21 | 0,34 | 0,34 | 0,65 | 0,75 | 0,78 | 0,85 | 1,10 |
| Gewinnquote bei 1 s | 100 % | 100 % | 100 % | 100 % | 100 % | 98 % | 100 % | 96 % | 99 % | 96 % |

Der `AutoPilot` des Desktop-Solvers eignet sich dafür nicht: Seine
Ergebnisse reagieren kaum auf das Gegnertempo (er verlor Level 2
selbst gegen Gegner mit 1,5 Kacheln/s), sein Durchspieltest nutzt 5
Leben und bis zu 500 Versuche.
