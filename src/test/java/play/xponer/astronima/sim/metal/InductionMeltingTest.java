package play.xponer.astronima.sim.metal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The furnace's own real thermodynamics — see design/induction-furnace.md §6. */
class InductionMeltingTest {

    /** Computed independently from the real constants, not read back from the production
     *  method. */
    @Test
    void ironEnergyMatchesTheRealFormula() {
        double expected = 1.0 * (449.0 * (1811.0 - 293.0) + 247_000.0);
        assertEquals(expected, InductionMelting.ironEnergyJoules(1.0), 1e-6);
    }

    /** Neither term is a no-op fold — zeroing either one changes the total. */
    @Test
    void bothSensibleAndLatentHeatContribute() {
        double both = InductionMelting.energyJoules(1.0, 449.0, 1811.0, 247_000.0, 293.0);
        double sensibleOnly = InductionMelting.energyJoules(1.0, 449.0, 1811.0, 0.0, 293.0);
        double latentOnly = InductionMelting.energyJoules(1.0, 0.0, 1811.0, 247_000.0, 293.0);

        assertTrue(sensibleOnly < both, "removing the latent heat term should lower the total");
        assertTrue(latentOnly < both, "removing the sensible heat term should lower the total");
        assertTrue(sensibleOnly > 0, "sensible heat alone should still be real energy");
        assertTrue(latentOnly > 0, "latent heat alone should still be real energy");
    }

    @Test
    void noMassNeedsNoEnergy() {
        assertEquals(0.0, InductionMelting.ironEnergyJoules(0.0));
        assertEquals(0.0, InductionMelting.ironEnergyJoules(-3.0),
                "a nonsense negative mass should not yield negative energy");
    }

    @Test
    void moreMassNeverCostsLessEnergy() {
        double small = InductionMelting.ironEnergyJoules(1.0);
        double large = InductionMelting.ironEnergyJoules(10.0);
        assertTrue(large > small, "ten times the metal should never cost less energy to melt");
    }

    /**
     * The design doc's own headline comparison: melting already-reduced iron should cost an
     * order of magnitude less than titanium's real ~30 kWh/kg reduction (design/
     * titanium-reduction.md), since melting is a far smaller job than reducing an oxide.
     */
    @Test
    void ironMeltingCostsAnOrderOfMagnitudeLessThanTitaniumReduction() {
        double ironKWhPerKg = InductionMelting.ironEnergyJoules(1.0) / 3_600_000.0;
        double titaniumKWhPerKgApprox = 30.0;

        assertTrue(ironKWhPerKg < titaniumKWhPerKgApprox / 10.0,
                "iron melting (" + ironKWhPerKg + " kWh/kg) should read well below a tenth of"
                        + " titanium's real reduction cost");
    }
}
