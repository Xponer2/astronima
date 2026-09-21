package play.xponer.astronima.sim.suit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelmetAtmosphereTest {
    private static final double ACTIVITY = HelmetAtmosphere.RESTING_ACTIVITY;
    private static final double BODY_TEMP_K = 305.0;
    private static final double STEP = 0.5;

    private static double minutesUntilDangerous(double scrubberFraction) {
        double ppCo2 = 0;
        for (int i = 0; i < 20_000; i++) {
            ppCo2 = HelmetAtmosphere.step(ppCo2, scrubberFraction, ACTIVITY, BODY_TEMP_K, STEP);
            if (HelmetAtmosphere.isDangerous(ppCo2)) {
                return i * STEP / 60.0;
            }
        }
        return Double.POSITIVE_INFINITY;
    }

    /**
     * The point of the scrubber bay: a sealed suit with no cartridge has to turn
     * hostile in *minutes*. Seconds would be unfair, hours would make the cartridge
     * decorative.
     */
    @Test
    void anUnscrubbedHelmetBecomesDangerousInMinutes() {
        double minutes = minutesUntilDangerous(0.0);
        assertTrue(minutes > 0.4 && minutes < 3.0,
                "expected well under a minute of grace, got " + minutes);
    }

    @Test
    void aWorkingScrubberKeepsTheHelmetSurvivable() {
        assertEquals(Double.POSITIVE_INFINITY, minutesUntilDangerous(1.0),
                "a fresh cartridge should hold the line indefinitely");
        // A failing cartridge buys time rather than safety.
        double halfSpent = minutesUntilDangerous(0.5);
        assertTrue(halfSpent > minutesUntilDangerous(0.0),
                "a partly working scrubber must be better than none");
        assertTrue(Double.isFinite(halfSpent), "but it must not be a substitute for a fresh one");
    }

    /** The rise is derived from real physiology, so it must scale with it. */
    @Test
    void co2RiseScalesWithExertion() {
        double resting = HelmetAtmosphere.co2RiseKPaPerSecond(HelmetAtmosphere.RESTING_ACTIVITY, BODY_TEMP_K);
        double working = HelmetAtmosphere.co2RiseKPaPerSecond(HelmetAtmosphere.WORKING_ACTIVITY, BODY_TEMP_K);
        assertEquals(3.0, working / resting, 1e-9, "three times the exertion, three times the CO2");
        assertTrue(resting > 0);
    }

    /**
     * Guards the mistake this model was written around: applying the gameplay
     * time-compression here (used for room-scale depletion) would make a sealed
     * helmet lethal in under a second.
     */
    @Test
    void realRatesGiveSecondsOfGrace_notInstantDeath() {
        double seconds = 2.0 / HelmetAtmosphere.co2RiseKPaPerSecond(
                HelmetAtmosphere.RESTING_ACTIVITY, BODY_TEMP_K);
        assertTrue(seconds > 20 && seconds < 120,
                "a resting wearer should have tens of seconds, got " + seconds);
    }

    /** A small volume is exactly why this is dangerous; check the model says so. */
    @Test
    void aHelmetFillsFarFasterThanARoom() {
        double helmetRise = HelmetAtmosphere.co2RiseKPaPerSecond(ACTIVITY, BODY_TEMP_K);
        // The same production spread through a 27 m³ cabin.
        double roomRise = helmetRise * HelmetAtmosphere.VOLUME_M3 / 27.0;
        assertTrue(helmetRise > roomRise * 1000,
                "the helmet should concentrate CO2 orders of magnitude faster");
    }

    @Test
    void ventingClearsIt() {
        double ppCo2 = 5.0;
        assertTrue(HelmetAtmosphere.isDangerous(ppCo2));
        assertFalse(HelmetAtmosphere.isDangerous(HelmetAtmosphere.vented()));
    }

    @Test
    void carbonDioxideNeverGoesNegative() {
        double ppCo2 = HelmetAtmosphere.step(0, 1.0, ACTIVITY, BODY_TEMP_K, 60);
        assertTrue(ppCo2 >= 0, "a perfect scrubber must not drive it below zero");
    }
}
