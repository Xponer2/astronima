package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The routing graph, checked over its whole surface rather than at a few sampled points.
 *
 * <p>Two properties carry this file, and both are the kind that hide rather than crash.
 * <strong>Symmetry</strong>: a step that can be taken must be reversible, or the pathfinder will
 * find routes the network cannot power. And <strong>agreement with {@link SurfaceAdjacency}</strong>:
 * the fine graph must never join two surfaces the coarse one says are not touching, or a trace
 * would tunnel through a wall — and everything would still appear to work.
 */
class PixelGeometryTest {

    private static final int LAST = FaceBasis.GRID - 1;

    // ---- inside a face ---------------------------------------------------------

    @Test
    void anInteriorPixelHasExactlyFourWaysOut() {
        WirePixel middle = new WirePixel(0, 0, 0, Face.DOWN, 8, 8);
        List<WirePixel> out = PixelGeometry.neighbours(middle);
        assertEquals(4, out.size(), "a grid is a grid");
        assertEquals(4, new HashSet<>(out).size(), "and none repeated");
        for (WirePixel neighbour : out) {
            assertEquals(SurfaceAdjacency.slotOf(middle), SurfaceAdjacency.slotOf(neighbour), "none of them leaves the surface");
        }
    }

    @Test
    void steppingMovesOnePixelAtATime() {
        WirePixel middle = new WirePixel(0, 0, 0, Face.DOWN, 8, 8);
        assertEquals(new WirePixel(0, 0, 0, Face.DOWN, 9, 8), middle.step(Face.EAST));
        assertEquals(new WirePixel(0, 0, 0, Face.DOWN, 7, 8), middle.step(Face.WEST));
        assertEquals(new WirePixel(0, 0, 0, Face.DOWN, 8, 9), middle.step(Face.SOUTH));
        assertEquals(new WirePixel(0, 0, 0, Face.DOWN, 8, 7), middle.step(Face.NORTH));
    }

    // ---- off the edge ----------------------------------------------------------

    /** A run crossing a seam must come out where it went in, or it would visibly kink. */
    @Test
    void goingStraightOnKeepsItsLane() {
        WirePixel atEdge = new WirePixel(0, 0, 0, Face.DOWN, LAST, 5);
        assertTrue(atEdge.atEdge(Face.EAST));
        WirePixel next = PixelGeometry.straightOn(atEdge, Face.EAST);

        assertEquals(new WireNode(1, 0, 0, Face.DOWN), SurfaceAdjacency.slotOf(next), "the next cell's floor");
        assertEquals(0, next.u(), "it enters at the near edge");
        assertEquals(5, next.v(), "and at the same place across the seam");
    }

    /**
     * Turning up the wall of the same cell: the floor's {@code v} runs the same way as the
     * wall's {@code u}, so the lane carries over into a different coordinate.
     */
    @Test
    void aTraceTurnsUpTheWallAtTheSameLane() {
        WirePixel atEdge = new WirePixel(0, 0, 0, Face.DOWN, LAST, 5);
        WirePixel up = PixelGeometry.corner(atEdge, Face.EAST, true);

        assertEquals(new WireNode(0, 0, 0, Face.EAST), SurfaceAdjacency.slotOf(up), "the east wall of this cell");
        assertEquals(5, up.u(), "the lane is preserved through the turn");
        assertEquals(0, up.v(), "arriving at the bottom, where the wall meets the floor");
    }

    /** And over the lip of its own support block, arriving at the top of that block's side. */
    @Test
    void aTraceWrapsTheOutsideOfACorner() {
        WirePixel atEdge = new WirePixel(0, 0, 0, Face.DOWN, LAST, 5);
        WirePixel over = PixelGeometry.corner(atEdge, Face.EAST, false);

        assertEquals(new WireNode(1, -1, 0, Face.WEST), SurfaceAdjacency.slotOf(over),
                "hanging on the same support block, one step out and down");
        assertTrue(SurfaceAdjacency.slotOf(atEdge).sharesSupportWith(SurfaceAdjacency.slotOf(over)),
                "an outside corner is defined by sharing the support");
        assertEquals(5, over.u(), "the lane survives here too");
        assertEquals(LAST, over.v(), "arriving at the top, where it came over the edge");
    }

    // ---- the properties that matter --------------------------------------------

    /**
     * <strong>Every step must be reversible.</strong> An asymmetric graph gives the pathfinder
     * routes the network then refuses to power, and the player sees a wire they laid that does
     * not conduct.
     */
    @Test
    void everyStepCanBeTakenBackwards() {
        for (WirePixel from : sample()) {
            for (WirePixel to : PixelGeometry.neighbours(from)) {
                assertTrue(PixelGeometry.neighbours(to).contains(from),
                        "cannot get back from " + to + " to " + from);
            }
        }
    }

    /**
     * <strong>The fine graph may never contradict the coarse one.</strong> If these disagree a
     * trace could step onto a surface {@link SurfaceAdjacency} says is not touching — through a wall,
     * in effect — and nothing would look wrong.
     */
    @Test
    void noPixelStepLeavesForASurfaceThatIsNotTouching() {
        for (WirePixel from : sample()) {
            for (WirePixel to : PixelGeometry.neighbours(from)) {
                if (SurfaceAdjacency.slotOf(from).equals(SurfaceAdjacency.slotOf(to))) {
                    continue; // moved within one face
                }
                assertTrue(SurfaceAdjacency.connects(SurfaceAdjacency.slotOf(from), SurfaceAdjacency.slotOf(to)),
                        SurfaceAdjacency.slotOf(from) + " and " + SurfaceAdjacency.slotOf(to) + " are not adjacent surfaces, but a"
                                + " pixel stepped between them: " + from + " -> " + to);
            }
        }
    }

    @Test
    void noStepEverLandsWhereItStarted() {
        for (WirePixel from : sample()) {
            assertFalse(PixelGeometry.neighbours(from).contains(from));
        }
    }

    @Test
    void everyNeighbourIsDistinct() {
        for (WirePixel from : sample()) {
            List<WirePixel> out = PixelGeometry.neighbours(from);
            assertEquals(out.size(), new HashSet<>(out).size(), "duplicate neighbour at " + from);
        }
    }

    /** A pixel off the grid is a bug in the caller, and must not be quietly wrapped. */
    @Test
    void pixelsOffTheGridAreRefused() {
        Set<Integer> bad = Set.of(-1, FaceBasis.GRID);
        for (int value : bad) {
            try {
                new WirePixel(0, 0, 0, Face.DOWN, value, 0);
                throw new AssertionError("accepted u=" + value);
            } catch (IllegalArgumentException expected) {
                // as it should
            }
        }
    }

    // ---- the face basis --------------------------------------------------------

    @Test
    void everyFaceHasTwoPerpendicularInPlaneAxes() {
        for (Face face : Face.values()) {
            Face u = FaceBasis.uAxis(face);
            Face v = FaceBasis.vAxis(face);
            assertTrue(face.perpendicularTo(u), u + " is not in the plane of " + face);
            assertTrue(face.perpendicularTo(v), v + " is not in the plane of " + face);
            assertTrue(u.perpendicularTo(v), "the two axes of " + face + " must differ");
        }
    }

    @Test
    void transferMirrorsOnlyWhenTheTargetMeasuresTheOtherWay() {
        for (Face target : Face.values()) {
            Face along = FaceBasis.uAxis(target);
            assertEquals(3, FaceBasis.transfer(target, along, 3), "same direction, same value");
            assertEquals(FaceBasis.GRID - 1 - 3,
                    FaceBasis.transfer(target, along.opposite(), 3), "reversed, so mirrored");
        }
    }

    /** Corners, edges and middles of several faces in several cells. */
    private static List<WirePixel> sample() {
        List<WirePixel> pixels = new ArrayList<>();
        int[] coordinates = {0, 1, 7, LAST - 1, LAST};
        for (Face face : Face.values()) {
            for (int u : coordinates) {
                for (int v : coordinates) {
                    pixels.add(new WirePixel(0, 0, 0, face, u, v));
                }
            }
        }
        return pixels;
    }
}
