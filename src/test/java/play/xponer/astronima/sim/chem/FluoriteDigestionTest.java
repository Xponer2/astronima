package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The salt-cake/Bertrand digestion's own maths, independent of any block — see
 *  {@code design/halogens.md} §18 (Part C1). */
class FluoriteDigestionTest {

    /** Computed independently from real formation enthalpies, not read back from the production
     *  constant — real plants need a heated kiln, so this must come out positive. */
    @Test
    void enthalpyMatchesTheRealFormationArithmetic() {
        double expected = (-1434.5 + 2 * -273.3) - (-1228.0 + -814.0);
        assertEquals(expected, FluoriteDigestion.ENTHALPY_KJ_PER_MOL_CAF2, 1e-9);
        assertTrue(FluoriteDigestion.ENTHALPY_KJ_PER_MOL_CAF2 > 0,
                "real HF digestion is endothermic - a plant needs a heated kiln, not a cold mix");
    }

    /** Real 1:2:1 CaF2:HF:CaSO4 ratio, at a full three-mole charge. */
    @Test
    void aFullChargeYieldsTheRealStoichiometricRatio() {
        assertEquals(6.0, FluoriteDigestion.hfMolFrom(3.0), 1e-9);
        assertEquals(3.0, FluoriteDigestion.gypsumMolFrom(3.0), 1e-9);
        assertEquals(3.0, FluoriteDigestion.sulfuricAcidMolRequired(3.0), 1e-9);
    }

    @Test
    void noFeedYieldsNothing() {
        assertEquals(0.0, FluoriteDigestion.hfMolFrom(0.0));
        assertEquals(0.0, FluoriteDigestion.gypsumMolFrom(0.0));
        assertEquals(0.0, FluoriteDigestion.hfMolFrom(-5.0),
                "a nonsense negative feed should not yield negative HF");
        assertEquals(0.0, FluoriteDigestion.gypsumMolFrom(-5.0));
    }

    @Test
    void moreFeedNeverYieldsLess() {
        assertTrue(FluoriteDigestion.hfMolFrom(10.0) > FluoriteDigestion.hfMolFrom(1.0));
        assertTrue(FluoriteDigestion.gypsumMolFrom(10.0) > FluoriteDigestion.gypsumMolFrom(1.0));
    }
}
