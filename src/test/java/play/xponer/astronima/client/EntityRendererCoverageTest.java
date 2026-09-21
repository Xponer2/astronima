package play.xponer.astronima.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every registered entity type has a client-side renderer, even a no-op one.
 *
 * <h2>What this closes</h2>
 * {@code ModEntityTypes.TELESCOPE_MOUNT} shipped with no {@code registerEntityRenderer} call
 * anywhere, and the game did not fail to build, did not fail a unit test, and did not fail
 * {@code runGameTestServer} (which has no render thread at all) — it failed the instant a real
 * player was near a spawned one, with {@code EntityRenderDispatcher.shouldRender} dereferencing a
 * null renderer (PLAN.md rule 76). Every gate this project runs before a human ever plays passed
 * while this bug was live, which is the exact failure mode rule 4's own honesty about
 * {@code runClient} exists to name rather than hide.
 *
 * <p>The fix costs nothing per entity that has no visual: vanilla's own {@code NoopRenderer} is
 * built for exactly this. The rule is not "give every entity a model," it is "never leave one with
 * no renderer at all."
 *
 * <h2>Why this is a scan and not a list</h2>
 * The same reasoning {@link GuiTextTest} already states for its own scan: a test that lists
 * entity types by name stops covering the mod the day someone adds a new one and forgets this
 * file exists. Walking {@code ModEntityTypes.java}'s own declarations means a new entity type is
 * covered — or caught — the day it is registered.
 */
class EntityRendererCoverageTest {

    private static final Path REGISTRY = Path.of(
            "src/main/java/play/xponer/astronima/registry/ModEntityTypes.java");
    private static final Path CLIENT = Path.of("src/main/java/play/xponer/astronima/client");

    /** {@code TELESCOPE_MOUNT = ENTITY_TYPES.register("telescope_mount", ...)} — the field name
     * declared just before the {@code =} of an {@code ENTITY_TYPES.register(} call. */
    private static final Pattern REGISTERED_FIELD =
            Pattern.compile("(\\w+)\\s*=\\s*ENTITY_TYPES\\.register\\(");

    @Test
    void everyRegisteredEntityTypeHasARendererRegistered() throws IOException {
        String registrySource = Files.readString(REGISTRY);
        List<String> declared = new ArrayList<>();
        Matcher matcher = REGISTERED_FIELD.matcher(registrySource);
        while (matcher.find()) {
            declared.add(matcher.group(1));
        }
        assertTrue(!declared.isEmpty(),
                "the scan itself found nothing to check — ModEntityTypes.java's own shape changed "
                        + "and REGISTERED_FIELD no longer matches it");

        String clientSource;
        try (Stream<Path> files = Files.walk(CLIENT)) {
            StringBuilder combined = new StringBuilder();
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                combined.append(Files.readString(file));
            }
            clientSource = combined.toString();
        }

        List<String> uncovered = new ArrayList<>();
        for (String field : declared) {
            Pattern registeredHere = Pattern.compile(
                    "registerEntityRenderer\\(\\s*ModEntityTypes\\." + Pattern.quote(field) + "\\b");
            if (!registeredHere.matcher(clientSource).find()) {
                uncovered.add(field);
            }
        }

        assertTrue(uncovered.isEmpty(),
                "these entity types have no registerEntityRenderer call anywhere in the client "
                        + "package, so any world that ever spawns one crashes the instant a "
                        + "player is near it (rule 76) — register a real renderer, or vanilla's "
                        + "own NoopRenderer if it truly has no visual: " + uncovered);
    }
}
