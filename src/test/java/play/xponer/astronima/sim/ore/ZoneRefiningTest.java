package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Zone refining's own segregation/yield maths, independent of any block — see
 *  {@code design/halogens.md} §11. */
class ZoneRefiningTest {

    /** Pfann's own formula reduces to exactly {@code k} at the very start of the purified rod
     *  ({@code x = 0}) — a clean, sourced sanity check rather than an invented ratio. */
    @Test
    void concentrationRatioAtStartEqualsK() {
        assertEquals(ZoneRefining.SEGREGATION_COEFFICIENT_IRON,
                ZoneRefining.concentrationRatio(0.0), 1e-12);
    }

    /** The real point of favourable segregation: even at the far end of the purified length, the
     *  impurity concentration is still a tiny fraction of what it started at - a single pass
     *  purifies essentially the whole rod, not just the leading edge. */
    @Test
    void concentrationStaysNearKAcrossTheWholePurifiedLength() {
        double atFarEnd = ZoneRefining.concentrationRatio(1.0 - ZoneRefining.ZONE_LENGTH_FRACTION);
        assertTrue(atFarEnd < 1e-4,
                "even at the far end of the purified length, real iron segregation should leave"
                        + " concentration far below the feed - was " + atFarEnd);
        assertTrue(atFarEnd > ZoneRefining.SEGREGATION_COEFFICIENT_IRON,
                "concentration should still creep up somewhat moving away from x=0, never stay"
                        + " exactly flat");
    }

    /** Real yield fraction, floored to a whole item count - the same shape
     *  {@code TitaniumReduction.titaniumItemsPerCharge} already uses. */
    @Test
    void wafersPerBatchMatchesTheRealYieldFraction() {
        assertEquals(9, ZoneRefining.wafersPerBatch(10));
        assertEquals((int) Math.floor(20 * ZoneRefining.YIELD_FRACTION),
                ZoneRefining.wafersPerBatch(20));
    }

    @Test
    void noFeedYieldsNoWafers() {
        assertEquals(0, ZoneRefining.wafersPerBatch(0));
        assertEquals(0, ZoneRefining.wafersPerBatch(-5));
    }

    @Test
    void moreFeedNeverYieldsFewerWafers() {
        int small = ZoneRefining.wafersPerBatch(10);
        int large = ZoneRefining.wafersPerBatch(100);
        assertTrue(large > small, "ten times the silicon should never yield fewer wafers");
    }
}
