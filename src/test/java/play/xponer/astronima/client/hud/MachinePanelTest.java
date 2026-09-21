package play.xponer.astronima.client.hud;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Each machine's panel is as tall as what is on it, and the two enums naming machines agree.
 */
class MachinePanelTest {

    /**
     * <strong>Nothing on any machine's panel overlaps anything else on it.</strong>
     *
     * <p>Checked per machine rather than once, because the panels are now different heights: a
     * layout that is correct for the tallest of them says nothing about the others, and the
     * shortest is the one whose readouts sit closest to the player's inventory.
     */
    @Test
    void everyMachinesOwnPanelIsClean() {
        List<String> broken = new ArrayList<>();
        for (MachineKind kind : MachineKind.values()) {
            Layout layout = MachinePanel.plan(kind);
            if (!layout.faults().isEmpty()) {
                broken.add(kind + ": " + layout.faults());
            }
        }
        assertTrue(broken.isEmpty(), String.join("\n", broken));
    }

    /**
     * <strong>A short machine gets a short panel.</strong>
     *
     * <p>The reported symptom: the winnowing table's screen was mostly empty grey, with the
     * inventory two hundred pixels below the last thing worth reading, because one height was
     * computed from the tallest machine and handed to all seven.
     */
    @Test
    void theShortestMachineDoesNotGetTheTallestMachinesPanel() {
        int shortest = Integer.MAX_VALUE;
        int tallest = 0;
        for (MachineKind kind : MachineKind.values()) {
            shortest = Math.min(shortest, MachinePanel.height(kind));
            tallest = Math.max(tallest, MachinePanel.height(kind));
        }
        assertTrue(shortest < tallest,
                "every machine's panel is the same height, so the short ones are padded with "
                        + "empty grey down to whatever the tallest one needs");
    }

    /**
     * <strong>Every machine's content ends above its own inventory label.</strong>
     *
     * <p>The whole reason the height is derived rather than chosen. A machine whose readouts run
     * past its label draws them over the player's own slots — which is the bug this arithmetic
     * exists to make impossible rather than unlikely.
     */
    @Test
    void noMachinesContentReachesItsInventoryLabel() {
        for (MachineKind kind : MachineKind.values()) {
            int content = PanelLayout.contentBottom(kind, MachinePanel.READOUT_Y);
            assertTrue(content < MachinePanel.inventoryLabelY(kind),
                    kind + " draws down to " + content + " and its inventory label is at "
                            + MachinePanel.inventoryLabelY(kind));
        }
    }

    /**
     * <strong>The two enums naming machines have not drifted apart.</strong>
     *
     * <p>{@code MachineKind} exists only because {@code ProcessingMenu.Kind} lives beside a
     * Minecraft class and a layout cannot name it. A second enum is a thing that can drift, and
     * the mapping between them is by ordinal — so if somebody inserts a machine into one list and
     * not the other, every panel silently sizes itself for the wrong machine.
     */
    @Test
    void theTwoMachineEnumsListTheSameMachinesInTheSameOrder() throws IOException {
        String menu = Files.readString(Path.of(
                "src/main/java/play/xponer/astronima/menu/ProcessingMenu.java"));
        var declared = java.util.regex.Pattern.compile("enum Kind \\{([^}]*)}").matcher(menu);
        assertTrue(declared.find(), "ProcessingMenu.Kind is gone or has changed shape");

        List<String> theirs = new ArrayList<>();
        for (String name : declared.group(1).split(",")) {
            theirs.add(name.trim());
        }
        List<String> ours = new ArrayList<>();
        for (MachineKind kind : MachineKind.values()) {
            ours.add(kind.name());
        }
        assertTrue(ours.equals(theirs),
                "the two machine lists disagree, and the mapping between them is by position - so "
                        + "every panel would size itself for a different machine than it is:\n"
                        + ours + "\n" + theirs);
    }

    /**
     * <strong>{@code MachineKind}'s slot-shape predicates have not drifted from
     * {@code ProcessingMenu}'s.</strong>
     *
     * <p>{@code MachineKind.isThreeSlot()}/{@code isOneSlot()}/{@code isTwoFeedsTwoProducts()}
     * exist only because {@code MachinePanel} must stay loadable in a plain unit test and so
     * cannot call {@code ProcessingMenu}'s own classification methods directly (rule 16) - so they
     * are a second copy of the same three facts, by hand. A second copy is a thing that can drift:
     * add an eighth three-slot machine to {@code ProcessingMenu.threeSlots} without remembering
     * {@code MachineKind.isThreeSlot}, and {@code MachinePanel.plan} would reserve a plain two-slot
     * box for a screen that actually draws three, with every other test still green because they
     * all trust {@code MachineKind}, not {@code ProcessingUi}.
     */
    @Test
    void theSlotShapeClassificationsAgreeWithProcessingMenu() throws IOException {
        String menu = Files.readString(Path.of(
                "src/main/java/play/xponer/astronima/menu/ProcessingMenu.java"));

        java.util.Set<String> theirThreeSlot = kindsReturnedBy(menu, "threeSlots");
        java.util.Set<String> theirOneSlot = kindsReturnedBy(menu, "oneSlot");
        java.util.Set<String> theirTwoFeedsTwoProducts = kindsReturnedBy(menu, "twoFeedsTwoProducts");

        List<String> wrong = new ArrayList<>();
        for (MachineKind kind : MachineKind.values()) {
            checkAgreement(wrong, kind, "isThreeSlot",
                    kind.isThreeSlot(), theirThreeSlot.contains(kind.name()));
            checkAgreement(wrong, kind, "isOneSlot",
                    kind.isOneSlot(), theirOneSlot.contains(kind.name()));
            checkAgreement(wrong, kind, "isTwoFeedsTwoProducts",
                    kind.isTwoFeedsTwoProducts(), theirTwoFeedsTwoProducts.contains(kind.name()));
        }
        assertTrue(wrong.isEmpty(),
                "MachineKind's slot-shape predicates have drifted from ProcessingMenu's - "
                        + "MachinePanel would reserve the wrong boxes for these kinds:\n"
                        + String.join("\n", wrong));
    }

    private static void checkAgreement(List<String> wrong, MachineKind kind, String predicate,
            boolean ours, boolean theirs) {
        if (ours != theirs) {
            wrong.add(kind + "." + predicate + "() is " + ours + " but ProcessingMenu says " + theirs);
        }
    }

    private static java.util.Set<String> kindsReturnedBy(String source, String method) {
        var body = java.util.regex.Pattern.compile(
                "static boolean " + method + "\\(Kind kind\\) \\{([^}]*)}").matcher(source);
        assertTrue(body.find(), "ProcessingMenu." + method + "(Kind) is gone or has changed shape");
        java.util.Set<String> kinds = new java.util.HashSet<>();
        var name = java.util.regex.Pattern.compile("Kind\\.(\\w+)").matcher(body.group(1));
        while (name.find()) {
            kinds.add(name.group(1));
        }
        return kinds;
    }
}
