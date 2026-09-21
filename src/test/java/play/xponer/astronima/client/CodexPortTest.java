package play.xponer.astronima.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.gravity.Microgravity;
import play.xponer.astronima.sim.magic.WavelengthColor;
import play.xponer.astronima.sim.metal.CentrifugalBed;
import play.xponer.astronima.sim.ore.Comminution;
import play.xponer.astronima.sim.tool.ToolWear;

/**
 * The diagrams draw the models this game actually runs, not a copy of them that used to agree.
 *
 * <h2>What the freshness check could not see</h2>
 * {@code CodexDiagramFreshnessTest} proves a committed picture matches what the generator would
 * draw today, and the generator reads every <em>constant</em> straight out of the Java — so a tuned
 * threshold cannot be left behind.
 *
 * <p>The <em>formulas</em> were a different matter. Bond's law, the liberation curve and the
 * fluidization correlations are ported into the generator as Python, and a port is a second copy of
 * a model. Changing the shape of one in Java left the picture drawing the old shape with every
 * constant in it perfectly up to date — which is worse than an obviously stale number, because
 * everything about it looks right. Two mutations proved it: square root to cube root, and the
 * liberation curve to a different function. Both were missed.
 *
 * <p>So the port states itself in numbers — {@code tools/textures.py --dump-curves} — and this
 * holds those numbers against the real classes.
 */
class CodexPortTest {

    private static final Path GENERATOR = Path.of("tools/textures.py");

    /** Curves are drawn at 160 px, so agreement finer than a pixel is agreement. */
    private static final double CLOSE_ENOUGH = 1e-4;

    /**
     * <strong>Every curve the generator draws agrees with the class it is drawn from.</strong>
     *
     * <p>Skipped without Python, for the same reason the freshness check is: somebody who cannot
     * run the generator cannot have changed it either, and a guard that fails over a missing tool
     * is a guard people learn to ignore.
     */
    @Test
    void everyPortedCurveStillAgreesWithTheModelItPortrays() throws Exception {
        assumeTrue(Files.exists(GENERATOR), "the texture generator is not in this checkout");
        String python = pythonOnThisMachine();
        assumeTrue(python != null, "no Python on this machine");

        List<String> lines = dumpCurves(python);
        assertTrue(lines.size() > 20,
                "the generator printed " + lines.size() + " curve samples, which is too few to be"
                        + " the ports it is supposed to be describing");

        List<String> wrong = new ArrayList<>();
        int grinds = 0;
        int falls = 0;
        int tools = 0;
        int beds = 0;
        int wavelengths = 0;
        for (String line : lines) {
            String[] parts = line.trim().split("\\s+");
            switch (parts[0]) {
                case "grind" -> {
                    grinds++;
                    double setting = Double.parseDouble(parts[1]);
                    double microns = Double.parseDouble(parts[2]);
                    double freed = Double.parseDouble(parts[3]);
                    double work = Double.parseDouble(parts[4]);

                    check(wrong, "particle size at " + setting,
                            Comminution.particleSizeMicrons(setting), microns, 1e-3);
                    check(wrong, "liberation at " + setting,
                            Comminution.liberation(microns), freed, CLOSE_ENOUGH);
                    // The generator drops the Java's scale factor on purpose - its axis is
                    // normalised, so a constant multiplier cancels - which is why this compares
                    // the SHAPE by ratio rather than the value.
                    double javaWork = Comminution.workPerKilogram(microns);
                    double javaFull = Comminution.workPerKilogram(
                            Comminution.particleSizeMicrons(1.0));
                    double portFull = portedWorkAtFullFine(lines);
                    check(wrong, "work fraction at " + setting,
                            javaFull == 0 ? 0 : javaWork / javaFull,
                            portFull == 0 ? 0 : work / portFull, CLOSE_ENOUGH);
                }
                case "fall" -> {
                    falls++;
                    double blocks = Double.parseDouble(parts[1]);
                    double speed = Double.parseDouble(parts[2]);
                    double hurt = Double.parseDouble(parts[3]);

                    check(wrong, "arrival speed after " + blocks + " blocks",
                            Microgravity.speedAfterFalling(blocks), speed, CLOSE_ENOUGH);
                    check(wrong, "impact damage at " + speed,
                            Microgravity.impactDamage(speed), hurt, CLOSE_ENOUGH);
                }
                case "tool" -> {
                    tools++;
                    double hardness = Double.parseDouble(parts[1]);
                    int blocks = (int) Double.parseDouble(parts[2]);
                    double speed = Double.parseDouble(parts[3]);

                    // Iterated rather than closed-formed, so this checks the actual per-block
                    // rule - wearPerBlock, the clamp at zero, and speedMultiplier's floor - and
                    // not a shortcut that happens to agree with it today.
                    double edge = ToolWear.SHARP;
                    for (int i = 0; i < blocks; i++) {
                        edge = ToolWear.mine(edge, hardness, 1.0);
                    }
                    check(wrong, "mining speed for hardness " + hardness + " after " + blocks
                                    + " blocks",
                            ToolWear.speedMultiplier(edge), speed, CLOSE_ENOUGH);
                }
                case "bed" -> {
                    beds++;
                    double microns = Double.parseDouble(parts[1]);
                    double rpm = Double.parseDouble(parts[2]);
                    String said = parts[3];
                    String real = switch (CentrifugalBed.regimeAt(microns, rpm)) {
                        case PACKED -> "packed";
                        case BOILING -> "boiling";
                        case BLOWING_OUT -> "blowing_out";
                    };
                    if (!real.equals(said)) {
                        wrong.add("the fluidization window at " + microns + " um and " + rpm
                                + " rpm is " + real + " and the diagram draws " + said);
                    }
                }
                case "wavelength" -> {
                    wavelengths++;
                    double nm = Double.parseDouble(parts[1]);
                    int r = Integer.parseInt(parts[2]);
                    int g = Integer.parseInt(parts[3]);
                    int b = Integer.parseInt(parts[4]);

                    int rgb = WavelengthColor.rgb(nm);
                    int realR = (rgb >> 16) & 0xFF;
                    int realG = (rgb >> 8) & 0xFF;
                    int realB = rgb & 0xFF;
                    if (realR != r || realG != g || realB != b) {
                        wrong.add(String.format(Locale.ROOT,
                                "%.1f nm: the game says #%02x%02x%02x and the diagram draws"
                                        + " #%02x%02x%02x", nm, realR, realG, realB, r, g, b));
                    }
                }
                default -> { }
            }
        }

        assertTrue(grinds >= 10, "the generator stopped describing the crusher's curves");
        assertTrue(falls >= 5, "the generator stopped describing what a drop costs");
        assertTrue(tools >= 10, "the generator stopped describing how a tool wears");
        assertTrue(beds >= 10, "the generator stopped describing the fluidization window");
        assertTrue(wavelengths >= 10, "the generator stopped describing the visible spectrum");
        if (!wrong.isEmpty()) {
            fail("a codex diagram is drawn from a formula that no longer matches the game's own:\n"
                    + String.join("\n", wrong));
        }
    }

    /** The generator's own work figure at the finest grind, for comparing shapes rather than units. */
    private static double portedWorkAtFullFine(List<String> lines) {
        double most = 0;
        for (String line : lines) {
            String[] parts = line.trim().split("\\s+");
            if (parts[0].equals("grind")) {
                most = Math.max(most, Double.parseDouble(parts[4]));
            }
        }
        return most;
    }

    private static void check(List<String> wrong, String what, double real, double drawn,
                              double tolerance) {
        if (Math.abs(real - drawn) > tolerance) {
            wrong.add(String.format(Locale.ROOT,
                    "%s: the game says %.6f and the diagram draws %.6f", what, real, drawn));
        }
    }

    private static List<String> dumpCurves(String python) throws Exception {
        ProcessBuilder run = new ProcessBuilder(python, GENERATOR.toString(), "--dump-curves");
        run.redirectErrorStream(true);
        Process process = run.start();
        String out;
        try (var stream = process.getInputStream()) {
            out = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assumeTrue(process.waitFor(120, TimeUnit.SECONDS), "the generator did not finish");
        assertEquals(0, process.exitValue(), "the generator could not describe its own curves:\n"
                + out);
        return List.of(out.split("\\R")).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .toList();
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
                // Not this one.
            }
        }
        return null;
    }
}
