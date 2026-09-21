package play.xponer.astronima.sim.gravity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/microgravity.md §8 — M1's other promise. Its own "Does what" row says impact damage's
 * whole content: kinetic energy per kilogram is ½v², so damage goes as v² <em>and there is a
 * speed below which a suited body simply absorbs it</em>. Only the first half ever shipped:
 * {@code Microgravity.impactDamage(double)} took no suit argument, and {@code KineticImpactEvents}
 * called it with nothing but the raw closure speed — a fully repaired, sealed, tanked suit and a
 * t-shirt took identical damage from an identical arrival. This is the guard for the fix, gated on
 * the same instantaneous "is the suit sealed right now" fact rule 88 built
 * ({@code SuitCondition#isCurrentlySealed}), not a third parallel computation.
 */
class MicrogravitySuitProtectionTest {

    /** Regression guard: nothing about the existing, suit-blind curve may have moved. */
    @Test
    void unsealedArrivalCostsExactlyWhatItAlwaysDid() {
        double[] speeds = {0, Microgravity.FREE_SPEED - 0.01, Microgravity.FREE_SPEED + 0.1,
                Microgravity.FATAL_SPEED, Microgravity.FATAL_SPEED * 3};
        for (double speed : speeds) {
            assertEquals(Microgravity.impactDamage(speed), Microgravity.impactDamage(speed, false),
                    1e-12, "an unsealed arrival at " + speed + " must match the un-suited curve"
                            + " exactly - existing callers (the HUD gauge, the old test suite)"
                            + " must not see any change");
        }
    }

    /** The row this document's own §4 test plan names as a variant and never had a code path for. */
    @Test
    void aSealedSuitForgivesASpeedThatWouldAlreadyHurtUnsealed() {
        // Halfway into the newly-forgiven band: enough over FREE_SPEED to already cost an
        // unsealed arrival something, but still short of the sealed threshold.
        double speed = Microgravity.FREE_SPEED + Microgravity.SUIT_ABSORPTION_SPEED / 2.0;

        assertTrue(Microgravity.impactDamage(speed, false) > 0,
                "this speed must already cost an unsealed arrival something, or the test proves"
                        + " nothing about the suit's own contribution");
        assertEquals(0, Microgravity.impactDamage(speed, true), 1e-9,
                "a sealed suit must absorb this arrival completely - it sits inside the suit's"
                        + " own bounded forgiveness band");
    }

    /** A suit must never be a liability, at any speed. */
    @Test
    void theSuitNeverCostsMoreThanNoSuitAtAnySpeed() {
        double[] speeds = {0, 0.1, Microgravity.FREE_SPEED, Microgravity.FREE_SPEED + 0.2,
                Microgravity.FATAL_SPEED, Microgravity.FATAL_SPEED * 2};
        for (double speed : speeds) {
            assertTrue(Microgravity.impactDamage(speed, true)
                            <= Microgravity.impactDamage(speed, false) + 1e-9,
                    "being sealed must never cost more than being unsealed, at speed " + speed);
        }
    }

    /**
     * "Bounded", not "scaled": the forgiveness is a fixed amount of speed, so its effect has to
     * shrink as a fraction of the hit the harder the arrival is. A suit that kept pace with speed
     * forever would quietly delete the hazard the way rule 8 refuses.
     */
    @Test
    void theProtectionIsBoundedNotProportional() {
        double farBeyondFatal = Microgravity.FATAL_SPEED * 5;

        assertTrue(Microgravity.impactDamage(Microgravity.FATAL_SPEED, true)
                        < Microgravity.impactDamage(Microgravity.FATAL_SPEED, false),
                "the suit must do something at FATAL_SPEED, or it is not protection at all");
        // A fixed speed offset against a quadratic curve still leaves both readings severe once
        // the arrival is many times fatal - the bound has a bound, and a sealed suit must not
        // still be reading as survivable there.
        assertTrue(Microgravity.impactDamage(farBeyondFatal, true) > 20,
                "at five times the fatal speed a sealed suit must not still read as survivable");
    }
}
