package play.xponer.astronima.sim.physio;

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
 * Guards the failure this project keeps repeating: harm that is modelled, unit-tested and
 * never actually inflicted (rule 13's second corollary — a feature is done when its
 * consumer exists, not when its logic does).
 *
 * <p>It has happened twice already. Room air burned a fixed metabolic rate for months while
 * {@code Breathing} faithfully accepted an exertion multiplier nothing passed it, and the
 * plumbing gauges were computed, tested and drawn on a render type that shows nothing. Both
 * times every gate stayed green, because every test entered through the model's own front
 * door rather than the game's.
 *
 * <p>These checks read source text. They cannot prove a player gets hurt — only a scenario
 * does that, and some of this physiology needs a real logged-in player the test harness
 * cannot build. What they can do is make the specific, cheap, silent mistake — writing the
 * effect and forgetting to call it — fail the build rather than ship.
 */
class PhysiologyWiringTest {
    private static final Path EVENTS = Path.of(
            "src/main/java/play/xponer/astronima/atmosphere/AtmosphereEvents.java");
    private static final Path PHYSIO = Path.of(
            "src/main/java/play/xponer/astronima/sim/physio");
    private static final Path MAIN = Path.of("src/main/java/play/xponer/astronima");

    /**
     * Every harm the atmosphere tick knows how to apply is actually applied.
     *
     * <p>{@code applyBarotrauma} was one edit away from being written, tested and never
     * called: it is a private method in a long file, and dropping the single line that
     * invokes it would have left the mechanic entirely absent with every test green.
     */
    @Test
    void everyHarmTheTickCanApplyIsCalledByIt() throws IOException {
        String source = stripComments(Files.readString(EVENTS));

        Set<String> declared = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile(
                "private static \\w+ (apply[A-Z][A-Za-z0-9]*)\\s*\\(").matcher(source);
        while (matcher.find()) {
            declared.add(matcher.group(1));
        }
        assertTrue(declared.size() >= 2,
                "found no apply* effects in AtmosphereEvents - has it been restructured?"
                        + " This guard is worthless if it silently matches nothing.");

        List<String> orphaned = new ArrayList<>();
        for (String effect : declared) {
            // Once for the declaration, so a second occurrence is a call site.
            if (countOccurrences(source, effect + "(") < 2) {
                orphaned.add(effect);
            }
        }
        assertTrue(orphaned.isEmpty(),
                "these harms are implemented but the physiology tick never calls them, so"
                        + " they cannot happen to anyone: " + orphaned);
    }

    /**
     * Every physiology model has a caller outside its own package.
     *
     * <p>A model nothing consults is indistinguishable to the player from a model that does
     * not exist, however thoroughly its own tests pass.
     */
    @Test
    void everyPhysiologyModelHasSomethingThatConsultsIt() throws IOException {
        List<String> models;
        try (var files = Files.list(PHYSIO)) {
            models = files.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".java"))
                    .map(name -> name.substring(0, name.length() - ".java".length()))
                    .toList();
        }
        assertTrue(models.size() >= 5, "found almost no physiology models - wrong path?");

        String world = concatSourcesOutside(MAIN, PHYSIO);
        List<String> unconsulted = new ArrayList<>();
        for (String model : models) {
            if (!world.contains(model + ".") && !world.contains(model + " ")) {
                unconsulted.add(model);
            }
        }
        assertTrue(unconsulted.isEmpty(),
                "these models are written and tested but nothing in the game consults them,"
                        + " so no player will ever meet them: " + unconsulted);
    }

    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        for (int at = haystack.indexOf(needle); at >= 0; at = haystack.indexOf(needle, at + 1)) {
            count++;
        }
        return count;
    }

    private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\n]*", " ");
    }

    private static String concatSourcesOutside(Path root, Path excluded) throws IOException {
        StringBuilder all = new StringBuilder();
        try (var files = Files.walk(root)) {
            for (Path source : files.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.startsWith(excluded)).toList()) {
                all.append(stripComments(Files.readString(source)));
            }
        }
        return all.toString();
    }
}
