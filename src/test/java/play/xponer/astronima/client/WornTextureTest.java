package play.xponer.astronima.client;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the failure mode the player actually sees: a missing texture renders as a
 * black-and-magenta square, silently, with nothing in the log to explain it.
 *
 * <p>Nothing else catches this. The renderer compiles and registers happily with a
 * texture path that does not exist, the game starts, and the first sign of trouble is
 * a checkerboard on someone's back. Checking the files are actually there is a
 * one-line test that removes a whole category of "why is it purple".
 */
class WornTextureTest {
    private static final Path ASSETS = Path.of("src", "main", "resources", "assets", "astronima");

    /** Paths referenced by ModCurioRenderers and EvaSuitRenderer. */
    private static final List<String> WORN_TEXTURES = List.of(
            "eva_suit", "eva_suit_damaged",
            "oxygen_tank", "oxygen_tank_empty",
            "lioh_cartridge");

    /**
     * Slots declared in ModCuriosProvider. These must live under {@code textures/slot/}
     * specifically: that is the directory Curios' GUI atlas source stitches, and an
     * icon anywhere else is not a sprite and draws nothing without complaint.
     */
    private static final List<String> SLOT_ICONS = List.of(
            "suit", "tank", "cartridge", "implant");

    @Test
    void everyWornPieceHasItsTexture() {
        for (String name : WORN_TEXTURES) {
            Path texture = ASSETS.resolve("textures/entity/" + name + ".png");
            assertTrue(Files.isRegularFile(texture),
                    "missing worn texture " + texture + " — this renders as a magenta square");
        }
    }

    @Test
    void everySlotHasItsIcon() {
        for (String name : SLOT_ICONS) {
            Path icon = ASSETS.resolve("textures/slot/" + name + ".png");
            assertTrue(Files.isRegularFile(icon),
                    "missing slot icon " + icon + " — an icon outside textures/slot/ is not stitched into the GUI atlas and draws nothing");
        }
    }

    /** A zero-byte or truncated PNG fails the same way a missing one does. */
    @Test
    void theTexturesAreRealPngs() throws Exception {
        for (String name : WORN_TEXTURES) {
            byte[] header = new byte[8];
            try (var in = Files.newInputStream(ASSETS.resolve("textures/entity/" + name + ".png"))) {
                assertTrue(in.read(header) == 8, name + " is truncated");
            }
            assertTrue(header[0] == (byte) 0x89 && header[1] == 'P'
                            && header[2] == 'N' && header[3] == 'G',
                    name + " is not a PNG");
        }
    }
}
