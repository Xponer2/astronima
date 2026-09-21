package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/astra-research-m1.md §3. Same shape as {@code UnlocksTest} — this
 * record is deliberately built the same way {@code progression.Unlocks} already is.
 */
class ResearchStateTest {

    @Test
    void startsWithNothing() {
        assertFalse(ResearchState.NONE.captured("orion_nebula"));
        assertFalse(ResearchState.NONE.holds("same-elements"));
        assertFalse(ResearchState.NONE.identified("sun"));
        assertFalse(ResearchState.NONE.wasRefuted("same-elements|sun"));
        assertFalse(ResearchState.NONE.opened("spectroscopy"));
    }

    @Test
    void capturingAnObjectMakesItQueryTrue() {
        ResearchState after = ResearchState.NONE.withCaptured("orion_nebula");
        assertTrue(after.captured("orion_nebula"));
    }

    @Test
    void capturingOneObjectDoesNotCaptureAnother() {
        ResearchState after = ResearchState.NONE.withCaptured("orion_nebula");
        assertFalse(after.captured("helix_nebula"));
    }

    @Test
    void capturingTheSameObjectTwiceReturnsTheSameInstance() {
        ResearchState once = ResearchState.NONE.withCaptured("orion_nebula");
        assertSame(once, once.withCaptured("orion_nebula"));
    }

    @Test
    void holdingAClaimMakesItQueryTrue() {
        ResearchState after = ResearchState.NONE.withHeld("same-elements");
        assertTrue(after.holds("same-elements"));
    }

    @Test
    void holdingOneClaimDoesNotHoldAnother() {
        ResearchState after = ResearchState.NONE.withHeld("same-elements");
        assertFalse(after.holds("forbidden-vacuum"));
    }

    @Test
    void holdingTheSameClaimTwiceIsNotObservable() {
        ResearchState once = ResearchState.NONE.withHeld("same-elements");
        ResearchState twice = once.withHeld("same-elements");
        assertEquals(once, twice);
    }

    @Test
    void holdingAnAlreadyHeldClaimReturnsTheSameInstance() {
        ResearchState once = ResearchState.NONE.withHeld("same-elements");
        assertSame(once, once.withHeld("same-elements"));
    }

    @Test
    void revokingAHeldClaimUnholdsIt() {
        ResearchState held = ResearchState.NONE.withHeld("same-elements");
        ResearchState revoked = held.withoutHeld("same-elements");
        assertFalse(revoked.holds("same-elements"));
    }

    @Test
    void revokingAClaimThatWasNeverHeldReturnsTheSameInstance() {
        assertSame(ResearchState.NONE, ResearchState.NONE.withoutHeld("same-elements"));
    }

    @Test
    void revokingOneClaimDoesNotTouchAnother() {
        ResearchState both = ResearchState.NONE.withHeld("same-elements").withHeld("forbidden-vacuum");
        ResearchState after = both.withoutHeld("same-elements");
        assertFalse(after.holds("same-elements"));
        assertTrue(after.holds("forbidden-vacuum"));
    }

    @Test
    void identifyingAnObjectMakesItQueryTrue() {
        ResearchState after = ResearchState.NONE.withIdentified("sun");
        assertTrue(after.identified("sun"));
    }

    @Test
    void identifyingTheSameObjectTwiceReturnsTheSameInstance() {
        ResearchState once = ResearchState.NONE.withIdentified("sun");
        assertSame(once, once.withIdentified("sun"));
    }

    @Test
    void refutingACombinationMakesItQueryTrue() {
        ResearchState after = ResearchState.NONE.withRefuted("same-elements|orion_nebula");
        assertTrue(after.wasRefuted("same-elements|orion_nebula"));
    }

    @Test
    void refutingTheSameCombinationTwiceReturnsTheSameInstance() {
        ResearchState once = ResearchState.NONE.withRefuted("same-elements|orion_nebula");
        assertSame(once, once.withRefuted("same-elements|orion_nebula"));
    }

    /** A refuted mark never disappears (§3.2) — nothing in this record's own API removes one. */
    @Test
    void heldIdentifiedAndRefutedAreIndependent() {
        ResearchState state = ResearchState.NONE
                .withHeld("same-elements")
                .withIdentified("sun")
                .withRefuted("forbidden-vacuum|sun");
        assertEquals(Set.of("same-elements"), state.heldClaims());
        assertEquals(Set.of("sun"), state.identifiedObjects());
        assertEquals(Set.of("forbidden-vacuum|sun"), state.refutedCombinations());
    }

    /** design/astra-research.md §2a — cartography opens a branch, and a branch can be open with
     * nothing held in it yet, the same "known, not yet resolved" shape captured/identified
     * already have for a single object. */
    @Test
    void openingABranchMakesItQueryTrue() {
        ResearchState after = ResearchState.NONE.withOpened("spectroscopy");
        assertTrue(after.opened("spectroscopy"));
    }

    @Test
    void openingOneBranchDoesNotOpenAnother() {
        ResearchState after = ResearchState.NONE.withOpened("spectroscopy");
        assertFalse(after.opened("orbital-mechanics"));
    }

    @Test
    void openingTheSameBranchTwiceReturnsTheSameInstance() {
        ResearchState once = ResearchState.NONE.withOpened("spectroscopy");
        assertSame(once, once.withOpened("spectroscopy"));
    }

    @Test
    void openedBranchesAreIndependentOfEveryOtherField() {
        ResearchState state = ResearchState.NONE
                .withHeld("same-elements")
                .withOpened("spectroscopy");
        assertEquals(Set.of("same-elements"), state.heldClaims());
        assertEquals(Set.of("spectroscopy"), state.openedBranches());
    }

    @Test
    void theOriginalInstanceIsNeverMutated() {
        ResearchState before = ResearchState.NONE;
        ResearchState after = before.withHeld("same-elements");
        assertFalse(before.holds("same-elements"),
                "withHeld() must return a new value, not mutate the receiver");
        assertTrue(after.holds("same-elements"));
    }
}
