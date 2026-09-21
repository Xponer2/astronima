package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.suit.SuitCondition;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code HabitatStandard.BREATHABLE_PPO2_KPA} and {@code SuitCondition.SEAL_BELOW_PPO2_KPA} used
 * to be two independent {@code 16.0} literals — a third copy lives in {@code O2Status}'s own
 * classification band, out of this file list's reach. Both ask the same physiological question
 * ("is the ambient air still good enough to breathe unaided") for two different systems: a
 * habitat is breathable exactly up to the ppO2 where a suit would otherwise have to auto-seal.
 * {@code HabitatStandard} now sources its constant from {@code SuitCondition} instead of
 * hard-coding a second copy, which is what this test actually guards — a mutation that changed
 * one without the other would fail it, where two independent literals could not.
 */
class HabitatSuitSealAgreementTest {

    /** The literal check: they cannot drift apart because there is only one field now. */
    @Test
    void habitatBreathabilityIsSourcedFromTheSuitsOwnSealThreshold() {
        assertTrue(HabitatStandard.BREATHABLE_PPO2_KPA == SuitCondition.SEAL_BELOW_PPO2_KPA,
                "the habitat advancement's oxygen floor must be the same number the suit uses"
                        + " to decide when it has to seal, not a second copy of it");
    }

    /**
     * The behavioural version: a room exactly at the suit's own seal threshold is the same room
     * the habitat standard calls insufficient, and a capable suit standing in it would seal.
     */
    @Test
    void aRoomAtTheSuitsSealThresholdIsExactlyWhereHabitatBreathabilityFails() {
        double justBelowThreshold = SuitCondition.SEAL_BELOW_PPO2_KPA - 0.1;

        assertFalse(HabitatStandard.isBreathableHabitat(true, 27, justBelowThreshold, 101.0, 0.04),
                "just below the suit's own seal point, the room must not count as breathable");
        assertTrue(SuitCondition.isCurrentlySealed(justBelowThreshold, true),
                "and a capable suit standing in that same air must actually seal there");
    }
}
