package de.mazeflux.core.screens;

import java.util.ArrayList;
import java.util.List;

import de.mazeflux.core.MazeFluxGame;

/**
 * Settings: sound effects, vibration and screen shake as switches. The
 * choices are persisted locally and take effect
 * immediately.
 */
public final class SettingsScreen extends TextMenuScreen {

    static final String SOUND = "Soundeffekte";
    static final String HAPTICS = "Vibration";
    static final String SHAKE = "Bildschirm wackeln";

    private final List<String> items = new ArrayList<>();

    public SettingsScreen(MazeFluxGame game) {
        super(game);
        items.add(SOUND);
        // The vibration switch is only offered where haptics exist.
        if (game.supportsHaptics()) {
            items.add(HAPTICS);
        }
        items.add(SHAKE);
    }

    @Override
    protected String title() {
        return "Einstellungen";
    }

    @Override
    protected List<String> items() {
        return items;
    }

    @Override
    protected boolean itemsAtTop() {
        return true;
    }

    @Override
    protected Boolean switchValue(int index) {
        String item = items.get(index);
        if (SOUND.equals(item)) {
            return game.settings().soundEnabled();
        }
        if (HAPTICS.equals(item)) {
            return game.settings().hapticsEnabled();
        }
        return game.settings().shakeEnabled();
    }

    @Override
    protected void onItem(int index) {
        String item = items.get(index);
        if (SOUND.equals(item)) {
            game.settings().toggleSound();
        } else if (HAPTICS.equals(item)) {
            game.settings().toggleHaptics();
        } else {
            game.settings().toggleShake();
        }
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }
}
