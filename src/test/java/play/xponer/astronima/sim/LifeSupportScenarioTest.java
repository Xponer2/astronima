package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whole-system simulations run entirely outside Minecraft — the "prove the physics
 * before integrating" layer. Each scenario steps the sim at the real in-game cadence
 * (0.5 s atmosphere steps) for hours of simulated time and asserts the emergent
 * behavior the game design depends on.
 */
class LifeSupportScenarioTest {
    private static final double STEP_SECONDS = 0.5;
    private static final double METABOLISM_SCALE = 60.0;

    /** Scrubber model matching ScrubberBlockEntity: first-order in ppCO2. */
    private static final double SCRUBBER_RATE_MOL_PER_S_PER_KPA = 0.05;

    /** Candle model matching OxygenCandleBlockEntity: 100 mol over 240 s. */
    private static final double CANDLE_O2_PER_SECOND = 100.0 / 240.0;

    /**
     * A crewed base room with a scrubber and a stock of candles, run for 4 simulated
     * hours: the crew member must stay alive indefinitely, with CO2 held at a
     * comfortable equilibrium by the scrubber and O2 topped up by candle burns.
     */
    @Test
    void crewedRoomWithScrubberAndCandlesIsIndefinitelySurvivable() {
        RoomState room = new RoomState(1, 64,
                GasMixture.earthAir(64, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);
        double candleSecondsLeft = 0;
        int candlesUsed = 0;

        for (double t = 0; t < 4 * 3600; t += STEP_SECONDS) {
            Breathing.breathe(room, STEP_SECONDS, METABOLISM_SCALE);

            double ppCO2 = room.partialPressureKPa(Gas.CARBON_DIOXIDE);
            room.removeGas(Gas.CARBON_DIOXIDE,
                    SCRUBBER_RATE_MOL_PER_S_PER_KPA * ppCO2 * STEP_SECONDS);

            // Crew behavior: light a candle when O2 drops toward the warning band.
            if (candleSecondsLeft <= 0 && room.partialPressureKPa(Gas.OXYGEN) < 18.0) {
                candleSecondsLeft = 240;
                candlesUsed++;
            }
            if (candleSecondsLeft > 0) {
                room.addGasAt(Gas.OXYGEN, CANDLE_O2_PER_SECOND * STEP_SECONDS, 900.0);
                candleSecondsLeft -= STEP_SECONDS;
            }

            O2Status o2 = O2Status.classify(room.partialPressureKPa(Gas.OXYGEN));
            Co2Status co2 = Co2Status.classify(room.partialPressureKPa(Gas.CARBON_DIOXIDE));
            assertTrue(o2 == O2Status.NORMAL || o2 == O2Status.MILD_HYPOXIA,
                    "O2 fell out of survivable band at t=" + t + "s: " + o2);
            assertTrue(co2 != Co2Status.TOXIC, "CO2 reached toxic at t=" + t + "s");
            assertTrue(room.pressureKPa() < 250, "room over-pressurized at t=" + t + "s");
            assertTrue(Double.isFinite(room.pressureKPa()), "pressure went non-finite");
        }

        // The scrubber must hold CO2 at its first-order equilibrium (production/k ≈ 0.31 kPa).
        double equilibriumCO2 = Breathing.O2_CONSUMPTION_MOL_PER_S * METABOLISM_SCALE
                * Breathing.RESPIRATORY_QUOTIENT / SCRUBBER_RATE_MOL_PER_S_PER_KPA;
        assertEquals(equilibriumCO2, room.partialPressureKPa(Gas.CARBON_DIOXIDE), 0.15,
                "CO2 should settle at the analytic equilibrium");
        assertTrue(candlesUsed >= 2, "hours of breathing must consume candles, used=" + candlesUsed);
    }

    /**
     * The same room without a scrubber must kill via CO2 while oxygen is still fine —
     * the design's core danger ordering, at scenario scale.
     */
    @Test
    void unscrubbedRoomFailsByCo2First() {
        RoomState room = new RoomState(2, 64,
                GasMixture.earthAir(64, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);
        double t = 0;
        while (Co2Status.classify(room.partialPressureKPa(Gas.CARBON_DIOXIDE)) != Co2Status.TOXIC) {
            Breathing.breathe(room, STEP_SECONDS, METABOLISM_SCALE);
            t += STEP_SECONDS;
            assertTrue(t < 24 * 3600, "CO2 never became toxic");
        }
        assertEquals(O2Status.NORMAL, O2Status.classify(room.partialPressureKPa(Gas.OXYGEN)),
                "oxygen should still be normal when CO2 turns lethal (t=" + t + "s)");
    }

    /**
     * A room leaking through a door crack into vacuum: pressure must decay smoothly
     * toward zero with total mass strictly conserved (room + vented gas).
     */
    @Test
    void doorCrackLeakToVacuumIsGradualAndMassConserving() {
        RoomState room = new RoomState(3, 27,
                GasMixture.earthAir(27, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);
        double startMoles = room.gases().totalMoles();
        double vented = 0;
        double previousPressure = room.pressureKPa();

        for (double t = 0; t < 3600; t += STEP_SECONDS) {
            vented += GasFlow.ventToVacuum(room, 0.02, STEP_SECONDS).totalMoles();
            double pressure = room.pressureKPa();
            assertTrue(pressure <= previousPressure + 1e-9, "pressure must decay monotonically");
            previousPressure = pressure;
        }

        assertEquals(startMoles, room.gases().totalMoles() + vented, 1e-6,
                "moles must be conserved across venting");
        assertTrue(room.pressureKPa() < 1.0, "an hour of leaking should empty the room");
        // Sanity on the timescale: a 0.02/s leak halves pressure in ~35 s, so the
        // player has real minutes to react — not instant death, not a non-event.
    }
}
