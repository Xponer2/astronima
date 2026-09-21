package play.xponer.astronima.wire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code design/display.md} §5's own row: "what is on the screen must be what is in {@code
 * memory}, at every one of the sixty-four positions." {@link MemoryLogic#pixelAt} is the only
 * function that decides that, and it is checked here per-pixel rather than by a spot check, for
 * exactly the reason the design doc gives — a spot check passes on a transposed layout as easily
 * as on a correct one.
 */
class MemoryLogicTest {

    @Test
    void everyPixelOfAFullyLitScreenIsLit() {
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                assertTrue(MemoryLogic.pixelAt(-1L, x, y), "(" + x + "," + y + ") should be lit");
            }
        }
    }

    @Test
    void everyPixelOfADarkScreenIsDark() {
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                assertFalse(MemoryLogic.pixelAt(0L, x, y), "(" + x + "," + y + ") should be dark");
            }
        }
    }

    /**
     * Exactly one pixel lit per bit, at exactly the position {@code y*8+x} predicts and nowhere
     * else — the test that would catch a transposed layout (x and y swapped) immediately, since a
     * transposed reader would find the bit at a different (x,y) than this one asserts.
     */
    @Test
    void eachBitLightsExactlyOnePixelAndNoOther() {
        for (int bit = 0; bit < 64; bit++) {
            long memory = 1L << bit;
            int expectedX = bit % 8;
            int expectedY = bit / 8;
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    boolean shouldBeLit = x == expectedX && y == expectedY;
                    assertTrue(MemoryLogic.pixelAt(memory, x, y) == shouldBeLit,
                            "bit " + bit + " lit (" + x + "," + y + ") unexpectedly "
                                    + (shouldBeLit ? "dark" : "lit"));
                }
            }
        }
    }

    /**
     * design/display.md §2.3: an address is a half-row — cell {@code 2y} the left four pixels of
     * row {@code y}, cell {@code 2y+1} the right four. Checked directly, because it is the mental
     * model the JEI page teaches and a silent off-by-one here would make every worked example
     * wrong.
     */
    @Test
    void cellTwoYIsTheLeftHalfOfRowYAndTheNextCellIsTheRightHalf() {
        int y = 3;
        int leftCell = 2 * y;
        int rightCell = 2 * y + 1;
        long memory = (0b1010L << (leftCell * 4)) | (0b0101L << (rightCell * 4));

        assertFalse(MemoryLogic.pixelAt(memory, 0, y), "left-half bit 0 should be low (0b1010)");
        assertTrue(MemoryLogic.pixelAt(memory, 1, y), "left-half bit 1 should be high (0b1010)");
        assertFalse(MemoryLogic.pixelAt(memory, 2, y), "left-half bit 2 should be low (0b1010)");
        assertTrue(MemoryLogic.pixelAt(memory, 3, y), "left-half bit 3 should be high (0b1010)");

        assertTrue(MemoryLogic.pixelAt(memory, 4, y), "right-half bit 0 should be high (0b0101)");
        assertFalse(MemoryLogic.pixelAt(memory, 5, y), "right-half bit 1 should be low (0b0101)");
        assertTrue(MemoryLogic.pixelAt(memory, 6, y), "right-half bit 2 should be high (0b0101)");
        assertFalse(MemoryLogic.pixelAt(memory, 7, y), "right-half bit 3 should be low (0b0101)");
    }

    @Test
    void offGridCoordinatesAreDarkRatherThanThrowing() {
        long allLit = -1L;
        assertFalse(MemoryLogic.pixelAt(allLit, -1, 0));
        assertFalse(MemoryLogic.pixelAt(allLit, 8, 0));
        assertFalse(MemoryLogic.pixelAt(allLit, 0, -1));
        assertFalse(MemoryLogic.pixelAt(allLit, 0, 8));
    }
}
