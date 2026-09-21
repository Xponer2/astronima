package play.xponer.astronima.sim.physio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.HabitatStandard;

/** The seven scenarios from {@code design/chronic.md} §4, written before the code. */
class ChronicTest {

    private static final double TEN_MINUTES = 600;
    private static final Chronic.Condition LUNGS = Chronic.Condition.SCARRED_LUNGS;
    private static final Chronic.Condition MARROW = Chronic.Condition.MARROW_DAMAGE;
    private static final Chronic.Condition OSTEOPENIA = Chronic.Condition.OSTEOPENIA;

    /**
     * Lives badly until the condition is permanent, and gives up rather than hanging.
     *
     * <p>The first version of these tests waited on an unbounded loop. A mutation that made the
     * threshold unreachable did not fail them - it <strong>hung the build</strong>, and a test
     * that hangs instead of failing is worse than one that fails: it tells you nothing and costs
     * ten minutes to find out. Every loop that waits for a model to reach a state needs a bound
     * and a message.
     */
    private static Chronic scarredBy(Chronic.Condition condition) {
        Chronic body = new Chronic();
        for (int session = 0; session < 200; session++) {
            if (body.strain(condition, TEN_MINUTES)) {
                return body;
            }
        }
        throw new AssertionError(condition + " never became permanent in 200 long exposures - "
                + "the threshold is unreachable and no player will ever meet this condition");
    }

    /**
     * <strong>1. One bad day scars nothing.</strong>
     *
     * <p>A permanent consequence from a single mistake is a punishment. It has to take a habit,
     * because a habit is something a player can be shown and can change.
     */
    @Test
    void tenSolidMinutesInASporeFilledRoomDoesNotScarYou() {
        Chronic body = new Chronic();
        assertFalse(body.strain(LUNGS, TEN_MINUTES), "it announced a scar on the first exposure");
        assertFalse(body.hasScarred(LUNGS),
                "one long exposure left permanent damage - then a single mistake is forever and "
                        + "the player has no way to have avoided it");
        assertTrue(body.insultOf(LUNGS) > 0, "and it should still have counted for something");
    }

    /**
     * <strong>2. A careless month does.</strong>
     */
    @Test
    void livingInThatRoomForLongEnoughScarsYouPermanently() {
        Chronic body = new Chronic();
        boolean announced = false;
        for (int session = 0; session < 12 && !announced; session++) {
            announced = body.strain(LUNGS, TEN_MINUTES);
        }
        assertTrue(announced,
                "twelve long exposures never scarred - then the condition is unreachable and the "
                        + "whole system is a number nobody meets");
        assertTrue(body.hasScarred(LUNGS), "and it should be recorded as permanent");
    }

    /**
     * <strong>3. Rest genuinely undoes it — until it does not.</strong>
     *
     * <p>Recovery has to be real or the threshold is a delayed certainty for anybody who plays long
     * enough. And once it is crossed, resting must change nothing, because that is what permanent
     * means.
     */
    @Test
    void restingClearsTheDamageYouHaveNotYetDoneAndNoneOfTheDamageYouHave() {
        Chronic recovering = new Chronic();
        recovering.strain(LUNGS, TEN_MINUTES);
        recovering.rest(TEN_MINUTES * 6);
        assertEquals(0.0, recovering.insultOf(LUNGS), 1e-9,
                "an hour of clean air did not clear a single exposure - then every player scars "
                        + "eventually no matter how carefully they play");

        Chronic scarred = scarredBy(LUNGS);
        scarred.rest(TEN_MINUTES * 1000);
        assertTrue(scarred.hasScarred(LUNGS),
                "resting healed a scar - then nothing here is permanent and the threshold is a "
                        + "speed bump");
    }

    /**
     * <strong>4. A scarred player's habitat is not safe any more.</strong>
     *
     * <p>The instrument does not change and does not lie. The line on it does — and it is now
     * <em>their</em> line rather than the standard one.
     */
    @Test
    void aRoomAtTheHabitatStandardIsBreathableForOneBodyAndNotTheOther() {
        Chronic healthy = new Chronic();
        Chronic scarred = scarredBy(LUNGS);
        double room = HabitatStandard.BREATHABLE_PPO2_KPA;

        assertTrue(room >= healthy.ppO2FloorKPa(HabitatStandard.BREATHABLE_PPO2_KPA),
                "a room at the standard was not breathable for a healthy person, which would mean "
                        + "the standard is wrong rather than the person");
        assertTrue(room < scarred.ppO2FloorKPa(HabitatStandard.BREATHABLE_PPO2_KPA),
                "a scarred player found the standard habitat perfectly comfortable - then the "
                        + "condition costs nothing and changes no decision");
    }

    /**
     * <strong>5. Marrow damage turns a survivable infection into one that establishes.</strong>
     *
     * <p>Immunity is already a rate, so this needs no new model — what is lost is the margin that
     * let small problems be ignored.
     */
    @Test
    void aDamagedBodyLosesTheRaceItUsedToWin() {
        Chronic damaged = scarredBy(MARROW);
        assertTrue(damaged.immunityFactor() < new Chronic().immunityFactor(),
                "marrow damage left the immune response untouched - then it is a label rather "
                        + "than a condition");
        assertTrue(damaged.immunityFactor() > 0,
                "and it should not be zero: a body that cannot fight anything at all is a death "
                        + "sentence rather than a condition to manage");
    }

    /**
     * <strong>6. You can see it coming.</strong>
     *
     * <p>Rule 7, and the fairness argument: a permanent consequence a player could not see coming
     * is a punishment; one they watched approach for ten minutes is a decision.
     */
    @Test
    void theDamageIsReadableLongBeforeItBecomesPermanent() {
        Chronic body = new Chronic();
        body.strain(LUNGS, TEN_MINUTES * 3);

        assertFalse(body.hasScarred(LUNGS), "it should not have scarred this early");
        assertTrue(body.insultOf(LUNGS) > Chronic.SCARRING_THRESHOLD * 0.25,
                "after half an hour of it there was almost nothing on the gauge, so a player "
                        + "watching the instrument would get no warning at all");
        assertFalse(body.isHealthy(), "and the biomonitor should already have something to say");
    }

    /**
     * <strong>7. The shifts follow the standard rather than a number somebody typed.</strong>
     *
     * <p>If the habitat standard ever moves, a scarred player's floor has to move with it. A
     * hardcoded 19 kPa would silently become wrong the day somebody retunes the atmosphere.
     */
    @Test
    void theScarredFloorIsRelativeToTheStandardNotAFixedNumber() {
        Chronic scarred = scarredBy(LUNGS);
        double atStandard = scarred.ppO2FloorKPa(16.0);
        double atDouble = scarred.ppO2FloorKPa(32.0);

        assertEquals(atStandard * 2, atDouble, 1e-9,
                "the scarred floor did not track the base it was given - then retuning the "
                        + "habitat standard would silently leave this behind");
        assertEquals(16.0, new Chronic().ppO2FloorKPa(16.0), 1e-9,
                "a healthy body's floor is the standard and nothing else");
    }

    /**
     * <strong>8. A condition straining right now must not also be rested away the same tick.</strong>
     *
     * <p>The real bug design/gravity-debt.md §2 names: a single shared "was anything insulted"
     * boolean would let an independently-accruing condition quietly rest itself back to nothing
     * the instant a second, unrelated real cause exists. Excluding it is the real fix; every
     * other, unrelated condition must still recover normally in the same call.
     */
    @Test
    void restExcludingLeavesTheNamedConditionUntouchedButRestsEverythingElse() {
        Chronic body = new Chronic();
        body.strain(OSTEOPENIA, TEN_MINUTES);
        body.strain(LUNGS, TEN_MINUTES);
        double osteopeniaBefore = body.insultOf(OSTEOPENIA);
        double lungsBefore = body.insultOf(LUNGS);

        body.rest(TEN_MINUTES, java.util.Set.of(OSTEOPENIA));

        assertEquals(osteopeniaBefore, body.insultOf(OSTEOPENIA), 1e-9,
                "an excluded condition should not move at all, even while resting");
        assertTrue(body.insultOf(LUNGS) < lungsBefore,
                "a condition not excluded should still recover normally in the same call");
    }

    /** <strong>9. Targeted recovery touches only the one condition named.</strong> */
    @Test
    void restConditionTouchesOnlyTheNamedCondition() {
        Chronic body = new Chronic();
        body.strain(OSTEOPENIA, TEN_MINUTES);
        body.strain(LUNGS, TEN_MINUTES);
        double lungsBefore = body.insultOf(LUNGS);

        body.restCondition(OSTEOPENIA, TEN_MINUTES * 6);

        assertEquals(0.0, body.insultOf(OSTEOPENIA), 1e-9,
                "a real, targeted recovery session should clear real accumulated insult");
        assertEquals(lungsBefore, body.insultOf(LUNGS), 1e-9,
                "an unrelated condition must not move from a targeted session it was not part of");
    }

    /**
     * <strong>10. Real max health loss is continuous, and never reaches zero.</strong>
     *
     * <p>Osteopenia is the one condition here that does not move a line (design/gravity-debt.md
     * §1) - its own real effect has to scale smoothly with how far into it a body actually is,
     * not flip at the permanent threshold the way the other two conditions' own binary scarring
     * does. And rule 41's own "never zero on purpose" reasoning applies: a body that can absorb
     * no harm at all is unplayable, not merely hard.
     */
    @Test
    void maxHealthFactorIsContinuousAndNeverReachesZero() {
        Chronic healthy = new Chronic();
        assertEquals(1.0, healthy.maxHealthFactor(), 1e-9, "an untouched body has its full real health");

        Chronic partway = new Chronic();
        partway.strain(OSTEOPENIA, TEN_MINUTES);
        assertTrue(partway.maxHealthFactor() < 1.0, "some real accumulated insult should cost something");
        assertTrue(partway.maxHealthFactor() > 0.0, "and it should never reach zero, this early or ever");

        Chronic full = scarredBy(OSTEOPENIA);
        assertTrue(full.maxHealthFactor() > 0.0,
                "even a fully scarred body should keep a real, playable floor of max health");
        assertTrue(full.maxHealthFactor() < partway.maxHealthFactor(),
                "more real accumulated insult should cost strictly more than less");
    }
}
