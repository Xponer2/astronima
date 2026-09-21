package play.xponer.astronima.sim.storage;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The data cell's own real manifest maths, independent of any item — see
 *  {@code design/data-cells.md} §4. */
class DataLedgerTest {

    /** Real, sourced figures: memory_ram's own 8 bytes ({@code wire/MemoryLogic.ADDRESS_BITS}),
     *  a real binary kilobyte for the slot count, and vanilla's own stack size as the base tier. */
    @Test
    void slotCapacityAndBaseTierMatchTheRealNumbers() {
        assertEquals(8, DataLedger.BYTES_PER_TYPE);
        assertEquals(1024, DataLedger.TIER_1_BYTES);
        assertEquals(128, DataLedger.SLOT_CAPACITY);
        assertEquals(64, DataLedger.ITEMS_PER_SLOT_TIERS[0]);
        assertArrayEquals(new int[] {64, 128, 256, 512, 1024}, DataLedger.ITEMS_PER_SLOT_TIERS);
    }

    @Test
    void aFreshLedgerStartsAtTheBaseTierAndEmpty() {
        DataLedger ledger = DataLedger.empty();
        assertEquals(64, ledger.itemsPerSlot());
        assertEquals(0, ledger.typesUsed());
        assertEquals(0, ledger.slotsUsed());
        assertEquals(0, ledger.totalItems());
    }

    /** The core new rule: real count consumes capacity, not just distinct type — 64 of one item
     *  is one slot, exactly one item more must cost a second. */
    @Test
    void sixtyFourItemsIsOneSlotSixtyFiveIsTwo() {
        DataLedger sixtyFour = DataLedger.empty().withAdded("astronima:hull_plate", 64,
                DataLedger.SLOT_CAPACITY);
        assertEquals(1, sixtyFour.slotsUsed());

        DataLedger sixtyFive = DataLedger.empty().withAdded("astronima:hull_plate", 65,
                DataLedger.SLOT_CAPACITY);
        assertEquals(2, sixtyFive.slotsUsed());
    }

    @Test
    void twoDifferentTypesAlwaysCostSeparateSlots() {
        DataLedger ledger = DataLedger.empty()
                .withAdded("astronima:hull_plate", 1, DataLedger.SLOT_CAPACITY)
                .withAdded("astronima:metal_billet", 1, DataLedger.SLOT_CAPACITY);
        assertEquals(2, ledger.typesUsed());
        assertEquals(2, ledger.slotsUsed());
    }

    @Test
    void growingAnExistingTypePastAMultipleCostsANewSlot() {
        DataLedger ledger = DataLedger.empty()
                .withAdded("astronima:hull_plate", 64, DataLedger.SLOT_CAPACITY);
        assertEquals(1, ledger.slotsUsed());
        DataLedger grown = ledger.withAdded("astronima:hull_plate", 1, DataLedger.SLOT_CAPACITY);
        assertEquals(2, grown.slotsUsed());
        assertEquals(65, grown.countOf("astronima:hull_plate"));
    }

    /** A real, sourced number a mutation can be checked against (rule 12): the slot budget, not
     *  raw type count, is what a full cell actually runs out of. */
    @Test
    void additionRefusedOnceTheRealSlotBudgetIsExhausted() {
        DataLedger full = DataLedger.empty();
        for (int i = 0; i < DataLedger.SLOT_CAPACITY; i++) {
            full = full.withAdded("astronima:item_" + i, 64, DataLedger.SLOT_CAPACITY);
        }
        assertEquals(DataLedger.SLOT_CAPACITY, full.slotsUsed());

        DataLedger attempt = full.withAdded("astronima:one_more", 1, DataLedger.SLOT_CAPACITY);
        assertSame(full, attempt, "a new type needing a slot the budget does not have must be"
                + " refused, unchanged");

        // Growing an already-full type's own count past its current slot's own 64 must be
        // refused too, exactly the same way - the budget is real slots, not "already listed".
        DataLedger growAttempt = full.withAdded("astronima:item_0", 1, DataLedger.SLOT_CAPACITY);
        assertSame(full, growAttempt, "growing past a slot boundary at full capacity must be"
                + " refused the same way a new type is");
    }

    @Test
    void removingDownToZeroDropsTheEntryAndFreesItsSlots() {
        DataLedger ledger = DataLedger.empty()
                .withAdded("astronima:hull_plate", 65, DataLedger.SLOT_CAPACITY)
                .withRemoved("astronima:hull_plate", 65);
        assertEquals(0, ledger.typesUsed());
        assertEquals(0, ledger.slotsUsed());
    }

    @Test
    void removingPartwayCanFreeASlotWithoutLosingTheRest() {
        DataLedger ledger = DataLedger.empty()
                .withAdded("astronima:hull_plate", 65, DataLedger.SLOT_CAPACITY);
        assertEquals(2, ledger.slotsUsed());
        DataLedger shrunk = ledger.withRemoved("astronima:hull_plate", 1);
        assertEquals(64, shrunk.countOf("astronima:hull_plate"));
        assertEquals(1, shrunk.slotsUsed());
    }

    @Test
    void removingAnUnlistedTypeDoesNothing() {
        DataLedger empty = DataLedger.empty();
        assertSame(empty, empty.withRemoved("astronima:hull_plate", 1));
    }

    @Test
    void clearedIsEmptyButKeepsItsTier() {
        DataLedger ledger = DataLedger.empty().upgraded(256)
                .withAdded("astronima:hull_plate", 5, DataLedger.SLOT_CAPACITY)
                .cleared();
        assertTrue(ledger.entries().isEmpty());
        assertEquals(0, ledger.totalItems());
        assertEquals(256, ledger.itemsPerSlot());
    }

    /** The one property the player specifically asked to hold: upgrading must never make
     *  existing contents disappear, and it should free real slots for the same content. */
    @Test
    void upgradingPreservesContentsAndCanFreeSlots() {
        DataLedger ledger = DataLedger.empty()
                .withAdded("astronima:hull_plate", 65, DataLedger.SLOT_CAPACITY);
        assertEquals(2, ledger.slotsUsed());

        DataLedger upgraded = ledger.upgraded(128);
        assertEquals(65, upgraded.countOf("astronima:hull_plate"),
                "upgrading must not change what is already logged");
        assertEquals(1, upgraded.slotsUsed(), "128 per slot should fold 65 items back into one");
        assertEquals(128, upgraded.itemsPerSlot());
    }
}
