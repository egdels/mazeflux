package de.mazeflux.core.render;

import com.badlogic.gdx.graphics.Color;

import de.mazeflux.core.sim.EnemyType;

/** The game's colors. Each level gets its own wall color. */
public final class Palette {

    public static final Color BACKGROUND = rgb(0x0A0B1E);
    public static final Color BACKGROUND_GLOW = rgb(0x1A1840);

    public static final Color PLAYER = rgb(0x46F0B4);
    public static final Color PLAYER_RIM = rgb(0x0E4D3D);
    public static final Color PLAYER_GLOW = rgb(0x46F0B4);

    public static final Color EYE_WHITE = rgb(0xFFFFFF);
    public static final Color PUPIL = rgb(0x151530);
    public static final Color MOUTH = rgb(0x2A0F2A);

    /** Grey that scared chasers fade towards. */
    public static final Color SCARED_GREY = rgb(0xB8BCD8);

    public static final Color DOT = rgb(0xFFE6C4);
    public static final Color ORB_CORE = rgb(0xFFFFFF);

    public static final Color TEXT = rgb(0xF4F1FF);
    public static final Color TEXT_DIM = rgb(0x9C9BC8);
    public static final Color ACCENT = rgb(0xFFD166);

    /**
     * Level themes: wall color and a contrasting orb color. Seven themes
     * against ten mazes, so a repeated maze comes back in another color.
     */
    private static final Color[] WALLS = {
        rgb(0xE84393), rgb(0x3D6BFF), rgb(0xF07A2A), rgb(0x8A5CF0), rgb(0x14A3B8),
        rgb(0xD6334A), rgb(0x6CC24A), rgb(0xD9A21B), rgb(0x2FB58C), rgb(0x2D9CFF),
    };
    private static final Color[] ORBS = {
        rgb(0x5CF2FF), rgb(0xFFD166), rgb(0x7DF9FF), rgb(0xFFD166), rgb(0xFF7AD0),
        rgb(0xC8FF5C), rgb(0xB78CFF), rgb(0x7DF9FF), rgb(0xFF7AD0), rgb(0xFFB15C),
    };

    private Palette() {
    }

    private static int theme(int level) {
        return (Math.max(level, 1) - 1) % WALLS.length;
    }

    /** @return the wall color of the given 1-based level */
    public static Color wall(int level) {
        return WALLS[theme(level)];
    }

    /** @return the energy orb color of the given level, contrasting with its walls */
    public static Color orb(int level) {
        return ORBS[theme(level)];
    }

    private static final Color BRUTE = rgb(0xFF4F5E);
    private static final Color DART = rgb(0xB072FF);
    private static final Color PINCER = rgb(0xFFB23E);
    private static final Color DRIFTER = rgb(0x3EC5FF);

    /** @return the chaser's body color (shared: do not modify) */
    public static Color enemy(EnemyType type) {
        switch (type) {
            case BRUTE:
                return BRUTE;
            case DART:
                return DART;
            case PINCER:
                return PINCER;
            default:
                return DRIFTER;
        }
    }

    /** @return a new dark version of the color for outlines */
    public static Color rim(Color color) {
        return rim(color, new Color());
    }

    /** Writes a dark version of the color for outlines into {@code out}. */
    public static Color rim(Color color, Color out) {
        return out.set(color.r * 0.28f, color.g * 0.22f, color.b * 0.32f + 0.05f, 1f);
    }

    public static Color rgb(int value) {
        return new Color(((value >> 16) & 0xFF) / 255f, ((value >> 8) & 0xFF) / 255f,
                (value & 0xFF) / 255f, 1f);
    }
}
