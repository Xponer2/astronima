package play.xponer.astronima.wire;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every stud on a machine's terminal strip is told apart by its name, and every name is answered.
 *
 * <h2>Where this came from</h2>
 * The strip's two outputs were told apart by <em>which row the stud was on</em> — a second way of
 * saying the same thing, and unambiguous only for as long as nothing else moved into that row. The
 * servo stud moved into that row. Nothing broke, because the row test was only ever reached for
 * outputs, but the arrangement was one commit away from a machine reporting its fault line as its
 * working line, and nothing in the build could have said so.
 *
 * <p>Same shape as PLAN rule 44: adding a second member to a set makes every unqualified question
 * about that set unsound. So the strip's names are checked here — that they are distinct, and that
 * each machine actually answers for each output it publishes.
 */
class TerminalStripTest {

    private static final Path WIRE = Path.of("src/main/java/play/xponer/astronima/wire");
    private static final Path BLOCKS = Path.of("src/main/java/play/xponer/astronima/block");

    /**
     * <strong>No two studs on the strip share a name.</strong>
     *
     * <p>The names are how everything else tells them apart, now that the row is not. Two studs
     * called the same thing would make a label-scoped read answer for whichever came first — the
     * unscoped question all over again, wearing a label.
     */
    @Test
    void everyStudOnTheStripHasItsOwnName() throws IOException {
        List<String> labels = stripLabels();
        assertTrue(labels.size() >= 4,
                "the strip has " + labels.size() + " named studs, which is fewer than the enable, "
                        + "power, working and fault lines it is supposed to publish - this test is "
                        + "no longer reading the strip");

        Set<String> seen = new LinkedHashSet<>();
        for (String label : labels) {
            assertTrue(seen.add(label),
                    "two studs on one machine's strip are both called \"" + label + "\", so a read "
                            + "scoped to that name answers for whichever one happens to come first");
        }
    }

    /**
     * <strong>Every machine answers for every output it publishes.</strong>
     *
     * <p>A machine's {@code isDriving} decides what each amber stud reports. An output whose name
     * it does not mention is an output answered by whatever the last branch happens to return —
     * silently, and always plausibly, which is what makes it worth a test rather than a reading.
     */
    @Test
    void everyMachineAnswersForEveryOutputOnItsStrip() throws IOException {
        List<String> outputs = outputConstants();
        assertTrue(!outputs.isEmpty(), "the strip publishes no named outputs at all any more");

        List<String> silent = new ArrayList<>();
        for (Path block : machineBlocks()) {
            String source = Files.readString(block);
            int at = source.indexOf("public boolean isDriving(");
            if (at < 0) {
                continue;
            }
            String body = source.substring(at, source.indexOf("\n    }", at));
            for (String output : outputs) {
                if (!body.contains("Terminated." + output)) {
                    silent.add(block.getFileName() + " never mentions Terminated." + output
                            + ", so that stud reports whatever the default branch of isDriving "
                            + "returns - which will look plausible and be wrong");
                }
            }
        }
        if (!silent.isEmpty()) {
            fail(String.join("\n", silent));
        }
    }

    /**
     * <strong>Nothing decides which stud it is looking at by the row it sits on.</strong>
     *
     * <p>The arrangement this test exists to forbid. {@code FAULT_V} names a row, and a row now
     * holds two studs of different kinds; using it as an identity is a coincidence that has
     * already stopped being true once.
     */
    @Test
    void nothingTellsStudsApartByWhichRowTheyAreOn() throws IOException {
        List<String> byRow = new ArrayList<>();
        for (Path block : machineBlocks()) {
            String source = Files.readString(block);
            if (source.contains("terminal.v() == play.xponer.astronima.wire.Terminated.FAULT_V")
                    || source.contains("terminal.v() == Terminated.FAULT_V")) {
                byRow.add(block.getFileName() + " tells its studs apart by which row they are on, "
                        + "and that row holds two studs of different kinds now");
            }
        }
        if (!byRow.isEmpty()) {
            fail(String.join("\n", byRow));
        }
    }

    /**
     * <strong>Everything that asks about a stud knows the difference between landed and
     * crossed.</strong>
     *
     * <p>The rule was got wrong in four separate places, and each one was a different symptom of
     * the same misunderstanding: the enable satisfied by its own power cable, a machine's supply
     * resolved onto a circuit with no batteries, the goggles calling a crossing "wired", and the
     * live-current animation flowing down a wire that is not attached to anything.
     *
     * <p>So this scans for the question rather than listing the answers. Anything that computes a
     * terminal's pixel is about to make a decision about that stud, and it either uses
     * {@code endsAt} or it is on the list below with a reason — a list somebody has to add
     * themselves to on purpose, which is the point.
     */
    @Test
    void everythingThatAsksAboutAStudKnowsWhatLandingMeans() throws IOException {
        // Places that work out where a stud is without deciding anything about what is on it:
        // the renderer draws the stud, and the scenarios lay wire at one. Neither asks whether
        // anything is connected, so neither has an opinion to get wrong.
        Set<String> placingOnly = Set.of("TerminalRenderer.java", "WireScenarios.java");

        List<String> unaware = new ArrayList<>();
        for (Path file : everyJavaFile()) {
            String source = Files.readString(file);
            boolean asksAboutAStud = source.contains("terminal.pixel(")
                    || source.contains("terminal().pixel(")
                    || source.contains("Terminal.pixel(");
            if (!asksAboutAStud || placingOnly.contains(file.getFileName().toString())) {
                continue;
            }
            if (!source.contains("endsAt")) {
                unaware.add(file.getFileName() + " works out a terminal's pixel and never mentions "
                        + "endsAt, so it is deciding something about that stud on whether a wire "
                        + "touches it - and a run crossing a stud on its way past touches it");
            }
        }
        if (!unaware.isEmpty()) {
            fail(String.join("\n", unaware));
        }
    }

    /**
     * <strong>Every terminal sits in from the edge of its face.</strong>
     *
     * <p>Not a tidiness rule. {@code WireTrace.endsAt} decides whether a run is <em>landed</em> on
     * a stud or merely crossing it by counting that pixel's neighbours — and it can only see the
     * trace it is looking at, which lives on one block face. A run continuing across the seam onto
     * the next block's face is a different trace object, so a terminal on the very edge of a face
     * would count one neighbour too few and read as an end: every run passing over it would count
     * as landed, which is the bug the landing rule exists to remove (PLAN rule 43).
     *
     * <p>Every terminal in the game happens to sit at 4, 8 or 12 of 16, so the rule is sound
     * today — <strong>by a coincidence of the numbers, checked by nothing.</strong> This is the
     * check.
     */
    @Test
    void everyTerminalSitsInFromTheEdgeOfItsFace() throws IOException {
        // Four arguments or more, which is what tells a wire terminal from the airlock's
        // two-argument Terminal of the same name. Matching on "Kind." in the fourth argument
        // instead looked tighter and quietly skipped every site that passes the kind in a
        // variable - including Terminal.centre, the one that places most of them.
        Matcher declared = Pattern.compile(
                        "new (?:play\\.xponer\\.astronima\\.wire\\.)?Terminal\\(\\s*"
                                + "([^,()\\n]+),\\s*([^,()\\n]+),\\s*([^,()\\n]+),"
                                + "\\s*([^,()\\n]+)[,)]")
                .matcher("");

        List<String> edge = new ArrayList<>();
        int seen = 0;
        for (Path file : everyJavaFile()) {
            String source = Files.readString(file);
            declared.reset(source);
            while (declared.find()) {
                seen++;
                for (String coordinate : List.of(declared.group(2), declared.group(3))) {
                    int at = pixelValue(coordinate.trim());
                    if (at <= 0 || at >= 15) {
                        edge.add(file.getFileName() + " publishes a terminal at " + at
                                + " on its face, which is the edge - a run crossing it from the "
                                + "next block would read as landed on it, because a trace cannot "
                                + "see past its own face");
                    }
                }
            }
        }
        assertTrue(seen >= 5, "only " + seen + " terminal declarations found in the whole source "
                + "tree, so this scan has stopped reading them and is checking nothing");
        if (!edge.isEmpty()) {
            fail(String.join("\n", edge));
        }
    }

    /** A terminal's coordinate, whether it was written as a number or as one of the constants. */
    private static int pixelValue(String token) throws IOException {
        if (token.matches("\\d+")) {
            return Integer.parseInt(token);
        }
        String name = token.substring(token.lastIndexOf('.') + 1);
        Matcher constant = Pattern.compile("int " + name + " = (\\d+);")
                .matcher(Files.readString(WIRE.resolve("Terminated.java")));
        assertTrue(constant.find(), "a terminal is placed at " + token + ", which is declared "
                + "somewhere this test cannot read - so nothing knows whether it is on the edge "
                + "of its face");
        return Integer.parseInt(constant.group(1));
    }

    /** Every source file in the mod, because a terminal can be declared anywhere. */
    private static List<Path> everyJavaFile() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            return files.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }

    /**
     * Every label the machine strip publishes, as the <strong>words a player reads</strong>.
     *
     * <p>Resolved through the constants rather than collected as constant names. Two studs
     * declared as different constants holding the same string are two studs with one name, and
     * that is the failure this is looking for — a version of this test that compared the constant
     * names would have been satisfied by any two spellings of the same word.
     */
    private static List<String> stripLabels() throws IOException {
        String source = Files.readString(WIRE.resolve("Terminated.java"));
        int at = source.indexOf("static List<Terminal> machineStrip()");
        assertTrue(at > 0, "machineStrip is gone; the strip is published from somewhere new");
        String body = source.substring(at, source.indexOf("\n    }", at));

        List<String> found = new ArrayList<>();
        Matcher named = Pattern.compile("Terminal\\.Kind\\.\\w+,\\s*(\\w+)\\)").matcher(body);
        while (named.find()) {
            found.add(valueOf(source, named.group(1)));
        }
        return found;
    }

    /** What one of the strip's name constants actually says. */
    private static String valueOf(String source, String constant) {
        Matcher declared = Pattern.compile("String " + constant + " = \"([^\"]*)\";")
                .matcher(source);
        assertTrue(declared.find(), constant + " is used as a stud's name and declared nowhere, "
                + "so nothing here can tell what a player would read on that stud");
        return declared.group(1);
    }

    /** The names of the strip's signal outputs, as the constants that carry them. */
    private static List<String> outputConstants() throws IOException {
        String source = Files.readString(WIRE.resolve("Terminated.java"));
        int at = source.indexOf("static List<Terminal> machineStrip()");
        String body = source.substring(at, source.indexOf("\n    }", at));

        List<String> found = new ArrayList<>();
        Matcher named = Pattern.compile("Terminal\\.Kind\\.SIGNAL_OUT,\\s*(\\w+)\\)")
                .matcher(body);
        while (named.find()) {
            found.add(named.group(1));
        }
        return found;
    }

    /** Every block that publishes the shared machine strip. */
    private static List<Path> machineBlocks() throws IOException {
        try (Stream<Path> files = Files.list(BLOCKS)) {
            List<Path> found = new ArrayList<>();
            for (Path file : files.toList()) {
                if (file.toString().endsWith(".java")
                        && Files.readString(file).contains("Terminated.machineStrip()")) {
                    found.add(file);
                }
            }
            assertTrue(!found.isEmpty(), "no block publishes machineStrip any more, so this test "
                    + "is checking nothing at all");
            return found;
        }
    }
}
