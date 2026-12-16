package de.mazeflux.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

/**
 * The UI font is rasterized at the largest size used, so every text
 * size is reached by scaling down (never up, which would blur it), and
 * the font file ships together with its license.
 */
class UiFontTest {

    @Test
    void fontIsRasterizedAtTheLargestUsedSize() {
        assertEquals(38f, UiFont.generatedSize(1f));
        assertEquals(105f, UiFont.generatedSize(2.8125f));
    }

    @Test
    void allUsedSizesScaleDown() {
        float uiScale = 2.8125f;
        float generated = UiFont.generatedSize(uiScale);
        for (float scale : new float[] {1.2f, 1.3f, 1.4f, 1.5f, 1.8f, 2.5f}) {
            assertTrue(UiFont.scaleFactor(scale * uiScale, generated) <= 1.01f,
                    "scale " + scale + " would enlarge the rasterized font");
        }
    }

    @Test
    void fontAndLicenseAreShipped() {
        assertTrue(Files.isRegularFile(Paths.get("..", "assets", UiFont.FONT_PATH)));
        assertTrue(Files.isRegularFile(Paths.get("..", "assets", "fonts", "OFL.txt")));
    }

    @Test
    void bigScreensGetALargerRasterButNoHugeAtlas() {
        assertEquals(UiFont.generatedSize(2.625f), UiFont.rasterSize(2.625f, 1f));
        assertEquals(96f, UiFont.rasterSize(2f, 3f));
        assertEquals(UiFont.MAX_RASTER, UiFont.rasterSize(2f, 9f));
    }
}
