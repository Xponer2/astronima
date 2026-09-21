package play.xponer.astronima.sim.pipe;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Gas;
import play.xponer.astronima.sim.GasMixture;
import play.xponer.astronima.sim.RoomState;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * D3's own "colour-coded contents" half (design/wrench.md §4), reported in words through the
 * wrench survey rather than the still-not-built world-space colouring.
 */
class DominantGasTest {

    private static RoomState room(long id, Gas gas, double moles) {
        GasMixture mix = new GasMixture();
        if (gas != null) {
            mix.add(gas, moles);
        }
        return new RoomState(id, 27, mix, 293.0);
    }

    @Test
    void emptyRunHasNoDominantGas() {
        assertNull(RunDiagnosis.dominantGas(List.of(room(0, null, 0))));
    }

    @Test
    void oneRoomsGasIsDominant() {
        assertEquals(Gas.OXYGEN, RunDiagnosis.dominantGas(List.of(room(0, Gas.OXYGEN, 5.0))));
    }

    /** Pools across every room the run joins, not just the one the player is standing in. */
    @Test
    void poolsAcrossEveryRoomTheRunJoins() {
        RoomState mostlyCo2 = room(0, Gas.CARBON_DIOXIDE, 10.0);
        RoomState littleO2 = room(1, Gas.OXYGEN, 2.0);
        assertEquals(Gas.CARBON_DIOXIDE,
                RunDiagnosis.dominantGas(List.of(mostlyCo2, littleO2)));
    }

    /** A trace amount elsewhere must not outrank the real majority species. */
    @Test
    void aTraceGasNeverOutranksTheMajority() {
        GasMixture mix = new GasMixture();
        mix.add(Gas.NITROGEN, 100.0);
        mix.add(Gas.CARBON_MONOXIDE, 0.001);
        RoomState mixed = new RoomState(0, 27, mix, 293.0);
        assertEquals(Gas.NITROGEN, RunDiagnosis.dominantGas(List.of(mixed)));
    }
}
