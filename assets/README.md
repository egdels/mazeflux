# Assets

Dieses Verzeichnis enthält alle Laufzeit-Assets des Spiels
(Leveldateien, Sounds, Schrift). Es wird vom Desktop- und Android-Modul gemeinsam
verwendet.

Jede Datei muss selbst erstellt oder unter einer F-Droid-kompatiblen
freien Lizenz verfügbar sein und in `../ASSET_LICENSES.md` dokumentiert
werden.

Enthalten sind die zehn Leveldateien (`levels/level01.txt` bis
`levels/level10.txt`, erzeugt mit `../tools/mazegen.py`), die
Soundeffekte (`sounds/*.wav`, erzeugt mit `../tools/sfxgen.py`) und die
Schrift. Alle Figuren und das Labyrinth werden zur Laufzeit im Code
gezeichnet und brauchen keine Bilddateien.
