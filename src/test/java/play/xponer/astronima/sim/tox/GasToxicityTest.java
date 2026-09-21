package play.xponer.astronima.sim.tox;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Gas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GasToxicityTest {
    @Test
    void coDoseAccumulatesUnderExposureAndClearsInCleanAir() {
        double dose = 0;
        // 0.5 kPa CO for five minutes: a serious but survivable exposure.
        for (int i = 0; i < 300; i++) {
            dose = GasToxicity.stepCoDose(dose, 0.5, 1.0);
        }
        assertTrue(dose > 0.3 && dose < 0.6, "5 min at 0.5 kPa should be MILD-to-SEVERE, was " + dose);
        assertEquals(GasToxicity.CoStatus.MILD, GasToxicity.CoStatus.classify(0.3));

        // Clean air clears it, slowly (about 20 minutes from saturation).
        double cleared = dose;
        for (int i = 0; i < 1200; i++) {
            cleared = GasToxicity.stepCoDose(cleared, 0.0, 1.0);
        }
        assertEquals(0.0, cleared, 1e-9, "20 minutes of clean air should fully clear");
    }

    @Test
    void coDoseSaturatesAtOne() {
        double dose = 0;
        for (int i = 0; i < 10_000; i++) {
            dose = GasToxicity.stepCoDose(dose, 5.0, 1.0);
        }
        assertEquals(1.0, dose, 1e-9);
    }

    @Test
    void h2sSmellWarningComesFarBelowHarm() {
        assertEquals(GasToxicity.Severity.NONE, GasToxicity.acute(Gas.HYDROGEN_SULFIDE, 0.001));
        assertEquals(GasToxicity.Severity.TRACE_WARNING, GasToxicity.acute(Gas.HYDROGEN_SULFIDE, 0.005));
        assertEquals(GasToxicity.Severity.IRRITATION, GasToxicity.acute(Gas.HYDROGEN_SULFIDE, 0.05));
        assertEquals(GasToxicity.Severity.DAMAGE, GasToxicity.acute(Gas.HYDROGEN_SULFIDE, 0.2));
        assertEquals(GasToxicity.Severity.SEVERE, GasToxicity.acute(Gas.HYDROGEN_SULFIDE, 0.6));
    }

    @Test
    void irritantsHaveNoTraceWarning() {
        assertEquals(GasToxicity.Severity.NONE, GasToxicity.acute(Gas.SULFUR_DIOXIDE, 0.01));
        assertEquals(GasToxicity.Severity.IRRITATION, GasToxicity.acute(Gas.SULFUR_DIOXIDE, 0.1));
        assertEquals(GasToxicity.Severity.DAMAGE, GasToxicity.acute(Gas.AMMONIA, 0.6));
        assertEquals(GasToxicity.Severity.NONE, GasToxicity.acute(Gas.METHANE, 50.0),
                "methane is an asphyxiant, not an acute toxin");
    }
}
