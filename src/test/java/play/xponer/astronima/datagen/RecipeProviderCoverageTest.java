package play.xponer.astronima.datagen;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.crafting.CraftingTree;
import play.xponer.astronima.sim.logic.PartType;
import play.xponer.astronima.sim.magic.SpectralLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every id {@code ModRecipeProvider} will actually need to resolve a real {@code ItemLike} for
 * is in its own {@code itemLookup()} map — checked structurally, without running real datagen.
 *
 * <p><strong>This gap shipped for real.</strong> Three machines in a row (the heavy water cell,
 * the titanium cell, the induction furnace) were added to {@code CraftingTree} with a working
 * {@code Shaped} recipe, full unit-test coverage, and every guard test in the suite green —
 * `compileJava`/`compileTestJava`/`test` never once caught that none of the three were in
 * {@code itemLookup()}, because nothing in the ordinary test run ever actually calls
 * {@code ModRecipeProvider.buildRecipes()}. The first time anyone ran {@code ./gradlew runData}
 * — reported live, while fixing an unrelated model bug — it crashed immediately with
 * {@code IllegalStateException: CraftingTree id has no item mapping: astronima:heavy_water_cell}.
 * {@code ModRecipeProvider}'s own class doc already says this ("fails datagen loudly"); the gap
 * was that nothing made it fail the *test suite* too, so "loudly" only fired the one time someone
 * happened to run the one gradle task the rest of this project's own testing discipline never
 * touches.
 */
class RecipeProviderCoverageTest {

    private static final Path PROVIDER = Path.of(
            "src/main/java/play/xponer/astronima/datagen/ModRecipeProvider.java");

    /** {@code ModRecipeProvider.HAND_WRITTEN} — {@code emitShaped} returns before ever calling
     *  {@code resolve()} for these, because their real recipe JSON is hand-written under
     *  {@code src/main/resources} (a custom {@code astronima:forged_tool} recipe type the
     *  vanilla builder cannot emit). Kept in sync with that set by name rather than scraped,
     *  since it is a fixed, rarely-changed list documented in {@code ModRecipeProvider} itself. */
    private static final Set<String> HAND_WRITTEN = Set.of(
            "astronima:meteoric_pickaxe", "astronima:meteoric_shovel", "astronima:meteoric_axe",
            "astronima:improvised_pickaxe");

    @Test
    void everyIdARealRecipeNeedsIsInItemLookup() throws IOException {
        Set<String> mapped = scrapeItemLookupKeys();
        List<String> missing = new ArrayList<>();

        for (CraftingTree.Source source : CraftingTree.sources()) {
            switch (source) {
                case CraftingTree.Shaped shaped -> {
                    if (HAND_WRITTEN.contains(shaped.result())) {
                        continue;
                    }
                    check(mapped, missing, shaped.result());
                    shaped.keys().values().forEach(id -> check(mapped, missing, id));
                }
                case CraftingTree.Shapeless shapeless -> {
                    check(mapped, missing, shapeless.result());
                    shapeless.inputs().keySet().forEach(id -> check(mapped, missing, id));
                }
                case CraftingTree.Cooking cooking -> {
                    check(mapped, missing, cooking.result());
                    check(mapped, missing, cooking.input());
                }
                // Neither is emitted as recipe JSON at all - WorldSource is mined/found, and
                // Transformation documents an in-game process ModRecipeProvider never resolves
                // an item for. Both are declarative only; nothing here calls itemLookup for them.
                case CraftingTree.WorldSource worldSource -> { }
                case CraftingTree.Transformation transformation -> { }
            }
        }

        assertTrue(missing.isEmpty(),
                "these ids are used by a real Shaped/Shapeless/Cooking recipe and have no"
                        + " itemLookup() entry in ModRecipeProvider - ./gradlew runData will crash"
                        + " on the first one: " + missing);
    }

    private static void check(Set<String> mapped, List<String> missing, String id) {
        if (!mapped.contains(id) && !missing.contains(id)) {
            missing.add(id);
        }
    }

    /** {@code map.put("id", ...)} lines, scraped rather than invoked: {@code itemLookup()} is
     *  private and resolves real {@code DeferredHolder}s, which need a bootstrapped registry
     *  this plain unit test does not have (rule 1's own reason every other structural guard in
     *  this project's test suite reads source text instead of calling the code).
     *
     *  <p>Two entries in {@code itemLookup()} build their key by concatenation inside a loop
     *  ({@code "astronima:" + entry.getKey().id()} over {@link PartType#values()}, and the same
     *  shape over {@link SpectralLine#values()}) rather than as a literal, so the regex above
     *  cannot see the real key — only the {@code "astronima:"} prefix. Both {@link PartType} and
     *  {@link SpectralLine} are Minecraft-free (rule 1), so this test can call {@code values()}
     *  directly instead of guessing; skipping this step first reported all thirty-odd of those
     *  ids as "missing" when every one of them is really covered by a loop the regex cannot read. */
    private static Set<String> scrapeItemLookupKeys() throws IOException {
        String text = Files.readString(PROVIDER);
        Matcher matcher = Pattern.compile("map\\.put\\(\"([^\"]+)\"").matcher(text);
        Set<String> keys = new HashSet<>();
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
        for (PartType type : PartType.values()) {
            keys.add("astronima:" + type.id());
        }
        for (SpectralLine line : SpectralLine.values()) {
            keys.add("astronima:" + line.id());
        }
        return keys;
    }
}
