package play.xponer.astronima.sim.power;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.thermal.HeatBalance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Electricity on a rock, as the several ways a player meets it.
 */
class PowerBalanceTest {

    /**
     * <em>"Every watt I use turns into heat I have to get rid of."</em>
     *
     * <p><strong>The row this whole tier turns on.</strong> On Earth waste heat is ignorable;
     * in vacuum it is the limiting factor, which is why the ISS carries acres of radiator. If
     * drawing power did not heat the room, this would be Forge Energy with SI labels on it —
     * and v0.4's entire apparatus (the trend arrow, the insulation, the buried walls) would
     * stay pointed one way instead of inverting.
     */
    @Test
    void everyWattDrawnIsAWattOfHeat() {
        for (double watts : new double[] {0, 37, 250, 1000}) {
            assertEquals(watts, PowerBalance.wasteHeatWatts(watts), 1e-9,
                    "a machine drawing " + watts + " W put "
                            + PowerBalance.wasteHeatWatts(watts) + " W into the room - power"
                            + " without heat is a resource bar, not this tier");
        }
    }

    /**
     * And the two energy sources must agree about the consequence. A hand-cranked machine
     * already heats its room by exactly what the operator puts in; a powered one running at
     * the same rate cannot heat it by something else, or the physics would change with the
     * energy source — which {@code machines.md} §7 forbids in as many words.
     */
    @Test
    void poweredAndCrankedMachinesAgreeAboutTheHeat() {
        double cranked = HeatBalance.machineWatts(1);
        double powered = PowerBalance.wasteHeatWatts(HeatBalance.WORKED_MACHINE_W);

        assertEquals(cranked, powered, 1e-9,
                "the same machine heats its room by " + cranked + " W on a handle and "
                        + powered + " W on a cable - the physics changed with the plug");
    }

    /**
     * <em>"I built a solar panel. Why is nothing running?"</em>
     *
     * <p>Because it is the belt. Sunlight there is a seventh of Earth's, so a panel makes
     * about as much as a bright lamp — and that is the fact that makes the first generator
     * feel like what it is and earns the rest of PLAN's chain instead of announcing it.
     */
    @Test
    void itTakesSevenPanelsToReplaceOnePersonOnAHandle() {
        double perPanel = PowerBalance.panelWatts(1.0);
        double crank = HeatBalance.WORKED_MACHINE_W;

        assertTrue(perPanel < crank / 4,
                "one panel makes " + perPanel + " W against a crank's " + crank
                        + " - solar in the belt is not feeble any more, and the whole"
                        + " motivation for fuel cells and an RTG has gone with it");
        assertTrue(Math.ceil(crank / perPanel) >= 5 && Math.ceil(crank / perPanel) <= 10,
                "it takes " + Math.ceil(crank / perPanel) + " panels to match one crank,"
                        + " which is either trivial or absurd rather than an array");
    }

    /** A panel in shadow makes nothing at all. Night is not a reduced output, it is none. */
    @Test
    void anUnlitPanelMakesNothing() {
        assertEquals(0, PowerBalance.panelWatts(0), 1e-12);
        assertEquals(0, PowerBalance.panelWatts(-1), 1e-12);
        assertTrue(PowerBalance.panelWatts(0.5) > 0);
    }

    /**
     * <em>"My cell says it is full and it keeps charging."</em>
     *
     * <p>Joules have to be conserved at both ends: a store cannot accept past its capacity and
     * cannot hand out what it does not hold. Both are the sort of bug that shows up as a base
     * that runs forever on one panel.
     */
    @Test
    void aStoreNeitherGainsNorLendsWhatItDoesNotHave() {
        assertEquals(200, PowerBalance.acceptable(800, 1000, 500), 1e-9,
                "a cell 800 J into a 1000 J capacity accepted more than the 200 J of room"
                        + " it had left");
        assertEquals(0, PowerBalance.acceptable(1000, 1000, 500), 1e-9);
        assertEquals(300, PowerBalance.drawn(300, 500), 1e-9,
                "a cell holding 300 J supplied a 500 J draw in full - it is inventing energy");
        assertEquals(500, PowerBalance.drawn(9000, 500), 1e-9);
    }

    /**
     * <em>"Six panels and it does not run at all?"</em>
     *
     * <p>It runs, more slowly. A machine that refused below its full draw would make the
     * difference between six panels and seven a cliff, when the honest answer is a rate — and
     * a rate is something a player can watch and reason about while they build the seventh.
     */
    @Test
    void partialSupplyBuysAPartialRateRatherThanNothing() {
        assertEquals(0.5, PowerBalance.speedFactor(125, 250), 1e-9);
        assertEquals(1.0, PowerBalance.speedFactor(250, 250), 1e-9);
        assertEquals(0, PowerBalance.speedFactor(0, 250), 1e-9);
    }

    /**
     * And power buys the <em>rate</em> and stops. Over-feeding a machine must not make it
     * better than it was designed to be — {@code machines.md} §7's contract, written before
     * this tier existed and the reason the ore chain's physics is safe from it.
     */
    @Test
    void moreThanRatedPowerBuysNothingExtra() {
        assertEquals(1.0, PowerBalance.speedFactor(10_000, 250), 1e-9,
                "forty times the rated draw made the machine run faster than it was built"
                        + " to - the energy source is changing the physics");
    }

    /** Joules are watt-seconds. If this ever needs a factor, something has gone wrong. */
    @Test
    void energyIsWattSecondsWithNoConversionAnywhere() {
        assertEquals(250 * 60.0, PowerBalance.joules(250, 60), 1e-9);
        assertEquals(0, PowerBalance.joules(-5, 60), 1e-9);
    }
}
