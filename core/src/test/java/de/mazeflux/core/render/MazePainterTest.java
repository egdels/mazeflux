package de.mazeflux.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

/** The exact distance transform the maze walls are shaped with. */
class MazePainterTest {

    @Test
    void theDistanceTransformMatchesBruteForce() {
        int width = 23;
        int height = 17;
        Random random = new Random(5);
        boolean[] target = new boolean[width * height];
        for (int i = 0; i < target.length; i++) {
            target[i] = random.nextInt(9) == 0;
        }
        target[0] = true;
        float[] fast = MazePainter.distanceTransform(target, width, height, true);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double best = Double.MAX_VALUE;
                for (int ty = 0; ty < height; ty++) {
                    for (int tx = 0; tx < width; tx++) {
                        if (target[ty * width + tx]) {
                            best = Math.min(best, Math.hypot(tx - x, ty - y));
                        }
                    }
                }
                assertEquals(best, fast[y * width + x], 1e-3, "pixel " + x + "," + y);
            }
        }
    }
}
