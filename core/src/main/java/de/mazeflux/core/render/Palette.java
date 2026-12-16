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

    public static final Color SCARED = rgb(0x5B63E6);
    public static final Color SCARED_RIM = rgb(0x1E2266);
    public static final Color SCARED_FLASH = rgb(0xF2F4FF);

    public static final Color DOT = rgb(0xFFE6C4);
    public static final Color ORB = rgb(0xFF5FB6);
    public static final Color ORB_CORE = rgb(0xFFE3F3);
    public static final Color GATE = rgb(0xFF7AC8);

    public static final Color TEXT = rgb(0xF4F1FF);
    public static final Color TEXT_DIM = rgb(0x9C9BC8);
    public static final Color ACCENT = rgb(0xFFD166);

    /** Wall line colors, one per level (cycling). */
    private static final Color[] WALLS = {
        rgb(0x4D7CFF), rgb(0xFF4FA3), rgb(0x9A63FF), rgb(0x2EC8FF), rgb(0xFF6B5B),
    };

    private Palette() {
    }

    /** @return the wall color of the given 1-based level */
    public static Color wall(int level) {
        return WALLS[(Math.max(level, 1) - 1) % WALLS.length];
    }

    public static Color enemy(EnemyType type) {
        switch (type) {
            case BRUTE:
                return rgb(0xFF4F5E);
            case DART:
                return rgb(0xB072FF);
            case PINCER:
                return rgb(0xFFB23E);
            default:
                return rgb(0x3EC5FF);
        }
    }

    /** @return a dark version of the color for outlines */
    public static Color rim(Color color) {
        return new Color(color.r * 0.28f, color.g * 0.22f, color.b * 0.32f + 0.05f, 1f);
    }

    public static Color rgb(int value) {
        return new Color(((value >> 16) & 0xFF) / 255f, ((value >> 8) & 0xFF) / 255f,
                (value & 0xFF) / 255f, 1f);
    }
}
