package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import play.xponer.astronima.sim.chem.Graphitization.Charge;
import play.xponer.astronima.sim.chem.Graphitization.Step;

/**
 * The Graphitizer's one real hazard: hot carbon burns in air instead of reordering into graphite
 * or carbon fiber, and the room's own oxygen decides which happens, tick by tick.
 */
class GraphitizationTest {

    private static final double AMPLE_O2 = 1e9;

    /**
     * <em>"Purge the room and it comes out as graphite, or carbon fiber - clean, no gas spent."</em>
     */
    @Test
    void aMatchedHighSetpointRunConvertsTheWholeChargeCleanly() {
        Charge charge = Charge.of(10);
        double o2Spent = 0;
        double co2Made = 0;
        for (int i = 0; i < 500 && !charge.isSpent(); i++) {
            Step step = Graphitization.stepHighSetpoint(charge, 0, 0.1);
            o2Spent += step.o2ConsumedMol();
            co2Made += step.co2ProducedMol();
            charge = step.charge();
        }
        assertTrue(charge.isSpent(), "the charge never finished converting");
        assertEquals(10, charge.productMol(), 1e-6, "all ten moles should come out as product");
        assertEquals(0, o2Spent, 1e-9, "a purged room should spend no oxygen");
        assertEquals(0, co2Made, 1e-9, "and make no CO2");
    }

    /**
     * <em>"I ran it hot in a room I forgot to purge, and got smoke instead of graphite."</em>
     *
     * <p>The real hazard this machine has: hot carbon in air burns (C + O2 -&gt; CO2) faster than
     * it reorders, so an unpurged room does not stall the batch — it runs the combustion branch
     * instead, and the charge comes out as nothing.
     */
    @Test
    void oxygenAtTheHighSetpointBurnsTheChargeAwayInsteadOfConvertingIt() {
        Charge charge = Charge.of(10);
        for (int i = 0; i < 500 && !charge.isSpent(); i++) {
            charge = Graphitization.stepHighSetpoint(charge, AMPLE_O2, 0.1).charge();
        }
        assertTrue(charge.isSpent(), "the charge should still be consumed - just not into product");
        assertEquals(0, charge.productMol(), 1e-9,
                "a room with oxygen to spare should yield no graphite or carbon fiber at all");
    }

    /**
     * <em>"A door popped open for a second, then sealed again — did I lose the whole batch?"</em>
     *
     * <p>No: combustion is capped by whatever oxygen is actually on hand. A small, fixed supply
     * burns off and then the rest of the charge converts cleanly, exactly as real stoichiometry
     * says it should — one mole of oxygen costs exactly one mole of carbon, not the whole charge.
     */
    @Test
    void aLimitedOxygenSupplyBurnsOnlyThatMuchThenConvertsTheRest() {
        Step step = Graphitization.stepHighSetpoint(Charge.of(10), 3.0, 10.0);

        assertEquals(3, step.o2ConsumedMol(), 1e-9, "only the three available moles should burn");
        assertEquals(3, step.co2ProducedMol(), 1e-9, "one mole of CO2 per mole of oxygen spent");
        assertEquals(7, step.charge().productMol(), 1e-9,
                "the other seven moles should convert cleanly in the same step");
        assertEquals(0, step.charge().carbonMol(), 1e-9, "the whole ten-mole charge should be spent");
    }

    /**
     * <em>"I fed it pitch fiber but the room has no air in it — nothing is happening, and nothing
     * is lost either."</em>
     *
     * <p>Stabilization needs real oxygen to proceed at all; starved of it, the charge simply
     * waits, unlike the high setpoint's own combustion risk.
     */
    @Test
    void starvedOfOxygenTheLowSetpointStepDoesNothing() {
        Charge charge = Charge.of(10);
        for (int i = 0; i < 50; i++) {
            charge = Graphitization.stepLowSetpoint(charge, 0, 0.1);
        }
        assertEquals(10, charge.carbonMol(), 1e-9, "the charge should be untouched");
        assertEquals(0, charge.productMol(), 1e-9);
    }

    /** <em>"Air in the room, and the fiber stabilizes."</em> */
    @Test
    void oxygenPresentStabilizesTheWholeCharge() {
        Charge charge = Charge.of(10);
        for (int i = 0; i < 500 && !charge.isSpent(); i++) {
            charge = Graphitization.stepLowSetpoint(charge, AMPLE_O2, 0.1);
        }
        assertTrue(charge.isSpent());
        assertEquals(10, charge.productMol(), 1e-6);
    }
}
