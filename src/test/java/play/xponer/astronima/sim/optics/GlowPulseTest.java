package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlowPulseTest {

    @Test
    void aColdSurfaceDoesNotBreathe() {
        for (double t = 0.0; t <= 4.0; t += 0.2) {
            assertEquals(1.0, GlowPulse.multiplier(t, 0.0), 1e-9,
                    "zero intensity must hold exactly at 1.0, not merely near it");
        }
    }

    @Test
    void aWhiteHotSurfaceStaysWithinItsDeclaredAmplitude() {
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double t = 0.0; t <= GlowPulse.PERIOD_SECONDS * 3; t += 0.01) {
            double m = GlowPulse.multiplier(t, 1.0);
            assertTrue(m >= 1.0 - GlowPulse.MAX_AMPLITUDE - 1e-9
                            && m <= 1.0 + GlowPulse.MAX_AMPLITUDE + 1e-9,
                    "multiplier " + m + " at t=" + t + " escaped the declared amplitude");
            min = Math.min(min, m);
            max = Math.max(max, m);
        }
        // Not just bounded - actually reaches close to both edges, or the amplitude is a lie.
        assertTrue(max > 1.0 + GlowPulse.MAX_AMPLITUDE * 0.9, "never got near the bright edge");
        assertTrue(min < 1.0 - GlowPulse.MAX_AMPLITUDE * 0.9, "never got near the dim edge");
    }

    @Test
    void amplitudeScalesWithIntensity() {
        double half = 0.0;
        double full = 0.0;
        for (double t = 0.0; t <= GlowPulse.PERIOD_SECONDS; t += 0.01) {
            half = Math.max(half, Math.abs(GlowPulse.multiplier(t, 0.5) - 1.0));
            full = Math.max(full, Math.abs(GlowPulse.multiplier(t, 1.0) - 1.0));
        }
        assertTrue(half < full, "a dimmer vessel should breathe less than a white-hot one");
    }

    @Test
    void isPeriodic() {
        for (double t = 0.0; t <= 5.0; t += 0.37) {
            assertEquals(GlowPulse.multiplier(t, 0.8),
                    GlowPulse.multiplier(t + GlowPulse.PERIOD_SECONDS, 0.8), 1e-9);
        }
    }
}
