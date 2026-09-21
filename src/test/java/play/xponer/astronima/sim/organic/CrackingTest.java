package play.xponer.astronima.sim.organic;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Gas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrackingTest {

    @Test
    void massIsConserved() {
        Cracking.Yield yield = Cracking.crack(Cracking.CHARGE_GRAMS);
        double outGrams = yield.ethyleneMol() * Gas.ETHYLENE.molarMassKgPerMol() * 1000.0
                + yield.methaneMol() * Gas.METHANE.molarMassKgPerMol() * 1000.0;
        assertEquals(Cracking.CHARGE_GRAMS, outGrams, 1e-6);
    }

    @Test
    void mostOfTheChargeComesOffAsEthylene() {
        Cracking.Yield yield = Cracking.crack(Cracking.CHARGE_GRAMS);
        double ethyleneGrams = yield.ethyleneMol() * Gas.ETHYLENE.molarMassKgPerMol() * 1000.0;
        double methaneGrams = yield.methaneMol() * Gas.METHANE.molarMassKgPerMol() * 1000.0;
        assertTrue(ethyleneGrams > methaneGrams,
                "the tower's whole point is that ethylene is the majority product");
    }

    @Test
    void noChargeYieldsNothing() {
        Cracking.Yield yield = Cracking.crack(0);
        assertEquals(0, yield.ethyleneMol());
        assertEquals(0, yield.methaneMol());
    }

    @Test
    void theSplitFractionsSumToWhole() {
        assertEquals(1.0, Cracking.ETHYLENE_MASS_FRACTION + Cracking.METHANE_MASS_FRACTION, 1e-9);
    }
}
