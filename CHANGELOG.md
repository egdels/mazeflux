# Changelog

Alle nennenswerten Änderungen an diesem Projekt werden in dieser Datei
dokumentiert. Das Format orientiert sich an
[Keep a Changelog](https://keepachangelog.com/de/1.1.0/).

## [Unreleased]

### Geändert (Neuaufbau)

Spiellogik, Grafik, Labyrinthe und Sounds wurden von Grund auf neu
gebaut. Die drei Abschnitte „Prüfrunde“ darunter folgen auf den
Neuaufbau (die oberste ist die neueste und gilt bei Widersprüchen).
Die Abschnitte ab „Entfernt (Neuaufbau)“ beschreiben den Stand vor dem
Neuaufbau; wo sie widersprechen, gilt dieser Abschnitt.

* Neue Simulation (`GameSimulation`, `Player`, `Enemy`) mit festem
  Schritt von 1/120 s; der Zufall steckt als SplitMix64-Zustand in der
  Simulation, sodass `GameSimulation.copy()` exakt weiterspielt
* Steuerung: Richtungswünsche gelten 0,6 s, abgebogen wird überall in
  der Kreuzungskachel mit Kurvenschneiden, Umkehren sofort; Spieler
  läuft mit 5,0 Kacheln/s
* Wischsteuerung (`SwipeTracker`, `SwipeInput`) reagiert schon während
  der Fingerbewegung: alle 14 dp in klarer Richtung ein Lenkbefehl, ein
  Strich kann mehrere Kurven steuern (ersetzt
  `SwipeDirectionListener`)
* Vier Jäger mit eigenem Jagdverhalten (`EnemyType`): `BRUTE` (direkt),
  `DART` (schneidet an der nächsten Kreuzung ab), `PINCER` (Zange mit
  einem zweiten Jäger), `DRIFTER` (streift umher, stürmt bei
  Sichtkontakt); Scatter-/Chase-Wellen, danach Dauerjagd
* Zwinger mit Tor (`=`, nur für Jäger) auf der Mittelachse; Jäger
  werden nacheinander freigelassen, gefressene kehren als Kern zurück
* Energiekugeln machen Jäger fressbar; Kette 250/500/1000/2000 Punkte
  mit kurzem Innehalten nach jedem gefressenen Jäger
* Flow: Punkte ohne Pause steigern alle 8 Punkte die Flow-Stufe (bis
  4), die die Punkte je Punkt vervielfacht und den Spieler etwas
  schneller macht; je 0,7 s ohne Punkt fällt der Flow um eine Stufe
* Bonus-Edelstein nach 35 % und 75 % der Punkte; Zusatzleben alle
  20 000 Punkte (höchstens 5 Leben)
* Ein Lauf geht ohne Unterbrechung von Level zu Level; nach dem
  zehnten Labyrinth wiederholen sich die Labyrinthe, die
  Schwierigkeit steigt weiter (inzwischen bis Level 16)
* Neue Schwierigkeitskurve (`DifficultySettings`): schnellere Jäger,
  kürzere Verängstigung, schnellere Freigabe, kürzere Scatter-Phasen
* Zehn neue Labyrinthe im Hochformat (15×27), erzeugt mit
  `tools/mazegen.py`: spiegelsymmetrisch, ohne Sackgassen, mit
  Zwinger und in neun von zehn Labyrinthen einem Tunnelpaar in
  wechselnder Zeile
* Grafik wird vollständig im Code gemalt: `Painter` rastert Formen aus
  Distanzfunktionen mit Kantenglättung, `Art` erzeugt daraus beim Start
  alle Sprites; eigene Figuren (grüne runde Spielfigur, roter Kasten,
  violetter Pfeil, bernsteinfarbene Krabbe, blauer Stern), Partikel,
  Punktzahlen, Bildschirmwackeln (`Effects`), neue obere Leiste mit
  Flow-Anzeige (`Hud`); ersetzt `LevelRenderer`, `HudRenderer` und
  `MazeViewport`
* Menüs mit leuchtendem Titel, Figurenparade und Pill-Schaltflächen,
  die beim Loslassen auslösen; Pause, Level geschafft und Game-over
  als Meldungskarten
* Zwölf neue Soundeffekte, erzeugt mit `tools/sfxgen.py`; die sechs
  alten Sounds entfallen
* Neuer Desktop-Task `./gradlew desktop:trial`: spielt das Spiel
  unsichtbar mit fester Frame-Zeit, optional mit Computerspieler
  (`AutoPlayer`), und speichert Bildschirmfotos

### Geändert (dritte Prüfrunde)

* Eigener Look: Punkte sind Rauten, Energiekugeln limettengrün oder
  magenta (nie blaue Wände mit gelben Kugeln), fressbare Jäger dunkel
  mit leuchtendem Rand; Flux bleibt rund und futtert mit den Backen
* Hauptmenü: die Jäger kreisen um Flux, darunter der Rekord; neue
  bebilderte Spielanleitung direkt im Hauptmenü
* Flow-Anzeige heißt überall „Flow ×N“, die Zeit bis zum Abbruch läuft
  als Perlen-Uhr um Flux ab; größere Figuren und Endspurt-Pfeil
* Karten: Level-Ende mit „Edelsteine x/y“ und „Weiter: Level N“;
  „Nochmal ab Level N“ startet mit 0 Punkten, „Level neu starten“
  behält die aktuellen Leben; Karten und Menüs ohne Knöpfe passen sich
  kleinen und querliegenden Bildschirmen an
* Ab Level 11 wiederholte Labyrinthe in anderen Farben
* Einstellung „Bildschirm wackeln“; Vibration nur bei vorhandenem Motor
* Die Level-Ende-Karte wartet, solange die Mitteilungsleiste offen ist
* Endspurt: ein gefressener Punkt nimmt den Rest seines Gangs mit, der
  Magnet erwischt Seitengänge zuverlässig (nur in Labyrinthen mit mehr
  als 40 Punkten)
* Labyrinthe neu erzeugt, Energiekugeln weiter vom Start und je
  Labyrinth anders verteilt; Jäger mindestens 4,5 s fressbar und
  höchstens 2,6 Kacheln/s schnell
* Jagd-Tempo: Normaltempo + 0,15, höchstens 98 % des Spielertempos;
  Funkels Ansturm in den ersten Leveln sanfter
* Tunnel halten die Flow-Zeit an; Edelstein liegt hinter einer
  Abzweigung
* Ab Level 11 gespiegelte Labyrinthe und schärfere Jäger, ab Level 21
  nur noch zwei Energiekugeln
* Neue Balance-Prüfung (`./gradlew :core:balanceTest`,
  `LookaheadPlayer`) spielt Level 1–20 je zehnmal
* Balance-Test spielt die Level wie im Spiel, zählt höchstens 5 Leben
  je Lauf und erkennt Schwierigkeitssprünge
* Energiekugeln liegen in keinem Labyrinth mehr spiegelbildlich und
  mindestens fünf Schritte von den Ecken entfernt; Labyrinth 6 startet
  weiter vom Zwinger entfernt
* Zweite Runde in der Reihenfolge der gemessenen Schwierigkeit der
  gespiegelten Labyrinthe; ab der dritten Runde bleiben die dem Start
  nächste und die fernste Energiekugel, zwei Scatter-Phasen wie in der
  zweiten Runde
* Edelstein hält auch in Luftlinie Abstand zu Jägern, die gerade den
  Zwinger verlassen

### Geändert (zweite Prüfrunde)

* Spiel: ein neuer Jäger pro Level (Level 1 zwei, Level 2 drei, ab
  Level 3 alle vier), Labyrinthe nach Schwierigkeit sortiert und mit
  unterschiedlichem Zwinger, Tunnel, Start und Kugeln; Gänge ohne
  Kreuzung höchstens 7 Kacheln lang
* Kurven ohne Abzweig nimmt die Figur von selbst; Wünsche verfallen nur
  an echten Kreuzungen
* Endspurt fairer: Jagd erst 4 s nach einem Lebensverlust, Jäger nie
  schneller als der Spieler, Punkte im Nachbargang werden mitgenommen,
  feste Punkte für die letzten 20 Punkte; Pfeil zum nächsten Punkt
  folgt den Gängen
* Flow fällt stufenweise statt auf null; ein Ring um die Figur zeigt
  die verbleibende Zeit; Anzeige heißt „Punkte ×N“
* Edelstein 1000–3000 Punkte, erscheint auf dem Weg vor dem Spieler;
  Zusatzleben alle 20 000 Punkte
* Optik: Neon-Kanten, zehn verschiedene Farbthemen, fressbare Jäger in
  der Farbe der Kugel, Kugeln ohne Symbol, goldene Hauptknöpfe,
  Hinweise für Jagd und Abschneiden, Fänger tritt beim Treffer zurück
* Karten: „Geschafft!“ mit großen Levelpunkten, Edelstein-Symbolen und
  Weitertippen; Game over mit Rekord und „Weiter ab Level N“; Pause mit
  Ton und Neustart
* Menüs: Figuren mit Rollen, Einstellungen mit Schaltern und
  Spielanleitung, Bestenliste mit Medaillen, Level-Auswahl mit
  Bestwerten, Über-Seite mit Version; Querformat mit Seitenspalte
* Technik: Kartenknöpfe reagieren auch bei normal langen Tipps,
  abgebrochene Berührungen werden verworfen, Benachrichtigungsleiste
  stoppt auch den Countdown, Release-APK ohne Baseline-Profile und
  Commit-Angabe (reproduzierbar), Testschalter pro Start, Schrift nach
  Dichteänderung neu gerastert, weniger Allokationen pro Bild

### Geändert (erste Prüfrunde)

* Wände als erhabene Blöcke mit runden Ecken, Fase und Schlagschatten
  (`MazePainter`); jedes Level hat sein eigenes Farbthema
* Neue Figuren-Zeichnung (`Figures`) mit Gesichtsausdrücken: Flux
  (Spieler), Klotz, Pfeil, Zwick und Funkel; verängstigte Jäger
  behalten ihre Farbe, werden blasser und schwitzen
* Zwinger als Wirbel-Portal, Tunnel als leuchtende Ringe;
  Edelstein mit Restzeit-Ring; ab 20 Punkten zeigt ein Pfeil zum
  nächsten Punkt
* Hauptmenü mit Logo und Figurenreihe, Level-Auswahl als Kacheln mit
  Labyrinth-Vorschau und Schloss, neue Bestenliste mit Level je
  Eintrag, Zurück-Pfeil oben links statt „Zurück“-Knöpfen
* Obere Leiste mit Level-Chip; Leben und Flow-Anzeige unter dem
  Labyrinth, wenn Platz ist; Flow-Abbruch blinkt rot
* Pause- und Game-over-Karte mit Knöpfen („Weiter“, „Hauptmenü“,
  „Nochmal“, „Neues Spiel ab Level 1“); nach der Pause zählt ein
  Countdown herunter, Wischen setzt nicht mehr fort; Zurück während
  „Geschafft!“ wird ignoriert
* „Geschafft!“-Karte mit Punkten, bestem Flow und Edelsteinen,
  dazu Konfetti; kurzer Bildstopp beim Gefangenwerden
* Android: Pause bei Fokusverlust (z. B. Benachrichtigungsleiste),
  laufender Punktestand wird beim Pausieren gesichert und beim
  nächsten Start in die Bestenliste übernommen, Hochformat fest,
  Freischalt-Testschalter nur in Debug-Builds, keine
  Abhängigkeits-Metadaten im APK
* Spielregeln (Jäger finden Verstecke, Endspurt, Wischkurven, späte
  Abbiegungen, Schwierigkeit bis Level 16): siehe
  `docs/GAMEPLAY_RULES.md`

### Entfernt (Neuaufbau)

* Desktop-Solver (`SolverLauncher`, `AutoPilot`, Task `runSolver`)
* Alte Simulation (`PlayerActor`, `EnemyActor`, `EnemyState`,
  `DistanceField`) samt zugehöriger Tests, darunter die
  Balance-Prüfung mit `LookaheadPlayer`

### Geändert (Spielgefühl)

* Neuer Spielzustand `READY`: Zu Beginn jedes Levels und nach jedem
  Lebensverlust stehen alle Figuren 2 s still („BEREIT“). Eine
  Richtung kann schon gewählt werden. Bisher lief das Spiel nach
  einem Treffer sofort weiter, sodass nah startende Gegner mehrere
  Leben in Folge kosten konnten (Level 7: Game-over nach ~1,5 s ohne
  Reaktionsmöglichkeit)
* Gegnerstarts in Level 1 und Level 7 weiter vom Spielerstart entfernt;
  `AssetLevelValidationTest` prüft jetzt einen Mindestabstand von
  6 Kacheln Laufweg
* Spieler und Gegner werden zwischen zwei Simulationsschritten
  interpoliert gezeichnet; das beseitigt Mikroruckler (Frames ohne
  Bewegung gefolgt von doppelten Sprüngen), besonders auf Displays
  mit 90/120 Hz
* Die Pause friert die Restzeit im Akkumulator ein, statt sie zu
  verwerfen; Pause und Fortsetzen lassen die Figuren nicht mehr
  springen

* Abbiegen verzeiht ungenaues Timing: Ein Swipe bis zu 0,3 Kacheln
  nach einer passenden Kreuzung biegt dort noch ab; ein nicht
  ausführbarer Richtungswunsch verfällt nach 2,5 Kacheln Laufweg, statt
  Kreuzungen später unerwartet auszulösen
* Zurück-Taste und Escape pausieren das Spiel zuerst; erst ein
  weiteres Zurück in der Pause beendet den Lauf, trägt den
  Punktestand in die Highscores ein und führt ins Hauptmenü. Bisher
  ging der Lauf ohne Nachfrage verloren
* In der Pause setzt jeder Tipp das Spiel fort
* Pause-, Level- und Game-over-Overlays dunkeln das Labyrinth ab und
  zeigen Punkte, einen neuen Bestwert sowie Hinweise, was Tippen und
  Zurück bewirken. Nach Levelende und Game-over werden Tipps 0,6 s
  lang ignoriert, damit ein Tipp aus dem Spiel das Ergebnis nicht
  überspringt
* HUD und Spielfläche halten Abstand zur Display-Aussparung
  (Safe Insets); die beim Herunterwischen eingeblendete Statusleiste
  verdeckt Punkte und Leben nicht mehr
* Scharfe Schrift: Statt der hochskalierten 15-px-Standardschrift von
  libGDX wird Lato (SIL Open Font License) per FreeType in der
  benötigten Auflösung erzeugt
* Menüs richten Abstände nach der tatsächlichen Schrifthöhe aus:
  Menüeinträge beginnen unter dem Fließtext, und lange Texte (z. B.
  Lizenzen im Querformat) werden verkleinert statt sich zu überlappen
* Große Labyrinthe werden auf langen Hochformat-Displays nicht mehr
  winzig: Kacheln sind mindestens 26 dp groß; passt das Labyrinth
  dann nicht in die Breite, scrollt die Ansicht horizontal mit dem
  Spieler (Level 10 auf dem Testgerät: 73 statt 51 px pro Kachel).
  Gegner außerhalb des sichtbaren Bereichs werden mit farbigen
  Randpfeilen angezeigt
* Haptisches Feedback bei Treffern, Levelabschluss und besiegten
  Gegnern, abschaltbar unter „Einstellungen → Vibration“. Es nutzt
  das View-Haptik-API und benötigt daher keine Android-Berechtigung;
  Geräte ohne vordefinierte Klick-Effekte erhalten einen kurzen
  Vibrationsimpuls als Ersatz
* Desktop-Build: Overlay-Hinweise nennen die Tastatursteuerung
  (Leertaste, Esc) statt Tippen und Zurück; der Vibrationsschalter
  erscheint nur auf Plattformen mit Haptik
* Desktop-Build: `./gradlew desktop:run --args="--landscape"` öffnet
  ein großes Querformat-Fenster (1280×800), in dem alle Level ohne
  Scrollen passen; ohne Option bleibt das Handy-Hochformat
* Level-Balance überarbeitet, gemessen mit simulierten Testspielern
  (`./gradlew :core:balanceTest`): Bisher war die Schwierigkeit ein
  Sägezahn (Level 4, 6 und 8 schwerer als ihre Nachfolger), und ab
  Level 4 scheiterten durchschnittliche Spieler fast immer. Hauptursache
  waren bis zu 5 Kacheln tiefe Sackgassen, oft mit einem
  Energieobjekt am Ende. Jetzt:
  * Trennreihen mit nur zwei Durchgängen haben zusätzlich Durchgänge
    an beiden Rändern; Level 7 hat eine durchgehend offene
    Teleporterreihe und Randdurchgänge, Level 8 zusätzliche
    Randdurchgänge. Keine Sackgasse ist tiefer als 2 Kacheln (neu
    geprüft in `AssetLevelValidationTest`)
  * Nach einem Lebensverlust beginnt wieder eine Scatter-Phase, statt
    eine laufende Chase-Phase fortzusetzen
  * Die Verwundbarkeit sinkt um 0,5 s pro Level (6,0 s bis 1,5 s)
    statt um 0,4 s, damit die großen späten Level spürbar schwerer
    werden
  * Ergebnis: Die verlorenen Leben steigen gleichmäßig von 0,04
    (Level 1) auf 1,10 (Level 10); geübte Testspieler gewinnen jedes
    Level in mindestens 96 % der Läufe

### Behoben

* Die Zurück-Taste im Spiel beendete unter Android 13+ häufig die
  ganze App statt ins Menü zu wechseln: Das libGDX-Backend meldet
  einen Tastendruck doppelt (Tastenereignis und Predictive-Back-
  Callback), die zweite Meldung erreichte bereits das Hauptmenü.
  Doppelte Meldungen innerhalb von 300 ms werden jetzt verworfen
  (`BackKeyFilter`)
* Das Clipping gescrollter Labyrinthe nutzt `HdpiUtils.glScissor`, damit
  es auf HiDPI-Desktops (macOS Retina) den richtigen Bereich trifft

### Geändert (Netzwerk-Design)

* Neues visuelles Thema „digitales Netzwerk" im `LevelRenderer`:
  Das Labyrinth wirkt jetzt wie eine Platine – Wände sind dunkle
  Panels mit leuchtenden Leiterbahn-Kanten zu den Korridoren und
  kleinen Knotenpunkten (Vias), Korridore tragen dezente
  Datenbus-Linien, Teleporter sind rotierende Ports mit pulsierendem
  Kern
* Sammelobjekte sind pulsierende Datenbits (Rauten mit Glow, jeweils
  eigene Pulsphase), Energieobjekte rotierende Energiekerne mit
  breitem Glow und heißem Zentrum
* Die Spielfigur ist jetzt ein Lichtimpuls (Datenpaket): weicher
  Glow, weißglühender Kern, führender Funke in Bewegungsrichtung und
  verblassender Schweif während der Bewegung – statt der bisherigen
  runden Figur mit Mund und Auge
* Gegner sind jetzt korrupte Prozessknoten: glatte, langsam
  rotierende Sechsecke mit weichem Glow, rundem dunklem Kern und
  einer Sensorleiste, deren Schlitz in Bewegungsrichtung blickt –
  statt der bisherigen geisterähnlichen Silhouetten; ein dezentes
  Rotations-Wobbeln und leichtes „Atmen" lassen sie instabil wirken,
  ohne verpixelt auszusehen; verwundbare Prozesse wackeln stärker
  und zeigen flackernde runde Störfunken, besiegte Prozesse
  schrumpfen auf den Sensorfunken, der zum Startpunkt zurückströmt

### Behoben (Netzwerk-Design)

* `SolverLauncher` (Desktop-Debugwerkzeug) kompilierte nicht mehr,
  da er noch die alte 5-Parameter-Signatur von
  `LevelRenderer.render` verwendete; der Aufruf nutzt jetzt die
  aktuelle Signatur mit expliziter Zeichenfläche

### Behoben (Nach Sitzung 8, Querformat)

* Zerschossenes Layout nach Drehen des Geräts bei geöffneter
  Labyrinth-Ansicht: Der `ShapeRenderer` des `LevelRenderer`
  initialisierte seine Projektionsmatrix nur einmalig mit der
  Bildschirmgröße beim Erzeugen; sie wird jetzt in jedem Frame an die
  aktuelle Auflösung angepasst, sodass die Rotation das Spielbild
  korrekt neu layoutet

### Geändert (Nach Sitzung 8, Querformat)

* Android unterstützt jetzt Hoch- und Querformat
  (`android:screenOrientation="fullUser"`); die Rotation erfolgt ohne
  Neustart der Activity und respektiert die Rotationssperre des
  Geräts
* Orientierungsabhängiges HUD-Layout: Im Hochformat reserviert das
  Spiel eine obere Leiste (Punkte, Leben) und einen unteren Streifen
  (Pause-Schaltfläche); im Querformat liegen die HUD-Elemente in
  seitlichen Spalten und die Pause-Schaltfläche wandert in die rechte
  Spalte
* Das Labyrinth wird nur noch in die verbleibende Spielfläche
  eingepasst und überlappt in keiner Ausrichtung mehr mit dem HUD
  (`HudRenderer.playArea`, `LevelRenderer` zeichnet in eine
  Teilfläche)
* Tests für Pause-Schaltflächenposition und Spielfläche in beiden
  Ausrichtungen inklusive Skalierung mit der Display-Dichte

### Behoben (Nach Sitzung 8)

* Touch-Steuerung auf Android: Wischgesten lösen nicht mehr
  versehentlich Pause aus. Sobald sich der Finger merklich bewegt
  hat, wird kein Tap mehr ausgelöst; langsame, aber lange Wischer
  werden über die zurückgelegte Strecke als Richtungswunsch erkannt;
  alle Schwellenwerte (Wischgeschwindigkeit, Wischstrecke,
  Tap-Toleranz) skalieren jetzt mit der Display-Dichte
* Absturz beim Zurück-Navigieren auf Android (Zurücktaste bzw.
  Zurück-Geste): Der Predictive-Back-Callback läuft auf dem
  UI-Thread; Bildschirmwechsel werden jetzt per
  `Gdx.app.postRunnable` auf den Render-Thread verlagert, da sie
  GL-Ressourcen anlegen

### Geändert (Nach Sitzung 8)

* Eigene Pause-Schaltfläche unten mittig im Spiel-HUD (Pause- bzw.
  Weiter-Symbol, skaliert mit der Display-Dichte): Pausieren per
  Tipp erfolgt jetzt nur noch über diese Schaltfläche statt über
  einen Tipp irgendwo auf dem Bildschirm; nach Levelabschluss oder
  Game-over setzt weiterhin ein Tipp an beliebiger Stelle fort
* Randlose Anzeige auf Android: Das Spiel zeichnet jetzt auch in den
  Bereich der Display-Aussparung (`windowLayoutInDisplayCutoutMode`
  `shortEdges`), keine schwarzen Balken mehr auf Geräten mit Notch
* Schriftgröße in Menüs und HUD skaliert nun mit der Display-Dichte
  (`UiScale`), dadurch deutlich größere, lesbare Schrift auf
  hochauflösenden Geräten; Schrifttextur mit linearer Filterung für
  glattere Vergrößerung

### Hinzugefügt (Sitzung 8)

* Abschlussreview dokumentiert in `docs/RELEASE_REVIEW.md`
  (Tests, reproduzierbarer Neubau, Manifest-, Abhängigkeits-,
  Lizenz- und Assetprüfung)
* Projektversion auf 1.0.0 angehoben (Vorbereitung Version 1.0)

### Geprüft (Sitzung 8)

* Alle 89 Unit-Tests grün (`./gradlew test`)
* Zwei Clean-Release-Builds erzeugen ein byteidentisches APK
  (SHA-256 dokumentiert im Review)
* Release-Manifest ohne Netzwerk- oder Systemberechtigungen
* Abhängigkeiten vollständig frei lizenziert (Apache-2.0), keine
  proprietären oder Tracking-Komponenten

### Offen (Sitzung 8)

* Entscheidung: `RELEASE_BLOCKED_WITH_FINDINGS` — Prüfung auf realen
  Geräten, Fastlane-Grafiken (Screenshots, Icon-PNG, Feature
  Graphic), Signierung und menschliche Abschlussfreigabe stehen aus

### Hinzugefügt (Sitzung 7)

* Fastlane-Metadaten für Deutsch und Englisch (Titel, Kurz- und
  Langbeschreibung, Changelog für Versionscode 1)
* Neue Dokumentation `docs/ARCHITECTURE.md` (Module, Pakete,
  Architekturentscheidungen) und `docs/FDROID_BUILD.md`
  (reproduzierbare Buildanleitung inklusive Hinweisen für das
  F-Droid-Rezept und Manifest-Verifikation)
* CI-Workflow (`.github/workflows/ci.yml`): Unit-Tests und
  Android-Debug-Build auf GitHub Actions
* README auf den aktuellen Projektstand gebracht (Release-Build,
  F-Droid-Anleitung)

### Geprüft (Sitzung 7)

* Unsigniertes Release-APK lokal gebaut (`android:assembleRelease`,
  6,7 MB); das Manifest enthält keine Netzwerk- oder sonstigen
  Systemberechtigungen (nur die automatisch erzeugte app-eigene
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`)
* Alle Unit-Tests grün (`./gradlew test`)

### Offen (Sitzung 7)

* Screenshots, Icon-PNG und Feature Graphic für die
  Fastlane-Metadaten (benötigen ein reales Gerät bzw. Grafikexport)
* Prüfung auf realen Android-Geräten und verschiedenen Displaygrößen

### Hinzugefügt (Sitzung 6)

* Bildschirmfluss mit Hauptmenü (Spielen, Level auswählen,
  Einstellungen, Über das Spiel), Levelauswahl, Einstellungen,
  Highscores, Über- und Lizenzseite; Bedienung per Antippen sowie am
  Desktop per Tastatur; die Android-Zurücktaste führt jeweils eine
  Ebene zurück
* Lokale Speicherung ohne Berechtigungen (libGDX Preferences hinter
  einer testbaren `KeyValueStore`-Abstraktion): Soundeinstellung,
  Highscore-Liste (die zehn besten abgeschlossenen Läufe) und höchstes
  freigeschaltetes Level
* Levelauswahl: abgeschlossene Level schalten das jeweils nächste
  dauerhaft frei; nur freigeschaltete Level sind startbar
* Sechs selbst erzeugte Soundeffekte (`assets/sounds/`): Einsammeln,
  Energieobjekt, Gegner ausgeschaltet, Spieler getroffen, Level
  abgeschlossen, Menübestätigung; in den Einstellungen vollständig
  abschaltbar
* Ereignisschnittstelle der Simulation (`GameEventListener`), über die
  die Plattformschicht Sounds abspielt sowie Highscores und
  Levelfortschritt speichert; die Spiellogik bleibt frei von
  Plattformcode
* Aus dem Spiel führt Escape bzw. die Zurücktaste ins Hauptmenü; nach
  einem Game-over und nach Abschluss von Level 10 wird der Punktestand
  automatisch in die Highscore-Liste übernommen
* Tests für Einstellungs-, Highscore- und Fortschrittsspeicherung,
  die Simulationsereignisse und die Menü-Layout- bzw.
  Touch-Zuordnungslogik

### Hinzugefügt (Sitzung 5)

* Zehn handgefertigte Level (`assets/levels/level01.txt` bis
  `level10.txt`) mit wachsender Größe (13x11 bis 21x18), steigender
  Gegneranzahl (2 bis 4) und Teleport-Paaren in den Leveln 1, 3, 5,
  7, 9 und 10
* Teleport-Mechanik in der Simulation: Der Spieler erscheint auf dem
  verbundenen Portal und läuft in seiner Richtung weiter; das
  Zielportal bleibt inaktiv, bis es verlassen wird (kein sofortiges
  Zurückspringen)
* Dokumentierte Schwierigkeitskurve (`DifficultySettings`): pro Level
  schnellere Gegner, kürzere Verwundbarkeit, kürzere Scatter- und
  längere Chase-Phasen sowie kürzere Respawn-Wartezeiten; Level 1
  entspricht den bisherigen Werten, Gegner bleiben stets langsamer
  als der Spieler
* Levelfortschritt: Nach Levelabschluss startet das nächste Level,
  Punkte und Leben werden übernommen; nach Game-over startet das
  aktuelle Level mit frischem Punktestand
* Zusatzleben bei jedem Überschreiten von 2000 Punkten (maximal
  5 Leben)
* Neue Dokumentation `docs/GAMEPLAY_RULES.md` mit Regeln, Punktwerten
  und Balancing-Tabelle
* Automatisierte Durchlaufprüfungen: genau zehn fortlaufend
  nummerierte Level, alle Sammel- und Energieobjekte inklusive
  Teleport-Verbindungen erreichbar, Gegneranzahl monoton steigend;
  Tests für Teleport-Reise, Zusatzleben, Lebensobergrenze,
  Punktemitnahme und die Schwierigkeitskurve

### Hinzugefügt (Sitzung 4)

* Vier klar unterscheidbare Gegnertypen im `core`-Modul (`EnemyActor`,
  `EnemyType`): Hunter (verfolgt den Spieler direkt), Predictor (zielt
  mehrere Kacheln vor den Spieler), Interceptor (spiegelt den Spieler
  am ersten Gegner) und Wanderer (seed-gesteuerte Zielwahl mit Vorzug
  entfernter Kreuzungen)
* Deterministischer Gegner-Zustandsautomat (`EnemyState`: Scatter,
  Chase, verwundbar, Rückkehr, Respawn) mit globalem
  Scatter/Chase-Wechsel (7 s / 20 s)
* Wegfindung über BFS-Distanzfelder; an Kreuzungen wird der nächste
  Schritt gewählt, sofortige Umkehr nur bei Zustandswechseln
* Energieobjekte machen Gegner für begrenzte Zeit verwundbar
  (langsamer, fliehend); verwundbare Gegner können ausgeschaltet
  werden (200 Punkte) und kehren zum Startpunkt zurück, wo sie nach
  kurzer Wartezeit wieder einsteigen
* Kollisionsregeln: Kontakt mit gefährlichen Gegnern kostet ein Leben
  und setzt Spieler und Gegner an ihre Startpunkte zurück
* Gegner-Zufall ausschließlich über injizierbaren Seed; gleiche Seeds
  und Eingaben führen zu identischen Läufen
* Darstellung der Gegner mit nicht nur farblicher Zustandsanzeige
  (Kreis = gefährlich, Quadrat = verwundbar, kleiner Punkt =
  Rückkehr/Respawn)
* Tests für Gegnerzielberechnung aller Typen, Umkehrverbot,
  Verwundbarkeit, Rückkehr und Respawn, Moduswechsel, Kollisions- und
  Punktregeln sowie Determinismus kompletter Läufe

### Hinzugefügt (Sitzung 3)

* Zentrale Spielzustandsmaschine (`GameState`: laufend, pausiert,
  Level geschafft, Game-over) mit allen Übergängen in der Simulation
* Sammelobjekte und Energieobjekte werden beim Überlaufen eingesammelt
  und verschwinden aus der Darstellung
* Punktesystem (10 Punkte je Sammelobjekt, 50 Punkte je Energieobjekt)
* Leben (Start mit 3) mit Rücksetzen der Spielfigur an den Startpunkt
  beim Lebensverlust und Game-over beim letzten Leben
* Levelabschluss, sobald alle normalen Sammelobjekte gesammelt sind
* Pause (P, Escape, Leertaste oder Antippen), die die Simulation
  vollständig anhält; beim Fortsetzen wird keine Wartezeit nachgeholt;
  die App pausiert zudem automatisch beim Wechsel in den Hintergrund
* Neustart des Levels nach Levelabschluss oder Game-over über die
  Pausetaste bzw. Antippen
* Einfache HUD-Anzeige mit Punkten, Leben und Zustandsmeldung
  (`HudRenderer`)
* Zentrale Tests für alle Zustandsübergänge, Einsammeln, Punkte,
  Leben und die vollständige Pausierung

### Hinzugefügt (Sitzung 2)

* Deterministische Simulation mit festem Zeitschritt (1/60 s) im
  `core`-Modul (`GameSimulation`); Bewegung ist framerateunabhängig
* Flüssige Spielerbewegung zwischen Kachelzentren mit Wandkollision,
  Richtungswechseln an Kreuzungen und sofortiger Richtungsumkehr
  (`PlayerActor`, `Direction`)
* Eingabepuffer: früh gewünschte Richtungen werden vorgemerkt und
  automatisch angewendet, sobald sie möglich sind
* Wischsteuerung für Touch-Geräte mit Mindestgeschwindigkeit und
  Achsen-Dominanzprüfung gegen unbeabsichtigte Richtungswechsel
* Desktop-Tastatursteuerung (Pfeiltasten und WASD)
* Darstellung der Spielfigur an ihrer kontinuierlichen Position
* Unit-Tests für Kreuzungen, Eingabepuffer, Wandkollision,
  Framerate-Unabhängigkeit und Eingabezuordnung

### Hinzugefügt (Sitzung 1)

* Kachelbasiertes Levelmodell im `core`-Modul (`TileMap`, `TileType`,
  `Level`, `GridPosition`)
* Dokumentiertes Text-Leveldateiformat (`docs/LEVEL_FORMAT.md`)
* Strikter Levelparser mit präzisen Fehlermeldungen und vollständiger
  Validierung (Rechteckigkeit, gültige Zeichen, Spieler- und
  Gegnerstarts, Teleport-Paare, geschlossene Ränder, Erreichbarkeit)
* Erstes Testlevel `assets/levels/level01.txt`
* Test-Validator, der alle Leveldateien in `assets/levels/` prüft
* Einfache Debug-Darstellung des geladenen Levels auf allen Plattformen

### Hinzugefügt (Sitzung 0)

* libGDX-Projektstruktur mit den Modulen `core`, `android`, `desktop`
  und gemeinsamem `assets`-Verzeichnis
* Leere Android- und Desktop-Anwendung (Platzhalter-Bildschirm)
* JUnit-5-Testinfrastruktur im `core`-Modul
* CI-Grundgerüst (GitHub Actions: Tests und Android-Debug-Build)
* Lizenz GPL-3.0-or-later sowie Projekt- und Architekturdokumentation
* Fastlane-Metadatengerüst für Deutsch und Englisch
