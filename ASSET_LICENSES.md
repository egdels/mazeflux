# Asset-Lizenzen

Alle Assets dieses Projekts müssen selbst erstellt oder unter einer
F-Droid-kompatiblen freien Lizenz verfügbar sein. Jede Quelle wird in
dieser Datei dokumentiert. Assets mit unklarer Herkunft sind nicht
zulässig.

## Übersicht

| Asset | Pfad | Quelle | Autor | Lizenz |
|-------|------|--------|-------|--------|
| App-Icon (adaptiv) | `android/src/main/res/drawable/ic_launcher_foreground.xml` | selbst erstellt | MazeFlux-Projekt | GPL-3.0-or-later |
| Leveldateien 1–10 | `assets/levels/level01.txt` bis `level10.txt` | selbst erstellt | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Einsammeln | `assets/sounds/collect.wav` | selbst erzeugt (synthetischer Ton) | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Energieobjekt | `assets/sounds/energy.wav` | selbst erzeugt (synthetischer Ton) | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Gegner ausgeschaltet | `assets/sounds/enemy_down.wav` | selbst erzeugt (synthetischer Ton) | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Spieler getroffen | `assets/sounds/player_hit.wav` | selbst erzeugt (synthetischer Ton) | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Level abgeschlossen | `assets/sounds/level_complete.wav` | selbst erzeugt (synthetischer Ton) | MazeFlux-Projekt | GPL-3.0-or-later |
| Soundeffekt Menübestätigung | `assets/sounds/menu_confirm.wav` | selbst erzeugt (synthetischer Ton) | MazeFlux-Projekt | GPL-3.0-or-later |
| Schrift Lato Regular | `assets/fonts/Lato-Regular.ttf` | Lato 1.0 (unverändert, wie in RDoc mitgeliefert) | Łukasz Dziedzic | SIL Open Font License 1.1 (`assets/fonts/OFL.txt`) |

Alle Soundeffekte wurden mit einem einfachen Sinus-Synthesizer
(Python-Standardbibliothek) eigens für dieses Projekt erzeugt; es
wurden keine fremden Aufnahmen oder Samples verwendet.

Die Schrift Lato ist das einzige fremde Asset. Sie steht unter der SIL
Open Font License 1.1, die das Bündeln mit Software erlaubt; Copyright-
Hinweis und vollständiger Lizenztext liegen als `assets/fonts/OFL.txt`
neben der Schriftdatei und werden mit der App ausgeliefert.
