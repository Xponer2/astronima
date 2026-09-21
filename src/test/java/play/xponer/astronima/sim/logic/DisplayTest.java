package play.xponer.astronima.sim.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for VRAM bit mapping and address calculation used by the Display Screen.
 */
class DisplayTest {

    @Test
    void vramBitIndexingIsCorrect() {
        long vram = 0L;

        // Set pixel (2, 3) -> index 3 * 8 + 2 = 26
        int index = 3 * 8 + 2;
        vram |= (1L << index);

        assertTrue((vram & (1L << index)) != 0);
        assertEquals(1L << 26, vram);
    }

    @Test
    void directAddressingComputesCorrectIndex() {
        boolean x0 = true;  // 1
        boolean x1 = true;  // 2 -> X = 3
        boolean y0 = false; // 0
        boolean y1 = true;  // 2 -> Y = 2

        int x = (x1 ? 2 : 0) + (x0 ? 1 : 0);
        int y = (y1 ? 2 : 0) + (y0 ? 1 : 0);

        assertEquals(3, x);
        assertEquals(2, y);

        int index = y * 8 + x; // 2 * 8 + 3 = 19
        assertEquals(19, index);
    }

    @Test
    void scanlineAutoIncrementWrapsAt64() {
        int scanCursor = 63;
        scanCursor = (scanCursor + 1) % 64;
        assertEquals(0, scanCursor);
    }
}
