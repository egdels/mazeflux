package de.mazeflux.core.level;

/**
 * Thrown by {@link LevelParser} when a level file violates the format
 * or the validation rules. The message always describes the exact
 * problem and, where possible, the offending position.
 */
public class LevelParseException extends RuntimeException {

    public LevelParseException(String message) {
        super(message);
    }
}
