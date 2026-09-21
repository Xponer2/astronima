package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.suit.SuitCondition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BreathingTest {
    private static final double METABOLISM_SCALE = 60.0;
    private static final double TICK_SECONDS = 0.05;

    private static RoomState sealedCabin() {
        return new RoomState(1, 27,
                GasMixture.earthAir(27, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);
    }

    @Test
    void statusThresholdsMatchDesignDoc() {
        assertEquals(O2Status.SUFFOCATING, O2Status.classify(4.9));
        assertEquals(O2Status.SEVERE_HYPOXIA, O2Status.classify(7.0));
        assertEquals(O2Status.MILD_HYPOXIA, O2Status.classify(12.0));
        assertEquals(O2Status.NORMAL, O2Status.classify(21.0));
        assertEquals(O2Status.OXYGEN_TOXICITY, O2Status.classify(35.0));

        assertEquals(Co2Status.NORMAL, Co2Status.classify(0.5));
        assertEquals(Co2Status.ELEVATED, Co2Status.classify(1.5));
        assertEquals(Co2Status.HIGH, Co2Status.classify(3.0));
        assertEquals(Co2Status.TOXIC, Co2Status.classify(4.5));
    }

    /**
     * {@code O2Status}'s mild-hypoxia floor and {@code SuitCondition}'s own seal threshold
     * are the same physiological fact read from two systems — a room reads as merely mildly
     * hypoxic in exactly the air a capable suit would already be sealing against. One shared
     * constant now backs both; this fails if a future edit reintroduces a second, independent
     * literal that could drift from it.
     */
    @Test
    void mildHypoxiaFloorAgreesWithTheSuitsOwnSealThreshold() {
        assertEquals(O2Status.NORMAL, O2Status.classify(SuitCondition.SEAL_BELOW_PPO2_KPA));
        assertEquals(O2Status.MILD_HYPOXIA,
                O2Status.classify(SuitCondition.SEAL_BELOW_PPO2_KPA - 0.1));
    }

    /**
     * The Apollo 13 property: in a sealed cabin, CO2 becomes dangerous while oxygen is
     * still fine — scrubbers must matter before oxygen production does.
     */
    @Test
    void co2TurnsDangerousLongBeforeOxygenRunsOut() {
        RoomState cabin = sealedCabin();
        double elapsed = 0;
        while (Co2Status.classify(cabin.partialPressureKPa(Gas.CARBON_DIOXIDE)) == Co2Status.NORMAL) {
            Breathing.breathe(cabin, TICK_SECONDS, METABOLISM_SCALE);
            elapsed += TICK_SECONDS;
            assertTrue(elapsed < 3600, "CO2 never became dangerous");
        }
        // At 60x metabolism in a 3x3x3 room this lands around 12 minutes of game time.
        assertTrue(elapsed > 8 * 60 && elapsed < 16 * 60,
                "CO2 danger arrived at unexpected time: " + elapsed + " s");
        assertEquals(O2Status.NORMAL, O2Status.classify(cabin.partialPressureKPa(Gas.OXYGEN)),
                "oxygen should still be breathable when CO2 becomes the problem");
    }

    @Test
    void breathingConsumesO2AndAddsCo2() {
        RoomState cabin = sealedCabin();
        double o2Before = cabin.gases().get(Gas.OXYGEN);
        double consumed = Breathing.breathe(cabin, 1.0, METABOLISM_SCALE);
        assertEquals(Breathing.O2_CONSUMPTION_MOL_PER_S * METABOLISM_SCALE, consumed, 1e-12);
        assertEquals(o2Before - consumed, cabin.gases().get(Gas.OXYGEN), 1e-9);
        assertEquals(consumed * Breathing.RESPIRATORY_QUOTIENT, cabin.gases().get(Gas.CARBON_DIOXIDE), 1e-9);
    }

    @Test
    void breathingVacuumYieldsNothing() {
        RoomState vacuum = new RoomState(2, 27, new GasMixture(), 200.0);
        assertEquals(0.0, Breathing.breathe(vacuum, 1.0, METABOLISM_SCALE), 1e-12);
        assertTrue(vacuum.gases().isEmpty(), "nothing should be exhaled without intake");
    }
}
