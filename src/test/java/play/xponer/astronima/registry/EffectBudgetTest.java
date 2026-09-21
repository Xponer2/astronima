package play.xponer.astronima.registry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/presentation.md §7's particle budget guard: an emitter with no declared ceiling, or one
 * above the per-emitter budget — "a mod that models six gases must not spend its frame time on
 * sprites" (§3.1), made a fact about the source rather than a hope about the frame rate.
 */
class EffectBudgetTest {

    @Test
    void everyEmitterDeclaresAPositiveCeiling() {
        assertFalse(Particles.ALL.isEmpty(), "the published set itself is empty - nothing to "
                + "check, which defeats the point of having one (rule 29)");
        for (Particles.Emitter emitter : Particles.ALL) {
            assertTrue(emitter.maxPerSecondAtZero() > 0,
                    emitter.name() + " declares no positive rate ceiling");
        }
    }

    @Test
    void noEmitterExceedsThePerEmitterBudget() {
        for (Particles.Emitter emitter : Particles.ALL) {
            assertTrue(emitter.maxPerSecondAtZero() <= Particles.MAX_PER_EMITTER_PER_SECOND,
                    emitter.name() + " claims " + emitter.maxPerSecondAtZero()
                            + "/s at distance zero, over the " + Particles.MAX_PER_EMITTER_PER_SECOND
                            + "/s per-emitter budget");
        }
    }

    @Test
    void everyEmitterDeclaresWhatItReads() {
        for (Particles.Emitter emitter : Particles.ALL) {
            assertFalse(emitter.reads().isBlank(),
                    emitter.name() + " declares no reading - an emitter with nothing named for "
                            + "EffectSourceTest to hold it to is decoration wearing a citation");
        }
    }
}
