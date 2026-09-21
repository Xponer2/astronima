package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/astra-research.md §2b. A required-lens-tier fact per placement, and the
 * honest reachability check built on it — search math (lookedAt/nearest) is untouched by this leaf
 * on purpose, only whether a capture on an out-of-reach object can complete.
 */
class NamedSkyObjectsLensTierTest {

    @Test
    void baseLensReachesOrionNebula() {
        assertTrue(NamedSkyObjects.reachableWithLensTier(
                NamedSkyObjects.ORION_NEBULA, NamedSkyObjects.BASE_LENS_TIER));
    }

    @Test
    void baseLensReachesHelixNebula() {
        assertTrue(NamedSkyObjects.reachableWithLensTier(
                NamedSkyObjects.HELIX_NEBULA, NamedSkyObjects.BASE_LENS_TIER));
    }

    /** The tutorial claim's own two objects (design/astra-research.md §3.3) must both be
     * reachable on a freshly-built telescope, or the very first claim would be uncompletable
     * on the instrument every player starts with — the exact failure this table was designed
     * against. */
    @Test
    void theTutorialClaimsEvidenceIsFullyReachableOnTheBaseLens() {
        assertTrue(NamedSkyObjects.reachableWithLensTier(
                NamedSkyObjects.ORION_NEBULA, NamedSkyObjects.BASE_LENS_TIER));
        assertTrue(NamedSkyObjects.reachableWithLensTier(
                NamedSkyObjects.HELIX_NEBULA, NamedSkyObjects.BASE_LENS_TIER));
    }

    @Test
    void baseLensDoesNotReachPleiades() {
        assertFalse(NamedSkyObjects.reachableWithLensTier(
                NamedSkyObjects.PLEIADES, NamedSkyObjects.BASE_LENS_TIER));
    }

    @Test
    void baseLensDoesNotReachAndromedaGalaxy() {
        assertFalse(NamedSkyObjects.reachableWithLensTier(
                NamedSkyObjects.ANDROMEDA_GALAXY, NamedSkyObjects.BASE_LENS_TIER));
    }

    @Test
    void anUpgradedLensReachesEveryCatalogueObject() {
        int upgraded = NamedSkyObjects.BASE_LENS_TIER + 1;
        for (NamedSkyObjects.Placement placement : NamedSkyObjects.ALL) {
            assertTrue(NamedSkyObjects.reachableWithLensTier(placement, upgraded),
                    placement.target() + " must be reachable with an upgraded lens");
        }
    }

    /** The boundary itself: exactly Pleiades' own required tier reaches it, one below does not —
     * a real cutoff, not a loose "roughly enough" comparison. */
    @Test
    void exactlyTheRequiredTierReachesItOneBelowDoesNot() {
        int required = NamedSkyObjects.PLEIADES.requiredLensTier();
        assertTrue(NamedSkyObjects.reachableWithLensTier(NamedSkyObjects.PLEIADES, required));
        assertFalse(NamedSkyObjects.reachableWithLensTier(NamedSkyObjects.PLEIADES, required - 1));
    }
}
