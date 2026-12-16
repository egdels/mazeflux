package de.mazeflux.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

/** The version on the about page must match the build's version. */
class VersionTest {

    @Test
    void theAboutPageShowsTheBuildVersion() throws IOException {
        Path build = Paths.get("..", "build.gradle");
        String text = new String(Files.readAllBytes(build), StandardCharsets.UTF_8);
        assertTrue(text.contains("version = '" + MazeFluxGame.VERSION + "'"),
                "build.gradle and MazeFluxGame.VERSION differ");
    }
}
