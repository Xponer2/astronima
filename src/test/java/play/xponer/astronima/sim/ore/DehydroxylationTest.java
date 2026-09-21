package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Written from the enumeration in design/water-from-rock.md rather than from the code, so
 * the rows include the two that would make the retort a bad machine rather than a wrong one:
 * a dial where maximum is simply best, and rock you can bake twice.
 */
class DehydroxylationTest {

    /** A typical tailings stream: the magnet took the metal, the silicate is what is left. */
    private static final double TAILINGS_HYDRATION = 0.6;

    /**
     * The floor, and it is a floor rather than a slope.
     *
     * <p>Below the onset the bond does not break at all. A retort left running cold
     * overnight has to produce <em>nothing</em> — "very slowly" would teach the player that
     * patience substitutes for getting the temperature right, and it does not.
     */
    @Test
    void aRetortBelowTheOnsetProducesNothingHoweverLongItRuns() {
        for (double t = 0; t < Dehydroxylation.ONSET_K; t += 50) {
            Dehydroxylation.Bake bake = Dehydroxylation.bake(1000, TAILINGS_HYDRATION, t);
            assertEquals(0.0, bake.waterGrams(), 1e-9,
                    "rock at " + t + " K gave up water it has no way to release");
        }
    }

    /**
     * <em>The row that matters most.</em> Winding the dial to maximum has to be a mistake.
     *
     * <p>If full focus were simply the best play there would be no decision, the window
     * would be decoration, and the chemistry would be doing no work at all.
     */
    @Test
    void fullFocusRuinsTheChargeRatherThanBeingTheBestPlay() {
        double hottest = SolarConcentrator.temperatureK(1.0, 1.0);
        assertTrue(Dehydroxylation.sinters(hottest),
                "a mirror at full focus reached only " + Math.round(hottest)
                        + " K, which cannot ruin anything - the dial has no wrong end and"
                        + " so no decision in it");

        Dehydroxylation.Bake bake = Dehydroxylation.bake(1000, TAILINGS_HYDRATION, hottest);
        assertTrue(bake.sintered(), "the charge survived a run at full focus");

        // And it must cost yield, not only tidiness. If cranking the dial to the top still
        // gave the most water, ruining the residue would be a cosmetic penalty on the
        // strategy that wins - which is worse than no penalty, because it reads as one.
        Dehydroxylation.Bake inWindow = Dehydroxylation.bake(
                1000, TAILINGS_HYDRATION, Dehydroxylation.COMPLETE_K);
        assertTrue(bake.waterGrams() < inWindow.waterGrams() * 0.9,
                "full focus yielded " + bake.waterGrams() + " g against the window's "
                        + inWindow.waterGrams() + " g - overheating has to cost water,"
                        + " or the top of the dial is still the best play");
    }

    /** …and the window it overshoots is somewhere a hand can actually land. */
    @Test
    void thereIsAReachableWindowBetweenNothingAndRuin() {
        double lowest = SolarConcentrator.focusFor(1.0, Dehydroxylation.ONSET_K);
        double best = SolarConcentrator.focusFor(1.0, Dehydroxylation.COMPLETE_K);
        double ruin = SolarConcentrator.focusFor(1.0, Dehydroxylation.SINTER_K);

        assertTrue(lowest < best && best < ruin,
                "the window is not ordered: onset " + lowest + ", complete " + best
                        + ", sinter " + ruin);
        assertTrue(best - lowest > 0.1,
                "the useful band is only " + Math.round((best - lowest) * 100)
                        + "% of the dial's travel - too fine to find by dragging");
        assertTrue(ruin < 0.75,
                "ruin only begins at " + ruin + " of travel, so most of the dial is safe"
                        + " and winding it up is nearly free");
    }

    /**
     * Water comes out of rock once.
     *
     * <p>The failure this guards is a water fountain: bake, get water, bake the residue,
     * get more. It would delete the reason to mine anything and it would be very easy to
     * ship, because every other test here would stay green.
     */
    @Test
    void residueBakedProperlyHasNoWaterLeftToGive() {
        double hot = Dehydroxylation.COMPLETE_K + 10;
        Dehydroxylation.Bake first = Dehydroxylation.bake(1000, TAILINGS_HYDRATION, hot);
        assertTrue(first.waterGrams() > 0, "the first bake produced nothing to compare");

        Dehydroxylation.Bake second = Dehydroxylation.bake(
                first.residueGrams(), first.residueHydration(), hot);
        assertFalse(first.worthReBaking(),
                "a properly baked charge still claims to be worth re-baking");
        assertEquals(0.0, second.waterGrams(), 1e-9,
                "re-baking dried residue gave up another " + second.waterGrams()
                        + " g of water, which makes the retort a fountain");
    }

    /**
     * A cold run is recoverable, and that asymmetry against sintering is the whole lesson.
     *
     * <p>Too cold costs you a batch of time; too hot costs you the rock. If both were
     * recoverable there would be nothing to be careful about.
     */
    @Test
    void anUnderbakedChargeKeepsWhatItDidNotGiveUp() {
        double lukewarm = (Dehydroxylation.ONSET_K + Dehydroxylation.COMPLETE_K) / 2;
        Dehydroxylation.Bake partial = Dehydroxylation.bake(1000, TAILINGS_HYDRATION, lukewarm);
        assertTrue(partial.waterGrams() > 0, "mid-window should produce something");
        assertFalse(partial.sintered(), "mid-window must not ruin the charge");

        assertTrue(partial.worthReBaking(),
                "an under-baked charge kept nothing, so a cold run is fatal and there is"
                        + " no asymmetry with sintering left");

        // And finishing the job recovers exactly the rest of it - which is the assertion
        // that caught the residue's hydration being expressed against the wrong mass.
        Dehydroxylation.Bake finish = Dehydroxylation.bake(
                partial.residueGrams(), partial.residueHydration(),
                Dehydroxylation.COMPLETE_K);
        assertEquals(1000 * TAILINGS_HYDRATION * Dehydroxylation.WATER_FRACTION_OF_SERPENTINE,
                partial.waterGrams() + finish.waterGrams(), 1e-6,
                "baking twice at half heat did not add up to baking once properly");
    }

    /** Rock with nothing hydrated in it — pure metal grains — gives nothing, at any heat. */
    @Test
    void bakingSomethingWithNoWaterInItIsJustHeatingARock() {
        assertEquals(0.0,
                Dehydroxylation.bake(1000, 0.0, Dehydroxylation.COMPLETE_K).waterGrams(), 1e-9);
    }

    /**
     * Mass balance, over randomised charges.
     *
     * <p>The one property that keeps this a process rather than a lookup table with
     * chemistry-shaped names on it: whatever leaves as steam is exactly what the residue
     * lost, every time, for every temperature.
     */
    @Test
    void massIsConservedAcrossWaterAndResidue() {
        Random random = new Random(20260722L);
        for (int trial = 0; trial < 500; trial++) {
            double charge = random.nextDouble() * 5000;
            double hydration = random.nextDouble();
            double temperature = random.nextDouble() * 1500;

            Dehydroxylation.Bake bake = Dehydroxylation.bake(charge, hydration, temperature);
            assertEquals(charge, bake.waterGrams() + bake.residueGrams(), 1e-6,
                    "mass appeared or vanished baking " + charge + " g at " + temperature
                            + " K");
            assertTrue(bake.waterGrams() >= 0 && bake.residueGrams() >= 0,
                    "a bake produced negative mass at " + temperature + " K");
        }
    }

    /** A mirror in the dark is not a cooler; it is not a heater at all. */
    @Test
    void aBuriedOrNightSideRetortReachesNothing() {
        assertEquals(0.0, SolarConcentrator.temperatureK(0.0, 1.0), 1e-9);
        assertEquals(0.0, Dehydroxylation.conversion(
                SolarConcentrator.temperatureK(0.0, 1.0)), 1e-9);
    }
}
