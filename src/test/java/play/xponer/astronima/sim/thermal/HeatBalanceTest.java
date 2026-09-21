package play.xponer.astronima.sim.thermal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Heat leaving a habitat, tested as the shapes of base a player builds.
 *
 * <p>The rows that matter are not the physics — a fourth-power law is hard to get wrong —
 * they are the two things that decide whether this is playable at all: how long a habitat
 * takes to cool, and whether burying it does anything.
 */
class HeatBalanceTest {

    private static final double SHIRTSLEEVE_K = 293.0;
    /** A modest habitat: a 5×5×5 interior. */
    private static final double ROOM_BLOCKS = 125;

    /**
     * <em>"I built on the surface and went to bed."</em>
     *
     * <p><strong>The row the whole phase turns on.</strong> A model that is physically
     * perfect and cools a habitat in four seconds is wrong for this game: the player cannot
     * see it happen, cannot act on it, and would simply find themselves dead. Minutes is a
     * thing you notice, understand and go and fix.
     */
    @Test
    void anExposedHabitatCoolsOverMinutesNotSeconds() {
        double t = SHIRTSLEEVE_K;
        int seconds = 0;
        while (t > SHIRTSLEEVE_K - 20 && seconds < 60 * 60) {
            t = HeatBalance.step(t, ROOM_BLOCKS, 1.0, 0, 1.0);
            seconds++;
        }

        assertTrue(seconds > 120, "a fully exposed habitat lost 20 K in " + seconds
                + " s — too fast to notice, let alone act on");
        assertTrue(seconds < 60 * 60, "it took " + (seconds / 60)
                + " minutes to lose 20 K, which is slow enough that nobody would ever"
                + " connect the cold to the shape of their base");
    }

    /**
     * <em>"So I dug it into the rock."</em>
     *
     * <p>The mechanic. If burying does not visibly slow the loss, the view factor is
     * decoration and the shape of a base means nothing.
     */
    @Test
    void buryingAHabitatSlowsTheLossInProportionToWhatIsCovered() {
        double exposed = HeatBalance.holdingWatts(SHIRTSLEEVE_K, ROOM_BLOCKS, 1.0);
        double halfBuried = HeatBalance.holdingWatts(SHIRTSLEEVE_K, ROOM_BLOCKS, 0.5);
        double buried = HeatBalance.holdingWatts(SHIRTSLEEVE_K, ROOM_BLOCKS, 0.0);

        assertEquals(exposed / 2, halfBuried, exposed * 1e-9,
                "covering half the hull must halve the loss");
        assertEquals(0.0, buried, 1e-12,
                "a hull that can see no sky has nothing to radiate to");
    }

    /** And a fully buried room does not drift at all, however long you leave it. */
    @Test
    void aFullyBuriedRoomHoldsItsTemperature() {
        double t = SHIRTSLEEVE_K;
        for (int i = 0; i < 10_000; i++) {
            t = HeatBalance.step(t, ROOM_BLOCKS, 0.0, 0, 1.0);
        }
        assertEquals(SHIRTSLEEVE_K, t, 1e-9);
    }

    /**
     * The fourth-power law has to actually bite, or "it cools fast at first and then
     * hardly at all" — the thing that makes cold survivable rather than fatal — is gone.
     */
    @Test
    void aHotHullShedsHeatFarFasterThanACoolOne() {
        double warm = HeatBalance.radiatedWatts(300, 100, 1.0);
        double cold = HeatBalance.radiatedWatts(150, 100, 1.0);

        assertTrue(warm / cold > 14, "halving the temperature should cut the loss about"
                + " sixteenfold; got a factor of " + (warm / cold) + ", which is nearly"
                + " linear and would make cooling a constant drain instead of a curve");
    }

    /**
     * <em>"Then I will just build a bigger one."</em>
     *
     * <p>It does not help, and that is a consequence of the shell being the thermal mass
     * rather than a balance choice: loss and capacity both scale with hull area, so they
     * cancel. A cupboard and a hangar cool at about the same rate, and the answer to cold is
     * never "build bigger" — it is cover, insulation, or heat.
     */
    @Test
    void aBiggerHabitatDoesNotCoolAnySlower() {
        double small = HeatBalance.step(SHIRTSLEEVE_K, 27, 1.0, 0, 60);
        double large = HeatBalance.step(SHIRTSLEEVE_K, 4096, 1.0, 0, 60);

        assertEquals(small, large, 0.05,
                "a 4096-block habitat cooled to " + large + " against a 27-block one's "
                        + small + " - size is not supposed to be the answer to cold");
    }

    /**
     * <em>"Is a big habitat harder to keep warm than a small one?"</em>
     *
     * <p>Per unit of space, no — the square-cube law, and the same reason a mouse is cold
     * and an elephant is hot. Worth pinning because it is the one thermal intuition that
     * points the opposite way to the usual "bigger is harder".
     */
    @Test
    void aLargeHabitatIsEasierToHeatPerBlockThanASmallOne() {
        double smallPerBlock = HeatBalance.holdingWatts(SHIRTSLEEVE_K, 27, 1.0) / 27;
        double largePerBlock = HeatBalance.holdingWatts(SHIRTSLEEVE_K, 1000, 1.0) / 1000;

        assertTrue(largePerBlock < smallPerBlock,
                "a large habitat cost " + largePerBlock + " W per block against a small"
                        + " one's " + smallPerBlock + " - the square-cube law is inverted");
    }

    /** Nothing radiates itself below the sky it is radiating against. */
    @Test
    void nothingCoolsBelowTheSky() {
        double t = HeatBalance.SKY_K + 5;
        for (int i = 0; i < 100_000; i++) {
            t = HeatBalance.step(t, ROOM_BLOCKS, 1.0, 0, 10.0);
        }
        assertTrue(t >= HeatBalance.SKY_K, "cooled to " + t + " K, below the sky itself");
    }

    /**
     * A heater exactly matching the loss holds the room still — which is the definition
     * {@code holdingWatts} exists to give, and what the counter will be sized against.
     */
    @Test
    void heatMatchingTheLossHoldsTheTemperature() {
        double hold = HeatBalance.holdingWatts(SHIRTSLEEVE_K, ROOM_BLOCKS, 1.0);
        double after = HeatBalance.step(SHIRTSLEEVE_K, ROOM_BLOCKS, 1.0, hold, 1.0);

        assertEquals(SHIRTSLEEVE_K, after, 1e-6);
        assertTrue(HeatBalance.step(SHIRTSLEEVE_K, ROOM_BLOCKS, 1.0, hold * 2, 1.0)
                > SHIRTSLEEVE_K, "more heat than the loss must warm the room");
    }

    // ---------------------------------------------------------- can it be survived?

    /** Bare machined hull against rock: metal conducts, so this is a bad wall. */
    private static final double BARE_HULL_U = 1.0;
    /** Multi-layer insulation, the thing every real spacecraft is wrapped in. */
    private static final double INSULATED_U = 0.05;
    /** The asteroid's interior — Atmosphere.AMBIENT_ROCK_TEMP_K. */
    private static final double ROCK_K = 213.0;

    /**
     * <em>"So I dug in. Am I warm?"</em>
     *
     * <p>No — and this is the result that shapes the rest of the phase, which is why it is
     * asserted before anything is wired rather than discovered afterwards. A buried habitat
     * stops radiating to a 2.7 K sky, but it starts conducting into rock at 213 K through a
     * metal wall, and one person's 100 W against that is nothing. Digging in is necessary and
     * nowhere near sufficient.
     */
    @Test
    void aBareBuriedHabitatWithSomeoneInItIsStillFreezing() {
        double settled = HeatBalance.equilibriumK(ROOM_BLOCKS, 0.0, 1.0, BARE_HULL_U, ROCK_K,
                HeatBalance.metabolicWatts(1.0));

        assertTrue(settled < 273, "a bare buried habitat settled at " + settled
                + " K, which would make insulation optional - it is not");
    }

    /**
     * <em>"…and if I insulate it?"</em>
     *
     * <p>Then a person and a bit of work hold it. This is the design landing: the answer to
     * cold is <strong>insulate, and be in there doing something</strong> — which is what a
     * real habitat does (every spacecraft is wrapped in MLI, and crew and equipment are the
     * heat source; the ISS's hard problem is shedding heat, not making it).
     *
     * <p>If this row failed, the phase would need a heater block invented for it, and a
     * pre-power tier has no honest way to build one.
     */
    @Test
    void anInsulatedHabitatIsHeldByItsCrewAndTheirWork() {
        double aloneAtRest = HeatBalance.equilibriumK(ROOM_BLOCKS, 0.0, 1.0, INSULATED_U,
                ROCK_K, HeatBalance.metabolicWatts(1.0));
        double working = HeatBalance.equilibriumK(ROOM_BLOCKS, 0.0, 1.0, INSULATED_U, ROCK_K,
                HeatBalance.metabolicWatts(3.0) + HeatBalance.machineWatts(1));

        assertTrue(aloneAtRest > ROCK_K + 5,
                "insulated, one resting person barely lifted the room off the rock ("
                        + aloneAtRest + " K) - there would be nothing a player could do");
        assertTrue(working > 273, "insulated, working, with a machine going, the room settled"
                + " at " + working + " K - still below freezing, so the counter does not"
                + " actually counter anything");
        assertTrue(working < 330, "it settled at " + working
                + " K, which is a sauna: the loss terms are too weak to be a constraint");
    }

    /**
     * Working warms the room, and by the same measure that makes it cost oxygen.
     *
     * <p>One metabolic rate, two consequences. Letting heat and breathing be driven by
     * separate numbers is how a player ends up gasping while contributing nothing to the
     * warmth of the room they are gasping in.
     */
    @Test
    void exertionRaisesHeatOutputTheSameWayItRaisesOxygenUse() {
        assertEquals(HeatBalance.RESTING_METABOLIC_W, HeatBalance.metabolicWatts(1.0), 1e-9);
        assertEquals(3 * HeatBalance.RESTING_METABOLIC_W, HeatBalance.metabolicWatts(3.0), 1e-9);
        assertEquals(HeatBalance.RESTING_METABOLIC_W, HeatBalance.metabolicWatts(0.2), 1e-9,
                "nobody produces less heat than resting metabolism");
    }

    /**
     * <em>"But I have to sleep."</em>
     *
     * <p>The row that separates "harsh but fair" from "unplayable", and it is not obvious
     * from the equilibrium figures at all: an insulated buried habitat with nobody working
     * in it <em>settles</em> at about −47 °C, which sounds fatal — but the shell holds so
     * much heat that it takes many hours to get anywhere near it. Equilibrium is where the
     * room is going, not where it will be when you wake up.
     *
     * <p>So neglecting the base for a long time is punished and going to sleep is not, which
     * is the correct shape. If this failed, the honest fix would be more thermal mass rather
     * than a softer loss — the loss is physics.
     */
    @Test
    void aWarmInsulatedHabitatSurvivesANightWithNobodyWorking() {
        double t = 286;
        int nightSeconds = 20 * 60;
        for (int i = 0; i < nightSeconds; i++) {
            double loss = HeatBalance.conductedWatts(t, ROCK_K,
                    HeatBalance.hullAreaM2(ROOM_BLOCKS), 1.0, INSULATED_U);
            t = HeatBalance.step(t, ROOM_BLOCKS, 0.0,
                    HeatBalance.metabolicWatts(1.0) - loss, 1.0);
        }

        assertTrue(t > 273, "an insulated buried habitat fell to " + t
                + " K overnight with someone asleep in it - equilibrium is fatal but the"
                + " approach to it must be slow enough to sleep through");
    }

    /**
     * Burying changes the character of the loss rather than removing it — a fourth-power
     * term against a 2.7 K sky becomes a linear one against merely cold rock.
     */
    @Test
    void buryingTradesRadiationForConduction() {
        double area = HeatBalance.hullAreaM2(ROOM_BLOCKS);
        double radiating = HeatBalance.radiatedWatts(SHIRTSLEEVE_K, area, 1.0);
        double conducting = HeatBalance.conductedWatts(SHIRTSLEEVE_K, ROCK_K, area, 1.0,
                BARE_HULL_U);

        assertTrue(conducting < radiating, "burying a habitat made it lose more heat ("
                + conducting + " W against " + radiating + " W), so digging in would be a"
                + " mistake and the mechanic points the wrong way");
        assertTrue(conducting > 0, "a buried wall still conducts; zero would make insulation"
                + " pointless and burying a complete answer");
    }

    /** Degenerate inputs must not produce nonsense: no area, no loss. */
    @Test
    void aRoomWithNoVolumeRadiatesNothing() {
        assertEquals(0.0, HeatBalance.hullAreaM2(0), 1e-12);
        assertEquals(0.0, HeatBalance.radiatedWatts(SHIRTSLEEVE_K, 0, 1.0), 1e-12);
        assertEquals(0.0, HeatBalance.radiatedWatts(SHIRTSLEEVE_K, 100, -1), 1e-12);
    }

    /** Plan (rule 12): design/albedo-paint.md §5.1. */
    @Test
    void solarAbsorptivityBlendsTheTwoRealFiguresLinearly() {
        assertEquals(HeatBalance.BARE_SOLAR_ABSORPTIVITY, HeatBalance.solarAbsorptivity(0.0), 1e-12);
        assertEquals(HeatBalance.PAINTED_SOLAR_ABSORPTIVITY, HeatBalance.solarAbsorptivity(1.0), 1e-12);
        double expectedHalf = (HeatBalance.BARE_SOLAR_ABSORPTIVITY
                + HeatBalance.PAINTED_SOLAR_ABSORPTIVITY) / 2.0;
        assertEquals(expectedHalf, HeatBalance.solarAbsorptivity(0.5), 1e-12);
    }

    /** Plan (rule 12): design/albedo-paint.md §5.2 — every real input matters, on its own. */
    @Test
    void solarWattsScalesWithEveryRealInputAndVanishesWithoutAny() {
        double area = HeatBalance.hullAreaM2(ROOM_BLOCKS);
        double absorptivity = HeatBalance.BARE_SOLAR_ABSORPTIVITY;
        double base = HeatBalance.solarWatts(area, 1.0, absorptivity, 1.0);
        assertTrue(base > 0.0, "full sky, full sun, a real absorptivity - this must not be zero");

        assertEquals(base * 2, HeatBalance.solarWatts(area * 2, 1.0, absorptivity, 1.0), 1e-6,
                "doubling the exposed area must double the watts");
        assertEquals(0.0, HeatBalance.solarWatts(area, 0.0, absorptivity, 1.0), 1e-12,
                "a fully buried shell (zero sky fraction) gains nothing from the sun");
        assertEquals(0.0, HeatBalance.solarWatts(area, 1.0, absorptivity, 0.0), 1e-12,
                "no sun up (local night) must gain nothing, however exposed the shell is");
        assertEquals(0.0, HeatBalance.solarWatts(area, 1.0, 0.0, 1.0), 1e-12,
                "zero absorptivity - a perfect mirror - must gain nothing either");
    }

    /**
     * Plan (rule 12): design/albedo-paint.md §5.3 - the real claim, not the arithmetic alone.
     * Two otherwise-identical rooms, one bare and one painted, run to their own real steady
     * state under the same forced sunlight.
     */
    @Test
    void aPaintedRoomSettlesCoolerThanABareOneInFullSunAndIdenticallyAtNight() {
        double area = HeatBalance.hullAreaM2(ROOM_BLOCKS);
        double bareAbsorptivity = HeatBalance.solarAbsorptivity(0.0);
        double paintedAbsorptivity = HeatBalance.solarAbsorptivity(1.0);

        double bareSunny = SHIRTSLEEVE_K;
        double paintedSunny = SHIRTSLEEVE_K;
        for (int i = 0; i < 20_000; i++) {
            double bareSolar = HeatBalance.solarWatts(area, 1.0, bareAbsorptivity, 1.0);
            double paintedSolar = HeatBalance.solarWatts(area, 1.0, paintedAbsorptivity, 1.0);
            bareSunny = HeatBalance.step(bareSunny, ROOM_BLOCKS, 1.0, bareSolar, 30.0);
            paintedSunny = HeatBalance.step(paintedSunny, ROOM_BLOCKS, 1.0, paintedSolar, 30.0);
        }
        assertTrue(paintedSunny < bareSunny, "in full sun the painted room settled at "
                + paintedSunny + " K against the bare room's " + bareSunny
                + " K - paint that does not settle cooler in daylight is not doing anything");

        double bareNight = SHIRTSLEEVE_K;
        double paintedNight = SHIRTSLEEVE_K;
        for (int i = 0; i < 20_000; i++) {
            double bareSolar = HeatBalance.solarWatts(area, 1.0, bareAbsorptivity, 0.0);
            double paintedSolar = HeatBalance.solarWatts(area, 1.0, paintedAbsorptivity, 0.0);
            bareNight = HeatBalance.step(bareNight, ROOM_BLOCKS, 1.0, bareSolar, 30.0);
            paintedNight = HeatBalance.step(paintedNight, ROOM_BLOCKS, 1.0, paintedSolar, 30.0);
        }
        assertEquals(bareNight, paintedNight, 1e-9,
                "with no sun up, paint must make no difference at all - if it still did, this "
                        + "would be modelling something other than a solar effect");
    }
}
