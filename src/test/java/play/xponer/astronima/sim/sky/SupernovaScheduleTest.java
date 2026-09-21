package play.xponer.astronima.sim.sky;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.optics.SkyRotation;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupernovaScheduleTest {

    private static final long SEED = 20260815L;

    @Test
    void growthIsDeterministicForTheSameTimeAndSeed() {
        assertEquals(SupernovaSchedule.growthAt(123_456_789L, SEED), SupernovaSchedule.growthAt(123_456_789L, SEED));
    }

    @Test
    void differentSeedsProduceDifferentSchedules() {
        boolean anyDifference = false;
        for (long cycle = 0; cycle < 20; cycle++) {
            if (SupernovaSchedule.eventStartForCycle(cycle, SEED)
                    != SupernovaSchedule.eventStartForCycle(cycle, SEED + 1)) {
                anyDifference = true;
                break;
            }
        }
        assertTrue(anyDifference, "two different seeds must not produce an identical schedule");
    }

    @Test
    void growthIsZeroWellOutsideAnyWindow() {
        long start = SupernovaSchedule.eventStartForCycle(5, SEED);
        assertEquals(0.0, SupernovaSchedule.growthAt(start - SupernovaSchedule.PERIOD_TICKS / 2, SEED));
    }

    @Test
    void growthStartsAtZeroAtTheExactStart() {
        long start = SupernovaSchedule.eventStartForCycle(5, SEED);
        assertEquals(0.0, SupernovaSchedule.growthAt(start, SEED), 1.0e-9);
    }

    @Test
    void growthRampsLinearlyToOne() {
        long start = SupernovaSchedule.eventStartForCycle(5, SEED);
        double half = SupernovaSchedule.growthAt(start + SupernovaSchedule.RAMP_TICKS / 2, SEED);
        assertEquals(0.5, half, 0.05);
    }

    @Test
    void growthIsFullThroughoutTheHold() {
        long start = SupernovaSchedule.eventStartForCycle(5, SEED);
        long midHold = start + SupernovaSchedule.RAMP_TICKS + SupernovaSchedule.HOLD_TICKS / 2;
        assertEquals(1.0, SupernovaSchedule.growthAt(midHold, SEED), 1.0e-9);
    }

    @Test
    void growthDecaysBackToZero() {
        long start = SupernovaSchedule.eventStartForCycle(5, SEED);
        long justBeforeEnd = start + SupernovaSchedule.DURATION_TICKS - 1;
        long justAfterEnd = start + SupernovaSchedule.DURATION_TICKS;
        double late = SupernovaSchedule.growthAt(justBeforeEnd, SEED);
        assertTrue(late >= 0.0 && late < 0.01, "must have nearly finished declining by the last tick");
        assertEquals(0.0, SupernovaSchedule.growthAt(justAfterEnd, SEED), 1.0e-9);
    }

    @Test
    void growthIsAlwaysInUnitRange() {
        for (long t = 0; t < SupernovaSchedule.PERIOD_TICKS * 5; t += 40_009) {
            double growth = SupernovaSchedule.growthAt(t, SEED);
            assertTrue(growth >= 0.0 && growth <= 1.0, "growth " + growth + " out of [0,1] at tick " + t);
        }
    }

    @Test
    void noTwoSupernovasEverLandCloseEnoughToOverlap() {
        List<Long> starts = new ArrayList<>();
        for (long cycle = 0; cycle < 500; cycle++) {
            starts.add(SupernovaSchedule.eventStartForCycle(cycle, SEED));
        }
        for (int i = 1; i < starts.size(); i++) {
            long gap = starts.get(i) - starts.get(i - 1);
            assertTrue(gap >= SupernovaSchedule.DURATION_TICKS,
                    "supernovas at cycle " + (i - 1) + " and " + i + " are only " + gap + " ticks apart");
        }
    }

    @Test
    void aLongSpanProducesRoughlyTheExpectedNumberOfSupernovas() {
        long span = SupernovaSchedule.PERIOD_TICKS * 100;
        int count = 0;
        boolean wasActive = false;
        for (long t = 0; t < span; t += 7919) {
            boolean active = SupernovaSchedule.growthAt(t, SEED) > 0.0;
            if (active && !wasActive) {
                count++;
            }
            wasActive = active;
        }
        double expected = span / (double) SupernovaSchedule.PERIOD_TICKS;
        assertTrue(Math.abs(count - expected) < expected * 0.25,
                "expected roughly " + expected + " supernovas, counted " + count);
    }

    @Test
    void nextEventStartIsAlwaysStrictlyAfterTheGivenTick() {
        for (long t = 0; t < SupernovaSchedule.PERIOD_TICKS * 10; t += 511_213) {
            long next = SupernovaSchedule.nextEventStart(t, SEED);
            assertTrue(next > t, "next event start " + next + " must be strictly after " + t);
        }
    }

    @Test
    void cycleForEventStartRoundTripsWithEventStartForCycle() {
        for (long cycle = 0; cycle < 50; cycle++) {
            long start = SupernovaSchedule.eventStartForCycle(cycle, SEED);
            assertEquals(cycle, SupernovaSchedule.cycleForEventStart(start, SEED));
        }
    }

    @Test
    void cycleForEventStartGivesEveryForcedTriggerItsOwnDistinctPath() {
        long base = SupernovaSchedule.eventStartForCycle(9, SEED) + 12_345L;
        long a = SupernovaSchedule.cycleForEventStart(base, SEED);
        long b = SupernovaSchedule.cycleForEventStart(base + 200L, SEED);
        long c = SupernovaSchedule.cycleForEventStart(base + 400L, SEED);
        assertTrue(a != b && b != c && a != c,
                "forced triggers close together in the same period bucket must not collapse onto one path");
    }

    @Test
    void directionIsAlwaysUnitLength() {
        for (long cycle = 0; cycle < 30; cycle++) {
            SkyRotation.Vec3 v = SupernovaSchedule.direction(cycle, SEED);
            double lenSquared = v.x() * v.x() + v.y() * v.y() + v.z() * v.z();
            assertEquals(1.0, lenSquared, 1.0e-9);
        }
    }

    @Test
    void directionVariesFromOneCycleToTheNext() {
        SkyRotation.Vec3 a = SupernovaSchedule.direction(5, SEED);
        SkyRotation.Vec3 b = SupernovaSchedule.direction(6, SEED);
        assertTrue(SkyRotation.angleBetweenDegrees(a, b) > 1.0,
                "consecutive cycles must not place the supernova at the same point");
    }

    @Test
    void previewGrowthFollowsTheSameRampHoldDecayShapeCompressedInTime() {
        assertEquals(0.0, SupernovaSchedule.previewGrowthForElapsed(0), 1.0e-9);
        assertEquals(0.5, SupernovaSchedule.previewGrowthForElapsed(SupernovaSchedule.PREVIEW_RAMP_TICKS / 2), 0.05);
        assertEquals(1.0,
                SupernovaSchedule.previewGrowthForElapsed(
                        SupernovaSchedule.PREVIEW_RAMP_TICKS + SupernovaSchedule.PREVIEW_HOLD_TICKS / 2),
                1.0e-9);
        double late = SupernovaSchedule.previewGrowthForElapsed(SupernovaSchedule.PREVIEW_DURATION_TICKS - 1);
        assertTrue(late >= 0.0 && late < 0.05, "preview must have nearly finished declining by its own last tick");
    }
}
