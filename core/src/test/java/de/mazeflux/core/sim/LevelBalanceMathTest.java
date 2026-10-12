package de.mazeflux.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The rank correlation used by the balance check. */
class LevelBalanceMathTest {

    @Test
    void risingValuesCorrelatePerfectly() {
        assertEquals(1.0, LevelBalanceTest.spearman(new double[] {0.1, 0.2, 0.5, 0.9}), 1e-9);
    }

    @Test
    void fallingValuesCorrelateNegatively() {
        assertEquals(-1.0, LevelBalanceTest.spearman(new double[] {3, 2, 1, 0}), 1e-9);
    }

    @Test
    void oneSwappedPairLowersTheCorrelationOnlySlightly() {
        double correlation = LevelBalanceTest.spearman(
                new double[] {0, 1, 3, 2, 4, 5, 6, 7, 8, 9});
        assertEquals(1 - 6.0 * 2 / (10 * 99), correlation, 1e-9);
    }
}
