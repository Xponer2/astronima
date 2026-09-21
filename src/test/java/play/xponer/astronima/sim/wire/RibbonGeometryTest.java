package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code design/bus.md} §5's test plan and §6's mutation table, both written before this class.
 *
 * <p>The property that matters most is not "a route was produced" — it is <strong>every lane stays
 * distinct from every other lane, at every step, including through a turn</strong>. A test that only
 * checked "lane 1 differs from lane 0" would pass on a bug that let two lanes cross and swap sides
 * mid-route; the tests here check the whole set at every index instead.
 */
class RibbonGeometryTest {

    private static final int LAST = FaceBasis.GRID - 1;

    // ---- the straight case: exact, hand-computed pixels -------------------------

    @Test
    void aStraightRunOffsetsEveryLaneByExactlyTwoPixels() {
        // Three steps east across a floor, staying well clear of any edge.
        List<WirePixel> lane0 = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 3, 5),
                new WirePixel(0, 0, 0, Face.DOWN, 4, 5),
                new WirePixel(0, 0, 0, Face.DOWN, 5, 5));

        List<List<WirePixel>> lanes = RibbonGeometry.laneRoutes(lane0, 3).orElseThrow();

        assertEquals(lane0, lanes.get(0), "lane 0 is untouched");
        assertEquals(List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 3, 7),
                new WirePixel(0, 0, 0, Face.DOWN, 4, 7),
                new WirePixel(0, 0, 0, Face.DOWN, 5, 7)), lanes.get(1));
        assertEquals(List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 3, 9),
                new WirePixel(0, 0, 0, Face.DOWN, 4, 9),
                new WirePixel(0, 0, 0, Face.DOWN, 5, 9)), lanes.get(2));
    }

    /** Travel along {@code v} instead of {@code u}: the offset axis must follow, not stay fixed. */
    @Test
    void theOffsetAxisFollowsWhicheverAxisTravelIsNotOn() {
        List<WirePixel> lane0 = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 5, 3),
                new WirePixel(0, 0, 0, Face.DOWN, 5, 4));

        List<List<WirePixel>> lanes = RibbonGeometry.laneRoutes(lane0, 2).orElseThrow();

        assertEquals(List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 7, 3),
                new WirePixel(0, 0, 0, Face.DOWN, 7, 4)), lanes.get(1), "offset lands on u, not v");
    }

    // ---- corners: the exact spot a re-derived offset would get wrong ------------

    /**
     * The inside-corner fixture {@code PixelGeometryTest.aTraceTurnsUpTheWallAtTheSameLane} already
     * proved lane 0's own lane survives the turn. This is the same corner, with a second lane
     * offset going in — the coordinate that lands on the new face is the <em>preserved</em> one,
     * not a blind "always shift v" rule, so this is exactly the case a re-derivation bug breaks.
     */
    @Test
    void anInsideCornerCarriesTheOffsetToTheRightCoordinate() {
        List<WirePixel> lane0 = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, LAST, 5),
                new WirePixel(0, 0, 0, Face.EAST, 5, 0));

        List<List<WirePixel>> lanes = RibbonGeometry.laneRoutes(lane0, 2).orElseThrow();

        assertEquals(new WirePixel(0, 0, 0, Face.EAST, 7, 0), lanes.get(1).get(1),
                "the lane survives the turn onto the new face's own u");
    }

    /**
     * The outside-corner fixture {@code PixelGeometryTest.aTraceWrapsTheOutsideOfACorner}: the one
     * place {@code FaceBasis.transfer} mirrors rather than passing the value through, and
     * {@code design/bus.md} §5 names this exact spot as the mutation most likely to slip past a
     * looser test.
     */
    @Test
    void anOutsideCornerCarriesTheOffsetThroughTheMirror() {
        List<WirePixel> lane0 = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, LAST, 5),
                new WirePixel(1, -1, 0, Face.WEST, 5, LAST));

        List<List<WirePixel>> lanes = RibbonGeometry.laneRoutes(lane0, 2).orElseThrow();

        assertEquals(new WirePixel(1, -1, 0, Face.WEST, 7, LAST), lanes.get(1).get(1),
                "preserved coordinate lands on the new face's u, mirrored not re-derived");
    }

    // ---- the property that matters most: nobody crosses, ever -------------------

    @Test
    void everyLaneStaysDistinctFromEveryOtherLaneAtEveryStep() {
        // Built by walking PixelGeometry's own functions rather than typed by hand, so the fixture
        // itself cannot be a broken chain: an interior run, then an inside corner onto a second
        // face. v=1 leaves room for all eight lanes (§ "fitting on the grid" needs 14 pixels of
        // headroom) at the seed; the corner alone does not consume any of that headroom — only
        // further travel along the face it lands on would (see the dedicated test for that case).
        List<WirePixel> lane0 = new java.util.ArrayList<>();
        WirePixel cur = new WirePixel(0, 0, 0, Face.DOWN, 10, 1);
        lane0.add(cur);
        for (int i = 0; i < 5; i++) {
            cur = cur.step(Face.EAST);
            lane0.add(cur);
        }
        cur = PixelGeometry.corner(cur, Face.EAST, true);
        lane0.add(cur);
        assertRealAdjacencyChain(lane0);

        List<List<WirePixel>> lanes = RibbonGeometry.laneRoutes(lane0, 8).orElseThrow();
        assertEquals(8, lanes.size());

        for (int step = 0; step < lane0.size(); step++) {
            Set<WirePixel> here = new HashSet<>();
            for (List<WirePixel> lane : lanes) {
                assertTrue(here.add(lane.get(step)), "two lanes landed on the same pixel at step " + step);
            }
        }
    }

    /**
     * The scenario that first surfaced this: an inside corner can hand a lane's offset to what is
     * now the <em>along</em> coordinate of the new face, so a lane that had plenty of room before
     * the turn can run out of room just past it — even though lane 0 itself, and every lane's own
     * starting pixel, fit comfortably. This must refuse the whole leg, the same as a seed that never
     * fit at all, not throw and not silently lay the lanes that happened to survive.
     */
    @Test
    void aLaneThatRunsOffTheFaceAfterACornerRefusesTheWholeSet() {
        List<WirePixel> lane0 = new java.util.ArrayList<>();
        WirePixel cur = new WirePixel(0, 0, 0, Face.DOWN, 10, 1);
        lane0.add(cur);
        for (int i = 0; i < 5; i++) {
            cur = cur.step(Face.EAST);
            lane0.add(cur);
        }
        cur = PixelGeometry.corner(cur, Face.EAST, true);
        lane0.add(cur);
        // One more step along the new face's own u-axis: harmless for lane 0 (u=1 there), but
        // lane 7's offset lands at u=15 after the same corner, and stepping further would be u=16.
        cur = cur.step(Face.SOUTH);
        lane0.add(cur);
        assertRealAdjacencyChain(lane0);

        Optional<List<List<WirePixel>>> lanes = RibbonGeometry.laneRoutes(lane0, 8);

        assertFalse(lanes.isPresent(), "lane 7 has nowhere to go here, and the whole set must refuse");
    }

    /** Two lanes derived from the same route can never be the ordinary neighbour of one another. */
    @Test
    void noLaneEverStepsOntoAnotherLanesPixel() {
        List<WirePixel> lane0 = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 6, 6),
                new WirePixel(0, 0, 0, Face.DOWN, 7, 6),
                new WirePixel(0, 0, 0, Face.DOWN, 8, 6));
        List<List<WirePixel>> lanes = RibbonGeometry.laneRoutes(lane0, 4).orElseThrow();

        Set<WirePixel> all = new HashSet<>();
        for (List<WirePixel> lane : lanes) {
            all.addAll(lane);
        }
        int total = lanes.stream().mapToInt(List::size).sum();
        assertEquals(total, all.size(), "some lane occupies a pixel another lane also occupies");
    }

    // ---- fitting on the grid -----------------------------------------------------

    @Test
    void seatingFlipsDirectionWhenTheDefaultSideRunsOutOfRoom() {
        // Near the far edge: eight lanes at pitch 2 need 14 pixels of headroom, which "up" from
        // v=14 does not have — so the whole ribbon must fan the other way instead.
        List<WirePixel> lane0 = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 3, 14),
                new WirePixel(0, 0, 0, Face.DOWN, 4, 14));

        List<List<WirePixel>> lanes = RibbonGeometry.laneRoutes(lane0, 3).orElseThrow();

        assertEquals(new WirePixel(0, 0, 0, Face.DOWN, 3, 10), lanes.get(2).get(0),
                "fanned downward instead of running off the grid");
    }

    @Test
    void refusesWhenNeitherDirectionSeatsEveryLane() {
        // Eight lanes need 14 pixels either way; starting in the middle, neither side has that
        // much room, so there is nowhere honest to put lane 7.
        List<WirePixel> lane0 = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 3, 8),
                new WirePixel(0, 0, 0, Face.DOWN, 4, 8));

        Optional<List<List<WirePixel>>> lanes = RibbonGeometry.laneRoutes(lane0, 8);

        assertFalse(lanes.isPresent(), "eight lanes cannot seat here, and must say so rather than clip");
    }

    // ---- degenerate inputs --------------------------------------------------------

    @Test
    void oneLaneIsJustLaneZero() {
        List<WirePixel> lane0 = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 3, 5),
                new WirePixel(0, 0, 0, Face.DOWN, 4, 5));
        List<List<WirePixel>> lanes = RibbonGeometry.laneRoutes(lane0, 1).orElseThrow();
        assertEquals(1, lanes.size());
        assertEquals(lane0, lanes.get(0));
    }

    @Test
    void aRouteThatIsNotARealAdjacencyChainIsRefusedLoudly() {
        List<WirePixel> broken = List.of(
                new WirePixel(0, 0, 0, Face.DOWN, 3, 5),
                new WirePixel(0, 0, 0, Face.DOWN, 9, 9)); // not a neighbour of the first
        assertThrows(IllegalArgumentException.class, () -> RibbonGeometry.laneRoutes(broken, 2));
    }

    // ---- helpers -----------------------------------------------------------------

    /** Fails loudly if a hand-built fixture route was not actually a chain of real neighbours. */
    private static void assertRealAdjacencyChain(List<WirePixel> route) {
        for (int i = 1; i < route.size(); i++) {
            assertTrue(PixelGeometry.neighbours(route.get(i - 1)).contains(route.get(i)),
                    route.get(i - 1) + " -> " + route.get(i) + " is not a real step; fix the fixture");
        }
    }
}
