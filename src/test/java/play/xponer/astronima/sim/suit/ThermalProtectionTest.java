package play.xponer.astronima.sim.suit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThermalProtectionTest {
    @Test
    void ordinaryRoomTemperatureIsNotAThreat() {
        assertEquals(ThermalProtection.Exposure.NONE, ThermalProtection.classify(20));
        assertFalse(ThermalProtection.isStressful(20),
                "a comfortable cabin must not wear the thermal layer");
    }

    /** Both directions kill, and the model has to treat them symmetrically. */
    @Test
    void coldAndHotAreBothExposures() {
        assertEquals(ThermalProtection.Exposure.STRESSFUL, ThermalProtection.classify(0));
        assertEquals(ThermalProtection.Exposure.STRESSFUL, ThermalProtection.classify(50));
        assertEquals(ThermalProtection.Exposure.SEVERE, ThermalProtection.classify(-40));
        assertEquals(ThermalProtection.Exposure.SEVERE, ThermalProtection.classify(90));
    }

    /**
     * The surprising case, and the reason this class has a long comment: vacuum has no
     * temperature, but an unprotected body in it radiates heat away with nothing
     * replacing it. It has to come out severe.
     */
    @Test
    void vacuumIsSevereExposure() {
        assertEquals(ThermalProtection.Exposure.SEVERE,
                ThermalProtection.classify(ThermalProtection.vacuumEquivalentCelsius()));
    }

    @Test
    void theThresholdsAreTheBoundaries() {
        assertEquals(ThermalProtection.Exposure.NONE,
                ThermalProtection.classify(ThermalProtection.COLD_STRESS_C));
        assertEquals(ThermalProtection.Exposure.NONE,
                ThermalProtection.classify(ThermalProtection.HOT_STRESS_C));
        assertTrue(ThermalProtection.isStressful(ThermalProtection.COLD_STRESS_C - 0.1));
        assertTrue(ThermalProtection.isStressful(ThermalProtection.HOT_STRESS_C + 0.1));
    }

    /** Exposure has to worsen monotonically, or a colder room could read as safer. */
    @Test
    void colderIsNeverSaferThanCold() {
        ThermalProtection.Exposure previous = ThermalProtection.Exposure.NONE;
        for (double celsius = 5; celsius > -60; celsius -= 1) {
            ThermalProtection.Exposure current = ThermalProtection.classify(celsius);
            assertTrue(current.ordinal() >= previous.ordinal(),
                    celsius + " C read as less dangerous than the step before it");
            previous = current;
        }
    }
}
