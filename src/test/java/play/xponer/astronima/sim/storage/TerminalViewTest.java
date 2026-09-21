package play.xponer.astronima.sim.storage;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real read a storage terminal shows and the plans it executes — see
 *  {@code design/data-cells.md} §12. */
class TerminalViewTest {

    private static DataLedger ledgerOf(String itemId, long count) {
        return DataLedger.empty().withAdded(itemId, count, DataLedger.SLOT_CAPACITY);
    }

    @Test
    void ofUnionsDisjointItemsAcrossCells() {
        DataLedger a = ledgerOf("astronima:hull_plate", 10);
        DataLedger b = ledgerOf("astronima:metal_billet", 5);
        TerminalView view = TerminalView.of(List.of(a, b));
        assertEquals(10, view.countOf("astronima:hull_plate"));
        assertEquals(5, view.countOf("astronima:metal_billet"));
        assertEquals(2, view.entries().size());
    }

    @Test
    void ofSumsTheSameItemAcrossCells() {
        DataLedger a = ledgerOf("astronima:iron_rod", 10);
        DataLedger b = ledgerOf("astronima:iron_rod", 20);
        TerminalView view = TerminalView.of(List.of(a, b));
        assertEquals(30, view.countOf("astronima:iron_rod"));
        assertEquals(1, view.entries().size());
    }

    @Test
    void sortedByCountIsDescending() {
        TerminalView view = new TerminalView(List.of(
                new TerminalView.Entry("astronima:a", 5),
                new TerminalView.Entry("astronima:b", 50),
                new TerminalView.Entry("astronima:c", 20)));
        List<TerminalView.Entry> sorted = view.sortedBy(TerminalView.Sort.COUNT).entries();
        assertEquals(List.of("astronima:b", "astronima:c", "astronima:a"),
                sorted.stream().map(TerminalView.Entry::itemId).toList());
    }

    @Test
    void sortedByNameIsAlphabetical() {
        TerminalView view = new TerminalView(List.of(
                new TerminalView.Entry("astronima:zone_refiner", 1),
                new TerminalView.Entry("astronima:asteroid_rock", 1),
                new TerminalView.Entry("astronima:metal_billet", 1)));
        List<TerminalView.Entry> sorted = view.sortedBy(TerminalView.Sort.NAME).entries();
        assertEquals(List.of("astronima:asteroid_rock", "astronima:metal_billet",
                "astronima:zone_refiner"),
                sorted.stream().map(TerminalView.Entry::itemId).toList());
    }

    @Test
    void withdrawalPlanSplitsAcrossTwoCellsInOrder() {
        DataLedger a = ledgerOf("astronima:hull_plate", 10);
        DataLedger b = ledgerOf("astronima:hull_plate", 20);
        List<TerminalView.Withdrawal> plan =
                TerminalView.withdrawalPlan(List.of(a, b), "astronima:hull_plate", 25);
        assertEquals(List.of(new TerminalView.Withdrawal(0, 10),
                new TerminalView.Withdrawal(1, 15)), plan);
    }

    @Test
    void withdrawalPlanIsEmptyWhenTheCombinedTotalIsShort() {
        DataLedger a = ledgerOf("astronima:hull_plate", 10);
        DataLedger b = ledgerOf("astronima:hull_plate", 5);
        List<TerminalView.Withdrawal> plan =
                TerminalView.withdrawalPlan(List.of(a, b), "astronima:hull_plate", 100);
        assertTrue(plan.isEmpty());
    }

    @Test
    void depositPlanFillsOneCellThenSpillsIntoTheNext() {
        // Base tier: 64 items per slot, 128 slots -> 8192 items fill one cell exactly.
        DataLedger a = ledgerOf("astronima:hull_plate", DataLedger.SLOT_CAPACITY * 64L - 10);
        DataLedger b = DataLedger.empty();
        List<TerminalView.Deposit> plan =
                TerminalView.depositPlan(List.of(a, b), "astronima:hull_plate", 30);
        assertEquals(2, plan.size());
        assertEquals(new TerminalView.Deposit(0, 10), plan.get(0));
        assertEquals(new TerminalView.Deposit(1, 20), plan.get(1));
    }

    @Test
    void depositPlanIsShortWhenEveryCellIsFull() {
        DataLedger full = ledgerOf("astronima:hull_plate", DataLedger.SLOT_CAPACITY * 64L);
        List<TerminalView.Deposit> plan =
                TerminalView.depositPlan(List.of(full), "astronima:hull_plate", 10);
        assertTrue(plan.isEmpty());
    }

    @Test
    void depositPlanLeavesRoomForOtherTypesAlreadyInTheCell() {
        // One other type already costs every slot but one - only 64 more of a NEW type fit.
        DataLedger cell = DataLedger.empty();
        for (int i = 0; i < DataLedger.SLOT_CAPACITY - 1; i++) {
            cell = cell.withAdded("astronima:filler_" + i, 1, DataLedger.SLOT_CAPACITY);
        }
        List<TerminalView.Deposit> plan =
                TerminalView.depositPlan(List.of(cell), "astronima:hull_plate", 100);
        assertEquals(1, plan.size());
        assertEquals(64, plan.get(0).amount());
    }
}
