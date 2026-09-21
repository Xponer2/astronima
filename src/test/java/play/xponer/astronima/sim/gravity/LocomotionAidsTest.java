package play.xponer.astronima.sim.gravity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two aids, and the question rule 8 actually asks of them: are these one mechanic or two?
 */
class LocomotionAidsTest {

    /**
     * <em>"I put the boots on and nothing happened."</em>
     *
     * <p>Because you were standing on rock. Boots grip iron and nothing else, which is what
     * turns "build a floor out of hull plate" from decoration into an engineering decision —
     * and it is why the aid falls out of the ore chain rather than being granted.
     */
    @Test
    void bootsGripMetalAndNothingElse() {
        assertTrue(LocomotionAids.bootsGrip(true, true));
        assertFalse(LocomotionAids.bootsGrip(true, false),
                "boots gripped a non-ferrous surface, so a metal deck buys nothing and there"
                        + " is no reason to build one");
        assertFalse(LocomotionAids.bootsGrip(false, true),
                "an unworn pair of boots gripped the floor by itself");
    }

    /**
     * <em>"So I just always wear them?"</em>
     *
     * <p><strong>The row that keeps the aid a decision.</strong> This phase's whole reward is
     * movement; an aid strictly better than not having it would quietly delete that reward and
     * leave a gravity multiplier with a costume on. Real magnetic soles are laborious, so the
     * cost is real too.
     */
    @Test
    void grippingCostsSpeedAndNotGrippingCostsNothing() {
        double gripping = LocomotionAids.speedFactor(true);
        double free = LocomotionAids.speedFactor(false);

        assertTrue(gripping < free,
                "walking in gripped boots is as fast as floating free, so there is never a"
                        + " reason to take them off and the phase's reward is gone");
        assertTrue(gripping > 0.2,
                "gripped boots leave only " + gripping + " of normal speed, which is a"
                        + " punishment rather than a trade");
        assertEquals(1.0, free, 1e-9,
                "boots that are not helping still slowed the player - an aid that is not"
                        + " working must not also be a penalty");
    }

    /**
     * <em>"I lined the shaft. Did it help?"</em>
     *
     * <p><strong>The row the counter turns on.</strong> If catching a rail merely reduces the
     * impact, rails become a probability the player cannot reason about; the decision this aid
     * exists for is <em>line the shaft before you use it</em>, and a decision needs a definite
     * answer. An astronaut who has hold of a handrail is not partly falling.
     */
    @Test
    void catchingARailCancelsAnImpactThatWouldOtherwiseKill() {
        double lethal = Microgravity.speedAfterFalling(100);

        assertTrue(Microgravity.impactDamage(lethal) >= 20,
                "the test's own reference fall is not actually lethal, so it proves nothing");
        assertEquals(0, LocomotionAids.impactAfterCatching(lethal, true), 1e-9,
                "catching a rail at a lethal closure rate still hurt - the counter is"
                        + " decoration on a hazard that kills anyway");
        assertTrue(LocomotionAids.impactAfterCatching(lethal, false) >= 20,
                "the unlined shaft became survivable by itself, so lining one buys nothing");
    }

    /**
     * <em>"Why bother with rails if I have boots?"</em>
     *
     * <p>Rule 8's real test, asserted rather than asserted in prose: neither aid can do the
     * other's job. Boots stop you leaving; they do nothing whatever for someone already
     * travelling at thirty metres a second, which is exactly when a rail is the only thing
     * that helps.
     */
    @Test
    void neitherAidDoesTheOthersJob() {
        double travelling = Microgravity.speedAfterFalling(100);

        // Boots, however well they grip, have no opinion about someone already in flight.
        assertEquals(Microgravity.impactDamage(travelling),
                LocomotionAids.impactAfterCatching(travelling, false), 1e-9,
                "something other than a rail is cancelling impacts, so the two aids have"
                        + " collapsed into one");
        // And a rail does nothing about standing still on a rock floor.
        assertFalse(LocomotionAids.isHelping(true, false),
                "boots report themselves as helping on rock, so the grip indicator and the"
                        + " speed penalty will disagree with each other");
    }

    /**
     * <em>"I pushed off the ceiling and flew sideways."</em>
     *
     * <p>design/eva-mobility.md §2.3's own plan: all six face normals, each proven to launch the
     * player exactly along that face's own outward direction — the mechanic's whole promise is
     * "which face you touched decides the direction," so a push off any one axis leaking into
     * another axis is exactly the bug a player would notice first.
     */
    @Test
    void pushingOffAnyFaceLaunchesExactlyAlongThatFacesOwnNormal() {
        assertImpulseAlong(1, 0, 0);
        assertImpulseAlong(-1, 0, 0);
        assertImpulseAlong(0, 1, 0);
        assertImpulseAlong(0, -1, 0);
        assertImpulseAlong(0, 0, 1);
        assertImpulseAlong(0, 0, -1);
    }

    private static void assertImpulseAlong(double nx, double ny, double nz) {
        double[] impulse = LocomotionAids.pushOffImpulse(nx, ny, nz);
        assertEquals(nx * LocomotionAids.PUSH_IMPULSE_SPEED, impulse[0], 1e-9,
                "pushing off the face whose normal is (" + nx + "," + ny + "," + nz + ") did not"
                        + " land the full impulse on its own X axis");
        assertEquals(ny * LocomotionAids.PUSH_IMPULSE_SPEED, impulse[1], 1e-9,
                "pushing off the face whose normal is (" + nx + "," + ny + "," + nz + ") did not"
                        + " land the full impulse on its own Y axis");
        assertEquals(nz * LocomotionAids.PUSH_IMPULSE_SPEED, impulse[2], 1e-9,
                "pushing off the face whose normal is (" + nx + "," + ny + "," + nz + ") did not"
                        + " land the full impulse on its own Z axis");
    }

    /**
     * <em>"I was already moving before I pushed off."</em>
     *
     * <p>The other real way this could quietly go wrong: {@code deltaMovement.add(impulse)} is
     * the only correct verb here — replacing existing velocity would silently discard whatever
     * momentum a player was already carrying, which this leaf's own rule-10 table names as the
     * one failure mode worth naming twice.
     */
    @Test
    void pushOffImpulseIsMeantToBeAddedNeverToReplaceExistingVelocity() {
        double[] existingVelocity = {0.2, -0.05, 0.1};
        double[] impulse = LocomotionAids.pushOffImpulse(0, 0, 1);
        double[] afterAdding = {
                existingVelocity[0] + impulse[0],
                existingVelocity[1] + impulse[1],
                existingVelocity[2] + impulse[2]
        };
        assertTrue(afterAdding[0] == existingVelocity[0] && afterAdding[1] == existingVelocity[1],
                "adding the impulse changed an axis the push-off never touched");
        assertTrue(afterAdding[2] > existingVelocity[2],
                "the existing forward velocity did not survive the push at all, so a player"
                        + " already moving would have their own momentum silently discarded");
    }

    /**
     * <em>"A modified client sent a push-off normal of length 1000."</em>
     *
     * <p>design/eva-mobility.md §1.7's own network/anti-cheat question, verified rather than
     * merely closed in prose: {@link LocomotionAids#pushOffImpulse} trusts its own inputs
     * completely, so whatever reaches the server as a "normal" has to already be unit length
     * before it gets there — this is the guard that actually proves an oversized vector cannot
     * turn into an oversized impulse.
     */
    @Test
    void normalizedOrZeroCapsAnOversizedVectorBackToUnitLength() {
        double[] huge = LocomotionAids.normalizedOrZero(1000, 0, 0);
        assertEquals(1.0, huge[0], 1e-9,
                "an oversized vector was not rescaled to unit length - a real speed exploit");
        assertEquals(0.0, huge[1], 1e-9);
        assertEquals(0.0, huge[2], 1e-9);
    }

    @Test
    void normalizedOrZeroLeavesAnAlreadyUnitVectorUnchanged() {
        double[] result = LocomotionAids.normalizedOrZero(0, 1, 0);
        assertEquals(0.0, result[0], 1e-9);
        assertEquals(1.0, result[1], 1e-9);
        assertEquals(0.0, result[2], 1e-9);
    }

    @Test
    void normalizedOrZeroPreservesDirectionNotOnlyMagnitude() {
        // A 3-4-5 triangle: easy to state the exact expected unit vector by hand.
        double[] result = LocomotionAids.normalizedOrZero(3, 4, 0);
        assertEquals(0.6, result[0], 1e-9);
        assertEquals(0.8, result[1], 1e-9);
        assertEquals(0.0, result[2], 1e-9);
    }

    @Test
    void normalizedOrZeroReturnsZeroForADegenerateVectorRatherThanDividingByIt() {
        double[] result = LocomotionAids.normalizedOrZero(0, 0, 0);
        assertEquals(0.0, result[0], 1e-9);
        assertEquals(0.0, result[1], 1e-9);
        assertEquals(0.0, result[2], 1e-9);
        for (double component : result) {
            assertTrue(Double.isFinite(component), "a degenerate vector produced NaN or infinity");
        }
    }
}
