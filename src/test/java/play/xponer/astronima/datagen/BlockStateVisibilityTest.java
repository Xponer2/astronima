package play.xponer.astronima.datagen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rule 9, enforced: a block that carries state the player can act on must <em>look</em>
 * different in each state.
 *
 * <p>This exists because six blocks shipped carrying state with exactly one model
 * between them. A spent oxygen candle looked identical to a fresh one, a shut valve
 * identical to an open one, a running pump identical to a stalled one. Every other gate
 * was green: the states were correct, the tests passed, the client launched. The only
 * symptom was a player unable to tell what anything was doing.
 *
 * <p>Reads the generated blockstate JSON against the block sources, because that is
 * where the mistake is made — {@code createTrivialCube} on a block with properties emits
 * one variant that silently matches every state.
 */
class BlockStateVisibilityTest {
    private static final Path BLOCK_SRC = Path.of("src/main/java/play/xponer/astronima/block");
    private static final Path BLOCKSTATES =
            Path.of("src/generated/resources/assets/astronima/blockstates");

    /**
     * Properties that genuinely need no distinct model, with the reason.
     *
     * <p>Kept as a written record rather than a pattern, because "this one does not
     * matter" is a claim that should have to be made out loud.
     */
    private static final Map<String, String> EXEMPT = Map.of(
            // Age is a countdown to expiry with no player decision attached; the light
            // level it drives is the visible part and that is not a model.
            "glow_stick", "AGE drives light level, which is not a model property",
            // RenderShape.INVISIBLE: MoldBlockEntityRenderer draws a live, per-position
            // branching shape every frame (sim/MoldBranching), so AGE_3/FACE/FACING are all
            // genuinely visible to the player - just not through the blockstate variant this
            // test reads, which points at one never-rendered placeholder model
            // (design/mold-growth.md §3c).
            "mold", "state drives a live BlockEntityRenderer, not a blockstate model variant"
    );

    /**
     * Blocks known to render one model for every state, pending the plumbing rebuild.
     *
     * <p>This is a debt list, not an exemption list. It exists so the violation cannot
     * <em>grow</em> while it is being paid down, and the test fails both when a new one
     * appears and when one of these is fixed without being removed from here — so the
     * list cannot quietly rot into an exemption.
     *
     * <p><strong>Now empty, and it stays that way.</strong> It held five entries — a
     * spent candle that looked fresh, a shut valve that looked open, a pump whose
     * direction and running state were both invisible, a port whose opening face could
     * not be seen, and an alarm that looked the same alarming as silent. All five now
     * render their state. Adding an entry here again means admitting a block shipped
     * that the player cannot read.
     */
    private static final List<String> KNOWN_FLAT = List.of();

    /** Source file name to blockstate file name. */
    private static String blockstateName(String className) {
        String snake = className.replaceAll("Block$", "")
                .replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
        return snake;
    }

    @Test
    void everyBlockWithPlayerVisibleStateLooksDifferentInEachState() throws IOException {
        List<String> flat = new ArrayList<>();
        int checked = 0;

        try (var files = Files.list(BLOCK_SRC)) {
            for (Path source : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String className = source.getFileName().toString().replace(".java", "");
                String body = Files.readString(source);

                Set<String> properties = declaredProperties(body);
                if (properties.isEmpty()) {
                    continue;
                }
                String name = blockstateName(className);
                if (EXEMPT.containsKey(name)) {
                    continue;
                }
                Path blockstate = BLOCKSTATES.resolve(name + ".json");
                if (!Files.exists(blockstate)) {
                    continue; // hand-authored or not datagen'd; out of this test's reach
                }
                checked++;

                JsonObject json = JsonParser.parseString(Files.readString(blockstate))
                        .getAsJsonObject();
                if (json.has("multipart")) {
                    continue; // multipart varies by definition
                }
                JsonObject variants = json.getAsJsonObject("variants");
                Set<String> distinctModels = new HashSet<>();
                variants.entrySet().forEach(e -> distinctModels.add(e.getValue().toString()));

                if (distinctModels.size() < 2) {
                    flat.add(name + " has state " + properties
                            + " but only " + distinctModels.size() + " model");
                }
            }
        }

        assertTrue(checked > 0, "found no stateful blocks to check - has the layout moved?");

        List<String> unexpected = flat.stream()
                .filter(entry -> KNOWN_FLAT.stream().noneMatch(entry::startsWith))
                .toList();
        assertTrue(unexpected.isEmpty(),
                "NEW blocks whose state the player cannot see (rule 9): " + unexpected);

        // The debt may only shrink. Fixing one and introducing another must still fail.
        List<String> fixed = KNOWN_FLAT.stream()
                .filter(known -> flat.stream().noneMatch(entry -> entry.startsWith(known)))
                .toList();
        assertTrue(fixed.isEmpty(),
                "these now render their state correctly - remove them from KNOWN_FLAT: "
                        + fixed);
    }

    /** Property fields declared on the block, however they were obtained. */
    private static Set<String> declaredProperties(String body) {
        Set<String> found = new HashSet<>();
        Matcher declared = Pattern.compile(
                "(?:Boolean|Integer|Enum|Direction)Property[^;]*?\\s([A-Z][A-Z0-9_]*)\\s*=")
                .matcher(body);
        while (declared.find()) {
            found.add(declared.group(1));
        }
        // A block can also add vanilla properties it never declares a field for.
        Matcher used = Pattern.compile("builder\\.add\\(([^)]*)\\)").matcher(body);
        while (used.find()) {
            for (String token : used.group(1).split(",")) {
                String trimmed = token.trim().replaceAll(".*\\.", "");
                if (trimmed.matches("[A-Z][A-Z0-9_]*")) {
                    found.add(trimmed);
                }
            }
        }
        return found;
    }

    /**
     * The interlock latch is visible, and it does not disturb the door.
     *
     * <p>Written because the bulkhead door's blockstate is now generated by hand rather than
     * by vanilla's {@code createDoor}, to add the {@code locked} dimension — and the thing
     * that generator gets wrong is the rotation table. Sixty-four variants of facing × half
     * × hinge × open × locked is exactly the size where one transposed row ships and nobody
     * notices until a door in one orientation hangs backwards. Rule 15: check it as
     * arithmetic, because nobody can see a wrong quarter-turn in one orientation of one
     * hinge side by looking at the game.
     *
     * <p>Two properties, and between them they pin the whole table:
     * <ul>
     *   <li>every state has a model, and locking <strong>changes</strong> it — a latch
     *       nobody can see is not an instrument (rule 9);</li>
     *   <li>locking changes <em>nothing else</em> — same rotation, same everything. A latch
     *       that turned the door would be a far stranger bug than one that did not draw.</li>
     * </ul>
     */
    @Test
    void theBulkheadLatchIsVisibleAndTurnsNothing() throws IOException {
        JsonObject variants = JsonParser
                .parseString(Files.readString(BLOCKSTATES.resolve("bulkhead_door.json")))
                .getAsJsonObject().getAsJsonObject("variants");

        List<String> problems = new ArrayList<>();
        int pairs = 0;
        for (String key : variants.keySet()) {
            if (!key.contains("locked=false")) {
                continue;
            }
            String lockedKey = key.replace("locked=false", "locked=true");
            if (!variants.has(lockedKey)) {
                problems.add("no locked counterpart for " + key);
                continue;
            }
            pairs++;
            JsonObject free = variants.get(key).getAsJsonObject();
            JsonObject held = variants.get(lockedKey).getAsJsonObject();

            String freeModel = free.get("model").getAsString();
            String heldModel = held.get("model").getAsString();
            if (freeModel.equals(heldModel)) {
                problems.add(key + " draws the same model locked and unlocked - the latch"
                        + " would be invisible");
            } else if (!heldModel.equals(
                    freeModel.replace("/bulkhead_door_", "/bulkhead_door_locked_"))) {
                // The locked set is the same eight door shapes wearing the latched
                // texture, so its names differ only by that one infix. Anything else means
                // a variant is pointing at a model from a different row of the table.
                problems.add(key + " locks to " + heldModel + ", which is not the latched"
                        + " twin of " + freeModel);
            }
            // Everything that is not the model must match, or the latch moved the door.
            for (String field : free.keySet()) {
                if (field.equals("model")) {
                    continue;
                }
                if (!held.has(field) || !held.get(field).equals(free.get(field))) {
                    problems.add(key + " changes " + field + " when it locks: "
                            + free.get(field) + " -> " + (held.has(field) ? held.get(field) : "-"));
                }
            }
            for (String field : held.keySet()) {
                if (!field.equals("model") && !free.has(field)) {
                    problems.add(lockedKey + " gained " + field + " that the unlocked"
                            + " variant does not have");
                }
            }
        }

        assertEquals(32, pairs, "expected 4 facings x 2 halves x 2 hinges x 2 open states");
        assertTrue(problems.isEmpty(), "bulkhead door latch variants: " + problems);
    }

    /** And the exemption list must not accumulate names that no longer exist. */
    @Test
    void theExemptionListHasNoStaleEntries() throws IOException {
        List<String> ghosts = new ArrayList<>();
        for (String name : EXEMPT.keySet()) {
            if (!Files.exists(BLOCKSTATES.resolve(name + ".json"))
                    && !Files.exists(BLOCK_SRC.resolve(camel(name) + "Block.java"))) {
                ghosts.add(name);
            }
        }
        assertTrue(ghosts.isEmpty(), "exempted blocks that no longer exist: " + ghosts);
    }

    private static String camel(String snake) {
        StringBuilder out = new StringBuilder();
        for (String part : snake.split("_")) {
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }
}
