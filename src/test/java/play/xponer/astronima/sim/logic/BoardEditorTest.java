package play.xponer.astronima.sim.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Somebody sitting down in front of a blank plate and using it.
 *
 * <p><strong>These exist because the editor shipped broken twice and nothing was red either
 * time.</strong> The second report was blunt about it — <em>"не могу ничего двигать в редакторе,
 * не могу ничего подключить, пишет a plate cannot loop хотя даже ничего не подключил"</em> — and
 * both faults were one line each, in a render method, where nothing in the build could reach them.
 * Rule 11 asks for scenarios: what would somebody do, and what should they see. So every test here
 * is a sequence of clicks, asserted on what the plate then computes.
 */
class BoardEditorTest {

    private static final BoardEditor.Pin PIN_A = new BoardEditor.Pin(true, -1, 0);
    private static final BoardEditor.Pin PIN_B = new BoardEditor.Pin(true, -1, 1);
    private static final BoardEditor.Pin OUT_W = new BoardEditor.Pin(false, -1, 0);
    private static final BoardEditor.Pin OUT_X = new BoardEditor.Pin(false, -1, 1);

    private static BoardEditor blank() {
        return new BoardEditor(Circuit.empty());
    }

    private static BoardEditor.Pin input(int gate, int which) {
        return new BoardEditor.Pin(false, gate, which);
    }

    private static BoardEditor.Pin output(int gate) {
        return new BoardEditor.Pin(true, gate, 0);
    }

    // ---- the report ---------------------------------------------------------------

    /**
     * <strong>The reported bug, and the smallest possible version of it.</strong>
     *
     * <p>A blank plate, one input pin, one output pin, one wire. There is nothing on the board at
     * all, so there is nothing that could possibly loop — and the shipped editor refused it with
     * <em>"a plate cannot loop"</em>, because the field naming the source was cleared one line
     * before the legality check read it. Every connection anybody ever made hit this.
     */
    @Test
    void wiringAnInputStraightToAnOutputOnABlankPlateWorks() {
        BoardEditor editor = blank();
        editor.pressPin(PIN_A);
        editor.pressPin(OUT_W);

        assertEquals("", editor.status(),
                "the editor refused a connection on a plate with nothing in it");
        assertTrue(editor.circuit().evaluate(new boolean[] {true})[0],
                "A was wired to W and W is not following A");
        assertTrue(editor.takeChanged(), "the server was never told about the edit");
    }

    /** And by dragging rather than by two clicks, because a player will try both. */
    @Test
    void theSameConnectionWorksAsADrag() {
        BoardEditor editor = blank();
        editor.pressPin(PIN_A);
        editor.releaseOnPin(OUT_W);
        assertTrue(editor.circuit().evaluate(new boolean[] {true})[0]);
    }

    /** Releasing where the drag began keeps the wire in hand, so the next click can finish it. */
    @Test
    void releasingWhereYouStartedLeavesTheWireInHand() {
        BoardEditor editor = blank();
        editor.pressPin(PIN_A);
        editor.releaseOnPin(PIN_A);
        assertNotNull(editor.pulling(), "the wire was dropped when the mouse came up in place");
        editor.pressPin(OUT_W);
        assertTrue(editor.circuit().evaluate(new boolean[] {true})[0]);
    }

    /**
     * <strong>The other reported bug: a gate could not be moved.</strong>
     *
     * <p>The gate box was registered as a clickable control purely so it could carry a tooltip,
     * and the dispatcher ran the first matching control and stopped — so the press never reached
     * the code that picks a gate up. Nothing was red, because nothing could click.
     */
    @Test
    void aGateCanBePickedUpAndPutDownSomewhereElse() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        assertEquals(1, editor.circuit().nodes().size());

        editor.pressCell(0, 0);
        assertTrue(editor.isCarrying(), "pressing a gate did not pick it up");
        editor.releaseOnCell(3, 2);

        assertEquals(3, editor.circuit().nodes().get(0).x());
        assertEquals(2, editor.circuit().nodes().get(0).y());
    }

    /**
     * While a gate is carried, the editor says which square it came from.
     *
     * <p>That is what the screen draws the dragged gate from — asked for outright
     * (<em>"в редакторе сделать гостинг когда перетаскиваешь что-то"</em>), and it is the half of
     * a drag that tells the player they have hold of anything at all: without it the board sits
     * unchanged while the mouse moves.
     */
    @Test
    void aCarriedGateIsReportedSoItCanBeDrawnUnderTheCursor() {
        BoardEditor editor = blank();
        editor.arm(Gate.XOR);
        editor.pressCell(2, 2);
        assertNull(editor.carriedFrom(), "nothing is being carried yet");

        editor.pressCell(2, 2);
        assertNotNull(editor.carriedFrom(), "the screen has nothing to draw under the cursor");
        assertEquals(2, editor.carriedFrom()[0]);
        assertEquals(2, editor.carriedFrom()[1]);

        editor.releaseOnCell(4, 1);
        assertNull(editor.carriedFrom(), "the ghost is still being drawn after the drop");
    }

    /** Dropped off the board it stays where it was — the answer that cannot lose anything. */
    @Test
    void aGateDraggedOffTheBoardStaysWhereItWas() {
        BoardEditor editor = blank();
        editor.arm(Gate.OR);
        editor.pressCell(2, 1);
        editor.pressCell(2, 1);
        editor.releaseOnCell(-1, -1);

        assertEquals(1, editor.circuit().nodes().size());
        assertEquals(2, editor.circuit().nodes().get(0).x());
        assertEquals(1, editor.circuit().nodes().get(0).y());
    }

    @Test
    void aGateCannotBeDroppedOnTopOfAnother() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        editor.arm(Gate.OR);
        editor.pressCell(1, 0);

        editor.pressCell(0, 0);
        editor.releaseOnCell(1, 0);
        assertFalse(editor.status().isEmpty(), "moving onto an occupied square said nothing");
        assertEquals(0, editor.circuit().nodes().get(0).x(), "the AND moved anyway");
    }

    /**
     * A gate held across an edit that renumbers the board still means the same gate.
     *
     * <p>Held by its square, not by its index — rule 19. Wiring backwards sorts the nodes, so an
     * index kept across a click would afterwards be naming a different gate entirely.
     */
    @Test
    void aGateHeldWhileTheBoardRenumbersIsStillTheSameGate() {
        BoardEditor editor = blank();
        editor.arm(Gate.NOT);
        editor.pressCell(4, 0);           // the inverter, placed first
        editor.arm(Gate.AND);
        editor.pressCell(1, 0);           // the AND that will feed it

        // Wire the AND into the NOT: a link that points backwards, so the nodes are renumbered.
        editor.pressPin(output(findGate(editor, Gate.AND)));
        editor.pressPin(input(findGate(editor, Gate.NOT), 0));
        assertEquals(Gate.AND, editor.circuit().nodes().get(0).gate(), "the sort did not run");

        editor.pressCell(4, 0);           // pick the inverter up by its square
        editor.releaseOnCell(5, 3);
        Circuit.Node moved = editor.circuit().nodes().get(findGate(editor, Gate.NOT));
        assertEquals(5, moved.x(), "the wrong gate moved after the board renumbered");
        assertEquals(3, moved.y());
    }

    private static int findGate(BoardEditor editor, Gate gate) {
        for (int i = 0; i < editor.circuit().nodes().size(); i++) {
            if (editor.circuit().nodes().get(i).gate() == gate) {
                return i;
            }
        }
        throw new AssertionError("no " + gate + " on the board");
    }

    // ---- replacing in place --------------------------------------------------------

    /**
     * <em>"хочу просто заменить елементы... если платы того-же типа, или количество входов
     * выходов совпадает"</em> — asked for outright. Shift-clicking an occupied square with
     * something armed swaps the part in without touching its wiring, so a player fixing a design
     * choice does not have to rebuild every connection into and out of it by hand.
     */
    @Test
    void shiftClickSwapsAGateInPlaceKeepingItsWires() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        editor.pressPin(PIN_A);
        editor.pressPin(input(0, 0));
        editor.pressPin(PIN_B);
        editor.pressPin(input(0, 1));
        editor.pressPin(output(0));
        editor.pressPin(OUT_W);
        assertFalse(editor.circuit().evaluate(new boolean[] {true, false})[0],
                "the AND was not wired the way the test assumes");

        editor.arm(Gate.OR);
        editor.pressCell(0, 0, true);

        assertEquals(1, editor.circuit().nodes().size(),
                "the swap added a second gate instead of replacing the first");
        assertEquals(Gate.OR, editor.circuit().nodes().get(0).gate());
        assertTrue(editor.circuit().evaluate(new boolean[] {true, false})[0],
                "the swapped-in OR did not inherit the AND's own wiring");
        assertFalse(editor.circuit().evaluate(new boolean[] {false, false})[0]);
    }

    /**
     * Plain clicks must keep dragging, unchanged — {@code armed} stays set after every drop (so a
     * player can place several of the same part without re-arming each time), which means it is
     * almost never null. If a bare click on an occupied square replaced whenever something
     * happened to be armed, picking an existing part up to move it would instead swap it out the
     * moment the player had placed anything at all.
     */
    @Test
    void aPlainClickOnAnOccupiedCellStillPicksItUpEvenWithSomethingArmed() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        assertEquals(Gate.AND, editor.armed(), "arming did not stay sticky after a drop");

        editor.pressCell(0, 0);
        assertTrue(editor.isCarrying(),
                "a plain click on an occupied square replaced instead of picking it up");
        editor.releaseOnCell(3, 2);

        assertEquals(Gate.AND, editor.circuit().nodes().get(0).gate(), "a plain click swapped the gate");
        assertEquals(3, editor.circuit().nodes().get(0).x());
    }

    /** A shift-click with nothing armed has nothing to swap in, so it still just picks up. */
    @Test
    void shiftClickWithNothingArmedStillPicksItUp() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        editor.arm(Gate.AND);          // re-picking the same gate puts it back (see arm())
        assertNull(editor.armed(), "re-picking the same gate did not put it back");

        editor.pressCell(0, 0, true);
        assertTrue(editor.isCarrying(),
                "a shift-click with nothing armed did not fall back to picking the gate up");
    }

    /**
     * A nested chip with more real pins than the one it replaces arrives with the extra ones
     * unconnected — same as a freshly placed chip — rather than refusing the swap outright.
     */
    @Test
    void replacingANestedPlateWithMorePinsPadsTheNewOnesUnconnected() {
        BoardEditor editor = blank();
        Circuit sub = Circuit.empty();
        editor.armSubcircuit(sub, 2, "Two");
        editor.pressCell(0, 0);
        editor.pressPin(PIN_A);
        editor.pressPin(input(0, 0));
        editor.pressPin(PIN_B);
        editor.pressPin(input(0, 1));

        editor.armSubcircuit(sub, 4, "Four");
        editor.pressCell(0, 0, true);

        Circuit.Node node = editor.circuit().nodes().get(0);
        assertEquals(4, node.pins(), "the new chip's own pin count did not take");
        assertEquals("Four", node.name());
        assertEquals(Circuit.Source.fromInput(0), node.input(0), "the first wire was lost on a widening swap");
        assertEquals(Circuit.Source.fromInput(1), node.input(1), "the second wire was lost on a widening swap");
        assertTrue(node.input(2).isOff(), "a pin the old chip never had arrived already wired");
        assertTrue(node.input(3).isOff());
    }

    /**
     * A nested chip with fewer real pins than the one it replaces keeps whatever still fits and
     * drops the rest — the same "unconnected, not silently re-pointed" rule {@link Circuit#removed}
     * already follows for a deleted gate's readers.
     */
    @Test
    void replacingANestedPlateWithFewerPinsDropsTheWiresThatNoLongerFit() {
        BoardEditor editor = blank();
        Circuit sub = Circuit.empty();
        editor.armSubcircuit(sub, 4, "Four");
        editor.pressCell(0, 0);
        editor.pressPin(PIN_A);
        editor.pressPin(input(0, 0));
        editor.pressPin(PIN_B);
        editor.pressPin(input(0, 2));

        editor.armSubcircuit(sub, 2, "Two");
        editor.pressCell(0, 0, true);

        Circuit.Node node = editor.circuit().nodes().get(0);
        assertEquals(2, node.pins());
        assertEquals(Circuit.Source.fromInput(0), node.input(0), "a wire that still fits was dropped too");
        assertTrue(node.input(1).isOff(), "the pin-2 wire had nowhere to land and should be gone");
    }

    // ---- the rule that does exist ---------------------------------------------------

    /**
     * A real loop is still refused — and the refusal has to be a real one.
     *
     * <p>The bug this suite was written for made this message appear constantly; the danger of
     * fixing it badly is that it stops appearing at all.
     */
    /**
     * <strong>A wire that creates a loop is now legal.</strong>
     *
     * <p>Circuits can contain feedback (RS latches, flip-flops). The connection goes through
     * and the circuit changes.
     */
    @Test
    void aWireThatCreatesALoopIsNowAccepted() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        editor.arm(Gate.NOT);
        editor.pressCell(1, 0);
        editor.pressPin(output(0));
        editor.pressPin(input(1, 0));      // AND feeds NOT
        Circuit before = editor.circuit();

        editor.pressPin(output(1));
        editor.pressPin(input(0, 0));      // NOT feeds AND back — a loop
        // The loop must be accepted: status stays empty, circuit changes.
        assertTrue(editor.status().isEmpty(),
                "a valid feedback connection was refused: " + editor.status());
        assertFalse(editor.circuit().equals(before),
                "an accepted feedback wire left the circuit unchanged");
    }

    /** And the pin the screen lights is the pin the drop accepts — one method, both times. */
    @Test
    void thePinsThatLightUpAreExactlyThePinsThatAcceptTheWire() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        editor.arm(Gate.NOT);
        editor.pressCell(1, 0);
        editor.pressPin(output(0));
        editor.pressPin(input(1, 0));

        editor.pressPin(output(1));        // pulling from the inverter
        // Feedback loop is now legal — input(0,0) is a valid landing target.
        assertTrue(editor.isLegalTarget(input(0, 0)),
                "a feedback (loop-creating) pin was refused as a target even though loops are legal");
        assertTrue(editor.isLegalTarget(OUT_W), "a plate output must always accept a gate");
        assertFalse(editor.isLegalTarget(output(0)), "a driving pin was offered as a target");
    }

    // ---- unwiring ---------------------------------------------------------------------

    @Test
    void clickingAWiredInputDisconnectsIt() {
        BoardEditor editor = blank();
        editor.pressPin(PIN_A);
        editor.pressPin(OUT_W);
        assertNotNull(editor.feeding(OUT_W));

        editor.pressPin(OUT_W);
        assertNull(editor.feeding(OUT_W), "clicking a wired pin did not unwire it");
        assertFalse(editor.circuit().evaluate(new boolean[] {true})[0]);
    }

    /** Changing your mind mid-drag takes the wire from the other output instead. */
    @Test
    void pressingASecondOutputWhileDraggingSwitchesTheSource() {
        BoardEditor editor = blank();
        editor.pressPin(PIN_A);
        editor.pressPin(PIN_B);
        editor.pressPin(OUT_W);
        assertFalse(editor.circuit().evaluate(new boolean[] {true, false})[0],
                "the wire still came from A");
        assertTrue(editor.circuit().evaluate(new boolean[] {false, true})[0],
                "the wire should now come from B");
    }

    // ---- limits -------------------------------------------------------------------

    @Test
    void theBoardSaysSoWhenItIsFull() {
        BoardEditor editor = blank();
        editor.arm(Gate.OR);
        int placed = 0;
        for (int x = 0; x < Circuit.BOARD_COLUMNS && placed < Circuit.MAX_NODES; x++) {
            for (int y = 0; y < Circuit.BOARD_ROWS && placed < Circuit.MAX_NODES; y++) {
                editor.pressCell(x, y);
                placed++;
            }
        }
        assertEquals(Circuit.MAX_NODES, editor.circuit().nodes().size());
        editor.pressCell(Circuit.BOARD_COLUMNS - 1, Circuit.BOARD_ROWS - 1);
        assertTrue(editor.status().contains("full"), "a full plate accepted a ninth gate quietly");
    }

    /** Right-click removes, and leaves its readers unconnected rather than re-pointed. */
    @Test
    void rightClickingAGateRemovesItAndLeavesItsReadersDangling() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        editor.pressPin(output(0));
        editor.pressPin(OUT_W);

        editor.removeAt(0, 0);
        assertEquals(0, editor.circuit().nodes().size());
        assertTrue(editor.circuit().outputs().get(0).isOff(),
                "the output still points at a gate that is gone");
    }

    /** Nothing is sent to the server for an edit that did not happen. */
    @Test
    void arefusedEditSendsNothing() {
        BoardEditor editor = blank();
        editor.arm(Gate.AND);
        editor.pressCell(0, 0);
        assertTrue(editor.takeChanged());

        editor.pressPin(OUT_X);            // nothing wired there, nothing pulling
        assertFalse(editor.takeChanged(), "a click that changed nothing sent a packet");
    }
}
