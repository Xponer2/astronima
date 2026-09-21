package play.xponer.astronima.menu;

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
import play.xponer.astronima.sim.machine.Calibration;

/**
 * A control the player can move is connected at both ends.
 *
 * <h2>The refiner's dial did nothing at all, for its whole life</h2>
 * It was drawn. It could be dragged. The packet was built and sent and arrived. And
 * {@code MachineSettingPayload}'s switch had no arm for a carbonyl refiner, so the vessel stayed at
 * whatever temperature it started at forever. The other half was broken too: {@code settingOf} had
 * no arm either, so the handle sat pinned at the left end whatever the vessel was doing.
 *
 * <p>Neither failed. Neither logged. A player dragging it saw the readout not move and concluded —
 * reasonably — that the machine was broken, or that they had misunderstood it.
 *
 * <h2>What decides whether a machine has a dial</h2>
 * Its {@link Calibration.Drift}, and nothing else. A machine set with a wrench must not have a
 * handle in its window; a machine whose operation <em>is</em> moving the setting — the refiner's
 * journey between forming and decomposing, the bed's trim against the grind it was fed — must. So
 * this reads each block entity's declared drift and checks the rest of the game against it, rather
 * than keeping a second list that agrees with the first until the day somebody changes one.
 */
class ControlWiringTest {

    private static final Path MENU = Path.of(
            "src/main/java/play/xponer/astronima/menu/ProcessingMenu.java");
    private static final Path PAYLOAD = Path.of(
            "src/main/java/play/xponer/astronima/network/MachineSettingPayload.java");
    private static final Path SCREEN = Path.of(
            "src/main/java/play/xponer/astronima/client/screen/MachineBody.java");
    private static final Path ENTITIES = Path.of(
            "src/main/java/play/xponer/astronima/block/entity");

    /** Kind name to the block entity that backs it. */
    private static final List<String[]> MACHINES = List.of(
            new String[] {"CRUSHER", "OreCrusherBlockEntity"},
            new String[] {"SEPARATOR", "MagneticSeparatorBlockEntity"},
            new String[] {"FORGE", "ColdForgeBlockEntity"},
            new String[] {"RETORT", "SolarRetortBlockEntity"},
            new String[] {"WINNOWER", "WinnowingTableBlockEntity"},
            new String[] {"REFINER", "CarbonylRefinerBlockEntity"},
            new String[] {"FLUIDBED", "FluidizedBedBlockEntity"},
            new String[] {"ELECTROLYSIS", "ElectrolysisCellBlockEntity"},
            new String[] {"SLS", "SlsPrinterBlockEntity"},
            new String[] {"CRACKING_TOWER", "CrackingTowerBlockEntity"},
            new String[] {"POLYMERIZER", "PolymerizerBlockEntity"},
            new String[] {"WATER_ELECTROLYZER", "WaterElectrolyzerBlockEntity"},
            new String[] {"SABATIER_REACTOR", "SabatierReactorBlockEntity"},
            new String[] {"BOSCH_REACTOR", "BoschReactorBlockEntity"},
            new String[] {"TROILITE_ROASTER", "TroiliteRoasterBlockEntity"},
            new String[] {"SULFURIC_ACID_PLANT", "SulfuricAcidPlantBlockEntity"},
            new String[] {"HEAVY_WATER_CELL", "HeavyWaterCellBlockEntity"},
            new String[] {"TITANIUM_CELL", "TitaniumCellBlockEntity"},
            new String[] {"INDUCTION_FURNACE", "InductionFurnaceBlockEntity"},
            new String[] {"IRON_SMELTER", "IronSmelterBlockEntity"},
            new String[] {"FREEZE_DRYER", "FreezeDryerBlockEntity"},
            new String[] {"DOWNS_CELL", "DownsCellBlockEntity"},
            new String[] {"ZONE_REFINER", "ZoneRefinerBlockEntity"},
            new String[] {"HF_DIGESTER", "HfDigesterBlockEntity"},
            new String[] {"ETCH_STATION", "EtchStationBlockEntity"},
            new String[] {"GRAPHITIZER", "GraphitizerBlockEntity"},
            new String[] {"ALGAE_BIOREACTOR", "AlgaeBioreactorBlockEntity"},
            new String[] {"ANAEROBIC_DIGESTER", "AnaerobicDigesterBlockEntity"});

    /**
     * <strong>Every machine that still has a dial has something that receives the drag.</strong>
     */
    @Test
    void everyDraggableControlIsReceivedBySomething() throws IOException {
        String handler = Files.readString(PAYLOAD);
        List<String> deaf = new ArrayList<>();
        for (String[] machine : MACHINES) {
            if (!isDraggable(machine[0], machine[1])) {
                continue;
            }
            if (!handler.contains(machine[1])) {
                deaf.add(machine[0] + " has a dial the player can move and " + machine[1]
                        + " is not in MachineSettingPayload - so dragging it does nothing at all, "
                        + "silently");
            }
        }
        if (!deaf.isEmpty()) {
            fail(String.join("\n", deaf));
        }
    }

    /**
     * <strong>And every machine's handle is drawn where its machine actually is.</strong>
     *
     * <p>A control that receives the drag but is drawn from a {@code default -> 0} is a handle
     * that springs back to the left end every frame. That is the same bug wearing the other
     * trouser leg, and the refiner had both at once.
     */
    @Test
    void everyMachineReportsWhereItsOwnControlIs() throws IOException {
        String menu = Files.readString(MENU);
        int at = menu.indexOf("private static double settingOf(");
        assertTrue(at > 0, "settingOf is gone; the handle's position comes from somewhere new");
        String body = menu.substring(at, menu.indexOf("\n    }", at));

        List<String> silent = new ArrayList<>();
        for (String[] machine : MACHINES) {
            if (!body.contains(machine[1])) {
                silent.add(machine[0] + " (" + machine[1] + ") falls through to the default, so "
                        + "its handle is drawn at zero whatever the machine is doing");
            }
        }
        if (!silent.isEmpty()) {
            fail(String.join("\n", silent));
        }
    }

    /**
     * <strong>The list above is every machine there is.</strong>
     *
     * <p>The failure mode of every table in this project: it passes for whatever nobody remembered
     * to add. A machine missing from here would be a machine neither check above has an opinion
     * about.
     */
    @Test
    void everyKindTheGameHasIsOnThisList() throws IOException {
        Matcher kinds = Pattern.compile("enum Kind \\{([^}]*)}").matcher(Files.readString(MENU));
        assertTrue(kinds.find(), "ProcessingMenu.Kind is gone or has changed shape");

        for (String name : kinds.group(1).split(",")) {
            String kind = name.trim();
            boolean listed = MACHINES.stream().anyMatch(machine -> machine[0].equals(kind));
            assertTrue(listed, kind + " is a machine and nothing here checks that its control is "
                    + "wired at either end");
        }
    }

    /**
     * <strong>A machine a wrench sets has no handle in its window, and the server agrees.</strong>
     *
     * <p>The failure this forbids is a leftover: a machine gains a drift, its panel keeps the bar
     * it used to have, and the player drags a handle that either springs back every frame or — far
     * worse — quietly works, so the wrench and the dial both set the same value and the calibration
     * cost is a walk the player can skip.
     */
    @Test
    void aWrenchSetMachineHasNoDialAtEitherEnd() throws IOException {
        String screen = Files.readString(SCREEN);
        int at = screen.indexOf("private boolean overDial(");
        String refusal = screen.substring(at, screen.indexOf("\n    }", at));
        assertTrue(refusal.contains("holder.isSetByWrench()"),
                "overDial no longer refuses the mouse by asking the machine whether a wrench sets"
                        + " it, so every wrench-set machine's bar is draggable again - and a bar"
                        + " that grabs and then springs back says there is a setting here and then"
                        + " refuses to keep it");

        String handler = Files.readString(PAYLOAD);
        List<String> wrong = new ArrayList<>();
        for (String[] machine : MACHINES) {
            Calibration.Drift drift = driftOf(machine[1]);
            if (!drift.isSetByWrench()) {
                continue;
            }
            if (handler.contains(machine[1])) {
                wrong.add(machine[0] + " is set with a wrench and MachineSettingPayload still has"
                        + " an arm for it, so a value from a client would move it for free");
            }
        }
        if (!wrong.isEmpty()) {
            fail(String.join("\n", wrong));
        }
    }

    /**
     * <strong>Every drifting machine can be put right, and says what has gone wrong.</strong>
     *
     * <p>Drift with no way to reverse it is a machine that decays to useless; drift with no words
     * for it is a hidden number quietly costing the player yield, which is the thing rule 25
     * exists to forbid. The wrench reaches every drifting machine because it asks the machine
     * rather than naming them — so what is left to check is that each has something to say.
     */
    @Test
    void everyDriftingMachineCanBePutRightAndSaysWhy() throws IOException {
        String wrench = Files.readString(
                Path.of("src/main/java/play/xponer/astronima/item/WrenchItem.java"));
        assertTrue(wrench.contains("ProcessingBlockEntity machine")
                        && wrench.contains("machine.drift().drifts()"),
                "the wrench no longer reaches machines by asking them whether they drift, so some"
                        + " drifting machine is now unreachable and nothing else would say so");

        List<String> mute = new ArrayList<>();
        for (Calibration.Drift drift : Calibration.Drift.values()) {
            if (drift.drifts() && drift.fault().isBlank()) {
                mute.add(drift + " drifts and has no fault to report, so its panel would say"
                        + " nothing is wrong while the yield falls");
            }
            if (!drift.drifts() && !drift.fault().isBlank()) {
                mute.add(drift + " does not drift and yet has a fault to report, which is a"
                        + " message no player can ever be shown");
            }
        }
        if (!mute.isEmpty()) {
            fail(String.join("\n", mute));
        }
    }

    /**
     * <strong>Every drift on the enum belongs to a machine.</strong>
     *
     * <p>An orphan drift is a mechanic nobody has: it is tuned, it is documented, it is tested, and
     * no block in the game names it. This is rule 13 wearing a smaller hat.
     */
    @Test
    void everyDriftIsClaimedByAMachine() throws IOException {
        Map<Calibration.Drift, String> owners = new LinkedHashMap<>();
        for (String[] machine : MACHINES) {
            Calibration.Drift drift = driftOf(machine[1]);
            if (drift != Calibration.Drift.NONE) {
                owners.put(drift, machine[0]);
            }
        }
        List<String> orphans = new ArrayList<>();
        for (Calibration.Drift drift : Calibration.Drift.values()) {
            if (drift != Calibration.Drift.NONE && !owners.containsKey(drift)) {
                orphans.add(drift + " is a drift no machine declares, so nothing in the game"
                        + " drifts that way and the numbers on it are decoration");
            }
        }
        if (!orphans.isEmpty()) {
            fail(String.join("\n", orphans));
        }
    }

    /** What drift this machine declares, read from the block entity itself. */
    private static Calibration.Drift driftOf(String blockEntity) throws IOException {
        String source = Files.readString(ENTITIES.resolve(blockEntity + ".java"));
        Matcher declared = Pattern.compile("Calibration\\.Drift\\.([A-Z_]+)").matcher(source);
        return declared.find()
                ? Calibration.Drift.valueOf(declared.group(1))
                : Calibration.Drift.NONE;
    }

    /**
     * Whether the screen lets the mouse move this machine's control.
     *
     * <p>{@code overDial} refuses two things: the winnowing table by name, because it never had a
     * control at all, and every wrench-set machine by asking it. So a machine is draggable when it
     * is neither named there nor wrench-set.
     */
    private static boolean isDraggable(String kind, String blockEntity) throws IOException {
        String screen = Files.readString(SCREEN);
        int at = screen.indexOf("private boolean overDial(");
        String body = screen.substring(at, screen.indexOf("\n    }", at));
        return !body.contains("Kind." + kind) && !driftOf(blockEntity).isSetByWrench();
    }
}
