package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoldGrowthTest {
    @Test
    void spreadIsGatedOnMaturity() {
        assertFalse(MoldGrowth.canSpread(0));
        assertFalse(MoldGrowth.canSpread(1));
        assertFalse(MoldGrowth.canSpread(2));
        assertTrue(MoldGrowth.canSpread(3));
    }

    @Test
    void growthAdvancesOneStageAtATimeAndClampsAtMature() {
        assertEquals(1, MoldGrowth.grown(0));
        assertEquals(2, MoldGrowth.grown(1));
        assertEquals(3, MoldGrowth.grown(2));
        assertEquals(3, MoldGrowth.grown(3), "already mature - a growth hit is not a skipped stage");
    }

    @Test
    void dieBackRetreatsOneStageAndSignalsRemovalBelowZero() {
        assertEquals(2, MoldGrowth.diedBack(3));
        assertEquals(1, MoldGrowth.diedBack(2));
        assertEquals(0, MoldGrowth.diedBack(1));
        assertTrue(MoldGrowth.diedBack(0) < 0, "a stage-0 colony dying back has nothing left");
    }

    @Test
    void growthAndDieBackAreInversesOnTheClosedInterval() {
        for (int age = 0; age < MoldGrowth.MAX_AGE; age++) {
            assertEquals(age, MoldGrowth.diedBack(MoldGrowth.grown(age)),
                    "growing then dying back one stage should return to where it started");
        }
    }
}
