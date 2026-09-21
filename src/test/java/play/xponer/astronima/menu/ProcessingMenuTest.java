package play.xponer.astronima.menu;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * A machine's GUI has exactly as many item slots as its own block entity's container.
 *
 * <h2>The winnower shipped one product slot short</h2>
 * {@code WinnowingTableBlockEntity} has always had three real slots — input, heavies, lights,
 * {@code super(..., 3)} — because it splits its feed into two products, exactly like the
 * magnetic separator. {@code ProcessingMenu.threeSlots} never named it, so its constructor
 * only ever added two GUI slots (feed, heavies) and {@code ProcessingMenu.slotCount} agreed
 * with that mistake. The table kept computing a real "lights" output every batch and pushing
 * it into its own container slot 2 — a slot the GUI never wired up, so the player could never
 * see or empty it. Once it filled, {@code hasRoomForProduct} started refusing new batches, and
 * the machine reported blocked with an apparently empty output slot in front of the player,
 * because the slot that was actually full was never drawn at all.
 *
 * <p>Two call sites already had to agree with each other ({@code ProcessingMenu}'s own
 * constructor and {@code quickMoveStack} — rule 20); this is the third: whatever those two
 * agree on has to also match the block entity's own declared container size, or the GUI is
 * either short a slot (this bug) or offering one the container doesn't have (an index-out-
 * of-bounds crash the moment a player interacts with it).
 *
 * <p>This scrapes source text, not {@code ProcessingMenu} directly — {@code ProcessingMenu}
 * extends {@code AbstractContainerMenu}, so it cannot be loaded at all under the plain
 * unit-test runner (see {@code ControlWiringTest}, which does the same for the same reason).
 */
class ProcessingMenuTest {

    private static final Path MENU = Path.of(
            "src/main/java/play/xponer/astronima/menu/ProcessingMenu.java");
    private static final Path ENTITIES = Path.of(
            "src/main/java/play/xponer/astronima/block/entity");

    /** Kind name to the block entity that backs it — same roster as {@code ControlWiringTest}. */
    private static final List<String[]> MACHINES = List.of(
            new String[] {"CRUSHER", "OreCrusherBlockEntity"},
            new String[] {"SEPARATOR", "MagneticSeparatorBlockEntity"},
            new String[] {"FORGE", "ColdForgeBlockEntity"},
            new String[] {"RETORT", "SolarRetortBlockEntity"},
            new String[] {"WINNOWER", "WinnowingTableBlockEntity"},
            new String[] {"REFINER", "CarbonylRefinerBlockEntity"},
            new String[] {"FLUIDBED", "FluidizedBedBlockEntity"},
            new String[] {"ELECTROLYSIS", "ElectrolysisCellBlockEntity"},
            new String[] {"SLS", "SlsPrinterBlockEntity"},
            new String[] {"CRACKING_TOWER", "CrackingTowerBlockEntity"},
            new String[] {"POLYMERIZER", "PolymerizerBlockEntity"},
            new String[] {"WATER_ELECTROLYZER", "WaterElectrolyzerBlockEntity"},
            new String[] {"SABATIER_REACTOR", "SabatierReactorBlockEntity"},
            new String[] {"BOSCH_REACTOR", "BoschReactorBlockEntity"},
            new String[] {"TROILITE_ROASTER", "TroiliteRoasterBlockEntity"},
            new String[] {"SULFURIC_ACID_PLANT", "SulfuricAcidPlantBlockEntity"},
            new String[] {"IRON_SMELTER", "IronSmelterBlockEntity"},
            new String[] {"DOWNS_CELL", "DownsCellBlockEntity"},
            new String[] {"ZONE_REFINER", "ZoneRefinerBlockEntity"},
            new String[] {"HF_DIGESTER", "HfDigesterBlockEntity"});

    @Test
    void everyMachinesGuiSlotCountMatchesItsRealContainerSize() throws IOException {
        String menu = Files.readString(MENU);
        boolean[] oneSlot = {false};
        boolean[] threeSlots = {false};

        List<String> wrong = new ArrayList<>();
        for (String[] machine : MACHINES) {
            int real = realContainerSize(machine[1]);
            int gui = guiSlotCount(menu, machine[0]);
            if (real != gui) {
                wrong.add(machine[0] + " (" + machine[1] + ") has a real container of " + real
                        + " slots, but ProcessingMenu computes " + gui + " GUI slots for it — "
                        + (gui < real
                                ? "the GUI would never expose " + (real - gui)
                                        + " of its own product slot(s)"
                                : "the GUI would offer a slot index the container doesn't have"));
            }
        }
        if (!wrong.isEmpty()) {
            fail(String.join("\n", wrong));
        }
    }

    /** Mutation check: this test would have caught the actual bug, not just its shape. */
    @Test
    void theWinnowerSpecificallyHasThreeGuiSlots() throws IOException {
        String menu = Files.readString(MENU);
        assertTrue(guiSlotCount(menu, "WINNOWER") == 3,
                "the winnowing table splits its feed into heavies and lights, exactly like the"
                        + " separator — it needs three GUI slots or the lights product is"
                        + " unreachable");
    }

    /** The block entity's own declared container size, from {@code super(..., N)}. */
    private static int realContainerSize(String blockEntity) throws IOException {
        String source = Files.readString(ENTITIES.resolve(blockEntity + ".java"));
        Matcher superCall = Pattern.compile(
                "super\\(ModBlockEntities\\.\\w+\\.get\\(\\), pos, state, (\\d+)\\)")
                .matcher(source);
        assertTrue(superCall.find(), blockEntity + " does not call its superclass constructor"
                + " the way every other machine here does — this test's own extraction needs"
                + " a look, not necessarily the machine");
        return Integer.parseInt(superCall.group(1));
    }

    /**
     * {@code ProcessingMenu.slotCount}'s own logic, replayed against scraped boolean bodies:
     * 1 if {@code oneSlot(kind)}, 4 if {@code twoFeedsTwoProducts(kind)}, 3 if
     * {@code threeSlots(kind)}, else 2.
     *
     * <p>{@code twoFeedsTwoProducts} was missing here until {@code HF_DIGESTER} became the first
     * entry in {@link #MACHINES} to actually need it — {@code IRON_SMELTER} (the only other
     * {@code twoFeedsTwoProducts} kind) had simply never been added to this test's own list,
     * which is exactly how a stale helper like this one hides: it was never wrong for any kind
     * this test happened to check.
     */
    private static int guiSlotCount(String menuSource, String kind) {
        if (bodyMatches(menuSource, "oneSlot", kind)) {
            return 1;
        }
        if (bodyMatches(menuSource, "twoFeedsTwoProducts", kind)) {
            return 4;
        }
        return bodyMatches(menuSource, "threeSlots", kind) ? 3 : 2;
    }

    private static boolean bodyMatches(String menuSource, String method, String kind) {
        Matcher declaration = Pattern.compile(
                "(?:private|public) static boolean " + method + "\\(Kind kind\\) \\{([^}]*)}")
                .matcher(menuSource);
        assertTrue(declaration.find(), method + " is gone or has changed shape in ProcessingMenu");
        return declaration.group(1).contains("Kind." + kind);
    }
}
