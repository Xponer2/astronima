package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A wire takes time to get hot, and that time is the warning.
 *
 * <p>Rule 7: a hazard has to be instrumentable before it can bite. Here the instrument is partly
 * the clock — an overloaded run glows, and keeps glowing, for long enough to notice and fix. A
 * model that let a wire fail on the tick a machine started drawing would be correct about the
 * steady state and wrong about everything a player experiences.
 */
class ThermalMassTest {

    private static Conductor iron(WireGauge gauge) {
        return gauge.metre(ConductorMaterial.IRON);
    }

    /** A metre of standard iron really does store about fourteen joules per kelvin. */
    @Test
    void heatCapacityIsTheMassOfTheMetalAndNothingElse() {
        double capacity = ThermalMass.heatCapacityPerMetre(iron(WireGauge.STANDARD));
        // 4 mm2 x 7874 kg/m3 = 31.5 g per metre, times 449 J/kg/K.
        assertEquals(14.1, capacity, 0.5,
                "the wire's heat capacity has stopped being its own mass");
        assertTrue(ThermalMass.heatCapacityPerMetre(iron(WireGauge.SIGNAL)) < capacity,
                "thin wire has to store less");
    }

    /**
     * <strong>Minutes, not ticks.</strong>
     *
     * <p>The single number that decides whether the burn-out is a hazard or a trap.
     */
    @Test
    void aWireTakesMinutesToReachItsSteadyTemperature() {
        double tau = ThermalMass.timeConstantSeconds(iron(WireGauge.STANDARD), 350,
                Cooling.VACUUM_AMBIENT_K, 0);
        assertTrue(tau > 60,
                "a standard run reaches its limit in " + Math.round(tau) + " s - that is not"
                        + " enough time to read a warning, let alone act on one");
        assertTrue(tau < 3_000, "it should still get there within a session, and reads " + tau);
    }

    /** Thin wire gets there sooner, which is the correct relationship rather than a difficulty. */
    @Test
    void thinWireHeatsFasterThanThick() {
        double thin = ThermalMass.timeConstantSeconds(iron(WireGauge.SIGNAL), 350,
                Cooling.VACUUM_AMBIENT_K, 0);
        double thick = ThermalMass.timeConstantSeconds(iron(WireGauge.HEAVY), 350,
                Cooling.VACUUM_AMBIENT_K, 0);
        assertTrue(thin < thick,
                "signal wire took " + Math.round(thin) + " s and heavy " + Math.round(thick)
                        + " - a thicker wire has more mass to warm and must be slower");
    }

    /** And air carries heat away, so a wire in a habitat settles sooner as well as cooler. */
    @Test
    void airShortensTheTimeConstant() {
        double outside = ThermalMass.timeConstantSeconds(iron(WireGauge.STANDARD), 350,
                Cooling.VACUUM_AMBIENT_K, 0);
        double inside = ThermalMass.timeConstantSeconds(iron(WireGauge.STANDARD), 350,
                Cooling.VACUUM_AMBIENT_K, 1);
        assertTrue(inside < outside,
                "convection has to shorten the approach as well as lower the destination");
    }

    // ---- the relaxation itself -------------------------------------------------------

    /** One time constant is about 63 % of the way there — the definition, checked. */
    @Test
    void oneTimeConstantIsSixtyThreePerCentOfTheWay() {
        double after = ThermalMass.after(200, 400, 100, 100);
        assertEquals(200 + 200 * 0.632, after, 2.0);
    }

    /** It approaches and never overshoots, from either side. */
    @Test
    void itNeverOvershootsFromEitherDirection() {
        double warming = 200;
        double cooling = 600;
        for (int step = 0; step < 200; step++) {
            warming = ThermalMass.after(warming, 400, 50, 5);
            cooling = ThermalMass.after(cooling, 400, 50, 5);
            assertTrue(warming <= 400.0001, "warming overshot to " + warming);
            assertTrue(cooling >= 399.9999, "cooling undershot to " + cooling);
        }
        assertEquals(400, warming, 1.0, "it never arrived");
        assertEquals(400, cooling, 1.0);
    }

    /**
     * <strong>The same elapsed time gives the same answer however it is chopped up.</strong>
     *
     * <p>Rule 13's "same rate" in a different costume: a generator ticks every twentieth of a
     * second and the wire ticker every quarter, and a linear step would heat one wire at two
     * different rates depending on which of them asked. An exponential does not.
     */
    @Test
    void theResultDoesNotDependOnHowTheIntervalIsSplit() {
        double oneGo = ThermalMass.after(250, 500, 40, 10);

        double inSteps = 250;
        for (int i = 0; i < 100; i++) {
            inSteps = ThermalMass.after(inSteps, 500, 40, 0.1);
        }
        assertEquals(oneGo, inSteps, 0.01,
                "ten seconds in one go and ten seconds in a hundred pieces disagree");
    }

    /** A zero or negative interval changes nothing, because both really occur. */
    @Test
    void nothingHappensInNoTime() {
        assertEquals(300, ThermalMass.after(300, 900, 50, 0), 1e-9);
        assertEquals(300, ThermalMass.after(300, 900, 0, 10), 1e-9);
    }
}
