package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Gas;
import play.xponer.astronima.sim.tox.GasToxicity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Baking oxygen out of chlorate, as the two runs a player makes: the careful one and the
 * one where they left the dial where it was for the water.
 */
class ChlorateDecompositionTest {

    /**
     * One charge of the retort's vessel, in grams.
     *
     * <p>Mirrors {@code SolarRetortBlockEntity.CHLORATE_CHARGE_GRAMS}, which cannot be
     * imported here without dragging Minecraft into a {@code sim} test (rule 1). Kept in
     * step by {@code scenario_retort_charge_beats_a_candle}, which drives the real machine
     * and reads the real constant — so if the two ever drift, the gametest is what says so.
     */
    private static final double CHARGE_G = 4000;

    /**
     * <em>"I set it to the water window and walked off."</em>
     *
     * <p><strong>The row the whole change turns on.</strong> Inside the window a chlorate
     * charge is breathable oxygen and nothing else; past it the halogen comes off. If
     * overshooting were merely less efficient, this would be the retort with different
     * constants (rule 8) and the dial would be a slider again.
     */
    @Test
    void theWindowGivesOxygenAndTheOvershootGivesChlorine() {
        ChlorateDecomposition.Bake good =
                ChlorateDecomposition.bake(CHARGE_G, ChlorateDecomposition.COMPLETE_K);
        ChlorateDecomposition.Bake hot =
                ChlorateDecomposition.bake(CHARGE_G, ChlorateDecomposition.CHLORINE_K + 150);

        assertTrue(good.oxygenMoles() > 0, "the working window produced no oxygen at all");
        assertFalse(good.gassed(),
                "chlorine came off inside the working window - then there is no window");

        assertTrue(hot.gassed(), "cooking the bed past " + ChlorateDecomposition.CHLORINE_K
                + " K produced no chlorine, so overshooting costs the player nothing");
        assertTrue(hot.oxygenMoles() < good.oxygenMoles(),
                "the overshoot produced as much oxygen as the window, so there is no reason"
                        + " to be careful");
    }

    /** Cold chlorate is a salt, not a supply. */
    @Test
    void aColdBedGivesNothing() {
        ChlorateDecomposition.Bake cold =
                ChlorateDecomposition.bake(CHARGE_G, ChlorateDecomposition.ONSET_K - 1);

        assertEquals(0, cold.oxygenMoles(), 1e-12);
        assertFalse(cold.gassed());
    }

    /**
     * The yield is stoichiometry, not a balance knob: NaClO₃ is 106.44 g/mol and gives 1.5
     * O₂, so a fully reacted charge is fixed by chemistry alone.
     */
    @Test
    void aFullyReactedChargeYieldsItsStoichiometricOxygen() {
        ChlorateDecomposition.Bake full =
                ChlorateDecomposition.bake(CHARGE_G, ChlorateDecomposition.COMPLETE_K);

        assertEquals(CHARGE_G * 1.5 / 106.44, full.oxygenMoles(), 1e-9);
    }

    /**
     * <em>"How much is a crystal worth now?"</em>
     *
     * <p>More than as a candle, or nobody builds this and the treadmill stands. A candle is
     * 100 mol for four powders — 25 mol each — and it also costs an iron ingot; the retort
     * route has to beat that on the crystal alone before the iron is even counted.
     *
     * <p><strong>"More" is not enough, and this assertion has already been wrong once.</strong>
     * Its first draft asked only for {@code >} and passed by 1.5 % on an 1800 g charge, which
     * is a route no player would ever walk and a test that proved nothing. A real multiple is
     * what makes the retort worth the sun, the sealed room and the risk of chlorine.
     */
    @Test
    void aCrystalIsWorthSeveralCandlesThroughTheRetort() {
        double perCrystalByRetort =
                ChlorateDecomposition.bake(CHARGE_G, ChlorateDecomposition.COMPLETE_K)
                        .oxygenMoles();
        double perCrystalAsCandle = 100.0 / 4;

        assertTrue(perCrystalByRetort > perCrystalAsCandle * 2,
                "a crystal gives " + perCrystalByRetort + " mol through the retort against "
                        + perCrystalAsCandle + " as a candle - a " 
                        + Math.round(perCrystalByRetort / perCrystalAsCandle * 100 - 100)
                        + "% gain, which is not worth building a machine and a sealed room"
                        + " for, so the candle treadmill stands");
    }

    /**
     * <em>"How many blocks can I dig for one crystal?"</em>
     *
     * <p>The unit the complaint was actually made in. A mined block adds a cubic metre that
     * has to be filled to the breathable floor, which is {@code pV/RT} = 6.57 mol — so the
     * honest way to state an oxygen supply in this game is in blocks, and a candle is fifteen
     * of them. Asserted rather than written down, because a number in a design document stops
     * being true silently.
     */
    @Test
    void aCrystalBuysAMeaningfulAmountOfDigging() {
        double perBlockMol = 16_000.0 / (8.314 * 293.0);
        double byRetort =
                ChlorateDecomposition.bake(CHARGE_G, ChlorateDecomposition.COMPLETE_K)
                        .oxygenMoles() / perBlockMol;
        // A candle is 100 mol for four powders, so per powder it is a quarter of that.
        double asCandle = (100.0 / 4) / perBlockMol;

        assertTrue(byRetort > asCandle * 2,
                "a powder is worth " + Math.round(byRetort) + " blocks of pressurised digging"
                        + " through the retort against " + Math.round(asCandle) + " as a"
                        + " candle - not enough of a gain to change how the game opens");
        // And the honest scale of it, which is the argument for the vestibule rather than
        // for a bigger yield: even at more than double, a powder is under ten blocks.
        assertTrue(byRetort < 20, "if a powder ever buys twenty blocks of pressurised digging,"
                + " the oxygen economy has stopped being the constraint this design assumes");
    }

    /**
     * The ramp matters: the halogen has to arrive gradually, or the dial is a pass/fail
     * check rather than something to hold steady.
     */
    @Test
    void chlorineArrivesGraduallyRatherThanAsASwitch() {
        double justOver = ChlorateDecomposition.chlorineFraction(
                ChlorateDecomposition.CHLORINE_K + 20);
        double wellOver = ChlorateDecomposition.chlorineFraction(
                ChlorateDecomposition.CHLORINE_K + 150);

        assertTrue(justOver > 0 && justOver < 0.2,
                "a little too hot should be a little chlorine, got " + justOver);
        assertTrue(wellOver > justOver * 3, "far too hot should be far worse");
        assertEquals(1.0, ChlorateDecomposition.chlorineFraction(
                ChlorateDecomposition.CHLORINE_K + 1000), 1e-9);
    }

    /**
     * <em>"Is a little chlorine actually bad?"</em>
     *
     * <p>Yes, and that is the point of choosing this hazard: chlorine's thresholds sit a
     * thousandfold below every other gas the mod models, so an overshoot that looks minor in
     * moles is not minor in the room. Asserted against the toxicity model rather than
     * asserted in prose, because "it is dangerous" is the sort of claim that quietly stops
     * being true when a constant is tuned.
     */
    @Test
    void evenASmallOvershootIsDangerousInARoomSizedHabitat() {
        double roomVolumeM3 = 125;
        ChlorateDecomposition.Bake slightlyHot =
                ChlorateDecomposition.bake(CHARGE_G, ChlorateDecomposition.CHLORINE_K + 30);

        // pV = nRT: what that chlorine does to the partial pressure of a lived-in room.
        double ppKPa = slightlyHot.chlorineMoles() * 8.314 * 293.0 / roomVolumeM3 / 1000.0;

        assertTrue(GasToxicity.acute(Gas.CHLORINE, ppKPa).ordinal()
                        >= GasToxicity.Severity.DAMAGE.ordinal(),
                "a modest overshoot put " + ppKPa + " kPa of chlorine into a 125 m3 room and"
                        + " the toxicity model shrugged - the hazard is decoration");
    }
}
