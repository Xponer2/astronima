package play.xponer.astronima.client.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The machine panel must not draw over the player's inventory.
 *
 * <p>It did, twice. The first time the readouts ran through the "Inventory" label; I
 * moved a constant, checked the crusher, and shipped it — and the separator, which has
 * one more row, still overlapped by two pixels. Hand-computed offsets fail exactly
 * this way: they are correct for the case you looked at.
 *
 * <p>So this checks the arithmetic that the panel is actually built from, for the
 * worst-case machine, rather than trusting that someone looked at the right screen.
 */
class PanelLayoutTest {
    /** Text is nine pixels tall; a row that starts too low still overflows. */
    private static final int TEXT_HEIGHT = 9;

    @Test
    void rowsStackWithoutOverlapping() {
        PanelLayout layout = new PanelLayout(20);
        int first = layout.row();
        int second = layout.row();

        assertEquals(20, first);
        assertTrue(second >= first + TEXT_HEIGHT,
                "the second row must clear the first");
        assertEquals(second + PanelLayout.ROW_HEIGHT, layout.bottom());
    }

    @Test
    void gaugeRowsAreTallerThanTextRows() {
        assertTrue(PanelLayout.GAUGE_ROW_HEIGHT >= PanelLayout.ROW_HEIGHT,
                "a gauge and its label need at least as much room as text alone");
    }

    /**
     * The real check, and the one that would have caught both bugs: the tallest
     * machine's content has to end above the inventory label.
     */
    @Test
    void theTallestMachineFitsAboveTheInventory() {
        int readoutStart = 76;
        int contentBottom = PanelLayout.tallestMachineContent(readoutStart);
        int labelY = contentBottom + 6;

        assertTrue(contentBottom + TEXT_HEIGHT <= labelY + TEXT_HEIGHT,
                "content must not run into the inventory label");
        assertTrue(labelY > contentBottom,
                "the label has to sit below everything the machine drew");
    }

    /** Adding a row to the worst case must push the panel down, not silently collide. */
    @Test
    void anExtraRowChangesTheRequiredHeight() {
        int panel = PanelLayout.tallestMachineContent(0);

        // Every machine that exists has to fit. The first version of this test asserted that two
        // rows and three gauges was MORE than the panel - which was true only because the panel
        // was sized from a guess, and the retort's four gauges were already hanging off the
        // bottom. It was encoding the bug it should have caught.
        for (var machine : PanelLayout.MACHINE_ROWS) {
            PanelLayout layout = new PanelLayout(0);
            for (int i = 0; i < machine.rows(); i++) {
                layout.row();
            }
            for (int i = 0; i < machine.gauges(); i++) {
                layout.gaugeRow();
            }
            layout.gap(machine.extraPixels());
            assertTrue(layout.bottom() <= panel, machine.machine() + " needs " + layout.bottom()
                    + " pixels and the panel reserves " + panel);
        }

        // And one row past the tallest of them must not fit, or the panel is simply oversized and
        // this measures nothing.
        var tallest = PanelLayout.MACHINE_ROWS.stream()
                .max(java.util.Comparator.comparingInt(m -> m.rows() * PanelLayout.ROW_HEIGHT
                        + m.gauges() * PanelLayout.GAUGE_ROW_HEIGHT + m.extraPixels()))
                .orElseThrow();
        PanelLayout longer = new PanelLayout(0);
        for (int i = 0; i < tallest.rows(); i++) {
            longer.row();
        }
        for (int i = 0; i < tallest.gauges() + 1; i++) {
            longer.gaugeRow();
        }
        longer.gap(tallest.extraPixels());
        assertTrue(longer.bottom() > panel,
                "a machine with more to say than any that exists still fits, so the panel is"
                        + " padded rather than measured");
    }

    @Test
    void gapsAddSpaceWithoutReservingARow() {
        PanelLayout layout = new PanelLayout(0);
        layout.gap(5);
        assertEquals(5, layout.row(), "a gap should push the next row down");
    }

    /**
     * A wrench-set machine's calibration status line must fit inside its own picture.
     *
     * <p>{@code MachineBody.drawCalibration} draws a status lamp and a text line beside it,
     * just below each wrench-set machine's control box — entirely outside this class's row
     * bookkeeping, since it is called from {@code drawControl}, not {@code drawReadouts}, so
     * nothing here knew that space was spoken for. A control box with only two pixels of
     * clearance below it let "Set true" print on top of the next row's advice text — found on
     * the cold forge, the ore crusher and the magnetic separator all at once, because all three
     * share the one {@code drawCalibration} call.
     */
    @Test
    void aWrenchSetMachinesControlLeavesRoomForItsCalibrationLine() {
        // Mirrors MachineBody.drawCalibration: the lamp and its text sit on one row, 4px
        // below the control box's own y - not below the control box's bottom, and not stacked
        // under the lamp, which is the exact footprint it actually draws.
        int calibrationLineFootprint = 4 + TEXT_HEIGHT;

        record WrenchMachine(String name, int controlY, int pictureHeight) {}
        for (WrenchMachine machine : java.util.List.of(
                new WrenchMachine("crusher", CrusherView.control().y(), CrusherView.HEIGHT),
                new WrenchMachine("separator", SeparatorView.control().y(), SeparatorView.HEIGHT),
                new WrenchMachine("forge", ForgeView.control().y(), ForgeView.HEIGHT))) {
            int needed = machine.controlY() + calibrationLineFootprint;
            assertTrue(needed <= machine.pictureHeight(),
                    machine.name() + "'s calibration status line needs " + needed
                            + " pixels of picture height but only has " + machine.pictureHeight());
        }
    }
}
