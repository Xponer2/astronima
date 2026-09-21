package play.xponer.astronima.sim.physio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Standing in a cold room, as the several ways a player ends up doing it.
 */
class HypothermiaTest {

    /** Runs the model forward and returns how long until the core reaches a severity. */
    private static double minutesUntil(double ambientK, boolean suited, double exertion,
                                       Hypothermia.Severity target) {
        double core = Hypothermia.NORMAL_CORE_K;
        for (int second = 1; second <= 60 * 60 * 12; second++) {
            core = Hypothermia.step(core, ambientK, suited, exertion, 1.0);
            if (Hypothermia.classify(core).ordinal() >= target.ordinal()) {
                return second / 60.0;
            }
        }
        return Double.POSITIVE_INFINITY;
    }

    /**
     * <em>"I only nipped into the cold store for a minute."</em>
     *
     * <p><strong>The row the whole hazard turns on.</strong> If the core falls in seconds this
     * is the old ambient-threshold wall wearing a new number: a room you can be in or cannot,
     * with nothing to watch and no interval to act in. Every remedy in the design — walk out,
     * repair the layer, start working — needs minutes to be reachable at all.
     */
    @Test
    void aColdRoomTakesTensOfMinutesRatherThanSeconds() {
        // A bitterly cold habitat: −47 °C, the buried-and-insulated resting equilibrium.
        double minutes = minutesUntil(226.15, false, 1.0, Hypothermia.Severity.MILD);

        assertTrue(minutes > 3, "bare skin at -47 C reached mild hypothermia in "
                + minutes + " minutes - too fast to notice, let alone act on");
        assertTrue(minutes < 60, "bare skin at -47 C took " + minutes + " minutes to feel"
                + " anything, so the cold this phase produces is not a hazard at all");
    }

    /**
     * <em>"So I just keep working and I am fine?"</em>
     *
     * <p>In a merely cool room, yes — and that is the point. T3 made working the answer to a
     * cold <em>habitat</em>; this makes it the answer to a cold <em>person</em> too, from the
     * same exertion number. If it does not hold, the only remedy for cold is to leave, which
     * is the barrier this model exists to replace.
     */
    @Test
    void workingHoldsYouInARoomThatRestingWouldNot() {
        double coolRoom = 283.15; // 10 C: chilly, not lethal

        assertTrue(Hypothermia.step(Hypothermia.NORMAL_CORE_K - 1, coolRoom, false, 1.0, 60)
                        < Hypothermia.NORMAL_CORE_K - 1,
                "resting in a 10 C room did not cool the body at all");
        assertTrue(Hypothermia.step(Hypothermia.NORMAL_CORE_K - 1, coolRoom, false, 3.0, 60)
                        > Hypothermia.NORMAL_CORE_K - 1,
                "working hard in a 10 C room did not warm the body back up, so effort is not"
                        + " a remedy and the only answer to cold is to walk away");
    }

    /**
     * <em>"My suit is fine, so cold cannot touch me."</em>
     *
     * <p>It can, and this is the simplification being retired. The old path treated a working
     * thermal layer as immunity, which made the suit a certificate rather than equipment. An
     * intact layer has to buy a great deal of time without buying all of it.
     */
    @Test
    void anIntactSuitBuysHoursWithoutBuyingImmunity() {
        double deepCold = 200.0;
        double bare = minutesUntil(deepCold, false, 1.0, Hypothermia.Severity.MILD);
        double suited = minutesUntil(deepCold, true, 1.0, Hypothermia.Severity.MILD);

        assertTrue(suited > bare * 4,
                "a suit thermal layer bought only " + suited + " minutes against bare skin's "
                        + bare + " - barely worth repairing");
        assertTrue(Double.isFinite(suited),
                "an intact thermal layer made the wearer immune to cold outright, which is"
                        + " the exact simplification this model was written to replace");
    }

    /**
     * <em>"I got back inside. Am I better?"</em>
     *
     * <p>Yes, and it must not be instant either — a core that snapped back the moment you
     * stepped through the door would make the whole reading meaningless. But it has to
     * recover, or the mechanic is a permanent debuff rather than a situation.
     */
    @Test
    void warmingBackUpRecoversTheCore() {
        double chilled = Hypothermia.MILD_K - 1;
        double afterAMinuteInside = Hypothermia.step(chilled, 293.15, false, 1.0, 60);

        assertTrue(afterAMinuteInside > chilled, "a chilled body in a warm room did not warm");
        assertTrue(afterAMinuteInside < Hypothermia.NORMAL_CORE_K,
                "one minute in the warm restored the core completely, so the reading carries"
                        + " no memory and nothing was ever at stake");
    }

    /** A body does not run hot because you worked. That side belongs to the suit's path. */
    @Test
    void aWarmRoomNeverPushesTheCoreAboveNormal() {
        double core = Hypothermia.NORMAL_CORE_K;
        for (int i = 0; i < 600; i++) {
            core = Hypothermia.step(core, 320.0, false, 3.0, 1.0);
        }

        assertEquals(Hypothermia.NORMAL_CORE_K, core, 1e-9);
        assertFalse(Hypothermia.classify(core).isHarmful());
    }

    /**
     * <em>"What temperature can I actually live in?"</em>
     *
     * <p>The honest statement of what a loadout is worth, and it has to be a temperature a
     * player will really meet. A shirtsleeve break-even below the habitat's own equilibrium
     * would mean the hazard never fires; one above room temperature would mean it never stops.
     */
    @Test
    void theBreakEvenTemperatureIsSomewhereAPlayerWillActuallyStand() {
        double bareResting = Hypothermia.sustainableAmbientK(false, 1.0) - 273.15;
        double suitedResting = Hypothermia.sustainableAmbientK(true, 1.0) - 273.15;

        assertTrue(bareResting > 15 && bareResting < 30,
                "bare skin breaks even at " + bareResting + " C, which is not a temperature"
                        + " any habitat in this game sits at");
        assertTrue(suitedResting < -20,
                "a suited player breaks even at " + suitedResting + " C - the suit is not"
                        + " doing enough for anyone to bother repairing it");
    }
}
