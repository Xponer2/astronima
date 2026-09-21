package play.xponer.astronima.sim.sky;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.optics.SkyRotation;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CometScheduleTest {

    private static final long SEED = 20260814L;

    @Test
    void growthIsDeterministicForTheSameTimeAndSeed() {
        assertEquals(CometSchedule.growthAt(123_456_789L, SEED), CometSchedule.growthAt(123_456_789L, SEED));
    }

    @Test
    void differentSeedsProduceDifferentSchedules() {
        boolean anyDifference = false;
        for (long cycle = 0; cycle < 20; cycle++) {
            if (CometSchedule.eventStartForCycle(cycle, SEED) != CometSchedule.eventStartForCycle(cycle, SEED + 1)) {
                anyDifference = true;
                break;
            }
        }
        assertTrue(anyDifference, "two different seeds must not produce an identical schedule");
    }

    @Test
    void growthIsZeroWellOutsideAnyApparitionWindow() {
        long start = CometSchedule.eventStartForCycle(5, SEED);
        assertEquals(0.0, CometSchedule.growthAt(start - CometSchedule.PERIOD_TICKS / 2, SEED));
    }

    @Test
    void growthStartsAtZeroAtTheExactApparitionStart() {
        long start = CometSchedule.eventStartForCycle(5, SEED);
        assertEquals(0.0, CometSchedule.growthAt(start, SEED), 1.0e-9);
    }

    @Test
    void growthRampsLinearlyToOne() {
        long start = CometSchedule.eventStartForCycle(5, SEED);
        double half = CometSchedule.growthAt(start + CometSchedule.RAMP_TICKS / 2, SEED);
        assertEquals(0.5, half, 0.05);
    }

    @Test
    void growthIsFullThroughoutTheHold() {
        long start = CometSchedule.eventStartForCycle(5, SEED);
        long midHold = start + CometSchedule.RAMP_TICKS + CometSchedule.HOLD_TICKS / 2;
        assertEquals(1.0, CometSchedule.growthAt(midHold, SEED), 1.0e-9);
    }

    @Test
    void growthDecaysBackToZero() {
        long start = CometSchedule.eventStartForCycle(5, SEED);
        long justBeforeEnd = start + CometSchedule.DURATION_TICKS - 1;
        long justAfterEnd = start + CometSchedule.DURATION_TICKS;
        double late = CometSchedule.growthAt(justBeforeEnd, SEED);
        assertTrue(late >= 0.0 && late < 0.01, "must have nearly finished fading by the last tick");
        assertEquals(0.0, CometSchedule.growthAt(justAfterEnd, SEED), 1.0e-9);
    }

    @Test
    void growthIsAlwaysInUnitRange() {
        for (long t = 0; t < CometSchedule.PERIOD_TICKS * 5; t += 4001) {
            double growth = CometSchedule.growthAt(t, SEED);
            assertTrue(growth >= 0.0 && growth <= 1.0, "growth " + growth + " out of [0,1] at tick " + t);
        }
    }

    @Test
    void noTwoApparitionsEverLandCloseEnoughToOverlap() {
        List<Long> starts = new ArrayList<>();
        for (long cycle = 0; cycle < 500; cycle++) {
            starts.add(CometSchedule.eventStartForCycle(cycle, SEED));
        }
        for (int i = 1; i < starts.size(); i++) {
            long gap = starts.get(i) - starts.get(i - 1);
            assertTrue(gap >= CometSchedule.DURATION_TICKS,
                    "comets at cycle " + (i - 1) + " and " + i + " are only " + gap + " ticks apart");
        }
    }

    @Test
    void aLongSpanProducesRoughlyTheExpectedNumberOfApparitions() {
        long span = CometSchedule.PERIOD_TICKS * 100;
        int count = 0;
        boolean wasActive = false;
        for (long t = 0; t < span; t += 971) {
            boolean active = CometSchedule.growthAt(t, SEED) > 0.0;
            if (active && !wasActive) {
                count++;
            }
            wasActive = active;
        }
        double expected = span / (double) CometSchedule.PERIOD_TICKS;
        assertTrue(Math.abs(count - expected) < expected * 0.25,
                "expected roughly " + expected + " apparitions, counted " + count);
    }

    @Test
    void nextEventStartIsAlwaysStrictlyAfterTheGivenTick() {
        for (long t = 0; t < CometSchedule.PERIOD_TICKS * 10; t += 60_037) {
            long next = CometSchedule.nextEventStart(t, SEED);
            assertTrue(next > t, "next event start " + next + " must be strictly after " + t);
        }
    }

    @Test
    void cycleForEventStartRoundTripsWithEventStartForCycle() {
        for (long cycle = 0; cycle < 50; cycle++) {
            long start = CometSchedule.eventStartForCycle(cycle, SEED);
            assertEquals(cycle, CometSchedule.cycleForEventStart(start, SEED));
        }
    }

    @Test
    void cycleForEventStartGivesEveryForcedTriggerItsOwnDistinctPath() {
        // Mirrors PassingBodyScheduleTest's own regression test for the identical bug shape: a
        // debug-forced trigger's own tick almost never matches a real cycle, so several forced
        // starts close together in the same period bucket must not collapse onto one identical
        // cycle number.
        long base = CometSchedule.eventStartForCycle(9, SEED) + 12_345L;
        long a = CometSchedule.cycleForEventStart(base, SEED);
        long b = CometSchedule.cycleForEventStart(base + 200L, SEED);
        long c = CometSchedule.cycleForEventStart(base + 400L, SEED);
        assertTrue(a != b && b != c && a != c,
                "forced triggers close together in the same period bucket must not collapse onto one path");
    }

    @Test
    void everyPointAlongTheTravelPathIsUnitLength() {
        for (long cycle = 0; cycle < 30; cycle++) {
            assertUnitLength(CometSchedule.startDirection(cycle, SEED));
            assertUnitLength(CometSchedule.endDirection(cycle, SEED));
            for (double progress = 0.0; progress <= 1.0; progress += 0.1) {
                assertUnitLength(CometSchedule.directionAtProgress(cycle, SEED, progress));
            }
        }
    }

    @Test
    void directionVariesFromOneCycleToTheNext() {
        SkyRotation.Vec3 a = CometSchedule.startDirection(5, SEED);
        SkyRotation.Vec3 b = CometSchedule.startDirection(6, SEED);
        assertTrue(SkyRotation.angleBetweenDegrees(a, b) > 1.0,
                "consecutive cycles must not place the comet at the same point");
    }

    /**
     * The actual bug this travel path was added to fix: the first cut of this event left the comet
     * at one fixed point for its whole apparition, reported back as "комета постоянно на месте
     * стоит не двигается" (the comet just stands there and doesn't move). Every apparition must
     * now cross a real, substantial arc — checked across many cycles, since a single lucky one
     * would not have caught a bad construction either.
     */
    @Test
    void everyApparitionTravelsAGuaranteedRealDistance() {
        for (long cycle = 0; cycle < 200; cycle++) {
            SkyRotation.Vec3 start = CometSchedule.startDirection(cycle, SEED);
            SkyRotation.Vec3 end = CometSchedule.endDirection(cycle, SEED);
            double travelled = SkyRotation.angleBetweenDegrees(start, end);
            assertTrue(travelled >= CometSchedule.MIN_TRAVEL_DEGREES - 1.0e-6,
                    "cycle " + cycle + " travelled only " + travelled + " degrees");
            assertTrue(travelled <= CometSchedule.MAX_TRAVEL_DEGREES + 1.0e-6,
                    "cycle " + cycle + " travelled " + travelled + " degrees, past the guaranteed maximum");
        }
    }

    @Test
    void theCometIsActuallyMovingAtEveryPointOfItsApparition() {
        // Not just "the endpoints differ" - a player watching at any moment must see motion, so no
        // stretch of the path may be stationary.
        for (long cycle = 0; cycle < 20; cycle++) {
            for (double progress = 0.0; progress < 1.0; progress += 0.05) {
                SkyRotation.Vec3 here = CometSchedule.directionAtProgress(cycle, SEED, progress);
                SkyRotation.Vec3 later = CometSchedule.directionAtProgress(cycle, SEED, progress + 0.05);
                assertTrue(SkyRotation.angleBetweenDegrees(here, later) > 0.1,
                        "cycle " + cycle + " is stationary around progress " + progress);
            }
        }
    }

    @Test
    void progressEndpointsMatchTheStartAndEndDirections() {
        SkyRotation.Vec3 start = CometSchedule.startDirection(7, SEED);
        SkyRotation.Vec3 end = CometSchedule.endDirection(7, SEED);
        assertEquals(0.0, SkyRotation.angleBetweenDegrees(start,
                CometSchedule.directionAtProgress(7, SEED, 0.0)), 1.0e-6);
        assertEquals(0.0, SkyRotation.angleBetweenDegrees(end,
                CometSchedule.directionAtProgress(7, SEED, 1.0)), 1.0e-6);
    }

    private static void assertUnitLength(SkyRotation.Vec3 v) {
        double lenSquared = v.x() * v.x() + v.y() * v.y() + v.z() * v.z();
        assertEquals(1.0, lenSquared, 1.0e-9);
    }

    @Test
    void previewGrowthFollowsTheSameRampHoldDecayShapeCompressedInTime() {
        assertEquals(0.0, CometSchedule.previewGrowthForElapsed(0), 1.0e-9);
        assertEquals(0.5, CometSchedule.previewGrowthForElapsed(CometSchedule.PREVIEW_RAMP_TICKS / 2), 0.05);
        assertEquals(1.0,
                CometSchedule.previewGrowthForElapsed(
                        CometSchedule.PREVIEW_RAMP_TICKS + CometSchedule.PREVIEW_HOLD_TICKS / 2),
                1.0e-9);
        double late = CometSchedule.previewGrowthForElapsed(CometSchedule.PREVIEW_DURATION_TICKS - 1);
        assertTrue(late >= 0.0 && late < 0.05, "preview must have nearly finished fading by its own last tick");
    }
}
