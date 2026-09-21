package play.xponer.astronima.datagen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The advancement tree has to actually be a tree.
 *
 * <p>Advancements fail quietly. A parent that does not exist, or a description key
 * nobody wrote, does not crash anything — the entry simply never appears, and the
 * branch it was meant to introduce stays as invisible as it was before the tree
 * existed. Since the whole point of this tree is discoverability, a silently missing
 * node defeats the feature entirely.
 *
 * <p>Reads the generated JSON rather than the builder, because what ships is the JSON
 * and a provider that compiles is not evidence of a file that loads.
 */
class AdvancementTreeTest {
    private static final Path ADVANCEMENTS = Path.of(
            "src", "generated", "resources", "data", "astronima", "advancement");

    private static Map<String, JsonObject> load() throws IOException {
        Map<String, JsonObject> tree = new HashMap<>();
        try (Stream<Path> files = Files.list(ADVANCEMENTS)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    String name = file.getFileName().toString().replace(".json", "");
                    tree.put("astronima:" + name, JsonParser.parseReader(reader).getAsJsonObject());
                }
            }
        }
        return tree;
    }

    @Test
    void theTreeIsGeneratedAtAll() throws IOException {
        assertTrue(Files.isDirectory(ADVANCEMENTS), "no advancements were generated");
        assertTrue(load().size() >= 10,
                "the tree should cover the mod's four branches, not a token entry");
    }

    /** A node whose parent does not exist never appears in the game. */
    @Test
    void everyParentExists() throws IOException {
        Map<String, JsonObject> tree = load();
        List<String> orphans = new ArrayList<>();

        for (Map.Entry<String, JsonObject> entry : tree.entrySet()) {
            if (!entry.getValue().has("parent")) {
                continue;
            }
            String parent = entry.getValue().get("parent").getAsString();
            if (!tree.containsKey(parent)) {
                orphans.add(entry.getKey() + " -> " + parent);
            }
        }
        assertTrue(orphans.isEmpty(), "advancements pointing at a missing parent: " + orphans);
    }

    /** Exactly one root, or the tree renders as several disconnected tabs. */
    @Test
    void thereIsExactlyOneRoot() throws IOException {
        List<String> roots = load().entrySet().stream()
                .filter(entry -> !entry.getValue().has("parent"))
                .map(Map.Entry::getKey)
                .toList();
        assertTrue(roots.size() == 1, "expected one root, found " + roots);
    }

    /** The root needs a background or the tab renders untextured. */
    @Test
    void theRootHasABackground() throws IOException {
        JsonObject root = load().get("astronima:root");
        assertTrue(root != null && root.getAsJsonObject("display").has("background"),
                "the root advancement needs a background texture");
    }

    /**
     * Every advancement must be earnable. One with no criteria can never fire, which
     * is the quietest possible way for a milestone to be broken.
     */
    @Test
    void everyAdvancementCanBeEarned() throws IOException {
        List<String> unearnable = new ArrayList<>();
        for (Map.Entry<String, JsonObject> entry : load().entrySet()) {
            JsonObject criteria = entry.getValue().getAsJsonObject("criteria");
            if (criteria == null || criteria.isEmpty()) {
                unearnable.add(entry.getKey());
            }
        }
        assertTrue(unearnable.isEmpty(), "advancements with no criteria: " + unearnable);
    }

    /**
     * Descriptions should explain why a step matters. A one-word description is a
     * notification, and the tree exists precisely because notifications were not
     * teaching anyone anything.
     */
    @Test
    void everyDescriptionSaysSomething() throws IOException {
        List<String> thin = new ArrayList<>();
        for (Map.Entry<String, JsonObject> entry : load().entrySet()) {
            JsonObject display = entry.getValue().getAsJsonObject("display");
            String description = display.get("description").getAsString();
            if (description.length() < 25) {
                thin.add(entry.getKey() + ": \"" + description + "\"");
            }
        }
        assertTrue(thin.isEmpty(), "descriptions too thin to teach anything: " + thin);
    }

    /** Custom triggers must name a registered type, or the criterion never fires. */
    @Test
    void customTriggersUseTheRegisteredId() throws IOException {
        Set<String> seen = new HashSet<>();
        for (JsonObject advancement : load().values()) {
            for (String key : advancement.getAsJsonObject("criteria").keySet()) {
                String trigger = advancement.getAsJsonObject("criteria")
                        .getAsJsonObject(key).get("trigger").getAsString();
                if (trigger.startsWith("astronima:")) {
                    seen.add(trigger);
                }
            }
        }
        assertTrue(seen.contains("astronima:habitat"),
                "the habitat trigger should be used by the habitat branch, found " + seen);
    }
}
