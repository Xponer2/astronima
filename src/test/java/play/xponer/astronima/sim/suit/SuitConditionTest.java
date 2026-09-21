package play.xponer.astronima.sim.suit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link SuitCondition#isCurrentlySealed} is the fact barotrauma mitigation and the suit HUD's
 * seal lamp both depend on: whether the visor is closed right now. Written after a real bug
 * where both instead asked {@code SuitLoadout.isSealed}, a capability check with no ambient
 * dependence at all — which answered "sealed" for a fully repaired, fully tanked suit standing
 * in a room with perfectly breathable air, visor open the whole time.
 */
class SuitConditionTest {

    /** The row the old code got wrong: capable of holding pressure, but nothing to hold it against. */
    @Test
    void aCapableSuitInBreathableAirIsNotSealed() {
        assertFalse(SuitCondition.isCurrentlySealed(21.0, true),
                "a repaired, tanked suit standing in normal air must read as unsealed — nobody"
                        + " keeps a visor shut in air they can breathe, and a sudden decompression"
                        + " at that moment has to hurt them exactly as if they owned no suit");
    }

    @Test
    void aCapableSuitInThinAirIsSealed() {
        assertTrue(SuitCondition.isCurrentlySealed(10.0, true),
                "ambient oxygen below the threshold with a capable suit must seal");
    }

    @Test
    void anIncapableSuitNeverSealsEvenInVacuum() {
        assertFalse(SuitCondition.isCurrentlySealed(0.0, false),
                "a cracked helmet or broken tank mount cannot seal no matter how thin the air is");
    }

    @Test
    void theThresholdItselfDoesNotSeal() {
        assertFalse(SuitCondition.isCurrentlySealed(16.0, true),
                "exactly at the threshold should read as still-breathable, matching the < used"
                        + " everywhere else this threshold is checked");
    }
}
