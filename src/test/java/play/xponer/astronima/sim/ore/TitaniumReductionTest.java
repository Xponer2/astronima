package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The FFC-Cambridge reduction's own maths, independent of any block — see
 *  {@code design/titanium-reduction.md} §6. */
class TitaniumReductionTest {

    /** Computed independently from delta-G and Faraday's constant, not read back from the
     *  production constant, and checked against aluminium's own equivalent (design doc §2's
     *  own "notably lower" claim). */
    @Test
    void decompositionVoltsMatchesTheRealThermodynamics() {
        double expected = 944_700.0 / (4.0 * 96_485.0);
        assertEquals(expected, TitaniumReduction.DECOMPOSITION_VOLTS, 1e-9);
        assertTrue(TitaniumReduction.DECOMPOSITION_VOLTS < 2.73,
                "titanium's real decomposition potential should read below aluminium's own"
                        + " ~2.73 V - the design doc's own point that titanium's difficulty is"
                        + " not raw voltage");
    }

    /** Real stoichiometry: titanium is the lighter atom, so the mass yield is well under 100%. */
    @Test
    void massYieldMatchesTheRealMolarMassRatio() {
        double expected = 1000.0 * (47.867 / 79.866);
        assertEquals(expected, TitaniumReduction.titaniumGramsFrom(1000.0), 1e-6);
        assertTrue(TitaniumReduction.titaniumGramsFrom(1000.0) < 1000.0,
                "titanium out should weigh less than the titania it came from - real mass is"
                        + " never created by a reduction");
    }

    @Test
    void noFeedYieldsNoTitanium() {
        assertEquals(0.0, TitaniumReduction.titaniumGramsFrom(0.0));
        assertEquals(0.0, TitaniumReduction.titaniumGramsFrom(-5.0),
                "a nonsense negative feed should not yield negative titanium");
    }

    @Test
    void moreFeedNeverYieldsLessTitanium() {
        double small = TitaniumReduction.titaniumGramsFrom(500.0);
        double large = TitaniumReduction.titaniumGramsFrom(5000.0);
        assertTrue(large > small, "ten times the titania should never yield less titanium");
    }
}
