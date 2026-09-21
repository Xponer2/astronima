package play.xponer.astronima.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import play.xponer.astronima.client.hud.Layout;

/**
 * Every declared layout in the mod, found by walking the tree rather than by being listed.
 *
 * <h2>Why it discovers rather than enumerates</h2>
 * There were nine hand-written overlap tests, one per picture, plus a tenth test whose whole job
 * was noticing when somebody forgot to write the eleventh. That is a list maintaining a list.
 *
 * <p>This walks {@code client/}, finds every class that declares a layout, loads it and checks it.
 * A panel added next month is covered the day it is written — which is what was actually asked
 * for: <em>"the test itself scans what it needs to check rather than having things added to it one
 * by one"</em>.
 *
 * <p>It can do this because a layout is Minecraft-free (rule 25). The view classes hold geometry
 * and arithmetic and nothing else, so a unit test can load them; the screens that draw them cannot
 * be loaded here and are covered by the source scan in {@code GuiTextTest} instead.
 */
class GuiLayoutTest {

    private static final Path CLIENT = Path.of("src/main/java/play/xponer/astronima/client");
    private static final String PACKAGE = "play.xponer.astronima.client";

    /** Every class in the client package that declares a {@code public static Layout plan()}. */
    private static List<Method> everyDeclaredLayout() throws IOException {
        List<Method> plans = new ArrayList<>();
        for (Path file : sources()) {
            if (!Files.readString(file).contains("public static Layout plan()")) {
                continue;
            }
            String relative = CLIENT.relativize(file).toString()
                    .replace(".java", "").replace('\\', '.').replace('/', '.');
            try {
                Method plan = Class.forName(PACKAGE + "." + relative).getMethod("plan");
                plans.add(plan);
            } catch (ReflectiveOperationException gone) {
                throw new AssertionError("found a plan() in " + file.getFileName()
                        + " that cannot be loaded: " + gone);
            }
        }
        return plans;
    }

    @Test
    void nothingInAnyPanelIsDrawnOnTopOfAnythingElse() throws Exception {
        List<String> broken = new ArrayList<>();
        for (Method plan : everyDeclaredLayout()) {
            Layout layout = (Layout) plan.invoke(null);
            if (!layout.faults().isEmpty()) {
                broken.add(plan.getDeclaringClass().getSimpleName() + ": " + layout.faults());
            }
        }
        assertTrue(broken.isEmpty(),
                "these panels draw over themselves or run off their own edge:\n"
                        + String.join("\n", broken));
    }

    /**
     * <strong>And there is something to find.</strong>
     *
     * <p>A discovering test that discovers nothing passes forever. If the scan stops matching —
     * because somebody renames {@code plan()}, or moves the views out of this package — the suite
     * would go quietly green over an unchecked mod, which is worse than the state before it
     * existed.
     */
    @Test
    void theScanActuallyFindsTheLayoutsThatExist() throws IOException {
        assertTrue(everyDeclaredLayout().size() >= 12,
                "the layout scan found " + everyDeclaredLayout().size() + " panels, which is "
                        + "fewer than the mod has - it has stopped matching and is now checking "
                        + "nothing while looking like it checks everything");
    }

    /**
     * <strong>Every box has a name worth reading in a failure.</strong>
     *
     * <p>The faults these tests print are box names. A layout full of {@code box1}, {@code box2}
     * would report a genuine collision in terms nobody can act on, and the next person would go
     * and read the drawing code to find out which two rectangles it meant.
     */
    @Test
    void everyBoxIsNamedAfterWhatItHolds() throws Exception {
        List<String> vague = new ArrayList<>();
        for (Method plan : everyDeclaredLayout()) {
            Layout layout = (Layout) plan.invoke(null);
            for (Layout.Box box : layout.boxes()) {
                if (box.name().isBlank() || box.name().length() < 3) {
                    vague.add(plan.getDeclaringClass().getSimpleName() + ": '" + box.name() + "'");
                }
            }
        }
        assertTrue(vague.isEmpty(),
                "these boxes have names that would tell nobody anything in a failure: " + vague);
    }

    /**
     * <strong>What a machine declares it draws is what it draws.</strong>
     *
     * <p>The panel reserves room for the inventory by asking {@code PanelLayout.MACHINE_ROWS} how
     * tall the tallest machine is. That table is written by hand, and <em>nothing compared it to
     * the drawing code</em> — so a machine that called {@code layout.row()} three times while its
     * entry said two would push its last line straight through the "Inventory" label, with every
     * test green. That is the shape of the reported <em>"buttons overlap the inventory"</em>, and
     * it had already happened once before: the retort's fourth gauge hung off the bottom of a
     * panel sized from a guess.
     *
     * <p>Counted by reading the source, and following the {@code drawXPicture} helpers, because
     * that is where the drawing moved to. A scan that read only the top-level method would be
     * inspecting the one place the code no longer is — which is a mistake this project has already
     * made once, in {@code ReadoutWiringTest}.
     */
    @Test
    void everyMachineDrawsTheNumberOfRowsItDeclares() throws IOException {
        String screen = Files.readString(Path.of(
                "src/main/java/play/xponer/astronima/client/screen/MachineBody.java"));
        List<String> wrong = new ArrayList<>();

        for (play.xponer.astronima.client.hud.PanelLayout.Rows declared
                : play.xponer.astronima.client.hud.PanelLayout.MACHINE_ROWS) {
            String body = reachable(screen, declared.machine(), declaredNames());
            if (body == null) {
                wrong.add(declared.machine() + " is declared but no such method is drawn");
                continue;
            }
            int rows = count(body, "layout.row()");
            int gauges = count(body, "layout.gaugeRow()");
            boolean gaps = body.contains("layout.gap(");

            if (rows != declared.rows() || gauges != declared.gauges()) {
                wrong.add(declared.machine() + " declares " + declared.rows() + " rows and "
                        + declared.gauges() + " gauges but draws " + rows + " and " + gauges);
            }
            if (gaps != (declared.extraPixels() > 0)) {
                wrong.add(declared.machine() + (gaps
                        ? " leaves a gap the table does not account for"
                        : " declares extra pixels it never uses"));
            }
        }
        assertTrue(wrong.isEmpty(),
                "the inventory's position is derived from this table, so a machine that draws "
                        + "more than it declares draws over the player's own slots:\n"
                        + String.join("\n", wrong));
    }

    /**
     * A readout method plus every private helper it reaches — but never another machine.
     *
     * <p>The first version followed every {@code drawSomething(} call, and the dispatcher calls
     * all seven machines, so it reported the dispatcher as drawing thirteen rows. That was the
     * scan walking the routing table rather than one machine's own drawing.
     */
    private static String reachable(String source, String method, List<String> machines) {
        String body = methodBody(source, method);
        if (body == null) {
            return null;
        }
        StringBuilder all = new StringBuilder(body);
        var call = java.util.regex.Pattern.compile("\\b(draw\\w+)\\(").matcher(body);
        while (call.find()) {
            String called = call.group(1);
            if (called.equals(method) || machines.contains(called)) {
                continue;
            }
            String helper = methodBody(source, called);
            if (helper != null) {
                all.append(helper);
            }
        }
        return all.toString();
    }

    private static List<String> declaredNames() {
        List<String> names = new ArrayList<>();
        for (var machine : play.xponer.astronima.client.hud.PanelLayout.MACHINE_ROWS) {
            names.add(machine.machine());
        }
        return names;
    }

    private static String methodBody(String source, String method) {
        int at = source.indexOf("private void " + method + "(");
        if (at < 0) {
            return null;
        }
        int open = source.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            if (source.charAt(i) == '{') {
                depth++;
            } else if (source.charAt(i) == '}' && --depth == 0) {
                return source.substring(open, i);
            }
        }
        return null;
    }

    private static int count(String text, String needle) {
        int found = 0;
        for (int at = text.indexOf(needle); at >= 0; at = text.indexOf(needle, at + 1)) {
            found++;
        }
        return found;
    }

    private static List<Path> sources() throws IOException {
        try (Stream<Path> walk = Files.walk(CLIENT)) {
            return walk.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }
}
