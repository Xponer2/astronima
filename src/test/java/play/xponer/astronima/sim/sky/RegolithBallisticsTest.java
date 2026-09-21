package play.xponer.astronima.sim.sky;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.gravity.Microgravity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegolithBallisticsTest {

    private static final double SPEED = 0.35;

    @Test
    void aGrainStartsAtTheGroundItLeft() {
        assertEquals(0.0, RegolithBallistics.heightAt(SPEED, 0.0), 1.0e-12);
    }

    @Test
    void aGrainComesBackDownToWhereItStarted() {
        double hang = RegolithBallistics.hangTimeTicks(SPEED);
        assertEquals(0.0, RegolithBallistics.heightAt(SPEED, hang), 1.0e-9,
                "at exactly its hang time the grain is back at launch height");
    }

    @Test
    void theArcPeaksHalfwayThroughItsHangTime() {
        double hang = RegolithBallistics.hangTimeTicks(SPEED);
        assertEquals(hang / 2.0, RegolithBallistics.apexTicks(SPEED), 1.0e-9);
    }

    @Test
    void theApexHeightIsTheHighestPointOfTheWholeArc() {
        double apex = RegolithBallistics.apexHeightBlocks(SPEED);
        double hang = RegolithBallistics.hangTimeTicks(SPEED);
        for (double t = 0.0; t <= hang; t += hang / 200.0) {
            assertTrue(RegolithBallistics.heightAt(SPEED, t) <= apex + 1.0e-9,
                    "height at tick " + t + " exceeded the computed apex");
        }
        assertEquals(apex, RegolithBallistics.heightAt(SPEED, RegolithBallistics.apexTicks(SPEED)), 1.0e-9);
    }

    /**
     * The whole reason this class exists rather than vanilla's own particle physics: the same
     * throw on this body must genuinely outlast and outclimb the same throw in an ordinary world,
     * by the exact factor its gravity differs by. A plume that fell like an Earth dust cloud would
     * quietly contradict the one thing the impact event is for.
     */
    @Test
    void lowGravityMakesTheSameThrowHangAndClimbByTheRealFactor() {
        double vanillaApex = SPEED * SPEED / (2.0 * Microgravity.VANILLA_GRAVITY);
        double vanillaHang = 2.0 * SPEED / Microgravity.VANILLA_GRAVITY;
        double expectedFactor = RegolithBallistics.advantageOverVanilla();

        assertEquals(vanillaApex * expectedFactor, RegolithBallistics.apexHeightBlocks(SPEED), 1.0e-9);
        assertEquals(vanillaHang * expectedFactor, RegolithBallistics.hangTimeTicks(SPEED), 1.0e-9);
        assertTrue(expectedFactor > 1.0,
                "this body pulls weaker than vanilla, so the same throw must go further, not less");
    }

    @Test
    void theAdvantageIsReadFromMicrogravityRatherThanRestatedHere() {
        // Rule 46: if Microgravity's own constant ever moves, this must move with it - a hard-coded
        // copy of the ratio here is exactly the second source of truth that guard exists to refuse.
        assertEquals(1.0 / Microgravity.GRAVITY_MULTIPLIER, RegolithBallistics.advantageOverVanilla(), 1.0e-12);
        assertEquals(Microgravity.VANILLA_GRAVITY * Microgravity.GRAVITY_MULTIPLIER,
                RegolithBallistics.GRAVITY_BLOCKS_PER_TICK2, 1.0e-12);
    }

    /** No air means no drag, so the arc is exactly symmetric about its apex — the property that
     * separates a vacuum plume from a dust cloud on Earth, held directly. */
    @Test
    void theArcIsPerfectlySymmetricBecauseThereIsNoAirToBreakIt() {
        double apexTick = RegolithBallistics.apexTicks(SPEED);
        for (double offset = 0.0; offset <= apexTick; offset += apexTick / 50.0) {
            double rising = RegolithBallistics.heightAt(SPEED, apexTick - offset);
            double falling = RegolithBallistics.heightAt(SPEED, apexTick + offset);
            assertEquals(rising, falling, 1.0e-9,
                    "a drag-free arc must pass the same height going up and coming down");
        }
    }

    @Test
    void sidewaysMotionNeverSlowsBecauseNothingResistsIt() {
        double first = RegolithBallistics.horizontalAt(0.1, 10.0);
        double second = RegolithBallistics.horizontalAt(0.1, 20.0) - first;
        assertEquals(first, second, 1.0e-9,
                "equal times must cover equal distance with no air to decelerate the grain");
    }

    @Test
    void aGrainWithNoUpwardThrowHasNoArcAtAll() {
        assertEquals(0.0, RegolithBallistics.hangTimeTicks(0.0));
        assertEquals(0.0, RegolithBallistics.apexHeightBlocks(0.0));
        assertEquals(0.0, RegolithBallistics.apexTicks(0.0));
    }

    @Test
    void aGrainThrownFromARiseKeepsFallingBelowItsLaunchHeight() {
        double hang = RegolithBallistics.hangTimeTicks(SPEED);
        assertTrue(RegolithBallistics.heightAt(SPEED, hang * 1.5) < 0.0,
                "past its hang time the grain is below where it started, which is a real answer");
    }
}
