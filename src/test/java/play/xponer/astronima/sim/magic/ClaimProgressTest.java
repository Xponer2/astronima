package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * design/astra-atlas-redesign-v2.md §4.1's rail state, exhaustively over the real transitions a
 * claim actually goes through — not every combination of the three underlying booleans, since
 * held-without-everything-identified cannot happen by construction (holding requires resolving,
 * which requires every evidence object identified first).
 */
class ClaimProgressTest {

    @Test
    void unstartedWhenNothingCaptured() {
        assertEquals(ClaimProgress.UNSTARTED, ClaimProgress.of(Claims.SAME_ELEMENTS, ResearchState.NONE));
    }

    @Test
    void partialWhenSomeCapturedButNotAllIdentified() {
        ResearchState state = ResearchState.NONE.withCaptured("orion_nebula");
        assertEquals(ClaimProgress.PARTIAL, ClaimProgress.of(Claims.SAME_ELEMENTS, state));
    }

    @Test
    void partialWhenOneIdentifiedAndOtherOnlyCaptured() {
        ResearchState state = ResearchState.NONE
                .withCaptured("orion_nebula").withIdentified("orion_nebula")
                .withCaptured("helix_nebula");
        assertEquals(ClaimProgress.PARTIAL, ClaimProgress.of(Claims.SAME_ELEMENTS, state));
    }

    @Test
    void readyWhenEveryRequiredObjectIsIdentifiedButNotYetResolved() {
        ResearchState state = ResearchState.NONE
                .withCaptured("orion_nebula").withIdentified("orion_nebula")
                .withCaptured("helix_nebula").withIdentified("helix_nebula");
        assertEquals(ClaimProgress.READY, ClaimProgress.of(Claims.SAME_ELEMENTS, state));
    }

    @Test
    void heldOverridesEverythingElseOnceResolved() {
        ResearchState state = ResearchState.NONE
                .withCaptured("orion_nebula").withIdentified("orion_nebula")
                .withCaptured("helix_nebula").withIdentified("helix_nebula")
                .withHeld(Claims.SAME_ELEMENTS.id());
        assertEquals(ClaimProgress.HELD, ClaimProgress.of(Claims.SAME_ELEMENTS, state));
    }

    /** An unrelated object's own progress must not leak into a different claim's reading. */
    @Test
    void anUnrelatedObjectDoesNotCountTowardThisClaim() {
        ResearchState state = ResearchState.NONE.withCaptured("pleiades").withIdentified("pleiades");
        assertEquals(ClaimProgress.UNSTARTED, ClaimProgress.of(Claims.SAME_ELEMENTS, state));
    }
}
