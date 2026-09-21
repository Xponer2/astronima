package play.xponer.astronima.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The live side of the module: panels arriving, moving, and being forgotten.
 *
 * <p>Testable at all because it holds no Minecraft — a caller hands it a screen size and a clock,
 * which is the whole reason it takes a clock rather than reading one (rule 25).
 */
class HudPanelsTest {

    private static final int W = 854;
    private static final int H = 480;

    // The costs the game actually uses, not stand-ins. They were private constants inside two
    // client classes, so this test invented its own two-place panels and was quietly answering a
    // question about those - it passed happily while the real readouts had almost nowhere to go.
    private static final Map<HudPlace, Integer> GOGGLES = HudCosts.GOGGLES;
    private static final Map<HudPlace, Integer> BLOCK = HudCosts.BLOCK;

    @BeforeEach
    void clean() {
        HudPanels.forgetEverything();
    }

    private static HudPanels.Seat goggles(double now) {
        return HudPanels.place("goggles", 150, 40, HudCosts.GOGGLES_PRIORITY, GOGGLES, W, H, now);
    }

    private static HudPanels.Seat block(double now) {
        return HudPanels.place("block", 160, 44, HudCosts.BLOCK_PRIORITY, BLOCK, W, H, now);
    }

    /**
     * <strong>A panel arrives faded and settles.</strong>
     */
    @Test
    void aNewPanelFadesInAndThenStopsFading() {
        assertEquals(0.0, goggles(100.0).fade(), 1e-9, "it was fully visible on its first frame");
        assertEquals(1.0, goggles(100.0 + Reveal.IN_SECONDS).fade(), 1e-9,
                "it never finished arriving, so it stays permanently half-faded");
    }

    /**
     * <strong>The reported scenario, through the live manager.</strong>
     *
     * <p>Goggles on screen; the block readout appears and wants the same place; the goggles move
     * and are still drawn. The layout test proves the arithmetic — this proves the thing a player
     * actually experiences, frame by frame.
     */
    @Test
    void whenTheBlockPanelArrivesTheGogglesMoveAndKeepDrawing() {
        double t = 100.0;
        var alone = goggles(t);
        assertNotNull(alone, "the goggles were not drawn when they were the only panel");

        t += 0.05;
        goggles(t);
        var machine = block(t);
        var moved = goggles(t + 0.01);

        assertNotNull(machine, "the block readout was not drawn at all");
        assertNotNull(moved, "the goggles stopped being drawn, which is the bug being replaced");
        assertEquals(HudPlace.UNDER_CROSSHAIR, machine.place(),
                "the more important readout did not take the best place");
        assertNotEquals(alone.place(), moved.place(),
                "the goggles did not move out of the way, so the two are on top of each other");
    }

    /**
     * <strong>A panel that is only moving slides rather than fading out and back in.</strong>
     *
     * <p>The part that stops the flicker. Looking from one machine to the next has to change what
     * a panel says, not blink it.
     */
    @Test
    void aPanelThatMovesDoesNotFadeAgain() {
        double t = 100.0;
        goggles(t);
        goggles(t + Reveal.IN_SECONDS); // fully arrived
        block(t + Reveal.IN_SECONDS);   // takes its place, so the goggles must move

        var moving = goggles(t + Reveal.IN_SECONDS + 0.01);
        assertNotNull(moving, "the goggles vanished on being displaced");
        assertEquals(1.0, moving.fade(), 1e-9,
                "a panel that was already on screen faded out and back in when it merely moved - "
                        + "which is what makes looking from one machine to the next flicker");
    }

    /**
     * <strong>A panel that stops asking is forgotten, and forgetting is measured in seconds.</strong>
     *
     * <p>The first version counted frames at an assumed sixty a second, so on a slower machine a
     * panel asking every single frame was forgotten and re-added continuously — re-solving the
     * layout every frame and leaving it permanently part-way through arriving.
     */
    @Test
    void aPanelIsForgottenOnATimerNotAFrameCount() {
        double t = 100.0;
        goggles(t);

        // Twenty frames a second: fifty milliseconds between asks. It must survive that.
        for (int frame = 0; frame < 10; frame++) {
            t += 0.05;
            assertNotNull(goggles(t), "the panel was forgotten between frames at 20 fps");
        }
        assertEquals(1.0, goggles(t).fade(), 1e-9,
                "the panel is still arriving after half a second of asking, so it was being "
                        + "forgotten and re-added every frame");
    }

    /**
     * <strong>Flipping the page actually shows the panel that was waiting.</strong>
     *
     * <p>Found by a mutation: removing the page check changed nothing, because a paged panel had
     * no coordinates at all. It was recorded as "elsewhere" and there was nowhere for the player
     * to flip to — a second page that is permanently empty is worse than no second page.
     */
    @Test
    void theSecondPageShowsTheReadoutThatWouldNotFit() {
        double t = 100.0;
        Map<HudPlace, Integer> onlyOnePlace = Map.of(HudPlace.UNDER_CROSSHAIR, 0);
        HudPanels.place("first", 150, 40, 30, onlyOnePlace, W, H, t);
        HudPanels.place("second", 150, 40, 10, onlyOnePlace, W, H, t);

        HudPanels.nextPage();
        assertEquals(1, HudPanels.page(), "flipping did not move to the second page");

        t += 0.01;
        assertNull(HudPanels.place("first", 150, 40, 30, onlyOnePlace, W, H, t),
                "the panel from page one is still drawn while the player is on page two");
        assertNotNull(HudPanels.place("second", 150, 40, 10, onlyOnePlace, W, H, t),
                "page two is empty, so the key the player was told to press does nothing");
    }

    /**
     * <strong>A panel that stops asking really is forgotten, and frees its place.</strong>
     *
     * <p>Found by a mutation: shortening the timer changed nothing, because a panel refreshes its
     * own clock on the way in and can never forget itself. Only a panel that has genuinely stopped
     * asking exercises this, and until now no test had one.
     */
    @Test
    void aPanelThatStopsAskingGivesUpItsPlace() {
        double t = 100.0;
        block(t);
        var pushedAside = goggles(t);
        assertNotNull(pushedAside, "the goggles were not drawn beside the block readout");

        // The player looks away from the block. Only the goggles keep asking.
        t += 0.3;
        goggles(t);                       // this frame re-solves and starts the slide back
        var alone = goggles(t + Reveal.IN_SECONDS);  // and this one is after it has arrived

        // Sampled after the slide, not during it. The first version of this test read the very
        // first frame of the move, when the panel is still at its old coordinates by design -
        // and reported that as the panel never moving.
        assertNotNull(alone, "the goggles stopped being drawn when the other panel went away");

        // Compared against the place, not against the earlier pixels. The first version compared
        // the two seats and passed for the wrong reason: they differ by the four-pixel lift a
        // panel has while it is still arriving, so the assertion held even when the panel had not
        // moved anywhere at all.
        assertEquals(HudPlace.UNDER_CROSSHAIR, alone.place(),
                "the goggles stayed shoved aside after the panel that displaced them had gone, "
                        + "so the best place on the screen is left empty");
    }

    /**
     * <strong>Space another mod is using is not drawn on.</strong>
     *
     * <p>The module used to be confidently correct about a screen it could only see half of. Jade
     * holds the space it is actually using — not the space it would use if it were installed and
     * showing, which is a different and much worse question.
     */
    @Test
    void aPanelStepsAroundSpaceAnotherOverlayIsHolding() {
        double t = 100.0;
        assertNotNull(goggles(t), "the goggles were not drawn on an empty screen");

        // Something else takes the best place — and keeps holding it, every frame, exactly as the
        // real thing does. Reserving once and then letting the clock run put this test right on
        // the forget threshold, so the space was released mid-slide and the panel was caught
        // half way back to where it started.
        var best = HudPlace.UNDER_CROSSHAIR.resolve(W, H, 150, 40);
        HudPanels.reserve("jade", best.x(), best.y(), best.width(), best.height(), t);

        t += 0.01;
        HudPanels.reserve("jade", best.x(), best.y(), best.width(), best.height(), t);
        goggles(t);
        t += Reveal.IN_SECONDS;
        HudPanels.reserve("jade", best.x(), best.y(), best.width(), best.height(), t);
        var moved = goggles(t);
        assertNotNull(moved, "the goggles vanished rather than stepping around the other overlay");

        // Compared against the place it should have gone to, not against where it used to be.
        // Twice now a test here has passed for the wrong reason by comparing two seats: they
        // differ by the four-pixel lift a panel carries while it is still arriving, so the
        // assertion held even when the panel had not moved at all.
        assertEquals(HudPlace.RIGHT_OF_CROSSHAIR, moved.place(),
                "the goggles were drawn straight through another mod's tooltip");
    }

    /**
     * <strong>And it takes the space back when that overlay stops showing.</strong>
     *
     * <p>Held per frame, like everything else here. Reserving on "is the mod installed" would give
     * the space away on every frame the player is looking at nothing.
     */
    @Test
    void theBestPlaceComesBackWhenTheOtherOverlayGoesAway() {
        double t = 100.0;
        var best = HudPlace.UNDER_CROSSHAIR.resolve(W, H, 150, 40);
        HudPanels.reserve("jade", best.x(), best.y(), best.width(), best.height(), t);
        goggles(t);

        // Jade stops drawing: it simply stops holding.
        t += 0.3;
        goggles(t);
        var back = goggles(t + Reveal.IN_SECONDS);

        assertEquals(HudPlace.UNDER_CROSSHAIR, back.place(),
                "the space stayed reserved after the overlay holding it had gone, so the best "
                        + "place on the screen is left empty forever");
    }

    /**
     * <strong>A busy screen still seats both readouts on the first page.</strong>
     *
     * <p>The reason more places were added. With the oxygen strip, the suit board, the analyzer
     * panel and another mod's tooltip all holding rectangles, six anchors was thin enough that a
     * readout could be sent to a second page for want of anywhere to stand — and a second page is
     * the answer of last resort, not a normal Tuesday.
     */
    @Test
    void bothReadoutsStillFitOnAScreenFullOfOtherPeoplesPanels() {
        double t = 100.0;
        // Four things holding space, in the places our readouts like most.
        for (HudPlace taken : new HudPlace[] {HudPlace.UNDER_CROSSHAIR, HudPlace.ABOVE_HOTBAR,
                HudPlace.RIGHT_OF_CROSSHAIR, HudPlace.TOP_RIGHT}) {
            var rect = taken.resolve(W, H, 160, 44);
            HudPanels.reserve(taken.name(), rect.x(), rect.y(), rect.width(), rect.height(), t);
        }

        var machine = block(t);
        var wire = goggles(t);

        assertNotNull(machine, "the machine readout had nowhere to go on a busy screen");
        assertNotNull(wire, "the wire readout had nowhere to go on a busy screen");
        assertEquals(0, HudPanels.page(), "the player was pushed onto a second page needlessly");
    }

    /**
     * <strong>What cannot be seated is not drawn, and the player can be told.</strong>
     */
    @Test
    void anUnseatablePanelIsPagedAndReported() {
        double t = 100.0;
        Map<HudPlace, Integer> onlyOnePlace = Map.of(HudPlace.UNDER_CROSSHAIR, 0);
        HudPanels.place("first", 150, 40, 30, onlyOnePlace, W, H, t);
        var second = HudPanels.place("second", 150, 40, 10, onlyOnePlace, W, H, t);

        assertNull(second, "two panels were drawn in the one place either of them will stand in");
        assertTrue(HudPanels.hasOtherPages(),
                "a readout is missing and nothing records it, so the player cannot be told and "
                        + "cannot press the key that would show it");
        assertEquals(2, HudPanels.pageCount(), "there should be a second page to flip to");
    }
}
