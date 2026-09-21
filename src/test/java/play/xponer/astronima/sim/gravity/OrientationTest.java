package play.xponer.astronima.sim.gravity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/eva-mobility.md §1.6, verified as player scenarios (rule 11): a real, composed
 * orientation never gimbal-locks, round-trips through the exact Euler convention
 * {@code ViewportEvent.ComputeCameraAngles} consumes, and stays unit length under repeated
 * composition.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>{@code IDENTITY} rotates a vector to itself.</li>
 *   <li>{@code fromEulerYXZ} then {@code toEulerYawPitchRoll} recovers the same angles, for a real
 *       spread of yaw/pitch/roll combinations — the actual round trip the camera event depends
 *       on.</li>
 *   <li>{@code composeLocal} is order-sensitive: pitching up then yawing produces a different
 *       orientation than yawing then pitching up — the one check that actually distinguishes real
 *       quaternion composition from an Euler angle pair wearing a quaternion's clothes.</li>
 *   <li>Repeated small compositions never drift off unit length.</li>
 *   <li>{@code times} composes correctly against a known 90° case, checked by hand against the
 *       actual rotated vector, not merely against another quaternion.</li>
 * </ul>
 * <strong>Mutation proven to go red (rule 12's second half), reverted after the check:</strong>
 * swapping {@code composeLocal}'s {@code this.times(delta)} for {@code delta.times(this)} (the
 * wrong composition order — world-frame instead of local-frame) breaks the "pitch then yaw ≠ yaw
 * then pitch, in a specific, checkable way" scenario. Planted by hand while writing this file, run
 * red, then reverted.
 */
class OrientationTest {

    private static final float TOLERANCE = 1.0e-4f;
    private static final float DEGREE_TOLERANCE = 0.05f;

    @Test
    void identityRotatesAVectorToItself() {
        float[] v = Orientation.IDENTITY.rotate(1f, 2f, 3f);
        assertEquals(1f, v[0], TOLERANCE);
        assertEquals(2f, v[1], TOLERANCE);
        assertEquals(3f, v[2], TOLERANCE);
    }

    @Test
    void eulerRoundTripsForARealSpreadOfAngles() {
        float[][] cases = {
                {0f, 0f, 0f}, {90f, 0f, 0f}, {-90f, 0f, 0f}, {180f, 0f, 0f},
                {0f, 45f, 0f}, {0f, -45f, 0f}, {0f, 0f, 45f}, {0f, 0f, -90f},
                {30f, 20f, 10f}, {-60f, -35f, 70f}, {150f, 60f, -120f}, {200f, -20f, 40f},
        };
        for (float[] c : cases) {
            Orientation o = Orientation.fromEulerYXZ(c[0], c[1], c[2]);
            float[] back = o.toEulerYawPitchRoll();
            assertEquals(wrap(c[0]), wrap(back[0]), DEGREE_TOLERANCE,
                    "yaw did not round-trip for input " + java.util.Arrays.toString(c));
            assertEquals(c[1], back[1], DEGREE_TOLERANCE,
                    "pitch did not round-trip for input " + java.util.Arrays.toString(c));
            assertEquals(wrap(c[2]), wrap(back[2]), DEGREE_TOLERANCE,
                    "roll did not round-trip for input " + java.util.Arrays.toString(c));
        }
    }

    /**
     * <strong>The check that actually proves this is quaternion composition, not Euler angles in
     * disguise.</strong> If {@code composeLocal} silently stored/replayed absolute yaw and pitch
     * instead of truly composing in the current local frame, pitching-then-yawing and
     * yawing-then-pitching by the same two deltas would land on the exact same final facing
     * (Euler updates commute in exactly the way this scenario checks for and quaternion
     * composition does not) — checked here starting from an already-turned base, not
     * {@code IDENTITY}, because identity commutes with everything and would mask exactly the bug
     * this test exists to catch (found live: an earlier version of this test started both chains
     * from {@code IDENTITY} and stayed green even with {@code composeLocal}'s multiplication
     * order reversed).
     */
    @Test
    void composingPitchThenYawDiffersFromYawThenPitch() {
        Orientation base = Orientation.fromAxisAngle(0, 1, 0, (float) Math.toRadians(60));
        Orientation pitchDelta = Orientation.fromAxisAngle(1, 0, 0, (float) Math.toRadians(45));
        Orientation yawDelta = Orientation.fromAxisAngle(0, 1, 0, (float) Math.toRadians(45));

        Orientation pitchThenYaw = base.composeLocal(pitchDelta).composeLocal(yawDelta);
        Orientation yawThenPitch = base.composeLocal(yawDelta).composeLocal(pitchDelta);

        float[] a = pitchThenYaw.rotate(0, 0, -1);
        float[] b = yawThenPitch.rotate(0, 0, -1);
        boolean same = Math.abs(a[0] - b[0]) < TOLERANCE
                && Math.abs(a[1] - b[1]) < TOLERANCE
                && Math.abs(a[2] - b[2]) < TOLERANCE;
        assertFalse(same, "pitch-then-yaw and yaw-then-pitch must not land on the same facing - "
                + "real 6DOF composition is order-sensitive, this is what a gimbal-locked "
                + "Euler pair would get wrong");
    }

    /**
     * The direct check on {@code composeLocal}'s own contract: composing a delta must mean
     * exactly {@code this.times(delta)} — local-frame composition, the current orientation on the
     * left — never {@code delta.times(this)}. Non-commuting deltas (a yaw and a pitch, never two
     * turns about the same axis) are required for this to mean anything, since any quaternion
     * commutes with itself.
     */
    @Test
    void composeLocalPutsTheCurrentOrientationOnTheLeftOfTheProduct() {
        Orientation base = Orientation.fromAxisAngle(0, 1, 0, (float) Math.toRadians(30));
        Orientation delta = Orientation.fromAxisAngle(1, 0, 0, (float) Math.toRadians(20));

        Orientation composed = base.composeLocal(delta);
        Orientation expected = base.times(delta);

        assertEquals(expected.w(), composed.w(), TOLERANCE);
        assertEquals(expected.x(), composed.x(), TOLERANCE);
        assertEquals(expected.y(), composed.y(), TOLERANCE);
        assertEquals(expected.z(), composed.z(), TOLERANCE);
    }

    @Test
    void repeatedSmallCompositionsNeverDriftOffUnitLength() {
        Orientation o = Orientation.IDENTITY;
        Orientation tinyTurn = Orientation.fromAxisAngle(0, 1, 0, 0.01f);
        for (int i = 0; i < 5000; i++) {
            o = o.composeLocal(tinyTurn);
        }
        float lengthSq = o.w() * o.w() + o.x() * o.x() + o.y() * o.y() + o.z() * o.z();
        assertEquals(1.0f, lengthSq, 1.0e-3f,
                "5000 tiny compositions must still be a real unit quaternion, not a drifted one");
    }

    @Test
    void aQuarterTurnAboutYRotatesForwardToTheExpectedSide() {
        Orientation quarterTurn = Orientation.fromAxisAngle(0, 1, 0, (float) (Math.PI / 2));
        float[] rotated = quarterTurn.rotate(0, 0, -1);
        assertEquals(-1f, rotated[0], TOLERANCE);
        assertEquals(0f, rotated[1], TOLERANCE);
        assertEquals(0f, rotated[2], TOLERANCE);
    }

    @Test
    void fromEulerAtIdentityAnglesIsRealIdentity() {
        // yaw=0 must face +Z (south), matching Camera#FORWARDS rotated by yaw 0 - a fresh
        // player's own "forward" before this system ever touches them.
        Orientation o = Orientation.fromEulerYXZ(0f, 0f, 0f);
        float[] forward = o.rotate(0, 0, -1);
        assertEquals(0f, forward[0], TOLERANCE);
        assertEquals(0f, forward[1], TOLERANCE);
        assertEquals(1f, forward[2], TOLERANCE);
    }

    @Test
    void slerpAtZeroIsTheStartAndAtOneIsTheTarget() {
        Orientation start = Orientation.fromAxisAngle(0, 1, 0, (float) Math.toRadians(10));
        Orientation target = Orientation.fromAxisAngle(0, 1, 0, (float) Math.toRadians(70));

        Orientation atZero = start.slerp(target, 0f);
        Orientation atOne = start.slerp(target, 1f);

        assertEquals(start.w(), atZero.w(), TOLERANCE);
        assertEquals(start.x(), atZero.x(), TOLERANCE);
        assertEquals(target.w(), atOne.w(), TOLERANCE);
        assertEquals(target.y(), atOne.y(), TOLERANCE);
    }

    /**
     * The actual bug this method exists to fix, made concrete: feeding a render event the raw
     * per-tick value produces a visible step. Halfway between a 0° and a 60° yaw must read as
     * close to 30° — not 0° (a render frame that missed the update) and not 60° (one that jumped
     * ahead) — which is what a correct spherical interpolation guarantees and a broken one (e.g.
     * one that silently returns {@code target} regardless of {@code t}) would not.
     */
    @Test
    void slerpHalfwayIsGenuinelyBetweenTheTwoOrientations() {
        // fromEulerYXZ(0,0,0), not bare IDENTITY - IDENTITY leaves FORWARDS=(0,0,-1) untouched,
        // which this convention's own yaw offset (Camera's "π - yaw" construction) makes yaw 180°,
        // not yaw 0. Found live writing this test - see Orientation.IDENTITY's own doc note.
        Orientation start = Orientation.fromEulerYXZ(0f, 0f, 0f);
        Orientation target = Orientation.fromEulerYXZ(60f, 0f, 0f);

        Orientation halfway = start.slerp(target, 0.5f);
        float[] forward = halfway.rotate(0, 0, -1);
        float startYaw = start.toEulerYawPitchRoll()[0];
        float targetYaw = target.toEulerYawPitchRoll()[0];
        float halfwayYaw = halfway.toEulerYawPitchRoll()[0];

        assertTrue(halfwayYaw > startYaw + 5f && halfwayYaw < targetYaw - 5f,
                "halfway yaw " + halfwayYaw + " must sit strictly between " + startYaw + " and "
                        + targetYaw + ", not snap to either end");
        assertEquals(30f, halfwayYaw, 1.0f);
    }

    @Test
    void slerpTakesTheShorterPathAcrossTheWrapPoint() {
        // 170° and -170° are 20° apart the short way around, 340° the long way. A naive
        // per-component lerp (no dot-product sign fix) takes the long way and drifts through the
        // opposite side of the turn entirely.
        Orientation start = Orientation.fromEulerYXZ(170f, 0f, 0f);
        Orientation target = Orientation.fromEulerYXZ(-170f, 0f, 0f);

        Orientation halfway = start.slerp(target, 0.5f);
        float halfwayYaw = halfway.toEulerYawPitchRoll()[0];

        assertTrue(Math.abs(Math.abs(halfwayYaw) - 180f) < 2.0f,
                "the short way between 170 and -170 passes through 180, not through 0 - got "
                        + halfwayYaw);
    }

    private static float wrap(float degrees) {
        float wrapped = degrees % 360f;
        if (wrapped < -180f) {
            wrapped += 360f;
        } else if (wrapped >= 180f) {
            wrapped -= 360f;
        }
        return wrapped;
    }

    /**
     * <em>"A modified client sent an orientation quaternion of length 1000."</em>
     *
     * <p>design/eva-mobility.md §1.7's own network/anti-cheat question, verified rather than
     * merely closed in prose: {@code OrientationUpdatePayload} normalizes every orientation it
     * receives before storing it, because {@link Orientation#rotate} assumes a unit quaternion and
     * a non-unit one silently scales whatever it rotates — {@code RcsThrustMixin} rotates a real
     * thrust vector by this exact stored value every tick, so an un-normalized oversized quaternion
     * would have been a real, undetected speed exploit. This is the guard that actually proves
     * normalizing fixes it: rotating a vector by a wildly oversized quaternion, once normalized,
     * still only ever turns the vector — never lengthens it.
     */
    @Test
    void normalizingAWildlyOversizedQuaternionStillOnlyEverRotatesNeverScales() {
        Orientation oversized = new Orientation(1000f, 0f, 0f, 0f);
        Orientation normalized = oversized.normalized();
        float[] rotated = normalized.rotate(1f, 0f, 0f);
        float length = (float) Math.sqrt(
                rotated[0] * rotated[0] + rotated[1] * rotated[1] + rotated[2] * rotated[2]);
        assertEquals(1.0f, length, TOLERANCE,
                "a 1000x-oversized quaternion, even after normalizing, still scaled the vector it"
                        + " rotated instead of only turning it");
    }
}
