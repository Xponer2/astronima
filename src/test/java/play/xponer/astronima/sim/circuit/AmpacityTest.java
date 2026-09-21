package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The asteroid's own contribution to electrical engineering.
 *
 * <p>{@link #theSameWireCarriesLessInVacuum()} is the one that earns this whole class. Every
 * ampacity figure a player has ever seen assumes air around the wire; here, most of the base is
 * in vacuum, and the identical cable is a different component depending on which side of the
 * airlock it runs. That is a real law, it needs no invention, and this mod is the only place it
 * can be felt because this mod already knows where the air is.
 */
class AmpacityTest {

    /** Ordinary 4 mm² iron wire, the design's worked example. */
    private static Conductor standardIron() {
        return new Conductor(ConductorMaterial.IRON, Conductor.mm2(Conductor.STANDARD_MM2), 1.0);
    }

    /** Surroundings on an asteroid: cold, and not room temperature. */
    private static final double AMBIENT_K = 200.0;

    private static final double VACUUM = 0.0;
    private static final double CABIN_AIR = 1.0;

    /**
     * <strong>The headline.</strong> Same wire, same limit, same surroundings — the only
     * difference is whether there is air to carry the heat away.
     */
    @Test
    void theSameWireCarriesLessInVacuum() {
        Conductor wire = standardIron();
        double inVacuum = Ampacity.limitAmps(wire, AMBIENT_K, VACUUM);
        double inAir = Ampacity.limitAmps(wire, AMBIENT_K, CABIN_AIR);

        assertEquals(13.7, inVacuum, 0.5, "radiation is the entire cooling budget outside");
        assertEquals(23.1, inAir, 0.8, "convection roughly doubles what the wire can shed");

        double ratio = inVacuum / inAir;
        assertTrue(ratio > 0.5 && ratio < 0.7,
                "vacuum ampacity should land near sixty per cent of the handbook figure, not"
                        + " near zero and not near parity: " + ratio);
    }

    @Test
    void inVacuumTheOnlyCoolingIsRadiation() {
        Conductor wire = standardIron();
        assertEquals(0.0, Ampacity.convectedWattsPerMetre(wire, 400, AMBIENT_K, VACUUM), 1e-12);
        assertEquals(Ampacity.radiatedWattsPerMetre(wire, 400, AMBIENT_K),
                Ampacity.coolingWattsPerMetre(wire, 400, AMBIENT_K, VACUUM), 1e-12);
    }

    @Test
    void aThickerWireShedsMoreAndCarriesMore() {
        Conductor thin = standardIron();
        Conductor fat = new Conductor(ConductorMaterial.IRON,
                Conductor.mm2(Conductor.HEAVY_MM2), 1.0);
        assertTrue(Ampacity.limitAmps(fat, AMBIENT_K, VACUUM)
                        > Ampacity.limitAmps(thin, AMBIENT_K, VACUUM),
                "more copper and more surface both help, and they help in the same direction");
    }

    @Test
    void aBetterConductorCarriesMoreForTheSameHeat() {
        Conductor iron = standardIron();
        Conductor aluminium = new Conductor(ConductorMaterial.ALUMINIUM,
                Conductor.mm2(Conductor.STANDARD_MM2), 1.0);
        assertTrue(Ampacity.limitAmps(aluminium, AMBIENT_K, VACUUM)
                        > Ampacity.limitAmps(iron, AMBIENT_K, VACUUM) * 1.5,
                "upgrading the metal raises the current rating as well as cutting the loss");
    }

    // ---- what the meter shows ---------------------------------------------------

    @Test
    void aLightlyLoadedWireBarelyWarms() {
        Conductor wire = standardIron();
        double settled = Ampacity.steadyTemperatureK(wire, 2.0, AMBIENT_K, VACUUM);
        assertTrue(settled > AMBIENT_K, "any current at all warms it a little");
        assertTrue(settled < 260, "two amps must not be dramatic: " + settled);
    }

    @Test
    void temperatureRisesWithCurrent() {
        Conductor wire = standardIron();
        double gentle = Ampacity.steadyTemperatureK(wire, 4.0, AMBIENT_K, VACUUM);
        double harder = Ampacity.steadyTemperatureK(wire, 10.0, AMBIENT_K, VACUUM);
        assertTrue(harder > gentle, "I²R is monotonic and so is the wire");
    }

    /** The rating means what it says: at its limit current, it sits at its limit temperature. */
    @Test
    void atItsRatedCurrentAWireSitsAtItsLimit() {
        Conductor wire = standardIron();
        double rated = Ampacity.limitAmps(wire, AMBIENT_K, VACUUM);
        assertEquals(Ampacity.INSULATION_LIMIT_K,
                Ampacity.steadyTemperatureK(wire, rated, AMBIENT_K, VACUUM), 2.0,
                "the ampacity and the temperature model must be the same physics, not two"
                        + " opinions — if these disagree the meter contradicts the fuse");
    }

    /**
     * And past it there is no equilibrium at all. Reporting the melting point is the loud
     * answer rule 18 asks for; quietly clamping to something survivable would be the machine
     * saying least at the moment it knows most.
     */
    @Test
    void aGrosslyOverloadedWireIsOnItsWayToMelting() {
        Conductor wire = standardIron();
        double settled = Ampacity.steadyTemperatureK(wire, 200.0, AMBIENT_K, VACUUM);
        assertEquals(ConductorMaterial.IRON.meltingPointK(), settled, 1e-6);
    }

    @Test
    void airLetsTheSameCurrentRunCooler() {
        Conductor wire = standardIron();
        double inVacuum = Ampacity.steadyTemperatureK(wire, 12.0, AMBIENT_K, VACUUM);
        double inAir = Ampacity.steadyTemperatureK(wire, 12.0, AMBIENT_K, CABIN_AIR);
        assertTrue(inAir < inVacuum - 20,
                "the identical run is meaningfully cooler indoors, which is the whole mechanic:"
                        + " vacuum " + inVacuum + " K vs air " + inAir + " K");
    }

    /** Surroundings hotter than the limit: the honest answer is that nothing may be carried. */
    @Test
    void aWireInSomethingAlreadyTooHotCarriesNothing() {
        assertEquals(0.0, Ampacity.limitAmps(standardIron(), 500.0, VACUUM), 1e-9);
    }
}
