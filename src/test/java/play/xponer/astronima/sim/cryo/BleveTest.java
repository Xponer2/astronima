package play.xponer.astronima.sim.cryo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The BLEVE model (design/cryogenics.md §1.4/§6) — real, published flash-fraction arithmetic,
 * checked against hand-worked values rather than trusted from the formula alone.
 */
class BleveTest {

    /** At exactly one atmosphere, the Clausius-Clapeyron relation gives back the substance's own
     *  declared boiling point exactly (ln(1) = 0) — the calibration point the whole curve hangs
     *  off of. */
    @Test
    void saturationTemperatureAtAtmosphericPressureIsTheDeclaredBoilingPoint() {
        for (Cryogen cryogen : Cryogen.values()) {
            assertEquals(cryogen.boilingPointK(),
                    Bleve.saturationTemperatureK(cryogen, Bleve.ATM_KPA), 1e-6,
                    cryogen + ": saturation temperature at 1 atm should equal its boiling point");
        }
    }

    /** Matches the Clausius-Clapeyron relation worked out by hand for a concrete pressure. */
    @Test
    void saturationTemperatureMatchesClausiusClapeyronByHand() {
        double r = 8.314;
        double pressureKPa = 300.0;
        Cryogen ln2 = Cryogen.LN2;

        double invTb = 1.0 / ln2.boilingPointK();
        double term = (r / ln2.latentHeatVaporizationJPerMol()) * Math.log(pressureKPa / Bleve.ATM_KPA);
        double expected = 1.0 / (invTb - term);

        assertEquals(expected, Bleve.saturationTemperatureK(ln2, pressureKPa), 1e-6);
    }

    @Test
    void superheatIsZeroAtAtmosphericPressure() {
        for (Cryogen cryogen : Cryogen.values()) {
            assertEquals(0.0, Bleve.superheatK(cryogen, Bleve.ATM_KPA), 1e-9);
        }
    }

    /** Superheat only ever climbs as pressure climbs — a real vessel building pressure never
     *  becomes *less* superheated. */
    @Test
    void superheatIncreasesMonotonicallyWithPressure() {
        double last = 0.0;
        for (double pressure = Bleve.ATM_KPA; pressure <= CryoVessel.BURST_KPA; pressure += 50.0) {
            double superheat = Bleve.superheatK(Cryogen.LOX, pressure);
            assertTrue(superheat >= last, "superheat should not decrease as pressure rises");
            last = superheat;
        }
    }

    @Test
    void flashFractionIsZeroAtAtmosphericPressure() {
        for (Cryogen cryogen : Cryogen.values()) {
            assertEquals(0.0, Bleve.flashFraction(cryogen, Bleve.ATM_KPA), 1e-9);
        }
    }

    /** The flash fraction stays a real fraction across the whole pressure range this model is
     *  ever asked about, for every cryogen — never negative, never past 1. */
    @Test
    void flashFractionStaysInValidRangeAcrossTheWholeOperatingRange() {
        for (Cryogen cryogen : Cryogen.values()) {
            for (double pressure = Bleve.ATM_KPA; pressure <= CryoVessel.BURST_KPA; pressure += 25.0) {
                double fraction = Bleve.flashFraction(cryogen, pressure);
                assertTrue(fraction >= 0.0 && fraction <= 1.0,
                        cryogen + " at " + pressure + " kPa produced an out-of-range flash"
                                + " fraction: " + fraction);
            }
        }
    }

    /** A tank reading BURST on its gauge but genuinely empty does not explode — the gauge is not
     *  the fuel. */
    @Test
    void explosionEnergyIsZeroWithNoLiquidRegardlessOfPressure() {
        assertEquals(0.0, Bleve.explosionEnergyJ(Cryogen.LN2, CryoVessel.BURST_KPA, 0.0));
    }

    /** Twice the liquid, twice the energy — the flash fraction depends only on pressure, so
     *  energy must scale linearly with the moles available to flash. */
    @Test
    void explosionEnergyScalesLinearlyWithLiquidMoles() {
        double energyFor100 = Bleve.explosionEnergyJ(Cryogen.LOX, CryoVessel.BURST_KPA, 100.0);
        double energyFor200 = Bleve.explosionEnergyJ(Cryogen.LOX, CryoVessel.BURST_KPA, 200.0);

        assertEquals(energyFor100 * 2.0, energyFor200, energyFor100 * 1e-9);
    }

    /** Matches the real TNT energy-density conversion by hand. */
    @Test
    void tntEquivalentMatchesTheRealConversionByHand() {
        double energyJ = 50_000_000.0;
        assertEquals(energyJ / 4.184e6, Bleve.tntEquivalentKg(energyJ), 1e-9);
    }

    @Test
    void explosionPowerIsZeroForZeroEnergy() {
        assertEquals(0.0f, Bleve.explosionPower(0.0));
    }

    /** An absurdly large release is still capped, so no plausible tank content can exceed the
     *  declared maximum in-world blast. */
    @Test
    void explosionPowerIsCappedAtTheDeclaredMaximum() {
        float power = Bleve.explosionPower(1e15);
        assertEquals(Bleve.MAX_EXPLOSION_POWER, power);
    }

    /** Below the cap, more energy always means more blast power, never less. */
    @Test
    void explosionPowerIncreasesWithEnergyBelowTheCap() {
        float smaller = Bleve.explosionPower(1_000_000.0);
        float larger = Bleve.explosionPower(20_000_000.0);
        assertTrue(larger > smaller);
    }
}
