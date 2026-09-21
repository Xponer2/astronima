package play.xponer.astronima.sim.suit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuitTelemetryTest {
    @Test
    void everyFieldSurvivesTheRoundTrip() {
        int packed = SuitTelemetry.pack(73, 12, true, true);
        assertEquals(73, SuitTelemetry.tankPercent(packed));
        assertEquals(12, SuitTelemetry.cartridgePercent(packed));
        assertTrue(SuitTelemetry.isSealed(packed));
        assertTrue(SuitTelemetry.displayWorks(packed));
        assertTrue(SuitTelemetry.isWorn(packed));
    }

    /** The flags must not bleed into the levels, which share the same word. */
    @Test
    void flagsDoNotCorruptLevels() {
        for (boolean sealed : new boolean[] {false, true}) {
            for (boolean display : new boolean[] {false, true}) {
                int packed = SuitTelemetry.pack(100, 100, sealed, display);
                assertEquals(100, SuitTelemetry.tankPercent(packed));
                assertEquals(100, SuitTelemetry.cartridgePercent(packed));
                assertEquals(sealed, SuitTelemetry.isSealed(packed));
                assertEquals(display, SuitTelemetry.displayWorks(packed));
            }
        }
    }

    /**
     * The whole point of the sentinel: "no cartridge fitted" and "cartridge empty"
     * are different emergencies and must not collapse into the same reading.
     */
    @Test
    void nothingFittedIsNotTheSameAsEmpty() {
        int missing = SuitTelemetry.pack(SuitTelemetry.NOT_FITTED, SuitTelemetry.NOT_FITTED, false, true);
        int empty = SuitTelemetry.pack(0, 0, false, true);

        assertFalse(SuitTelemetry.isFitted(SuitTelemetry.tankPercent(missing)));
        assertFalse(SuitTelemetry.isFitted(SuitTelemetry.cartridgePercent(missing)));
        assertTrue(SuitTelemetry.isFitted(SuitTelemetry.tankPercent(empty)));
        assertEquals(0, SuitTelemetry.tankPercent(empty));
    }

    @Test
    void noSuitReportsNothingAtAll() {
        assertFalse(SuitTelemetry.isWorn(SuitTelemetry.ABSENT));
        assertFalse(SuitTelemetry.displayWorks(SuitTelemetry.ABSENT));
    }

    /** A dark display is the absence of information, not a reading of zero. */
    @Test
    void aDarkDisplayIsStillWorn() {
        int packed = SuitTelemetry.pack(50, 50, true, false);
        assertTrue(SuitTelemetry.isWorn(packed));
        assertFalse(SuitTelemetry.displayWorks(packed));
    }

    @Test
    void fractionsConvertToLevels() {
        assertEquals(0, SuitTelemetry.levelOf(0f));
        assertEquals(50, SuitTelemetry.levelOf(0.5f));
        assertEquals(100, SuitTelemetry.levelOf(1f));
        assertEquals(SuitTelemetry.NOT_FITTED, SuitTelemetry.levelOf(-1f));
    }

    @Test
    void outOfRangeLevelsAreClamped() {
        int packed = SuitTelemetry.pack(500, -20, false, false);
        assertEquals(100, SuitTelemetry.tankPercent(packed));
        assertEquals(0, SuitTelemetry.cartridgePercent(packed));
    }
}
