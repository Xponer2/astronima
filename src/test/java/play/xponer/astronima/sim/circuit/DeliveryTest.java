package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a run costs, and where the cost goes.
 *
 * <p>{@link #nothingIsEverLost()} is the one that carries this file. Every joule sent either
 * arrives or becomes heat — if that stops holding, this tier is a throughput number with SI
 * labels on it, which is the first thing {@code design/electrical.md} says it must not be.
 */
class DeliveryTest {

    /** Twenty blocks of ordinary 4 mm² iron: the design's worked example. */
    private static final double TWENTY_BLOCKS_OF_IRON =
            new Conductor(ConductorMaterial.IRON, Conductor.mm2(Conductor.STANDARD_MM2), 20.0)
                    .resistance(ConductorMaterial.REFERENCE_K);

    @Test
    void nothingIsEverLost() {
        for (double volts : new double[] {12, 48, 160, 600}) {
            Delivery.Split split = Delivery.send(250.0, 1.0, TWENTY_BLOCKS_OF_IRON, volts);
            assertEquals(250.0, split.offeredJ(), 1e-9,
                    "joules vanished at " + volts + " V");
            assertTrue(split.deliveredJ() >= 0 && split.heatJ() >= 0);
        }
    }

    /** The centrepiece: the same run, the same load, three voltages. */
    @Test
    void theBusVoltageDecidesWhatTheRunCosts() {
        double at12 = Delivery.send(250, 1, TWENTY_BLOCKS_OF_IRON, 12).heatJ();
        double at48 = Delivery.send(250, 1, TWENTY_BLOCKS_OF_IRON, 48).heatJ();
        double at160 = Delivery.send(250, 1, TWENTY_BLOCKS_OF_IRON, 160).heatJ();

        assertEquals(210.7, at12, 1.0);
        assertEquals(13.2, at48, 0.5);
        assertEquals(1.19, at160, 0.1);
        assertTrue(at12 / at160 > 150, "the whole decision is that this ratio is enormous");
    }

    /** Doubling the voltage quarters the loss, because the current is squared. */
    @Test
    void halvingTheCurrentQuartersTheWaste() {
        double at48 = Delivery.send(250, 1, TWENTY_BLOCKS_OF_IRON, 48).heatJ();
        double at96 = Delivery.send(250, 1, TWENTY_BLOCKS_OF_IRON, 96).heatJ();
        assertEquals(at48 / 4.0, at96, at48 / 40.0);
    }

    @Test
    void aShortRunLosesAlmostNothing() {
        double shortRun = new Conductor(ConductorMaterial.IRON,
                Conductor.mm2(Conductor.STANDARD_MM2), 1.0)
                .resistance(ConductorMaterial.REFERENCE_K);
        Delivery.Split split = Delivery.send(250, 1, shortRun, Delivery.BUS_VOLTS);
        assertTrue(split.efficiency() > 0.99, "one block should barely cost anything");
    }

    @Test
    void aBetterConductorDeliversMore() {
        double iron = Delivery.send(250, 1, TWENTY_BLOCKS_OF_IRON, 48).deliveredJ();
        double aluminium = Delivery.send(250, 1, new Conductor(ConductorMaterial.ALUMINIUM,
                Conductor.mm2(Conductor.STANDARD_MM2), 20.0)
                .resistance(ConductorMaterial.REFERENCE_K), 48).deliveredJ();
        assertTrue(aluminium > iron, "upgrading the metal has to be worth doing");
    }

    /**
     * A hopeless run delivers nothing rather than going negative — and all of it becomes heat,
     * which is what an undersized conductor actually does.
     */
    @Test
    void aRunThatCannotCarryItTurnsItAllToHeat() {
        double awful = new Conductor(ConductorMaterial.TITANIUM,
                Conductor.mm2(Conductor.SIGNAL_MM2), 400.0)
                .resistance(ConductorMaterial.REFERENCE_K);
        Delivery.Split split = Delivery.send(250, 1, awful, 12);
        assertEquals(0.0, split.deliveredJ(), 1e-9);
        assertEquals(250.0, split.heatJ(), 1e-9);
    }

    @Test
    void aRunWithNoResistanceLosesNothing() {
        Delivery.Split split = Delivery.send(250, 1, 0, 48);
        assertEquals(250.0, split.deliveredJ(), 1e-9);
        assertEquals(0.0, split.heatJ(), 1e-9);
    }

    @Test
    void sendingNothingCostsNothing() {
        assertEquals(0.0, Delivery.send(0, 1, TWENTY_BLOCKS_OF_IRON, 48).heatJ(), 1e-9);
        assertEquals(0.0, Delivery.send(-5, 1, TWENTY_BLOCKS_OF_IRON, 48).deliveredJ(), 1e-9);
    }

    /** Loss is a rate: the same joules pushed through faster cost more. */
    @Test
    void pushingItThroughFasterCostsMore() {
        double slow = Delivery.send(250, 2.0, TWENTY_BLOCKS_OF_IRON, 48).heatJ();
        double fast = Delivery.send(250, 0.5, TWENTY_BLOCKS_OF_IRON, 48).heatJ();
        assertTrue(fast > slow, "I2R is a rate, not a toll on the joule");
    }

    @Test
    void currentIsPowerOverVoltage() {
        assertEquals(250.0 / 48.0, Delivery.amps(250, 48), 1e-9);
        assertEquals(0.0, Delivery.amps(250, 0), 1e-9);
    }
}
