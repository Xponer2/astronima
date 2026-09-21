package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/halogens.md §35 (Part C3's own test plan). Written from that table: the real question is
 * whether the three rates in §31/§32 actually pick the branch they claim to, not just that some
 * number changes.
 */
class CleanroomTest {

    @Test
    void justUnderTargetIsNotPressurized() {
        assertFalse(Cleanroom.isPositivelyPressurized(Cleanroom.TARGET_PRESSURE_KPA - 0.01));
    }

    @Test
    void atTargetIsPressurized() {
        assertTrue(Cleanroom.isPositivelyPressurized(Cleanroom.TARGET_PRESSURE_KPA));
    }

    @Test
    void ordinaryEarthPressureAloneIsNotEnough() {
        assertFalse(Cleanroom.isPositivelyPressurized(GasMixture.EARTH_PRESSURE_KPA),
                "standard atmosphere alone must not already satisfy a POSITIVE margin");
    }

    @Test
    void sealedAndPressurizedRises() {
        double after = Cleanroom.stepCleanliness(0.0, true, true, 1.0);
        assertEquals(Cleanroom.RISE_PER_SECOND, after, 1e-12);
    }

    @Test
    void sealedButNotPressurizedFallsSlowly() {
        double after = Cleanroom.stepCleanliness(1.0, true, false, 1.0);
        assertEquals(1.0 - Cleanroom.IDLE_DECAY_PER_SECOND, after, 1e-12);
    }

    @Test
    void notSealedFallsFast() {
        double after = Cleanroom.stepCleanliness(1.0, false, true, 1.0);
        assertEquals(1.0 - Cleanroom.BREACH_DECAY_PER_SECOND, after, 1e-12,
                "an unsealed room must decay at the fast breach rate even if it somehow reads "
                        + "'pressurized' for one tick");
    }

    @Test
    void breachIsFasterThanIdleDrift() {
        assertTrue(Cleanroom.BREACH_DECAY_PER_SECOND > Cleanroom.IDLE_DECAY_PER_SECOND,
                "a real open door must ruin a room faster than a merely unfiltered sealed one");
    }

    @Test
    void stepCleanlinessClampsAtOneAndZero() {
        assertEquals(1.0, Cleanroom.stepCleanliness(0.999999, true, true, 1_000_000.0), 1e-12);
        assertEquals(0.0, Cleanroom.stepCleanliness(0.000001, false, false, 1_000_000.0), 1e-12);
    }

    @Test
    void chargeFractionAndSwapMirrorScrubbersOwnShape() {
        assertEquals(1.0, Cleanroom.chargeFraction(Cleanroom.HEPA_CAPACITY_MOL), 1e-12);
        assertEquals(0.0, Cleanroom.chargeFraction(0.0), 1e-12);
        assertFalse(Cleanroom.needsSwap(Cleanroom.SWAP_THRESHOLD_MOL + 0.01));
        assertTrue(Cleanroom.needsSwap(Cleanroom.SWAP_THRESHOLD_MOL));
    }

    @Test
    void airToInjectScalesWithTime() {
        assertEquals(Cleanroom.AIR_INJECTION_MOL_PER_S * 2.0, Cleanroom.airToInjectMol(2.0), 1e-12);
    }
}
