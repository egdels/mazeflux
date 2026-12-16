# Asset-Lizenzen

Alle Assets dieses Projekts müssen selbst erstellt oder unter einer
F-Droid-kompatiblen freien Lizenz verfügbar sein. Jede Quelle wird in
dieser Datei dokumentiert. Assets mit unklarer Herkunft sind nicht
zulässig.

## Übersicht

| Asset | Pfad | Quelle | Autor | Lizenz |
|-------|------|--------|-------|--------|
| App-Icon (adaptiv) | `android/src/main/res/drawable/ic_launcher_foreground.xml` | selbst erstellt | MazeFlux-Projekt | GPL-3.0-or-later |
| Leveldateien 1–10 | `assets/levels/level01.txt` bis `level10.txt` | selbst erzeugt mit `tools/mazegen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Punkt fressen | `assets/sounds/dot.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Energiekugel | `assets/sounds/orb.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Jäger gefressen | `assets/sounds/eat_enemy.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Spieler erwischt | `assets/sounds/caught.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Level geschafft | `assets/sounds/level_clear.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Countdown | `assets/sounds/ready.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Edelstein gefressen | `assets/sounds/gem.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Edelstein erscheint | `assets/sounds/gem_appears.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Zusatzleben | `assets/sounds/extra_life.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Flow-Stufe | `assets/sounds/flow_up.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Game-over | `assets/sounds/game_over.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Menü | `assets/sounds/menu.wav` | selbst erzeugt mit `tools/sfxgen.py` | MazeFlux-Projekt | GPL-3.0-or-later |
| Schrift Lato Regular | `assets/fonts/Lato-Regular.ttf` | Lato 1.0 (unverändert, wie in RDoc mitgeliefert) | Łukasz Dziedzic | SIL Open Font License 1.1 (`assets/fonts/OFL.txt`) |

Alle Soundeffekte erzeugt das projekteigene Skript `tools/sfxgen.py`
(Python-Standardbibliothek) aus einfachen Wellenformen und Rauschen;
es wurden keine fremden Aufnahmen oder Samples verwendet. Skript und
erzeugte Dateien stehen unter der Projektlizenz GPL-3.0-or-later.
Die Leveldateien erzeugt ebenso das projekteigene Skript
`tools/mazegen.py`.

Alle Spielgrafiken (Spielfigur, Jäger, Labyrinth, Effekte) werden zur
Laufzeit im Code gemalt (`core/src/main/java/de/mazeflux/core/render/Art.java`);
es gibt dafür keine Bilddateien. Die Figuren sind eigene Entwürfe und
lehnen sich an keine Figuren anderer Spiele an.

Die Schrift Lato ist das einzige fremde Asset. Sie steht unter der SIL
Open Font License 1.1, die das Bündeln mit Software erlaubt; Copyright-
Hinweis und vollständiger Lizenztext liegen als `assets/fonts/OFL.txt`
neben der Schriftdatei und werden mit der App ausgeliefert.
