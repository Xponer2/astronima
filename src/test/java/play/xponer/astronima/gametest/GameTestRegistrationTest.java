package play.xponer.astronima.gametest;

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
 * Guards the quietest failure in this project: a game test that is written, registered,
 * compiled and <em>never run</em>.
 *
 * <p>A test function needs two things — the {@code DeferredRegister} entry and a
 * hand-authored {@code data/astronima/test_instance/&lt;name&gt;.json}. With only the first,
 * everything compiles, the registry accepts it, and the runner simply never picks it up. It
 * was diagnosed by planting a bare {@code helper.fail()} in a new test and watching the
 * suite report a pass; until then there was no way to tell a test that passed from a test
 * that did not exist.
 *
 * <p>The reverse is worth catching too. An orphan JSON naming a function nobody registers
 * makes the runner fail at load with an error about a missing function, which is loud but
 * mystifying if the registration was only renamed.
 */
class GameTestRegistrationTest {
    private static final Path INSTANCES =
            Path.of("src/main/resources/data/astronima/test_instance");
    /**
     * The whole package, not a list of files.
     *
     * <p>Written as a list first, and it immediately called a perfectly good test an orphan
     * because its registration lives in a third class. A guard whose scope has to be kept
     * up to date by hand will eventually be wrong in the direction that hides a real fault.
     */
    private static final Path SOURCES = Path.of("src/main/java/play/xponer/astronima/gametest");

    /** A registration is {@code register("name", …)} on a test-function DeferredRegister. */
    private static final Pattern REGISTERED =
            Pattern.compile("\\.register\\(\\s*\"([a-z0-9_]+)\"");

    @Test
    void everyRegisteredTestFunctionHasATestInstance() throws IOException {
        Set<String> registered = registeredNames();
        assertTrue(registered.size() >= 20,
                "found only " + registered.size() + " registered test functions - the"
                        + " pattern has stopped matching, and a guard that matches nothing"
                        + " passes for the wrong reason");

        List<String> silent = new ArrayList<>();
        for (String name : registered) {
            if (!Files.exists(INSTANCES.resolve(name + ".json"))) {
                silent.add(name);
            }
        }
        assertTrue(silent.isEmpty(),
                "these game tests are registered but have no test_instance json, so the"
                        + " runner never picks them up and they pass by not existing: "
                        + silent);
    }

    @Test
    void everyTestInstancePointsAtAFunctionThatExists() throws IOException {
        Set<String> registered = registeredNames();
        List<String> orphans = new ArrayList<>();
        try (var files = Files.list(INSTANCES)) {
            for (Path instance : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String name = instance.getFileName().toString().replace(".json", "");
                if (!registered.contains(name)) {
                    orphans.add(name);
                }
            }
        }
        assertTrue(orphans.isEmpty(),
                "these test_instance files name a function nothing registers, which makes"
                        + " the whole run fail at load: " + orphans);
    }

    /**
     * The json must also point back at the same name as the file.
     *
     * <p>A copy-pasted instance that kept the original's {@code function} field runs that
     * test twice and the new one never — the most convincing way yet found to have a test
     * report green without executing.
     */
    @Test
    void everyTestInstanceNamesItsOwnFunction() throws IOException {
        List<String> mismatched = new ArrayList<>();
        try (var files = Files.list(INSTANCES)) {
            for (Path instance : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String name = instance.getFileName().toString().replace(".json", "");
                String body = Files.readString(instance);
                if (!body.contains("\"astronima:" + name + "\"")) {
                    mismatched.add(name);
                }
            }
        }
        assertTrue(mismatched.isEmpty(),
                "these test_instance files point at a function other than their own name,"
                        + " so one test runs twice and another never runs: " + mismatched);
    }

    private static Set<String> registeredNames() throws IOException {
        Set<String> names = new LinkedHashSet<>();
        try (var files = Files.walk(SOURCES)) {
            for (Path source : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher matcher = REGISTERED.matcher(stripComments(Files.readString(source)));
                while (matcher.find()) {
                    names.add(matcher.group(1));
                }
            }
        }
        return names;
    }

    private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\n]*", " ");
    }
}
