package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmberDriftTest {

    @Test
    void startsExactlyAtTheSpawnPoint() {
        for (double phase = 0.0; phase < 2 * Math.PI; phase += 0.7) {
            assertEquals(0.0, EmberDrift.outwardX(0.0, phase), 1e-9);
            assertEquals(0.0, EmberDrift.outwardZ(0.0, phase), 1e-9);
        }
    }

    @Test
    void neverExceedsItsDeclaredRadius() {
        for (double phase = 0.0; phase < 2 * Math.PI; phase += 1.1) {
            for (double age = 0.0; age <= EmberDrift.TICKS_PER_TURN * 5; age += 1.0) {
                double x = EmberDrift.outwardX(age, phase);
                double z = EmberDrift.outwardZ(age, phase);
                double r = Math.hypot(x, z);
                assertTrue(r <= EmberDrift.MAX_RADIUS_BLOCKS + 1e-9,
                        "radius " + r + " at age " + age + " exceeded the declared maximum");
            }
        }
    }

    @Test
    void widensAsItRisesThenHoldsItsWidth() {
        double phase = 0.3;
        double atStart = Math.hypot(EmberDrift.outwardX(0, phase), EmberDrift.outwardZ(0, phase));
        double atHalfway = Math.hypot(
                EmberDrift.outwardX(EmberDrift.WIDEN_TICKS / 2, phase),
                EmberDrift.outwardZ(EmberDrift.WIDEN_TICKS / 2, phase));
        double atFull = Math.hypot(
                EmberDrift.outwardX(EmberDrift.WIDEN_TICKS, phase),
                EmberDrift.outwardZ(EmberDrift.WIDEN_TICKS, phase));
        double wellPast = Math.hypot(
                EmberDrift.outwardX(EmberDrift.WIDEN_TICKS * 3, phase),
                EmberDrift.outwardZ(EmberDrift.WIDEN_TICKS * 3, phase));

        assertTrue(atStart < atHalfway, "spiral should still be widening early on");
        assertEquals(EmberDrift.MAX_RADIUS_BLOCKS, atFull, 1e-9);
        assertEquals(EmberDrift.MAX_RADIUS_BLOCKS, wellPast, 1e-9,
                "the spiral must hold its width rather than keep growing forever");
    }

    @Test
    void completesOneTurnEveryDeclaredPeriod() {
        double phase = 1.2;
        // Once fully widened, the offset must repeat exactly one turn later.
        double base = EmberDrift.WIDEN_TICKS * 2;
        assertEquals(EmberDrift.outwardX(base, phase),
                EmberDrift.outwardX(base + EmberDrift.TICKS_PER_TURN, phase), 1e-9);
        assertEquals(EmberDrift.outwardZ(base, phase),
                EmberDrift.outwardZ(base + EmberDrift.TICKS_PER_TURN, phase), 1e-9);
    }

    @Test
    void differentPhasesTraceDifferentPaths() {
        double a = EmberDrift.outwardX(EmberDrift.WIDEN_TICKS, 0.0);
        double b = EmberDrift.outwardX(EmberDrift.WIDEN_TICKS, Math.PI / 2);
        assertTrue(Math.abs(a - b) > 1e-6, "every ember should not trace the identical curve");
    }
}
