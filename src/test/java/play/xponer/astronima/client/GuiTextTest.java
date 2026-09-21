package play.xponer.astronima.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * No text is drawn without a width to fit inside.
 *
 * <h2>Why this is a scan and not a list</h2>
 * Reported as <em>"in every machine interface the text either runs into itself or gets cut off"</em>,
 * and the code agreed everywhere at once. {@code WrappedText}'s own javadoc had already recorded
 * the shape of it — <em>"the same bug has now been fixed three times in three places, each time by
 * hand, each time only where it had been noticed"</em> — and then it was fixed a fourth, fifth and
 * sixth time the same way.
 *
 * <p>Fixing the places somebody noticed is what produced this. So the check is not a list of
 * screens: it <strong>walks the whole client package, plus {@code compat/jei}</strong>, and refuses
 * a raw text draw wherever it finds one. A screen added next month is covered the day it is
 * written, without anybody remembering to add it here.
 *
 * <p>{@code compat/jei} is walked too, and not folded into {@code client} itself, because the two
 * packages are not the same kind of place: a JEI recipe category draws with the exact same
 * {@code GuiGraphicsExtractor} a screen does, on a page whose text is the machine's own generated
 * prose rather than a hand-written label — so it can run long in exactly the way a fixed label
 * cannot, and until this scan reached it a raw text draw in a JEI page was invisible to every test
 * in the suite.
 *
 * <p>The rule it enforces: <strong>drawing text is only allowed through a helper that takes a
 * width.</strong> Minecraft's font is variable width, so the only way to know where a line ends is
 * to ask the font — and code that draws a sentence without asking is one translation away from
 * spilling over an edge. Which is exactly what happened: the interface is fine in English.
 */
class GuiTextTest {

    private static final Path CLIENT = Path.of("src/main/java/play/xponer/astronima/client");

    /** JEI's own pages draw with the same {@code GuiGraphicsExtractor} a screen does — see the
     *  class javadoc for why this is a second root rather than folded into {@code client}. */
    private static final Path COMPAT_JEI = Path.of("src/main/java/play/xponer/astronima/compat/jei");

    /**
     * The only files allowed to put text on the screen themselves.
     *
     * <p>Kept deliberately tiny. Each of these is a helper whose whole job is fitting text into a
     * width, and every one of them is unit-tested for that. Anything else calling the raw draw is
     * a place that has decided its string is short enough, which is a decision nobody can keep
     * making correctly across two languages.
     */
    private static final List<String> TEXT_HELPERS = List.of(
            "WrappedText.java", "MachineFrame.java");

    @Test
    void nothingDrawsTextWithoutGoingThroughAHelperThatTakesAWidth() throws IOException {
        List<String> raw = new ArrayList<>();
        for (Path file : javaFiles()) {
            if (TEXT_HELPERS.contains(file.getFileName().toString())) {
                continue;
            }
            String source = Files.readString(file);
            int count = countOf(source, "graphics.text(");
            if (count > 0) {
                raw.add(file.getFileName() + ": " + count + " raw text draw"
                        + (count == 1 ? "" : "s"));
            }
        }
        assertTrue(raw.isEmpty(),
                "these draw text with no width to fit it into, so it runs off the panel the "
                        + "first time a string is long or a language is not English:\n"
                        + String.join("\n", raw));
    }

    /**
     * <strong>And the helpers actually take a width.</strong>
     *
     * <p>Without this the rule above is satisfiable by routing everything through a helper that
     * ignores the problem — which is what {@code MachineFrame.label} and {@code value} did for
     * their whole lives: they took an x, a y and a colour, and nothing else. Every machine panel
     * in the mod was drawing unbounded text through a function that looked like it was in charge
     * of layout.
     */
    @Test
    void everyTextHelperTakesTheWidthItIsSupposedToFitInto() throws IOException {
        List<String> unbounded = new ArrayList<>();
        for (Path file : javaFiles()) {
            if (!TEXT_HELPERS.contains(file.getFileName().toString())) {
                continue;
            }
            for (String signature : signaturesIn(Files.readString(file))) {
                if (signature.contains("GuiGraphicsExtractor") && signature.contains("Font")
                        && !signature.contains("Width") && !signature.contains("width")) {
                    unbounded.add(file.getFileName() + ": " + signature.trim());
                }
            }
        }
        assertTrue(unbounded.isEmpty(),
                "these draw text but never ask how much room they have:\n"
                        + String.join("\n", unbounded));
    }

    /**
     * <strong>Drawing a control, hit-testing it and reading its value all use the same box.</strong>
     *
     * <p>Three pieces of arithmetic that must agree. They were three literals, and when the control
     * moved into each machine's picture two of them followed and the third did not — so the bar was
     * 56 pixels wide and the mouse mapping still divided by 160. The knob moved at a third of the
     * hand, which is what <em>"the dial does not answer the cursor"</em> is.
     *
     * <p>Checked structurally because the alternative is a mouse and an eye: nothing about the
     * wrong version fails to compile, and nothing about it looks wrong in the source.
     */
    @Test
    void theControlIsDrawnGrabbedAndReadFromOneBox() throws IOException {
        String screen = Files.readString(Path.of(
                "src/main/java/play/xponer/astronima/client/screen/MachineBody.java"));
        List<String> loose = new ArrayList<>();
        for (String method : List.of("drawControl", "overDial", "updateDragPreview")) {
            String body = bodyOf(screen, method);
            if (body == null) {
                loose.add(method + " is gone - the control's arithmetic has moved somewhere "
                        + "this check cannot see");
            } else if (!body.contains("controlBox()")) {
                loose.add(method + " does not read controlBox(), so it can disagree with the "
                        + "other two about where the control is");
            } else if (!body.contains("box.x()") || !body.contains("box.width()")) {
                // Merely fetching the box is not using it. A mutation that put the old constant
                // width back walked straight through the first check, because the unused line
                // declaring the box was still sitting there above it.
                loose.add(method + " fetches the control box and then does not use both its x and "
                        + "its width - which is how the bar ends up drawn at one size and read at "
                        + "another");
            }
        }
        assertTrue(loose.isEmpty(), String.join("\n", loose));
    }

    /**
     * <strong>No screen types its inventory label position in by hand.</strong>
     *
     * <p>The synthesiser's rows were moved down to stop them being drawn on the player's slots,
     * and the label stayed at the number it had always been — so the word "Inventory" was then
     * printed across the drug list instead. A fourth literal, left behind by exactly the mistake
     * the other three had just been fixed for.
     */
    @Test
    void everyScreenTakesItsInventoryLabelFromItsDeclaredLayout() throws IOException {
        List<String> typed = new ArrayList<>();
        for (Path file : javaFiles()) {
            for (String line : Files.readString(file).lines().toList()) {
                if (line.contains("inventoryLabelY =") && line.matches(".*=\\s*\\d+;.*")) {
                    typed.add(file.getFileName() + ": " + line.trim());
                }
            }
        }
        assertTrue(typed.isEmpty(),
                "these type the label position in rather than reading it from the layout that "
                        + "decides where the content above it ends:\n" + String.join("\n", typed));
    }

    /**
     * <strong>No floating readout works out its own position any more.</strong>
     *
     * <p>Every one of them used to centre itself on the screen with literals, and the two that
     * collided settled it by one of them refusing to draw — which is how looking at a machine with
     * a run on it lost the machine's data. Positions come from the HUD module now, and a panel
     * that goes back to measuring the window is a panel that can land on another one again.
     *
     * <p>Machine screens are exempt: they are containers with a fixed panel, positioned by
     * Minecraft itself, and they have their own declared layouts.
     */
    @Test
    void noFloatingReadoutCentresItselfOnTheScreen() throws IOException {
        List<String> offenders = new ArrayList<>();
        for (Path file : javaFiles()) {
            if (file.toString().contains("screen") || file.toString().contains("hud")) {
                continue;
            }
            String source = Files.readString(file);
            // Told apart structurally rather than by a list. A readout that reads the crosshair
            // appears because of what the player is pointing at, so two of them can want the same
            // place at the same moment - those must go through the module. A breath gauge or a
            // suit strip is furniture: it is always there, at a fixed spot, like the hotbar, and
            // nothing else ever contends for it.
            if (!source.contains("hitResult")) {
                continue;
            }
            // Whole statements, not lines. Handing the screen size TO the module is the correct
            // use of it, and those calls run over three lines - so a line-by-line check flagged
            // the two files that had just been fixed.
            String withoutModuleCalls = source
                    .replaceAll("(?s)HudPanels\\.place\\(.*?\\);", "")
                    .replaceAll("(?s)= seat\\(.*?\\);", "")
                    .replaceAll("(?s)return .*?seat\\(.*?\\);", "");
            for (String line : withoutModuleCalls.lines().toList()) {
                if (line.contains("guiWidth()") || line.contains("guiHeight()")) {
                    offenders.add(file.getFileName() + ": " + line.trim());
                }
            }
        }
        assertTrue(offenders.isEmpty(),
                "these place themselves rather than asking the HUD module, so two of them can "
                        + "land on each other again:\n" + String.join("\n", offenders));
    }

    /**
     * <strong>Every overlay either asks the module for a place or holds the one it takes.</strong>
     *
     * <p>Two ways to be part of the layout and no third. A readout that appears where the player
     * is pointing bids for a place; a fixed gauge — the oxygen strip, the analyzer panel, the suit
     * board — holds the rectangle it draws on, so a pop-up steps around it instead of landing on
     * the one number a player checks by reflex.
     *
     * <p>Discovered by walking the package rather than listed: an overlay added next month is
     * covered the day it is written. The first version of this work wired two of the four fixed
     * gauges and nothing noticed the other two, which is exactly what this refuses.
     */
    @Test
    void everyOverlayEitherAsksForAPlaceOrHoldsTheOneItTakes() throws IOException {
        List<String> silent = new ArrayList<>();
        for (Path file : javaFiles()) {
            String source = Files.readString(file);
            if (!source.contains("RegisterGuiLayersEvent")) {
                continue;
            }
            if (!source.contains("HudPanels.reserve") && !source.contains("HudPanels.place")
                    && !source.contains("seat(")) {
                silent.add(file.getFileName().toString());
            }
        }
        assertTrue(silent.isEmpty(),
                "these draw over the screen without telling the placement module, so a pop-up "
                        + "readout can be laid straight on top of them:\n"
                        + String.join("\n", silent));
    }

    /**
     * <strong>A screen that owns a real widget draws it last, not first.</strong>
     *
     * <p>Reported as <em>"поле с вводом то есть но визуально нету"</em> — the circuit editor's
     * rename box was registered with {@code addRenderableWidget}, and
     * {@code super.extractRenderState} (whose whole job is drawing every registered widget) ran
     * <em>before</em> the panel's own background fill, so the box was extracted and then
     * immediately painted over. Every other screen in the mod calls
     * {@code super.extractRenderState} first with no ill effect, because none of them register a
     * widget — {@code renderables} is empty, so the call draws nothing. The moment a screen has a
     * real widget, "call super first" and "draw the background after" become the same mistake.
     */
    @Test
    void aScreenThatOwnsAWidgetDrawsItAfterItsOwnBackground() throws IOException {
        List<String> buried = new ArrayList<>();
        for (Path file : javaFiles()) {
            String source = Files.readString(file);
            if (!source.contains("addRenderableWidget(")) {
                continue;
            }
            String body = publicBodyOf(source, "extractRenderState");
            if (body == null) {
                continue; // uses the vanilla default, which only ever draws the widgets
            }
            int superAt = body.indexOf("super.extractRenderState(");
            if (superAt < 0) {
                continue;
            }
            int firstFill = firstOf(body, "graphics.fill(", "MachineFrame.panel(");
            if (firstFill < 0 || superAt < firstFill) {
                buried.add(file.getFileName() + ": calls super.extractRenderState() before its "
                        + "own background is drawn, so the widget gets painted over");
            }
        }
        assertTrue(buried.isEmpty(), String.join("\n", buried));
    }

    /**
     * <strong>And there is a screen to find.</strong> Mirrors {@code GuiLayoutTest}'s own guard
     * against a discovering test that discovers nothing and goes quietly green forever.
     */
    @Test
    void theWidgetOrderingScanActuallyFindsAScreenWithAWidget() throws IOException {
        int count = 0;
        for (Path file : javaFiles()) {
            if (Files.readString(file).contains("addRenderableWidget(")) {
                count++;
            }
        }
        assertTrue(count >= 1, "no screen registers a widget any more, so "
                + "aScreenThatOwnsAWidgetDrawsItAfterItsOwnBackground is now checking nothing");
    }

    private static int firstOf(String body, String... needles) {
        int best = -1;
        for (String needle : needles) {
            int at = body.indexOf(needle);
            if (at >= 0 && (best < 0 || at < best)) {
                best = at;
            }
        }
        return best;
    }

    private static String publicBodyOf(String source, String method) {
        var declaration = java.util.regex.Pattern.compile("public void " + method + "\\(")
                .matcher(source);
        if (!declaration.find()) {
            return null;
        }
        int at = declaration.start();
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

    private static String bodyOf(String source, String method) {
        // The declaration, not the first call site. Searching for " name(" found
        // "drawControl(graphics, ...)" where it is invoked and then read the body of whatever
        // method that call happened to be inside - which reported two false failures and would
        // have reported a false pass just as easily.
        var declaration = java.util.regex.Pattern.compile("private \\w+ " + method + "\\(")
                .matcher(source);
        if (!declaration.find()) {
            return null;
        }
        int at = declaration.start();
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

    private static List<String> signaturesIn(String source) {
        List<String> found = new ArrayList<>();
        var matcher = java.util.regex.Pattern.compile(
                        "public static [\\w<>\\[\\]]+ \\w+\\(([^)]*)\\)", java.util.regex.Pattern.DOTALL)
                .matcher(source);
        while (matcher.find()) {
            found.add(matcher.group(0).replaceAll("\\s+", " "));
        }
        return found;
    }

    private static int countOf(String source, String needle) {
        int count = 0;
        for (int at = source.indexOf(needle); at >= 0; at = source.indexOf(needle, at + 1)) {
            count++;
        }
        return count;
    }

    private static List<Path> javaFiles() throws IOException {
        List<Path> files = new ArrayList<>();
        for (Path root : List.of(CLIENT, COMPAT_JEI)) {
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(path -> path.toString().endsWith(".java")).forEach(files::add);
            }
        }
        return files;
    }
}
