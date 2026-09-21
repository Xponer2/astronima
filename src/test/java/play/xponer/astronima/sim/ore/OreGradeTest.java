package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreGradeTest {
    @Test
    void gradeAndFinenessSurviveTheRoundTrip() {
        int packed = OreGrade.pack(OreGrade.METAL_RICH, 0.62);
        assertEquals(OreGrade.METAL_RICH, OreGrade.gradeOf(packed));
        assertEquals(0.62, OreGrade.finenessOf(packed), 0.005);
    }

    /**
     * The whole reason fineness is stored as whole percent: two batches ground at the
     * same setting must produce identical components, or they will not stack and the
     * player ends up with an inventory of one-item piles.
     */
    @Test
    void identicalGrindsPackIdentically() {
        assertEquals(OreGrade.pack(OreGrade.CHONDRITE, 0.5),
                OreGrade.pack(OreGrade.CHONDRITE, 0.5004),
                "imperceptibly different settings must not split a stack");
    }

    @Test
    void gradesDoNotCollideWithFineness() {
        for (OreGrade grade : OreGrade.values()) {
            for (double fineness : new double[] {0, 0.25, 0.5, 1.0}) {
                int packed = OreGrade.pack(grade, fineness);
                assertEquals(grade, OreGrade.gradeOf(packed));
                assertEquals(fineness, OreGrade.finenessOf(packed), 0.005);
            }
        }
    }

    @Test
    void outOfRangeSettingsClamp() {
        assertEquals(1.0, OreGrade.finenessOf(OreGrade.pack(OreGrade.CHONDRITE, 9.0)), 1e-9);
        assertEquals(0.0, OreGrade.finenessOf(OreGrade.pack(OreGrade.CHONDRITE, -3.0)), 1e-9);
    }

    /** A corrupt or hand-edited component must not crash the game. */
    @Test
    void aNonsenseComponentDegradesGracefully() {
        assertEquals(OreGrade.CHONDRITE, OreGrade.gradeOf(0xFFFF));
        assertTrue(OreGrade.finenessOf(0xFFFF) <= 1.0);
    }

    @Test
    void eachGradeYieldsItsOwnAssemblage() {
        assertTrue(OreGrade.METAL_RICH.body().containedMetalGrams()
                        > OreGrade.CHONDRITE.body().containedMetalGrams() * 2,
                "a rich seam has to be worth prospecting for");
        assertEquals(OreGrade.GRAMS_PER_BLOCK, OreGrade.CHONDRITE.body().totalMass(), 1e-6);
    }
}
