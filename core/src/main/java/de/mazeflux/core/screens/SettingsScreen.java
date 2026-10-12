package de.mazeflux.core.screens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/**
 * Session 6: settings: sound effects and vibration on or off. The
 * choices are persisted locally and take effect immediately.
 */
public final class SettingsScreen extends TextMenuScreen {

    public SettingsScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "Einstellungen";
    }

    @Override
    protected List<String> bodyLines() {
        return Collections.singletonList(
                "Einstellungen werden lokal gespeichert.");
    }

    @Override
    protected List<String> items() {
        List<String> items = new ArrayList<>();
        items.add(soundLabel(game.settings().soundEnabled()));
        // The vibration toggle is only offered where haptics exist.
        if (game.supportsHaptics()) {
            items.add(hapticsLabel(game.settings().hapticsEnabled()));
        }
        items.add("Zurück");
        return items;
    }

    /** @return the label of the sound toggle for the given state */
    static String soundLabel(boolean enabled) {
        return "Soundeffekte: " + (enabled ? "an" : "aus");
    }

    /** @return the label of the vibration toggle for the given state */
    static String hapticsLabel(boolean enabled) {
        return "Vibration: " + (enabled ? "an" : "aus");
    }

    @Override
    protected void onItem(int index) {
        if (index == 0) {
            game.settings().toggleSound();
        } else if (index == 1 && game.supportsHaptics()) {
            game.settings().toggleHaptics();
        } else {
            onBack();
        }
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }
}
