package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelescopeSearchTest {

    private static final double EPS = 1.0e-9;

    @Test
    void deadCentreIsFullCloseness() {
        assertEquals(1.0, TelescopeSearch.closeness(0.0, 4.0), EPS);
    }

    @Test
    void exactlyAtToleranceIsZero() {
        assertEquals(0.0, TelescopeSearch.closeness(4.0, 4.0), EPS);
    }

    @Test
    void twiceTheToleranceAwayIsNegativeOne() {
        assertEquals(-1.0, TelescopeSearch.closeness(8.0, 4.0), EPS);
    }

    @Test
    void onTargetIsTrueOnlyAtOrInsideTheBoundary() {
        assertTrue(TelescopeSearch.isOnTarget(0.0));
        assertTrue(TelescopeSearch.isOnTarget(0.3));
        assertFalse(TelescopeSearch.isOnTarget(-0.0001));
    }

    @Test
    void holdingOnTargetAccumulates() {
        assertEquals(6, TelescopeSearch.advanceHold(5, true));
    }

    /** The exact fix for the old flow's silent all-or-nothing gate: a single tick of drift must
     * wipe the hold, not merely pause it — proven by a mutation that returned the count unchanged
     * on drift, which this test catches immediately. */
    @Test
    void driftingOffTargetForEvenOneTickResetsTheHoldToZero() {
        assertEquals(0, TelescopeSearch.advanceHold(59, false));
    }

    @Test
    void captureCompletesExactlyAtTheLockThreshold() {
        assertFalse(TelescopeSearch.isCaptureComplete(TelescopeSearch.LOCK_TICKS - 1));
        assertTrue(TelescopeSearch.isCaptureComplete(TelescopeSearch.LOCK_TICKS));
    }
}
