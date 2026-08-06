package de.mazeflux.core.level;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Session 1: acts as the level validator required by the concept.
 * Parses every level file shipped in the shared assets directory and
 * fails with the parser's error message if any file is invalid.
 */
class AssetLevelValidationTest {

    /** Shared assets directory, relative to the core module working directory. */
    private static final Path LEVELS_DIR = Paths.get("..", "assets", "levels");

    @Test
    void allShippedLevelsAreValid() throws IOException {
        assertTrue(Files.isDirectory(LEVELS_DIR),
                "levels directory not found: " + LEVELS_DIR.toAbsolutePath());
        List<Path> levelFiles;
        try (Stream<Path> files = Files.list(LEVELS_DIR)) {
            levelFiles = files
                    .filter(path -> path.getFileName().toString().endsWith(".txt"))
                    .sorted()
                    .collect(Collectors.toList());
        }
        assertFalse(levelFiles.isEmpty(), "no level files found in " + LEVELS_DIR);

        LevelParser parser = new LevelParser();
        for (Path file : levelFiles) {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            assertDoesNotThrow(() -> parser.parse(text),
                    "invalid level file: " + file.getFileName());
        }
    }
}
