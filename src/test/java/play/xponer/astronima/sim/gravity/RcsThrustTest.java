package play.xponer.astronima.sim.gravity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * design/eva-mobility.md §3.5, verified as player scenarios (rule 11): the RCS nudge points where
 * the player is actually looking, not where their body yaw says, and holding no key produces no
 * thrust at all.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>No input held (all three axes zero) produces exactly zero acceleration.</li>
 *   <li>Facing the convention's own yaw zero ({@code fromEulerYXZ(0,0,0)}, the same reference
 *       {@code OrientationTest} already establishes faces world {@code +Z}), pressing forward
 *       accelerates toward {@code +Z} by exactly {@link RcsThrust#THRUST_PER_TICK}.</li>
 *   <li>Pitching 90° to look straight down and pressing forward accelerates downward, not
 *       horizontally — the actual reason this exists instead of reusing vanilla's yaw-only
 *       {@code moveRelative}.</li>
 *   <li>Diagonal input (forward and strafe together) is normalised to the same magnitude as a
 *       single axis, matching vanilla's own diagonal-movement rule.</li>
 * </ul>
 */
class RcsThrustTest {

    private static final double TOLERANCE = 1.0e-4;

    @Test
    void noInputHeldProducesNoThrust() {
        double[] accel = RcsThrust.accelerationFor(Orientation.IDENTITY, 0f, 0f, 0f);
        assertArrayEquals(new double[] {0, 0, 0}, accel, TOLERANCE);
    }

    @Test
    void facingConventionZeroPressingForwardAcceleratesTowardWorldPlusZ() {
        Orientation facingZero = Orientation.fromEulerYXZ(0f, 0f, 0f);
        double[] accel = RcsThrust.accelerationFor(facingZero, 0f, 0f, 1f);
        assertEquals(0.0, accel[0], TOLERANCE);
        assertEquals(0.0, accel[1], TOLERANCE);
        assertEquals(RcsThrust.THRUST_PER_TICK, accel[2], TOLERANCE);
    }

    @Test
    void lookingStraightDownPressingForwardAcceleratesDownwardNotHorizontally() {
        Orientation facingDown = Orientation.fromEulerYXZ(0f, 90f, 0f);
        double[] accel = RcsThrust.accelerationFor(facingDown, 0f, 0f, 1f);
        assertEquals(0.0, accel[0], TOLERANCE);
        assertEquals(-RcsThrust.THRUST_PER_TICK, accel[1], TOLERANCE);
        assertEquals(0.0, accel[2], TOLERANCE);
    }

    @Test
    void diagonalInputIsNormalisedNotFreeExtraThrust() {
        Orientation facingZero = Orientation.fromEulerYXZ(0f, 0f, 0f);
        double[] straight = RcsThrust.accelerationFor(facingZero, 0f, 0f, 1f);
        double[] diagonal = RcsThrust.accelerationFor(facingZero, 1f, 0f, 1f);
        double straightMag = Math.sqrt(straight[0] * straight[0] + straight[1] * straight[1] + straight[2] * straight[2]);
        double diagonalMag = Math.sqrt(diagonal[0] * diagonal[0] + diagonal[1] * diagonal[1] + diagonal[2] * diagonal[2]);
        assertEquals(straightMag, diagonalMag, TOLERANCE);
    }
}
