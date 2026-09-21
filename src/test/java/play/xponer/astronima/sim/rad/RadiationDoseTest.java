package play.xponer.astronima.sim.rad;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Gamma dose-rate physics and accumulation (design/radiation.md §1/§5) — every claim checked
 * against a hand-worked value, not just the formula calling itself back.
 */
class RadiationDoseTest {

    @Test
    void noSourceNoFlareIsExactlyZero() {
        assertEquals(0.0, RadiationDose.fromPointSource(0.0, 5.0, true));
        assertEquals(0.0, RadiationDose.fromFlare(0.0, true));
    }

    /** The real inverse-square law, checked at several distances by hand. */
    @Test
    void pointSourceFallsOffAsInverseSquare() {
        double ref = RadiationDose.RTG_REFERENCE_SV_PER_H_AT_1_BLOCK;
        assertEquals(ref, RadiationDose.fromPointSource(ref, 1.0, true), ref * 1e-9);
        assertEquals(ref / 4.0, RadiationDose.fromPointSource(ref, 2.0, true), ref * 1e-9);
        assertEquals(ref / 16.0, RadiationDose.fromPointSource(ref, 4.0, true), ref * 1e-9);
        assertEquals(ref / 64.0, RadiationDose.fromPointSource(ref, 8.0, true), ref * 1e-9);
    }

    /** Any solid block on the line is a total block, at any distance — design/radiation.md
     *  §1.1's own claim that shielding here is binary, not a gradient. */
    @Test
    void anySolidBlockOnTheLineIsExactlyZeroRegardlessOfDistance() {
        double ref = RadiationDose.RTG_REFERENCE_SV_PER_H_AT_1_BLOCK;
        for (double distance : new double[] {1.0, 2.0, 8.0, 50.0}) {
            assertEquals(0.0, RadiationDose.fromPointSource(ref, distance, false),
                    "distance " + distance + " should still be fully blocked");
        }
    }

    @Test
    void flareAtPeakIntensityWithClearSkyMatchesTheDeclaredPeakExactly() {
        assertEquals(RadiationDose.FLARE_PEAK_SV_PER_H, RadiationDose.fromFlare(1.0, true), 1e-9);
    }

    @Test
    void flareAtPeakIntensityWithAnyRoofIsExactlyZero() {
        assertEquals(0.0, RadiationDose.fromFlare(1.0, false));
    }

    /** Mid-ramp intensity scales linearly, matching FlareSchedule's own ramp/decay shape. */
    @Test
    void flareIntensityScalesLinearlyWithTheSchedulesOwnIntensity() {
        double half = RadiationDose.fromFlare(0.5, true);
        assertEquals(RadiationDose.FLARE_PEAK_SV_PER_H * 0.5, half, 1e-9);
        double quarter = RadiationDose.fromFlare(0.25, true);
        assertEquals(RadiationDose.FLARE_PEAK_SV_PER_H * 0.25, quarter, 1e-9);
    }

    /** Matches the declared accumulation formula by hand for a steady rate over real time. */
    @Test
    void doseAccumulationMatchesTheDeclaredFormulaByHand() {
        double rate = 2.0; // Sv/h
        double dt = 10.0; // seconds
        double expected = 0.0 + (rate / 3600.0) * dt - RadiationDose.RECOVERY_SV_PER_S * dt;
        assertEquals(expected, RadiationDose.stepDose(0.0, rate, dt), 1e-12);
    }

    @Test
    void doseNeverGoesNegative() {
        double dose = RadiationDose.stepDose(0.0, 0.0, 100.0);
        assertEquals(0.0, dose);
        // A huge recovery-only step from a tiny starting dose should clamp, not go negative.
        double small = RadiationDose.stepDose(1e-9, 0.0, 3600.0);
        assertTrue(small >= 0.0);
    }

    @Test
    void recoveryWithZeroRateOnlyEverDecreases() {
        double dose = 0.5;
        double next = RadiationDose.stepDose(dose, 0.0, 60.0);
        assertTrue(next < dose, "with no source, dose should fall");
        assertTrue(next >= 0.0);
    }

    /** Real ARS thresholds, checked on both sides of each boundary. */
    @Test
    void severityBoundariesLandInTheRealClinicalBands() {
        assertEquals(RadiationDose.Severity.NONE, RadiationDose.Severity.classify(0.0));
        assertEquals(RadiationDose.Severity.NONE, RadiationDose.Severity.classify(0.249));
        assertEquals(RadiationDose.Severity.MILD, RadiationDose.Severity.classify(0.25));
        assertEquals(RadiationDose.Severity.MILD, RadiationDose.Severity.classify(0.999));
        assertEquals(RadiationDose.Severity.SEVERE, RadiationDose.Severity.classify(1.0));
        assertEquals(RadiationDose.Severity.SEVERE, RadiationDose.Severity.classify(5.999));
        assertEquals(RadiationDose.Severity.CRITICAL, RadiationDose.Severity.classify(6.0));
        assertEquals(RadiationDose.Severity.CRITICAL, RadiationDose.Severity.classify(1000.0));
    }
}
