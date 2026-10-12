package de.mazeflux.core.screens;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/**
 * Session 6: license page. Summarizes the project and asset licenses;
 * the full texts ship with the source repository (LICENSE,
 * ASSET_LICENSES.md).
 */
public final class LicenseScreen extends TextMenuScreen {

    public LicenseScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "Lizenzen";
    }

    @Override
    protected List<String> bodyLines() {
        return Arrays.asList(
                MazeFluxGame.NAME + " ist freie Software unter der",
                "GNU General Public License 3.0 oder später.",
                "",
                "Alle Grafiken und Klänge sind selbst erstellt",
                "und stehen unter derselben Lizenz",
                "(siehe ASSET_LICENSES.md im Quellcode).",
                "",
                "Schrift: Lato von Łukasz Dziedzic",
                "(SIL Open Font License 1.1).",
                "",
                "Verwendete Bibliothek: libGDX (Apache-2.0).",
                "",
                "Der vollständige Lizenztext liegt dem",
                "Quellcode bei (Datei LICENSE).");
    }

    @Override
    protected List<String> items() {
        return Collections.singletonList("Zurück");
    }

    @Override
    protected void onItem(int index) {
        onBack();
    }

    @Override
    protected void onBack() {
        game.setScreen(new AboutScreen(game));
    }
}
