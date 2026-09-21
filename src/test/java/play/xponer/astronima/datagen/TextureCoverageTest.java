package play.xponer.astronima.datagen;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every texture the generated models ask for actually exists.
 *
 * <p><strong>Written because a block shipped without one and nothing noticed.</strong> The
 * insulated hull plate went in with a `createTrivialCube` call and no
 * `block/insulated_hull_plate.png`; the build passed, datagen passed, seventy-seven gametests
 * passed, and the block would have rendered as the missing-texture chequerboard in a habitat
 * wall. A missing texture is a legitimate runtime state in Minecraft, so nothing is logged and
 * nothing fails — it is only visible to a person standing in front of it.
 *
 * <p>That is rule 15's whole argument — <em>if the failure mode is "looks fine until you are
 * standing in exactly the wrong place", write the arithmetic</em> — applied to the cheapest
 * possible arithmetic: does the file exist.
 */
class TextureCoverageTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/astronima");

    /** Datagen writes into the repository, so its output can simply be read. */
    private static final Path GENERATED =
            Path.of("src/generated/resources/assets/astronima/models");

    /**
     * <em>"Why is that wall pink and black?"</em>
     *
     * <p>The one check that would have caught it, and it costs a directory walk.
     *
     * <p><strong>Reads the models datagen produced, not the provider that produces them.</strong>
     * The first draft pattern-matched {@code ModModelProvider.java} for the handful of generator
     * calls it knew about — a guess at what datagen does, and it guessed wrong within the hour:
     * a {@code CUBE_TOP_BOTTOM} model asks for {@code _side}, {@code _top} and {@code _bottom},
     * none of which the heuristic would ever have looked for. The generated files are in the
     * repository; reading them lets the models name their own textures.
     */
    @Test
    void everyGeneratedModelHasTheTextureItNames() throws IOException {
        assertTrue(Files.isDirectory(GENERATED),
                "no generated models at " + GENERATED + " — has runData been run?");
        List<String> missing = namedButMissing(GENERATED);
        assertTrue(missing.isEmpty(),
                "generated models name textures that do not exist, so the block or item renders"
                        + " as the missing-texture chequerboard and no other gate can see it: "
                        + missing);
    }

    /**
     * Hand-authored models are the other half, and the more dangerous one: nothing generates
     * them, so nothing checks them either.
     */
    @Test
    void everyHandAuthoredModelHasTheTexturesItNames() throws IOException {
        Path models = ASSETS.resolve("models");
        if (!Files.isDirectory(models)) {
            return;
        }
        assertTrue(namedButMissing(models).isEmpty(),
                "these hand-authored models point at textures that are not there: "
                        + namedButMissing(models));
    }

    /**
     * Every {@code astronima:<folder>/<name>} in any model under this root with no file behind
     * it.
     *
     * <p>Deliberately matches the reference rather than any particular model schema: parents,
     * texture slots and overrides all name textures the same way, and a check that understood
     * only the slots it had been told about is the heuristic this replaced.
     */
    private static List<String> namedButMissing(Path root) throws IOException {
        Set<String> present = existingTextures();
        List<String> missing = new ArrayList<>();
        try (var files = Files.walk(root)) {
            for (Path model : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                Matcher m = Pattern.compile("\"astronima:(block|item|entity)/([a-z0-9_/]+)\"")
                        .matcher(Files.readString(model));
                while (m.find()) {
                    String texture = m.group(1) + "/" + m.group(2);
                    if (!present.contains(texture)) {
                        missing.add(model.getFileName() + " -> " + texture + ".png");
                    }
                }
            }
        }
        return missing;
    }

    /**
     * A slot with no icon draws nothing at all, and — as `ModCuriosProvider` records at
     * length — nothing is logged either, because a missing sprite is a legitimate state.
     */
    @Test
    void everyCuriosSlotHasItsIcon() throws IOException {
        String source = Files.readString(Path.of("src/main/java/play/xponer/astronima/datagen"
                + "/ModCuriosProvider.java"));
        Set<String> present = existingTextures();
        List<String> missing = new ArrayList<>();

        Matcher m = Pattern.compile("createSlot\\(\"([a-z_]+)\"\\)").matcher(source);
        while (m.find()) {
            if (!present.contains("slot/" + m.group(1))) {
                missing.add("slot/" + m.group(1) + ".png");
            }
        }

        assertTrue(missing.isEmpty(),
                "these equipment slots have no background icon, so they draw as an empty hole"
                        + " with nothing logged: " + missing);
    }

    /** Every texture in the mod, as {@code <folder>/<name>} without the extension. */
    private static Set<String> existingTextures() throws IOException {
        Path textures = ASSETS.resolve("textures");
        try (var files = Files.walk(textures)) {
            return files.filter(p -> p.toString().endsWith(".png"))
                    .map(p -> textures.relativize(p).toString()
                            .replace('\\', '/')
                            .replaceAll("\\.png$", ""))
                    .collect(Collectors.toSet());
        }
    }
}
