package play.xponer.astronima.sim.sky;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImpactScheduleTest {

    private static final long SEED = 20260812L;

    @Test
    void impactTickIsDeterministicForTheSameCycleAndSeed() {
        assertEquals(ImpactSchedule.impactTickForCycle(7, SEED), ImpactSchedule.impactTickForCycle(7, SEED));
    }

    @Test
    void differentSeedsProduceDifferentSchedules() {
        boolean anyDifference = false;
        for (long cycle = 0; cycle < 20; cycle++) {
            if (ImpactSchedule.impactTickForCycle(cycle, SEED) != ImpactSchedule.impactTickForCycle(cycle, SEED + 1)) {
                anyDifference = true;
                break;
            }
        }
        assertTrue(anyDifference, "two different seeds must not produce an identical schedule");
    }

    @Test
    void firesAtExactlyTheImpactTickAndNowhereElse() {
        long tick = ImpactSchedule.impactTickForCycle(10, SEED);
        assertTrue(ImpactSchedule.firesAt(tick, SEED));
        assertFalse(ImpactSchedule.firesAt(tick - 1, SEED));
        assertFalse(ImpactSchedule.firesAt(tick + 1, SEED));
    }

    /** The design's own point: this is a one-tick pulse, not a held state like a flare's ramp -
     * a real impact does not linger. */
    @Test
    void neverFiresForMoreThanOneTickInARow() {
        int consecutiveFires = 0;
        for (long t = 0; t < ImpactSchedule.PERIOD_TICKS * 20; t++) {
            if (ImpactSchedule.firesAt(t, SEED)) {
                consecutiveFires++;
                assertTrue(consecutiveFires <= 1, "an impact fired on two consecutive ticks at " + t);
            } else {
                consecutiveFires = 0;
            }
        }
    }

    @Test
    void aLongSpanProducesRoughlyTheExpectedNumberOfImpacts() {
        long span = ImpactSchedule.PERIOD_TICKS * 300;
        int impactCount = 0;
        for (long t = 0; t < span; t++) {
            if (ImpactSchedule.firesAt(t, SEED)) {
                impactCount++;
            }
        }
        double expected = span / (double) ImpactSchedule.PERIOD_TICKS;
        assertTrue(Math.abs(impactCount - expected) < expected * 0.25,
                "expected roughly " + expected + " impacts, counted " + impactCount);
    }

    @Test
    void noTwoImpactsEverLandOnTheSameTick() {
        List<Long> ticks = new ArrayList<>();
        for (long cycle = 0; cycle < 500; cycle++) {
            ticks.add(ImpactSchedule.impactTickForCycle(cycle, SEED));
        }
        for (int i = 1; i < ticks.size(); i++) {
            assertTrue(ticks.get(i) > ticks.get(i - 1),
                    "impact ticks at cycle " + (i - 1) + " and " + i + " are not strictly increasing");
        }
    }

    @Test
    void nextImpactTickIsAlwaysStrictlyAfterTheGivenTick() {
        for (long t = 0; t < ImpactSchedule.PERIOD_TICKS * 30; t += 271) {
            long next = ImpactSchedule.nextImpactTick(t, SEED);
            assertTrue(next > t, "next impact tick " + next + " must be strictly after " + t);
        }
    }

    @Test
    void nextImpactTickFindsTheRealNextImpact() {
        long tick = ImpactSchedule.impactTickForCycle(10, SEED);
        assertEquals(tick, ImpactSchedule.nextImpactTick(tick - 1, SEED));
    }
}
