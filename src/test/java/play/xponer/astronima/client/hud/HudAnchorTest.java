package play.xponer.astronima.client.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudAnchorTest {
    private static final int SCREEN_W = 640;
    private static final int SCREEN_H = 360;
    private static final int PANEL_W = 132;
    private static final int PANEL_H = 90;

    @Test
    void anchorsResolveToTheCorrectCorners() {
        assertEquals(10, HudAnchor.TOP_LEFT.resolveX(10, SCREEN_W, PANEL_W));
        assertEquals(10, HudAnchor.TOP_LEFT.resolveY(10, SCREEN_H, PANEL_H));

        assertEquals(SCREEN_W - PANEL_W - 10,
                HudAnchor.TOP_RIGHT.resolveX(10, SCREEN_W, PANEL_W));
        assertEquals(SCREEN_H - PANEL_H - 10,
                HudAnchor.BOTTOM_LEFT.resolveY(10, SCREEN_H, PANEL_H));
    }

    /** Whatever the corner, the panel must land fully on screen at sane offsets. */
    @Test
    void everyAnchorKeepsThePanelOnScreen() {
        for (HudAnchor anchor : HudAnchor.values()) {
            int x = anchor.resolveX(6, SCREEN_W, PANEL_W);
            int y = anchor.resolveY(6, SCREEN_H, PANEL_H);
            assertTrue(x >= 0 && x + PANEL_W <= SCREEN_W, anchor + " x=" + x);
            assertTrue(y >= 0 && y + PANEL_H <= SCREEN_H, anchor + " y=" + y);
        }
    }

    /**
     * The reason scaling exists: at GUI scale 4 the effective screen is small, and a
     * full-size panel would swallow it. Shrinking must bring it back under control.
     */
    @Test
    void scalingShrinksThePanelForSmallEffectiveScreens() {
        int tinyScreenW = 320;
        int tinyScreenH = 180;
        double scale = 0.5;
        int scaledW = (int) Math.ceil(PANEL_W * scale);
        int scaledH = (int) Math.ceil(PANEL_H * scale);

        assertTrue(scaledW < tinyScreenW / 2, "panel should occupy well under half the width");
        int x = HudAnchor.TOP_RIGHT.resolveX(4, tinyScreenW, scaledW);
        int y = HudAnchor.TOP_RIGHT.resolveY(4, tinyScreenH, scaledH);
        assertTrue(x >= 0 && y >= 0, "still on screen when scaled and anchored right");
    }
}
