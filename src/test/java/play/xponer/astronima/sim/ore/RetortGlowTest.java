package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.optics.BlackBody;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RetortGlowTest {

    @Test
    void aColdVesselEmitsNothing() {
        assertEquals(0.0, RetortGlow.particlesPerTick(293));
        assertEquals(0.0, RetortGlow.particlesPerTick(BlackBody.DRAPER_POINT_K));
    }

    @Test
    void aWhiteHotVesselHitsTheDeclaredCeilingAndNeverExceedsIt() {
        double atWhite = RetortGlow.particlesPerTick(6600);
        assertEquals(RetortGlow.MAX_PARTICLES_PER_SECOND / 20.0, atWhite, 1e-9);

        // Hotter than "white" in the model must not somehow emit more - the ceiling is a
        // ceiling, not a slope that keeps climbing past its own reference point.
        double hotter = RetortGlow.particlesPerTick(40000);
        assertEquals(atWhite, hotter, 1e-9);
    }

    /**
     * The dehydroxylation and chlorate windows this machine actually cooks in both cross the
     * Draper point (see the class javadoc) - a real retort at real working temperature must
     * emit something, not just at some hypothetical hotter setting nobody reaches.
     */
    @Test
    void theRetortsOwnWorkingWindowsActuallyGlow() {
        assertTrue(RetortGlow.particlesPerTick(Dehydroxylation.SINTER_K) > 0,
                "the sinter ceiling (a real setting the dial can reach) should glow");
        assertTrue(RetortGlow.particlesPerTick(ChlorateDecomposition.CHLORINE_K) > 0,
                "the chlorine spoil point (a real setting the dial can reach) should glow");
    }

    @Test
    void rateRisesMonotonicallyWithTemperatureBetweenTheFloorAndTheCeiling() {
        double previous = 0.0;
        for (double t = BlackBody.DRAPER_POINT_K; t <= 6600; t += 50) {
            double now = RetortGlow.particlesPerTick(t);
            assertTrue(now >= previous, "rate fell from " + previous + " to " + now + " at " + t + " K");
            previous = now;
        }
    }
}
