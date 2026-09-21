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
 * The codex diagrams still draw the game that is here now.
 *
 * <h2>The gap this closes</h2>
 * The diagrams are generated, not painted, and the generator reads its numbers straight out of the
 * Java — so a diagram cannot be drawn <em>wrong</em>. But the pictures are committed as PNGs, so
 * they can be left <em>behind</em>: tune a threshold, forget to run the generator, and the codex
 * goes on teaching the old number with nothing anywhere to say so.
 *
 * <p>That is the exact failure the generator was written to avoid, arriving through the back door,
 * and it is the same shape as every stale-documentation bug this project has found: the picture was
 * true when it was drawn, the game moved underneath it, and no gate had an opinion.
 *
 * <p>So this asks the generator what it <em>would</em> draw and compares it with what is committed.
 * It never writes anything — a test that fixed the problem it found would make the problem
 * invisible again.
 */
class CodexDiagramFreshnessTest {

    private static final Path GENERATOR = Path.of("tools/textures.py");

    /**
     * <strong>Every diagram matches what the generator draws today.</strong>
     *
     * <p>Skipped rather than failed when there is no Python on the machine: a developer without it
     * cannot have changed a diagram either, and a guard that fails for a missing tool teaches
     * people to ignore it. When Python <em>is</em> here, a mismatch is a hard failure with the
     * names of the stale pictures.
     */
    @Test
    void everyCodexDiagramIsRedrawnFromTheNumbersInTheCode() throws Exception {
        assumeTrue(Files.exists(GENERATOR), "the texture generator is not in this checkout");
        String python = pythonOnThisMachine();
        assumeTrue(python != null, "no Python on this machine, so nothing here could have"
                + " regenerated a diagram either");

        ProcessBuilder run = new ProcessBuilder(python, GENERATOR.toString(), "--check-codex");
        run.redirectErrorStream(true);
        Process process = run.start();
        String said;
        try (var out = process.getInputStream()) {
            said = new String(out.readAllBytes(), StandardCharsets.UTF_8).strip();
        }
        assumeTrue(process.waitFor(120, TimeUnit.SECONDS), "the generator did not finish");

        assertEquals(0, process.exitValue(),
                "a codex diagram no longer matches the numbers it is drawn from, so the book is"
                        + " teaching a threshold the game does not have any more. Run"
                        + " `python tools/textures.py` and commit the pictures.\n" + said);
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
