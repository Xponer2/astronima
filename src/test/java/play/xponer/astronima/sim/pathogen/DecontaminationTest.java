package play.xponer.astronima.sim.pathogen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The six scenarios from {@code design/decontamination.md} §4, written before the code. */
class DecontaminationTest {

    /** A booth lamp, W/m². Enough that a decade takes a handful of seconds. */
    private static final double LAMP = 6.0;

    /**
     * <strong>1. Equal doses take equal decades, not equal amounts.</strong>
     *
     * <p>The whole idea. If this is linear the machine is a progress bar and the lesson is gone.
     */
    @Test
    void theSecondTenSecondsTakesOffAsMuchAsTheFirstDidProportionally() {
        double start = 1.0;
        double halfway = Decontamination.afterUltraviolet(start, 10, LAMP);
        double end = Decontamination.afterUltraviolet(halfway, 10, LAMP);

        double first = Decontamination.decadesRemoved(start, halfway);
        double second = Decontamination.decadesRemoved(halfway, end);
        assertEquals(first, second, first * 0.12,
                "ten seconds took off a different number of decades the second time - then the "
                        + "player can read this as a progress bar and will misjudge every run");
        assertTrue(first > 0.5, "ten seconds under a booth lamp should be worth real progress");
    }

    /**
     * <strong>2. The lamp alone stalls, and it stalls somewhere visible.</strong>
     *
     * <p>Light cleans what it can see. A player who runs the lamp forever must hit a floor rather
     * than creep towards zero, or the second control has no reason to exist.
     */
    @Test
    void runningTheLampForeverStopsAtWhatItCannotSee() {
        double left = Decontamination.afterUltraviolet(1.0, 600, LAMP);
        assertEquals(Decontamination.SHADOWED_FRACTION, left, 1e-6,
                "ten minutes of ultraviolet went past what it can reach - then folds and palms "
                        + "and boot soles do not exist and the rinse is just a worse lamp");
        assertTrue(left > 0, "and it must actually stall rather than reach zero slowly");
    }

    /**
     * <strong>3. The rinse finishes what the lamp cannot.</strong>
     */
    @Test
    void waterGetsTheRestOfItAfterTheLampHasStopped() {
        double afterLight = Decontamination.afterUltraviolet(1.0, 60, LAMP);
        assertTrue(afterLight >= Decontamination.SHADOWED_FRACTION,
                "the lamp should have left the shadowed share behind");

        double afterWater = Decontamination.afterRinse(afterLight, 2.0);
        assertTrue(afterWater < Contamination.NEGLIGIBLE,
                "two litres after a full lamp run did not finish the job - then there is no way "
                        + "to actually get clean and the station is decoration");
    }

    /**
     * <strong>4. Water alone works too, and costs more of it.</strong>
     *
     * <p>Two routes to the same place. Neither method is strictly better, which is what makes
     * choosing between them a decision rather than an upgrade path.
     */
    @Test
    void aRinseOnItsOwnGetsThereAndCostsMoreWater() {
        double target = 0.01;
        double alone = Decontamination.litresOfRinseToReach(1.0, target);
        double afterLight = Decontamination.afterUltraviolet(1.0, 30, LAMP);
        double topUp = Decontamination.litresOfRinseToReach(afterLight, target);

        assertTrue(alone > 0, "water alone cannot reach a target - then the lamp is mandatory");
        assertTrue(topUp < alone,
                "running the lamp first saved no water at all, so there is no reason to use both");
        assertTrue(Decontamination.afterRinse(1.0, alone) <= target * 1.001,
                "the machine quoted a volume that does not actually reach the target");
    }

    /**
     * <strong>5. What the machine promises is what it delivers.</strong>
     *
     * <p>A quote made before committing is worth nothing if the run rounds the last decade up. And
     * an unreachable target has to come back as unreachable rather than as a large number that
     * quietly does not work.
     */
    @Test
    void theMachineQuotesATimeAndThatTimeIsHonest() {
        // 10 %, not 5 %. The first draft asked for 5 % and the model refused, correctly: 6 % of
        // the load is shadowed, so no amount of light reaches below it. That is the trap this
        // machine is built around and the test walked straight into it - which is the best
        // possible evidence that a player will too, and why the quote has to be shown up front.
        double target = 0.10;
        double seconds = Decontamination.secondsOfUltravioletToReach(1.0, target, LAMP);
        assertTrue(Double.isFinite(seconds),
                "the lamp should be able to reach 10 %, which is above what it cannot see");
        assertEquals(target, Decontamination.afterUltraviolet(1.0, seconds, LAMP), target * 0.02,
                "standing there for exactly as long as the machine asked did not get there");

        assertFalse(Double.isFinite(
                        Decontamination.secondsOfUltravioletToReach(1.0, 0.001, LAMP)),
                "the lamp claimed it could reach a target below what it can see - a player would "
                        + "stand in the booth waiting for a bar that is never going to move");
    }

    /**
     * <strong>6. Nothing ever reaches zero.</strong>
     *
     * <p>Because that is what the mathematics says, and a machine reporting "sterile" would be
     * lying about the one thing this whole system exists to teach.
     */
    @Test
    void nothingEverGetsAllTheWayToSterile() {
        assertTrue(Decontamination.afterRinse(1.0, 50) > 0,
                "fifty litres reported literally zero - the model is claiming sterility, which "
                        + "is the one thing it is supposed to teach you cannot buy");
        assertTrue(Decontamination.afterUltraviolet(1.0, 1e6, 100) > 0,
                "an absurd dose reported literally zero");
    }

    /**
     * <strong>7. The lamp needs real power (game-design audit #2, finding G).</strong>
     *
     * <p>{@code litSeconds} is real exposure time scaled by whatever fraction of the lamp's wanted
     * power actually arrived — {@link Decontamination#lampShouldRun} is the decision that keeps a
     * powerless booth from cleaning anyone for free.
     */
    @Test
    void zeroLitSecondsMeansTheLampNeverClaimsToHaveDoneAnything() {
        assertFalse(Decontamination.lampShouldRun(1.0, 0.0, LAMP),
                "no power delivered this tick must never let the lamp claim it did something");
    }

    @Test
    void anyRealPowerAtAllStillLightsTheLampRatherThanACliff() {
        // Power buys rate, never a discontinuity - the same law every ProcessingBlockEntity
        // already follows. A tiny powered fraction is still real exposure time.
        assertTrue(Decontamination.lampShouldRun(1.0, 1.0, LAMP),
                "a fully powered lamp against a filthy load has real work left to do");
        assertTrue(Decontamination.lampShouldRun(1.0, 0.01, LAMP),
                "a small but real powered fraction should still light the lamp, not do nothing");
    }

    @Test
    void aLoadThatIsAlreadyZeroNeverClaimsTheLampHasWorkLeft() {
        assertFalse(Decontamination.lampShouldRun(0.0, 1.0, LAMP),
                "an already-clean occupant must not report the lamp as still useful");
    }
}
