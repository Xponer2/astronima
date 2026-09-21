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
 * The connection rules, walked completely rather than sampled.
 *
 * <p>This is worth doing exhaustively because the failure has no symptom. A corner that joins
 * when it should not merges two circuits, and everything keeps working — the machine runs, the
 * lamp lights — until a player's logic misbehaves for a reason nothing on screen can show them.
 * The space is small enough to check all of, so there is no excuse for checking some of it.
 */
class SurfaceAdjacencyTest {

    /** A wire lying on a floor: it is in the cell above the floor block, on that cell's bottom. */
    private static final WireNode ON_THE_FLOOR = new WireNode(0, 0, 0, Face.DOWN);

    // ---- case 1: along a surface -----------------------------------------------

    @Test
    void wireRunsAlongTheSurfaceItLiesOn() {
        for (Face step : List.of(Face.NORTH, Face.SOUTH, Face.EAST, Face.WEST)) {
            WireNode along = ON_THE_FLOOR.offset(step);
            assertTrue(SurfaceAdjacency.connects(ON_THE_FLOOR, along),
                    "a floor wire must run " + step);
            assertTrue(SurfaceAdjacency.straight(ON_THE_FLOOR, along));
        }
    }

    /**
     * And it does <em>not</em> reach the floor of the storey above. Same face, but the step is
     * along the normal — two different surfaces with a block of air between them.
     */
    @Test
    void wireDoesNotJumpBetweenStoreys() {
        WireNode floorAbove = new WireNode(0, 1, 0, Face.DOWN);
        assertFalse(SurfaceAdjacency.connects(ON_THE_FLOOR, floorAbove),
                "these are two different floors, one above the other");
    }

    @Test
    void wireDoesNotReachTwoCellsAway() {
        assertFalse(SurfaceAdjacency.connects(ON_THE_FLOOR, new WireNode(2, 0, 0, Face.DOWN)));
    }

    // ---- case 2: the inside of a corner -----------------------------------------

    @Test
    void wireTurnsUpTheWallOfItsOwnCell() {
        WireNode upTheWall = new WireNode(0, 0, 0, Face.WEST);
        assertTrue(SurfaceAdjacency.connects(ON_THE_FLOOR, upTheWall),
                "floor and wall meet inside the corner of one cell");
        assertTrue(SurfaceAdjacency.insideCorner(ON_THE_FLOOR, upTheWall));
    }

    /** Floor and ceiling of one cell are a whole block apart. Joining them would jump a gap. */
    @Test
    void theFloorDoesNotTouchTheCeiling() {
        WireNode ceiling = new WireNode(0, 0, 0, Face.UP);
        assertFalse(SurfaceAdjacency.connects(ON_THE_FLOOR, ceiling));
    }

    // ---- case 3: the outside of a corner ----------------------------------------

    /**
     * The wire reaches the east edge of the floor block and wraps down its side. Both slots
     * hang on the same block — that is what makes it a bend rather than a leap.
     */
    @Test
    void wireWrapsOverTheEdgeOfItsSupport() {
        WireNode overTheEdge = new WireNode(1, -1, 0, Face.WEST);
        assertTrue(ON_THE_FLOOR.sharesSupportWith(overTheEdge),
                "both are fastened to the block at (0,-1,0)");
        assertTrue(SurfaceAdjacency.connects(ON_THE_FLOOR, overTheEdge));
        assertTrue(SurfaceAdjacency.outsideCorner(ON_THE_FLOOR, overTheEdge));
    }

    /** The two corner cases must not be confusable: each has a different block in common. */
    @Test
    void insideAndOutsideCornersAreDistinguishedByWhatTheyShare() {
        WireNode inside = new WireNode(0, 0, 0, Face.WEST);
        WireNode outside = new WireNode(1, -1, 0, Face.WEST);

        assertTrue(SurfaceAdjacency.insideCorner(ON_THE_FLOOR, inside));
        assertFalse(SurfaceAdjacency.outsideCorner(ON_THE_FLOOR, inside));

        assertTrue(SurfaceAdjacency.outsideCorner(ON_THE_FLOOR, outside));
        assertFalse(SurfaceAdjacency.insideCorner(ON_THE_FLOOR, outside));
    }

    // ---- the whole space --------------------------------------------------------

    @Test
    void aWireIsNotConnectedToItself() {
        for (Face face : Face.values()) {
            WireNode node = new WireNode(0, 0, 0, face);
            assertFalse(SurfaceAdjacency.connects(node, node));
        }
    }

    /** Current does not care which end you ask from. */
    @Test
    void connectionIsSymmetricEverywhere() {
        List<WireNode> nodes = region(1);
        for (WireNode a : nodes) {
            for (WireNode b : nodes) {
                assertEquals(SurfaceAdjacency.connects(a, b), SurfaceAdjacency.connects(b, a),
                        "asymmetric between " + a + " and " + b);
            }
        }
    }

    /**
     * <strong>The test that keeps the router honest.</strong> {@code neighbours} is what the
     * route finder walks and {@code connects} is what the network believes; two nearly identical
     * implementations of one idea is exactly how a router comes to propose runs the circuit then
     * refuses to power. They are checked against each other over the entire neighbourhood.
     */
    @Test
    void everyNeighbourConnectsAndEveryConnectionIsANeighbour() {
        List<WireNode> candidates = region(2);
        for (Face face : Face.values()) {
            WireNode anchor = new WireNode(0, 0, 0, face);
            Set<WireNode> claimed = new HashSet<>(SurfaceAdjacency.neighbours(anchor));
            for (WireNode candidate : candidates) {
                assertEquals(SurfaceAdjacency.connects(anchor, candidate), claimed.contains(candidate),
                        "neighbours() and connects() disagree about " + anchor + " -> " + candidate);
            }
        }
    }

    @Test
    void everySlotHasTwelveWaysOut() {
        for (Face face : Face.values()) {
            List<WireNode> out = SurfaceAdjacency.neighbours(new WireNode(0, 0, 0, face));
            assertEquals(12, out.size(), "four along the surface, four in, four around");
            assertEquals(12, new HashSet<>(out).size(), "and none of them repeated");
        }
    }

    /** Every cell within {@code radius}, on every face. */
    private static List<WireNode> region(int radius) {
        List<WireNode> nodes = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    for (Face face : Face.values()) {
                        nodes.add(new WireNode(x, y, z, face));
                    }
                }
            }
        }
        return nodes;
    }

    // ---- the face algebra itself ------------------------------------------------

    @Test
    void oppositesAreOpposite() {
        for (Face face : Face.values()) {
            assertEquals(face, face.opposite().opposite());
            assertEquals(-1, face.dot(face.opposite()));
            assertEquals(1, face.dot(face));
            assertFalse(face.perpendicularTo(face.opposite()));
            assertFalse(face.perpendicularTo(face));
        }
    }

    @Test
    void perpendicularMeansTheNormalsArePerpendicular() {
        for (Face a : Face.values()) {
            for (Face b : Face.values()) {
                assertEquals(a.dot(b) == 0, a.perpendicularTo(b),
                        a + " vs " + b + ": the predicate and the arithmetic must agree");
            }
        }
    }
}
