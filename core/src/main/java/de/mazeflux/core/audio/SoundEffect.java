package de.mazeflux.core.audio;

/**
 * All sound effects. Each maps to a WAV file in {@code assets/sounds/},
 * synthesised by {@code tools/sfxgen.py}.
 */
public enum SoundEffect {

    DOT("sounds/dot.wav"),
    ORB("sounds/orb.wav"),
    EAT_ENEMY("sounds/eat_enemy.wav"),
    CAUGHT("sounds/caught.wav"),
    LEVEL_CLEAR("sounds/level_clear.wav"),
    READY("sounds/ready.wav"),
    GEM("sounds/gem.wav"),
    GEM_APPEARS("sounds/gem_appears.wav"),
    EXTRA_LIFE("sounds/extra_life.wav"),
    FLOW_UP("sounds/flow_up.wav"),
    GAME_OVER("sounds/game_over.wav"),
    MENU("sounds/menu.wav");

    private final String assetPath;

    SoundEffect(String assetPath) {
        this.assetPath = assetPath;
    }

    /** @return the asset path of the WAV file for this effect */
    public String assetPath() {
        return assetPath;
    }
}
