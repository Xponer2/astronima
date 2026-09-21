package play.xponer.astronima.sim.room;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the scan makes of a room's walls — the geometry the whole thermal layer runs on.
 *
 * <p>Written as the two builds a player actually makes: a box dug into the asteroid, and the
 * same box standing on the surface. Everything the thermal phase promises turns on the scan
 * telling those apart, and it fails silently if it does not — every number stays plausible,
 * the buried base just never gets warm.
 */
class ShellTest {

    /** A world you describe by listing what is solid; everything else is open. */
    private record Blocks(Map<CellPos, BlockKind> kinds, Set<CellPos> insulated,
                          Set<CellPos> painted) implements BlockAccess {
        @Override
        public BlockKind kindAt(CellPos pos) {
            return kinds.getOrDefault(pos, BlockKind.OPEN);
        }

        @Override
        public boolean insulatedAt(CellPos pos) {
            return insulated.contains(pos);
        }

        @Override
        public boolean paintedAt(CellPos pos) {
            return painted.contains(pos);
        }
    }

    /**
     * A 1×1×1 room walled in on all six sides, and beyond each wall whatever is asked for.
     *
     * @param rockBehind true to pack solid rock behind the shell, false to leave vacuum
     */
    private static Blocks oneCellRoom(boolean rockBehind, Set<CellPos> insulated) {
        return oneCellRoom(rockBehind, insulated, Set.of());
    }

    private static Blocks oneCellRoom(boolean rockBehind, Set<CellPos> insulated,
                                      Set<CellPos> painted) {
        Map<CellPos, BlockKind> kinds = new HashMap<>();
        CellPos middle = new CellPos(0, 0, 0);
        for (CellPos wall : middle.neighbors()) {
            kinds.put(wall, BlockKind.SEALED);
            if (rockBehind) {
                kinds.put(new CellPos(2 * wall.x(), 2 * wall.y(), 2 * wall.z()),
                        BlockKind.SEALED);
            }
        }
        return new Blocks(kinds, insulated, painted);
    }

    /**
     * <em>"I dug my base into the rock like everyone said to."</em>
     *
     * <p><strong>The row the mechanic turns on.</strong> A face with rock behind it conducts
     * into an asteroid at 213 K; a face with nothing behind it radiates against a 2.7 K sky
     * to the fourth power. Those differ by an order of magnitude, so reading the walls
     * backwards makes burying a base pointless — and it would look like a balance complaint
     * rather than a bug.
     */
    @Test
    void aRoomCutIntoRockReadsAsBuriedAndOneInTheOpenDoesNot() {
        Shell buried = RoomScanner.scan(oneCellRoom(true, Set.of()),
                new CellPos(0, 0, 0), 64).shell();
        Shell exposed = RoomScanner.scan(oneCellRoom(false, Set.of()),
                new CellPos(0, 0, 0), 64).shell();

        assertEquals(1.0, buried.buriedFraction(), 1e-9,
                "a room with rock behind every wall did not read as buried");
        assertEquals(0.0, buried.skyFraction(), 1e-9);

        assertEquals(1.0, exposed.skyFraction(), 1e-9,
                "a room with vacuum behind every wall did not read as exposed");
        assertEquals(0.0, exposed.buriedFraction(), 1e-9);
    }

    /** Six walls is six faces. Area is the unit, because area is what radiates. */
    @Test
    void everyBoundaryFaceIsCounted() {
        Shell shell = RoomScanner.scan(oneCellRoom(false, Set.of()),
                new CellPos(0, 0, 0), 64).shell();

        assertEquals(6, shell.totalFaces(),
                "a one-cell room has six walls and the scan counted " + shell.totalFaces());
    }

    /**
     * <em>"I insulated one wall. Did it do anything?"</em>
     *
     * <p>It did a sixth of something, and the instrument has to be able to say so. This is
     * the number a player will suspect the game of fudging, because doing part of the job
     * and getting most of the benefit is exactly what a badly-modelled shell would promise.
     */
    @Test
    void insulatingPartOfAShellCountsInProportion() {
        Set<CellPos> oneWall = new HashSet<>(Set.of(new CellPos(1, 0, 0)));
        Shell shell = RoomScanner.scan(oneCellRoom(true, oneWall),
                new CellPos(0, 0, 0), 64).shell();

        assertEquals(1.0 / 6, shell.insulatedFraction(), 1e-9,
                "one insulated wall out of six read as " + shell.insulatedFraction());
    }

    /**
     * <em>"Half my base is in the hillside."</em>
     *
     * <p>The build most people actually end up with, and the one an all-or-nothing model
     * gets wrong in the most flattering direction.
     */
    @Test
    void aHalfBuriedRoomIsReportedAsHalfBuried() {
        Map<CellPos, BlockKind> kinds = new HashMap<>();
        CellPos middle = new CellPos(0, 0, 0);
        int packed = 0;
        for (CellPos wall : middle.neighbors()) {
            kinds.put(wall, BlockKind.SEALED);
            if (packed++ < 3) {
                kinds.put(new CellPos(2 * wall.x(), 2 * wall.y(), 2 * wall.z()),
                        BlockKind.SEALED);
            }
        }
        Shell shell = RoomScanner.scan(new Blocks(kinds, Set.of(), Set.of()), middle, 64).shell();

        assertEquals(0.5, shell.buriedFraction(), 1e-9);
        assertEquals(0.5, shell.skyFraction(), 1e-9);
        assertTrue(shell.buriedFraction() + shell.skyFraction() == 1.0,
                "every face must be one or the other, and these summed to "
                        + (shell.buriedFraction() + shell.skyFraction()));
    }

    /**
     * <em>"I painted one wall white. Did it register as anything?"</em>
     *
     * <p>Plan (rule 12): design/albedo-paint.md §5.4. The same shape
     * {@link #insulatingPartOfAShellCountsInProportion} already proves for insulation — painted
     * has to be its own, independently-counted fraction, not folded into insulation or lost.
     */
    @Test
    void paintingPartOfAShellCountsInProportionAndIndependentlyOfInsulation() {
        // Different counts on purpose: painting two walls and insulating one, all three
        // different walls, so a scan that attributed either count to the wrong property would
        // read back a different, wrong fraction rather than the right number for the wrong
        // reason - the two must genuinely be counted apart, not just both correct by symmetry.
        Set<CellPos> twoPaintedWalls = new HashSet<>(
                Set.of(new CellPos(1, 0, 0), new CellPos(0, 1, 0)));
        Set<CellPos> oneInsulatedWall = new HashSet<>(Set.of(new CellPos(-1, 0, 0)));
        Shell shell = RoomScanner.scan(
                oneCellRoom(true, oneInsulatedWall, twoPaintedWalls),
                new CellPos(0, 0, 0), 64).shell();

        assertEquals(2.0 / 6, shell.paintedFraction(), 1e-9,
                "two painted walls out of six read as " + shell.paintedFraction());
        assertEquals(1.0 / 6, shell.insulatedFraction(), 1e-9,
                "the one insulated wall (none of which are among the painted ones) should be "
                        + "unaffected by paint being tracked too");
    }
}
