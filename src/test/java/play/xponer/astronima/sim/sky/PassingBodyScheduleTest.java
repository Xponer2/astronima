package play.xponer.astronima.sim.sky;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.optics.SkyRotation;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassingBodyScheduleTest {

    private static final long SEED = 20260813L;

    @Test
    void eventStartIsDeterministicForTheSameCycleAndSeed() {
        assertEquals(PassingBodySchedule.eventStartForCycle(4, SEED), PassingBodySchedule.eventStartForCycle(4, SEED));
    }

    @Test
    void differentSeedsProduceDifferentSchedules() {
        boolean anyDifference = false;
        for (long cycle = 0; cycle < 20; cycle++) {
            if (PassingBodySchedule.eventStartForCycle(cycle, SEED)
                    != PassingBodySchedule.eventStartForCycle(cycle, SEED + 1)) {
                anyDifference = true;
                break;
            }
        }
        assertTrue(anyDifference, "two different seeds must not produce an identical schedule");
    }

    @Test
    void noEventIsActiveWellOutsideAnyWindow() {
        long start = PassingBodySchedule.eventStartForCycle(6, SEED);
        assertEquals(-1L, PassingBodySchedule.activeEventStart(start - PassingBodySchedule.PERIOD_TICKS / 2, SEED));
    }

    @Test
    void activeEventStartFindsTheRealEventThroughoutItsDuration() {
        long start = PassingBodySchedule.eventStartForCycle(6, SEED);
        assertEquals(start, PassingBodySchedule.activeEventStart(start, SEED));
        assertEquals(start, PassingBodySchedule.activeEventStart(start + PassingBodySchedule.DURATION_TICKS - 1, SEED));
        assertEquals(-1L, PassingBodySchedule.activeEventStart(start + PassingBodySchedule.DURATION_TICKS, SEED));
    }

    @Test
    void noTwoEventsEverOverlap() {
        List<Long> starts = new ArrayList<>();
        for (long cycle = 0; cycle < 500; cycle++) {
            starts.add(PassingBodySchedule.eventStartForCycle(cycle, SEED));
        }
        for (int i = 1; i < starts.size(); i++) {
            long gap = starts.get(i) - starts.get(i - 1);
            assertTrue(gap >= PassingBodySchedule.DURATION_TICKS,
                    "events at cycle " + (i - 1) + " and " + i + " are only " + gap + " ticks apart");
        }
    }

    @Test
    void aLongSpanProducesRoughlyTheExpectedNumberOfEvents() {
        long span = PassingBodySchedule.PERIOD_TICKS * 200;
        int eventCount = 0;
        long lastStart = Long.MIN_VALUE;
        for (long t = 0; t < span; t += 17) {
            long active = PassingBodySchedule.activeEventStart(t, SEED);
            if (active >= 0 && active != lastStart) {
                eventCount++;
                lastStart = active;
            }
        }
        double expected = span / (double) PassingBodySchedule.PERIOD_TICKS;
        assertTrue(Math.abs(eventCount - expected) < expected * 0.25,
                "expected roughly " + expected + " events, counted " + eventCount);
    }

    @Test
    void nextEventStartIsAlwaysStrictlyAfterTheGivenTick() {
        for (long t = 0; t < PassingBodySchedule.PERIOD_TICKS * 30; t += 719) {
            long next = PassingBodySchedule.nextEventStart(t, SEED);
            assertTrue(next > t, "next event start " + next + " must be strictly after " + t);
        }
    }

    @Test
    void cycleForEventStartRoundTripsWithEventStartForCycle() {
        for (long cycle = 0; cycle < 50; cycle++) {
            long start = PassingBodySchedule.eventStartForCycle(cycle, SEED);
            assertEquals(cycle, PassingBodySchedule.cycleForEventStart(start, SEED));
        }
    }

    @Test
    void cycleForEventStartGivesEveryForcedTriggerItsOwnDistinctPath() {
        // The actual bug behind "спавнился всегда на одном и том-же месте" (always spawned in the
        // same place): a debug-forced trigger's own tick almost never matches a real cycle's own
        // start, and the old fallback (floorDiv(eventStart, PERIOD_TICKS)) bucketed every trigger
        // fired within the same ~50000-tick window onto one identical cycle number. Several forced
        // starts close together (a realistic run of repeated "/astronima sky passing now" calls in
        // one session) must now resolve to distinct cycle numbers, and therefore distinct paths.
        long base = PassingBodySchedule.eventStartForCycle(9, SEED) + 12_345L;
        long a = PassingBodySchedule.cycleForEventStart(base, SEED);
        long b = PassingBodySchedule.cycleForEventStart(base + 200L, SEED);
        long c = PassingBodySchedule.cycleForEventStart(base + 400L, SEED);
        assertTrue(a != b && b != c && a != c,
                "forced triggers close together in the same period bucket must not collapse onto one path");
    }

    @Test
    void startAndEndDirectionsAreUnitLength() {
        for (long cycle = 0; cycle < 30; cycle++) {
            assertUnitLength(PassingBodySchedule.startDirection(cycle, SEED));
            assertUnitLength(PassingBodySchedule.endDirection(cycle, SEED));
        }
    }

    @Test
    void startAndEndDirectionsAreNeverCloserThanTheGuaranteedMinimumSweep() {
        // The actual bug this schedule was rebuilt to fix: two independent random points could
        // land close together by chance, which read as "not moving" regardless of how short
        // DURATION_TICKS was made. endDirection() now guarantees a real MIN_SWEEP_DEGREES azimuth
        // step every single pass - checked across many cycles, not just one, since a single lucky
        // cycle would not have caught the original bug either.
        //
        // The true angle between start and end (what SkyRotation.angleBetweenDegrees actually
        // measures) can read a little below the raw azimuth step once elevation is nonzero: two
        // points at the same elevation e, MIN_SWEEP_DEGREES apart in azimuth, are
        // acos(sin^2 e + cos^2 e * cos(MIN_SWEEP_DEGREES)) apart on the sphere, which is <=
        // MIN_SWEEP_DEGREES itself. Computed here from the real constants rather than a guessed
        // magic number, so this test keeps holding if either constant is ever tuned again.
        double worstCaseElevation = Math.toRadians(PassingBodySchedule.MAX_ELEVATION_DEGREES);
        double worstCaseCos = Math.pow(Math.sin(worstCaseElevation), 2)
                + Math.pow(Math.cos(worstCaseElevation), 2)
                        * Math.cos(Math.toRadians(PassingBodySchedule.MIN_SWEEP_DEGREES));
        double guaranteedMinimumDegrees = Math.toDegrees(Math.acos(worstCaseCos));

        for (long cycle = 0; cycle < 200; cycle++) {
            SkyRotation.Vec3 start = PassingBodySchedule.startDirection(cycle, SEED);
            SkyRotation.Vec3 end = PassingBodySchedule.endDirection(cycle, SEED);
            double angle = SkyRotation.angleBetweenDegrees(start, end);
            assertTrue(angle >= guaranteedMinimumDegrees - 1.0e-6,
                    "cycle " + cycle + " swept only " + angle + " degrees, below the guaranteed minimum "
                            + guaranteedMinimumDegrees);
            assertTrue(angle <= PassingBodySchedule.MAX_SWEEP_DEGREES + 1.0e-6,
                    "cycle " + cycle + " swept " + angle + " degrees, above the guaranteed maximum");
        }
    }

    @Test
    void directionsVaryFromOneCycleToTheNext() {
        SkyRotation.Vec3 a = PassingBodySchedule.startDirection(5, SEED);
        SkyRotation.Vec3 b = PassingBodySchedule.startDirection(6, SEED);
        assertTrue(SkyRotation.angleBetweenDegrees(a, b) > 1.0,
                "consecutive cycles must not retrace the exact same path");
    }

    private static void assertUnitLength(SkyRotation.Vec3 v) {
        double lenSquared = v.x() * v.x() + v.y() * v.y() + v.z() * v.z();
        assertEquals(1.0, lenSquared, 1.0e-9);
    }
}
