package play.xponer.astronima;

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
 * PLAN.md's architecture rules, as gates rather than as good intentions.
 *
 * <p>Rule 10 opens with <em>"rules recalled from memory are the ones that get quietly
 * dropped"</em>, and this file is the logical end of that sentence: a rule nothing checks is a
 * rule that will be broken on a tired afternoon and stay broken. Every rule below that can be
 * decided by reading the repository now is decided by reading the repository, on every
 * {@code ./gradlew build}.
 *
 * <h2>What is deliberately not here, and why</h2>
 * Most of the rules are about <em>judgement</em>, and a test that pretended to check judgement
 * would be worse than no test — it would be a green light on the thing it cannot see. Named
 * individually so the gap is a decision rather than an oversight:
 *
 * <table>
 *   <tr><td>2 — verify APIs against decompiled sources</td>
 *       <td>a research practice; nothing in the tree records whether it was followed</td></tr>
 *   <tr><td>10 — recheck, then decompose</td><td>about what happens before any code exists</td></tr>
 *   <tr><td>11 — test the player, not the number</td>
 *       <td>the difference is what the assertion <em>means</em>, which no parser can see</td></tr>
 *   <tr><td>14 — move the assertion, never drop it</td>
 *       <td>an absent assertion is invisible by construction</td></tr>
 *   <tr><td>16, 17, 18, 19</td>
 *       <td>each is a property of one algorithm's reasoning; they are guarded instead by the
 *           named scenarios PLAN lists under them, mutation-verified</td></tr>
 * </table>
 *
 * <p>Reads the tree as text, for the reason {@code CreativeTabCoverageTest} gives: registries
 * and a running game are not available at the moment these mistakes are made.
 */
class ArchitectureRulesTest {

    private static final Path MAIN = Path.of("src/main/java/play/xponer/astronima");
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path DESIGN = Path.of("design");

    // ------------------------------------------------------------------ rule 1

    /**
     * <strong>Rule 1 — sim first.</strong> Physics lives in {@code sim/}, and {@code sim/} does
     * not know Minecraft exists.
     *
     * <p>This is the load-bearing rule of the whole codebase: it is why the physics can be
     * tested under plain JUnit in milliseconds, why a model can be reasoned about without a
     * world, and why {@code design/*.md} can talk about kelvin and moles rather than about
     * block entities. One {@code import net.minecraft} inside {@code sim/} and the property is
     * gone for good — and nothing else would notice, because the code would still compile and
     * still run.
     */
    @Test
    void rule1_theSimPackageKnowsNothingAboutMinecraft() throws IOException {
        List<String> tainted = new ArrayList<>();
        for (Path file : javaUnder(MAIN.resolve("sim"))) {
            String source = Files.readString(file);
            Matcher imports = Pattern.compile("^import\\s+(net\\.minecraft|net\\.neoforged"
                    + "|com\\.mojang|top\\.theillusivec4)\\S*", Pattern.MULTILINE).matcher(source);
            if (imports.find()) {
                tainted.add(MAIN.relativize(file) + " imports " + imports.group(1));
            }
        }
        assertTrue(tainted.isEmpty(),
                "sim/ has to run without Minecraft — it is why the physics is testable at all,"
                        + " and one import ends that silently: " + tainted);
    }

    // ------------------------------------------------------------------ rule 3

    /**
     * <strong>Rule 3 — datagen owns JSON.</strong> Nothing datagen generates may also be
     * hand-written, or the two will disagree and the hand-written one will win silently.
     *
     * <p><strong>The failure is a duplicate, not a hand-written file.</strong> The first draft
     * of this test flagged every hand-authored JSON in the generated categories and was wrong
     * about all of them: the forged-tool recipes use a custom recipe type the vanilla builders
     * cannot express, and the glow stick's blockstate uses random rotation, which the variant
     * generator has no way to say. Datagen emits neither, so neither is a second source — they
     * are the only source, which is exactly what rule 3 wants.
     *
     * <p>What rule 3 actually forbids is <em>two</em> files for one thing, because the loader
     * takes one and says nothing about the other. So the check is for the same path existing on
     * both sides, which cannot be legitimate and cannot be argued about.
     */
    @Test
    void rule3_nothingIsBothGeneratedAndHandWritten() throws IOException {
        Path generated = Path.of("src/generated/resources");
        List<String> duplicated = new ArrayList<>();
        for (Path file : jsonUnder(RESOURCES)) {
            Path relative = RESOURCES.relativize(file);
            if (relative.toString().replace('\\', '/').contains("test_instance")) {
                continue; // hand-authored by the harness's own requirement (rule 20's table)
            }
            if (Files.exists(generated.resolve(relative))) {
                duplicated.add(relative.toString());
            }
        }
        assertTrue(duplicated.isEmpty(),
                "these exist BOTH hand-written and generated — the loader takes one and says"
                        + " nothing about the other, so edits to the losing copy vanish: "
                        + duplicated);
    }

    // ------------------------------------------------------------------ rule 5

    /**
     * <strong>Rule 5 — versioned saves.</strong> Every key a block entity writes is read back.
     *
     * <p>A field saved and never loaded is silent data loss: the world reloads, the machine
     * forgets, and the only symptom is a player saying it "reset itself". A field loaded and
     * never saved is the same bug from the other end. Nothing else in the build can see either,
     * because both compile and both run.
     */
    @Test
    void rule5_everySavedKeyIsLoadedBackAndViceVersa() throws IOException {
        List<String> mismatched = new ArrayList<>();
        for (Path file : javaUnder(MAIN.resolve("block/entity"))) {
            String source = Files.readString(file);
            Set<String> saved = keysIn(source, "saveAdditional",
                    "output\\.put\\w+\\(\"([a-z0-9_]+)\"");
            Set<String> loaded = keysIn(source, "loadAdditional",
                    "input\\.get\\w+\\(\"([a-z0-9_]+)\"");
            // Keys an older version of the machine wrote and this one only reads, to carry a
            // saved world forward. They go through a named door - legacyValue - so this guard can
            // tell a deliberate migration from the silent data loss it exists to catch. A comment
            // saying "this one is fine" would not be a guard (rule 33).
            Set<String> legacy = keysIn(source, "loadAdditional",
                    "legacyValue\\(input, \"([a-z0-9_]+)\"");
            for (String key : legacy) {
                if (saved.contains(key)) {
                    mismatched.add(file.getFileName() + " still writes \"" + key + "\" and reads it"
                            + " back as a legacy key, so the migration runs on data this same"
                            + " class just wrote - one of the two is wrong");
                }
            }
            if (saved.isEmpty() && loaded.isEmpty()) {
                continue;
            }
            for (String key : saved) {
                if (!loaded.contains(key)) {
                    mismatched.add(file.getFileName() + " saves \"" + key + "\" and never"
                            + " loads it");
                }
            }
            for (String key : loaded) {
                if (!saved.contains(key)) {
                    mismatched.add(file.getFileName() + " loads \"" + key + "\" and never"
                            + " saves it");
                }
            }
        }
        assertTrue(mismatched.isEmpty(),
                "these block entities lose or invent state across a reload, and nothing else in"
                        + " the build can see it: " + mismatched);
    }

    // ------------------------------------------------------------------ rule 9

    /**
     * <strong>Rule 9 — every stateful block is readable.</strong> A block entity that persists
     * something the player can act on must report itself: an indicator, or a menu.
     *
     * <p>The winnowing table shipped without one, and its entire lesson is <em>where you put
     * it</em> — unreadable from across the room. That produced rule 20's guard for machine
     * lamps; this is the same check for every block entity in the mod rather than for the four
     * that happened to be in a list.
     */
    @Test
    void rule9_everyStatefulBlockEntityReportsItself() throws IOException {
        String readings = Files.readString(MAIN.resolve("client/indicator/BlockReadings.java"));
        String menus = Files.readString(MAIN.resolve("registry/ModMenus.java"));

        List<String> mute = new ArrayList<>();
        for (Path file : javaUnder(MAIN.resolve("block/entity"))) {
            String name = file.getFileName().toString().replace(".java", "");
            String source = Files.readString(file);
            boolean persists = source.contains("saveAdditional") || source.contains("Container");
            if (!persists || EXEMPT_FROM_READOUT.contains(name)) {
                continue;
            }
            boolean readable = readings.contains(name) || menus.contains(name)
                    // A base class answering for its subclasses is the point of rule 20.
                    || subclassCovered(source, readings);
            if (!readable) {
                mute.add(name);
            }
        }
        assertTrue(mute.isEmpty(),
                "these block entities hold state a player can act on and expose it nowhere —"
                        + " no indicator, no menu. A block whose only readout is a debug command"
                        + " is not finished: " + mute);
    }

    /**
     * <strong>Rule 27 — a machine panel is sized by the machine that needs the most room.</strong>
     *
     * <p>Reported as <em>"text in the old machine screens clips and runs over other things"</em>,
     * and it did: the panel height was worked out from an <em>assumption</em> that the separator
     * was the worst case, with two text rows and two gauges. The retort draws four gauges and the
     * forge three, so their last rows went through the "Inventory" label and into the player's
     * slots.
     *
     * <p>{@code ProcessingMenu} already carried a comment saying this exact fault had been fixed.
     * It had been fixed for one machine. This reads the screen's own source and holds the declared
     * table to it, so the next machine to grow a row fails the build instead.
     */
    @Test
    void rule27_everyMachinePanelIsTallEnoughForItsOwnReadout() throws IOException {
        String screen = Files.readString(MAIN.resolve("client/screen/MachineBody.java"));
        List<String> wrong = new ArrayList<>();
        for (var declared : play.xponer.astronima.client.hud.PanelLayout.MACHINE_ROWS) {
            String body = bodyOf(screen, declared.machine());
            if (body == null) {
                wrong.add(declared.machine() + " is declared and no longer exists");
                continue;
            }
            int rows = count(body, "layout.row()");
            int gauges = count(body, "layout.gaugeRow()");
            int gaps = count(body, "layout.gap(");
            if ((declared.extraPixels() > 0) != (gaps > 0)) {
                wrong.add(declared.machine() + (gaps > 0
                        ? " books space the table does not know about"
                        : " is credited with space it never books"));
                continue;
            }
            if (rows != declared.rows() || gauges != declared.gauges()) {
                wrong.add(declared.machine() + " draws " + rows + " rows and " + gauges
                        + " gauges, and the table says " + declared.rows() + " and "
                        + declared.gauges());
            }
        }
        assertTrue(wrong.isEmpty(),
                "these machines draw more than the panel was sized for, so their last rows land on"
                        + " the inventory label and the slots under it: " + wrong);
    }

    /** The body of a method, by brace matching — enough for counting calls in it. */
    private static String bodyOf(String source, String method) {
        int at = source.indexOf(method + "(GuiGraphicsExtractor");
        if (at < 0) {
            return null;
        }
        int open = source.indexOf('{', at);
        int depth = 1;
        int i = open + 1;
        while (depth > 0 && i < source.length()) {
            if (source.charAt(i) == '{') {
                depth++;
            } else if (source.charAt(i) == '}') {
                depth--;
            }
            i++;
        }
        return source.substring(open, i);
    }

    private static int count(String body, String needle) {
        int found = 0;
        int at = 0;
        while ((at = body.indexOf(needle, at)) >= 0) {
            found++;
            at += needle.length();
        }
        return found;
    }

    // ------------------------------------------------------------------ rule 26

    /**
     * <strong>Rule 26 — saving is not sending.</strong> Every block entity with a gauge extends the
     * one class that gets that gauge to the client.
     *
     * <p>Rule 9's guard asks whether a block entity <em>appears in</em> {@code BlockReadings}, and
     * passed for the whole of this mod's life while <strong>not one machine synced anything</strong>
     * — so every lamp and every crosshair readout was drawing a default value dressed up as a
     * measurement, and a solar array in full daylight reported {@code no sun}.
     *
     * <p>A source-level question cannot see whether a number arrives, so this is the narrower claim
     * that the delivery mechanism is in place. The scenarios cover the other half by reading a lamp
     * out of the packet the server actually sends.
     */
    @Test
    void rule26_everyBlockWithAGaugeCanSendIt() throws IOException {
        String readings = Files.readString(MAIN.resolve("client/indicator/BlockReadings.java"));
        int decides = readings.indexOf("public static @Nullable Reading of(");
        assertTrue(decides > 0, "BlockReadings no longer has the computation this guard reads");
        String decision = readings.substring(decides);

        List<String> mute = new ArrayList<>();
        for (Path file : javaUnder(MAIN.resolve("block/entity"))) {
            String name = file.getFileName().toString().replace(".java", "");
            if (name.equals("ReadableBlockEntity")) {
                continue;
            }
            String source = Files.readString(file);
            if (!decision.contains(name + " ") && !subclassCovered(source, decision)) {
                continue;
            }
            if (!source.contains("extends ReadableBlockEntity") && !subclassOfReadable(source)) {
                mute.add(name);
            }
        }
        assertTrue(mute.isEmpty(),
                "these blocks have a gauge whose value never leaves the server, so the player is"
                        + " shown a default value dressed up as a measurement - extend"
                        + " ReadableBlockEntity: " + mute);
    }

    /** Whether this class inherits the sync through a base class that has it. */
    private boolean subclassOfReadable(String source) throws IOException {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("class \\w+ extends (\\w*BlockEntity)").matcher(source);
        while (matcher.find()) {
            Path parent = MAIN.resolve("block/entity/" + matcher.group(1) + ".java");
            if (Files.exists(parent)
                    && Files.readString(parent).contains("extends ReadableBlockEntity")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Design documents that predate rule 12, carrying the debt openly.
     *
     * <p>Rules 11 and 12 are marked NEW in PLAN for a reason: they were written after these
     * documents were. Backfilling ten invented test plans would be theatre — a fabricated plan
     * is worse than an absent one, because it looks like the work was done. So the debt is
     * listed instead, and <strong>no new document may join this list</strong>: anything written
     * from here on fails until it carries both artefacts.
     */
    private static final Set<String> PREDATE_RULE_12 = Set.of(
            "breathing.md", "indicators.md", "machine-io.md", "machines.md", "ores.md",
            "plumbing-rebuild.md", "plumbing.md", "progression.md", "suit.md",
            "tool-wear.md", "tools.md");

    /** Block entities with nothing a player acts on, each with the reason. */
    private static final Set<String> EXEMPT_FROM_READOUT = Set.of(
            // Storage: what is in it is visible by opening it, which is the readout.
            "CargoCrateBlockEntity",
            // Its whole state is the block model — open or shut — which is the indicator.
            "PurgeValveBlockEntity",
            // Pure network plumbing with no state of its own; the run is read with a wrench.
            "GasPipeBlockEntity", "GasPortBlockEntity",
            // Its whole state is "what it is aimed at," and riding it shows the exact true
            // direction directly and completely — a richer, more honest readout than a lamp or
            // tooltip approximating it could ever give (design/astra-telescope.md §9).
            "TelescopeBlockEntity",
            // Its own real screen (StorageTerminalUiHolder) IS the readout: every live entry, name
            // and real total, is exactly what opening it shows - the same "visible by opening
            // it" reasoning CargoCrateBlockEntity already gets, not a debug-command-only gap
            // (design/data-cells.md §12).
            "StorageTerminalBlockEntity");

    private static boolean subclassCovered(String source, String readings) {
        Matcher extends_ = Pattern.compile("extends\\s+(\\w+BlockEntity)").matcher(source);
        return extends_.find() && readings.contains(extends_.group(1));
    }

    // ------------------------------------------------------------------ rule 12

    /**
     * <strong>Rule 12 — plan the test, then prove it can fail.</strong> Every design document
     * carries both artefacts the rule demands: a written test plan, and a record of the
     * mutations that were run against it.
     *
     * <p>Checked because both are the first things to be skipped under time pressure, and both
     * are invisible afterwards — a phase with no mutation record looks exactly like a phase
     * whose mutations all passed.
     *
     * <p>Two kinds of file in {@code design/} are not design documents and are skipped by what
     * they say about themselves rather than by name. <strong>{@code README.md} is the generated
     * index</strong> ({@code tools/design_index.py}) — it passed this guard for a while by pure
     * accident, because one indexed document happens to be titled "Test Plan" and another's status
     * happens to contain "mutation-verified", so a reworded row would have started failing a rule
     * about a document the index does not contain. And <strong>a document whose own status says
     * {@code superseded}</strong> describes a design nobody will build; backfilling a test plan
     * for it would be exactly the fabricated artefact {@link #PREDATE_RULE_12} refuses.
     */
    @Test
    void rule12_everyDesignDocumentPlansItsTestsAndRecordsItsMutations() throws IOException {
        List<String> incomplete = new ArrayList<>();
        for (Path doc : Files.list(DESIGN).filter(p -> p.toString().endsWith(".md")).toList()) {
            if (PREDATE_RULE_12.contains(doc.getFileName().toString())
                    || doc.getFileName().toString().equals("README.md")) {
                continue;
            }
            String text = Files.readString(doc).toLowerCase();
            if (text.lines().anyMatch(line -> line.startsWith("status:")
                    && line.contains("superseded"))) {
                continue;
            }
            if (!text.contains("test plan")) {
                incomplete.add(doc.getFileName() + " has no test plan");
            }
            if (!text.contains("mutation")) {
                incomplete.add(doc.getFileName() + " records no mutations");
            }
        }
        assertTrue(incomplete.isEmpty(),
                "rule 12 wants the plan written before the tests and the mutations recorded"
                        + " after; a phase with neither looks identical to a phase that did"
                        + " both: " + incomplete);
    }

    // ------------------------------------------------------------------ rule 13

    /**
     * <strong>Rule 13 — a feature is done when its consumer exists.</strong> Every model in
     * {@code sim/} is used by something outside its own package.
     *
     * <p>This mod has shipped a valve assertion reading a number nothing consumed, an indicator
     * method nothing called, and a heat balance that sat unwired for a phase. The generalised
     * form of all three is one question: <em>does anything actually ask this?</em>
     */
    @Test
    void rule13_everySimModelHasAConsumerOutsideItsPackage() throws IOException {
        String world = concatenated(javaUnder(MAIN), MAIN.resolve("sim"));
        List<String> unconsulted = new ArrayList<>();
        for (Path file : javaUnder(MAIN.resolve("sim"))) {
            String name = file.getFileName().toString().replace(".java", "");
            // A whole identifier, not a substring. This asked whether the name appeared anywhere
            // at all, so a brand-new unwired `Calibration` passed because `RegulatorCalibration`
            // is mentioned in a screen — a different class, in a different package, doing a
            // different job. The guard the project leans on hardest was answering the wrong
            // question for any model whose name ends another one.
            if (!java.util.regex.Pattern.compile("\\b" + java.util.regex.Pattern.quote(name) + "\\b")
                    .matcher(world).find()) {
                unconsulted.add(name);
            }
        }
        assertTrue(unconsulted.isEmpty(),
                "these models are written and tested and nothing in the game consults them, so"
                        + " no player will ever meet them — delete them or wire them: "
                        + unconsulted);
    }

    // ------------------------------------------------------------------ rule 21

    /**
     * <strong>Rule 21 — a gametest that builds outside its own area tests someone else's
     * world.</strong> Every scenario reserves a margin.
     *
     * <p>The field is {@code padding} and it defaults to <strong>zero</strong>, which packs
     * every test flush against its neighbours. That default cost an hour and three wrong
     * diagnoses once, and then reappeared months later when four green scenarios went red after
     * nothing but a rename — the rename changed the ids, the ids changed the placement order,
     * and the placement order changed who was standing next door.
     */
    @Test
    void rule21_everyGametestReservesItsOwnGround() throws IOException {
        Path dir = RESOURCES.resolve("data/astronima/test_instance");
        List<String> unpadded = new ArrayList<>();
        for (Path file : jsonUnder(dir)) {
            String json = Files.readString(file);
            Matcher padding = Pattern.compile("\"padding\"\\s*:\\s*(\\d+)").matcher(json);
            if (!padding.find() || Integer.parseInt(padding.group(1)) < 4) {
                unpadded.add(file.getFileName().toString());
            }
        }
        assertTrue(unpadded.isEmpty(),
                "these gametests sit flush against their neighbours, so anything they build"
                        + " near their own edge is somebody else's world — and the failure will"
                        + " look like a bug in the feature: " + unpadded);
    }

    // ------------------------------------------------------------------ rule 136

    /**
     * <strong>Rule 136 — a holder's {@code ContainerData} does nothing until something calls
     * {@code addDataSlots}.</strong> Every {@code menu/*UiHolder.java} that declares a
     * {@code ContainerData} field must route its {@code createMenu()} through a real
     * {@code ModularUIContainerMenu} subclass whose constructor calls
     * {@code addDataSlots(holder.data())} — the bare shared class never calls it (rule 135).
     *
     * <p>Rule 135 found this for five holders at once and fixed only one; rule 136 closed the
     * other four by hand. Neither rule left a guard behind — only a live client could have
     * caught the original bug, and this environment cannot launch one. This is the guard that was
     * missing: a sixth holder built the same way, with the same missing line, passes every other
     * gate in this file and still reads a permanently frozen zero on a real client. Reading source
     * cannot prove a value reaches the wire, but it can prove the one call that makes that
     * possible is actually there — the same narrower claim rule 26 already makes for a block
     * entity's own gauge.
     */
    @Test
    void rule136_everyHoldersContainerDataActuallyReachesTheClient() throws IOException {
        List<String> broken = new ArrayList<>();
        for (Path file : javaUnder(MAIN.resolve("menu"))) {
            String name = file.getFileName().toString().replace(".java", "");
            if (!name.endsWith("UiHolder")) {
                continue;
            }
            String source = Files.readString(file);
            if (!source.contains("ContainerData data;")) {
                continue; // no synced ContainerData at all - nothing for this rule to check
            }
            Matcher menuCtor = Pattern
                    .compile("createMenu\\([^)]*\\)\\s*\\{\\s*return new (\\w+)\\(")
                    .matcher(source);
            if (!menuCtor.find()) {
                broken.add(name + " - createMenu() doesn't match the expected \"return new"
                        + " X(...)\" shape this guard reads");
                continue;
            }
            String menuClass = menuCtor.group(1);
            if (menuClass.equals("ModularUIContainerMenu")) {
                broken.add(name + " builds a ContainerData but createMenu() constructs the bare"
                        + " ModularUIContainerMenu, which never calls addDataSlots");
                continue;
            }
            Path menuFile = MAIN.resolve("menu/" + menuClass + ".java");
            if (!Files.exists(menuFile) || !Files.readString(menuFile).contains("addDataSlots(")) {
                broken.add(name + " routes through " + menuClass + ", which never calls"
                        + " addDataSlots - the ContainerData still never reaches the client");
            }
        }
        assertTrue(broken.isEmpty(),
                "these holders build a ContainerData that will read a permanently frozen zero on"
                        + " a real client, the exact bug rule 135/136 fixed: " + broken);
    }

    /** The debt list must not outlive the documents it excuses. */
    @Test
    void rule12_theLegacyDesignListHasNoStaleEntries() throws IOException {
        List<String> ghosts = new ArrayList<>();
        for (String name : PREDATE_RULE_12) {
            if (!Files.exists(DESIGN.resolve(name))) {
                ghosts.add(name);
            }
        }
        assertTrue(ghosts.isEmpty(),
                "these are excused from carrying a test plan and no longer exist: " + ghosts);
    }

    /** And the rules themselves must still be where this file says they are. */
    @Test
    void thePlanStillHasTheRulesThisFileClaimsToGuard() throws IOException {
        String plan = Files.readString(Path.of("PLAN.md"));
        List<String> missing = new ArrayList<>();
        for (int rule : new int[] {1, 3, 5, 9, 12, 13, 21}) {
            if (!Pattern.compile("^" + rule + "\\. \\*\\*", Pattern.MULTILINE)
                    .matcher(plan).find()) {
                missing.add("rule " + rule);
            }
        }
        assertTrue(missing.isEmpty(),
                "this file guards rules that PLAN.md no longer numbers that way, so the guards"
                        + " and the rules have come apart: " + missing);
    }

    // ------------------------------------------------------------------ plumbing

    private static List<Path> javaUnder(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (var files = Files.walk(root)) {
            return files.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    private static List<Path> jsonUnder(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (var files = Files.walk(root)) {
            return files.filter(p -> p.toString().endsWith(".json")).toList();
        }
    }

    /** Every source under {@code root} except those inside {@code excluded}, as one string. */
    private static String concatenated(List<Path> files, Path excluded) throws IOException {
        StringBuilder all = new StringBuilder();
        for (Path file : files) {
            if (file.startsWith(excluded)) {
                continue;
            }
            all.append(code(Files.readString(file))).append('\n');
        }
        return all.toString();
    }

    /**
     * A file with its prose removed: no string literals, no comments.
     *
     * <p>Rule 13 asks whether anything <em>consults</em> a model. It was asking whether the name
     * appeared anywhere in the source text at all — so a brand-new, entirely unwired
     * {@code Calibration} passed because the language provider contains the English words
     * "Calibration held" for a suit-repair hint. A guard that a UI string can satisfy is not
     * checking what it says it checks, and this is the guard the project leans on hardest.
     */
    private static String code(String source) {
        return source
                .replaceAll("(?s)/\\*.*?\\*/", " ")
                .replaceAll("(?m)//.*$", " ")
                .replaceAll("\"(\\\\.|[^\"\\\\])*\"", "\"\"");
    }

    /** Keys matched by {@code pattern} inside the method named {@code method}. */
    private static Set<String> keysIn(String source, String method, String pattern) {
        int start = source.indexOf(method + "(");
        if (start < 0) {
            return Set.of();
        }
        int end = source.indexOf("\n    }", start);
        String body = end < 0 ? source.substring(start) : source.substring(start, end);
        Set<String> keys = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile(pattern).matcher(body);
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
        return keys;
    }
}
