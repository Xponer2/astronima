package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The router, which is the verb the whole tier is for.
 *
 * <p>Two things are load-bearing beyond "it finds a path". <strong>The route must be a real
 * chain</strong> — every consecutive pair genuinely adjacent, or the ghost would draw a line the
 * network cannot conduct along. And <strong>the answer must be stable</strong>: the same request
 * twice must give the same route, because the client previews it and the server re-runs it, and
 * a search that resolved ties by hash order would let those two disagree (PLAN rule 19).
 */
class WireRouterTest {

    /** A world with nothing in the way. */
    private static final WireRouter.Space OPEN = pixel -> true;

    private static WirePixel floorPixel(int x, int z, int u, int v) {
        return new WirePixel(x, 0, z, Face.DOWN, u, v);
    }

    // ---- the basics ------------------------------------------------------------

    @Test
    void itRoutesAcrossOneFace() {
        WirePixel from = floorPixel(0, 0, 2, 8);
        WirePixel to = floorPixel(0, 0, 12, 8);
        List<WirePixel> route = found(from, to, OPEN, WireRouter.Mode.PATHFIND);

        assertEquals(from, route.get(0));
        assertEquals(to, route.get(route.size() - 1));
        assertEquals(11, route.size(), "ten pixels of travel, eleven pixels of wire");
    }

    @Test
    void itRoutesFromOneCellToTheNext() {
        WirePixel from = floorPixel(0, 0, 8, 8);
        WirePixel to = floorPixel(2, 0, 8, 8);
        List<WirePixel> route = found(from, to, OPEN, WireRouter.Mode.PATHFIND);
        assertTrue(route.size() >= 32, "two blocks is at least two blocks of wire");
        assertChain(route);
    }

    /** Every step of a route must be a step the network would also accept. */
    @Test
    void aRouteIsAlwaysARealChain() {
        assertChain(found(floorPixel(0, 0, 1, 1), floorPixel(1, 0, 14, 12),
                OPEN, WireRouter.Mode.PATHFIND));
        assertChain(found(floorPixel(0, 0, 1, 1), floorPixel(1, 0, 14, 12),
                OPEN, WireRouter.Mode.STRAIGHT));
    }

    @Test
    void aRouteNeverVisitsAPixelTwice() {
        List<WirePixel> route = found(floorPixel(0, 0, 0, 0), floorPixel(1, 0, 15, 15),
                OPEN, WireRouter.Mode.PATHFIND);
        assertEquals(route.size(), new HashSet<>(route).size());
    }

    // ---- going round things ----------------------------------------------------

    /** A wall of taken pixels across the middle, with one gap in it. */
    private static WireRouter.Space wallWithADoorway() {
        return pixel -> !(pixel.face() == Face.DOWN && pixel.x() == 0 && pixel.z() == 0
                && pixel.u() == 8 && pixel.v() != 15);
    }

    @Test
    void pathfindGoesAroundAnObstacle() {
        WirePixel from = floorPixel(0, 0, 2, 4);
        WirePixel to = floorPixel(0, 0, 14, 4);
        List<WirePixel> route = found(from, to, wallWithADoorway(), WireRouter.Mode.PATHFIND);

        assertChain(route);
        assertTrue(route.stream().noneMatch(p -> p.u() == 8 && p.v() != 15),
                "it must not walk through the wall it was asked to avoid");
        assertTrue(route.size() > 13, "going around costs more than going straight");
    }

    /**
     * <strong>And straight mode refuses instead.</strong> The player asked for a straight run;
     * quietly diverting would be the router overruling them, and the useful answer is that it
     * stops — which says exactly which block to move.
     */
    @Test
    void straightModeRefusesRatherThanDetour() {
        WirePixel from = floorPixel(0, 0, 2, 4);
        WirePixel to = floorPixel(0, 0, 14, 4);
        assertFalse(WireRouter.route(from, to, wallWithADoorway(), WireRouter.Mode.STRAIGHT)
                .isPresent(), "a straight run through a wall is not a straight run");
    }

    @Test
    void straightModeIsHappyWhenNothingIsInTheWay() {
        List<WirePixel> route = found(floorPixel(0, 0, 2, 4), floorPixel(0, 0, 14, 4),
                OPEN, WireRouter.Mode.STRAIGHT);
        assertEquals(13, route.size(), "straight is straight: no wasted pixel");
        assertTrue(route.stream().allMatch(p -> p.v() == 4), "and it never wandered off its lane");
    }

    @Test
    void noRouteExistsThroughASolidWorld() {
        WireRouter.Space blocked = pixel -> pixel.equals(floorPixel(0, 0, 2, 4));
        assertFalse(WireRouter.route(floorPixel(0, 0, 2, 4), floorPixel(0, 0, 9, 4),
                blocked, WireRouter.Mode.PATHFIND).isPresent());
    }

    @Test
    void anEndThatCannotBeOccupiedIsNoRoute() {
        WireRouter.Space nowhere = pixel -> false;
        assertFalse(WireRouter.route(floorPixel(0, 0, 2, 4), floorPixel(0, 0, 9, 4),
                nowhere, WireRouter.Mode.PATHFIND).isPresent());
    }

    @Test
    void routingSomewhereYouAlreadyAreIsOnePixel() {
        WirePixel here = floorPixel(0, 0, 5, 5);
        assertEquals(List.of(here), found(here, here, OPEN, WireRouter.Mode.PATHFIND));
    }

    // ---- stability -------------------------------------------------------------

    /**
     * The same question must get the same answer — the client previews the route and the server
     * re-runs it, so an unstable tiebreak would let them lay different wire than was shown.
     */
    @Test
    void theSameRequestAlwaysGivesTheSameRoute() {
        WirePixel from = floorPixel(0, 0, 1, 1);
        WirePixel to = floorPixel(1, 0, 12, 9);
        List<WirePixel> first = found(from, to, OPEN, WireRouter.Mode.PATHFIND);
        for (int attempt = 0; attempt < 5; attempt++) {
            assertEquals(first, found(from, to, OPEN, WireRouter.Mode.PATHFIND),
                    "the route changed between identical requests");
        }
    }

    @Test
    void aRouteCostsOnePixelOfWirePerPixel() {
        List<WirePixel> route = found(floorPixel(0, 0, 2, 8), floorPixel(0, 0, 12, 8),
                OPEN, WireRouter.Mode.PATHFIND);
        assertEquals(route.size(), WireRouter.wireCost(route));
    }

    // ---- helpers ---------------------------------------------------------------

    private static List<WirePixel> found(WirePixel from, WirePixel to, WireRouter.Space space,
                                         WireRouter.Mode mode) {
        Optional<List<WirePixel>> route = WireRouter.route(from, to, space, mode);
        assertTrue(route.isPresent(), "expected a route from " + from + " to " + to);
        return route.get();
    }

    private static void assertChain(List<WirePixel> route) {
        for (int i = 1; i < route.size(); i++) {
            WirePixel previous = route.get(i - 1);
            Set<WirePixel> reachable = new HashSet<>(PixelGeometry.neighbours(previous));
            assertTrue(reachable.contains(route.get(i)),
                    "route jumps from " + previous + " to " + route.get(i));
        }
    }
}
