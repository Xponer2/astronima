package play.xponer.astronima.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Two readouts at once, and neither of them in the way.
 *
 * <p>Reported as the wire panel closing the machine's panel. They answer different questions, so
 * the fix is to stack them — and a stack has to know the screen it is on, or it fixes one problem
 * by pushing something off the bottom.
 */
class HudStackTest {

    private static final int SCREEN = 480;

    /**
     * <strong>Two panels do not overlap.</strong>
     *
     * <p>The whole reason this exists: the previous arrangement had one panel suppress the other
     * because drawing both at the same coordinates was, correctly, unreadable.
     */
    @Test
    void twoPanelsSitUnderEachOtherWithDaylightBetween() {
        List<Integer> tops = HudStack.tops(SCREEN, List.of(40, 30));

        assertEquals(2, tops.size(), "a stack of two produced a different number of places");
        assertTrue(tops.get(1) >= tops.get(0) + 40 + HudStack.GAP,
                "the second panel starts before the first one ends, so one covers the other - "
                        + "which is the bug that made them suppress each other in the first place");
    }

    /**
     * <strong>Nothing is drawn over the crosshair.</strong>
     *
     * <p>The one part of the screen the player is actually aiming with. A readout that covers it
     * has stopped being an instrument and become an obstacle.
     */
    @Test
    void theStackNeverReachesUpOverTheCrosshair() {
        for (int screen : new int[] {240, 360, 480, 1080}) {
            List<Integer> tops = HudStack.tops(screen, List.of(60, 50, 40));
            assertTrue(tops.getFirst() > screen / 2,
                    "on a " + screen + "px screen the stack started at or above the crosshair");
        }
    }

    /**
     * <strong>A tall stack moves up rather than running off the bottom.</strong>
     *
     * <p>The failure a naive fix produces: two panels fit, three do not, and the third is drawn
     * under the hotbar where nobody will ever see it.
     */
    @Test
    void aStackTooTallForTheScreenShowsFewerPanelsRatherThanSpilling() {
        // The first version of this asserted the stack would slide up to fit, and it caught the
        // case where that cannot work: three 70px panels do not fit below the crosshair on a
        // 360px screen at all, so sliding up either covers the crosshair or runs under the
        // hotbar. Showing one fewer readout is the honest answer, and the test says so.
        List<Integer> heights = List.of(70, 70, 70);
        List<Integer> tops = HudStack.tops(360, heights);

        assertTrue(tops.size() < heights.size(),
                "all three were placed on a screen with room for fewer, so one is drawn where "
                        + "nobody can see it");
        int bottom = tops.getLast() + 70;
        assertTrue(bottom <= 360 - HudStack.BOTTOM_MARGIN,
                "the last panel it did place still ends at " + bottom + ", under the hotbar");
    }

    /** <strong>And it never shows nothing at all.</strong> */
    @Test
    void evenOnAnAbsurdlyShortScreenTheFirstPanelIsStillDrawn() {
        assertEquals(1, HudStack.tops(200, List.of(90, 90)).size(),
                "a cramped screen dropped every readout, which is worse than a cramped one");
    }

    /**
     * <strong>One panel behaves exactly as it always did.</strong>
     *
     * <p>The common case by far. A change that improved two panels and moved the single one would
     * be a change every player notices and nobody asked for.
     */
    @Test
    void asinglePanelStillSitsJustUnderTheCrosshair() {
        assertEquals(SCREEN / 2 + HudStack.BELOW_CROSSHAIR,
                HudStack.tops(SCREEN, List.of(40)).getFirst(),
                "one panel moved, and one panel is what a player sees almost all the time");
    }

    /** <strong>And a narrow screen does not push a panel off the left edge.</strong> */
    @Test
    void aPanelWiderThanTheScreenStartsOnScreen() {
        assertTrue(HudStack.left(200, 260) >= 0,
                "a panel wider than the window was placed at a negative x, so its left half is "
                        + "simply gone");
        assertEquals(70, HudStack.left(300, 160), "a panel that fits is centred");
    }
}
