package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Turning a part on a wall, checked completely rather than by sampling.
 *
 * <p>Rotation is the sort of thing that is obviously right until a gate on a ceiling has its
 * inputs on the wrong side, and by then the only way to find out is to place one and look. The
 * space here is four turns by a handful of shapes, which is small enough to walk in full — the
 * same argument {@code PixelGeometryTest} makes for the connection cases next door.
 */
class PartFootprintTest {

    /** The shapes that actually exist, plus a deliberately lopsided one. */
    private static final List<int[]> SHAPES =
            List.of(new int[] {5, 5}, new int[] {3, 3}, new int[] {8, 8}, new int[] {5, 3});

    /**
     * <strong>A turn moves the part, it does not stretch or fold it.</strong>
     *
     * <p>Every pixel of the part lands somewhere inside the turned rectangle, and every pixel of
     * that rectangle is landed on exactly once. A mapping that doubled up would put two pads in
     * one place — which is a short circuit that nothing else in the build could see.
     */
    @Test
    void everyTurnIsAnExactRearrangement() {
        for (int[] shape : SHAPES) {
            for (int rotation = 0; rotation < PartFootprint.ROTATIONS; rotation++) {
                int spanU = PartFootprint.spanU(shape[0], shape[1], rotation);
                int spanV = PartFootprint.spanV(shape[0], shape[1], rotation);
                assertEquals(shape[0] * shape[1], spanU * spanV,
                        "turning changed how many pixels the part covers");

                Set<Integer> landed = new HashSet<>();
                for (int lu = 0; lu < shape[0]; lu++) {
                    for (int lv = 0; lv < shape[1]; lv++) {
                        int u = PartFootprint.offsetU(shape[0], shape[1], rotation, lu, lv);
                        int v = PartFootprint.offsetV(shape[0], shape[1], rotation, lu, lv);
                        assertTrue(u >= 0 && u < spanU && v >= 0 && v < spanV,
                                "a pixel left the part's own footprint at rotation " + rotation);
                        assertTrue(landed.add(u * 100 + v),
                                "two pixels landed on one at rotation " + rotation
                                        + " - a pad could be stacked on another pad");
                    }
                }
                assertEquals(shape[0] * shape[1], landed.size());
            }
        }
    }

    /** Four quarter-turns come back to where they started, or the wrench walks a part away. */
    @Test
    void fourTurnsAreNoTurnAtAll() {
        for (int[] shape : SHAPES) {
            for (int lu = 0; lu < shape[0]; lu++) {
                for (int lv = 0; lv < shape[1]; lv++) {
                    assertEquals(lu, PartFootprint.offsetU(shape[0], shape[1], 4, lu, lv));
                    assertEquals(lv, PartFootprint.offsetV(shape[0], shape[1], 4, lu, lv));
                }
            }
        }
    }

    /** A lopsided part swaps its extents on the odd turns, which is what makes fitting matter. */
    @Test
    void aTallPartBecomesAWideOneWhenItIsTurned() {
        assertEquals(5, PartFootprint.spanU(5, 3, 0));
        assertEquals(3, PartFootprint.spanV(5, 3, 0));
        assertEquals(3, PartFootprint.spanU(5, 3, 1));
        assertEquals(5, PartFootprint.spanV(5, 3, 1));
    }

    /**
     * <em>"I turned the gate at the edge of the face and it half vanished."</em>
     *
     * <p>It must not: a part is rigid and does not wrap round a corner, so the honest answer is
     * that the turn does not happen. That refusal is only possible because fitting is asked
     * <em>after</em> the turn rather than before it.
     */
    @Test
    void aPartMustStillBeOnTheFaceAfterItIsTurned() {
        assertTrue(PartFootprint.fits(0, 13, 5, 3, 0), "a wide part along the bottom edge fits");
        assertFalse(PartFootprint.fits(0, 13, 5, 3, 1),
                "turned upright it runs off the face, and that has to be refused");
        assertFalse(PartFootprint.fits(-1, 0, 3, 3, 0));
        assertTrue(PartFootprint.fits(11, 11, 5, 5, 0), "flush into the far corner still fits");
        assertFalse(PartFootprint.fits(12, 11, 5, 5, 0));
    }

    /**
     * Aiming is not pixel-precise anywhere else in this game and must not be here.
     *
     * <p>{@code WireAim} exists because one pixel at three metres is a fifth of a degree. A part
     * aimed near an edge is somebody putting it near that edge, so the corner is clamped rather
     * than the placement refused.
     */
    @Test
    void aimingNearAnEdgePlacesThePartAgainstIt() {
        assertEquals(0, PartFootprint.corner(0, 5));
        assertEquals(0, PartFootprint.corner(1, 5));
        assertEquals(6, PartFootprint.corner(8, 5), "centred on the pixel aimed at");
        assertEquals(11, PartFootprint.corner(15, 5), "clamped onto the face, not off it");
    }

    /**
     * <em>"I placed it looking east and its output points east."</em>
     *
     * <p>The rule the gate blocks used, kept: the output goes where the player was looking,
     * because that is the direction they are about to run the wire. On a floor
     * ({@code DOWN}) the axes are east and south, so looking each way in turn must give each
     * turn in turn — and looking back the other way must give the opposite one, which is the
     * half a sign error would break silently.
     */
    @Test
    void aPartIsPlacedPointingTheWayThePlayerIsLooking() {
        assertEquals(0, PartFootprint.rotationFor(Face.DOWN, 1, -0.4, 0), "looking east");
        assertEquals(1, PartFootprint.rotationFor(Face.DOWN, 0, -0.4, 1), "looking south");
        assertEquals(2, PartFootprint.rotationFor(Face.DOWN, -1, -0.4, 0), "looking west");
        assertEquals(3, PartFootprint.rotationFor(Face.DOWN, 0, -0.4, -1), "looking north");
    }

    /**
     * And the answer is a real direction on the face, not a number.
     *
     * <p>Whatever turn is chosen, the part's output really does end up on the side the player was
     * looking toward — asserted by walking the footprint rather than by trusting the index, which
     * is the only version of this test that would survive the mapping being changed.
     */
    @Test
    void theChosenTurnActuallyPutsTheOutputThatWay() {
        int rotation = PartFootprint.rotationFor(Face.DOWN, 0, -0.4, 1); // south
        // The output pad of a gate is at local (4, 2) of a 5×5.
        int u = PartFootprint.offsetU(5, 5, rotation, 4, 2);
        int v = PartFootprint.offsetV(5, 5, rotation, 4, 2);
        int centreU = PartFootprint.offsetU(5, 5, rotation, 2, 2);
        int centreV = PartFootprint.offsetV(5, 5, rotation, 2, 2);
        assertEquals(centreU, u, "the output moved sideways instead of south");
        assertTrue(v > centreV, "on a floor, v runs south - the output should be further along it");
    }
}
