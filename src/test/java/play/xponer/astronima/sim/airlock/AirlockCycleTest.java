package play.xponer.astronima.sim.airlock;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.airlock.AirlockCycle.Fault;
import play.xponer.astronima.sim.airlock.AirlockCycle.Phase;
import play.xponer.astronima.sim.airlock.AirlockCycle.Result;
import play.xponer.astronima.sim.airlock.AirlockCycle.Sense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The airlock cycle, tested as the thing a player's life depends on rather than as a
 * table of numbers. The headline is the safety property — the two doors are never both
 * openable at once — asserted at every phase and again all the way through a real cycle.
 */
class AirlockCycleTest {

    private static final double HABITAT = 101.0;

    /** A sense at habitat pressure with both doors shut and the pump working — the resting case. */
    private static Sense idle(boolean commanded) {
        return new Sense(commanded, true, true, HABITAT, HABITAT, true, 0);
    }

    // ---- The safety invariant: never both doors unlocked -----------------------

    /**
     * The whole reason the block exists. If this ever passes with a mutant that unlocks
     * both doors somewhere, the airlock is a decompression trap.
     */
    @Test
    void noPhaseEverUnlocksBothDoors() {
        for (Phase phase : Phase.values()) {
            boolean bothOpen = !AirlockCycle.innerLocked(phase)
                    && !AirlockCycle.outerLocked(phase);
            assertFalse(bothOpen, "both doors unlock in " + phase
                    + " — that is an open path from habitat to vacuum");
        }
    }

    @Test
    void theInnerDoorOpensOnlyToTheHabitatAndTheOuterOnlyToVacuum() {
        for (Phase phase : Phase.values()) {
            assertEquals(phase != Phase.SEALED, AirlockCycle.innerLocked(phase),
                    "inner door lock wrong in " + phase);
            assertEquals(phase != Phase.VACUUM, AirlockCycle.outerLocked(phase),
                    "outer door lock wrong in " + phase);
        }
    }

    // ---- The pump runs only while pumping down ---------------------------------

    @Test
    void thePumpIsHeldOffExceptWhilePumpingDown() {
        for (Phase phase : Phase.values()) {
            assertEquals(phase == Phase.PUMPING, AirlockCycle.pumpEnabled(phase),
                    "pump enabled in the wrong phase: " + phase);
        }
    }

    // ---- SEALED transitions ----------------------------------------------------

    @Test
    void commandingACycleWithBothDoorsShutStartsThePumpDown() {
        Result r = AirlockCycle.step(Phase.SEALED, idle(true));
        assertEquals(Phase.PUMPING, r.phase());
        assertEquals(Fault.NONE, r.fault());
    }

    @Test
    void commandingWithADoorOpenRefusesAndSaysWhy() {
        Sense innerOpen = new Sense(true, false, true, HABITAT, HABITAT, true, 0);
        Result r = AirlockCycle.step(Phase.SEALED, innerOpen);
        assertEquals(Phase.SEALED, r.phase(), "it must not start pumping with a door open");
        assertEquals(Fault.DOORS_OPEN, r.fault());
    }

    @Test
    void anUncommandedSealedAirlockJustWaits() {
        Result r = AirlockCycle.step(Phase.SEALED, idle(false));
        assertEquals(Phase.SEALED, r.phase());
        assertEquals(Fault.NONE, r.fault());
    }

    // ---- PUMPING transitions ---------------------------------------------------

    @Test
    void pumpingContinuesWhileTheChamberStillHoldsAir() {
        Sense working = new Sense(false, true, true, 60.0, HABITAT, true, 100);
        Result r = AirlockCycle.step(Phase.PUMPING, working);
        assertEquals(Phase.PUMPING, r.phase());
        assertEquals(Fault.NONE, r.fault());
    }

    @Test
    void reachingTheRecoveryThresholdMovesOnToVentTheResidue() {
        Sense empty = new Sense(false, true, true,
                AirlockCycle.RECOVERY_THRESHOLD_KPA - 0.1, HABITAT, true, 400);
        Result r = AirlockCycle.step(Phase.PUMPING, empty);
        assertEquals(Phase.VENTING, r.phase());
    }

    @Test
    void aStalledPumpWithTheChamberStillFullMeansTheTankIsFull() {
        // Still well above the threshold, but the pump moved nothing this step.
        Sense stalled = new Sense(false, true, true, 55.0, HABITAT, false, 200);
        Result r = AirlockCycle.step(Phase.PUMPING, stalled);
        assertEquals(Phase.PUMPING, r.phase(), "a full tank must not open the airlock to vacuum");
        assertEquals(Fault.TANK_FULL, r.fault());
    }

    @Test
    void aChamberTooLargeToEvacuateTripsTheBackstop() {
        Sense grinding = new Sense(false, true, true, 40.0, HABITAT, true,
                AirlockCycle.MAX_PUMP_TICKS);
        Result r = AirlockCycle.step(Phase.PUMPING, grinding);
        assertEquals(Phase.PUMPING, r.phase());
        assertEquals(Fault.PUMP_TOO_SLOW, r.fault());
    }

    @Test
    void pressingTheControlAgainWhilePumpingDoesNothing() {
        // commanded=true, but PUMPING must ignore it and keep working the physics.
        Sense pressedAgain = new Sense(true, true, true, 60.0, HABITAT, true, 100);
        Result r = AirlockCycle.step(Phase.PUMPING, pressedAgain);
        assertEquals(Phase.PUMPING, r.phase(), "a second press must not skip the pump-down");
        assertEquals(Fault.NONE, r.fault());
    }

    // ---- VENTING transitions ---------------------------------------------------

    @Test
    void theResidueVentsForItsDurationThenReachesVacuum() {
        Sense midVent = new Sense(false, true, true, 2.0, HABITAT, true,
                AirlockCycle.VENT_TICKS - 1);
        assertEquals(Phase.VENTING, AirlockCycle.step(Phase.VENTING, midVent).phase());

        Sense vented = new Sense(false, true, true, 0.0, HABITAT, true, AirlockCycle.VENT_TICKS);
        assertEquals(Phase.VACUUM, AirlockCycle.step(Phase.VENTING, vented).phase());
    }

    @Test
    void pressingTheControlWhileVentingDoesNotSkipTheVent() {
        // commanded=true mid-vent must not cut the residual vent short and jump to vacuum.
        Sense pressedMidVent = new Sense(true, true, true, 2.0, HABITAT, true,
                AirlockCycle.VENT_TICKS - 1);
        assertEquals(Phase.VENTING, AirlockCycle.step(Phase.VENTING, pressedMidVent).phase(),
                "a press during the vent must not skip it");
    }

    // ---- VACUUM transitions ----------------------------------------------------

    @Test
    void anAirlockAtVacuumWaitsForTheReturnCommand() {
        assertEquals(Phase.VACUUM, AirlockCycle.step(Phase.VACUUM, idle(false)).phase());
    }

    @Test
    void commandingTheReturnWithTheOuterDoorShutRepressurises() {
        Sense outerShut = new Sense(true, true, true, 0.0, HABITAT, true, 50);
        Result r = AirlockCycle.step(Phase.VACUUM, outerShut);
        assertEquals(Phase.REPRESSURIZING, r.phase());
        assertEquals(Fault.NONE, r.fault());
    }

    @Test
    void commandingTheReturnWithTheOuterStillOpenToSpaceRefuses() {
        Sense outerOpen = new Sense(true, true, false, 0.0, HABITAT, true, 50);
        Result r = AirlockCycle.step(Phase.VACUUM, outerOpen);
        assertEquals(Phase.VACUUM, r.phase(), "it must not repressurise while open to vacuum");
        assertEquals(Fault.DOORS_OPEN, r.fault());
    }

    // ---- REPRESSURIZING transitions --------------------------------------------

    @Test
    void repressurisingHoldsUntilTheChamberIsNearlyBackToHabitatPressure() {
        Sense rising = new Sense(false, true, true, HABITAT * 0.5, HABITAT, true, 30);
        assertEquals(Phase.REPRESSURIZING,
                AirlockCycle.step(Phase.REPRESSURIZING, rising).phase());

        Sense full = new Sense(false, true, true, HABITAT, HABITAT, true, 60);
        assertEquals(Phase.SEALED, AirlockCycle.step(Phase.REPRESSURIZING, full).phase());
    }

    @Test
    void pressingTheControlWhileRepressurisingDoesNothing() {
        Sense pressed = new Sense(true, true, true, HABITAT * 0.5, HABITAT, true, 30);
        assertEquals(Phase.REPRESSURIZING,
                AirlockCycle.step(Phase.REPRESSURIZING, pressed).phase());
    }

    /**
     * The tank runs dry below the target: the cycle must complete with what it had, not
     * wait forever on air that does not exist. The chamber holds what the store could give
     * — exactly what a hand-built tambour would — and the shortfall is the player's
     * stored-air problem, visible on the gauge.
     */
    @Test
    void repressurisingWithAnEmptyTankCompletesRatherThanHangingForever() {
        Sense dryTank = new Sense(false, true, true, HABITAT * 0.4, HABITAT,
                /* moverCanHelp= */ false, 80);
        assertEquals(Phase.SEALED, AirlockCycle.step(Phase.REPRESSURIZING, dryTank).phase(),
                "an empty tank must end the refill, not hang the cycle below target");
    }

    /**
     * The arithmetic that forces the 90 % target: the vent discards up to
     * threshold/habitat of the air, so the tank can return at most that complement. The
     * target must sit below it or a chamber that started at habitat pressure can never
     * come home — the exact hang the empty-tank exit also guards against.
     */
    @Test
    void theRepressuriseTargetIsReachableFromWhatTheVentLeaves() {
        double ventLossFraction = AirlockCycle.RECOVERY_THRESHOLD_KPA / HABITAT;
        assertTrue(AirlockCycle.REPRESSURIZE_FRACTION < 1.0 - ventLossFraction,
                "the repressurise target demands back more air than venting leaves: "
                        + AirlockCycle.REPRESSURIZE_FRACTION + " vs "
                        + (1.0 - ventLossFraction));
    }

    // ---- The full cycle, as a player scenario ----------------------------------

    /**
     * <em>"I cycle out to space and back, and at no moment can I open both doors at once."</em>
     *
     * <p>Drives a complete out-and-back through the machine and asserts the safety invariant
     * at <strong>every</strong> phase it passes through — the one thing that, if it ever
     * failed, would kill the player rather than merely inconvenience them.
     */
    @Test
    void aFullCycleNeverExposesTheHabitatToVacuum() {
        Phase phase = Phase.SEALED;
        assertBothDoorsNeverOpen(phase);

        // Command the way out.
        phase = AirlockCycle.step(phase, idle(true)).phase();
        assertSame(Phase.PUMPING, phase);
        assertBothDoorsNeverOpen(phase);

        // Pump down: pressure falls tick by tick until the threshold.
        double pressure = HABITAT;
        int ticks = 0;
        while (phase == Phase.PUMPING) {
            pressure = Math.max(0, pressure - 8.0);
            Sense s = new Sense(false, true, true, pressure, HABITAT, true, ticks += 20);
            phase = AirlockCycle.step(phase, s).phase();
            assertBothDoorsNeverOpen(phase);
        }
        assertSame(Phase.VENTING, phase);

        // Vent the residue for its duration.
        int vent = 0;
        while (phase == Phase.VENTING) {
            Sense s = new Sense(false, true, true, 1.0, HABITAT, true, vent += 20);
            phase = AirlockCycle.step(phase, s).phase();
            assertBothDoorsNeverOpen(phase);
        }
        assertSame(Phase.VACUUM, phase);

        // At vacuum the outer opens; the player steps out and comes back, shuts it, returns.
        phase = AirlockCycle.step(phase, new Sense(true, true, true, 0.0, HABITAT, true, 40))
                .phase();
        assertSame(Phase.REPRESSURIZING, phase);
        assertBothDoorsNeverOpen(phase);

        // Repressurise from the tank until the chamber is back.
        double refill = 0.0;
        while (phase == Phase.REPRESSURIZING) {
            refill = Math.min(HABITAT, refill + 12.0);
            Sense s = new Sense(false, true, true, refill, HABITAT, true, 0);
            phase = AirlockCycle.step(phase, s).phase();
            assertBothDoorsNeverOpen(phase);
        }
        assertSame(Phase.SEALED, phase);
    }

    private static void assertBothDoorsNeverOpen(Phase phase) {
        assertFalse(!AirlockCycle.innerLocked(phase) && !AirlockCycle.outerLocked(phase),
                "both doors were openable in " + phase);
    }

    /** Every fault the machine can show must be reachable, or it is dead code. */
    @Test
    void everyFaultIsProducedBySomeRealArrangement() {
        assertSame(Fault.DOORS_OPEN, AirlockCycle.step(Phase.SEALED,
                new Sense(true, false, true, HABITAT, HABITAT, true, 0)).fault());
        assertSame(Fault.TANK_FULL, AirlockCycle.step(Phase.PUMPING,
                new Sense(false, true, true, 55.0, HABITAT, false, 100)).fault());
        assertSame(Fault.PUMP_TOO_SLOW, AirlockCycle.step(Phase.PUMPING,
                new Sense(false, true, true, 40.0, HABITAT, true, AirlockCycle.MAX_PUMP_TICKS))
                .fault());
        // NONE is produced by any normal progressing step.
        assertSame(Fault.NONE, AirlockCycle.step(Phase.SEALED, idle(false)).fault());
    }
}
