package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThermalRelaxationTest {
    private static final double TAU = ThermalRelaxation.TIME_CONSTANT_S;

    @Test
    void oneTimeConstantClosesSixtyThreePercent() {
        double result = ThermalRelaxation.step(1000, 300, TAU, TAU);
        assertEquals(300 + 700 * Math.exp(-1), result, 0.5);
    }

    @Test
    void convergesToTheBathFromEitherSide() {
        double hot = 3000;
        double cold = 100;
        for (int i = 0; i < 600; i++) {
            hot = ThermalRelaxation.step(hot, 293, 1.0, TAU);
            cold = ThermalRelaxation.step(cold, 293, 1.0, TAU);
        }
        assertEquals(293, hot, 0.5);
        assertEquals(293, cold, 0.5);
    }

    /**
     * The reported bug: an oxygen candle (or an explosion) used to leave a room at
     * hundreds of degrees permanently, because injected heat had nowhere to go.
     */
    @Test
    void injectedHeatDissipatesInsteadOfAccumulating() {
        RoomState room = new RoomState(1, 27,
                GasMixture.earthAir(27, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);

        // Four minutes of candle burn, with the structure absorbing heat as it goes.
        for (int step = 0; step < 480; step++) {
            room.addGasAt(Gas.OXYGEN, 100.0 / 480, 340.0);
            room.setTemperatureK(ThermalRelaxation.step(
                    room.temperatureK(), ThermalRelaxation.HABITAT_BATH_K, 0.5, TAU));
        }
        double celsius = room.temperatureK() - 273.15;
        assertTrue(celsius > 15 && celsius < 30,
                "a burning candle should barely warm the room, was " + celsius + " C");
    }

    @Test
    void postExplosionRoomsCoolDown() {
        double temperature = 3000;
        for (int i = 0; i < 240; i++) { // two minutes = two time constants
            temperature = ThermalRelaxation.step(temperature, 293, 0.5, TAU);
        }
        assertTrue(temperature < 700, "two minutes should take most of it, was " + temperature);
        for (int i = 0; i < 360; i++) { // five minutes total
            temperature = ThermalRelaxation.step(temperature, 293, 0.5, TAU);
        }
        assertTrue(temperature < 320, "and five minutes nearly all, was " + temperature);
    }
}
