package play.xponer.astronima.sim.room;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomScannerTest {
    /** A world that is sealed rock everywhere except explicitly placed cells. */
    private static final class RockWorld implements BlockAccess {
        final Map<CellPos, BlockKind> cells = new HashMap<>();

        void carve(int x, int y, int z) {
            cells.put(new CellPos(x, y, z), BlockKind.OPEN);
        }

        void set(int x, int y, int z, BlockKind kind) {
            cells.put(new CellPos(x, y, z), kind);
        }

        @Override
        public BlockKind kindAt(CellPos pos) {
            return cells.getOrDefault(pos, BlockKind.SEALED);
        }
    }

    private static RockWorld carvedBox() {
        RockWorld world = new RockWorld();
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    world.carve(x, y, z);
                }
            }
        }
        return world;
    }

    @Test
    void sealedBoxIsOneSealedRoom() {
        ScanResult result = RoomScanner.scan(carvedBox(), new CellPos(1, 1, 1), 4096);
        assertTrue(result.sealed());
        assertEquals(27, result.volumeBlocks());
        assertTrue(result.leaks().isEmpty());
    }

    @Test
    void leakyDoorIsRecordedButStillBoundsTheRoom() {
        RockWorld world = carvedBox();
        world.set(3, 1, 1, BlockKind.LEAKY);
        ScanResult result = RoomScanner.scan(world, new CellPos(1, 1, 1), 4096);
        assertTrue(result.sealed());
        assertEquals(27, result.volumeBlocks());
        assertEquals(1, result.leaks().size());
    }

    @Test
    void holeToTheOutsideMakesRoomUnsealed() {
        RockWorld world = carvedBox();
        world.set(3, 1, 1, BlockKind.UNBOUNDED);
        ScanResult result = RoomScanner.scan(world, new CellPos(1, 1, 1), 4096);
        assertFalse(result.sealed());
        assertFalse(result.overCap());
        assertEquals(27, result.volumeBlocks());
    }

    @Test
    void corridorConnectsIntoOneRoom() {
        RockWorld world = carvedBox();
        // A 1-wide tunnel from the box to a second carved pocket.
        world.carve(3, 1, 1);
        world.carve(4, 1, 1);
        world.carve(5, 1, 1);
        ScanResult result = RoomScanner.scan(world, new CellPos(1, 1, 1), 4096);
        assertTrue(result.sealed());
        assertEquals(30, result.volumeBlocks());
    }

    /**
     * Regression: an enclosed volume that is merely too big to pressurize must not
     * be confused with one open to vacuum — the first holds breached pocket gas,
     * the second vents it. Only {@code openToSpace} may trigger venting.
     */
    @Test
    void overCapEnclosureIsNotOpenToSpace() {
        RockWorld world = new RockWorld();
        for (int x = 0; x < 20; x++) {
            for (int y = 0; y < 20; y++) {
                for (int z = 0; z < 20; z++) {
                    world.carve(x, y, z);
                }
            }
        }
        ScanResult enclosed = RoomScanner.scan(world, new CellPos(10, 10, 10), 64);
        assertTrue(enclosed.overCap());
        assertFalse(enclosed.openToSpace(), "rock-bounded maze has no path to vacuum");
        assertFalse(enclosed.sealed(), "still not pressurizable");

        // Punch a breach the capped fill can actually reach: it must read as venting.
        world.set(11, 10, 10, BlockKind.UNBOUNDED);
        ScanResult breached = RoomScanner.scan(world, new CellPos(10, 10, 10), 64);
        assertTrue(breached.openToSpace(), "a path to vacuum must be reported");
        assertFalse(breached.sealed());
    }

    @Test
    void hugeSpaceHitsCapAndReadsUnsealable() {
        RockWorld world = new RockWorld();
        for (int x = 0; x < 20; x++) {
            for (int y = 0; y < 20; y++) {
                for (int z = 0; z < 20; z++) {
                    world.carve(x, y, z);
                }
            }
        }
        ScanResult result = RoomScanner.scan(world, new CellPos(10, 10, 10), 64);
        assertFalse(result.sealed());
        assertTrue(result.overCap());
        assertEquals(64, result.volumeBlocks());
    }

    @Test
    void seedInsideRockIsNoRoom() {
        ScanResult result = RoomScanner.scan(carvedBox(), new CellPos(9, 9, 9), 4096);
        assertEquals(0, result.volumeBlocks());
        assertFalse(result.sealed());
    }
}
