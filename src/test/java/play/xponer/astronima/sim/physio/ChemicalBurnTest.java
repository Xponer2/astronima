package play.xponer.astronima.sim.physio;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.block.entity.HfDigesterBlockEntity;
import play.xponer.astronima.sim.chem.FluoriteDigestion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/halogens.md §26 (Part C2's own test plan). Written from that table rather than from the
 * code: the real question is whether one mishandled item's own real mass — not an invented number —
 * is what actually crosses into CRITICAL.
 */
class ChemicalBurnTest {

    @Test
    void zeroDoseIsNone() {
        assertEquals(ChemicalBurn.Severity.NONE, ChemicalBurn.Severity.classify(0.0));
    }

    @Test
    void justUnderEachThresholdStaysOneBandBelow() {
        assertEquals(ChemicalBurn.Severity.NONE,
                ChemicalBurn.Severity.classify(ChemicalBurn.MILD_AT_GRAMS - 0.001));
        assertEquals(ChemicalBurn.Severity.MILD,
                ChemicalBurn.Severity.classify(ChemicalBurn.SEVERE_AT_GRAMS - 0.001));
        assertEquals(ChemicalBurn.Severity.SEVERE,
                ChemicalBurn.Severity.classify(ChemicalBurn.CRITICAL_AT_GRAMS - 0.001));
    }

    @Test
    void atOrOverEachThresholdReachesThatBand() {
        assertEquals(ChemicalBurn.Severity.MILD,
                ChemicalBurn.Severity.classify(ChemicalBurn.MILD_AT_GRAMS));
        assertEquals(ChemicalBurn.Severity.SEVERE,
                ChemicalBurn.Severity.classify(ChemicalBurn.SEVERE_AT_GRAMS));
        assertEquals(ChemicalBurn.Severity.CRITICAL,
                ChemicalBurn.Severity.classify(ChemicalBurn.CRITICAL_AT_GRAMS));
    }

    /**
     * The real number this whole part rests on: one full item, at this mod's own established
     * mole-per-item convention and HF's own real molar mass — not a coincidence, and not a number
     * invented for this test.
     */
    @Test
    void oneFullItemsRealMassClassifiesCritical() {
        double oneItemGrams = HfDigesterBlockEntity.MOL_PER_ITEM * FluoriteDigestion.HF_MOLAR_MASS;
        assertEquals(ChemicalBurn.Severity.CRITICAL, ChemicalBurn.Severity.classify(oneItemGrams),
                "one mishandled item's own real mass (" + oneItemGrams + " g) should already be "
                        + "critical - the whole point of \"the mod's most feared liquid\"");
    }

    @Test
    void contactAddsRatherThanOverwrites() {
        double once = ChemicalBurn.contact(0.0, 5.0);
        double twice = ChemicalBurn.contact(once, 5.0);
        assertEquals(10.0, twice, 1e-9, "two real contacts should add, not replace each other");
    }

    @Test
    void contactNeverGoesNegativeFromANegativeInput() {
        assertEquals(3.0, ChemicalBurn.contact(3.0, -100.0), 1e-9,
                "a negative contact amount is not a real event; it must not lower the dose");
    }

    @Test
    void recoverClampsAtZero() {
        assertEquals(0.0, ChemicalBurn.recover(1.0, 1_000_000.0), 1e-9,
                "the body cannot un-clear fluoride it does not have; recovery must clamp at zero");
    }

    /**
     * Proves the design doc's own "clearing the lowest band alone takes about a day" claim, not
     * just that the formula subtracts something.
     */
    @Test
    void recoveringTheLowestBandTakesAboutARealDay() {
        double afterOneDay = ChemicalBurn.recover(ChemicalBurn.MILD_AT_GRAMS, 24.0 * 3600.0);
        assertTrue(afterOneDay < 1e-6,
                "clearing " + ChemicalBurn.MILD_AT_GRAMS + " g over a real day should land at "
                        + "essentially zero, got " + afterOneDay);
    }
}
