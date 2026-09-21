package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The warning a hot wire gives, and the reason it is not a glow.
 *
 * <p>The design promised black-body incandescence. The physics refuses: insulation fails at 400 K
 * and metal does not glow until about 798 K, so a wire in this mod is destroyed at half the
 * temperature it would need to be visible at. What actually happens at these temperatures is that
 * the insulation cooks — and that is both real and legible, which is what rule 7 wants.
 */
class ScorchTest {

    private static final double AMBIENT = Cooling.VACUUM_AMBIENT_K;

    /** A healthy run looks new. Anything else and the warning means nothing. */
    @Test
    void anOrdinaryWireShowsNothingAtAll() {
        assertEquals(0, Scorch.of(AMBIENT, AMBIENT), 1e-9);
        assertEquals(0, Scorch.of(AMBIENT + 20, AMBIENT), 1e-9);
        assertFalse(Scorch.isWorthWarning(AMBIENT + 20, AMBIENT));
    }

    /** And a failed one is charred through. */
    @Test
    void atTheLimitItIsCookedThrough() {
        assertEquals(1.0, Scorch.of(Ampacity.INSULATION_LIMIT_K, AMBIENT), 1e-6);
        assertEquals(1.0, Scorch.of(Ampacity.INSULATION_LIMIT_K + 300, AMBIENT), 1e-6,
                "past the limit it cannot get more than completely cooked");
        assertTrue(Scorch.hasFailed(Ampacity.INSULATION_LIMIT_K));
        assertFalse(Scorch.hasFailed(Ampacity.INSULATION_LIMIT_K - 1));
    }

    /**
     * <strong>The warning arrives before the failure, with room to act.</strong>
     *
     * <p>Rule 7 in one assertion. If the colour only moved in the last few kelvin, the first sign
     * of trouble would be the loss.
     */
    @Test
    void thereIsAVisibleWarningWellBeforeAnythingIsLost() {
        double halfway = AMBIENT + (Ampacity.INSULATION_LIMIT_K - AMBIENT) * 0.8;
        assertTrue(Scorch.of(halfway, AMBIENT) > 0.1,
                "at four fifths of the way to failure the run still looks new");
        assertFalse(Scorch.hasFailed(halfway), "and it must not have failed yet");
        assertTrue(Scorch.isWorthWarning(halfway, AMBIENT), "the meter should be saying so");
    }

    /** The meter is ahead of the eye, not behind it. */
    @Test
    void theWordsComeBeforeTheColourIsObvious() {
        double warning = AMBIENT;
        while (warning < Ampacity.INSULATION_LIMIT_K
                && !Scorch.isWorthWarning(warning, AMBIENT)) {
            warning += 1;
        }
        double obvious = AMBIENT;
        while (obvious < Ampacity.INSULATION_LIMIT_K && Scorch.of(obvious, AMBIENT) < 0.35) {
            obvious += 1;
        }
        assertTrue(warning < obvious,
                "the readout warns at " + Math.round(warning) + " K and the colour is plain at "
                        + Math.round(obvious) + " K - the instrument is behind the eye");
    }

    /**
     * It runs away with temperature rather than creeping up evenly.
     *
     * <p>Cooking is a rate. A linear ramp would read as a fuel gauge; an accelerating one reads as
     * something going wrong, which is what it is.
     */
    @Test
    void itAcceleratesTowardTheLimit() {
        double span = Ampacity.INSULATION_LIMIT_K - AMBIENT;
        double early = Scorch.of(AMBIENT + span * 0.7, AMBIENT)
                - Scorch.of(AMBIENT + span * 0.65, AMBIENT);
        double late = Scorch.of(AMBIENT + span * 1.0, AMBIENT)
                - Scorch.of(AMBIENT + span * 0.95, AMBIENT);
        assertTrue(late > early * 2,
                "the last stretch discolours at " + late + " and an early one at " + early
                        + " - the change has to accelerate or it reads as a fuel gauge");
    }

    /** Never outside its own range, whatever it is handed. */
    @Test
    void itIsAlwaysAFractionOfTheWay() {
        for (double k = 0; k < 2000; k += 7) {
            double cooked = Scorch.of(k, AMBIENT);
            assertTrue(cooked >= 0 && cooked <= 1, "scorch " + cooked + " at " + k + " K");
        }
    }

    /**
     * And the reason the glow was dropped, pinned so nobody quietly adds one back.
     *
     * <p>If a later tier raises the insulation limit past the Draper point, real incandescence
     * becomes honest — and this test will start failing, which is the correct prompt to write it.
     */
    @Test
    void nothingInThisModEverGetsHotEnoughToGlow() {
        assertTrue(Ampacity.INSULATION_LIMIT_K < Scorch.DRAPER_POINT_K,
                "insulation now survives past the point metal starts to glow, so a real"
                        + " black-body glow is finally honest and should be written");
    }
}
