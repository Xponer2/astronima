package play.xponer.astronima.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The dial follows the hand.
 *
 * <p>Reported as <em>"I drag right, the cursor goes past the edge of the dial, and the knob moves
 * very slowly"</em>, and it did: the control had moved into each machine's picture and become 56
 * pixels wide, while the code turning a cursor into a value still divided by the old 160. The knob
 * moved at a third of the hand.
 *
 * <p>These are about the feel of the thing rather than the arithmetic for its own sake — a control
 * that does not track the cursor is one a player fights, and no amount of it being *nearly* right
 * makes that better.
 */
class SliderTest {

    /** A machine's control as it is now: narrow, and inside the picture. */
    private static final int LEFT = 40;
    private static final int WIDTH = 56;

    /**
     * <strong>The knob is where the cursor is, whatever the bar's width.</strong>
     *
     * <p>The whole bug in one assertion. Written against two widths on purpose: a mapping that
     * happens to be right for one bar and wrong for every other is exactly what shipped.
     */
    @Test
    void theValueTracksTheCursorAcrossTheBarItIsActuallyDrawnAt() {
        for (int width : new int[] {56, 80, 104, 160}) {
            assertEquals(0.0, Slider.valueFor(LEFT, LEFT, width), 1e-9,
                    "the left end of a " + width + "px bar is not zero");
            assertEquals(0.5, Slider.valueFor(LEFT + width / 2.0, LEFT, width), 1e-9,
                    "halfway along a " + width + "px bar is not half");
            assertEquals(1.0, Slider.valueFor(LEFT + width, LEFT, width), 1e-9,
                    "the right end of a " + width + "px bar is not one - which is the reported "
                            + "bug: the cursor leaves the control before the value arrives");
        }
    }

    /**
     * <strong>Moving the mouse a hand's width moves the knob a hand's width.</strong>
     *
     * <p>The "very slowly" half. If the mapping divides by the wrong width the knob still reaches
     * both ends eventually, so an end-to-end test alone would pass while the control felt broken.
     */
    @Test
    void tenPixelsOfHandIsTenPixelsOfKnob() {
        double before = Slider.valueFor(LEFT + 20, LEFT, WIDTH);
        double after = Slider.valueFor(LEFT + 30, LEFT, WIDTH);

        assertEquals(10.0 / WIDTH, after - before, 1e-9,
                "the knob moved a different distance from the hand - a control that lags the "
                        + "cursor reads as broken even when it eventually gets there");
    }

    /**
     * <strong>Dragging past the end pins rather than stopping.</strong>
     *
     * <p>A slider that stops responding once the cursor leaves it is one a player has to be
     * careful with, and being careful with a dial is not a mechanic.
     */
    @Test
    void draggingWellPastEitherEndHoldsAtTheEnd() {
        assertEquals(1.0, Slider.valueFor(LEFT + WIDTH + 400, LEFT, WIDTH), 1e-9,
                "dragging off the right did not hold at full");
        assertEquals(0.0, Slider.valueFor(LEFT - 400, LEFT, WIDTH), 1e-9,
                "dragging off the left did not hold at zero");
    }

    /**
     * <strong>The knob stays inside the bar at both ends.</strong>
     *
     * <p>A handle that hangs off its own track at full is the visual half of the same mistake, and
     * it is what tells a player the control is lying about its range.
     */
    @Test
    void theKnobNeverHangsOffTheEndOfItsOwnTrack() {
        for (int width : new int[] {56, 80, 160}) {
            assertTrue(Slider.knobX(0, LEFT, width) >= LEFT,
                    "the knob starts left of its own track on a " + width + "px bar");
            assertTrue(Slider.knobX(1, LEFT, width) + Slider.KNOB_WIDTH <= LEFT + width,
                    "the knob hangs off the right of a " + width + "px bar");
        }
    }

    /**
     * <strong>Grabbing it is forgiving, and grabbing something else is not.</strong>
     */
    @Test
    void aNearMissStillGrabsTheBarAndADistantClickDoesNot() {
        assertTrue(Slider.isOver(LEFT + 10, 100 - 3, LEFT, 100, WIDTH, 6),
                "a few pixels above a six-pixel bar missed it, which reads as a dead control");
        assertFalse(Slider.isOver(LEFT + 10, 100 - 40, LEFT, 100, WIDTH, 6),
                "a click forty pixels away grabbed the dial, so the player cannot use anything "
                        + "else on the panel");
        assertFalse(Slider.isOver(LEFT + WIDTH + 40, 100, LEFT, 100, WIDTH, 6),
                "a click well past the right end grabbed the dial");
    }
}
