package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tier's central claim, as arithmetic: <em>where a wire is decides what it can carry.</em>
 *
 * <p>{@code design/electrical.md} §2.1 rests the whole asteroid identity of this tier on it — <em>"a
 * run through your workshop and the identical run across the surface are different components. No
 * other mod can say that, because no other mod knows where the air is."</em> Until this existed the
 * claim appeared in the game only in a debug command, while the meter in the player's hand quoted a
 * vacuum rating everywhere.
 */
class CoolingTest {

    /** The wire the whole tier is costed against: iron, standard gauge, one metre. */
    private static Conductor metre() {
        return new Conductor(ConductorMaterial.IRON, Conductor.mm2(Conductor.STANDARD_MM2), 1.0);
    }

    /**
     * <strong>The headline number, and it is the one the design publishes.</strong>
     *
     * <p>§3.4: 13.7 A in vacuum, 23.1 A in air — <em>"vacuum ampacity is ~59 % of air ampacity,
     * from first principles"</em>. Asserted here through the world-facing entry point rather than
     * through {@code Ampacity} directly, because that is the one a habitat's pressure reaches.
     */
    @Test
    void aHabitatLetsTheSameWireCarryHalfAgainAsMuch() {
        double outside = Cooling.of(metre(), 0, 0, Cooling.VACUUM_AMBIENT_K).ratingAmps();
        double inside = Cooling.of(metre(), 0, Cooling.SEA_LEVEL_KPA,
                Cooling.VACUUM_AMBIENT_K).ratingAmps();

        assertEquals(13.7, outside, 0.5, "radiation is the entire cooling budget outside");
        assertEquals(23.1, inside, 0.8, "convection roughly doubles what the wire can shed");
        assertTrue(outside < inside * 0.7,
                "the two environments have stopped being different components, which is the whole"
                        + " of what makes this an asteroid's electrical system");
    }

    /**
     * A half-pressure habitat cools about half as well.
     *
     * <p>Linear in pressure because free convection carries heat in proportion to how much gas
     * there is to carry it — the answer a player would guess, and also the one the physics gives.
     */
    @Test
    void coolingFollowsHowMuchAirThereActuallyIs() {
        assertEquals(0.0, Cooling.airFraction(0), 1e-9);
        assertEquals(0.5, Cooling.airFraction(Cooling.SEA_LEVEL_KPA / 2), 1e-6);
        assertEquals(1.0, Cooling.airFraction(Cooling.SEA_LEVEL_KPA), 1e-9);
        assertEquals(1.0, Cooling.airFraction(Cooling.SEA_LEVEL_KPA * 3), 1e-9,
                "a pressurised habitat is not a better heat sink than an atmosphere");

        double half = Cooling.of(metre(), 0, Cooling.SEA_LEVEL_KPA / 2,
                Cooling.VACUUM_AMBIENT_K).ratingAmps();
        double full = Cooling.of(metre(), 0, Cooling.SEA_LEVEL_KPA,
                Cooling.VACUUM_AMBIENT_K).ratingAmps();
        double none = Cooling.of(metre(), 0, 0, Cooling.VACUUM_AMBIENT_K).ratingAmps();
        assertTrue(half > none && half < full,
                "half an atmosphere should sit between vacuum and a full habitat, and it reads "
                        + half);
    }

    /**
     * <em>"Same wire, same current, two places."</em>
     *
     * <p>The scenario {@code design/electrical.md} names as E7's own proof, in the form a unit test
     * can hold: at one current the wire runs hotter outside than in. If this ever stops being true,
     * the room the player laid the run through has stopped mattering.
     */
    @Test
    void theSameCurrentRunsHotterOutside() {
        double amps = 10;
        double outside = Cooling.of(metre(), amps, 0, Cooling.VACUUM_AMBIENT_K).wireK();
        double inside = Cooling.of(metre(), amps, Cooling.SEA_LEVEL_KPA,
                Cooling.VACUUM_AMBIENT_K).wireK();
        assertTrue(outside > inside + 20,
                "ten amps reads " + Math.round(outside) + " K outside and " + Math.round(inside)
                        + " K in air - the wire cannot tell where it is");
    }

    /** A wire doing nothing sits at whatever is around it, wherever that is. */
    @Test
    void anIdleWireIsAtAmbient() {
        assertEquals(Cooling.VACUUM_AMBIENT_K,
                Cooling.inVacuum(metre(), 0).wireK(), 1.0);
        assertEquals(295.0,
                Cooling.of(metre(), 0, Cooling.SEA_LEVEL_KPA, 295.0).wireK(), 1.0);
    }

    // ---- what the meter has to say before anything melts (rule 7) --------------------

    /**
     * The warning arrives before the failure, which is the whole of rule 7.
     *
     * <p>A hazard a player only hears about once it has happened is the thing that rule forbids
     * outright, so "hot" has to be reachable at a current that is not yet "gone".
     */
    @Test
    void thereIsABandWhereTheWireIsHotButNotYetLost() {
        Conductor metre = metre();
        double rating = Cooling.inVacuum(metre, 0).ratingAmps();

        assertFalse(Cooling.inVacuum(metre, rating * 0.5).isHot(),
                "half the rating is an ordinary healthy run and must not warn");
        assertTrue(Cooling.inVacuum(metre, rating * 0.97).isHot(),
                "at nearly the rating there is no warning at all, so the first sign of trouble"
                        + " would be the failure itself");
        assertFalse(Cooling.inVacuum(metre, rating * 0.97).isOverloaded(),
                "warning and failing have collapsed into one thing");
        assertTrue(Cooling.inVacuum(metre, rating * 1.2).isOverloaded(),
                "a fifth over the rating is not an overload, so nothing ever is");
    }

    /**
     * And a run that is fine outside stays fine inside.
     *
     * <p>The failure this guards is a sign error: cooling that made a habitat <em>worse</em> would
     * still produce two different numbers and would still pass every test above.
     */
    @Test
    void airNeverMakesAWireWorse() {
        for (double amps = 1; amps <= 20; amps += 1) {
            double outside = Cooling.of(metre(), amps, 0, Cooling.VACUUM_AMBIENT_K).wireK();
            double inside = Cooling.of(metre(), amps, Cooling.SEA_LEVEL_KPA,
                    Cooling.VACUUM_AMBIENT_K).wireK();
            assertTrue(inside <= outside + 1e-6,
                    "at " + amps + " A the wire is hotter in air than in vacuum, which is"
                            + " backwards");
        }
    }
}
