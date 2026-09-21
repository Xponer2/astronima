package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A route that would brush past somebody else's run takes the long way instead.
 *
 * <p><strong>Reported, and physically the router's fault rather than the rule's.</strong> Two
 * same-colour conductors touching <em>are</em> one circuit — that is what a splice is, and the
 * whole colour system rests on it. What was wrong is that the <em>router</em> made that connection
 * while getting from A to B: the player asked to reach a point, not to join a circuit, and the
 * merge was invisible. <em>"Если два провода одинакового цвета рядом провести, они соединяются,
 * даже если ты не ставил соединение."</em>
 *
 * <p>A cost rather than a refusal, because a corridor may have room for exactly one lane and a
 * router that gave up there would be worse than one that brushed.
 */
class RoutePenaltyTest {

    private static WirePixel at(int u, int v) {
        return new WirePixel(0, 0, 0, Face.DOWN, u, v);
    }

    /** Pixels the player already has conductor on, laid down the middle of the face. */
    private static final Set<WirePixel> EXISTING =
            Set.of(at(8, 4), at(8, 5), at(8, 6), at(8, 7), at(8, 8));

    /** Everything on this face is free; brushing the run down the middle is expensive. */
    private static WireRouter.Space fussy() {
        return new WireRouter.Space() {
            @Override
            public boolean canOccupy(WirePixel pixel) {
                return pixel.x() == 0 && pixel.y() == 0 && pixel.z() == 0
                        && pixel.face() == Face.DOWN && !EXISTING.contains(pixel);
            }

            @Override
            public int penalty(WirePixel pixel) {
                for (WirePixel taken : EXISTING) {
                    if (Math.abs(taken.u() - pixel.u()) + Math.abs(taken.v() - pixel.v()) == 1) {
                        return 6;
                    }
                }
                return 0;
            }
        };
    }

    private static WireRouter.Space indifferent() {
        return pixel -> fussy().canOccupy(pixel);
    }

    /**
     * <em>"I ran a second line past the first and they became one circuit."</em>
     *
     * <p>The same two endpoints, once with the router indifferent and once with it charged for
     * touching. The indifferent one hugs the existing run because that is the shortest way; the
     * charged one leaves a gap.
     */
    @Test
    void aRouteKeepsItsDistanceFromAnExistingRunWhenItCan() {
        List<WirePixel> careless = WireRouter.route(at(7, 2), at(7, 12), indifferent(),
                WireRouter.Mode.PATHFIND).orElseThrow();
        assertTrue(brushes(careless), "the test's own layout does not tempt the router at all");

        List<WirePixel> careful = WireRouter.route(at(7, 2), at(7, 12), fussy(),
                WireRouter.Mode.PATHFIND).orElseThrow();
        assertFalse(brushes(careful),
                "the router ran flush along an existing same-colour run and silently joined it");
    }

    /**
     * And it still gets there when there is no gap to be had.
     *
     * <p>A penalty that turned into a refusal would make a one-lane corridor unwireable, which is
     * a worse failure than the one being fixed: the player would have no route at all and nothing
     * to move out of the way.
     */
    @Test
    void aRouteWithNoRoomStillGetsThroughAndPaysForIt() {
        WireRouter.Space corridor = new WireRouter.Space() {
            @Override
            public boolean canOccupy(WirePixel pixel) {
                // One lane wide, right beside the existing run.
                return pixel.x() == 0 && pixel.y() == 0 && pixel.z() == 0
                        && pixel.face() == Face.DOWN && pixel.u() == 7;
            }

            @Override
            public int penalty(WirePixel pixel) {
                return 6;
            }
        };
        assertTrue(WireRouter.route(at(7, 2), at(7, 12), corridor, WireRouter.Mode.PATHFIND)
                .isPresent(), "a corridor with room for one lane became unwireable");
    }

    private static boolean brushes(List<WirePixel> route) {
        for (WirePixel pixel : route) {
            for (WirePixel taken : EXISTING) {
                if (Math.abs(taken.u() - pixel.u()) + Math.abs(taken.v() - pixel.v()) == 1) {
                    return true;
                }
            }
        }
        return false;
    }
}
