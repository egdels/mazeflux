# Assets

This directory contains all runtime assets of the game (level files,
sounds, font). It is shared by the desktop and Android modules.

Every file must be self-made or available under a free license
compatible with F-Droid, and must be documented in
`../ASSET_LICENSES.md`.

It contains the ten level files (`levels/level01.txt` to
`levels/level10.txt`, generated with `../tools/mazegen.py`), the
sound effects (`sounds/*.wav`, generated with `../tools/sfxgen.py`)
and the font. All figures and the maze are drawn in code at runtime
and need no image files.
