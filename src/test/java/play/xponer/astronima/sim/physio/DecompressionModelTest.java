package play.xponer.astronima.sim.physio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecompressionModelTest {
    private static final double METABOLISM = 60.0;
    private static final double SEA_LEVEL_N2 = 79.0;

    /** Living at pressure saturates tissue toward ambient N2. */
    @Test
    void tissueSaturatesTowardAmbient() {
        double tissue = 0;
        for (int i = 0; i < 6000; i++) {
            tissue = DecompressionModel.step(tissue, SEA_LEVEL_N2, 1.0, METABOLISM);
        }
        assertEquals(SEA_LEVEL_N2, tissue, 1.0, "should approach ambient N2");
    }

    /** Saturated tissue + sudden drop to near-vacuum = severe bends. */
    @Test
    void rapidDecompressionFromSaturationIsSevere() {
        double tissue = SEA_LEVEL_N2;
        assertEquals(DecompressionModel.Severity.SEVERE,
                DecompressionModel.severity(tissue, 5.0));
    }

    /** Slow ascent (tissue off-gasses first) stays safe. */
    @Test
    void slowAscentIsSafe() {
        double tissue = SEA_LEVEL_N2;
        // Ten minutes breathing a low-N2 mix while still at moderate pressure.
        for (int i = 0; i < 600; i++) {
            tissue = DecompressionModel.step(tissue, 10.0, 1.0, METABOLISM);
        }
        assertEquals(DecompressionModel.Severity.SAFE,
                DecompressionModel.severity(tissue, 30.0),
                "off-gassed tissue tolerates the lower pressure");
    }

    /** Pre-breathing pure O2 (ambient N2 = 0) washes nitrogen out. */
    @Test
    void preBreathePureOxygenClearsNitrogen() {
        double tissue = SEA_LEVEL_N2;
        for (int i = 0; i < 900; i++) {
            tissue = DecompressionModel.step(tissue, 0.0, 1.0, METABOLISM);
        }
        assertTrue(tissue < 20.0, "15 min of pure O2 should wash out most N2, was " + tissue);
        assertEquals(DecompressionModel.Severity.SAFE, DecompressionModel.severity(tissue, 5.0),
                "after pre-breathe, EVA to vacuum is safe");
    }
}
