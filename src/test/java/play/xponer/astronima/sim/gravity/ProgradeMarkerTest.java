package play.xponer.astronima.sim.gravity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/eva-mobility.md §3.5, verified as player scenarios (rule 11): the marker sits exactly
 * where you are actually headed while that is in view, and hugs the screen edge in the right
 * direction the moment it is not.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>Heading exactly where the camera looks (right=up=0, forward>0) lands the marker exactly
 *       at screen centre, on screen.</li>
 *   <li>A real but small lateral offset within the field of view lands on screen, offset toward
 *       the correct side — right stays right, up stays up, never mirrored.</li>
 *   <li>Directly behind the camera (forward negative, no lateral component) is the one genuine
 *       edge case this function must not divide by zero on — still returns a real, finite point.</li>
 *   <li>Behind-and-to-one-side clamps to the screen edge on the correct side, off screen.</li>
 *   <li>A huge lateral component at the edge of view (steep grazing angle) still clamps on
 *       screen, since perspective projection alone would push it far outside the window.</li>
 * </ul>
 */
class ProgradeMarkerTest {

    private static final float WIDTH = 1000f;
    private static final float HEIGHT = 600f;
    private static final float FOV = (float) Math.toRadians(70);
    private static final float TOLERANCE = 0.5f;

    @Test
    void headingExactlyWhereTheCameraLooksLandsDeadCentreOnScreen() {
        var result = ProgradeMarker.project(0, 0, 1, WIDTH, HEIGHT, FOV);
        assertTrue(result.onScreen(), "heading straight ahead should be a real on-screen point");
        assertEquals(WIDTH / 2f, result.x(), TOLERANCE);
        assertEquals(HEIGHT / 2f, result.y(), TOLERANCE);
    }

    @Test
    void aSmallRealLateralOffsetLandsOnTheCorrectSideOnScreen() {
        var right = ProgradeMarker.project(0.3, 0, 1, WIDTH, HEIGHT, FOV);
        assertTrue(right.onScreen());
        assertTrue(right.x() > WIDTH / 2f,
                "drifting to the camera's own right should show on the screen's own right half,"
                        + " not mirrored to the left");

        var up = ProgradeMarker.project(0, 0.3, 1, WIDTH, HEIGHT, FOV);
        assertTrue(up.onScreen());
        assertTrue(up.y() < HEIGHT / 2f,
                "drifting upward should show above screen centre, not below it");
    }

    @Test
    void directlyBehindWithNoLateralComponentIsStillARealFinitePoint() {
        var result = ProgradeMarker.project(0, 0, -1, WIDTH, HEIGHT, FOV);
        assertFalse(result.onScreen(), "directly behind the camera can never be a real on-screen point");
        assertTrue(Float.isFinite(result.x()) && Float.isFinite(result.y()),
                "the zero-lateral-component case divided by zero instead of returning a stable point");
    }

    @Test
    void behindAndToOneSideClampsToTheCorrectScreenEdge() {
        var result = ProgradeMarker.project(1, 0, -1, WIDTH, HEIGHT, FOV);
        assertFalse(result.onScreen());
        assertTrue(result.x() > WIDTH / 2f,
                "drifting behind-and-right showed the marker on the left edge instead of the right");
        assertEquals(HEIGHT / 2f, result.y(), TOLERANCE,
                "no vertical component should not have moved the marker off the horizontal centre line");
    }

    @Test
    void aGrazingAngleWayOutsideTheFieldOfViewStillClampsOnScreen() {
        var result = ProgradeMarker.project(50, 0, 1, WIDTH, HEIGHT, FOV);
        assertFalse(result.onScreen(),
                "a direction far outside the field of view was still reported as a real on-screen point");
        assertTrue(result.x() <= WIDTH && result.x() >= 0,
                "the clamped marker itself must stay within the screen, not merely near it");
    }
}
