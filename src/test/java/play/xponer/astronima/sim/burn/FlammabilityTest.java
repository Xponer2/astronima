package play.xponer.astronima.sim.burn;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Gas;
import play.xponer.astronima.sim.GasMixture;
import play.xponer.astronima.sim.RoomState;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlammabilityTest {
    /** Earth-air room with the given mole fraction of methane mixed in. */
    private static RoomState roomWithMethane(double fraction) {
        RoomState room = new RoomState(1, 27,
                GasMixture.earthAir(27, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);
        double air = room.gases().totalMoles();
        room.gases().add(Gas.METHANE, air * fraction / (1.0 - fraction));
        return room;
    }

    @Test
    void flammabilityWindowIsRespected() {
        assertFalse(Flammability.ignitable(roomWithMethane(0.02)), "below LEL");
        assertTrue(Flammability.ignitable(roomWithMethane(0.09)), "stoichiometric-ish");
        assertFalse(Flammability.ignitable(roomWithMethane(0.30)), "above UEL");
    }

    @Test
    void noOxygenMeansNoIgnition() {
        RoomState room = new RoomState(2, 27, new GasMixture(), 293.0);
        room.gases().add(Gas.METHANE, 50.0);
        room.gases().add(Gas.NITROGEN, 500.0);
        assertFalse(Flammability.ignitable(room));
        assertEquals(0.0, Flammability.burn(room));
        assertEquals(50.0, room.gases().get(Gas.METHANE), 1e-9, "nothing consumed");
    }

    @Test
    void burnConsumesStoichiometricallyAndReleasesRealEnergy() {
        RoomState room = roomWithMethane(0.09);
        double ch4 = room.gases().get(Gas.METHANE);
        double o2 = room.gases().get(Gas.OXYGEN);
        double tempBefore = room.temperatureK();

        double energy = Flammability.burn(room);

        double burnt = ch4 - room.gases().get(Gas.METHANE);
        assertTrue(burnt > 0);
        assertEquals(o2 - 2.0 * burnt, room.gases().get(Gas.OXYGEN), 1e-6, "2 O2 per CH4");
        assertEquals(burnt, room.gases().get(Gas.CARBON_DIOXIDE), 1e-6, "1 CO2 per CH4");
        assertEquals(2.0 * burnt, room.gases().get(Gas.WATER_VAPOR), 1e-6, "2 H2O per CH4");
        assertEquals(burnt * 890_000, energy, 1.0, "LHV of methane");
        assertTrue(room.temperatureK() > tempBefore + 500, "violent temperature spike");
    }

    /**
     * The field report: methane found in a vacuum tunnel would not light. It cannot —
     * and the diagnosis must say so, rather than leaving the player guessing.
     */
    @Test
    void assessExplainsWhyAMixtureWillNotBurn() {
        RoomState empty = new RoomState(10, 27,
                GasMixture.earthAir(27, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);
        assertEquals(Flammability.IgnitionStatus.NO_FUEL, Flammability.assess(empty));

        // Methane in a near-vacuum cave: plenty of fuel, nothing to burn it with.
        RoomState cave = new RoomState(11, 27, new GasMixture(), 213.0);
        cave.gases().add(Gas.METHANE, 4.0);
        assertEquals(Flammability.IgnitionStatus.NO_OXYGEN, Flammability.assess(cave));

        assertEquals(Flammability.IgnitionStatus.TOO_LEAN, Flammability.assess(roomWithMethane(0.02)));
        assertEquals(Flammability.IgnitionStatus.TOO_RICH, Flammability.assess(roomWithMethane(0.30)));
        assertEquals(Flammability.IgnitionStatus.EXPLOSIVE, Flammability.assess(roomWithMethane(0.09)));
    }

    @Test
    void fireInSealedRoomSmothersItself() {
        RoomState room = roomWithMethane(0.14); // fuel-rich: O2 runs out first
        Flammability.burn(room);
        assertTrue(room.partialPressureKPa(Gas.OXYGEN) < Flammability.MIN_O2_KPA + 1,
                "burn should end oxygen-starved");
        assertFalse(Flammability.ignitable(room), "no re-ignition after the O2 is gone");
    }
}
