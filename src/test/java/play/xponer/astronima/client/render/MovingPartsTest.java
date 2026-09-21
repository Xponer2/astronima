package play.xponer.astronima.client.render;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.pipe.Valve;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The behaviour of the plumbing's moving parts, tested where a screenshot cannot.
 *
 * <p>Every assertion here is a claim about what the player <em>sees</em>: a wheel that
 * arrives and stops, a shut valve that never looks open, an impeller that winds down
 * instead of snapping back. The renderer that draws these is verified by eye in
 * {@code runClient}; the arithmetic that decides them is verified here, because arithmetic
 * is the part a test can hold.
 */
class MovingPartsTest {

    // ---- Property 1: shut and full open never look alike -----------------------

    /**
     * The whole valve legibility rests on this one number staying below 360. At 360° a
     * shut wheel and a fully open one are the same picture — the exact rule-9 defect the
     * mod shipped once, when five settings shared a single model.
     */
    @Test
    void totalTravelStaysBelowAFullTurn() {
        assertTrue(MovingParts.wheelTotalTravel() < 360.0,
                "a wheel that turns a full circle makes shut and open identical: got "
                        + MovingParts.wheelTotalTravel() + "°");
        // And it must actually go somewhere, or the wheel is decorative.
        assertTrue(MovingParts.wheelTotalTravel() > 0.0,
                "the wheel does not move between shut and open at all");
    }

    @Test
    void shutAndFullOpenAreDifferentAngles() {
        assertNotEquals(MovingParts.wheelTarget(0),
                MovingParts.wheelTarget(Valve.SETTINGS - 1),
                "shut and full open resolve to the same wheel angle");
    }

    // ---- Property 2: every setting is a distinct angle -------------------------

    /**
     * The {@code BlockStateVisibilityTest} guarantee — distinct model per state — restated
     * for the channel a JSON test cannot see. Five settings must be five angles.
     */
    @Test
    void everySettingIsADistinctAngle() {
        Set<Double> angles = new HashSet<>();
        for (int setting = 0; setting < Valve.SETTINGS; setting++) {
            assertTrue(angles.add(MovingParts.wheelTarget(setting)),
                    "two settings share a wheel angle at setting " + setting);
        }
        assertEquals(Valve.SETTINGS, angles.size());
    }

    @Test
    void settingsOutOfRangeClampRatherThanFlyOff() {
        // A block replaced or a malformed state must not send the wheel to a wild angle.
        assertEquals(MovingParts.wheelTarget(0), MovingParts.wheelTarget(-3), 1e-9);
        assertEquals(MovingParts.wheelTarget(Valve.SETTINGS - 1),
                MovingParts.wheelTarget(Valve.SETTINGS + 10), 1e-9);
    }

    // ---- Property 3: the wheel always arrives, and stops -----------------------

    /**
     * From any start, stepping toward any target reaches it in bounded time and then does
     * not move. Written because the naive "move a fraction of the remaining distance"
     * stepper approaches forever and never arrives — invisible in a screenshot, obvious
     * after ten seconds of watching a wheel creep.
     */
    @Test
    void theWheelArrivesFromAnyStartAndThenHoldsStill() {
        double[] starts = {0, 45, 90, 180, 360, -90, 12.5, 179.9};
        for (int setting = 0; setting < Valve.SETTINGS; setting++) {
            double target = MovingParts.wheelTarget(setting);
            for (double start : starts) {
                // Bounded by the rate, not an arbitrary 1000: at a constant
                // WHEEL_DEGREES_PER_TICK the furthest reachable travel takes
                // travel/rate ticks, and a few spare. A stepper that only *approaches*
                // the target — the fractional easing that reads as a wheel creeping for
                // ten seconds — blows this budget, where a loose guard would hide it.
                double maxTravel = 360 + MovingParts.wheelTotalTravel();
                int budget = (int) Math.ceil(maxTravel / MovingParts.WHEEL_DEGREES_PER_TICK) + 2;
                double angle = start;
                int steps = 0;
                while (Math.abs(angle - target) > 1e-9 && steps++ < budget) {
                    angle = MovingParts.stepWheel(angle, target);
                }
                assertTrue(steps <= budget,
                        "wheel did not reach " + target + "° from " + start
                                + "° within " + budget + " ticks - it is not moving at a"
                                + " constant rate");
                assertEquals(target, angle, 1e-9,
                        "wheel did not settle exactly on the target");
                // Held still: once there, another step must not move it.
                assertEquals(target, MovingParts.stepWheel(angle, target), 1e-9,
                        "wheel drifted off a target it had reached");
            }
        }
    }

    /**
     * The defining property of the stepper, and the one the player sees as a wheel that
     * turns at a steady speed: while more than a tick from its target, it moves by exactly
     * one tick's worth — never a distance-dependent fraction that slows as it nears.
     */
    @Test
    void farFromItsTargetTheWheelMovesAtaConstantRate() {
        double rate = MovingParts.WHEEL_DEGREES_PER_TICK;
        // Well clear of the target in both directions.
        assertEquals(rate, MovingParts.stepWheel(0, 180) - 0, 1e-9,
                "the wheel did not advance by a constant tick toward a far target");
        assertEquals(-rate, MovingParts.stepWheel(180, 0) - 180, 1e-9,
                "the wheel did not retreat by a constant tick toward a far target");
    }

    /**
     * The player clicks faster than the wheel travels, so the target moves while the
     * wheel is mid-swing. The stepper must cope with a target that changes under it — this
     * is the row least likely to have been in mind while writing the code.
     */
    @Test
    void aTargetThatMovesMidTravelIsStillReached() {
        double angle = 0;
        // Click through to full open, one step of travel between clicks — the target
        // keeps jumping ahead before the wheel arrives.
        for (int setting = 1; setting < Valve.SETTINGS; setting++) {
            angle = MovingParts.stepWheel(angle, MovingParts.wheelTarget(setting));
        }
        // Now let it settle on the final target.
        double finalTarget = MovingParts.wheelTarget(Valve.SETTINGS - 1);
        int guard = 0;
        while (Math.abs(angle - finalTarget) > 1e-9 && guard++ < 1000) {
            angle = MovingParts.stepWheel(angle, finalTarget);
        }
        assertEquals(finalTarget, angle, 1e-9,
                "chasing a moving target left the wheel short of full open");
    }

    @Test
    void theWheelNeverOvershootsInASingleStep() {
        // A step larger than the gap must land on the target, not past it and back.
        double target = 10.0;
        double justShort = 8.0; // within one 6°-tick of the target
        assertEquals(target, MovingParts.stepWheel(justShort, target), 1e-9,
                "the wheel overshot a target within a single tick's reach");
    }
}
