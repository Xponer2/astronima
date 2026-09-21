package play.xponer.astronima.client.indicator;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.ore.Dehydroxylation;
import play.xponer.astronima.sim.ore.RetortProcess;
import play.xponer.astronima.sim.pipe.PressureVessel;
import play.xponer.astronima.sim.pipe.Valve;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A gauge that disagrees with the model is worse than no gauge, because it is trusted.
 * These assert the agreement rather than leaving it to be noticed in play.
 */
class PlumbingReadingsTest {

    @Test
    void theTankGaugeChangesBandExactlyWhereTheVesselDoes() {
        for (double kPa = 0; kPa < PressureVessel.BURST_PRESSURE_KPA * 1.2; kPa += 25) {
            Reading.Band expected = switch (PressureVessel.classify(kPa)) {
                case NOMINAL -> Reading.Band.NOMINAL;
                case OVERPRESSURE -> Reading.Band.WARNING;
                case BURST -> Reading.Band.CRITICAL;
            };
            assertEquals(expected, PlumbingReadings.tank(kPa).band(),
                    "gauge disagrees with the vessel model at " + kPa + " kPa");
        }
    }

    @Test
    void theTankGaugeReadsFullAtTheRatingNotAtBurst() {
        assertEquals(1.0, PlumbingReadings.tank(
                PressureVessel.WORKING_PRESSURE_KPA).fraction(), 1e-9);
        assertEquals(0.0, PlumbingReadings.tank(0).fraction(), 1e-9);
    }

    /** Stalled and unrouted need different fixes, so they must not look the same. */
    @Test
    void aStalledPumpAndAnUnroutedPumpAreDistinguishable() {
        Reading stalled = PlumbingReadings.pump(false, true);
        Reading unrouted = PlumbingReadings.pump(false, false);
        assertNotEquals(stalled.band(), unrouted.band());
        assertNotEquals(stalled.label(), unrouted.label());
    }

    @Test
    void aRunningPumpReadsNominal() {
        assertEquals(Reading.Band.NOMINAL, PlumbingReadings.pump(true, true).band());
    }

    /** A shut valve must read shut, or a valve cannot be trusted to isolate. */
    @Test
    void aShutValveReadsShut() {
        Reading shut = PlumbingReadings.valve(0);
        assertEquals(0.0, shut.fraction(), 1e-9);
        assertEquals(Reading.Band.IDLE, shut.band());
    }

    @Test
    void aFullyOpenValveReadsNominal() {
        assertEquals(Reading.Band.NOMINAL,
                PlumbingReadings.valve(Valve.SETTINGS - 1).band());
        assertEquals(1.0, PlumbingReadings.valve(Valve.SETTINGS - 1).fraction(), 1e-9);
    }

    /**
     * The valve shows bore and flow separately, because they differ by the fourth power
     * and showing only the bore would be a comfortable lie.
     */
    @Test
    void theValveLabelDistinguishesBoreFromFlow() {
        String label = PlumbingReadings.valve((Valve.SETTINGS - 1) / 2).label();
        assertTrue(label.contains("50% bore"), "expected the bore, got: " + label);
        assertTrue(label.contains("6% flow") || label.contains("7% flow"),
                "half bore is about a sixteenth of the flow, got: " + label);
    }

    // ---------------------------------------------------------------- worked machines

    /**
     * <em>"I took the item out and the progress stopped."</em>
     *
     * <p>The report {@code WorkState} was written for. Keeping the progress is intended —
     * half-crushed rock does not un-crush itself — but that is a kindness only if the player
     * can tell it from a fault, and until now the distinction lived exclusively inside the
     * machine's own menu. The gauge has to carry <em>both</em> halves: why it stopped, and
     * that the work is still there.
     */
    @Test
    void aStarvedMachineSaysSoAndSaysHowMuchItIsHolding() {
        Reading held = PlumbingReadings.machine(
                play.xponer.astronima.sim.machine.WorkState.STARVED, 0.8);

        assertEquals(Reading.Band.WARNING, held.band(),
                "an empty feed is the operator's own doing and trivially fixed - warn,"
                        + " do not alarm");
        assertTrue(held.label().contains("No feed"), "got: " + held.label());
        assertTrue(held.label().contains("80%"),
                "the gauge must say the progress was kept, or the player believes it was"
                        + " lost - got: " + held.label());
        assertEquals(0.8, held.fraction(), 1e-9);
    }

    /** An untouched machine reports the stall without a meaningless "0% held". */
    @Test
    void anIdleMachineDoesNotClaimToBeHoldingAnything() {
        Reading fresh = PlumbingReadings.machine(
                play.xponer.astronima.sim.machine.WorkState.STARVED, 0.0);

        assertEquals("No feed", fresh.label());
    }

    /** Working is not a warning, and cranking is visibly better than creeping. */
    @Test
    void aRunningMachineReadsAsRunning() {
        Reading cranking = PlumbingReadings.machine(
                play.xponer.astronima.sim.machine.WorkState.CRANKING, 0.5);
        Reading creeping = PlumbingReadings.machine(
                play.xponer.astronima.sim.machine.WorkState.CREEPING, 0.5);

        assertEquals(Reading.Band.NOMINAL, cranking.band());
        assertEquals(Reading.Band.IDLE, creeping.band());
        assertTrue(cranking.band() != creeping.band(),
                "someone at the handle must look different from nobody at the handle");
    }

    /**
     * Ruined material is not the same kind of problem as a full output tray.
     *
     * <p>One is metal already lost and the other is thirty seconds of tidying, so they must
     * not share a colour — the whole point of the band is that it carries the judgement.
     */
    @Test
    void aRuinedWorkpieceOutranksAFullOutput() {
        assertEquals(Reading.Band.CRITICAL, PlumbingReadings.machine(
                play.xponer.astronima.sim.machine.WorkState.SPOILED, 0.4).band());
        assertEquals(Reading.Band.WARNING, PlumbingReadings.machine(
                play.xponer.astronima.sim.machine.WorkState.BLOCKED, 0.4).band());
    }

    /** Every stall a machine can report has a gauge reading; none falls through. */
    @Test
    void everyWorkStateReads() {
        for (var state : play.xponer.astronima.sim.machine.WorkState.values()) {
            Reading reading = PlumbingReadings.machine(state, 0.3);
            assertTrue(!reading.label().isBlank(), state + " has no label");
            assertEquals(state.isWorking(),
                    reading.band() == Reading.Band.NOMINAL || reading.band() == Reading.Band.IDLE,
                    state + " colours itself as the opposite of what it is");
        }
    }

    // ---------------------------------------------------------------- scrubber

    /**
     * <em>"How would I know the cartridge was nearly gone?"</em>
     *
     * <p>Until now: you would not. The charge was computed, documented as "what the gauge
     * would read", and drawn by nothing — the only readout was a chat line you had to walk
     * over and click for. The band has to be anchored to the machine's own swap threshold,
     * or the gauge can say "fine" about a cartridge the block considers spent, which is
     * worse than no gauge because it is trusted.
     */
    @Test
    void theScrubberGaugeGoesCriticalExactlyWhereTheCartridgeBecomesSwappable() {
        Reading spent = PlumbingReadings.scrubber(
                play.xponer.astronima.sim.Scrubber.SWAP_THRESHOLD_FRACTION);
        assertEquals(Reading.Band.CRITICAL, spent.band(),
                "the gauge must call a swappable cartridge spent");
        assertEquals("cartridge spent", spent.label());

        Reading justAbove = PlumbingReadings.scrubber(
                play.xponer.astronima.sim.Scrubber.SWAP_THRESHOLD_FRACTION + 0.01);
        assertTrue(justAbove.band() != Reading.Band.CRITICAL,
                "a cartridge the machine still refuses to swap must not read as spent");
    }

    /** Full is nominal, low is a warning, and the bar tracks what is left. */
    @Test
    void theScrubberGaugeWarnsBeforeItIsTooLate() {
        assertEquals(Reading.Band.NOMINAL, PlumbingReadings.scrubber(1.0).band());
        assertEquals(Reading.Band.WARNING, PlumbingReadings.scrubber(0.15).band(),
                "the last quarter is when the room's CO2 starts climbing - warn there,"
                        + " not at the moment it stops working");
        assertTrue(PlumbingReadings.scrubber(0.8).fraction()
                        > PlumbingReadings.scrubber(0.3).fraction(),
                "the bar must fall as the absorbent is used");
    }

    // ---------------------------------------------------------------- airlock panel

    /** A gauge on a clean panel: no terminal to name. */
    private static Reading airlockGauge(
            play.xponer.astronima.sim.airlock.AirlockCycle.Fault cycleFault,
            double chamber, double habitat) {
        return PlumbingReadings.airlock(
                play.xponer.astronima.sim.airlock.AirlockCycle.Phase.PUMPING,
                play.xponer.astronima.airlock.AirlockResolver.Fault.NONE, cycleFault,
                play.xponer.astronima.sim.airlock.DeviceBinding.Role.PUMP,
                play.xponer.astronima.sim.airlock.DeviceBinding.Problem.NONE,
                chamber, habitat);
    }

    /**
     * A bad binding outranks everything, and it names <em>the device the player chose</em>.
     *
     * <p>This is rule 17 carried all the way to the lamp on the wall. The old gauge said
     * "needs two doors" — a statement about our search — and a player with two perfectly
     * good doors had nowhere to go with it. "outer door — not on the chamber" points at one
     * block they placed on purpose.
     */
    @Test
    void aBadlyCommissionedTerminalIsNamedOverEverythingElse() {
        Reading reading = PlumbingReadings.airlock(
                play.xponer.astronima.sim.airlock.AirlockCycle.Phase.PUMPING,
                play.xponer.astronima.airlock.AirlockResolver.Fault.NONE,
                play.xponer.astronima.sim.airlock.AirlockCycle.Fault.TANK_FULL,
                play.xponer.astronima.sim.airlock.DeviceBinding.Role.OUTER_DOOR,
                play.xponer.astronima.sim.airlock.DeviceBinding.Problem.NOT_ON_CHAMBER,
                50, 100);
        assertEquals("outer door — not on the chamber", reading.label(),
                "a commissioning fault must outrank a cycle fault, and must name the device");
        assertEquals(Reading.Band.WARNING, reading.band());
    }

    /** No chamber at all outranks even that: there is nothing for a terminal to be on. */
    @Test
    void aPanelOnNoChamberSaysSoFirst() {
        Reading reading = PlumbingReadings.airlock(
                play.xponer.astronima.sim.airlock.AirlockCycle.Phase.SEALED,
                play.xponer.astronima.airlock.AirlockResolver.Fault.NOT_SEALED,
                play.xponer.astronima.sim.airlock.AirlockCycle.Fault.NONE,
                play.xponer.astronima.sim.airlock.DeviceBinding.Role.OUTER_DOOR,
                play.xponer.astronima.sim.airlock.DeviceBinding.Problem.MISSING,
                50, 100);
        assertEquals("not sealed", reading.label());
    }

    /** A held cycle names its fault; a healthy one shows the phase and pressure. */
    @Test
    void aHeldCycleShowsItsFaultAndAHealthyOneItsPhase() {
        Reading held = airlockGauge(
                play.xponer.astronima.sim.airlock.AirlockCycle.Fault.TANK_FULL, 50, 100);
        assertEquals("tank full", held.label());
        assertEquals(Reading.Band.CRITICAL, held.band());

        Reading pumping = airlockGauge(
                play.xponer.astronima.sim.airlock.AirlockCycle.Fault.NONE, 50, 100);
        assertTrue(pumping.label().startsWith("pumping"),
                "expected the phase, got: " + pumping.label());
        assertEquals(0.5, pumping.fraction(), 1e-9,
                "the bar must be the chamber pressure against habitat");
    }

    /** The bar falls with the chamber, so a watcher sees the pump-down happen. */
    @Test
    void theAirlockBarTracksChamberPressure() {
        double higher = airlockGauge(
                play.xponer.astronima.sim.airlock.AirlockCycle.Fault.NONE, 80, 100).fraction();
        double lower = airlockGauge(
                play.xponer.astronima.sim.airlock.AirlockCycle.Fault.NONE, 20, 100).fraction();
        assertTrue(higher > lower, "the bar did not fall with the chamber");
    }

    /** Every band has to be distinguishable by colour, or the channel says nothing. */
    @Test
    void everyBandHasItsOwnColour() {
        HashSet<Integer> seen = new HashSet<>();
        for (Reading.Band band : Reading.Band.values()) {
            assertTrue(seen.add(new Reading(0.5, band, "").colour()),
                    "two bands share a colour: " + band);
        }
    }

    @Test
    void fractionsStayInRange() {
        assertEquals(1.0, new Reading(5, Reading.Band.NOMINAL, "").fraction(), 1e-9);
        assertEquals(0.0, new Reading(-2, Reading.Band.NOMINAL, "").fraction(), 1e-9);
    }

    /**
     * The retort's gauge must not praise the mistake.
     *
     * <p>Every other gauge in the mod means "more of this is more"; this one does not, and
     * a bar that simply filled with temperature would show its brightest, fullest reading
     * at exactly the setting that ruins the charge. So the bands are asserted directly: the
     * window is nominal, and past the ceiling is critical rather than merely high.
     */
    @Test
    void theRetortGaugeReadsAgainstTheWindowAndNotAgainstHotter() {
        // Just past complete conversion and well short of the ceiling: the place to be.
        Reading ideal = PlumbingReadings.retort(1.0, Dehydroxylation.COMPLETE_K + 20, RetortProcess.DEHYDROXYLATION);
        Reading ruinous = PlumbingReadings.retort(1.0, Dehydroxylation.SINTER_K + 100, RetortProcess.DEHYDROXYLATION);

        assertEquals(Reading.Band.NOMINAL, ideal.band(),
                "a retort inside its window should read as nominal");
        assertEquals(Reading.Band.CRITICAL, ruinous.band(),
                "a retort fusing its charge should read as critical, not as 'very hot'");
        assertTrue(ruinous.fraction() > ideal.fraction(),
                "the needle should still rise with temperature - it is the colour that"
                        + " carries the judgement, not the position");
    }

    /** A mirror in the dark says so, rather than showing a believable cold number. */
    @Test
    void anUnlitRetortSaysThereIsNoSunRatherThanReadingZeroKelvin() {
        Reading dark = PlumbingReadings.retort(0.0, 0.0, RetortProcess.DEHYDROXYLATION);
        assertEquals(Reading.Band.IDLE, dark.band());
        assertTrue(dark.label().toLowerCase().contains("sun"),
                "a gauge reading '0 K' invites the player to tighten the focus, which"
                        + " cannot possibly help: " + dark.label());
    }

    /** Below the onset it is idle, not warning: nothing is wrong, nothing is happening. */
    @Test
    void aColdRetortIsIdleRatherThanAlarming() {
        assertEquals(Reading.Band.IDLE,
                PlumbingReadings.retort(1.0, Dehydroxylation.ONSET_K - 100, RetortProcess.DEHYDROXYLATION).band());
    }

    /**
     * The condenser has to be worth walking to, or not, from across the room.
     *
     * <p>Its only readout used to be a chat line, so "it has nothing for you" and "it is
     * broken" looked identical until you had already crossed the habitat to ask.
     */
    @Test
    void theCondenserSaysWhetherThereIsAnythingToCollect() {
        Reading ready = PlumbingReadings.condenser(3, 0.2);
        Reading working = PlumbingReadings.condenser(0, 0.4);

        assertEquals(Reading.Band.NOMINAL, ready.band(),
                "a condenser holding bottles should read as having something for you");
        assertEquals(Reading.Band.IDLE, working.band(),
                "one that is still filling is idle, not faulty");
        assertTrue(ready.label().contains("3"),
                "the count is the whole point of walking over: " + ready.label());
        assertTrue(working.label().contains("40"),
                "a partial fill should say how far along it is: " + working.label());
    }

    /** One bottle, not "1 bottles" — a gauge that reads wrong is read less. */
    @Test
    void aSingleBottleIsNotPluralised() {
        assertTrue(PlumbingReadings.condenser(1, 0).label().endsWith("bottle"),
                PlumbingReadings.condenser(1, 0).label());
    }
}
