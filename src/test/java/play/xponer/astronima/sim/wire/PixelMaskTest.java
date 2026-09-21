package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The face mask, walked over every pixel it can hold.
 *
 * <p>Worth being exhaustive about for a dull reason: an off-by-one in the packing would put a
 * trace on the wrong row, and a trace on the wrong row still connects to something, still draws
 * and still conducts. It would simply be somewhere else than where the player put it.
 */
class PixelMaskTest {

    @Test
    void everyPixelCanBeSetAndReadBackIndependently() {
        for (int v = 0; v < FaceBasis.GRID; v++) {
            for (int u = 0; u < FaceBasis.GRID; u++) {
                PixelMask mask = PixelMask.empty().with(u, v);
                assertTrue(mask.has(u, v), "lost the pixel at " + u + "," + v);
                assertEquals(1, mask.count(), "setting one pixel set more than one");
            }
        }
    }

    /** The packing must not alias: no two pixels may share a bit. */
    @Test
    void noTwoPixelsShareABit() {
        for (int v = 0; v < FaceBasis.GRID; v++) {
            for (int u = 0; u < FaceBasis.GRID; u++) {
                PixelMask mask = PixelMask.empty().with(u, v);
                for (int otherV = 0; otherV < FaceBasis.GRID; otherV++) {
                    for (int otherU = 0; otherU < FaceBasis.GRID; otherU++) {
                        boolean same = otherU == u && otherV == v;
                        assertEquals(same, mask.has(otherU, otherV),
                                "setting " + u + "," + v + " also read at "
                                        + otherU + "," + otherV);
                    }
                }
            }
        }
    }

    @Test
    void aFullFaceHoldsEveryPixel() {
        PixelMask mask = PixelMask.empty();
        for (int v = 0; v < FaceBasis.GRID; v++) {
            for (int u = 0; u < FaceBasis.GRID; u++) {
                mask = mask.with(u, v);
            }
        }
        assertEquals(FaceBasis.GRID * FaceBasis.GRID, mask.count());
        assertEquals(256, mask.occupied().size());
    }

    @Test
    void removingLeavesEverythingElseAlone() {
        PixelMask mask = PixelMask.empty().with(3, 4).with(5, 6).without(3, 4);
        assertFalse(mask.has(3, 4));
        assertTrue(mask.has(5, 6));
        assertEquals(1, mask.count());
    }

    @Test
    void anEmptyMaskKnowsItIsEmpty() {
        assertTrue(PixelMask.empty().isEmpty());
        assertFalse(PixelMask.empty().with(0, 0).isEmpty());
        assertTrue(PixelMask.empty().with(0, 0).without(0, 0).isEmpty());
    }

    /** Editing returns a new mask; the old one must be untouched. */
    @Test
    void masksAreImmutable() {
        PixelMask original = PixelMask.empty().with(1, 1);
        PixelMask changed = original.with(2, 2);
        assertFalse(original.has(2, 2), "the original was mutated");
        assertTrue(changed.has(1, 1));
    }

    @Test
    void wordsRoundTrip() {
        PixelMask mask = PixelMask.empty().with(0, 0).with(15, 15).with(7, 8);
        PixelMask restored = PixelMask.of(mask.words());
        assertEquals(mask, restored);
        assertTrue(restored.has(0, 0));
        assertTrue(restored.has(15, 15));
        assertTrue(restored.has(7, 8));
    }

    @Test
    void wordsAreACopyNotAWindow() {
        PixelMask mask = PixelMask.empty().with(1, 1);
        long[] words = mask.words();
        words[0] = -1L;
        assertEquals(1, mask.count(), "handing out the live array would let callers corrupt it");
    }

    @Test
    void occupiedComesBackInAStableOrder() {
        PixelMask mask = PixelMask.empty().with(15, 15).with(0, 0).with(7, 3);
        assertEquals(List.of(0, 3 * FaceBasis.GRID + 7, 255), mask.occupied(),
                "ascending, so a run is drawn and walked the same way every time");
    }

    @Test
    void packedCoordinatesRoundTrip() {
        for (int v = 0; v < FaceBasis.GRID; v++) {
            for (int u = 0; u < FaceBasis.GRID; u++) {
                int packed = PixelMask.empty().with(u, v).occupied().get(0);
                assertEquals(u, PixelMask.uOf(packed));
                assertEquals(v, PixelMask.vOf(packed));
            }
        }
    }

    @Test
    void pixelsOffTheFaceAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> PixelMask.empty().with(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> PixelMask.empty().with(0, 16));
        assertThrows(IllegalArgumentException.class, () -> PixelMask.empty().has(16, 0));
    }

    @Test
    void aMaskOfTheWrongSizeIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> PixelMask.of(new long[3]));
        assertThrows(IllegalArgumentException.class, () -> PixelMask.of(new long[5]));
    }

    @Test
    void equalityIsByContentSoStorageCanDeduplicate() {
        assertEquals(PixelMask.empty().with(4, 4), PixelMask.empty().with(4, 4));
        assertEquals(PixelMask.empty().with(4, 4).hashCode(),
                PixelMask.empty().with(4, 4).hashCode());
        assertNotEquals(PixelMask.empty().with(4, 4), PixelMask.empty().with(4, 5));
    }
}
