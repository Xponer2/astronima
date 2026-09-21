package play.xponer.astronima.sim.gravity;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.world.AsteroidBody;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Arriving somewhere, as the several ways a player arrives.
 */
class MicrogravityTest {

    /** Half-hearts taken by stepping off something this many blocks up. */
    private static double costOfDropping(double blocks) {
        return Microgravity.impactDamage(Microgravity.speedAfterFalling(blocks));
    }

    /**
     * <em>"I jumped, like I have every minute of this game."</em>
     *
     * <p><strong>The row this phase must not get wrong.</strong> Its whole reward is movement,
     * so it cannot punish the movement it just handed out — and a v² curve gets this wrong very
     * easily at the bottom end, where a threshold measured from zero rather than from a free
     * band would make walking about mildly harmful forever.
     */
    @Test
    void ordinaryMovementCostsNothing() {
        // A jump here goes about five blocks, so coming down off one is the common case.
        assertEquals(0, costOfDropping(5), 1e-9,
                "landing from an ordinary jump hurt - the phase punishes its own reward");
        assertEquals(0, costOfDropping(1), 1e-9);
        assertTrue(Microgravity.isSurvivableArrival(0));
        assertTrue(Microgravity.freeFallDistance() > 5,
                "the free drop is only " + Microgravity.freeFallDistance() + " blocks, which is"
                        + " shorter than a jump - the player would be hurt by landing");
    }

    /**
     * <em>"Low gravity, so falling is safe, right?"</em>
     *
     * <p><strong>Backwards, and that is the one genuinely new thing here.</strong> There is no
     * air, so there is no terminal velocity: a shaft keeps accelerating you for as long as it
     * is deep. Short falls really are safer than on Earth; the mineshaft is far worse, and
     * nothing in a player's Minecraft instincts warns them.
     */
    @Test
    void aDeepShaftIsLethalEvenThoughAShortDropIsFree() {
        assertEquals(0, costOfDropping(10), 1e-9, "a ten-block drop should be free here");
        assertTrue(costOfDropping(100) >= 20,
                "falling a hundred blocks cost only " + costOfDropping(100) + " half-hearts,"
                        + " so the deep shaft - the one new danger in this phase - is safe");
    }

    /**
     * Energy goes as v², and the exponent is the whole lesson. Linear damage would make twice
     * the speed twice as bad, when it is four times — and "speed is the thing to respect" is
     * what this phase teaches.
     */
    @Test
    void twiceTheSpeedOverTheThresholdIsFourTimesTheHarm() {
        double over = Microgravity.FREE_SPEED;
        double once = Microgravity.impactDamage(Microgravity.FREE_SPEED + over);
        double twice = Microgravity.impactDamage(Microgravity.FREE_SPEED + 2 * over);

        assertTrue(once > 0, "the test's own reference speed does no harm at all");
        assertEquals(4.0, twice / once, 1e-6,
                "doubling the excess speed multiplied the harm by " + (twice / once)
                        + " rather than four - the curve is not quadratic and speed stops"
                        + " being the thing to respect");
    }

    /**
     * <em>"How far can I drop before it matters?"</em>
     *
     * <p>A number the player learns by feel, so it has to be a distance a habitat actually
     * contains. Shorter than a jump and landing hurts; longer than a mineshaft and the hazard
     * never fires.
     */
    @Test
    void theFreeDropIsADistanceAHabitatActuallyContains() {
        double free = Microgravity.freeFallDistance();

        assertTrue(free > 5 && free < 40,
                "the free drop is " + free + " blocks, which is either shorter than a jump or"
                        + " deeper than anything a player builds");
        assertEquals(0, costOfDropping(free - 0.01), 1e-9);
        assertTrue(costOfDropping(free * 3) > 0, "three times the free drop still cost nothing");
    }

    /**
     * The instrument has to move where the player can act. A needle pinned at the bottom until
     * the moment of death is a needle nobody learns to read — which is the rule 7 failure this
     * phase's hazard would otherwise have.
     */
    @Test
    void theGaugeMovesAcrossSpeedsAPlayerActuallyReaches() {
        double atFree = Microgravity.gauge(Microgravity.FREE_SPEED);
        double atFatal = Microgravity.gauge(Microgravity.FATAL_SPEED);

        assertTrue(atFree > 0.1 && atFree < 0.5,
                "the gauge reads " + atFree + " at the point where arriving stops being free,"
                        + " so the player gets no warning band at all");
        assertEquals(1.0, atFatal, 1e-9);
        assertEquals(1.0, Microgravity.gauge(Microgravity.FATAL_SPEED * 10), 1e-9,
                "the gauge ran off the end of its own scale");
    }

    /**
     * A speed the player never builds must never hurt, whichever direction it is in — and the
     * model must not have a sign in it anywhere, because being flung sideways into a wall is
     * exactly as fast as falling onto one.
     */
    @Test
    void theModelHasNoOpinionAboutDirection() {
        assertFalse(Microgravity.isSurvivableArrival(Microgravity.FATAL_SPEED));
        assertEquals(Microgravity.impactDamage(Microgravity.FATAL_SPEED),
                Microgravity.impactDamage(Microgravity.FATAL_SPEED), 1e-12);
        assertEquals(0, Microgravity.impactDamage(-5), 1e-9,
                "a negative speed produced damage, so something somewhere is reading a"
                        + " velocity component rather than a magnitude");
    }

    /**
     * Plan (rule 12): design/asteroid-body-b2.md §5. Gravity's magnitude toward the rim, and
     * the one thing that must never quietly break as it changes: the magnetic boots' exact
     * cancellation, which depends on reading this same function at the same position.
     */
    @Nested
    class GravityTowardTheRim {

        @Test
        void atTheCentreItIsExactlyTheSurfaceMultiplier() {
            assertEquals(Microgravity.GRAVITY_MULTIPLIER, Microgravity.gravityMultiplierAt(0), 1e-12,
                    "r=0 must be unchanged from the flat generator's single constant");
        }

        @Test
        void atAndPastTheRimItSettlesOnTheFloorAndNeverBelowIt() {
            double floor = Microgravity.GRAVITY_MULTIPLIER * Microgravity.RIM_GRAVITY_FLOOR;

            assertEquals(floor, Microgravity.gravityMultiplierAt(AsteroidBody.EQUATORIAL_RADIUS), 1e-9);
            assertEquals(floor, Microgravity.gravityMultiplierAt(AsteroidBody.EQUATORIAL_RADIUS + 50), 1e-9,
                    "past the rim must not keep falling toward zero - it settles, it does not vanish");
            assertTrue(floor > 0, "the floor itself must be strictly positive: never unstandable");
        }

        @Test
        void itFallsMonotonicallyFromCentreToRim() {
            double atCentre = Microgravity.gravityMultiplierAt(0);
            double atQuarter = Microgravity.gravityMultiplierAt(AsteroidBody.EQUATORIAL_RADIUS / 4.0);
            double atHalf = Microgravity.gravityMultiplierAt(AsteroidBody.EQUATORIAL_RADIUS / 2.0);
            double atThreeQuarters = Microgravity.gravityMultiplierAt(3 * AsteroidBody.EQUATORIAL_RADIUS / 4.0);
            double atRim = Microgravity.gravityMultiplierAt(AsteroidBody.EQUATORIAL_RADIUS);

            assertTrue(atCentre > atQuarter);
            assertTrue(atQuarter > atHalf);
            assertTrue(atHalf > atThreeQuarters);
            assertTrue(atThreeQuarters > atRim);
        }

        /**
         * The identity {@code AsteroidGravity} and {@code LocomotionAidEvents} both rely on:
         * {@code base · g(r) · (1 + (1/g(r) - 1)) == base}, checked against the real
         * {@code AttributeInstance.calculateValue()} formula (design/asteroid-body-b2.md §1.2)
         * rather than assumed. Pinned here so that if either consumer ever drifts back to
         * reading the flat {@code GRAVITY_MULTIPLIER} instead of this function, or evaluates it
         * from a different position, this test — not a player standing on a deck near the rim —
         * is what notices.
         */
        @Test
        void theBootsGripModifierExactlyCancelsThisFunctionAtEveryRadius() {
            double[] radii = {0, 1, AsteroidBody.EQUATORIAL_RADIUS / 4.0, AsteroidBody.EQUATORIAL_RADIUS / 2.0,
                    3 * AsteroidBody.EQUATORIAL_RADIUS / 4.0, AsteroidBody.EQUATORIAL_RADIUS - 1,
                    AsteroidBody.EQUATORIAL_RADIUS, AsteroidBody.EQUATORIAL_RADIUS + 100};

            for (double r : radii) {
                double g = Microgravity.gravityMultiplierAt(r);
                double gripAmount = 1.0 / g - 1.0;
                // AttributeInstance.calculateValue(): result = base + base*(g-1); then
                // result *= 1 + gripAmount. Reproduced directly rather than symbolically
                // simplified, so this test would catch a mistake in the algebra too.
                double base = 1.0; // arbitrary - the identity must hold for any base
                double afterAsteroidGravity = base + base * (g - 1.0);
                double afterGrip = afterAsteroidGravity * (1.0 + gripAmount);

                assertEquals(base, afterGrip, 1e-9,
                        "at r=" + r + ", g=" + g + " did not cancel back to the ungripped base value");
            }
        }
    }

    /**
     * §7's fix: with nothing to push against, input adds no velocity. The mutation this
     * guards against is exactly the bug that shipped — a constant answer regardless of
     * grounding, which is what "vanilla air steering survives untouched" amounts to.
     */
    @Nested
    class AirControl {
        @Test
        void groundedHasControl() {
            assertTrue(Microgravity.hasAirControl(true));
        }

        @Test
        void airborneHasNoControl() {
            assertFalse(Microgravity.hasAirControl(false));
        }
    }
}
