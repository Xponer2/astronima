package play.xponer.astronima.client.hud;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * A machine's readout may only ask for numbers its own block entity actually sends.
 *
 * <p><strong>This guard exists because the same mistake shipped twice.</strong> The carbonyl
 * refiner spent its whole life displaying the magnetic separator's readout — field strength and a
 * recovery grade, three numbers that say nothing about a refiner — because both fell through the
 * same {@code else}. And the moment that was fixed, the new refiner picture read
 * {@code menu.temperatureK()}, a slot the menu fills <em>only</em> for the solar retort. It drew a
 * vessel sitting at 0 K, and it looked exactly like a machine that was merely cold.
 *
 * <p>Both are invisible in the ordinary way: the screen compiles, the number arrives, it is just
 * always zero. Nothing in the game says "this figure is not about this machine". So the check has
 * to be structural — read the menu's own switch for who fills each slot, read the screen for who
 * asks, and refuse the pair where the asker is not among the fillers.
 *
 * <p>It is a source scan, which is not elegant, but the alternative is a runtime that needs a
 * server, a client and a placed block to notice that a machine is showing someone else's data.
 */
class ReadoutWiringTest {

    private static final Path SCREEN = Path.of(
            "src/main/java/play/xponer/astronima/client/screen/MachineBody.java");
    private static final Path MENU = Path.of(
            "src/main/java/play/xponer/astronima/menu/ProcessingMenu.java");
    /** Where the accessors themselves live now — {@code ProcessingMenu} kept only the
     *  {@code dataFor} switch that decides who fills each {@code DATA_*} slot. */
    private static final Path HOLDER = Path.of(
            "src/main/java/play/xponer/astronima/menu/ProcessingUiHolder.java");

    /** Which block entity is behind each readout method, by the dispatcher's own routing. */
    private static final Map<String, String> READOUT_MACHINE = new LinkedHashMap<>(Map.ofEntries(
            Map.entry("drawCrusherReadouts", "OreCrusherBlockEntity"),
            Map.entry("drawSeparatorReadouts", "MagneticSeparatorBlockEntity"),
            Map.entry("drawForgeReadouts", "ColdForgeBlockEntity"),
            Map.entry("drawRetortReadouts", "SolarRetortBlockEntity"),
            Map.entry("drawWinnowerReadouts", "WinnowingTableBlockEntity"),
            Map.entry("drawRefinerReadouts", "CarbonylRefinerBlockEntity"),
            Map.entry("drawFluidBedReadouts", "FluidizedBedBlockEntity"),
            Map.entry("drawElectrolysisCellReadouts", "ElectrolysisCellBlockEntity"),
            Map.entry("drawSlsPrinterReadouts", "SlsPrinterBlockEntity"),
            Map.entry("drawHeavyWaterReadouts", "HeavyWaterCellBlockEntity"),
            Map.entry("drawIronSmelterReadouts", "IronSmelterBlockEntity"),
            Map.entry("drawSabatierReadouts", "SabatierReactorBlockEntity"),
            Map.entry("drawBoschReadouts", "BoschReactorBlockEntity"),
            Map.entry("drawTroiliteRoasterReadouts", "TroiliteRoasterBlockEntity"),
            Map.entry("drawSulfuricAcidReadouts", "SulfuricAcidPlantBlockEntity"),
            Map.entry("drawPolymerizerReadouts", "PolymerizerBlockEntity"),
            Map.entry("drawEtchStationReadouts", "EtchStationBlockEntity")));

    /**
     * Accessors every machine has, filled unconditionally by the menu. These are the shared
     * channel — progress, the dial, the work counter, the state — and asking for them is always
     * fair.
     */
    private static final List<String> ALWAYS_FILLED = List.of(
            "progress", "setting", "workRequired", "workState", "kind", "process");

    @Test
    void everyMachineOnlyAsksForNumbersItsOwnBlockEntitySends() throws IOException {
        String menuSource = Files.readString(MENU);
        String holderSource = Files.readString(HOLDER);
        String screenSource = Files.readString(SCREEN);
        List<String> complaints = new ArrayList<>();

        for (var entry : READOUT_MACHINE.entrySet()) {
            String body = reachableBody(screenSource, entry.getKey());
            if (body == null) {
                continue; // a machine that has not been given its own readout yet
            }
            for (String accessor : accessorsUsedIn(body)) {
                if (ALWAYS_FILLED.contains(accessor)) {
                    continue;
                }
                if (!fillers(menuSource, holderSource, accessor).contains(entry.getValue())) {
                    complaints.add(entry.getKey() + " reads holder." + accessor
                            + "(), but the menu never fills that slot for "
                            + entry.getValue() + " - it will always be zero, and on screen that "
                            + "is indistinguishable from a real reading");
                }
            }
        }
        if (!complaints.isEmpty()) {
            fail(String.join("\n", complaints));
        }
    }

    /**
     * <strong>And the mapping above has to stay honest.</strong> If a new machine is added and its
     * readout is not listed here, the scan above quietly skips it and this guard becomes
     * decoration — the failure mode of every source-scanning test.
     */
    @Test
    void everyReadoutMethodOnTheScreenIsCoveredByThisGuard() throws IOException {
        String screenSource = Files.readString(SCREEN);
        Matcher m = Pattern.compile("private void (draw\\w+Readouts)\\(").matcher(screenSource);
        while (m.find()) {
            assertTrue(READOUT_MACHINE.containsKey(m.group(1)),
                    m.group(1) + " is drawn but no block entity is named for it here, so nothing "
                            + "checks that the numbers it shows are its own");
        }
    }

    /** Every accessor that a slot's switch arm names a block entity for. */
    private static List<String> fillers(String menuSource, String holderSource, String accessor) {
        Matcher slot = Pattern.compile(
                "public \\w+ " + accessor + "\\(\\)\\s*\\{[^}]*?data\\.get\\((DATA_\\w+)\\)")
                .matcher(holderSource);
        if (!slot.find()) {
            return List.of();
        }
        Matcher arm = Pattern.compile(
                "case " + slot.group(1) + " ->(.*?)(?=\\n\\s+case DATA_|\\n\\s+default ->)",
                Pattern.DOTALL).matcher(menuSource);
        if (!arm.find()) {
            return List.of();
        }
        List<String> named = new ArrayList<>();
        Matcher be = Pattern.compile("(\\w+BlockEntity)").matcher(arm.group(1));
        while (be.find()) {
            named.add(be.group(1));
        }
        return named;
    }

    /**
     * A readout method plus every private helper it reaches.
     *
     * <p><strong>Without this the guard was mostly decoration.</strong> It read only the top-level
     * method, and once each machine grew a {@code drawXPicture} helper, nearly every
     * {@code menu.something()} call in the mod moved out of view — the fluidized bed asked for a
     * feed size the menu did not send and this test said nothing. A check that inspects the one
     * place the code no longer lives is worse than no check, because it reads as coverage.
     */
    private static String reachableBody(String source, String method) {
        String body = methodBody(source, method);
        if (body == null) {
            return null;
        }
        StringBuilder all = new StringBuilder(body);
        List<String> seen = new ArrayList<>(List.of(method));
        List<String> queue = new ArrayList<>(List.of(body));
        while (!queue.isEmpty()) {
            String current = queue.remove(0);
            Matcher call = Pattern.compile("\\b(draw\\w+)\\(").matcher(current);
            while (call.find()) {
                String called = call.group(1);
                if (seen.contains(called)) {
                    continue;
                }
                String helper = methodBody(source, called);
                if (helper != null) {
                    seen.add(called);
                    all.append(helper);
                    queue.add(helper);
                }
            }
        }
        return all.toString();
    }

    private static List<String> accessorsUsedIn(String body) {
        List<String> used = new ArrayList<>();
        Matcher m = Pattern.compile("holder\\.(\\w+)\\(\\)").matcher(body);
        while (m.find()) {
            used.add(m.group(1));
        }
        return used;
    }

    /** The text between a method's opening brace and its matching close. */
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
}
