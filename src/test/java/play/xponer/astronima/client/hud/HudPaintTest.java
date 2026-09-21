package play.xponer.astronima.client.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudPaintTest {
    @Test
    void cornersChamferInwardAndReachZero() {
        assertEquals(2, HudPaint.cornerInset(0, 3), "the outermost row is inset most");
        assertEquals(1, HudPaint.cornerInset(1, 3));
        assertEquals(0, HudPaint.cornerInset(2, 3), "and the chamfer must end");
        assertEquals(0, HudPaint.cornerInset(9, 3), "rows past the corner are flush");
    }

    @Test
    void shadingKeepsAlphaAndStaysInRange() {
        int colour = 0x80336699;
        assertEquals(0x80, HudPaint.shade(colour, 1.5f) >>> 24, "alpha must survive shading");
        int bright = HudPaint.shade(0xFFFFFFFF, 4f);
        assertEquals(0xFFFFFFFF, bright, "over-bright must clamp rather than wrap");
        assertEquals(0xFF000000, HudPaint.shade(0xFF336699, 0f));
    }

    @Test
    void mixingMovesBetweenTheEnds() {
        assertEquals(0xFF000000, HudPaint.mix(0xFF000000, 0xFFFFFFFF, 0f));
        assertEquals(0xFFFFFFFF, HudPaint.mix(0xFF000000, 0xFFFFFFFF, 1f));
        int mid = HudPaint.mix(0xFF000000, 0xFFFFFFFF, 0.5f);
        assertTrue((mid & 0xFF) > 100 && (mid & 0xFF) < 160, "halfway should be mid grey");
    }

    @Test
    void alphaCanBeReplacedWithoutTouchingColour() {
        assertEquals(0x40336699, HudPaint.withAlpha(0xFF336699, 0x40));
        assertEquals(0xFF336699, HudPaint.withAlpha(0x00336699, 999), "alpha clamps");
    }

    // ----------------------------------------------------------------- smoothing

    /**
     * Exponential smoothing never mathematically arrives, so two things have to hold:
     * it is visually there quickly, and it eventually snaps exactly. A bar that sits
     * forever at 99.9 % would never read as full.
     */
    @Test
    void smoothingIsVisuallyThereWithinASecondAndAHalf() {
        float value = 0;
        for (int frame = 0; frame < 100; frame++) {
            value = HudPaint.approach(value, 1f, 1 / 60f, 0.25f);
        }
        assertTrue(value > 0.99f, "should be indistinguishable from full, got " + value);
    }

    @Test
    void smoothingEventuallySnapsExactlyToTheTarget() {
        float value = 0;
        for (int frame = 0; frame < 600; frame++) {
            value = HudPaint.approach(value, 1f, 1 / 60f, 0.25f);
        }
        assertEquals(1f, value, "it must land on the target, not near it");
    }

    /**
     * The reason the frame time is folded in: a gauge must not glide at a different
     * speed on a faster machine.
     */
    @Test
    void smoothingIsFramerateIndependent() {
        float slow = 0;
        for (int frame = 0; frame < 30; frame++) {
            slow = HudPaint.approach(slow, 1f, 1 / 30f, 0.5f);
        }
        float fast = 0;
        for (int frame = 0; frame < 120; frame++) {
            fast = HudPaint.approach(fast, 1f, 1 / 120f, 0.5f);
        }
        assertEquals(slow, fast, 0.02f, "one second of glide is one second either way");
    }

    @Test
    void aZeroResponseSnapsImmediately() {
        assertEquals(5f, HudPaint.approach(0f, 5f, 1 / 60f, 0f));
    }

    @Test
    void smoothingHandlesFallingValuesToo() {
        float value = 1f;
        for (int frame = 0; frame < 600; frame++) {
            value = HudPaint.approach(value, 0f, 1 / 60f, 0.25f);
        }
        assertEquals(0f, value, "falling values must reach zero, not hover above it");
    }

    // ------------------------------------------------------------------- gauges

    /**
     * A trace reading must light something. A bar that shows nothing at 2 % is
     * indistinguishable from a bar that is broken, which for a gas readout is the
     * difference between "a little methane" and "no methane".
     */
    @Test
    void aTraceAmountAlwaysLightsOneSegment() {
        assertEquals(1, HudPaint.litSegments(0.02f, 10));
        assertEquals(0, HudPaint.litSegments(0f, 10), "but nothing must show as nothing");
    }

    @Test
    void segmentsFillProportionally() {
        assertEquals(5, HudPaint.litSegments(0.5f, 10));
        assertEquals(10, HudPaint.litSegments(1f, 10));
        assertEquals(10, HudPaint.litSegments(2f, 10), "over-full clamps");
    }

    @Test
    void thresholdMarkersLandInsideTheBar() {
        assertEquals(0, HudPaint.markerOffset(0, 100, 60));
        assertEquals(30, HudPaint.markerOffset(50, 100, 60));
        assertEquals(60, HudPaint.markerOffset(100, 100, 60));
        assertEquals(60, HudPaint.markerOffset(500, 100, 60), "beyond scale clamps to the end");
        assertEquals(0, HudPaint.markerOffset(50, 0, 60), "a zero scale must not divide by zero");
    }

    // ------------------------------------------------------------------- needle

    /**
     * design/presentation.md §2: the needle's overshoot *is* the readout of an unstable process,
     * so the mod's own declared damping ratio must actually produce one, not merely glide.
     */
    @Test
    void theDeclaredDampingRatioOvershootsAStepChange() {
        float position = 0f;
        float velocity = 0f;
        float peak = 0f;
        for (int frame = 0; frame < 180; frame++) {
            var state = HudPaint.springStep(position, velocity, 1f, 1 / 60f);
            position = state.position();
            velocity = state.velocity();
            peak = Math.max(peak, position);
        }
        assertTrue(peak > 1.05f, "an underdamped needle must swing past its target, peaked at " + peak);
    }

    @Test
    void theNeedleSettlesAtRestOnTheTargetGivenTime() {
        float position = 0f;
        float velocity = 0f;
        for (int frame = 0; frame < 1200; frame++) {
            var state = HudPaint.springStep(position, velocity, 1f, 1 / 60f);
            position = state.position();
            velocity = state.velocity();
        }
        assertEquals(1f, position, 0.01f, "must settle on the target, not orbit it forever");
        assertEquals(0f, velocity, 0.01f, "and stop moving once it has arrived");
    }

    @Test
    void criticalDampingReachesTargetWithoutOvershoot() {
        float position = 0f;
        float velocity = 0f;
        float peak = 0f;
        for (int frame = 0; frame < 300; frame++) {
            var state = HudPaint.springStep(position, velocity, 1f, 1 / 60f, 2.0f, 1.0f);
            position = state.position();
            velocity = state.velocity();
            peak = Math.max(peak, position);
        }
        assertTrue(peak <= 1.001f, "a critically damped needle must not swing past its target, peaked at " + peak);
    }

    @Test
    void aNeedleAlreadyAtRestOnTargetStaysThere() {
        var state = HudPaint.springStep(1f, 0f, 1f, 1 / 60f);
        assertEquals(1f, state.position(), 1e-6f);
        assertEquals(0f, state.velocity(), 1e-6f);
    }

    @Test
    void zeroDeltaTimeLeavesTheNeedleUnmoved() {
        var state = HudPaint.springStep(0.3f, 0.2f, 1f, 0f);
        assertEquals(0.3f, state.position());
        assertEquals(0.2f, state.velocity());
    }
}
