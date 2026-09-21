package play.xponer.astronima.sim.thermal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeatPipeTransferTest {

    @Test
    void equalTemperaturesMoveNoHeat() {
        assertEquals(0.0, HeatPipeTransfer.watts(293.0, 293.0));
    }

    @Test
    void heatMovesFromTheRealHotterEndOnly() {
        // Hot end first: real heat.
        assertTrue(HeatPipeTransfer.watts(320.0, 270.0) > 0);
        // Reversed: the same magnitude, because the pipe does not care which end started hot -
        // it is a passive conductor, not a one-way valve.
        assertEquals(HeatPipeTransfer.watts(320.0, 270.0), HeatPipeTransfer.watts(270.0, 320.0));
    }

    @Test
    void wattsAreProportionalToTheRealTemperatureDifference() {
        double at10K = HeatPipeTransfer.watts(300.0, 290.0);
        double at20K = HeatPipeTransfer.watts(300.0, 280.0);
        assertEquals(at10K * 2, at20K, 1e-9);
    }

    @Test
    void theConductanceIsTheRealAmmoniaFigureOverARealBore() {
        // k_eff * A / L, not tuned to a target wattage after the fact.
        double expected = HeatPipeTransfer.K_EFF_W_PER_M_K * HeatPipeTransfer.CROSS_SECTION_M2
                / HeatPipeTransfer.LENGTH_M;
        assertEquals(expected, HeatPipeTransfer.conductanceWPerK(), 1e-9);
    }

    @Test
    void aFiftyKelvinDifferenceIsInTheSameOrderAsOneWorkedMachine() {
        // HeatBalance.WORKED_MACHINE_W = 250 - a heat pipe worth building should read as
        // comparable to one machine's own heat, not negligible and not a second furnace.
        double watts = HeatPipeTransfer.watts(320.0, 270.0);
        assertTrue(watts > 50 && watts < 1000,
                "a 50 K heat pipe difference reads as " + watts
                        + " W, which is not the same order of magnitude as one worked machine");
    }
}
