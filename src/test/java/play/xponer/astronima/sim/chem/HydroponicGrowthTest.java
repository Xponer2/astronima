package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HydroponicGrowthTest {

    @Test
    void allThreeRealConditionsAreRequiredTogether() {
        assertTrue(HydroponicGrowth.favorable(0.5, 1.0, 1.0));
        assertFalse(HydroponicGrowth.favorable(0, 1.0, 1.0), "no real sunlight");
        assertFalse(HydroponicGrowth.favorable(0.5, 0, 1.0), "no real room CO2");
        assertFalse(HydroponicGrowth.favorable(0.5, 1.0, 0), "no real room water vapour");
    }

    /** <em>"There's a little CO2 in the room, but not a whole growth tick's worth - does it grow
     *  on the shortfall, quietly rationing real chemistry?"</em> */
    @Test
    void aPartialCo2SupplyIsNotFavorable() {
        assertTrue(HydroponicGrowth.favorable(0.5, HydroponicGrowth.CO2_PER_GROWTH_MOL, 1.0),
                "exactly enough should be favorable");
        assertFalse(HydroponicGrowth.favorable(0.5, HydroponicGrowth.CO2_PER_GROWTH_MOL * 0.5, 1.0),
                "half a growth tick's worth should not be");
    }

    @Test
    void growthAdvancesOneStageAtATimeAndClampsAtMature() {
        assertEquals(1, HydroponicGrowth.grown(0));
        assertEquals(2, HydroponicGrowth.grown(1));
        assertEquals(3, HydroponicGrowth.grown(2));
        assertEquals(3, HydroponicGrowth.grown(3), "already mature - a growth hit is not a skipped stage");
    }

    @Test
    void maturityIsGatedOnMaxAge() {
        assertFalse(HydroponicGrowth.isMature(0));
        assertFalse(HydroponicGrowth.isMature(2));
        assertTrue(HydroponicGrowth.isMature(HydroponicGrowth.MAX_AGE));
    }

    /** <em>"I picked the mature leaves - is the plant gone, or does it keep growing?"</em> */
    @Test
    void theRealHarvestedAgeIsBelowMaturityNotZeroOrRemoval() {
        assertTrue(HydroponicGrowth.HARVESTED_AGE > 0,
                "the real plant survives its own harvest - age 0 would be indistinguishable from"
                        + " a freshly-planted seedling");
        assertTrue(HydroponicGrowth.HARVESTED_AGE < HydroponicGrowth.MAX_AGE,
                "a harvested plant has real regrowing left to do");
    }

    @Test
    void oxygenReleasedMatchesCarbonDioxideSpentOneToOne() {
        assertEquals(HydroponicGrowth.CO2_PER_GROWTH_MOL, HydroponicGrowth.O2_PER_GROWTH_MOL, 1e-9,
                "real photosynthesis is 1:1 CO2 in to O2 out, the same ratio Photosynthesis uses"
                        + " at bottle scale");
    }

    @Test
    void flareThreatensOnlyAtOrAboveTheRealThreshold() {
        assertFalse(HydroponicGrowth.flareThreatens(0.0));
        assertFalse(HydroponicGrowth.flareThreatens(HydroponicGrowth.FLARE_THREAT_THRESHOLD - 0.01));
        assertTrue(HydroponicGrowth.flareThreatens(HydroponicGrowth.FLARE_THREAT_THRESHOLD));
        assertTrue(HydroponicGrowth.flareThreatens(1.0));
    }
}
