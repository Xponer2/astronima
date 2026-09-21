package play.xponer.astronima.sim.wire;

import org.junit.jupiter.api.Test;

import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The step over a crossing.
 *
 * <p>Two properties, and both were bugs before they were tests. <strong>A trace with nothing to
 * cross lies flat</strong> — a trace that floats where it has no reason to looked worst exactly
 * where it mattered, hanging off the lip of a corner instead of following it down. And
 * <strong>the lift is a single pixel at the pixel that needs it</strong>: an approach ramp read as
 * a staircase at this scale, which is not what a conductor bent over another one looks like.
 */
class TraceElevationTest {

    private static final IntBinaryOperator NOTHING_TO_CROSS = (u, v) -> 0;

    private static IntBinaryOperator crossingAt(int atU, int atV) {
        return (u, v) -> u == atU && v == atV ? 1 : 0;
    }

    @Test
    void aTraceWithNothingToCrossLiesFlat() {
        for (int v = 0; v < FaceBasis.GRID; v++) {
            for (int u = 0; u < FaceBasis.GRID; u++) {
                assertEquals(0, TraceElevation.heightAt(u, v, NOTHING_TO_CROSS),
                        "nothing to climb over at " + u + "," + v + ", so it must sit down");
            }
        }
    }

    @Test
    void itLiftsExactlyOnePixelOverACrossing() {
        assertEquals(1, TraceElevation.heightAt(8, 8, crossingAt(8, 8)));
        assertEquals(TraceElevation.HOP_PIXELS, TraceElevation.heightAt(8, 8, crossingAt(8, 8)));
    }

    /** And its neighbours stay down: the lift is at the crossing, not around it. */
    @Test
    void thereIsNoRamp() {
        IntBinaryOperator crossing = crossingAt(8, 8);
        assertEquals(0, TraceElevation.heightAt(7, 8, crossing));
        assertEquals(0, TraceElevation.heightAt(9, 8, crossing));
        assertEquals(0, TraceElevation.heightAt(8, 7, crossing));
        assertEquals(0, TraceElevation.heightAt(8, 9, crossing));
    }

    /**
     * A trace crossing at an angle meets several pixels of the other, and lifts over each of
     * them — so a diagonal crossing steps over its whole contact rather than only its middle.
     */
    @Test
    void aDiagonalCrossingLiftsOverEveryPixelItTouches() {
        IntBinaryOperator diagonal = (u, v) -> u == v ? 1 : 0;
        for (int i = 0; i < FaceBasis.GRID; i++) {
            assertEquals(1, TraceElevation.heightAt(i, i, diagonal), "not lifted at " + i);
            if (i + 1 < FaceBasis.GRID) {
                assertEquals(0, TraceElevation.heightAt(i, i + 1, diagonal),
                        "lifted where there was nothing to cross");
            }
        }
    }

    @Test
    void crossingTwoTracesLiftsOverBoth() {
        assertEquals(2, TraceElevation.heightAt(8, 8, (u, v) -> u == 8 && v == 8 ? 2 : 0));
    }

    @Test
    void heightIsNeverNegative() {
        assertEquals(0, TraceElevation.heightAt(0, 0, (u, v) -> -5));
    }

    @Test
    void crossingsAtTheEdgeAreHandled() {
        assertEquals(1, TraceElevation.heightAt(0, 0, crossingAt(0, 0)));
        assertEquals(1, TraceElevation.heightAt(15, 15, crossingAt(15, 15)));
    }

    /** Asking about a pixel off the face is a caller's slip, not a reason to lift something. */
    @Test
    void pixelsOffTheFaceReadAsFlat() {
        assertEquals(0, TraceElevation.heightAt(-1, 0, (u, v) -> 5));
        assertEquals(0, TraceElevation.heightAt(0, FaceBasis.GRID, (u, v) -> 5));
    }

    @Test
    void blocksAndPixelsAgree() {
        assertEquals(1 / 16.0, TraceElevation.blocksAt(8, 8, crossingAt(8, 8)), 1e-9);
        assertTrue(TraceElevation.blocksAt(8, 8, NOTHING_TO_CROSS) == 0.0);
    }
}
