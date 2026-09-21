package play.xponer.astronima.sim.power;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.thermal.HeatBalance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The second generator, and the question rule 8 asks of it: is this a different machine?
 */
class FuelCellTest {

    /**
     * <em>"Why would I build this instead of the burner?"</em>
     *
     * <p><strong>The row the whole slice turns on, and it is not efficiency.</strong> It is
     * oxygen per megajoule — because after v0.33.8 oxygen is the most expensive substance in
     * the game, and a power source that is merely "more efficient" in joules is a number.
     * Cheaper in the currency that hurts is a decision.
     */
    @Test
    void aFuelCellIsFarCheaperInTheCurrencyThatHurts() {
        double cell = FuelCell.oxygenPerMegajoule(FuelCell.O2_PER_FUEL,
                FuelCell.HYDROGEN_J_PER_MOL, FuelCell.EFFICIENCY);
        double engine = FuelCell.oxygenPerMegajoule(CombustionEngine.O2_PER_FUEL,
                CombustionEngine.METHANE_J_PER_MOL, CombustionEngine.THERMAL_EFFICIENCY);

        assertTrue(cell < engine / 2,
                "the cell spends " + cell + " mol of oxygen per MJ against the engine's "
                        + engine + " - it is not enough cheaper to be worth digging deep for"
                        + " hydrogen, so nobody will ever build one");
    }

    /**
     * <em>"And it does not cook the room."</em>
     *
     * <p>The other half of why you would want it: a fuel cell is not a heat engine, so it is
     * not under the Carnot ceiling and it does not throw three quarters of its fuel away warm.
     * In a habitat that is already too hot — which is where this tier eventually puts every
     * player — that is the reason to switch.
     */
    @Test
    void itRunsFarCoolerThanTheEngineForTheSamePower() {
        FuelCell.Run cell = FuelCell.run(10, 100, 60);
        CombustionEngine.Burn engine = CombustionEngine.burn(10, 100, 60);

        double cellHeatPerJoule = cell.heatJ() / cell.electricalJ();
        double engineHeatPerJoule = engine.heatJ() / engine.electricalJ();

        assertTrue(cellHeatPerJoule < engineHeatPerJoule / 2,
                "per joule of power the cell makes " + cellHeatPerJoule + " of heat against the"
                        + " engine's " + engineHeatPerJoule + " - it is just as much a stove,"
                        + " so there is no cool option and the choice collapses");
        assertEquals(cell.fuelMol() * FuelCell.HYDROGEN_J_PER_MOL,
                cell.electricalJ() + cell.heatJ(), 1e-6,
                "power plus heat does not add up to the fuel's energy");
    }

    /**
     * <em>"Where did the water come from?"</em>
     *
     * <p>H₂ + ½O₂ → H₂O, and the exhaust matters as much as the power: water is something the
     * dehumidifier bottles, where the engine's carbon dioxide is something a finite cartridge
     * has to absorb. Waste becomes a resource, which is this mod's recurring theme.
     */
    @Test
    void itsExhaustIsWaterAndTheStoichiometryHolds() {
        FuelCell.Run run = FuelCell.run(10, 100, 60);

        assertEquals(run.fuelMol() * 0.5, run.oxygenMol(), 1e-9,
                "H2 + 1/2 O2 -> H2O; it used " + run.oxygenMol() + " mol of oxygen for "
                        + run.fuelMol() + " mol of hydrogen");
        assertEquals(run.fuelMol(), run.waterMol(), 1e-9);
        assertTrue(run.waterMol() > 0, "the exhaust vanished, so nothing downstream sees it");
    }

    /**
     * <em>"It has hydrogen and it still will not run."</em>
     *
     * <p>Then it is short of oxygen — and those are <em>completely different journeys</em>. One
     * is a trip into the deep rock for a rare pocket; the other is a valve on a tank you already
     * have. Rule 18: a block that says only "stopped" sends the player on the wrong one.
     */
    @Test
    void beingShortOfEachGasIsToldApart() {
        assertEquals(FuelCell.Stall.NO_HYDROGEN, FuelCell.diagnose(0, 100));
        assertEquals(FuelCell.Stall.NO_OXYGEN, FuelCell.diagnose(10, 0));
        assertEquals(FuelCell.Stall.RUNNING, FuelCell.diagnose(10, 100));

        assertFalse(FuelCell.run(10, 0, 60).ran());
        assertFalse(FuelCell.run(0, 100, 60).ran());
    }

    /** It must still be able to run a machine, or it is an ornament however elegant. */
    @Test
    void itRunsAboutOneMachine() {
        assertEquals(HeatBalance.WORKED_MACHINE_W, FuelCell.RATED_WATTS, 1e-6,
                "the cell makes " + FuelCell.RATED_WATTS + " W against a machine's "
                        + HeatBalance.WORKED_MACHINE_W);
    }

    /** Running short delivers less rather than nothing, as the engine does. */
    @Test
    void runningShortThrottlesRatherThanStopping() {
        FuelCell.Run trickle = FuelCell.run(0.001, 100, 60);

        assertTrue(trickle.ran());
        assertEquals(0.001, trickle.fuelMol(), 1e-12, "it used more hydrogen than was there");
    }
}
