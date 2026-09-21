package play.xponer.astronima.progression;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/codex-disclosure.md §12. Earning, querying and idempotence — the
 * whole state a locked codex block (and, later, a locked Atlas node) reads.
 */
class UnlocksTest {

    @Test
    void startsWithNothingEarned() {
        assertFalse(Unlocks.NONE.has("crafted:astronima:cold_forge"));
    }

    @Test
    void earningAnIdMakesItQueryTrue() {
        Unlocks after = Unlocks.NONE.with("crafted:astronima:cold_forge");
        assertTrue(after.has("crafted:astronima:cold_forge"));
    }

    @Test
    void earningOneIdDoesNotEarnAnother() {
        Unlocks after = Unlocks.NONE.with("crafted:astronima:cold_forge");
        assertFalse(after.has("crafted:astronima:ore_crusher"));
    }

    @Test
    void earningTheSameIdTwiceIsNotObservable() {
        Unlocks once = Unlocks.NONE.with("crafted:astronima:cold_forge");
        Unlocks twice = once.with("crafted:astronima:cold_forge");
        assertEquals(once, twice);
    }

    /**
     * The exact optimisation {@link Unlocks#with} states in its own doc — granting an id the
     * player already has must not allocate a new object, since "the toast fires from the exact
     * call site that grants the unlock" (design/codex-disclosure.md §6) would otherwise need to
     * separately check "did this actually change" before deciding whether to show one.
     */
    @Test
    void earningAnAlreadyEarnedIdReturnsTheSameInstance() {
        Unlocks once = Unlocks.NONE.with("crafted:astronima:cold_forge");
        assertSame(once, once.with("crafted:astronima:cold_forge"));
    }

    @Test
    void earningTwoDifferentIdsKeepsBoth() {
        Unlocks both = Unlocks.NONE
                .with("crafted:astronima:cold_forge")
                .with("studied:sounded-the-rim");
        assertTrue(both.has("crafted:astronima:cold_forge"));
        assertTrue(both.has("studied:sounded-the-rim"));
    }

    @Test
    void theOriginalInstanceIsNeverMutated() {
        Unlocks before = Unlocks.NONE;
        Unlocks after = before.with("crafted:astronima:cold_forge");
        assertFalse(before.has("crafted:astronima:cold_forge"),
                "with() must return a new value, not mutate the receiver");
        assertTrue(after.has("crafted:astronima:cold_forge"));
    }
}
