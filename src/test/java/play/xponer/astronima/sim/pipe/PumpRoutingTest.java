package play.xponer.astronima.sim.pipe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fact two places in the mod were each answering for themselves: whether a pump's two
 * faces actually give it somewhere to move gas (PLAN.md, "duplicated pump-connectivity
 * predicates"). {@code GasPumpBlockEntity}'s real routing decision checks the two
 * resolved volumes are not the same one; a Jade tooltip built only from the two face
 * counts could not see that and read "1 in, 1 out" as fully routed regardless — exactly
 * the case a room ported to itself produces. This is the one shared answer both are meant
 * to agree on.
 */
class PumpRoutingTest {

    @Test
    void oneVolumeOnEachDifferentFaceIsUsable() {
        assertTrue(PumpRouting.isUsable(1, 1, false));
    }

    /**
     * The exact case that drifted: a room ported to itself puts one volume on each face
     * and it is the same volume. A verdict built only from the two counts (as the Jade
     * tooltip's own logic was) cannot see that and would call this usable; it is not.
     */
    @Test
    void oneVolumeOnEachFaceIsNotUsableWhenItIsTheSameVolume() {
        assertFalse(PumpRouting.isUsable(1, 1, true));
    }

    @Test
    void noVolumeOnEitherFaceIsNotUsable() {
        assertFalse(PumpRouting.isUsable(0, 1, false));
        assertFalse(PumpRouting.isUsable(1, 0, false));
        assertFalse(PumpRouting.isUsable(0, 0, false));
    }

    @Test
    void severalVolumesOnEitherFaceIsNotUsable() {
        assertFalse(PumpRouting.isUsable(2, 1, false));
        assertFalse(PumpRouting.isUsable(1, 2, false));
        assertFalse(PumpRouting.isUsable(3, 3, false));
    }
}
