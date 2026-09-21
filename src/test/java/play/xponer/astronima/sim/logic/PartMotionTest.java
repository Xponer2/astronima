package play.xponer.astronima.sim.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The parts move, and they come all the way back.
 *
 * <p>Rule 23: a control has to read as operable, and motion is most of how it does. A switch that
 * changed between frames told the player it had registered the click and nothing else — the whole
 * difference between operating something and wondering whether you touched it.
 *
 * <p>Rule 25 says a renderer may paint but must not decide, and that applies to an animation as
 * much as to a legality check. These are the properties somebody would otherwise have to sit and
 * watch for.
 */
class PartMotionTest {

    /** It starts at rest and it finishes at the stop. Both ends exactly. */
    @Test
    void travelBeginsAtRestAndArrivesFully() {
        assertEquals(0, PartMotion.travel(0, true, 0.1), 1e-9,
                "a part must not jump the moment it is touched");
        assertEquals(1, PartMotion.travel(0.1, true, 0.1), 1e-9, "and it has to arrive");
        assertEquals(1, PartMotion.travel(99, true, 0.1), 1e-9, "and stay arrived");

        assertEquals(1, PartMotion.travel(0, false, 0.1), 1e-9, "releasing starts from down");
        assertEquals(0, PartMotion.travel(0.1, false, 0.1), 1e-9, "and returns to rest");
        assertEquals(0, PartMotion.travel(99, false, 0.1), 1e-9);
    }

    /** Never anywhere it could not physically be. */
    @Test
    void itNeverLeavesItsOwnTravel() {
        for (double t = -1; t < 2; t += 0.01) {
            for (boolean engaged : new boolean[] {true, false}) {
                double at = PartMotion.travel(t, engaged, 0.12);
                assertTrue(at >= 0 && at <= 1, "travel " + at + " at " + t);
            }
        }
    }

    /** And it only ever goes one way while it is going. */
    @Test
    void itDoesNotWander() {
        double previous = -1;
        for (double t = 0; t <= 0.12; t += 0.004) {
            double at = PartMotion.travel(t, true, 0.12);
            assertTrue(at >= previous - 1e-9, "the plunger went back up at " + t);
            previous = at;
        }
    }

    /**
     * <strong>It eases out of rest and settles into its stop.</strong>
     *
     * <p>Linear travel is the single most recognisable sign of an animation nobody looked at. A
     * smoothstep has zero slope at both ends, so the part accelerates away and decelerates in
     * rather than starting and stopping dead.
     */
    @Test
    void itEasesRatherThanRunningAtOneSpeed() {
        double seconds = 0.1;
        double atStart = PartMotion.travel(seconds * 0.05, true, seconds);
        double atMiddle = PartMotion.travel(seconds * 0.5, true, seconds)
                - PartMotion.travel(seconds * 0.45, true, seconds);
        double nearEnd = 1 - PartMotion.travel(seconds * 0.95, true, seconds);

        assertTrue(atStart < 0.05 * 0.5,
                "it left rest at full speed - that is a linear ramp wearing an ease's name");
        assertTrue(nearEnd < 0.05 * 0.5, "it slammed into its stop");
        assertTrue(atMiddle > 0.05, "and it has to actually move in the middle");
        assertEquals(0.5, PartMotion.travel(seconds * 0.5, true, seconds), 1e-9,
                "half way through the travel should be half way along it");
    }

    /**
     * A button goes down faster than it comes back, because a spring is weaker than a finger.
     *
     * <p>That asymmetry is most of what makes a press read as a press rather than as a flicker.
     */
    @Test
    void aButtonSnapsDownAndSpringsBackMoreSlowly() {
        assertTrue(PartMotion.PRESS_SECONDS < PartMotion.RELEASE_SECONDS);

        double downAfterAMoment = PartMotion.plunger(PartMotion.PRESS_SECONDS, true);
        double upAfterTheSame = PartMotion.plunger(PartMotion.PRESS_SECONDS, false);
        assertEquals(1, downAfterAMoment, 1e-9, "it should be bottomed out by now");
        assertTrue(upAfterTheSame > 0,
                "and in the same time it should not yet be all the way back up");
    }

    /** A lever takes the same time whichever way it is thrown, because it is one lever. */
    @Test
    void aSwitchThrowsSymmetrically() {
        assertEquals(PartMotion.lever(PartMotion.THROW_SECONDS * 0.3, true),
                1 - PartMotion.lever(PartMotion.THROW_SECONDS * 0.3, false), 1e-9);
    }

    /** Nothing takes no time, because a zero duration really can be passed in. */
    @Test
    void aZeroTravelIsAlreadyThere() {
        assertEquals(1, PartMotion.travel(0, true, 0), 1e-9);
        assertEquals(0, PartMotion.travel(0, false, 0), 1e-9);
    }
}
