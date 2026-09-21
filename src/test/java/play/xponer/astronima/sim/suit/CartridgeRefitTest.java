package play.xponer.astronima.sim.suit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins the decision that PLAN.md rule 56 was written about: once the scrubber bay
 * already works, a second cartridge must swap into the worn slot rather than silently
 * doing nothing the way {@code SuitRepairItem#openBench}'s one-time-repair guard did.
 */
class CartridgeRefitTest {

    @Test
    void noSuitWornIsNotThisItemsJob() {
        assertEquals(CartridgeRefit.Decision.NOT_APPLICABLE,
                CartridgeRefit.decide(false, false, false, false));
        // Even a stray "bayWorking=true" with nothing worn must not be actionable.
        assertEquals(CartridgeRefit.Decision.NOT_APPLICABLE,
                CartridgeRefit.decide(false, true, true, true));
    }

    @Test
    void bayStillBrokenLeavesTheRepairBenchToHandleIt() {
        assertEquals(CartridgeRefit.Decision.NOT_APPLICABLE,
                CartridgeRefit.decide(true, false, false, false));
        assertEquals(CartridgeRefit.Decision.NOT_APPLICABLE,
                CartridgeRefit.decide(true, false, true, true));
    }

    @Test
    void bayWorkingWithNoCartridgeFittedSwapsIn() {
        assertEquals(CartridgeRefit.Decision.SWAP,
                CartridgeRefit.decide(true, true, false, false));
    }

    @Test
    void bayWorkingWithASpentCartridgeSwapsIn() {
        assertEquals(CartridgeRefit.Decision.SWAP,
                CartridgeRefit.decide(true, true, true, false));
    }

    @Test
    void bayWorkingWithAFreshCartridgeRefusesToWasteTheHeldOne() {
        assertEquals(CartridgeRefit.Decision.ALREADY_FRESH,
                CartridgeRefit.decide(true, true, true, true));
    }
}
