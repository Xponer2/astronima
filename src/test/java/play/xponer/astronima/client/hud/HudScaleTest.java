package play.xponer.astronima.client.hud;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Co2Status;
import play.xponer.astronima.sim.Gas;
import play.xponer.astronima.sim.O2Status;
import play.xponer.astronima.sim.magic.Coherence;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudScaleTest {
    /**
     * The instrument must never read green while the simulation is harming the
     * player: every colour boundary has to line up with the physiological one.
     */
    @Test
    void oxygenColourAgreesWithPhysiology() {
        for (double ppO2 = 0; ppO2 <= 40; ppO2 += 0.25) {
            int colour = HudScale.oxygenColor(ppO2);
            boolean safe = O2Status.classify(ppO2) == O2Status.NORMAL;
            assertEquals(safe, colour == HudScale.COLOR_GOOD,
                    "green must mean breathable, at ppO2=" + ppO2);
        }
    }

    @Test
    void carbonDioxideColourAgreesWithPhysiology() {
        for (double ppCO2 = 0; ppCO2 <= 8; ppCO2 += 0.05) {
            int colour = HudScale.carbonDioxideColor(ppCO2);
            boolean safe = Co2Status.classify(ppCO2) == Co2Status.NORMAL;
            assertEquals(safe, colour == HudScale.COLOR_GOOD,
                    "green must mean safe CO2, at ppCO2=" + ppCO2);
            boolean harmful = Co2Status.classify(ppCO2) == Co2Status.HIGH
                    || Co2Status.classify(ppCO2) == Co2Status.TOXIC;
            assertEquals(harmful, colour == HudScale.COLOR_BAD,
                    "red must mean actively harmful, at ppCO2=" + ppCO2);
        }
    }

    /**
     * Game-design audit #2, finding D: the suit-wear instrument's whole point is to warn before a
     * subsystem actually fails — green must not linger right up to the cliff edge.
     */
    @Test
    void suitWearColourWarnsBeforeTheSubsystemActuallyFails() {
        assertEquals(HudScale.COLOR_GOOD, HudScale.suitWearColor(1.0f));
        assertEquals(HudScale.COLOR_BAD, HudScale.suitWearColor(0.0f),
                "a worn-out subsystem must read as bad, not merely non-green");
        assertNotEquals(HudScale.COLOR_GOOD, HudScale.suitWearColor(0.1f),
                "10% remaining must not still read as fine");
    }

    @Test
    void barsStayWithinTheirTrack() {
        for (double value : new double[] { -5, 0, 1, 21, 500, Double.MAX_VALUE }) {
            float fraction = HudScale.fraction(value, HudScale.O2_FULL_SCALE_KPA);
            assertTrue(fraction >= 0f && fraction <= 1f, "out of range for " + value);
        }
        assertEquals(0f, HudScale.fraction(10, 0), 1e-6, "a zero scale must not divide");
    }

    @Test
    void temperatureScaleIsBipolarAndOrdered() {
        assertEquals(0f, HudScale.temperatureFraction(-100), 1e-6, "clamped cold");
        assertEquals(1f, HudScale.temperatureFraction(100), 1e-6, "clamped hot");
        assertTrue(HudScale.temperatureFraction(-40) < HudScale.temperatureFraction(0));
        assertTrue(HudScale.temperatureFraction(0) < HudScale.temperatureFraction(20));
        assertTrue(HudScale.temperatureFraction(20) < HudScale.temperatureFraction(50));
        // Comfortable reads green, freezing and scalding read red.
        assertEquals(HudScale.COLOR_GOOD, HudScale.temperatureColor(20));
        assertEquals(HudScale.COLOR_BAD, HudScale.temperatureColor(-10));
        assertEquals(HudScale.COLOR_BAD, HudScale.temperatureColor(60));
    }

    /** A composition strip is unreadable if two species share a colour. */
    @Test
    void everyGasHasADistinctColour() {
        Set<Integer> seen = new HashSet<>();
        for (Gas gas : Gas.values()) {
            int colour = HudScale.gasColor(gas);
            assertTrue(seen.add(colour), "duplicate colour for " + gas);
            assertNotEquals(0, colour >>> 24, "colour must be opaque for " + gas);
        }
    }

    /**
     * The supply bar has to change colour where a player's decision changes, not at
     * arbitrary points: amber is "turn back", red is "you are already late".
     */
    @Test
    void supplyColourMarksTheDecisionPoints() {
        assertEquals(HudScale.COLOR_GOOD, HudScale.supplyColor(100));
        assertEquals(HudScale.COLOR_GOOD, HudScale.supplyColor(26));
        assertEquals(HudScale.COLOR_WARN, HudScale.supplyColor(25));
        assertEquals(HudScale.COLOR_WARN, HudScale.supplyColor(11));
        assertEquals(HudScale.COLOR_BAD, HudScale.supplyColor(10));
        assertEquals(HudScale.COLOR_BAD, HudScale.supplyColor(0));
    }

    // ------------------------------------------------------------------ coherence

    @Test
    void coherenceFractionSpansTheModelsOwnFloorToTarget() {
        assertEquals(0f, HudScale.coherenceFraction(HudScale.COHERENCE_MIN_SCALE_S), 1e-6f);
        assertEquals(1f, HudScale.coherenceFraction(HudScale.COHERENCE_FULL_SCALE_S), 1e-6f);
        assertEquals(1f, HudScale.coherenceFraction(Double.POSITIVE_INFINITY), 1e-6f,
                "no limit must read as full, not empty");
        assertEquals(0f, HudScale.coherenceFraction(HudScale.COHERENCE_MIN_SCALE_S / 10.0), 1e-6f,
                "below the floor still clamps to empty");
    }

    @Test
    void coherenceFractionIsMonotonicOnTheLogScale() {
        double previous = -1;
        for (double exponent = -6; exponent <= 0; exponent += 0.5) {
            double seconds = Math.pow(10, exponent);
            double fraction = HudScale.coherenceFraction(seconds);
            assertTrue(fraction >= previous, "fraction must not fall as tau rises, at " + seconds + "s");
            previous = fraction;
        }
    }

    /**
     * design/astra-incognita.md §5's own worked example: cabin pressure and room temperature with
     * no isolation at all reads "tens of microseconds (unusable)" — the meter's worst colour, not
     * its middle one.
     */
    @Test
    void anUnisolatedCabinReadsBad() {
        double unisolatedTau = Coherence.totalSeconds(Coherence.breakdown(293.0, 40.0, 0.0, 0.0, 101.325, false));
        assertEquals(HudScale.COLOR_BAD, HudScale.coherenceColor(unisolatedTau),
                "an unisolated cabin (tau=" + unisolatedTau + "s) must not read as anything but bad");
    }

    @Test
    void aRealCryostatRunReadsGood() {
        // design/astra-incognita.md §5: "a pumped-down cryostat gives whole seconds (a real run)".
        double coldQuietVacuum = Coherence.totalSeconds(
                Coherence.breakdown(4.0, 0.0, 0.0, 0.0, 0.0, false));
        assertEquals(HudScale.COLOR_GOOD, HudScale.coherenceColor(coldQuietVacuum));
    }

    @Test
    void thePlayersOwnPresenceAlwaysReadsBad() {
        double withObserver = Coherence.totalSeconds(
                Coherence.breakdown(4.0, 0.0, 0.0, 0.0, 0.0, true));
        assertEquals(HudScale.COLOR_BAD, HudScale.coherenceColor(withObserver),
                "the observer clamp must read bad even at an otherwise perfect site");
    }
}
