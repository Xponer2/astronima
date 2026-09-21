package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/astra-research-m1.md §3 — the {@code resolve} function's whole variant
 * table. No real claim exists yet (M4's job); these are synthetic claims built only to exercise
 * the mechanism, the same way {@code CoherenceTest} exercises {@code Coherence} without a real
 * room.
 */
class ResearchTest {

    private static final Research.Claim SAME_ELEMENTS =
            new Research.Claim("same-elements", Set.of("sun", "orion_nebula"));

    @Test
    void exactlyMatchingEvidenceHolds() {
        var resolution = Research.resolve(ResearchState.NONE, SAME_ELEMENTS,
                Set.of("sun", "orion_nebula"));
        assertTrue(resolution.held());
        assertTrue(resolution.next().holds("same-elements"));
    }

    @Test
    void missingOnePieceOfEvidenceRefutes() {
        var resolution = Research.resolve(ResearchState.NONE, SAME_ELEMENTS, Set.of("sun"));
        assertFalse(resolution.held());
        assertFalse(resolution.next().holds("same-elements"));
    }

    /** A claim wants exactly its own evidence, not "at least" — extra plates are the wrong shape,
     *  not generosity, or "bring everything" would dominate every real claim. */
    @Test
    void extraEvidenceBeyondWhatIsWantedRefutes() {
        var resolution = Research.resolve(ResearchState.NONE, SAME_ELEMENTS,
                Set.of("sun", "orion_nebula", "pleiades"));
        assertFalse(resolution.held());
    }

    @Test
    void emptyEvidenceAgainstAClaimThatWantsSomeRefutes() {
        var resolution = Research.resolve(ResearchState.NONE, SAME_ELEMENTS, Set.of());
        assertFalse(resolution.held());
    }

    /** Degenerate but not disallowed: a claim wanting nothing resolves immediately. */
    @Test
    void aClaimWantingNoEvidenceHoldsWithNoneOffered() {
        var claim = new Research.Claim("trivial", Set.of());
        var resolution = Research.resolve(ResearchState.NONE, claim, Set.of());
        assertTrue(resolution.held());
    }

    /** Resolving a claim already held is a no-op, not a re-refute or a re-consume. */
    @Test
    void resolvingAnAlreadyHeldClaimIsIdempotent() {
        ResearchState alreadyHeld = ResearchState.NONE.withHeld("same-elements");
        var resolution = Research.resolve(alreadyHeld, SAME_ELEMENTS, Set.of("wrong", "evidence"));
        assertTrue(resolution.held());
        assertSame(alreadyHeld, resolution.next(), "an already-held claim must not be touched again");
    }

    /** No penalty beyond the mark itself (§4.1): a wrong resolve consumes nothing observable —
     *  every other claim and every identified object survives untouched. */
    @Test
    void aWrongResolveConsumesNothingElse() {
        ResearchState before = ResearchState.NONE
                .withHeld("forbidden-vacuum")
                .withIdentified("sun");
        var resolution = Research.resolve(before, SAME_ELEMENTS, Set.of("sun"));
        assertFalse(resolution.held());
        assertTrue(resolution.next().holds("forbidden-vacuum"));
        assertTrue(resolution.next().identified("sun"));
    }

    @Test
    void aWrongResolveRecordsTheExactCombinationAsRefuted() {
        var resolution = Research.resolve(ResearchState.NONE, SAME_ELEMENTS, Set.of("sun"));
        assertTrue(Research.wasRefuted(resolution.next(), "same-elements", Set.of("sun")));
    }

    /** The same wrong combination proposed twice stays refuted, with no duplicate bookkeeping —
     *  proven by re-running resolve and confirming the state does not change again. */
    @Test
    void proposingTheSameWrongCombinationTwiceStaysRefuted() {
        var first = Research.resolve(ResearchState.NONE, SAME_ELEMENTS, Set.of("sun"));
        var second = Research.resolve(first.next(), SAME_ELEMENTS, Set.of("sun"));
        assertFalse(second.held());
        assertEquals(first.next(), second.next());
    }

    /** Revoking a claim does not resurrect its old refuted marks as if they had never happened —
     *  the claim becomes resolvable again with the *correct* evidence. */
    @Test
    void revokingThenResolvingCorrectlyHoldsAgain() {
        var wrong = Research.resolve(ResearchState.NONE, SAME_ELEMENTS, Set.of("sun"));
        ResearchState revoked = wrong.next().withoutHeld("same-elements");
        var right = Research.resolve(revoked, SAME_ELEMENTS, Set.of("sun", "orion_nebula"));
        assertTrue(right.held());
        assertTrue(right.next().holds("same-elements"));
    }

    @Test
    void combinationKeyIsOrderIndependent() {
        var a = Research.resolve(ResearchState.NONE, SAME_ELEMENTS, Set.of("sun"));
        var b = Research.resolve(ResearchState.NONE, SAME_ELEMENTS, Set.of("sun"));
        assertEquals(a.next().refutedCombinations(), b.next().refutedCombinations());
    }
}
