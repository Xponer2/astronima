package play.xponer.astronima.sim.storage;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The real flood-fill counting algorithm, against a fake 3D grid and neighbour function rather
 *  than a real {@code Level}/{@code BlockPos} — see {@code design/data-cells.md} §9. */
class ConnectedRegionTest {

    /** A plain, Minecraft-free stand-in for a block position — just enough to have six real
     *  neighbours, exactly what the algorithm actually needs from one. */
    private record Pos(int x, int y, int z) {
        List<Pos> neighbours() {
            return List.of(
                    new Pos(x + 1, y, z), new Pos(x - 1, y, z),
                    new Pos(x, y + 1, z), new Pos(x, y - 1, z),
                    new Pos(x, y, z + 1), new Pos(x, y, z - 1));
        }
    }

    private static final Pos ORIGIN = new Pos(0, 0, 0);

    @Test
    void noMatchingNeighboursCountsZero() {
        assertEquals(0, ConnectedRegion.size(ORIGIN, Pos::neighbours, pos -> false));
    }

    @Test
    void aSingleAdjacentMatchCountsOne() {
        Pos up = new Pos(0, 1, 0);
        assertEquals(1, ConnectedRegion.size(ORIGIN, Pos::neighbours, Set.of(up)::contains));
    }

    /** The real point of a flood fill rather than a straight-line or fixed-cube check: an
     *  L-shaped, branching structure must still all be counted. */
    @Test
    void anLShapedBranchingRegionIsFullyCounted() {
        Pos up1 = new Pos(0, 1, 0);
        Pos up2 = new Pos(0, 2, 0);
        Pos branch = new Pos(0, 2, 1);
        Pos branchTip = new Pos(0, 2, 2);
        Set<Pos> region = Set.of(up1, up2, branch, branchTip);
        assertEquals(4, ConnectedRegion.size(ORIGIN, Pos::neighbours, region::contains));
    }

    @Test
    void aMatchNotTouchingTheRegionIsNotCounted() {
        Pos connected = new Pos(0, 1, 0);
        Pos disconnected = new Pos(5, 5, 5);
        Set<Pos> region = Set.of(connected, disconnected);
        assertEquals(1, ConnectedRegion.size(ORIGIN, Pos::neighbours, region::contains));
    }

    @Test
    void aLargeConnectedRunIsCountedInFull() {
        Set<Pos> region = new HashSet<>();
        Pos current = ORIGIN;
        for (int i = 0; i < 50; i++) {
            current = new Pos(current.x() + 1, current.y(), current.z());
            region.add(current);
        }
        assertEquals(50, ConnectedRegion.size(ORIGIN, Pos::neighbours, region::contains));
    }
}
