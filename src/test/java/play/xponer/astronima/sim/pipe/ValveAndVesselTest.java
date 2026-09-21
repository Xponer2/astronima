package play.xponer.astronima.sim.pipe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The valve's fourth-power throttle, and the tank's two pressure limits. */
class ValveAndVesselTest {

    // ------------------------------------------------------------------- valve

    /**
     * The counterintuitive fact a valve exists to teach: half open is a sixteenth of
     * the flow, because a valve is a bore and bores obey r^4.
     */
    @Test
    void halfOpenPassesASixteenthNotAHalf() {
        double full = Conduit.ofBlocks(1);
        double half = Valve.conductance(full, (Valve.SETTINGS - 1) / 2);
        assertEquals(1.0 / 16.0, half / full, 1e-9,
                "a valve at half bore must pass a sixteenth of full flow");
    }

    /** Shut is shut. A valve that leaks cannot isolate, which is why one is fitted. */
    @Test
    void shutMeansShut() {
        assertEquals(0.0, Valve.conductance(Conduit.ofBlocks(1), 0), 1e-12);
        assertEquals(0.0, Valve.openFraction(0), 1e-12);
        assertEquals(0.0, Valve.conductance(Conduit.ofBlocks(1), -3), 1e-12);
    }

    @Test
    void fullOpenIsTheUnrestrictedBore() {
        double full = Conduit.ofBlocks(1);
        assertEquals(full, Valve.conductance(full, Valve.SETTINGS - 1), full * 1e-9);
    }

    /** Opening further always passes more, with no setting where it goes backwards. */
    @Test
    void openingFurtherAlwaysPassesMore() {
        double full = Conduit.ofBlocks(1);
        double previous = -1;
        for (int setting = 0; setting < Valve.SETTINGS; setting++) {
            double conductance = Valve.conductance(full, setting);
            assertTrue(conductance > previous,
                    "setting " + setting + " passed no more than the one below it");
            previous = conductance;
        }
    }

    /** Most of the useful range is in the last part of the travel, as in real life. */
    @Test
    void mostOfTheRangeIsNearFullyOpen() {
        double full = Conduit.ofBlocks(1);
        double threeQuarters = Valve.conductance(full, Valve.SETTINGS - 2);
        assertTrue(threeQuarters < full * 0.4,
                "the step from nearly-open to open should still be the biggest one, got "
                        + threeQuarters / full);
    }

    // ------------------------------------------------------------------ vessel

    @Test
    void thereIsARealMarginBetweenWorkingAndBurst() {
        assertTrue(PressureVessel.BURST_PRESSURE_KPA
                        > PressureVessel.WORKING_PRESSURE_KPA * 2,
                "a pressure vessel needs a genuine safety factor, not a rounding");
    }

    @Test
    void conditionsFallInOrder() {
        assertEquals(PressureVessel.Condition.NOMINAL, PressureVessel.classify(0));
        assertEquals(PressureVessel.Condition.NOMINAL,
                PressureVessel.classify(PressureVessel.WORKING_PRESSURE_KPA));
        assertEquals(PressureVessel.Condition.OVERPRESSURE,
                PressureVessel.classify(PressureVessel.WORKING_PRESSURE_KPA + 1));
        assertEquals(PressureVessel.Condition.BURST,
                PressureVessel.classify(PressureVessel.BURST_PRESSURE_KPA));
    }

    /**
     * The gauge reads against the working pressure, not against burst. A tank at its
     * rating must read full, or the instrument is inviting you into the margin.
     */
    @Test
    void theGaugeReadsFullAtTheWorkingPressure() {
        assertEquals(1.0, PressureVessel.gauge(PressureVessel.WORKING_PRESSURE_KPA), 1e-9);
        assertEquals(0.5, PressureVessel.gauge(
                PressureVessel.WORKING_PRESSURE_KPA / 2), 1e-9);
        assertEquals(1.0, PressureVessel.gauge(PressureVessel.BURST_PRESSURE_KPA), 1e-9);
    }

    /** And the margin indicator only moves once the margin is actually being used. */
    @Test
    void theMarginOnlyMovesPastTheWorkingPressure() {
        assertEquals(0.0, PressureVessel.marginUsed(
                PressureVessel.WORKING_PRESSURE_KPA), 1e-9);
        assertEquals(1.0, PressureVessel.marginUsed(
                PressureVessel.BURST_PRESSURE_KPA), 1e-9);
        double halfway = (PressureVessel.WORKING_PRESSURE_KPA
                + PressureVessel.BURST_PRESSURE_KPA) / 2;
        assertEquals(0.5, PressureVessel.marginUsed(halfway), 1e-9);
    }
}
