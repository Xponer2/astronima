package play.xponer.astronima;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every design document says whether it is current, and the index of them is not stale.
 *
 * <h2>What this closes</h2>
 * Fifty-nine documents in {@code design/}, no index, and six of them with no statement anywhere of
 * whether they described something built, something planned, or something abandoned. A reader
 * could not tell without opening each one and guessing — and the guess is always the generous one,
 * because <strong>a document that cannot say whether it is current gets believed anyway.</strong>
 *
 * <p>That is the same shape as rule 30: a guide that names things is checked against the things.
 * Here the thing being named is the document's own state, and the check is that it names it at all.
 *
 * <p>Worse than any single stale document was the pair that disagreed. The magic tier had two
 * complete designs in the repository at once — {@code design/astra-incognita.md} and the original
 * GDD in the tail of {@code PLAN.md} — contradicting each other on the energy model, the research
 * verb, the currency and the hazard, with nothing marking either as historical. The GDD is now
 * {@code design/astra-incognita-gdd.md} and it is marked superseded, which this guard is what makes
 * it stay marked.
 */
class DesignIndexTest {

    private static final Path DESIGN = Path.of("design");
    private static final Path INDEX = DESIGN.resolve("README.md");
    private static final Path GENERATOR = Path.of("tools/design_index.py");

    /**
     * <strong>Every design document declares a status.</strong>
     *
     * <p>Pure Java on purpose: this half must run on every machine, because it is the half a new
     * document breaks. Adding a design document is the moment the status is cheapest to write and
     * the moment it is most likely to be skipped.
     */
    @Test
    void everyDesignDocumentSaysWhetherItIsCurrent() throws IOException {
        assumeTrue(Files.isDirectory(DESIGN), "no design/ directory in this checkout");

        List<String> silent = new ArrayList<>();
        try (Stream<Path> documents = Files.list(DESIGN)) {
            for (Path document : documents.sorted().toList()) {
                String name = document.getFileName().toString();
                if (!name.endsWith(".md") || name.equals("README.md")) {
                    continue;
                }
                boolean says = Files.readAllLines(document, StandardCharsets.UTF_8).stream()
                        .anyMatch(line -> line.startsWith("Status:"));
                if (!says) {
                    silent.add(name);
                }
            }
        }

        assertTrue(silent.isEmpty(),
                "these design documents do not say whether they are current, so a reader has to"
                        + " guess — and the guess is always that the document is live. Add a line"
                        + " starting `Status:` near the top saying built / partial / designed /"
                        + " superseded, and what was actually checked: " + silent);
    }

    /**
     * <strong>The index matches the documents it indexes.</strong>
     *
     * <p>Skipped rather than failed with no Python, for {@code CodexDiagramFreshnessTest}'s reason:
     * a developer without it cannot have regenerated the index either, and a guard that fails for a
     * missing tool teaches people to ignore it.
     */
    @Test
    void theIndexIsNotStale() throws Exception {
        assumeTrue(Files.exists(GENERATOR), "the index generator is not in this checkout");
        assumeTrue(Files.exists(INDEX), "design/README.md is not in this checkout");
        String python = pythonOnThisMachine();
        assumeTrue(python != null, "no Python on this machine, so nothing here could have"
                + " regenerated the index either");

        ProcessBuilder run = new ProcessBuilder(python, GENERATOR.toString(), "--check");
        run.redirectErrorStream(true);
        Process process = run.start();
        String said;
        try (var out = process.getInputStream()) {
            said = new String(out.readAllBytes(), StandardCharsets.UTF_8).strip();
        }
        assumeTrue(process.waitFor(60, TimeUnit.SECONDS), "the generator did not finish");

        assertEquals(0, process.exitValue(),
                "design/README.md no longer matches the documents it indexes. Run"
                        + " `python tools/design_index.py` and commit it.\n" + said);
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
