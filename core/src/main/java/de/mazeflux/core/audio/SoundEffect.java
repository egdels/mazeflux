package de.mazeflux.core.audio;

/**
 * Session 6: all sound effects of the game. Each effect maps to a
 * self-created WAV file in {@code assets/sounds/}.
 */
public enum SoundEffect {

    COLLECT("sounds/collect.wav"),
    ENERGY("sounds/energy.wav"),
    ENEMY_DOWN("sounds/enemy_down.wav"),
    PLAYER_HIT("sounds/player_hit.wav"),
    LEVEL_COMPLETE("sounds/level_complete.wav"),
    MENU_CONFIRM("sounds/menu_confirm.wav");

    private final String assetPath;

    SoundEffect(String assetPath) {
        this.assetPath = assetPath;
    }

    /** @return the asset path of the WAV file for this effect */
    public String assetPath() {
        return assetPath;
    }
}
