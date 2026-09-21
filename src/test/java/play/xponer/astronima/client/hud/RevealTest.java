package play.xponer.astronima.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How a readout arrives, checked as arithmetic rather than with an eye and a stopwatch. */
class RevealTest {

    /**
     * <strong>It arrives and it finishes arriving.</strong>
     *
     * <p>An animation that never quite reaches full is a panel that is permanently slightly
     * transparent, which reads as a rendering fault rather than as a style.
     */
    @Test
    void itStartsInvisibleAndEndsFullyThere() {
        assertEquals(0.0, Reveal.progress(0, false), 1e-9, "it was already visible on frame one");
        assertEquals(1.0, Reveal.progress(Reveal.IN_SECONDS, false), 1e-9,
                "it never finishes arriving, so the panel is permanently half-faded");
        assertEquals(1.0, Reveal.progress(Reveal.IN_SECONDS * 10, false), 1e-9,
                "and it should stay arrived rather than overshooting");
    }

    /**
     * <strong>It is quick.</strong>
     *
     * <p>This is a readout, not a cutscene. A panel a player has to wait for is one they stop
     * using, and the whole point of it is to be glanceable.
     */
    @Test
    void arrivingTakesLessThanAFifthOfASecond() {
        assertTrue(Reveal.IN_SECONDS <= 0.2,
                "the panel takes " + Reveal.IN_SECONDS + "s to appear, which is long enough for a "
                        + "player to look away again");
        assertTrue(Reveal.OUT_SECONDS <= Reveal.IN_SECONDS,
                "leaving should be at least as quick as arriving - a stale panel is worse than an "
                        + "abrupt one");
    }

    /**
     * <strong>It eases rather than ramps.</strong>
     *
     * <p>A linear fade reads as a dimmer switch. The curve has to be flat at both ends, which is
     * what makes it read as something settling into place.
     */
    @Test
    void theCurveStartsAndEndsAtRest() {
        double firstTenth = Reveal.progress(Reveal.IN_SECONDS * 0.1, false);
        double lastTenth = 1 - Reveal.progress(Reveal.IN_SECONDS * 0.9, false);

        assertTrue(firstTenth < 0.1,
                "the first tenth of the time covered " + firstTenth + " of the distance, which is "
                        + "a ramp rather than an ease");
        assertTrue(lastTenth < 0.1, "and it should settle rather than arrive at speed");
        assertEquals(0.5, Reveal.progress(Reveal.IN_SECONDS / 2, false), 1e-9,
                "halfway through the time should be halfway through the fade");
    }

    /**
     * <strong>Leaving is the same curve backwards.</strong>
     */
    @Test
    void leavingRunsTheOtherWay() {
        assertEquals(1.0, Reveal.progress(0, true), 1e-9, "it vanished the moment it started to");
        assertEquals(0.0, Reveal.progress(Reveal.OUT_SECONDS, true), 1e-9,
                "it never finishes leaving, so a ghost of it stays on screen");
    }

    /**
     * <strong>Fading a colour changes only how much of it there is.</strong>
     *
     * <p>A fade that touched the colour channels would turn an amber warning into a different
     * colour on its way in, and the colour is the judgement (rule 25).
     */
    @Test
    void fadingLeavesTheColourItselfAlone() {
        int amber = 0xFFE8C34A;
        assertEquals(0x00E8C34A, Reveal.fade(amber, 0), "a fully faded panel kept some alpha");
        assertEquals(amber, Reveal.fade(amber, 1), "a fully arrived panel is not its own colour");
        assertEquals(0x00FFFFFF & amber, 0x00FFFFFF & Reveal.fade(amber, 0.5),
                "half way through the fade the colour had changed, so a warning changes hue as "
                        + "it appears");
    }

    /**
     * <strong>It opens out rather than blinking on.</strong>
     *
     * <p>Reported as panels appearing <em>out of nowhere</em>. They were: a four-pixel lift is
     * below the distance an eye reads as movement, so all that was left was a fade, and a fade
     * alone is a thing switching on. A panel now arrives narrow and opens from its own middle.
     */
    @Test
    void aPanelOpensFromItsMiddleAndEndsFullWidth() {
        assertTrue(Reveal.widthFraction(0) < 0.5,
                "it starts at nearly full width, so there is nothing to see happen");
        assertTrue(Reveal.widthFraction(0) > 0,
                "it starts at no width at all, which is a frame of vertical line and reads as a "
                        + "glitch rather than an opening");
        assertEquals(1.0, Reveal.widthFraction(1), 1e-9,
                "it never reaches full width, so the panel is permanently pinched");

        assertTrue(Reveal.inset(200, 0) > 0, "it does not open from its middle");
        assertEquals(0, Reveal.inset(200, 1), "it is still inset after arriving");
    }

    /**
     * <strong>And the lift is far enough to be seen.</strong>
     *
     * <p>The number that was wrong. Four pixels is a value somebody picked to be tasteful and it
     * was simply invisible.
     */
    @Test
    void theLiftIsBigEnoughToRegisterAsMovement() {
        assertTrue(Reveal.RISE >= 8,
                "a " + Reveal.RISE + "px lift is below what an eye reads as movement, so the "
                        + "panel appears out of nowhere");
    }

    /** <strong>And it settles: the lift is gone by the time it has arrived.</strong> */
    @Test
    void theLiftIsGoneOnceItIsThere() {
        assertEquals(Reveal.RISE, Reveal.offset(0), "it does not start above its resting place");
        assertEquals(0, Reveal.offset(1),
                "the panel is still lifted after arriving, so it sits in the wrong place forever");
    }
}
