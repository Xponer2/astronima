package play.xponer.astronima.sim.sky;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlareScheduleTest {

    private static final long SEED = 20260810L;

    @Test
    void intensityIsDeterministicForTheSameTimeAndSeed() {
        assertEquals(FlareSchedule.intensityAt(123_456L, SEED), FlareSchedule.intensityAt(123_456L, SEED));
    }

    @Test
    void differentSeedsProduceDifferentSchedules() {
        boolean anyDifference = false;
        for (long cycle = 0; cycle < 20; cycle++) {
            if (FlareSchedule.flareStartForCycle(cycle, SEED)
                    != FlareSchedule.flareStartForCycle(cycle, SEED + 1)) {
                anyDifference = true;
                break;
            }
        }
        assertTrue(anyDifference, "two different seeds must not produce an identical schedule");
    }

    @Test
    void intensityIsZeroWellOutsideAnyFlareWindow() {
        long start = FlareSchedule.flareStartForCycle(5, SEED);
        assertEquals(0.0, FlareSchedule.intensityAt(start - FlareSchedule.PERIOD_TICKS / 2, SEED));
    }

    @Test
    void intensityStartsAtZeroAtTheExactFlareStart() {
        long start = FlareSchedule.flareStartForCycle(5, SEED);
        assertEquals(0.0, FlareSchedule.intensityAt(start, SEED), 1.0e-9);
    }

    @Test
    void intensityRampsLinearlyToOne() {
        long start = FlareSchedule.flareStartForCycle(5, SEED);
        double half = FlareSchedule.intensityAt(start + FlareSchedule.RAMP_TICKS / 2, SEED);
        assertEquals(0.5, half, 0.05);
    }

    @Test
    void intensityIsFullThroughoutTheHold() {
        long start = FlareSchedule.flareStartForCycle(5, SEED);
        long midHold = start + FlareSchedule.RAMP_TICKS + FlareSchedule.HOLD_TICKS / 2;
        assertEquals(1.0, FlareSchedule.intensityAt(midHold, SEED), 1.0e-9);
    }

    @Test
    void intensityDecaysBackToZero() {
        long start = FlareSchedule.flareStartForCycle(5, SEED);
        long justBeforeEnd = start + FlareSchedule.DURATION_TICKS - 1;
        long justAfterEnd = start + FlareSchedule.DURATION_TICKS;
        double late = FlareSchedule.intensityAt(justBeforeEnd, SEED);
        assertTrue(late >= 0.0 && late < 0.05, "must have nearly finished decaying by the last tick");
        assertEquals(0.0, FlareSchedule.intensityAt(justAfterEnd, SEED), 1.0e-9);
    }

    @Test
    void intensityIsAlwaysInUnitRange() {
        for (long t = 0; t < FlareSchedule.PERIOD_TICKS * 10; t += 97) {
            double intensity = FlareSchedule.intensityAt(t, SEED);
            assertTrue(intensity >= 0.0 && intensity <= 1.0,
                    "intensity " + intensity + " out of [0,1] at tick " + t);
        }
    }

    /**
     * The actual property the design doc's own "periodic and learnable, never two flares back to
     * back" language means numerically: held directly against real start times across many
     * cycles, not inferred from the jitter bound by inspection alone.
     */
    @Test
    void noTwoFlaresEverLandCloseEnoughToOverlap() {
        List<Long> starts = new ArrayList<>();
        for (long cycle = 0; cycle < 500; cycle++) {
            starts.add(FlareSchedule.flareStartForCycle(cycle, SEED));
        }
        for (int i = 1; i < starts.size(); i++) {
            long gap = starts.get(i) - starts.get(i - 1);
            assertTrue(gap >= FlareSchedule.DURATION_TICKS,
                    "flares at cycle " + (i - 1) + " and " + i + " are only " + gap + " ticks apart");
        }
    }

    /** Periodic, not degenerate: a long span should produce roughly one flare per PERIOD_TICKS,
     * not zero (a scheduling bug that silently never fires) and not far more than expected (a
     * bug that fires every cycle boundary regardless of jitter). */
    @Test
    void aLongSpanProducesRoughlyTheExpectedNumberOfFlares() {
        long span = FlareSchedule.PERIOD_TICKS * 200;
        int flareCount = 0;
        boolean wasActive = false;
        for (long t = 0; t < span; t += 20) {
            boolean active = FlareSchedule.intensityAt(t, SEED) > 0.0;
            if (active && !wasActive) {
                flareCount++;
            }
            wasActive = active;
        }
        double expected = span / (double) FlareSchedule.PERIOD_TICKS;
        assertTrue(Math.abs(flareCount - expected) < expected * 0.2,
                "expected roughly " + expected + " flares, counted " + flareCount);
    }

    @Test
    void nextFlareStartIsAlwaysStrictlyAfterTheGivenTick() {
        for (long t = 0; t < FlareSchedule.PERIOD_TICKS * 30; t += 613) {
            long next = FlareSchedule.nextFlareStart(t, SEED);
            assertTrue(next > t, "next flare start " + next + " must be strictly after " + t);
        }
    }

    @Test
    void nextFlareStartFindsTheRealNextFlare() {
        long start = FlareSchedule.flareStartForCycle(10, SEED);
        // Asked one tick before a real flare's own start: that flare itself is the answer.
        assertEquals(start, FlareSchedule.nextFlareStart(start - 1, SEED));
    }
}
