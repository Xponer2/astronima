package play.xponer.astronima.client.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-atlas-redesign.md §9's own test plan: every time->phase function must be
 * continuous and bounded, and the stagger delay must actually depend on the node index — both
 * guarded here against the exact mutations design/astra-atlas-redesign.md §10 names.
 */
class AtlasMotionTest {

    private static final double EPSILON = 1.0e-9;

    /** §10's second mutation: "return a constant delay for every index" must go red against
     *  this - all four nodes appearing at once would read as a single flat pop. */
    @Test
    void staggerDelayGrowsWithNodeIndexRatherThanBeingConstant() {
        double perNode = 0.06;
        double d0 = AtlasMotion.staggerDelaySeconds(0, perNode);
        double d1 = AtlasMotion.staggerDelaySeconds(1, perNode);
        double d2 = AtlasMotion.staggerDelaySeconds(2, perNode);
        double d3 = AtlasMotion.staggerDelaySeconds(3, perNode);
        assertEquals(0.0, d0, EPSILON);
        assertEquals(0.06, d1, EPSILON);
        assertEquals(0.12, d2, EPSILON);
        assertEquals(0.18, d3, EPSILON);
        assertTrue(d0 < d1 && d1 < d2 && d2 < d3, "stagger delay is not strictly increasing with node index");
    }

    /** §10's third mutation: "remove the clamp on the breath amplitude" must go red against
     *  this - at the peak of the cycle the raw value (1 + amplitude) exceeds the legal [0,1]
     *  brightness range and must be clamped back down to exactly 1.0. */
    @Test
    void breathingBrightnessClampsAtThePeakOfEveryCycle() {
        double period = 4.0;
        double amplitude = 0.15;
        double peakTime = period / 4.0; // sin(2*pi*t/period) == 1 here
        double result = AtlasMotion.breathingBrightnessFraction(peakTime, period, amplitude);
        assertEquals(1.0, result, EPSILON, "unclamped brightness at the breath's peak must be capped at 1.0");
    }

    @Test
    void breathingBrightnessStaysLegalAcrossAFullCycle() {
        double period = 4.0;
        double amplitude = 0.15;
        for (int i = 0; i <= 200; i++) {
            double t = period * i / 200.0;
            double value = AtlasMotion.breathingBrightnessFraction(t, period, amplitude);
            assertTrue(value >= 0.0 && value <= 1.0, "breathing brightness left [0,1] at t=" + t + ": " + value);
        }
        // The trough (1 - amplitude) is legal on its own and must NOT be clamped away.
        double troughTime = 3.0 * period / 4.0; // sin == -1
        assertEquals(1.0 - amplitude, AtlasMotion.breathingBrightnessFraction(troughTime, period, amplitude), EPSILON);
    }

    @Test
    void twinkleBrightnessStaysWithinZeroToOne() {
        for (int i = 0; i <= 200; i++) {
            double t = i * 0.037;
            double value = AtlasMotion.twinkleBrightnessFraction(t, 1.4, 2.1);
            assertTrue(value >= 0.0 && value <= 1.0, "twinkle left [0,1] at t=" + t + ": " + value);
        }
    }

    @Test
    void ringRotationWrapsToZeroAtAWholePeriodBoundaryNotTo360() {
        double period = 20.0;
        assertEquals(0.0, AtlasMotion.ringRotationDegrees(0.0, period), EPSILON);
        assertEquals(0.0, AtlasMotion.ringRotationDegrees(period, period), EPSILON,
                "a whole period must wrap back to 0, not read as 360");
        assertEquals(0.0, AtlasMotion.ringRotationDegrees(period * 3, period), EPSILON);
        for (int i = 0; i <= 200; i++) {
            double t = period * i / 200.0;
            double angle = AtlasMotion.ringRotationDegrees(t, period);
            assertTrue(angle >= 0.0 && angle < 360.0, "ring angle left [0,360) at t=" + t + ": " + angle);
        }
    }

    @Test
    void galaxyShearStaysWithinItsOwnMaxAmplitude() {
        double max = 4.0;
        for (int i = 0; i <= 200; i++) {
            double t = 30.0 * i / 200.0;
            double shear = AtlasMotion.galaxyShearDegrees(t, 30.0, max);
            assertTrue(shear >= -max - EPSILON && shear <= max + EPSILON, "galaxy shear exceeded its own amplitude at t=" + t);
        }
    }

    @Test
    void pulsePositionRestartsEachPeriodRatherThanGrowingUnbounded() {
        double period = 2.5;
        assertEquals(0.0, AtlasMotion.pulsePositionFraction(0.0, period), EPSILON);
        assertEquals(0.0, AtlasMotion.pulsePositionFraction(period, period), EPSILON);
        double justBefore = AtlasMotion.pulsePositionFraction(period * 0.999, period);
        assertTrue(justBefore > 0.9 && justBefore < 1.0, "pulse should be near the end of the stroke just before wrapping");
    }

    @Test
    void segmentWanderOffsetStaysWithinItsOwnAmplitude() {
        double amplitude = 1.1;
        for (int index = 0; index < 12; index++) {
            for (int i = 0; i <= 50; i++) {
                double t = i * 0.31;
                double offset = AtlasMotion.segmentWanderOffset(t, index, 1.4, 0.55, amplitude);
                assertTrue(offset >= -amplitude - EPSILON && offset <= amplitude + EPSILON,
                        "segment " + index + " wander exceeded its own amplitude at t=" + t);
            }
        }
    }

    @Test
    void differentSegmentIndicesWanderDifferentlyAtTheSameInstant() {
        double t = 1.23;
        double first = AtlasMotion.segmentWanderOffset(t, 0, 1.4, 0.55, 1.1);
        double other = AtlasMotion.segmentWanderOffset(t, 5, 1.4, 0.55, 1.1);
        assertFalse(Double.compare(first, other) == 0,
                "segments 0 and 5 wander identically at the same instant - the line would move as one rigid "
                        + "piece instead of visibly wandering along its own length");
    }

    @Test
    void refutedShudderIsZeroOutsideItsBriefWindowAndBoundedInside() {
        double period = 6.0;
        double duration = 0.5;
        double amplitude = 1.5;
        // Well clear of any shudder window.
        assertEquals(0.0, AtlasMotion.refutedShudderOffset(period / 2.0, period, duration, amplitude), EPSILON);
        for (int i = 0; i <= 50; i++) {
            double t = duration * i / 50.0; // inside the shudder window, right after a boundary
            double value = AtlasMotion.refutedShudderOffset(t, period, duration, amplitude);
            assertTrue(value >= -amplitude - EPSILON && value <= amplitude + EPSILON,
                    "refuted shudder exceeded its own amplitude at t=" + t);
        }
    }

    @Test
    void bloomScaleStartsAndEndsAtOneAndPeaksAtTheOvershoot() {
        double duration = 0.5;
        double overshoot = 1.25;
        assertEquals(1.0, AtlasMotion.bloomScale(0.0, duration, overshoot), EPSILON);
        assertEquals(overshoot, AtlasMotion.bloomScale(duration / 2.0, duration, overshoot), 1.0e-6);
        assertEquals(1.0, AtlasMotion.bloomScale(duration, duration, overshoot), 1.0e-6);
        // Held at the settled value forever after, not extrapolated past the curve's own domain.
        assertEquals(1.0, AtlasMotion.bloomScale(duration * 5, duration, overshoot), EPSILON);
    }

    @Test
    void rippleProgressClampsAtOneAfterItsDuration() {
        double duration = 0.6;
        assertEquals(0.0, AtlasMotion.rippleProgress(0.0, duration), EPSILON);
        assertEquals(1.0, AtlasMotion.rippleProgress(duration, duration), EPSILON);
        assertEquals(1.0, AtlasMotion.rippleProgress(duration * 4, duration), EPSILON, "ripple progress must clamp, not overshoot past 1.0");
    }

    @Test
    void chargeFractionClampsAtOneAfterItsDuration() {
        double duration = 0.6;
        assertEquals(0.0, AtlasMotion.chargeFraction(0.0, duration), EPSILON);
        assertEquals(1.0, AtlasMotion.chargeFraction(duration, duration), EPSILON);
        assertEquals(1.0, AtlasMotion.chargeFraction(duration * 4, duration), EPSILON);
    }

    @Test
    void stripFlashDecaysToZeroAndStaysThereRatherThanGoingNegative() {
        double duration = 0.5;
        assertEquals(1.0, AtlasMotion.stripFlashFraction(0.0, duration), EPSILON);
        assertEquals(0.0, AtlasMotion.stripFlashFraction(duration, duration), EPSILON);
        assertEquals(0.0, AtlasMotion.stripFlashFraction(duration * 4, duration), EPSILON);
        for (int i = 0; i <= 50; i++) {
            double t = duration * i / 50.0;
            double value = AtlasMotion.stripFlashFraction(t, duration);
            assertTrue(value >= 0.0 && value <= 1.0, "strip flash left [0,1] at t=" + t + ": " + value);
        }
    }

    @Test
    void stillPlayingRespectsBothEnds() {
        assertFalse(AtlasMotion.stillPlaying(-0.01, 0.5));
        assertTrue(AtlasMotion.stillPlaying(0.0, 0.5));
        assertTrue(AtlasMotion.stillPlaying(0.49, 0.5));
        assertFalse(AtlasMotion.stillPlaying(0.5, 0.5));
        assertFalse(AtlasMotion.stillPlaying(1.0, 0.5));
    }
}
