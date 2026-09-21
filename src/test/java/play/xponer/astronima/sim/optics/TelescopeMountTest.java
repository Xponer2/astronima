package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every expected direction below is worked by hand in the same spirit as {@link SkyRotationTest}'s
 * "textbook case" — a fixed point to catch a sign or axis mistake, not a re-derivation of the
 * implementation trusted to agree with itself.
 */
class TelescopeMountTest {

    private static final double EPS = 1.0e-6;

    @Test
    void aDirectionAlreadyInsideTheLimitsPassesThroughUnchanged() {
        SkyRotation.Vec3 up = new SkyRotation.Vec3(0.0, 1.0, 0.0);
        SkyRotation.Vec3 desired = new SkyRotation.Vec3(0.3, 0.5, 0.8);
        SkyRotation.Vec3 result = TelescopeMount.clamp(desired, up, TelescopeMount.GROUND_TRIPOD);
        SkyRotation.Vec3 expected = desired.normalize();
        assertEquals(expected.x(), result.x(), EPS);
        assertEquals(expected.y(), result.y(), EPS);
        assertEquals(expected.z(), result.z(), EPS);
    }

    /**
     * A tripod cannot point below the ground it stands on: asking it to look straight down must
     * clamp to exactly the horizon (90 degrees from up), never anywhere past it. Worked by hand:
     * with no preferred vertical plane (the request was exactly anti-parallel to up), the
     * implementation's own arbitrary-perpendicular tiebreak lands on -X — a mutation that instead
     * left the raw, un-clamped direction through the ground would fail every assertion here.
     */
    @Test
    void straightDownClampsToExactlyTheHorizon() {
        SkyRotation.Vec3 up = new SkyRotation.Vec3(0.0, 1.0, 0.0);
        SkyRotation.Vec3 straightDown = new SkyRotation.Vec3(0.0, -1.0, 0.0);
        SkyRotation.Vec3 result = TelescopeMount.clamp(straightDown, up, TelescopeMount.GROUND_TRIPOD);
        assertEquals(90.0, SkyRotation.angleBetweenDegrees(result, up), EPS,
                "clamped to the horizon plane, not left pointing through the ground");
        assertEquals(-1.0, result.x(), EPS);
        assertEquals(0.0, result.y(), EPS);
        assertEquals(0.0, result.z(), EPS);
    }

    /**
     * A mount with a dead zone directly overhead (most fork mounts, which cannot track through
     * their own zenith without a flip this design does not model yet) must stop just short of
     * straight up rather than let a request for the zenith itself through.
     */
    @Test
    void straightUpClampsToJustBelowAZenithDeadZone() {
        SkyRotation.Vec3 up = new SkyRotation.Vec3(0.0, 1.0, 0.0);
        TelescopeMount.Limits deadZoneAtTop = new TelescopeMount.Limits(5.0, 90.0);
        SkyRotation.Vec3 result = TelescopeMount.clamp(up, up, deadZoneAtTop);
        assertEquals(5.0, SkyRotation.angleBetweenDegrees(result, up), EPS,
                "held at exactly the dead-zone boundary, never inside it");
    }

    @Test
    void aDirectionExactlyAtTheHorizonLimitIsLeftAlone() {
        SkyRotation.Vec3 up = new SkyRotation.Vec3(0.0, 1.0, 0.0);
        SkyRotation.Vec3 exactlyHorizontal = new SkyRotation.Vec3(1.0, 0.0, 0.0);
        SkyRotation.Vec3 result =
                TelescopeMount.clamp(exactlyHorizontal, up, TelescopeMount.GROUND_TRIPOD);
        assertEquals(1.0, result.x(), EPS);
        assertEquals(0.0, result.y(), EPS);
        assertEquals(0.0, result.z(), EPS);
    }

    /**
     * {@code GROUND_TRIPOD} itself now carries a real zenith dead zone — found the hard way
     * (design/astra-telescope.md §9): a mount resting exactly at the pole makes yaw genuinely
     * undefined (every yaw value is the same real direction there), which is what a player felt
     * as erratic sensitivity anywhere near true zenith. This is the same shape of guard
     * {@code straightUpClampsToJustBelowAZenithDeadZone} already proves for an arbitrary mount,
     * now proving it specifically for the one profile the game actually ships.
     */
    @Test
    void groundTripodItselfHasARealZenithDeadZone() {
        SkyRotation.Vec3 up = new SkyRotation.Vec3(0.0, 1.0, 0.0);
        SkyRotation.Vec3 result = TelescopeMount.clamp(up, up, TelescopeMount.GROUND_TRIPOD);
        assertEquals(TelescopeMount.GROUND_TRIPOD.minAngleFromUpDegrees(),
                SkyRotation.angleBetweenDegrees(result, up), EPS,
                "a mount asked for exactly the zenith must rest at the dead-zone boundary, not the pole itself");
    }

    /**
     * design/astra-telescope.md §2.3.2's owed cross-check, rule 12 ("prove it, do not assert it"):
     * feeding {@link TelescopeMount#eyeOffsetFromPivot} the tube's own axis {@code (0, 1, 0)} must
     * reproduce {@link TelescopeMount#directionFromRotation} exactly, term for term, since the BER
     * draws the tube with the identical {@code rotateY(-yaw)} then {@code rotateX(pitch+90)}
     * composition this offset function uses. A sign or axis mistake in either one would desync the
     * drawn tube from the direction the camera (and the aim math) actually uses — a mutation
     * flipping either rotation's sign fails this over the whole grid, not just one lucky point.
     */
    @Test
    void eyeOffsetOnTheTubesOwnAxisMatchesDirectionFromRotationExactly() {
        for (double yaw = -170.0; yaw <= 180.0; yaw += 35.0) {
            for (double pitch = -90.0; pitch <= 0.0; pitch += 15.0) {
                double[] offset = TelescopeMount.eyeOffsetFromPivot(yaw, pitch, 1.0, 0.0);
                SkyRotation.Vec3 direction =
                        TelescopeMount.directionFromRotation((float) yaw, (float) pitch);
                assertEquals(direction.x(), offset[0], EPS, "yaw=" + yaw + " pitch=" + pitch);
                assertEquals(direction.y(), offset[1], EPS, "yaw=" + yaw + " pitch=" + pitch);
                assertEquals(direction.z(), offset[2], EPS, "yaw=" + yaw + " pitch=" + pitch);
            }
        }
    }

    /**
     * design/astra-telescope.md §2.3.2's worked table, as fixed points rather than document prose —
     * the eye offset (tube-local {@code (0, EYE_LOCAL_Y, EYE_LOCAL_Z)}) at yaw 0 across the mount's
     * whole reachable pitch range, hand-computed independently of the implementation.
     */
    @Test
    void eyeOffsetMatchesTheWorkedTableAtEveryPitch() {
        assertEyeOffset(-90.0, 0.0, -1.0, -5.1);
        assertEyeOffset(-85.0, 0.0, -0.5517004101, -5.1677487030);
        assertEyeOffset(-60.0, 0.0, 1.6839745962, -4.9167295593);
        assertEyeOffset(-45.0, 0.0, 2.8991378029, -4.3133513652);
        assertEyeOffset(-30.0, 0.0, 3.9167295593, -3.4160254038);
        assertEyeOffset(0.0, 0.0, 5.1, -1.0);
    }

    /** {@code EYE_LOCAL_Y}/{@code EYE_LOCAL_Z} are {@code float} constants widened to
     * {@code double} at the call site, which cannot represent a value like {@code -5.1} exactly —
     * loose enough to absorb that widening (~1e-7) while still failing hard on any real sign, axis
     * or angle mistake, which would miss by orders of magnitude more than this. */
    private static final double TABLE_EPS = 1.0e-5;

    private static void assertEyeOffset(double pitch, double expectedX, double expectedY, double expectedZ) {
        double[] offset = TelescopeMount.eyeOffsetFromPivot(0.0, pitch,
                TelescopeMount.EYE_LOCAL_Y, TelescopeMount.EYE_LOCAL_Z);
        assertEquals(expectedX, offset[0], TABLE_EPS, "pitch=" + pitch);
        assertEquals(expectedY, offset[1], TABLE_EPS, "pitch=" + pitch);
        assertEquals(expectedZ, offset[2], TABLE_EPS, "pitch=" + pitch);
    }

    /** design/astra-telescope.md §2.3.2's own requirement, direct request: "когда мы повертаем его
     * вверх логично что он отодвигается немного и по другой оси" — swinging from the zenith to the
     * horizon must move the eye in *both* y and z, not slide along a single axis. */
    @Test
    void zenithToHorizonMovesTheEyeInBothYAndZ() {
        double[] zenith = TelescopeMount.eyeOffsetFromPivot(0.0, -90.0,
                TelescopeMount.EYE_LOCAL_Y, TelescopeMount.EYE_LOCAL_Z);
        double[] horizon = TelescopeMount.eyeOffsetFromPivot(0.0, 0.0,
                TelescopeMount.EYE_LOCAL_Y, TelescopeMount.EYE_LOCAL_Z);
        assertEquals(6.1, horizon[1] - zenith[1], TABLE_EPS, "y must move");
        assertEquals(4.1, horizon[2] - zenith[2], TABLE_EPS, "z must move");
    }

    /** Off-axis (yaw ≠ 0), the same horizontal travel has to distribute into *both* world x and z —
     * proof against a mutation that only ever moves the eye along one fixed horizontal axis
     * regardless of azimuth. */
    @Test
    void offAxisYawDistributesTheHorizontalOffsetIntoXAndZ() {
        double[] offset = TelescopeMount.eyeOffsetFromPivot(90.0, 0.0,
                TelescopeMount.EYE_LOCAL_Y, TelescopeMount.EYE_LOCAL_Z);
        assertEquals(1.0, offset[0], 1.0e-9, "yaw 90 rotates the horizontal component onto x");
        assertEquals(0.0, offset[2], 1.0e-9, "and away from z");
    }

    /**
     * design/astra-telescope.md §2.3.2's own clearance audit and PLAN.md rule 82's own warning,
     * made executable: every part must be swept in the frame it actually lives in. The static
     * plinth/cap/post/collar are checked in world space over the full yaw range; the yoke arms
     * rotate *with* azimuth, so they are checked once in the azimuth-relative frame instead
     * (their distance to the eye does not depend on yaw at all). A margin below the camera's own
     * near plane (0.05 blocks = 0.8 px) at any pose would mean the eye can end up inside solid
     * model geometry.
     */
    @Test
    void theEyeStaysClearOfEveryModelPartAcrossTheWholeReachableRange() {
        double nearPlanePx = 0.05 * 16.0;
        double[][] staticParts = {
                {2.0, 0.0, 2.0, 14.0, 1.4, 14.0},      // plinth
                {3.2, 1.4, 3.2, 12.8, 2.3, 12.8},      // cap
                {6.6, 2.3, 6.6, 9.4, 10.5, 9.4},        // azimuth post
                {6.2, 10.3, 6.2, 9.8, 11.1, 9.8},       // collar
        };
        double[][] yokeArmsAzimuthFrame = {
                {5.6, 11.1, 6.8, 6.8, 14.5, 9.2},       // left arm, relative to the azimuth pivot
                {9.2, 11.1, 6.8, 10.4, 14.5, 9.2},      // right arm
        };
        double azimuthPivotX = 8.0;
        double azimuthPivotY = 11.1;
        double azimuthPivotZ = 8.0;

        double worst = Double.MAX_VALUE;
        for (double pitch = -90.0; pitch <= 0.0; pitch += 0.5) {
            // Yoke arms: azimuth-invariant, so pitch alone is swept, in the frame where the eye's
            // x is always exactly the pivot's own x (rule 82 — sweeping these in world space over
            // yaw invents collisions with a part that rotates identically to the eye).
            double[] armOffset = TelescopeMount.eyeOffsetFromPivot(0.0, pitch,
                    TelescopeMount.EYE_LOCAL_Y, TelescopeMount.EYE_LOCAL_Z);
            double[] eyeInAzimuthFrame = {
                    azimuthPivotX, azimuthPivotY + armOffset[1], azimuthPivotZ + armOffset[2]};
            for (double[] box : yokeArmsAzimuthFrame) {
                worst = Math.min(worst, distanceToBox(eyeInAzimuthFrame, box));
            }

            for (double yaw = 0.0; yaw < 360.0; yaw += 3.0) {
                double[] offset = TelescopeMount.eyeOffsetFromPivot(yaw, pitch,
                        TelescopeMount.EYE_LOCAL_Y, TelescopeMount.EYE_LOCAL_Z);
                double[] eyeInWorld = {
                        azimuthPivotX + offset[0],
                        azimuthPivotY + offset[1],
                        azimuthPivotZ + offset[2]};
                for (double[] box : staticParts) {
                    worst = Math.min(worst, distanceToBox(eyeInWorld, box));
                }
            }
        }
        assertTrue(worst > nearPlanePx,
                "tightest clearance was " + worst + " px, at or inside the camera's own near plane ("
                        + nearPlanePx + " px) — the eye can end up inside solid model geometry");
    }

    private static double distanceToBox(double[] point, double[] box) {
        double dx = Math.max(Math.max(box[0] - point[0], 0.0), point[0] - box[3]);
        double dy = Math.max(Math.max(box[1] - point[1], 0.0), point[1] - box[4]);
        double dz = Math.max(Math.max(box[2] - point[2], 0.0), point[2] - box[5]);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
