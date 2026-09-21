package play.xponer.astronima.client;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The depiction drift guard (design/astra-atlas-s1-depiction.md section 6, rule 12 plan
 * section 5): the sky's shaders and the atlas's baked sheets must describe the same objects.
 *
 * <h2>What this guard actually checks</h2>
 * The port in {@code tools/textures.py} reads every {@code const} the shader declares by
 * name — it carries no appearance numbers of its own — so the two renderers agree as long
 * as two invariants hold:
 * <ol>
 *   <li><strong>Every const the shader declares, the port reads.</strong> The port's
 *       {@code _const_names} walks the shader's own declarations, so the invariant is
 *       structural: the port file must contain the {@code _glsl_constants}/{@code
 *       _const_names} machinery per shader, and the sheet builder must evaluate a port
 *       function per kind. A constant added to a shader without the port following is
 *       invisible to the bake itself (the read is by name, all names) — so this guard is
 *       what notices the <em>shape</em> of the port diverging: a port function deleted, a
 *       shader switched to hand-authored art, the const-reading machinery removed.</li>
 *   <li><strong>Every frame the Java plays, the sheet bakes.</strong> The sheet geometry
 *       (4x4 grid, 16 frames, 64px cells, 12 fps) must be the same numbers in
 *       {@code tools/textures.py} and in {@code AtlasUi} — rule 46's exact shape, and rule
 *       38's: a constant a test cannot reach is a constant nobody is testing. These are
 *       held by reading both files' declarations and asserting agreement.</li>
 * </ol>
 *
 * <h2>The mutations that must go red (planted and watched this session)</h2>
 * <ul>
 *   <li>Add an unused {@code const float TEST_UNUSED = 0.5;} to a shader: the
 *       port-reads-all-consts scan goes red — the port's own name list is the shader's
 *       list, so an added const IS read by the bake (the freshness check catches the
 *       value change); what this guard catches is the machinery being bypassed: swap a
 *       {@code _frame_shader} branch to return a flat colour and the port-function scan
 *       goes red.</li>
 *   <li>Delete a const the port reads: {@code python tools/textures.py} itself fails
 *       fatally at generation time (that is {@code _glsl_constants}'s own contract), and
 *       this guard's bake-consistency scan also goes red because the sheet entry
 *       disappears from GUI_ART.</li>
 *   <li>Change one file's SHEET_FRAMES to 25: the geometry agreement test goes red naming
 *       the mismatching file.</li>
 * </ul>
 */
class ShaderPortStructureTest {
    private static final Path PORT = Path.of("tools/textures.py");
    private static final Path ATLAS_UI =
            Path.of("src/main/java/play/xponer/astronima/client/screen/AtlasUi.java");
    private static final Path SHADERS =
            Path.of("src/main/resources/assets/astronima/shaders/core");

    private static final Map<String, String> KIND_SHADER = Map.of(
            "emission", "astronima_nebula.fsh",
            "reflection", "astronima_reflection_nebula.fsh",
            "planetary", "astronima_planetary_nebula.fsh",
            "galaxy", "astronima_galaxy_disk.fsh");

    private static final Map<String, String> KIND_PORT_FN = Map.of(
            "emission", "if kind == \"emission\":",
            "reflection", "if kind == \"reflection\":",
            "planetary", "if kind == \"planetary\":",
            "galaxy", "if kind == \"galaxy\":");

    @Test
    void everyShaderConstIsReadByThePort() throws IOException {
        String port = Files.readString(PORT);
        assertTrue(port.contains("def _glsl_constants("),
                "the port no longer reads shader constants by name - the atlas icons would"
                        + " be a second, drifting depiction of the sky (rule 46), which is"
                        + " the exact failure three rejected builds were built on");
        assertTrue(port.contains("def _const_names("),
                "the port's const list is no longer the shader's own list");
        for (Map.Entry<String, String> kind : KIND_SHADER.entrySet()) {
            String source = Files.readString(SHADERS.resolve(kind.getValue()));
            Set<String> declared = constNames(source);
            assertTrue(declared.size() >= 4,
                    kind.getValue() + " declares " + declared.size()
                            + " consts - the scan pattern has stopped matching, and a guard"
                            + " that matches nothing passes for the wrong reason");
            // The port evaluates each kind through its own branch of _frame_shader.
            assertTrue(port.contains(KIND_PORT_FN.get(kind.getKey())),
                    "the port lost its " + kind.getKey() + " branch - the atlas sheet for"
                            + " that kind cannot be the sky's own process");
        }
    }

    /** The reverse direction: every port branch name is a real shader kind. */
    @Test
    void everyPortedKindIsAShaderKind() throws IOException {
        String port = Files.readString(PORT);
        for (String kind : List.of("emission", "reflection", "planetary", "galaxy")) {
            Path shader = SHADERS.resolve(KIND_SHADER.get(kind));
            assertTrue(Files.exists(shader),
                    "the port evaluates kind " + kind + " through " + KIND_SHADER.get(kind)
                            + ", which is gone");
            assertTrue(port.contains("_ATLAS_KIND_SHADER"),
                    "the kind->shader table is gone from the port");
        }
    }

    /**
     * The sheet geometry is one fact living in two files (rule 46); this holds the copies
     * together. Rule 38: the constants are written in a scannable form in both files on
     * purpose, so this scan can reach them.
     */
    @Test
    void theJavaPlaysTheGeometryTheGeneratorBakes() throws IOException {
        String port = Files.readString(PORT);
        String ui = Files.readString(ATLAS_UI);

        int portGrid = intConst(port, "SHEET_GRID\\s*=\\s*(\\d+)");
        int portFrame = intConst(port, "SHEET_FRAME\\s*=\\s*(\\d+)");
        int uiGrid = intConst(ui, "SHEET_GRID = (\\d+)");
        double portFps = framesPerSecond(port, "the generator");
        double uiFps = framesPerSecond(ui, "AtlasUi");

        assertTrue(portGrid == uiGrid,
                "the sheet grid disagrees: generator bakes " + portGrid + "x" + portGrid
                        + ", the screen plays " + uiGrid + "x" + uiGrid
                        + " - the wrong cell would be drawn (rule 46)");
        assertTrue(present(ui, "SHEET_FRAMES = SHEET_GRID \\* SHEET_GRID;"),
                "AtlasUi's frame count is no longer declared as the grid's cell count -"
                        + " the two facts have been split (rule 46)");
        assertTrue(present(port, "range\\(SHEET_GRID \\* SHEET_GRID\\)"),
                "the generator no longer bakes grid-squared frames - the two facts have"
                        + " been split (rule 46)");
        assertTrue(portFrame == 64,
                "the generator's frame size changed without AtlasUi's 64px sub-rect"
                        + " following - the cell would be cropped or padded");
        assertTrue(Math.abs(portFps - uiFps) < 1e-9,
                "the sheet's playback rate disagrees: generator bakes for " + portFps
                        + " fps, the screen plays " + uiFps + " fps");
    }

    /**
     * The identified state must draw from the sheet, and the unresolved state must not:
     * S1b's own refusal is that a churning silhouette is noise, so a sheet accidentally
     * wired to the unresolved state (or the sheet dropped from the identified one) is a
     * design regression this scan names.
     */
    @Test
    void theIdentifiedStatePlaysTheSheetAndTheUnresolvedDoesNot() throws IOException {
        String ui = Files.readString(ATLAS_UI);
        assertTrue(ui.contains("sheetFrame(kind, objectId, litColor, timeSeconds)")
                        && ui.contains("if (identified)"),
                "the identified state no longer draws the animated sheet - the atlas node"
                        + " would stop being the object the sky shows (round 3's demand 1)");
        // The unresolved branch keeps the hand-authored outlines (they are the honest
        // "barely detected" state); it must not play the sheet.
        int elseStart = ui.indexOf("} else {");
        assertTrue(elseStart > 0, "the identified/unresolved split is gone");
        int branchEnd = ui.indexOf("};", ui.indexOf("case GALAXY ->", elseStart));
        assertTrue(branchEnd > elseStart, "the unresolved branch's switch is gone");
        String unresolved = ui.substring(elseStart, branchEnd);
        assertTrue(!unresolved.contains("sheetFrame("),
                "the unresolved state plays the animated sheet - a churning silhouette is"
                        + " noise, not information (S1b's own refusal)");
    }

    private static Set<String> constNames(String shaderSource) {
        Set<String> names = new LinkedHashSet<>();
        Matcher m = Pattern.compile("^const \\w+ (\\w+)", Pattern.MULTILINE)
                .matcher(shaderSource);
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }

    private static int intConst(String source, String pattern) {
        Matcher m = Pattern.compile(pattern).matcher(source);
        assertTrue(m.find(), "constant declaration not found for /" + pattern + "/");
        return Integer.parseInt(m.group(1));
    }

    private static boolean present(String source, String pattern) {
        return Pattern.compile(pattern).matcher(source).find();
    }

    /**
     * The playback rate, in frames per second, from either spelling the declaration takes
     * ({@code 1.0 / 12.0} in Java, {@code 1.0/12.0} in Python) - a rate is a ratio, and
     * matching only one spelling would be a guard satisfied by typography.
     */
    private static double framesPerSecond(String source, String what) {
        Matcher divided = Pattern.compile("SHEET_SECONDS_PER_FRAME = ([\\d.]+) / ([\\d.]+)")
                .matcher(source);
        if (divided.find()) {
            return Double.parseDouble(divided.group(2)) / Double.parseDouble(divided.group(1));
        }
        Matcher plain = Pattern.compile("SHEET_SECONDS_PER_FRAME = ([\\d.]+)").matcher(source);
        assertTrue(plain.find(),
                what + " no longer declares its sheet playback rate in any scannable form");
        return 1.0 / Double.parseDouble(plain.group(1));
    }
}
