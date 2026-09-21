package play.xponer.astronima.registry;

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
 * Every item this mod registers has to be findable in its creative tab.
 *
 * <p>Four tools shipped registered, modelled, named and craftable — and invisible,
 * because nobody added them to the tab. Everything else passed: the build, the tests,
 * the datagen, the client. The only symptom was a player looking for them and not
 * finding them.
 *
 * <p>Read as source text rather than through the registries because those need a
 * running Minecraft, and a guard that only works inside the game is no use at the point
 * this mistake gets made.
 *
 * <p><strong>Found a second, real gap the same way (design/astra-research-m4b.md):</strong> the
 * original regex only ever matched a plain {@code DeferredItem<T> NAME = ...} field, so an
 * enum-keyed family declared as {@code Map<Enum, DeferredItem<T>> NAME = ...} — {@code PARTS},
 * then {@code FILTER_TOKENS} — was never even a candidate this test looked at. Both happened to
 * already have (or, for {@code FILTER_TOKENS}, now have) a real {@code .values().forEach(...)}
 * call in {@code ModCreativeTabs}, but the test would have said nothing if they had not; it
 * passed on a family with genuinely missing coverage right up until this was noticed by hand in
 * play, which is exactly the failure mode this test exists to prevent.
 */
class CreativeTabCoverageTest {
    private static final Path REGISTRY = Path.of("src/main/java/play/xponer/astronima/registry");

    /** Items deliberately kept out of the tab, with the reason. */
    private static final Set<String> INTENTIONALLY_HIDDEN = Set.of(
            // Spawns as the spent shell of a tank; obtainable by using one, not by
            // picking it out of a list.
            "OXYGEN_TANK_EMPTY");

    @Test
    void everyRegisteredItemAppearsInACreativeTab() throws IOException {
        String items = Files.readString(REGISTRY.resolve("ModItems.java"));
        String tabs = Files.readString(REGISTRY.resolve("ModCreativeTabs.java"));

        Set<String> registered = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile(
                "DeferredItem<[^>]+>\s+([A-Z][A-Z0-9_]*)\s*=").matcher(items);
        while (matcher.find()) {
            registered.add(matcher.group(1));
        }
        assertTrue(registered.size() > 20,
                "did not find the item registrations - has ModItems been restructured?");

        List<String> missing = new ArrayList<>();
        for (String item : registered) {
            if (INTENTIONALLY_HIDDEN.contains(item)) {
                continue;
            }
            if (!tabs.contains("ModItems." + item + ".get()")
                    && !tabs.contains("ModBlocks." + item)) {
                missing.add(item);
            }
        }
        assertTrue(missing.isEmpty(),
                "registered but unreachable in any creative tab: " + missing);
    }

    /**
     * The family form: {@code Map<Enum, DeferredItem<T>> NAME = ...}. Coverage here can only mean
     * "the whole map is walked somewhere in the tab" — {@code ModCreativeTabs} has no way to name
     * one map entry by its enum key the way it names a plain field by its constant name — so this
     * checks for {@code NAME.values()} rather than a per-entry reference.
     */
    @Test
    void everyRegisteredItemFamilyIsWalkedInACreativeTab() throws IOException {
        String items = Files.readString(REGISTRY.resolve("ModItems.java"));
        String tabs = Files.readString(REGISTRY.resolve("ModCreativeTabs.java"));

        Set<String> families = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile(
                "Map<[^,]+,\\s*DeferredItem<[^>]+>>\\s+([A-Z][A-Z0-9_]*)\\s*=").matcher(items);
        while (matcher.find()) {
            families.add(matcher.group(1));
        }
        assertTrue(families.size() >= 2,
                "did not find PARTS/FILTER_TOKENS-style map registrations - has ModItems changed shape?");

        List<String> missing = families.stream()
                .filter(family -> !tabs.contains("ModItems." + family + ".values()"))
                .toList();
        assertTrue(missing.isEmpty(),
                "registered as a family but never walked into any creative tab: " + missing);
    }

    /** And the hidden list must not accumulate names that no longer exist. */
    @Test
    void theHiddenListHasNoStaleEntries() throws IOException {
        String items = Files.readString(REGISTRY.resolve("ModItems.java"));
        List<String> ghosts = INTENTIONALLY_HIDDEN.stream()
                .filter(hidden -> !items.contains(" " + hidden + " ="))
                .toList();
        assertTrue(ghosts.isEmpty(), "no longer registered: " + ghosts);
    }
}
