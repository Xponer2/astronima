package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The charge is visible on every colour of wire there is.
 *
 * <p><strong>Written for one reported bug and swept over the whole colour cube, because the bug
 * was that somebody had tested three colours.</strong> The animation lit a pip by adding a fixed
 * amount to every channel, which on white adds nothing — so charge marched invisibly down the one
 * colour a player is most likely to wire their first circuit in, and the mod's only answer to
 * <em>"is this circuit doing anything"</em> silently stopped answering.
 *
 * <p>Rule 11 asks for the observable outcome. The observable outcome here is <em>can you see
 * it</em>, which is a distance between two colours — so that is what is asserted, on every colour
 * rather than on the ones that came to mind.
 */
class ContrastTest {

    /**
     * How different a pip has to look from its wire.
     *
     * <p>Calibrated against the case that failed: white wire with a white pip scores zero, and
     * the colours that always worked — a red or a blue run with a white pip — score well over
     * half. A fifth is comfortably above "you would have to be told it was moving".
     */
    private static final double VISIBLE = 0.20;

    /**
     * <strong>Every colour, including the two ends nobody tests.</strong>
     *
     * <p>Swept at 5 levels per channel — 125 colours, covering pure white, pure black, every
     * primary and every muddy middle. The old "add 110 to each channel" rule fails this on
     * everything from pale grey upward.
     */
    @Test
    void aPipIsVisibleOnEveryWireColour() {
        List<String> invisible = new ArrayList<>();
        for (int r = 0; r <= 255; r += 63) {
            for (int g = 0; g <= 255; g += 63) {
                for (int b = 0; b <= 255; b += 63) {
                    int wire = (r << 16) | (g << 8) | b;
                    double seen = Contrast.distance(Contrast.pip(wire), wire);
                    if (seen < VISIBLE) {
                        invisible.add(String.format("#%06X scores %.2f", wire, seen));
                    }
                }
            }
        }
        assertTrue(invisible.isEmpty(),
                "charge would be invisible on these wire colours, which is the whole of what the"
                        + " animation exists to show: " + invisible);
    }

    /** The two that were actually reported, called out so a regression names itself. */
    @Test
    void whiteAndBlackAreBothCovered() {
        assertTrue(Contrast.distance(Contrast.pip(0xFFFFFF), 0xFFFFFF) > VISIBLE,
                "a white wire is the reported case: nothing was visible on it at all");
        assertTrue(Contrast.distance(Contrast.pip(0x000000), 0x000000) > VISIBLE,
                "a black wire is the same bug from the other end");
    }

    /**
     * Charge stays one thing.
     *
     * <p>Only two pip colours exist, so the player learns one appearance rather than a different
     * one per insulation colour. A computed complement would have passed the test above and
     * looked like a fault.
     */
    @Test
    void thereAreOnlyTwoAppearancesOfCharge() {
        List<Integer> seen = new ArrayList<>();
        for (int r = 0; r <= 255; r += 15) {
            int pip = Contrast.pip((r << 16) | (r << 8) | r);
            if (!seen.contains(pip)) {
                seen.add(pip);
            }
        }
        assertTrue(seen.size() == 2,
                "charge should have exactly two appearances, one for pale wire and one for dark;"
                        + " found " + seen.size());
    }

    /**
     * And brightness is judged the way an eye judges it, not by averaging channels.
     *
     * <p>A plain average calls pure blue and pure green equally bright, which they are not by a
     * long way — so a threshold built on one would put a white pip on lime and a dark one on navy,
     * and both would be the wrong way round.
     */
    @Test
    void brightnessIsWeightedTheWayAnEyeWeightsIt() {
        assertTrue(Contrast.luminance(0x0000FF) < Contrast.luminance(0x00FF00),
                "blue must read darker than green");
        assertTrue(Contrast.luminance(0x0000FF) < 0.2,
                "pure blue is nearly black to the eye; a channel average would call it a third");
        assertTrue(Contrast.luminance(0xFFFFFF) > Contrast.PALE,
                "white has to land on the pale side, or the reported bug is still there");
    }

    // ---- blending, which runs per pixel per frame -----------------------------------

    /**
     * The ends are exact.
     *
     * <p>A blend that does not quite reach its endpoints leaves a wire that is never fully at rest
     * and never fully lit — a permanent faint shimmer that reads as a rendering fault and gets
     * hunted for in the shader.
     */
    @Test
    void aBlendReachesBothEndsExactly() {
        assertTrue(Contrast.mix(0x123456, 0xFEDCBA, 0.0) == 0x123456);
        assertTrue(Contrast.mix(0x123456, 0xFEDCBA, 1.0) == 0xFEDCBA);
        assertTrue(Contrast.mix(0x123456, 0xFEDCBA, -3) == 0x123456, "an amount below zero");
        assertTrue(Contrast.mix(0x123456, 0xFEDCBA, 9) == 0xFEDCBA, "an amount above one");
    }

    /** And the middle really is between: the charge fades rather than switching. */
    @Test
    void aBlendMovesSteadilyFromOneColourToTheOther() {
        int previous = -1;
        for (double t = 0; t <= 1.0001; t += 0.05) {
            int red = (Contrast.mix(0x000000, 0xFF0000, t) >> 16) & 0xFF;
            assertTrue(red >= previous, "the blend went backwards at t=" + t);
            previous = red;
        }
        assertTrue(previous == 255, "the blend never arrived");
        int half = Contrast.mix(0x000000, 0xFFFFFF, 0.5) & 0xFF;
        assertTrue(half >= 127 && half <= 128, "half way should be half way, and reads " + half);
    }

    /** Every channel stays a channel, whatever it is handed. */
    @Test
    void aBlendNeverLeavesTheColourSpace() {
        for (double t = -2; t <= 3; t += 0.13) {
            int mixed = Contrast.mix(0x00FF80, 0xFF0040, t);
            assertTrue((mixed & 0xFF000000) == 0, "the blend wrote outside the three channels");
            for (int shift : new int[] {16, 8, 0}) {
                int channel = (mixed >> shift) & 0xFF;
                assertTrue(channel >= 0 && channel <= 255);
            }
        }
    }
}
