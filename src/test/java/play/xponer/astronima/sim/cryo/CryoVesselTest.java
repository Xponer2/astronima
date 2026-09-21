package play.xponer.astronima.sim.cryo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * This phase's own pressure rating, deliberately independent of
 * {@link play.xponer.astronima.sim.pipe.PressureVessel} (design/cryogenics.md §1.3, rule 46).
 */
class CryoVesselTest {

    @Test
    void belowWorkingPressureIsNominal() {
        assertEquals(CryoVessel.Condition.NOMINAL, CryoVessel.classify(CryoVessel.WORKING_KPA - 1.0));
    }

    @Test
    void atWorkingPressureIsOverpressure() {
        assertEquals(CryoVessel.Condition.OVERPRESSURE, CryoVessel.classify(CryoVessel.WORKING_KPA));
    }

    @Test
    void betweenWorkingAndBurstIsOverpressure() {
        double midpoint = (CryoVessel.WORKING_KPA + CryoVessel.BURST_KPA) / 2.0;
        assertEquals(CryoVessel.Condition.OVERPRESSURE, CryoVessel.classify(midpoint));
    }

    @Test
    void atOrAboveBurstPressureIsBurst() {
        assertEquals(CryoVessel.Condition.BURST, CryoVessel.classify(CryoVessel.BURST_KPA));
        assertEquals(CryoVessel.Condition.BURST, CryoVessel.classify(CryoVessel.BURST_KPA + 500.0));
    }

    @Test
    void gaugeIsZeroAtZeroPressureAndClampedAtOneAtOrAboveWorking() {
        assertEquals(0.0, CryoVessel.gauge(0.0));
        assertEquals(1.0, CryoVessel.gauge(CryoVessel.WORKING_KPA));
        assertEquals(1.0, CryoVessel.gauge(CryoVessel.BURST_KPA * 10));
    }

    /** The real declared constant must stay below every cryogen's own critical pressure — the
     *  structural premise the whole BLEVE model rests on. */
    @Test
    void theDeclaredBurstPressureStaysBelowEveryCriticalPressure() {
        assertTrue(CryoVessel.belowEveryCriticalPressure());
    }

    /** Mutation check (rule 12): a burst pressure above nitrogen's real critical pressure
     *  (3395.8 kPa) must fail the guard — proving it actually reads the value rather than
     *  always returning true. */
    @Test
    void aBurstPressureAboveNitrogensCriticalPressureFailsTheGuard() {
        assertFalse(CryoVessel.belowEveryCriticalPressure(4000.0));
    }

    /** And a plainly safe, low burst pressure passes it, so the guard is not simply inverted. */
    @Test
    void aVeryLowBurstPressurePassesTheGuard() {
        assertTrue(CryoVessel.belowEveryCriticalPressure(50.0));
    }

    /**
     * Ties {@link CryoVessel#BURST_KPA} to {@link Bleve}'s Clausius-Clapeyron curve directly:
     * every cryogen's saturation temperature at the real burst pressure must stay below its own
     * critical temperature, or a "burst" tank would already be supercritical and the flash-
     * fraction model would not apply.
     */
    @Test
    void everyCryogensSaturationTemperatureAtBurstStaysBelowItsCriticalTemperature() {
        for (Cryogen cryogen : Cryogen.values()) {
            double tSat = Bleve.saturationTemperatureK(cryogen, CryoVessel.BURST_KPA);
            assertTrue(tSat < cryogen.criticalTemperatureK(),
                    cryogen + ": saturation temperature at burst (" + tSat
                            + " K) should stay below its critical temperature ("
                            + cryogen.criticalTemperatureK() + " K)");
        }
    }
}
