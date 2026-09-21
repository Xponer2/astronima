package play.xponer.astronima.sim.gravity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/eva-mobility.md §3.5, verified as player scenarios (rule 11): slack rope does nothing, a
 * taut line pulls exactly toward the anchor, and the damping term shapes how hard without ever
 * turning the pull into a push.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>Well inside rest length: exactly zero force.</li>
 *   <li>Exactly at rest length: still exactly zero — the boundary must not spuriously pull.</li>
 *   <li>Past rest length, at rest: the pure spring term, pointed exactly at the anchor.</li>
 *   <li>Past rest length, already swinging toward the anchor fast: damping reduces the pull below
 *       the pure-spring value, but the total never goes negative (never pushes).</li>
 *   <li>Past rest length, moving away fast: damping increases the pull above the pure-spring
 *       value.</li>
 *   <li>A diagonal anchor direction, to catch a component silently dropped or swapped.</li>
 * </ul>
 * <strong>Mutation proven to go red (rule 12's second half), reverted after the check:</strong>
 * removing the {@code Math.max(0, ...)} clamp breaks the "moving toward the anchor very fast"
 * scenario (the tether starts pushing); flipping the pull direction's sign breaks the "pulls
 * toward the anchor" scenario instead of passing by symmetry. Both planted by hand, run red, then
 * reverted.
 */
class TetherTest {

    private static final double TOLERANCE = 1.0e-9;

    @Test
    void wellInsideRestLengthProducesExactlyZeroForce() {
        double[] accel = Tether.restoringAcceleration(3, 0, 0, 10, 0, 0, 0);
        assertEquals(0, accel[0], TOLERANCE);
        assertEquals(0, accel[1], TOLERANCE);
        assertEquals(0, accel[2], TOLERANCE);
    }

    @Test
    void exactlyAtRestLengthIsStillSlackNotJustTaut() {
        double[] accel = Tether.restoringAcceleration(10, 0, 0, 10, 0, 0, 0);
        assertEquals(0, accel[0], TOLERANCE,
                "the boundary itself pulled - a line exactly at its own rest length is not yet taut");
    }

    @Test
    void pastRestLengthAtRestIsThePureSpringTermPointedAtTheAnchor() {
        double stretch = 4.0;
        double[] accel = Tether.restoringAcceleration(10 + stretch, 0, 0, 10, 0, 0, 0);
        assertEquals(Tether.SPRING_CONSTANT * stretch, accel[0], TOLERANCE);
        assertEquals(0, accel[1], TOLERANCE);
        assertEquals(0, accel[2], TOLERANCE);
    }

    @Test
    void swingingTowardTheAnchorReducesThePullButNeverBelowZero() {
        double stretch = 1.0;
        double pureSpring = Tether.SPRING_CONSTANT * stretch;
        // toAnchor points in +X, so velocity in +X is motion toward the anchor. Small enough
        // that damping reduces the pull without immediately clamping it all the way to zero.
        double[] moderate = Tether.restoringAcceleration(10 + stretch, 0, 0, 10, 0.1, 0, 0);
        assertTrue(moderate[0] < pureSpring,
                "swinging toward the anchor should reduce the pull below the pure-spring value");
        assertTrue(moderate[0] >= 0,
                "the reduced pull went negative instead of stopping at zero");

        // Fast enough toward the anchor that, unclamped, damping would subtract more than the
        // spring term supplies - this is the actual "never pushes" case.
        double[] fast = Tether.restoringAcceleration(10 + stretch, 0, 0, 10, 5.0, 0, 0);
        assertEquals(0, fast[0], TOLERANCE,
                "a taut line pushed the player away from the anchor, which a real line cannot do");
    }

    @Test
    void movingAwayFastIncreasesThePullAboveThePureSpringValue() {
        double stretch = 1.0;
        double pureSpring = Tether.SPRING_CONSTANT * stretch;
        // toAnchor points in +X, so velocity in -X is motion away from the anchor.
        double[] accel = Tether.restoringAcceleration(10 + stretch, 0, 0, 10, -2.0, 0, 0);
        assertTrue(accel[0] > pureSpring,
                "moving away from the anchor should increase the pull above the pure-spring value");
    }

    @Test
    void aDiagonalAnchorDirectionPullsAlongExactlyThatDirection() {
        // A 3-4-5 triangle in the XZ plane so the exact expected components are easy to state.
        double toAnchorX = 6.0; // 2x rest-length component
        double toAnchorZ = 8.0;
        double distance = 10.0; // sqrt(6^2+8^2)
        double restLength = 5.0;
        double stretch = distance - restLength;
        double[] accel = Tether.restoringAcceleration(
                toAnchorX, 0, toAnchorZ, restLength, 0, 0, 0);
        double expectedMagnitude = Tether.SPRING_CONSTANT * stretch;
        assertEquals(expectedMagnitude * (toAnchorX / distance), accel[0], TOLERANCE);
        assertEquals(0, accel[1], TOLERANCE);
        assertEquals(expectedMagnitude * (toAnchorZ / distance), accel[2], TOLERANCE);
    }

    /**
     * PLAN.md architecture rule 105, verified as a player scenario: a tether fired at any of a
     * block's six faces attaches to <em>that</em> block, never the empty air just past its
     * surface. Simulates the real consumer directly — {@code BlockPos.containing}'s own floor —
     * since that is exactly the operation a raycast hit point sitting on an integer boundary can
     * round the wrong way on.
     *
     * <h2>Plan (rule 12, written before the assertions)</h2>
     * All six face normals, each hit at the exact boundary coordinate a real raycast would report,
     * nudged, then floored the same way {@code BlockPos.containing} floors a real anchor — every
     * one must land on the same block index the face actually belongs to, including the three
     * faces (top, east, south — this class's own "positive" faces) a bare, un-nudged hit point
     * would have rounded straight through into the block beyond.
     */
    @Test
    void nudgingIntoTheBlockResolvesToTheSameSolidBlockForAllSixFaces() {
        int blockIndex = 10; // an arbitrary block spanning [10, 11) on every axis
        assertNudgedFaceResolvesToBlock(blockIndex, 1, 0, 0);   // east  (+X, "positive")
        assertNudgedFaceResolvesToBlock(blockIndex, -1, 0, 0);  // west  (-X)
        assertNudgedFaceResolvesToBlock(blockIndex, 0, 1, 0);   // top   (+Y, "positive")
        assertNudgedFaceResolvesToBlock(blockIndex, 0, -1, 0);  // bottom(-Y)
        assertNudgedFaceResolvesToBlock(blockIndex, 0, 0, 1);   // south (+Z, "positive")
        assertNudgedFaceResolvesToBlock(blockIndex, 0, 0, -1);  // north (-Z)
    }

    private static void assertNudgedFaceResolvesToBlock(int blockIndex,
                                                          double nx, double ny, double nz) {
        // The exact hit point a raycast reports on this face: the block's own centre, moved out
        // to whichever boundary the face normal points toward.
        double centre = blockIndex + 0.5;
        double hitX = nx != 0 ? blockIndex + (nx > 0 ? 1.0 : 0.0) : centre;
        double hitY = ny != 0 ? blockIndex + (ny > 0 ? 1.0 : 0.0) : centre;
        double hitZ = nz != 0 ? blockIndex + (nz > 0 ? 1.0 : 0.0) : centre;

        double[] nudged = Tether.nudgeIntoBlock(hitX, hitY, hitZ, nx, ny, nz);
        int resolvedX = (int) Math.floor(nudged[0]);
        int resolvedY = (int) Math.floor(nudged[1]);
        int resolvedZ = (int) Math.floor(nudged[2]);

        String label = "face normal (" + nx + "," + ny + "," + nz + ")";
        assertEquals(blockIndex, resolvedX, label + " resolved to the wrong block on X");
        assertEquals(blockIndex, resolvedY, label + " resolved to the wrong block on Y");
        assertEquals(blockIndex, resolvedZ, label + " resolved to the wrong block on Z");
    }
}
