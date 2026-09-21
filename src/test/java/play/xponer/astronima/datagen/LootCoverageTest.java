package play.xponer.astronima.datagen;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every block this mod registers gives back something (or nothing, on purpose and said so) when
 * broken — checked as source text, without running real datagen or Minecraft.
 *
 * <p><strong>This gap shipped for real, thirteen blocks deep.</strong> Found while wiring the
 * RTG's own loot entry (design/radiation.md): three v0.65 (Cryogenics) blocks
 * ({@code cryo_tank}, {@code cryo_cooler}, {@code freeze_dryer}) and ten older ones — the entire
 * plumbing tier ({@code gas_pipe}, {@code gas_port}, {@code gas_pump}, {@code gas_tank},
 * {@code gas_valve}), the airlock controller, the display screen, both painted hull plate
 * variants, and three medical-tier machines ({@code decon_station}, {@code incubator},
 * {@code microscope}, {@code synthesiser}) — had no {@code ModBlockLoot} entry of any kind.
 * Breaking any of them in survival dropped nothing at all, silently: `compileJava`,
 * `compileTestJava`, `test` and even `runData` all stayed green, because nothing before this
 * test ever cross-checked the two registries against each other.
 *
 * <p>Mirrors {@code RecipeProviderCoverageTest}'s own shape exactly (scrape both source files as
 * text, rule 1's usual reason: a real registry needs a bootstrapped Minecraft this plain unit
 * test does not have).
 */
class LootCoverageTest {

    private static final Path BLOCKS = Path.of(
            "src/main/java/play/xponer/astronima/registry/ModBlocks.java");
    private static final Path LOOT = Path.of(
            "src/main/java/play/xponer/astronima/datagen/ModBlockLoot.java");

    /**
     * Blocks with no loot table entry, and the real reason each one is exempt rather than
     * missing. Kept as a written record rather than inferred, the same discipline
     * {@code NoDeadEndsTest.TERMINAL} already keeps for items.
     */
    private static final Set<String> INTENTIONALLY_BARE = Set.of(
            // GasPocketCoreBlock's own registration in ModBlocks.java declares .noLootTable() —
            // vanilla's real "this block has no loot table at all" mechanism (Block#getLootTable()
            // returns Optional.empty()), distinct from ModBlockLoot's own noDrop() ("has an empty
            // one"). Calling add(...)/dropSelf(...) for it throws "does not have loot table"
            // rather than generating anything: it is an invisible worldgen marker, consumed
            // automatically the first time the room system materializes its cavity.
            "GAS_POCKET_CORE");

    @Test
    void everyRegisteredBlockHasALootTableEntryOrIsDeclaredExempt() throws IOException {
        String blocksSrc = Files.readString(BLOCKS);
        String lootSrc = Files.readString(LOOT);

        Set<String> registered = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile(
                "DeferredBlock<[^>]+>\\s+([A-Z][A-Z0-9_]*)\\s*=").matcher(blocksSrc);
        while (matcher.find()) {
            registered.add(matcher.group(1));
        }
        assertTrue(registered.size() > 40,
                "did not find the block registrations - has ModBlocks been restructured?");

        List<String> missing = new ArrayList<>();
        for (String block : registered) {
            if (INTENTIONALLY_BARE.contains(block)) {
                continue;
            }
            if (!lootSrc.contains("ModBlocks." + block)) {
                missing.add(block);
            }
        }
        assertTrue(missing.isEmpty(),
                "registered with no ModBlockLoot entry of any kind - breaking one of these drops"
                        + " nothing at all, silently: " + missing);
    }

    /** And the exemption list must not accumulate a name that no longer exists, or is no longer
     *  actually exempt (its own reason having quietly stopped being true). */
    @Test
    void theExemptionListHasNoStaleEntries() throws IOException {
        String blocksSrc = Files.readString(BLOCKS);
        List<String> ghosts = INTENTIONALLY_BARE.stream()
                .filter(name -> !blocksSrc.contains(" " + name + " ="))
                .toList();
        assertTrue(ghosts.isEmpty(), "no longer registered: " + ghosts);

        List<String> noLongerNoLootTable = INTENTIONALLY_BARE.stream()
                .filter(name -> !declaresNoLootTable(blocksSrc, name))
                .toList();
        assertTrue(noLongerNoLootTable.isEmpty(),
                "declared exempt, but no longer marked .noLootTable() in ModBlocks.java - it can"
                        + " (and should) get a real ModBlockLoot entry now: " + noLongerNoLootTable);
    }

    /** True if {@code name}'s own registration statement contains {@code .noLootTable()} before
     *  the statement's closing {@code ;} — a narrow, deliberately literal check matching the one
     *  real reason this test's exemption set exists for at all. */
    private static boolean declaresNoLootTable(String blocksSrc, String name) {
        int at = blocksSrc.indexOf(" " + name + " =");
        if (at < 0) {
            return false;
        }
        int end = blocksSrc.indexOf(';', at);
        if (end < 0) {
            return false;
        }
        return blocksSrc.substring(at, end).contains(".noLootTable()");
    }
}
