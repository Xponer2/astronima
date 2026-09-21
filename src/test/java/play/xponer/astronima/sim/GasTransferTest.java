package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.physio.Barotrauma;
import play.xponer.astronima.sim.pipe.PressureVessel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GasTransferTest {
    private static RoomState cabin() {
        return new RoomState(1, 27,
                GasMixture.earthAir(27, GasMixture.EARTH_PRESSURE_KPA, 293.0), 293.0);
    }

    /** A 2 m³ pipe run, initially empty. */
    private static RoomState emptyPipes() {
        return new RoomState(2, 2, new GasMixture(), 293.0);
    }

    @Test
    void pumpConservesMassAndRaisesOutletPressure() {
        RoomState room = cabin();
        RoomState pipes = emptyPipes();
        double before = room.gases().totalMoles();

        double moved = GasTransfer.pump(room, pipes, 0.05, 1.0, 500.0);

        assertTrue(moved > 0, "a pump on a pressurized room must move gas");
        assertEquals(before, room.gases().totalMoles() + pipes.gases().totalMoles(), 1e-9);
        assertTrue(pipes.pressureKPa() > 0);
        assertTrue(room.pressureKPa() < GasMixture.EARTH_PRESSURE_KPA);
    }

    @Test
    void pumpStallsAtItsRatedOutletPressure() {
        RoomState room = cabin();
        RoomState pipes = emptyPipes();
        for (int i = 0; i < 2000; i++) {
            GasTransfer.pump(room, pipes, 0.05, 0.5, 300.0);
        }
        assertTrue(pipes.pressureKPa() <= 300.0,
                "must not exceed its rating, was " + pipes.pressureKPa());
        assertTrue(pipes.pressureKPa() > 290.0,
                "should get close to it, was " + pipes.pressureKPa());
        assertEquals(0.0, GasTransfer.pump(room, pipes, 0.05, 0.5, 300.0), 1e-12,
                "a stalled pump moves nothing");
    }

    @Test
    void pumpingFromVacuumDoesNothing() {
        RoomState vacuum = new RoomState(3, 27, new GasMixture(), 200.0);
        RoomState pipes = emptyPipes();
        assertEquals(0.0, GasTransfer.pump(vacuum, pipes, 0.05, 1.0, 500.0), 1e-12);
    }

    /** Displacement is volumetric, so throughput falls as the inlet empties. */
    @Test
    void throughputFallsWithInletPressure() {
        RoomState full = cabin();
        RoomState sink = new RoomState(4, 1000, new GasMixture(), 293.0);
        double firstStep = GasTransfer.pump(full, sink, 0.05, 1.0, 10_000.0);

        RoomState thin = new RoomState(5, 27, GasMixture.earthAir(27, 10.0, 293.0), 293.0);
        double thinStep = GasTransfer.pump(thin, sink, 0.05, 1.0, 10_000.0);

        assertTrue(thinStep < firstStep * 0.2,
                "a near-empty inlet should yield far less per stroke");
    }

    @Test
    void pumpMovesTheWholeMixtureNotJustOneSpecies() {
        RoomState room = cabin();
        room.gases().add(Gas.CARBON_DIOXIDE, 5.0);
        RoomState pipes = emptyPipes();
        double o2Fraction = room.gases().fraction(Gas.OXYGEN);

        GasTransfer.pump(room, pipes, 0.05, 1.0, 500.0);

        assertEquals(o2Fraction, pipes.gases().fraction(Gas.OXYGEN), 1e-9,
                "composition is preserved through the pump");
        assertTrue(pipes.gases().get(Gas.CARBON_DIOXIDE) > 0);
    }

    /**
     * The governor: a fixed swept volume is proportional to source pressure, so its largest
     * fractional bite — and largest kPa/s — lands at the moment the source is fullest. A
     * chamber-sized pump run for a full second at full pressure is exactly the case that
     * exceeded {@link Barotrauma#SAFE_FALL_KPA_PER_S} before this existed (PLAN.md).
     */
    @Test
    void neverDropsSourcePressureFasterThanBarotraumaCallsSafe() {
        RoomState room = cabin();
        RoomState pipes = emptyPipes();
        double before = room.pressureKPa();

        // A real airlock's own rated displacement, at a real chamber's own volume, for a
        // full second - the exact call GasPumpBlockEntity.pumpOnce still makes.
        GasTransfer.pump(room, pipes,
                play.xponer.astronima.block.entity.GasPumpBlockEntity.DISPLACEMENT_M3_PER_S,
                1.0, PressureVessel.WORKING_PRESSURE_KPA);

        double rate = (before - room.pressureKPa()) / 1.0;
        assertTrue(rate < Barotrauma.SAFE_FALL_KPA_PER_S,
                "the source dropped at " + rate + " kPa/s, at or past the rate Barotrauma"
                        + " calls dangerous - a real chamber pump-down must never reach this,"
                        + " however fast the pump is rated");
    }

    /**
     * Below the cap, the governor must not be limiting anything at all — moved moles should
     * match the plain swept-volume law exactly, with no silent extra throttling.
     */
    @Test
    void aSlowPumpIsNotThrottledByTheGovernorAtAll() {
        RoomState room = cabin();
        RoomState pipes = emptyPipes();
        double expectedUncapped = GasMixture.totalMolesFor(
                room.pressureKPa(), 0.05 * 1.0, room.temperatureK());

        double moved = GasTransfer.pump(room, pipes, 0.05, 1.0, 500.0);

        assertEquals(expectedUncapped, moved, 1e-9,
                "a pump far under the safe rate must move exactly what the plain swept-volume"
                        + " law says, not something already quietly reduced by the governor");
    }

    @Test
    void filterCapturesOneSpeciesUntilSaturated() {
        RoomState stream = cabin();
        stream.gases().add(Gas.HYDROGEN_SULFIDE, 2.0);
        RoomState cartridge = new RoomState(6, 1, new GasMixture(), 293.0);

        double captured = 0;
        for (int i = 0; i < 500; i++) {
            captured += GasTransfer.filter(stream, Gas.HYDROGEN_SULFIDE, cartridge, 0.5, 0.5, 1.0 - captured);
        }
        assertEquals(1.0, captured, 1e-6, "stops at capacity");
        assertEquals(1.0, cartridge.gases().get(Gas.HYDROGEN_SULFIDE), 1e-6);
        assertEquals(1.0, stream.gases().get(Gas.HYDROGEN_SULFIDE), 1e-6, "the rest stays in the stream");
        assertEquals(0.0, GasTransfer.filter(stream, Gas.HYDROGEN_SULFIDE, cartridge, 0.5, 0.5, 0.0), 1e-12);
    }
}
