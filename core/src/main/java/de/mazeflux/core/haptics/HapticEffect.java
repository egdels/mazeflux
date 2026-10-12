package de.mazeflux.core.haptics;

/** Short vibration patterns for gameplay events. */
public enum HapticEffect {

    /** Subtle tick, e.g. when a vulnerable enemy is defeated. */
    LIGHT,

    /** Clear, strong pulse when the player is hit. */
    HIT,

    /** Positive confirmation, e.g. when a level is completed. */
    SUCCESS
}
