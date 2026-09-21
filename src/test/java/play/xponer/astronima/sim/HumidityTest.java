package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumidityTest {
    @Test
    void saturationPressureMatchesKnownValues() {
        // Reference values from steam tables.
        assertEquals(0.611, Humidity.saturationPressureKPa(273.15), 0.005, "0 °C");
        assertEquals(2.339, Humidity.saturationPressureKPa(293.15), 0.02, "20 °C");
        assertEquals(7.38, Humidity.saturationPressureKPa(313.15), 0.1, "40 °C");
    }

    @Test
    void breathingRaisesHumidityUntilItCondenses() {
        RoomState room = new RoomState(1, 27,
                GasMixture.earthAir(27, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);
        for (int i = 0; i < 2000; i++) {
            Breathing.breathe(room, 0.5, 60.0);
        }
        assertTrue(Humidity.relativeHumidity(room) > 0.5, "exhaled vapor should build up");

        double condensed = Humidity.condense(room);
        if (condensed > 0) {
            assertTrue(Humidity.relativeHumidity(room) <= 1.0001, "condensation caps at saturation");
        }
    }

    /**
     * The same vapor load is comfortable warm and condensing cold: 18 mol in 27 m³
     * sits at ~1.6 kPa, below the 2.34 kPa ceiling at 20 °C but well above the
     * 0.70 kPa ceiling at 2 °C.
     */
    @Test
    void coldRoomsCondenseMuchSooner() {
        RoomState warm = new RoomState(1, 27, new GasMixture(), 293.0);
        RoomState cold = new RoomState(2, 27, new GasMixture(), 275.0);
        warm.gases().add(Gas.WATER_VAPOR, 18.0);
        cold.gases().add(Gas.WATER_VAPOR, 18.0);
        assertTrue(Humidity.relativeHumidity(cold) > Humidity.relativeHumidity(warm) * 2,
                "the same vapor is far closer to saturation when cold");
        assertEquals(0.0, Humidity.condense(warm), 1e-9, "warm room stays below saturation");
        assertTrue(Humidity.condense(cold) > 0, "cold room condenses");
    }

    /**
     * Regression: the Magnus denominator vanishes near 30 K and flips sign below it,
     * which used to invert the saturation curve into huge bogus values.
     */
    @Test
    void cryogenicTemperaturesStayPhysical() {
        for (double tempK : new double[] { 100, 40, 30.2, 30.0, 20, 5, 0.5 }) {
            double saturation = Humidity.saturationPressureKPa(tempK);
            assertTrue(saturation >= 0 && saturation < 0.01,
                    "saturation at " + tempK + " K should be ~0, was " + saturation);
        }
        // Monotonic through the clamp: colder is never wetter.
        assertTrue(Humidity.saturationPressureKPa(200) >= Humidity.saturationPressureKPa(100));
        assertTrue(Humidity.saturationPressureKPa(100) >= Humidity.saturationPressureKPa(20));

        RoomState cryo = new RoomState(9, 27, new GasMixture(), 25.0);
        cryo.gases().add(Gas.WATER_VAPOR, 5.0);
        assertTrue(Humidity.condense(cryo) > 0, "vapor must freeze out, not linger");
        assertFalse(Humidity.moldFavourable(cryo));
    }

    @Test
    void moldNeedsWarmthAndDamp() {
        RoomState damp = new RoomState(1, 27, new GasMixture(), 293.0);
        damp.gases().add(Gas.WATER_VAPOR, 20.0); // ~77 % RH at 20 °C in 27 m³
        assertTrue(Humidity.moldFavourable(damp));

        RoomState frozen = new RoomState(2, 27, new GasMixture(), 265.0);
        frozen.gases().add(Gas.WATER_VAPOR, 20.0);
        assertFalse(Humidity.moldFavourable(frozen), "too cold for mold, however damp");
    }
}
