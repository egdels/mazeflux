# Contributing

Danke für dein Interesse an MazeFlux.

## Grundregeln

* Spiellogik gehört ausschließlich in das Modul `core` und darf keine
  Android-Abhängigkeiten enthalten.
* Kein Code aus bestehenden Spielen übernehmen.
* Keine Assets ohne nachvollziehbare freie Lizenz; jede Quelle in
  `ASSET_LICENSES.md` dokumentieren.
* Keine neuen Berechtigungen, insbesondere keine Internetberechtigung.
* Keine proprietären Abhängigkeiten, keine Tracking- oder
  Analysebibliotheken.
* Neue Abhängigkeiten nur nach Prüfung von Lizenz, Wartungszustand und
  tatsächlicher Notwendigkeit.
* Verständlicher Java-Code statt cleverer Kurzlösungen; unnötige
  Abstraktionen vermeiden.
* Kleine, thematisch klare Commits.
* Dokumentation in derselben Änderung aktualisieren wie den Code.

## Qualität

* Vor jedem Pull Request `./gradlew test` ausführen.
* Neue Spiellogik mit Unit-Tests abdecken; die Simulation muss
  deterministisch und framerateunabhängig bleiben.
* Fehlgeschlagene Tests und bekannte Einschränkungen offen
  dokumentieren.

## KI-Unterstützung

Es gilt die [AI Policy](AI_POLICY.md): KI darf unterstützen, alle
Änderungen werden von einem Menschen geprüft und verantwortet.

## Lizenz

Beiträge werden unter GPL-3.0-or-later eingereicht (siehe `LICENSE`).
