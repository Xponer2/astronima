package play.xponer.astronima.sim.sky;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OccultationScheduleTest {

    private static final long SEED = 20260811L;

    @Test
    void depthIsDeterministicForTheSameTimeAndSeed() {
        assertEquals(OccultationSchedule.depthAt(654_321L, SEED), OccultationSchedule.depthAt(654_321L, SEED));
    }

    @Test
    void differentSeedsProduceDifferentSchedules() {
        boolean anyDifference = false;
        for (long cycle = 0; cycle < 20; cycle++) {
            if (OccultationSchedule.transitStartForCycle(cycle, SEED)
                    != OccultationSchedule.transitStartForCycle(cycle, SEED + 1)) {
                anyDifference = true;
                break;
            }
        }
        assertTrue(anyDifference, "two different seeds must not produce an identical schedule");
    }

    @Test
    void depthIsZeroWellOutsideAnyTransitWindow() {
        long start = OccultationSchedule.transitStartForCycle(5, SEED);
        assertEquals(0.0, OccultationSchedule.depthAt(start - OccultationSchedule.PERIOD_TICKS / 2, SEED));
    }

    @Test
    void depthStartsAtZeroAtTheExactTransitStart() {
        long start = OccultationSchedule.transitStartForCycle(5, SEED);
        assertEquals(0.0, OccultationSchedule.depthAt(start, SEED), 1.0e-9);
    }

    @Test
    void depthReachesMaxDepthThroughTheHold() {
        long start = OccultationSchedule.transitStartForCycle(5, SEED);
        long midHold = start + OccultationSchedule.RAMP_TICKS + OccultationSchedule.HOLD_TICKS / 2;
        assertEquals(OccultationSchedule.MAX_DEPTH, OccultationSchedule.depthAt(midHold, SEED), 1.0e-9);
    }

    /** The design's own word is "partial" - this is never allowed to read as a total blackout. */
    @Test
    void depthNeverReachesFullDarkness() {
        for (long t = 0; t < OccultationSchedule.PERIOD_TICKS * 10; t += 37) {
            assertTrue(OccultationSchedule.depthAt(t, SEED) < 1.0, "depth must stay partial at tick " + t);
        }
    }

    @Test
    void depthDecaysBackToZero() {
        long start = OccultationSchedule.transitStartForCycle(5, SEED);
        long justAfterEnd = start + OccultationSchedule.DURATION_TICKS;
        assertEquals(0.0, OccultationSchedule.depthAt(justAfterEnd, SEED), 1.0e-9);
    }

    @Test
    void depthIsAlwaysInValidRange() {
        for (long t = 0; t < OccultationSchedule.PERIOD_TICKS * 10; t += 61) {
            double depth = OccultationSchedule.depthAt(t, SEED);
            assertTrue(depth >= 0.0 && depth <= OccultationSchedule.MAX_DEPTH,
                    "depth " + depth + " out of [0, MAX_DEPTH] at tick " + t);
        }
    }

    @Test
    void noTwoTransitsEverLandCloseEnoughToOverlap() {
        List<Long> starts = new ArrayList<>();
        for (long cycle = 0; cycle < 500; cycle++) {
            starts.add(OccultationSchedule.transitStartForCycle(cycle, SEED));
        }
        for (int i = 1; i < starts.size(); i++) {
            long gap = starts.get(i) - starts.get(i - 1);
            assertTrue(gap >= OccultationSchedule.DURATION_TICKS,
                    "transits at cycle " + (i - 1) + " and " + i + " are only " + gap + " ticks apart");
        }
    }

    @Test
    void aLongSpanProducesRoughlyTheExpectedNumberOfTransits() {
        long span = OccultationSchedule.PERIOD_TICKS * 200;
        int transitCount = 0;
        boolean wasActive = false;
        for (long t = 0; t < span; t += 13) {
            boolean active = OccultationSchedule.depthAt(t, SEED) > 0.0;
            if (active && !wasActive) {
                transitCount++;
            }
            wasActive = active;
        }
        double expected = span / (double) OccultationSchedule.PERIOD_TICKS;
        assertTrue(Math.abs(transitCount - expected) < expected * 0.2,
                "expected roughly " + expected + " transits, counted " + transitCount);
    }

    @Test
    void nextTransitStartIsAlwaysStrictlyAfterTheGivenTick() {
        for (long t = 0; t < OccultationSchedule.PERIOD_TICKS * 30; t += 401) {
            long next = OccultationSchedule.nextTransitStart(t, SEED);
            assertTrue(next > t, "next transit start " + next + " must be strictly after " + t);
        }
    }

    @Test
    void nextTransitStartFindsTheRealNextTransit() {
        long start = OccultationSchedule.transitStartForCycle(10, SEED);
        assertEquals(start, OccultationSchedule.nextTransitStart(start - 1, SEED));
    }
}
