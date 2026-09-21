package play.xponer.astronima.sim.machine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Written from the enumeration in design/machine-io.md rather than from the code, so the
 * rows include the ones that would send the player to fix the wrong thing.
 *
 * <p>The reported complaint behind all of this: <em>"if you take the item out the progress
 * is kept but stops"</em>. Every test here is about telling that apart from a fault.
 */
class WorkStateTest {

    /** The reported case. Taking the feed out is starvation, not a jam and not a fault. */
    @Test
    void takingTheFeedOutReadsAsStarvationRatherThanAJam() {
        WorkState state = WorkState.of(false, true, false);
        assertEquals(WorkState.STARVED, state);
        assertTrue(state.isHolding(), "a machine with nothing to do is not working");
        assertTrue(state.remedy().toLowerCase().contains("feed"),
                "the remedy has to point at the feed slot: " + state.remedy());
    }

    /**
     * An empty machine whose product slot also happens to be full still says "no feed".
     *
     * <p>This is the row that matters most and the one a naive implementation gets wrong:
     * with nothing in the feed there is no batch to be blocked, and reporting "product
     * full" sends the player to tidy an output that is not the problem.
     */
    @Test
    void anEmptyMachineBlamesTheFeedAndNotTheFullProductSlot() {
        assertEquals(WorkState.STARVED, WorkState.of(false, false, false));
    }

    /** Fed but with nowhere to put the result: a different stall, a different remedy. */
    @Test
    void aFullProductSlotIsItsOwnStallWithItsOwnRemedy() {
        WorkState blocked = WorkState.of(true, false, false);
        assertEquals(WorkState.BLOCKED, blocked);
        assertTrue(blocked.isHolding());
        assertNotEquals(WorkState.STARVED.remedy(), blocked.remedy(),
                "the two stalls need opposite actions and must not share a remedy");
    }

    /** Cranking and creeping are both working, and the player can tell which they get. */
    @Test
    void crankingIsDistinguishableFromLeavingItToItself() {
        WorkState cranking = WorkState.of(true, true, true);
        WorkState creeping = WorkState.of(true, true, false);
        assertEquals(WorkState.CRANKING, cranking);
        assertEquals(WorkState.CREEPING, creeping);
        assertTrue(cranking.isWorking() && creeping.isWorking());
        assertNotEquals(cranking.label(), creeping.label(),
                "if both read the same, the handle looks like it does nothing");
    }

    /** Working and holding are exact opposites; nothing may be neither or both. */
    @Test
    void everyStateIsEitherWorkingOrHoldingAndSaysSomethingUseful() {
        for (WorkState state : WorkState.values()) {
            assertNotEquals(state.isWorking(), state.isHolding(),
                    state + " is both working and holding, or neither");
            assertFalse(state.label().isBlank(), state + " has no label to draw");
            assertFalse(state.remedy().isBlank(), state + " tells the player nothing to do");
        }
    }

    /** A ruined workpiece is not starvation: more metal will not fix a cracked billet. */
    @Test
    void aRuinedWorkpieceIsNotConfusedWithAnEmptyFeed() {
        assertTrue(WorkState.SPOILED.isHolding());
        assertNotEquals(WorkState.STARVED.remedy(), WorkState.SPOILED.remedy());
        assertTrue(WorkState.SPOILED.remedy().toLowerCase().contains("crack"),
                "the remedy has to say the piece itself is the problem: "
                        + WorkState.SPOILED.remedy());
    }
}
