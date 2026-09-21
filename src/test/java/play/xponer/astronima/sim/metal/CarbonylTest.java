package play.xponer.astronima.sim.metal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The chemistry underneath the refiner, at whatever temperature it is asked about.
 *
 * <p>{@code CarbonylRefinerBlockEntity} no longer has a player-set dial — it runs its own
 * temperature journey ({@code setpointK()}) — but the physics these tests check is independent
 * of who or what chooses the temperature, so it stays here rather than under the block entity.
 */
class CarbonylTest {

    /**
     * <em>"So it eats my carbon monoxide?"</em>
     *
     * <p><strong>No, and that is the whole idea.</strong> The gas is a carrier: it goes in,
     * carries the metal across, and comes back out. If a completed cycle consumed it, this
     * would be a fuel with an unusual name and the inversion — the hazard that becomes a
     * permanent tool — would be gone.
     */
    @Test
    void aCompletedCycleHandsTheCarbonMonoxideBack() {
        double nickel = 10;
        double co = 100;
        double held = 0;

        // Warm: the metal walks into the gas.
        for (int i = 0; i < 200; i++) {
            Carbonyl.Step step = Carbonyl.step(nickel, held, co,
                    Carbonyl.FORMING_COMPLETE_K, 0.1);
            nickel -= step.nickelCarried();
            held += step.nickelCarried();
            co -= step.coBound();
        }
        assertTrue(held > 9, "the charge barely moved into the gas: " + held + " of 10 mol");

        // Hot: it walks back out.
        double recovered = 0;
        for (int i = 0; i < 200; i++) {
            Carbonyl.Step step = Carbonyl.step(nickel, held, co,
                    Carbonyl.DECOMPOSING_COMPLETE_K, 0.1);
            held -= step.nickelPutDown();
            recovered += step.nickelPutDown();
            co += step.coReleased();
        }

        assertTrue(recovered > 9, "only " + recovered + " mol of nickel came back out");
        assertEquals(100, co, 0.5,
                "the cycle started with 100 mol of carbon monoxide and ended with " + co
                        + " - the carrier is being consumed, so this is a fuel with an unusual"
                        + " name and CO pockets are still just a hazard");
    }

    /**
     * <em>"Correct operation never accumulates" - checked at the temperature the real machine
     * actually runs at, not the two separate phases the test above happens to use.</em>
     *
     * <p>{@code CarbonylRefinerBlockEntity.setpointK()} holds one temperature,
     * {@link Carbonyl#DECOMPOSING_COMPLETE_K}, for an entire charge - forming and decomposing are
     * both fully saturated from the first tick, never staged the way
     * {@code aCompletedCycleHandsTheCarbonMonoxideBack} forms completely and only then decomposes.
     * That two-phase shape is exactly why this codebase's own leak found nothing wrong for as
     * long as it did: sequential first-order kinetics with equal rate constants for forming and
     * decomposing peaks the held intermediate at a real, substantial fraction of the whole charge
     * - proven here directly against the real machine's own constants (8 mol nickel,
     * {@code STEP_RATE} 0.02, {@code LEAK_FRACTION} 0.002, mirrored as literals so this stays
     * Minecraft-free per rule 1) rather than the two-phase shape that could never see it.
     */
    @Test
    void aWholeChargeAtTheRealSingleSetpointLosesNegligibleNickel() {
        final double stepRate = 0.02;
        final double leakFraction = 0.002;
        double nickelInCharge = 8.0;
        double carbonylHeld = 0.0;
        double totalLeaked = 0.0;

        for (int tick = 0; tick < 5000
                && (nickelInCharge > 1e-9 || carbonylHeld > 1e-9); tick++) {
            Carbonyl.Step step = Carbonyl.step(nickelInCharge, carbonylHeld, 1.0e18,
                    Carbonyl.DECOMPOSING_COMPLETE_K, stepRate);
            nickelInCharge -= step.nickelCarried();
            carbonylHeld += step.nickelCarried();
            carbonylHeld -= step.nickelPutDown();

            double leaked = carbonylHeld * leakFraction;
            carbonylHeld -= leaked;
            totalLeaked += leaked;
        }

        assertTrue(totalLeaked / 8.0 < 0.005,
                "a whole charge run correctly, never parked in the forming/decomposing gap, "
                        + "lost " + (totalLeaked / 8.0 * 100) + "% of its nickel to leak - "
                        + "setpointK()'s own doc comment claims this never accumulates");
    }

    /**
     * <em>"It is warm, it is running, and nothing is coming out."</em>
     *
     * <p><strong>The hazard, and it is not a stall.</strong> Between the two temperatures the
     * machine forms carbonyl perfectly well and never breaks it down — so it is working, and
     * filling with the most poisonous thing in the game. This is exactly the band
     * {@code CarbonylRefinerBlockEntity#setpointK()} now refuses to ever choose (it only ever
     * asks for {@link Carbonyl#DECOMPOSING_COMPLETE_K}, where forming and decomposing both run
     * at once) — proven here directly against the chemistry, independent of that policy, so a
     * future change to the automatic setpoint has something real to be checked against.
     */
    @Test
    void theGapBetweenTheTwoTemperaturesFormsPoisonAndNeverDestroysIt() {
        double midpoint = (Carbonyl.FORMING_COMPLETE_K + Carbonyl.DECOMPOSING_K) / 2;

        assertEquals(Carbonyl.Stage.HOLDING, Carbonyl.stageAt(midpoint));
        assertEquals(1.0, Carbonyl.formingFraction(midpoint), 1e-9,
                "the gap does not form carbonyl at all, so parking there is merely idle");
        assertEquals(0, Carbonyl.decomposingFraction(midpoint), 1e-9,
                "the gap breaks the carbonyl down, so there is no way to get this wrong and"
                        + " the temperature is a formality");
    }

    /**
     * <em>"How do I know which way to move the dial?"</em>
     *
     * <p>Four stages, and each one is a different instruction: warmer, hold, warmer again, or
     * you are there. A machine that reported only "working" would leave the player unable to
     * tell the safe half of its range from the lethal one.
     */
    @Test
    void everyPartOfTheRangeHasItsOwnName() {
        assertEquals(Carbonyl.Stage.COLD, Carbonyl.stageAt(290));
        assertEquals(Carbonyl.Stage.FORMING, Carbonyl.stageAt(Carbonyl.FORMING_K + 1));
        assertEquals(Carbonyl.Stage.HOLDING, Carbonyl.stageAt(Carbonyl.DECOMPOSING_K - 1));
        assertEquals(Carbonyl.Stage.DECOMPOSING, Carbonyl.stageAt(Carbonyl.DECOMPOSING_K + 1));
        assertEquals(Carbonyl.Stage.DECOMPOSING, Carbonyl.stageAt(900));
    }

    /**
     * <em>"I have metal and heat and it still will not run."</em>
     *
     * <p>Then there is no carrier. Four moles of carbon monoxide per mole of nickel, and with
     * none free nothing moves however hot it is — which is what makes the gas a resource worth
     * hunting rather than a formality.
     */
    @Test
    void withoutCarbonMonoxideNothingMovesHoweverHotItIs() {
        Carbonyl.Step step = Carbonyl.step(10, 0, 0, Carbonyl.FORMING_COMPLETE_K, 1.0);

        assertEquals(0, step.nickelCarried(), 1e-12);
        assertEquals(0, step.coBound(), 1e-12);

        // And it is limited by how much there is, not merely by its presence.
        Carbonyl.Step scarce = Carbonyl.step(10, 0, 4, Carbonyl.FORMING_COMPLETE_K, 1.0);
        assertEquals(1.0, scarce.nickelCarried(), 1e-9,
                "four moles of CO should carry exactly one mole of nickel");
    }

    /** Cold is cold: nothing forms below the onset, so a player can safely leave it off. */
    @Test
    void aColdRefinerIsInert() {
        Carbonyl.Step step = Carbonyl.step(10, 5, 100, 290, 1.0);

        assertEquals(0, step.nickelCarried(), 1e-12);
        assertEquals(0, step.nickelPutDown(), 1e-12);
        assertEquals(0, step.netCo(), 1e-12);
    }
}
