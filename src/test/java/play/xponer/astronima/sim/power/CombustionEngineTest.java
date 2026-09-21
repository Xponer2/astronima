package play.xponer.astronima.sim.power;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.thermal.HeatBalance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Running a generator through the night, as the several ways it goes wrong.
 */
class CombustionEngineTest {

    /**
     * <em>"Why is the workshop suddenly forty degrees?"</em>
     *
     * <p><strong>The row that makes this a machine rather than a fuel-to-watts converter.</strong>
     * Three quarters of the fuel's energy comes out as heat — that is what a small engine does,
     * it is why cogeneration exists, and it puts this tier's law at its most extreme. A cable
     * gives up one per cent per block; an engine gives up three quarters of everything.
     */
    @Test
    void aGeneratorIsMostlyAStove() {
        CombustionEngine.Burn burn = CombustionEngine.burn(10, 100, 60);

        assertTrue(burn.heatJ() > burn.electricalJ() * 2,
                "the engine made " + burn.electricalJ() + " J of power against "
                        + burn.heatJ() + " J of heat - it is a generator that happens to warm"
                        + " the room, when it should be a stove that happens to make power");
        assertEquals(burn.fuelMol() * CombustionEngine.METHANE_J_PER_MOL,
                burn.electricalJ() + burn.heatJ(), 1e-6,
                "power plus heat does not add up to the fuel's energy - some of it has simply"
                        + " gone");
    }

    /**
     * <em>"So it just makes power out of methane?"</em>
     *
     * <p>No: it takes your oxygen and hands you back carbon dioxide, and both of those are
     * things this game has already made expensive. Without the exhaust it would be a
     * fuel-to-watts converter with a chemistry-flavoured name.
     */
    @Test
    void itTakesOxygenAndReturnsCarbonDioxide() {
        CombustionEngine.Burn burn = CombustionEngine.burn(10, 100, 60);

        assertEquals(burn.fuelMol() * 2, burn.oxygenMol(), 1e-9,
                "CH4 + 2 O2 -> CO2 + 2 H2O; the engine burnt " + burn.fuelMol()
                        + " mol of fuel on " + burn.oxygenMol() + " mol of oxygen");
        assertEquals(burn.fuelMol(), burn.co2Mol(), 1e-9);
        assertEquals(burn.fuelMol() * 2, burn.waterMol(), 1e-9);
        assertTrue(burn.co2Mol() > 0, "the exhaust vanished, so the scrubber never learns of it");
    }

    /**
     * <em>"It is nearly out of gas and it stopped dead."</em>
     *
     * <p>It should be struggling, not stopped. A cliff at the last mole would make the
     * difference between enough methane and nearly enough invisible until it was too late; a
     * generator running slowly is a thing a player can see and act on.
     */
    @Test
    void runningShortThrottlesRatherThanStopping() {
        CombustionEngine.Burn plenty = CombustionEngine.burn(10, 100, 60);
        CombustionEngine.Burn trickle = CombustionEngine.burn(0.01, 100, 60);

        assertTrue(trickle.ran(), "an engine with a little fuel left made nothing at all");
        assertTrue(trickle.electricalJ() < plenty.electricalJ(),
                "a nearly-empty engine made as much as a full one");
        assertEquals(0.01, trickle.fuelMol(), 1e-9,
                "it burnt more fuel than was there");
    }

    /**
     * <em>"It has fuel and it still will not run."</em>
     *
     * <p>Because there is no air. Two faults that look identical from outside the machine and
     * need opposite responses — pipe more methane in, or get more oxygen in — so rule 18 says
     * the machine has to name which.
     */
    @Test
    void noFuelAndNoAirAreToldApart() {
        assertEquals(CombustionEngine.Stall.NO_FUEL, CombustionEngine.diagnose(0, 100));
        assertEquals(CombustionEngine.Stall.NO_AIR, CombustionEngine.diagnose(10, 0));
        assertEquals(CombustionEngine.Stall.RUNNING, CombustionEngine.diagnose(10, 100));

        assertFalse(CombustionEngine.burn(10, 0, 60).ran(),
                "an engine with no oxygen at all still burnt its fuel");
        assertFalse(CombustionEngine.burn(0, 100, 60).ran());
    }

    /**
     * <em>"Is it worth building at all?"</em>
     *
     * <p>It has to be able to run one machine, or it is an ornament — solar already makes
     * nothing at night and a cell holds fifteen minutes, which is the gap this exists to fill.
     * And it must not run six, or the array's feebleness stops mattering the moment a player
     * breaches a gas pocket.
     */
    @Test
    void itRunsAboutOneMachineAndNotSix() {
        double rated = CombustionEngine.RATED_WATTS;

        assertTrue(rated >= HeatBalance.WORKED_MACHINE_W,
                "the generator makes " + rated + " W against a machine's "
                        + HeatBalance.WORKED_MACHINE_W + " - it cannot run even one, so there"
                        + " is no reason to build it");
        assertTrue(rated < HeatBalance.WORKED_MACHINE_W * 3,
                "the generator makes " + rated + " W, enough for three machines at once - one"
                        + " breached gas pocket and the whole solar tier stops mattering");
    }
}
