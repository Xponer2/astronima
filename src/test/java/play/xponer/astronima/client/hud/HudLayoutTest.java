package play.xponer.astronima.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The eight scenarios from {@code design/hud-module.md} §5, written before the code. */
class HudLayoutTest {

    private static final int W = 854;
    private static final int H = 480;

    /** The goggles: happiest at the crosshair, nearly as happy beside it. */
    private static HudLayout.Panel goggles() {
        return new HudLayout.Panel("goggles", 150, 40, 10, Map.of(
                HudPlace.UNDER_CROSSHAIR, 0,
                HudPlace.RIGHT_OF_CROSSHAIR, 2,
                HudPlace.ABOVE_HOTBAR, 5,
                HudPlace.TOP_RIGHT, 9));
    }

    /** The machine readout: wants the crosshair badly, and outranks the goggles. */
    private static HudLayout.Panel machine() {
        return new HudLayout.Panel("machine", 160, 44, 20, Map.of(
                HudPlace.UNDER_CROSSHAIR, 0,
                HudPlace.ABOVE_HOTBAR, 8));
    }

    /**
     * <strong>1. One panel gets its favourite place.</strong>
     *
     * <p>The trivial case, and the one a player sees almost all the time. A module that improved
     * the rare collision and moved the common panel would be a change nobody asked for.
     */
    @Test
    void aloneOnScreenAPanelStandsWhereItLikesBest() {
        var placed = HudLayout.place(W, H, List.of(goggles()));
        assertEquals(HudPlace.UNDER_CROSSHAIR, placed.get("goggles").place(),
                "the only panel on screen did not get its cheapest place");
    }

    /**
     * <strong>2. Two panels never overlap.</strong>
     *
     * <p>Checked across screen sizes, because the failure that started all this was two rectangles
     * landing on each other and the code settling it by making one refuse to draw.
     */
    @Test
    void twoPanelsNeverLandOnEachOtherOnAnyScreen() {
        for (int[] screen : new int[][] {{854, 480}, {1920, 1080}, {640, 360}, {400, 300}}) {
            var placed = HudLayout.place(screen[0], screen[1], List.of(goggles(), machine()));
            var a = placed.get("goggles").rect();
            var b = placed.get("machine").rect();
            if (a == null || b == null) {
                continue; // one went to another page, which is a different scenario
            }
            assertFalse(a.overlaps(b),
                    "on " + screen[0] + "x" + screen[1] + " the two panels overlap, which is the "
                            + "bug the whole module exists to make impossible");
        }
    }

    /**
     * <strong>3. The reported scenario, exactly.</strong>
     *
     * <p><em>"You are looking at a wire and start looking at a machine at the same time; the
     * machine's panel is worth more at the goggles' spot, so the goggles move aside nicely and the
     * machine's panel takes their place."</em>
     */
    @Test
    void theMachinePanelTakesTheCrosshairAndTheGogglesMoveRatherThanVanish() {
        var placed = HudLayout.place(W, H, List.of(goggles(), machine()));

        assertEquals(HudPlace.UNDER_CROSSHAIR, placed.get("machine").place(),
                "the more important panel did not get the contested place");
        assertNotNull(placed.get("goggles").place(),
                "the goggles vanished instead of moving - which is exactly the behaviour being "
                        + "replaced, since a suppressed readout is not a layout decision");
        assertNotEquals(HudPlace.UNDER_CROSSHAIR, placed.get("goggles").place(),
                "both panels were given the same place");
        assertEquals(0, placed.get("goggles").page(),
                "the goggles were pushed to another page when there was room on this one");
    }

    /**
     * <strong>4. The displaced panel goes somewhere cheap, not just somewhere.</strong>
     *
     * <p>A readout exiled to the far corner is a readout nobody reads. Moving aside has to mean
     * moving to its next choice.
     */
    @Test
    void theDisplacedPanelGetsItsSecondChoiceNotItsWorst() {
        var placed = HudLayout.place(W, H, List.of(goggles(), machine()));
        HudPlace where = placed.get("goggles").place();

        assertEquals(HudPlace.RIGHT_OF_CROSSHAIR, where,
                "the goggles were moved to " + where + " when a cheaper place was free - a panel "
                        + "exiled to a corner is one the player stops reading");
    }

    /**
     * <strong>5. Nothing is ever placed off screen.</strong>
     */
    @Test
    void noPanelIsEverPlacedOffTheEdgeHoweverSmallTheWindow() {
        for (int[] screen : new int[][] {{854, 480}, {320, 240}, {200, 160}, {2560, 1440}}) {
            var placed = HudLayout.place(screen[0], screen[1], List.of(goggles(), machine()));
            placed.forEach((id, placement) -> {
                if (placement.rect() != null) {
                    assertTrue(placement.rect().isInside(screen[0], screen[1]),
                            id + " was placed outside a " + screen[0] + "x" + screen[1]
                                    + " screen, so it is simply gone and nothing says so");
                }
            });
        }
    }

    /**
     * <strong>6. Overflow goes to another page rather than being dropped.</strong>
     *
     * <p>A readout that is missing without saying so is worse than one a keypress away.
     */
    @Test
    void aPanelWithNowhereToStandGoesToASecondPage() {
        // Three panels that will only stand in the one place between them.
        List<HudLayout.Panel> crowd = List.of(
                new HudLayout.Panel("a", 100, 40, 30, Map.of(HudPlace.UNDER_CROSSHAIR, 0)),
                new HudLayout.Panel("b", 100, 40, 20, Map.of(HudPlace.UNDER_CROSSHAIR, 0)),
                new HudLayout.Panel("c", 100, 40, 10, Map.of(HudPlace.UNDER_CROSSHAIR, 0)));
        var placed = HudLayout.place(W, H, crowd);

        assertEquals(HudPlace.UNDER_CROSSHAIR, placed.get("a").place(),
                "the most important of them did not get the only place there is");
        assertTrue(HudLayout.hasOverflow(placed),
                "two panels had nowhere to go and nothing recorded that, so they are simply "
                        + "missing and the player cannot be told");
        assertTrue(placed.get("b").page() > 0 && placed.get("c").page() > 0,
                "the two that could not be seated should be on a later page");
    }

    /**
     * <strong>7. The layout is deterministic.</strong>
     *
     * <p>A HUD that could pick either of two equally good arrangements would flicker between them
     * frame to frame, which is the most distracting thing a screen can do.
     */
    @Test
    void thesameePanelsAlwaysProduceTheSameLayout() {
        var first = HudLayout.place(W, H, List.of(goggles(), machine()));
        var second = HudLayout.place(W, H, List.of(machine(), goggles()));

        assertEquals(first.get("goggles").place(), second.get("goggles").place(),
                "the answer depended on the order the caller happened to list them in");
        assertEquals(first.get("machine").place(), second.get("machine").place(),
                "the answer depended on the order the caller happened to list them in");
    }

    /**
     * <strong>Two different places that happen to overlap are still a collision.</strong>
     *
     * <p>Found by a mutation: checking only whether a place was taken <em>by name</em> passed every
     * test, because no scenario had two distinct places whose rectangles met. They can — a wide
     * panel under the crosshair reaches past it to both sides — and on a small screen the clamping
     * pushes several places into the same corner.
     */
    @Test
    void twoDifferentPlacesWhoseRectanglesMeetAreNotBothUsed() {
        // On a 200x200 screen both of these clamp into the top-left corner: TOP_LEFT resolves to
        // (4,4) and LEFT_OF_CROSSHAIR resolves to a negative x that is brought back to 4. Two
        // different names, one rectangle - which a check on the name alone cannot see.
        HudLayout.Panel corner = new HudLayout.Panel("corner", 100, 80, 20,
                Map.of(HudPlace.TOP_LEFT, 0));
        HudLayout.Panel beside = new HudLayout.Panel("beside", 100, 80, 10,
                Map.of(HudPlace.LEFT_OF_CROSSHAIR, 0, HudPlace.TOP_RIGHT, 1));

        var placed = HudLayout.place(200, 200, List.of(corner, beside));
        var a = placed.get("corner").rect();
        var b = placed.get("beside").rect();
        assertNotNull(a, "the more important panel was not placed at all");
        // Only panels on the same page are ever drawn together, so only those can collide.
        if (b != null && placed.get("beside").page() == placed.get("corner").page()) {
            assertFalse(a.overlaps(b),
                    "two panels in different places landed on each other, which a check on the "
                            + "place name alone cannot see");
        }
    }

    /**
     * <strong>Equally important panels are still ordered the same way every frame.</strong>
     *
     * <p>Found by a mutation: the determinism test compared two orderings that happened to sort
     * identically, so removing the tie-break changed nothing it could see. Ties are exactly where
     * a HUD flickers.
     */
    @Test
    void panelsOfEqualImportanceDoNotSwapPlacesBetweenFrames() {
        HudLayout.Panel first = new HudLayout.Panel("aaa", 150, 40, 10,
                Map.of(HudPlace.UNDER_CROSSHAIR, 0, HudPlace.ABOVE_HOTBAR, 1));
        HudLayout.Panel second = new HudLayout.Panel("bbb", 150, 40, 10,
                Map.of(HudPlace.UNDER_CROSSHAIR, 0, HudPlace.ABOVE_HOTBAR, 1));

        var forwards = HudLayout.place(W, H, List.of(first, second));
        var backwards = HudLayout.place(W, H, List.of(second, first));

        assertEquals(forwards.get("aaa").place(), backwards.get("aaa").place(),
                "two panels of equal importance swapped places depending on list order - which "
                        + "between two frames is a flicker");
        assertEquals(HudPlace.UNDER_CROSSHAIR, forwards.get("aaa").place(),
                "the tie should break the same way every time, and by name is the only stable "
                        + "thing left");
    }

    /**
     * <strong>A panel bigger than the window is still put on the window.</strong>
     *
     * <p>Found by a mutation: removing the clamp passed, because every panel in every other test
     * fitted comfortably. The case that matters is the one that does not fit.
     */
    @Test
    void aPanelThatFitsButWhoseAnchorWouldPushItOffIsBroughtBackOn() {
        // 160 tall fits a 200-tall screen, but "above the hotbar" computes a negative y for it.
        // Without the clamp the place resolves off screen, the module rejects it, and a readout
        // that would have fitted perfectly well is sent to a second page instead.
        //
        // The first version of this test used a panel LARGER than the screen and expected it to be
        // clamped on. That was the test being wrong: a panel that genuinely cannot fit belongs on
        // another page, and pretending otherwise would draw it with its edges cut off.
        HudLayout.Panel tall = new HudLayout.Panel("tall", 150, 160, 10,
                Map.of(HudPlace.ABOVE_HOTBAR, 0));
        var placed = HudLayout.place(300, 200, List.of(tall));
        var rect = placed.get("tall").rect();

        assertNotNull(rect,
                "a panel that fits the window was sent to another page, because its anchor "
                        + "resolved off the top and nothing brought it back on");
        assertTrue(rect.isInside(300, 200), "and it should be entirely on screen");
    }

    /**
     * <strong>And one that genuinely cannot fit is not drawn, and not advertised either.</strong>
     *
     * <p>A panel bigger than the window is on no page at all: there is nowhere it could go. The
     * first version put it on page two, which would have told the player to press a key that
     * showed them an empty screen — worse than saying nothing.
     */
    @Test
    void aPanelBiggerThanTheWindowIsNotDrawnAndNotAdvertised() {
        HudLayout.Panel huge = new HudLayout.Panel("huge", 400, 300, 10,
                Map.of(HudPlace.TOP_RIGHT, 0));
        var placed = HudLayout.place(200, 160, List.of(huge));

        assertNull(placed.get("huge").rect(),
                "a panel too big for the window was drawn anyway, with its edges off screen");
        assertFalse(HudLayout.hasOverflow(placed),
                "the player was told to flip to a page that has nothing on it either");
    }

    /**
     * <strong>A panel that refuses a place is not put there anyway.</strong>
     *
     * <p>Leaving a place out of the costs is a real thing to want: an alarm belongs where the eye
     * already is or nowhere at all, and putting it in a corner would be worse than a second page.
     */
    @Test
    void aPanelIsNeverStoodSomewhereItRefusedToStand() {
        HudLayout.Panel alarm = new HudLayout.Panel("alarm", 120, 30, 5,
                Map.of(HudPlace.UNDER_CROSSHAIR, 0));
        var placed = HudLayout.place(W, H, List.of(machine(), alarm));

        HudPlace where = placed.get("alarm").place();
        assertTrue(where == null || where == HudPlace.UNDER_CROSSHAIR,
                "the alarm was stood in " + where + ", which it never offered to stand in");
    }
}
