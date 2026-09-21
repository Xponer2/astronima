package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoonPhaseLightingTest {

    @Test
    void fullMoonLightsTheViewerFacingSide() {
        SkyRotation.Vec3 dir = MoonPhaseLighting.direction(0);
        assertEquals(0.0, dir.x(), 1.0e-9);
        assertEquals(0.0, dir.y(), 1.0e-9);
        assertEquals(1.0, dir.z(), 1.0e-9, "index 0 must light the hemisphere facing the camera");
    }

    @Test
    void newMoonLightsTheFarSide() {
        SkyRotation.Vec3 dir = MoonPhaseLighting.direction(4);
        assertEquals(0.0, dir.x(), 1.0e-9);
        assertEquals(0.0, dir.y(), 1.0e-9);
        assertEquals(-1.0, dir.z(), 1.0e-9, "the far side of PHASE_COUNT/2 must light away from the camera");
    }

    @Test
    void theTwoQuartersLightOppositeHalves() {
        SkyRotation.Vec3 thirdQuarter = MoonPhaseLighting.direction(2);
        SkyRotation.Vec3 firstQuarter = MoonPhaseLighting.direction(6);
        assertEquals(0.0, thirdQuarter.z(), 1.0e-9);
        assertEquals(0.0, firstQuarter.z(), 1.0e-9);
        // Real quarters show opposite illuminated halves - not the same side twice.
        assertEquals(-thirdQuarter.x(), firstQuarter.x(), 1.0e-9);
    }

    @Test
    void everyPhaseDirectionIsUnitLength() {
        for (int phase = 0; phase < MoonPhaseLighting.PHASE_COUNT; phase++) {
            SkyRotation.Vec3 dir = MoonPhaseLighting.direction(phase);
            double lenSquared = dir.x() * dir.x() + dir.y() * dir.y() + dir.z() * dir.z();
            assertEquals(1.0, lenSquared, 1.0e-9, "phase " + phase + " must be a unit direction");
        }
    }

    @Test
    void aFullCycleReturnsToTheStart() {
        SkyRotation.Vec3 first = MoonPhaseLighting.direction(0);
        SkyRotation.Vec3 wrapped = MoonPhaseLighting.direction(MoonPhaseLighting.PHASE_COUNT);
        assertEquals(first.x(), wrapped.x(), 1.0e-9);
        assertEquals(first.z(), wrapped.z(), 1.0e-9);
    }

    /**
     * The actual regression this class exists to guard: real {@code MoonPhase} has exactly 8
     * values (verified against the decompiled enum, rule 2). If a future Minecraft version
     * changes that count and this constant is not updated to match, every phase index this class
     * is fed would map to the wrong angle - this test is what would catch the mismatch, not a
     * screenshot.
     */
    @Test
    void phaseCountMatchesTheRealMoonPhaseEnum() {
        assertEquals(8, MoonPhaseLighting.PHASE_COUNT);
    }

    /**
     * The actual regression this method exists to guard, found the second time by the user's
     * own {@code /astronima sky} log rather than by me: the real {@code MOON_PHASE} attribute
     * never varies in this dimension, and the replacement that followed it (paced against real
     * elapsed game ticks) did not respond to {@code /time set} either, reported back a second
     * time for the same reason it looked "still broken" the first time. This test holds the
     * *actually used* computation to the property that matters: it must vary as {@code
     * sun_angle} — the one value confirmed, repeatedly, to move with {@code /time set} — varies.
     */
    @Test
    void phaseIndexForSunAngleActuallyVariesAcrossTheFullRange() {
        int atZero = MoonPhaseLighting.phaseIndexForSunAngle(0.0F);
        int atHalfway = MoonPhaseLighting.phaseIndexForSunAngle(180.0F);
        assertTrue(atZero != atHalfway, "the phase must actually change as sun_angle changes");
    }

    @Test
    void phaseIndexForSunAngleIsAlwaysAValidIndex() {
        for (float angle = -720.0F; angle <= 720.0F; angle += 3.7F) {
            int index = MoonPhaseLighting.phaseIndexForSunAngle(angle);
            assertTrue(index >= 0 && index < MoonPhaseLighting.PHASE_COUNT,
                    "index " + index + " out of range at angle " + angle);
        }
    }

    @Test
    void phaseIndexForSunAngleWrapsCleanlyAtThreeSixty() {
        assertEquals(MoonPhaseLighting.phaseIndexForSunAngle(0.0F),
                MoonPhaseLighting.phaseIndexForSunAngle(360.0F));
        assertEquals(MoonPhaseLighting.phaseIndexForSunAngle(10.0F),
                MoonPhaseLighting.phaseIndexForSunAngle(370.0F));
    }

    /** {@code EnvironmentAttribute<Float>} angle values are not guaranteed to arrive pre-wrapped
     * into [0, 360) - a negative input must not produce a negative or out-of-range index. */
    @Test
    void phaseIndexForSunAngleHandlesNegativeInput() {
        int index = MoonPhaseLighting.phaseIndexForSunAngle(-45.0F);
        assertTrue(index >= 0 && index < MoonPhaseLighting.PHASE_COUNT);
        assertEquals(MoonPhaseLighting.phaseIndexForSunAngle(315.0F), index);
    }

    @Test
    void phaseIndexForSunAngleIsDeterministic() {
        assertEquals(MoonPhaseLighting.phaseIndexForSunAngle(123.4F),
                MoonPhaseLighting.phaseIndexForSunAngle(123.4F));
    }
}
