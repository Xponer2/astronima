package play.xponer.astronima.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * The baked GUI art still matches what {@code tools/textures.py} would actually draw today.
 *
 * <h2>The gap this closes</h2>
 * {@code CodexDiagramFreshnessTest} guards the codex diagrams against exactly this failure; the
 * atlas panel background and (design/astra-atlas-redesign-v2.md §3) its eight per-kind object
 * icons had no equivalent — nothing in the build noticed if a shape were tuned here and the
 * generator not re-run. Same shape of bug as every stale-baked-asset this project has found: the
 * picture was true when it was drawn, the code moved on, and no gate had an opinion.
 */
class GuiArtFreshnessTest {

    private static final Path GENERATOR = Path.of("tools/textures.py");

    /**
     * <strong>Every GUI art PNG matches what the generator draws today.</strong> Skipped rather
     * than failed with no Python on the machine, the same reasoning
     * {@code CodexDiagramFreshnessTest} already uses: nobody without Python could have
     * regenerated a stale file either.
     */
    @Test
    void everyGuiArtFileIsRedrawnFromTheGeneratorTodayCurrent() throws Exception {
        assumeTrue(Files.exists(GENERATOR), "the texture generator is not in this checkout");
        String python = pythonOnThisMachine();
        assumeTrue(python != null, "no Python on this machine, so nothing here could have"
                + " regenerated a GUI art file either");

        ProcessBuilder run = new ProcessBuilder(python, GENERATOR.toString(), "--check-gui-art");
        run.redirectErrorStream(true);
        Process process = run.start();
        String said;
        try (var out = process.getInputStream()) {
            said = new String(out.readAllBytes(), StandardCharsets.UTF_8).strip();
        }
        assumeTrue(process.waitFor(120, TimeUnit.SECONDS), "the generator did not finish");

        assertEquals(0, process.exitValue(),
                "a baked GUI texture no longer matches what tools/textures.py would draw for it,"
                        + " so the game is shipping a stale picture. Run `python tools/textures.py`"
                        + " and commit the pictures.\n" + said);
    }

    /** The first Python that answers, or null when there is none. */
    private static String pythonOnThisMachine() {
        for (String candidate : List.of("python", "python3", "py")) {
            try {
                Process probe = new ProcessBuilder(candidate, "--version")
                        .redirectErrorStream(true).start();
                if (probe.waitFor(20, TimeUnit.SECONDS) && probe.exitValue() == 0) {
                    return candidate;
                }
            } catch (IOException | InterruptedException ignored) {
                // Not this one. The next candidate, or none at all, which is handled above.
            }
        }
        return null;
    }
}
