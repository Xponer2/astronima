package play.xponer.astronima.sim.astra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * design/astra-extraction-loop.md §1.2, verified as player scenarios (rule 11): two positions a
 * player would call "the same spot" must share depletion state, and stepping into the next cell
 * over must not.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>Two positions inside the same cell (including both ends of it) produce the same key.</li>
 *   <li>A position one cell over on each axis, positive and negative, produces a different key.</li>
 *   <li>Negative coordinates divide the same consistent direction as positive ones — a cell
 *       straddling zero is not narrower or wider than any other cell.</li>
 *   <li>A position far outside this mod's real 480-block-wide body still produces a valid,
 *       distinct key rather than colliding or overflowing.</li>
 * </ul>
 * <strong>Mutation proven to go red (rule 12's second half), reverted after the check:</strong>
 * replacing {@link Math#floorDiv} with plain integer division breaks the negative-coordinate
 * scenario, because {@code -1 / 32 == 0} while {@code Math.floorDiv(-1, 32) == -1} — the exact
 * off-by-one asteroid-body.md §8 already found in a different radial term. Planted by hand against
 * this file's own logic while writing it, run red, then reverted.
 */
class AstraGridTest {

    @Test
    void twoPositionsInsideTheSameCellShareAKey() {
        long a = AstraGrid.cellKey(0, 16, 0);
        long b = AstraGrid.cellKey(31, 16, 31);
        long c = AstraGrid.cellKey(1, 20, 5);

        assertEquals(a, b, "two corners of the same 32-block cell must share depletion state");
        assertEquals(a, c, "an interior point of the same cell must share depletion state too");
    }

    @Test
    void steppingIntoTheNextCellOnEachAxisChangesTheKey() {
        long origin = AstraGrid.cellKey(0, 16, 0);

        assertNotEquals(origin, AstraGrid.cellKey(32, 16, 0),
                "crossing the cell boundary on X must not read as the same site");
        assertNotEquals(origin, AstraGrid.cellKey(0, 48, 0),
                "crossing the cell boundary on Y must not read as the same site");
        assertNotEquals(origin, AstraGrid.cellKey(0, 16, 32),
                "crossing the cell boundary on Z must not read as the same site");
    }

    @Test
    void negativeCoordinatesDivideInTheSameConsistentDirectionAsPositiveOnes() {
        // The cell just below zero is [-32, -1], the same width as [0, 31] above it - both
        // endpoints of the negative cell must key identically to each other and differently
        // from the positive cell on the other side of the boundary.
        long negativeCellLow = AstraGrid.cellKey(-32, 16, 0);
        long negativeCellHigh = AstraGrid.cellKey(-1, 16, 0);
        long positiveCell = AstraGrid.cellKey(0, 16, 0);

        assertEquals(negativeCellLow, negativeCellHigh,
                "the whole [-32, -1] cell must share one key, the same as any other cell's width");
        assertNotEquals(negativeCellLow, positiveCell,
                "the cell straddling zero from below must not collide with the one starting at zero");
    }

    @Test
    void cellCoordinateItselfMatchesFloorDivExactly() {
        assertEquals(-1, AstraGrid.cellCoordinate(-1),
                "-1 must floor-divide to cell -1, not cell 0 - this is the exact bug plain "
                        + "integer division would introduce");
        assertEquals(-1, AstraGrid.cellCoordinate(-32));
        assertEquals(-2, AstraGrid.cellCoordinate(-33));
        assertEquals(0, AstraGrid.cellCoordinate(0));
        assertEquals(0, AstraGrid.cellCoordinate(31));
        assertEquals(1, AstraGrid.cellCoordinate(32));
    }

    @Test
    void aPositionFarOutsideTheRealBodyStillProducesAValidDistinctKey() {
        // This mod's body is 480 blocks across (asteroid-body.md), but the grid itself must not
        // assume that - a stray or future position well beyond it must still key cleanly.
        long farKey = AstraGrid.cellKey(1_000_000, 16, -1_000_000);
        long originKey = AstraGrid.cellKey(0, 16, 0);

        assertNotEquals(farKey, originKey, "a position far outside the body must not collide "
                + "with the origin cell");
    }
}
