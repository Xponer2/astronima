package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GasFlowTest {
    @Test
    void equalizeConvergesToEqualPressureAndConservesMoles() {
        RoomState full = new RoomState(1, 27, GasMixture.earthAir(27, 100.0, 293.0), 293.0);
        RoomState empty = new RoomState(2, 27, new GasMixture(), 293.0);
        double molesBefore = full.gases().totalMoles();

        for (int i = 0; i < 200; i++) {
            GasFlow.equalize(full, empty, 5.0, 0.05);
        }

        // Tolerance covers double rounding over 200 steps x 10 species (~1e3 mol totals);
        // any modeling error would show up orders of magnitude above this.
        assertEquals(molesBefore, full.gases().totalMoles() + empty.gases().totalMoles(), 1e-6);
        assertEquals(full.pressureKPa(), empty.pressureKPa(), 0.01);
        assertEquals(50.0, full.pressureKPa(), 0.5);
    }

    @Test
    void equalPressureDifferentCompositionStillMixes() {
        // Same total pressure on both sides, pure O2 vs pure N2: diffusion must mix them.
        RoomState left = new RoomState(1, 27, new GasMixture(), 293.0);
        left.gases().add(Gas.OXYGEN, GasMixture.totalMolesFor(100.0, 27, 293.0));
        RoomState right = new RoomState(2, 27, new GasMixture(), 293.0);
        right.gases().add(Gas.NITROGEN, GasMixture.totalMolesFor(100.0, 27, 293.0));

        for (int i = 0; i < 200; i++) {
            GasFlow.equalize(left, right, 5.0, 0.05);
        }

        assertEquals(0.5, left.gases().fraction(Gas.OXYGEN), 0.01);
        assertEquals(0.5, right.gases().fraction(Gas.OXYGEN), 0.01);
    }

    @Test
    void slowLeakIsSlow() {
        RoomState room = new RoomState(1, 27, GasMixture.earthAir(27, 100.0, 293.0), 293.0);
        RoomState outside = new RoomState(2, 27, new GasMixture(), 293.0);
        // One second of leaking through a door crack (k = 0.02/s).
        for (int i = 0; i < 20; i++) {
            GasFlow.equalize(room, outside, 0.02, 0.05);
        }
        assertTrue(room.pressureKPa() > 98.0, "a door crack should not dump a room in a second");
    }

    @Test
    void ventToVacuumDrainsExponentially() {
        RoomState room = new RoomState(1, 27, GasMixture.earthAir(27, 100.0, 293.0), 293.0);
        GasFlow.ventToVacuum(room, 1.0, Math.log(2));
        assertEquals(50.0, room.pressureKPa(), 0.01);
        for (int i = 0; i < 40; i++) {
            GasFlow.ventToVacuum(room, 1.0, 1.0);
        }
        assertTrue(room.pressureKPa() < 0.01, "room should be effectively vacuum");
    }

    @Test
    void incomingHotGasWarmsAColdRoom() {
        RoomState cold = new RoomState(1, 27, new GasMixture(), 220.0);
        RoomState hot = new RoomState(2, 27, GasMixture.earthAir(27, 100.0, 400.0), 400.0);
        for (int i = 0; i < 200; i++) {
            GasFlow.equalize(cold, hot, 5.0, 0.05);
        }
        assertTrue(cold.temperatureK() > 300.0,
                "cold room should approach incoming gas temperature, was " + cold.temperatureK());
    }
}
