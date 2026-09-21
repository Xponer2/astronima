package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The charge actually travels, and it travels one way.
 *
 * <p>An animation is not usually something a test can hold — but this one is the tier's primary
 * diagnostic rather than decoration, and it is a pure function of position and time (rule 25: the
 * renderer paints what a model decides). So the two things a player relies on are checked here
 * rather than watched: <strong>it moves</strong>, and <strong>the wake says which way</strong>.
 */
class ChargePulseTest {

    /** Nothing may ever be brighter than a crest or darker than nothing. */
    @Test
    void everyPointIsSomewhereBetweenRestAndACrest() {
        for (long along = 0; along < 64; along++) {
            for (double t = 0; t < 2.0; t += 0.017) {
                double lit = ChargePulse.intensityAt(along, t);
                assertTrue(lit >= 0 && lit <= 1.0 + 1e-9,
                        "intensity " + lit + " at " + along + " px, " + t + " s");
            }
        }
    }

    /** There is exactly one crest every {@code SPACING} pixels, at any instant. */
    @Test
    void crestsAreEvenlySpacedAlongTheRun() {
        double t = 0.37;
        int crests = 0;
        for (long along = 0; along < ChargePulse.SPACING * 8; along++) {
            if (ChargePulse.behindCrest(along, t) < 1.0) {
                crests++;
            }
        }
        assertEquals(8, crests,
                "eight spacings should hold eight crests; a run that gathers them into one place"
                        + " reads as a flicker rather than as flow");
    }

    /**
     * <strong>It moves, and it moves forwards.</strong>
     *
     * <p>The one property the whole thing exists for. A pattern that shimmered in place would pass
     * every other test here and tell the player nothing about where their power is going.
     */
    @Test
    void theCrestAdvancesWithTime() {
        double previous = ChargePulse.crestAt(0);
        int wraps = 0;
        for (double t = 0.01; t < ChargePulse.periodSeconds() * 2; t += 0.01) {
            double now = ChargePulse.crestAt(t);
            if (now < previous) {
                wraps++;          // came round the spacing, which is the only way it may go back
            } else {
                assertTrue(now > previous - 1e-9,
                        "the crest went backwards at " + t + " s");
            }
            previous = now;
        }
        assertTrue(wraps >= 1, "the crest never came round at all - it is not moving");
    }

    /** And at the speed it says it does: one pixel per 1/14 of a second. */
    @Test
    void theCrestTravelsAtTheStatedSpeed() {
        double oneP1xel = 1.0 / ChargePulse.SPEED_PIXELS_PER_SECOND;
        // A point that is at a crest now is one pixel behind it a pixel-time later.
        assertEquals(0.0, ChargePulse.behindCrest(0, 0), 1e-9);
        assertEquals(1.0, ChargePulse.behindCrest(0, oneP1xel), 1e-6,
                "after one pixel-time the crest should have moved exactly one pixel on");
    }

    /**
     * <strong>The wake trails behind, which is what makes the direction visible.</strong>
     *
     * <p>The single easiest thing here to get backwards, and a symmetric glow would move and still
     * say nothing about which end the power came from.
     */
    @Test
    void theGlowFadesBehindTheCrestAndNotInFrontOfIt() {
        double t = 0;                       // a crest sits at 0
        // Charge travels toward increasing `along`, so the wake is at SMALLER coordinates: the
        // crest has already been there. Getting this round the wrong way still animates, and
        // still tells the player the current runs the other way.
        double atCrest = ChargePulse.intensityAt(0, t);
        double justBehind = ChargePulse.intensityAt(-1, t);
        double furtherBehind = ChargePulse.intensityAt(-2, t);

        assertEquals(1.0, atCrest, 1e-9);
        assertTrue(justBehind < atCrest, "the pixel behind the crest is not dimmer");
        assertTrue(furtherBehind < justBehind, "the wake is not fading with distance");
        assertTrue(ChargePulse.intensityAt(1, t) < 0.2,
                "the glow reaches forwards, so a still frame cannot say which way it is going");
    }

    /** The pattern repeats exactly, so it never drifts or stutters however long a world runs. */
    @Test
    void thePatternIsPeriodic() {
        double period = ChargePulse.periodSeconds();
        for (long along = 0; along < 12; along++) {
            assertEquals(ChargePulse.intensityAt(along, 0.13),
                    ChargePulse.intensityAt(along, 0.13 + period), 1e-9,
                    "one period apart the picture should be identical at " + along);
            assertEquals(ChargePulse.intensityAt(along, 0.13),
                    ChargePulse.intensityAt(along, 0.13 + period * 1000), 1e-6,
                    "after a thousand periods it has drifted - a long-running world would show a"
                            + " different animation from a fresh one");
        }
    }

    /** Negative positions and huge times behave, because both really occur. */
    @Test
    void itSurvivesNegativeCoordinatesAndALongUptime() {
        for (long along = -40; along < 0; along++) {
            double lit = ChargePulse.intensityAt(along, 12345.678);
            assertTrue(lit >= 0 && lit <= 1.0 + 1e-9, "intensity " + lit + " at " + along);
        }
    }
}
