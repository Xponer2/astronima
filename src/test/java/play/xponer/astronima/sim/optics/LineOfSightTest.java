package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LineOfSightTest {

    @Test
    void anOpenRayInClearWeatherIsClear() {
        assertTrue(LineOfSight.isClear(false, true));
    }

    @Test
    void aBlockedRayIsNeverClearEvenInClearWeather() {
        assertFalse(LineOfSight.isClear(true, true));
    }

    /** Weather blocks the view even when nothing physically stands in the way — a mutation that
     * turned the AND into an OR would pass an open ray during a storm, which this catches. */
    @Test
    void anOpenRayDuringBadWeatherIsStillNotClear() {
        assertFalse(LineOfSight.isClear(false, false));
    }
}
