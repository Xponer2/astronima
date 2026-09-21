package play.xponer.astronima.sim.physio;

import org.junit.jupiter.api.Test;

import play.xponer.astronima.sim.O2Status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Anchored on the aviation time-of-useful-consciousness figures, because they are
 * measured rather than chosen and they are what makes this model worth having.
 */
class ConsciousnessTest {
    private static final double STEP = 0.05;

    /** Seconds until a full reserve reaches a given state at fixed conditions. */
    private static double secondsTo(double ppO2, Consciousness.State target) {
        double reserve = Consciousness.FULL;
        for (int tick = 0; tick < 200_000; tick++) {
            reserve = Consciousness.step(reserve, ppO2, 1.0, STEP);
            if (Consciousness.classify(reserve).ordinal() >= target.ordinal()) {
                return tick * STEP;
            }
        }
        return Double.POSITIVE_INFINITY;
    }

    /**
     * The figure the whole model is scaled to. In vacuum you have circulation time —
     * the seconds it takes already-oxygenated blood to reach the brain — and no
     * technique extends it.
     */
    @Test
    void vacuumGivesAboutTenSecondsOfUsefulConsciousness() {
        double seconds = Consciousness.usefulConsciousnessSeconds(0.0);
        assertTrue(seconds > 8 && seconds < 14,
                "vacuum should give 9-12 seconds of useful consciousness, got " + seconds);
    }

    /** Thin but not absent air should give minutes, not seconds. */
    @Test
    void thinAirGivesFarLongerThanVacuum() {
        double thin = Consciousness.usefulConsciousnessSeconds(8.0);
        double vacuum = Consciousness.usefulConsciousnessSeconds(0.0);
        assertTrue(thin > vacuum * 1.8,
                "half-pressure oxygen should roughly double the time, got "
                        + thin + " vs " + vacuum);
    }

    /** Barely-thin air should not be a countdown at all on any useful timescale. */
    @Test
    void nearlyBreathableAirDrainsVerySlowly() {
        double seconds = Consciousness.usefulConsciousnessSeconds(15.0);
        assertTrue(seconds > 120,
                "marginal air should give minutes to notice and act, got " + seconds);
    }

    @Test
    void breathableAirDoesNotDrainAtAll() {
        assertEquals(Double.POSITIVE_INFINITY,
                Consciousness.usefulConsciousnessSeconds(21.0));
        assertEquals(0.0, Consciousness.drainPerSecond(21.0, 1.0), 1e-9);
    }

    /**
     * The documented table, end to end.
     *
     * <p>The single vacuum figure was never enough of an anchor: a model can match it
     * exactly and still be an order of magnitude wrong everywhere else, which is exactly
     * what a linear drain was doing — it made 5 500 m, where you have twenty minutes,
     * feel like twenty seconds.
     *
     * <p>Altitudes converted to inspired ppO2 as 0.21 x ambient pressure. Tolerance is a
     * factor of two, stated plainly rather than tuned away: one expression cannot fit a
     * range this steep more tightly, and being right to within a factor of two across
     * 150x is the claim actually being made.
     */
    @Test
    void theWholeAviationTableComesOutRight() {
        assertWithinFactorOfTwo(10.6, 1200, 1800, "5 500 m, 20-30 min");
        assertWithinFactorOfTwo(8.0, 180, 300, "7 600 m, 3-5 min");
        assertWithinFactorOfTwo(5.5, 60, 120, "10 000 m, 1-2 min");
        assertWithinFactorOfTwo(3.4, 9, 12, "13 000 m, 9-12 s");
        assertWithinFactorOfTwo(0.0, 9, 12, "vacuum, 9-12 s");
    }

    private static void assertWithinFactorOfTwo(double ppO2, double low, double high,
                                                String situation) {
        double seconds = Consciousness.usefulConsciousnessSeconds(ppO2);
        assertTrue(seconds >= low / 2 && seconds <= high * 2,
                situation + ": expected roughly " + low + "-" + high + " s, got " + seconds);
    }

    // ------------------------------------------------------------------ the states

    @Test
    void theStatesArriveInOrder() {
        double hypoxic = secondsTo(0.0, Consciousness.State.HYPOXIC);
        double greyout = secondsTo(0.0, Consciousness.State.GREYOUT);
        double out = secondsTo(0.0, Consciousness.State.UNCONSCIOUS);

        assertTrue(hypoxic < greyout && greyout < out,
                "degradation must be graded, not a single step: "
                        + hypoxic + " / " + greyout + " / " + out);
    }

    /**
     * The interval is the whole point. There has to be enough time between "something
     * is wrong" and "you cannot act" to actually do something.
     */
    @Test
    void thereIsUsableTimeBetweenWarningAndCollapse() {
        double warned = secondsTo(0.0, Consciousness.State.HYPOXIC);
        double collapsed = secondsTo(0.0, Consciousness.State.UNCONSCIOUS);
        assertTrue(collapsed - warned > 4,
                "even in vacuum there should be seconds to react, got "
                        + (collapsed - warned));
    }

    @Test
    void classificationMatchesTheThresholds() {
        assertEquals(Consciousness.State.NORMAL, Consciousness.classify(1.0));
        assertEquals(Consciousness.State.HYPOXIC, Consciousness.classify(0.5));
        assertEquals(Consciousness.State.GREYOUT, Consciousness.classify(0.15));
        assertEquals(Consciousness.State.UNCONSCIOUS, Consciousness.classify(0.02));
    }

    // ---------------------------------------------------------------- recovery

    /**
     * Unconsciousness must be survivable. Someone dragged into air, or a suit that
     * starts supplying again, should recover — that is what makes a collapse a
     * situation rather than a death.
     */
    @Test
    void goodAirBringsYouBack() {
        double reserve = 0.02;
        for (int tick = 0; tick < 4000; tick++) {
            reserve = Consciousness.step(reserve, 21.0, 1.0, STEP);
        }
        assertEquals(Consciousness.State.NORMAL, Consciousness.classify(reserve),
                "breathable air must restore consciousness");
    }

    /** But recovery is slower than depletion, so a near miss cannot be farmed. */
    @Test
    void recoveryIsSlowerThanDepletion() {
        double drainTime = secondsTo(0.0, Consciousness.State.UNCONSCIOUS);

        double reserve = 0.02;
        double recoverTime = 0;
        for (int tick = 0; tick < 200_000; tick++) {
            reserve = Consciousness.step(reserve, 21.0, 1.0, STEP);
            if (Consciousness.classify(reserve) == Consciousness.State.NORMAL) {
                recoverTime = tick * STEP;
                break;
            }
        }
        assertTrue(recoverTime > drainTime,
                "reoxygenating should take longer than desaturating: "
                        + recoverTime + " vs " + drainTime);
    }

    // ---------------------------------------------------------------- exertion

    /**
     * Standing still has to be a real tactic when supply is short, which is also what
     * actual training teaches.
     */
    @Test
    void workingHardBurnsReserveFaster() {
        double resting = Consciousness.drainPerSecond(0.0, 1.0);
        double working = Consciousness.drainPerSecond(0.0, 3.0);
        assertTrue(working > resting * 2,
                "hard work should cost markedly more reserve");
    }

    // ------------------------------------------------------------------- the veil

    @Test
    void theScreenOnlyDarkensOnceGreyoutBegins() {
        assertEquals(0f, Consciousness.veilStrength(0.5), 1e-6);
        assertEquals(0f, Consciousness.veilStrength(Consciousness.GREYOUT_BELOW), 1e-6);
        assertTrue(Consciousness.veilStrength(0.15) > 0);
        assertEquals(1f, Consciousness.veilStrength(0.0), 1e-6);
    }

    // ------------------------------------------------------- what you are breathing

    /** A working suit makes the room irrelevant — that is what a regulator does. */
    @Test
    void aSupplyingSuitIgnoresTheRoomEntirely() {
        assertEquals(Consciousness.REGULATOR_PPO2_KPA,
                Consciousness.inspiredPpO2(true, false, 0.0), 1e-9);
        assertEquals(Consciousness.REGULATOR_PPO2_KPA,
                Consciousness.inspiredPpO2(true, true, 0.0), 1e-9);
    }

    /**
     * The case the old code conflated: no suit but real air is not the same as vacuum.
     * A thin room should be survivable for a while, not instantly lethal.
     */
    @Test
    void withoutASuitYouBreatheTheRoom() {
        assertEquals(12.0, Consciousness.inspiredPpO2(false, true, 12.0), 1e-9);
        assertEquals(0.0, Consciousness.inspiredPpO2(false, false, 21.0), 1e-9);
    }

    @Test
    void noEnclosureIsVacuumWhateverIsPassedForTheRoom() {
        assertEquals(0.0, Consciousness.inspiredPpO2(false, false, 0.0), 1e-9);
        assertEquals(0.0, Consciousness.inspiredPpO2(false, true, -5.0), 1e-9);
    }

    // ----------------------------------------------------- the rebalance invariant

    /**
     * The reserve is the single authority on what lack of oxygen costs you.
     *
     * <p>Room oxygen used to slow and damage the player on its own schedule while the
     * reserve was still nearly full — being punished twice for one problem, which is
     * what made mining in thin air impossible. The guard is that at every pressure the
     * room classifier calls bad, the reserve must still hand out a usable interval
     * before collapse. If someone reintroduces direct damage from {@link O2Status},
     * this is the assumption they will be breaking.
     */
    @Test
    void everyPressureTheRoomCallsBadStillLeavesTimeToAct() {
        for (double ppO2 = 0; ppO2 < 16.0; ppO2 += 0.25) {
            double seconds = Consciousness.usefulConsciousnessSeconds(ppO2);
            // Each band gets the time its severity earns. The floor for the worst case
            // is circulation time, which is short but is not nothing: nine seconds is
            // enough to step back through a door, and no physiology gives you more.
            double required = switch (O2Status.classify(ppO2)) {
                case SUFFOCATING -> 8;
                case SEVERE_HYPOXIA -> 25;
                case MILD_HYPOXIA -> 300;
                default -> 0;
            };
            assertTrue(seconds > required,
                    O2Status.classify(ppO2) + " at " + ppO2 + " kPa should leave more than "
                            + required + " s, got " + seconds);
        }
    }

    /** And worse air must always be worse, with no band inverting the order. */
    @Test
    void theIntervalShrinksMonotonicallyAsAirGetsWorse() {
        double previous = Double.POSITIVE_INFINITY;
        for (double ppO2 = 15.75; ppO2 >= 0; ppO2 -= 0.25) {
            double seconds = Consciousness.usefulConsciousnessSeconds(ppO2);
            assertTrue(seconds <= previous,
                    "thinner air gave more time at " + ppO2 + " kPa: "
                            + seconds + " vs " + previous);
            previous = seconds;
        }
    }

    /**
     * And the two must agree on which situations are bad at all, or the biomonitor
     * would be naming a problem the body is not having.
     */
    @Test
    void theRoomClassifierAndTheReserveAgreeOnWhatIsBad() {
        for (double ppO2 = 0; ppO2 <= 25.0; ppO2 += 0.5) {
            boolean roomSaysHypoxic = switch (O2Status.classify(ppO2)) {
                case MILD_HYPOXIA, SEVERE_HYPOXIA, SUFFOCATING -> true;
                default -> false;
            };
            boolean reserveDrains = Consciousness.drainPerSecond(ppO2, 1.0) > 0;
            if (roomSaysHypoxic) {
                assertTrue(reserveDrains,
                        "room calls " + ppO2 + " kPa hypoxic but the reserve is untroubled");
            }
        }
    }

    /** Reserve must stay in range whatever it is fed. */
    @Test
    void reserveStaysBounded() {
        assertEquals(0.0, Consciousness.step(0.0, 0.0, 5.0, 100), 1e-9);
        assertEquals(Consciousness.FULL,
                Consciousness.step(Consciousness.FULL, 50.0, 1.0, 100), 1e-9);
    }
}
