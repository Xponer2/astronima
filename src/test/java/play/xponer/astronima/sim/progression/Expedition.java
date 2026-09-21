package play.xponer.astronima.sim.progression;

import play.xponer.astronima.crafting.CraftingTree;
import play.xponer.astronima.sim.Breathing;
import play.xponer.astronima.sim.Gas;
import play.xponer.astronima.sim.GasMixture;
import play.xponer.astronima.sim.RoomState;
import play.xponer.astronima.sim.Scrubber;
import play.xponer.astronima.sim.physio.Consciousness;
import play.xponer.astronima.sim.physio.Hypothermia;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One player's expedition, played out against the mod's own real formulas — mining,
 * breathing, tanks, and the reserve/blackout curve — rather than a second, invented
 * approximation of them. See {@code design/progression-economy.md}.
 *
 * <p>{@code BootstrapReachabilityTest} answers "does a recipe path to this item exist,"
 * blind to cost. This answers the question that is actually lethal: starting from the
 * wreck, is there a sequence of real actions that reaches a milestone without the
 * player's own air running out first. Same relationship {@code CraftingTree} has to its
 * own reachability test — a reusable model, then scenario tests that walk it.
 *
 * <p>Two constants below duplicate real values from {@code item/OxygenTanks} and
 * {@code item/EmptyOxygenTankItem} rather than importing them: those classes sit outside
 * {@code sim/} and are not guaranteed Minecraft-free to load in a plain JUnit run (the
 * same reason {@code client/hud/HudScale} was split out on its own — see
 * {@code CLAUDE.md}'s note on that). If either source ever changes, this citation is
 * where to look.
 */
public final class Expedition {
    /** {@code item/OxygenTanks.TANK_O2_MOL}. */
    public static final double TANK_O2_MOL = 12.0;
    /** {@code item/OxygenTanks.MIN_ROOM_PPO2_AFTER_FILL}. */
    public static final double MIN_ROOM_PPO2_AFTER_FILL_KPA = 12.0;
    /** {@code sim/suit/SuitEndurance.TANK_SECONDS} — real seconds a full tank lasts, sealed,
     *  with a WORKING regulator. {@code SuitLifeSupport.drawFromTank}'s own doc comment:
     *  "Spends tank gas, doubled when the regulator is faulty." */
    public static final double TANK_SECONDS = 660.0;
    private static final double NOMINAL_TANK_DRAIN_MOL_PER_S = TANK_O2_MOL / TANK_SECONDS;

    /** {@code Config.metabolismScale}'s own shipped default. */
    public static final double METABOLISM_SCALE = 60.0;
    /** {@code sim/suit/HelmetAtmosphere.WORKING_ACTIVITY}. */
    public static final double WORKING_ACTIVITY = 3.0;
    /** {@code sim/suit/HelmetAtmosphere.RESTING_ACTIVITY}. */
    public static final double RESTING_ACTIVITY = 1.0;

    /** {@code item/LiohCartridgeItem}'s own registered id — a spare in inventory, not installed. */
    public static final String LIOH_CARTRIDGE_ID = "astronima:lithium_hydroxide_cartridge";

    /** {@code atmosphere/Atmosphere.AMBIENT_ROCK_TEMP_K} — deep C-type asteroid rock, ~-60 °C. */
    public static final double AMBIENT_ROCK_TEMP_K = 213.0;

    /** {@code item/OxygenCandleBlockEntity}'s own registered id. */
    public static final String OXYGEN_CANDLE_ID = "astronima:oxygen_candle";
    /** {@code OxygenCandleBlockEntity.TOTAL_O2_MOL}. */
    public static final double CANDLE_TOTAL_O2_MOL = 100.0;
    /** {@code OxygenCandleBlockEntity.TOTAL_BURN_STEPS (480) * Atmosphere.TICK_INTERVAL (10) / 20} — 4 min. */
    public static final double CANDLE_BURN_SECONDS = 240.0;
    private static final double CANDLE_O2_MOL_PER_S = CANDLE_TOTAL_O2_MOL / CANDLE_BURN_SECONDS;

    private static final double SUB_STEP_SECONDS = 1.0;

    /** One recorded moment in the trace, for a failing or passing scenario to inspect. */
    public record Step(String action, double elapsedSeconds, double roomPpO2KPa,
                       double reserve, double tankMol, int roomVolumeBlocks) { }

    private final RoomState room;
    private final List<Step> trace = new ArrayList<>();
    private final Map<String, Integer> inventory = new HashMap<>();
    private boolean detachedFromRoom;
    private boolean suitSeals;
    private boolean regulatorRepaired;
    private boolean thermalLayerRepaired;
    private boolean wearingSealed;
    private double reserve = Consciousness.FULL;
    private double tankMol;
    private double scrubberCapacityMol;
    private double coreTemperatureK = Hypothermia.NORMAL_CORE_K;
    private double sealedSeconds;
    private double elapsedSeconds;
    private Step failure;
    private final List<Double> litCandlesSecondsRemaining = new ArrayList<>();

    /** Starts an expedition from a room already holding whatever air it holds. */
    public Expedition(RoomState startingRoom) {
        this.room = startingRoom;
        record("start");
    }

    /** A room of the given size, pre-filled with sea-level Earth air at 20 °C. */
    public static Expedition fromPressurizedRoom(int volumeBlocks) {
        GasMixture air = GasMixture.earthAir(volumeBlocks, GasMixture.EARTH_PRESSURE_KPA, 293.0);
        return new Expedition(new RoomState(1, volumeBlocks, air, 293.0));
    }

    /**
     * Fixes {@code HELMET_SEAL} and {@code TANK_MOUNT} with parts already in hand — the
     * kit's own {@code sealant_patch} and {@code latch_set}, free and instant
     * ({@code SuitRepairHandler} applies a repair at any quality immediately; quality
     * only shortens how long it lasts, see {@code EvaSuitItem.repair}). From here the
     * suit can hold pressure and a full tank is real air — but the regulator is a
     * <em>separate</em> subsystem this does not touch; see {@link #repairRegulator()}.
     */
    public Expedition repairSuit() {
        suitSeals = true;
        record("repair_suit");
        return this;
    }

    /**
     * Fixes {@code REGULATOR} — not in the kit; needs a crafted {@code calibrated_valve}
     * (2 iron_ingot + 1 mineral_salts). Until this is called, every tank second drains
     * at 2x ({@code SuitCondition.tankDrainMultiplier} — "a faulty regulator wastes
     * gas"), which every scenario before this one in this test file did not account
     * for. Take this seriously as a real strategic option, not a footnote: it is the
     * one repair a player might rationally do a small trip *for*, specifically to make
     * every subsequent trip cost half as much tank.
     */
    public Expedition repairRegulator() {
        regulatorRepaired = true;
        record("repair_regulator");
        return this;
    }

    /**
     * Fixes {@code THERMAL_LAYER} — needs {@code insulation_weave} (2 tholin_clump + 1
     * mineral_salts; 2 tholin_clump already in the kit). Not in the kit as a working
     * subsystem, so every scenario in this file runs with a bare {@code Hypothermia
     * .BARE_CONDUCTANCE} (3.7 W/m²/K) rather than the suited {@code SUITED_CONDUCTANCE}
     * (1.0) until this is called — see {@link #coreTemperatureK()}.
     */
    public Expedition repairThermalLayer() {
        thermalLayerRepaired = true;
        record("repair_thermal_layer");
        return this;
    }

    /**
     * Dons and seals the helmet — the tank engages from here on, if the suit is capable
     * ({@link #repairSuit()} first; sealing a suit that still cannot hold pressure is a
     * no-op, same as trying it for real). Distinct from {@link #repairSuit} itself: a
     * capable suit is not automatically worn sealed indoors, and a multi-trip scenario
     * needs to open the helmet back up between trips or the tank keeps draining for no
     * reason while the player is standing safely in their own base air.
     */
    public Expedition sealHelmet() {
        wearingSealed = true;
        record("seal_helmet");
        return this;
    }

    /** Cracks the helmet back open — safe once actually back in breathable air. */
    public Expedition openHelmet() {
        wearingSealed = false;
        record("open_helmet");
        return this;
    }

    /**
     * Steps back through the shut inner door into the main room — the mirror of
     * {@link #sealBehindMe()}. From here, mining or waiting with the helmet open again
     * breathes (and, if mining, dilutes) this expedition's own room.
     */
    public Expedition returnToRoom() {
        detachedFromRoom = false;
        record("return_to_room");
        return this;
    }

    /**
     * The kit's own tank: already full at spawn, filled off-scene before the game
     * started rather than drawn from this room. Distinct from {@link #fillTank()},
     * which is the in-game refill move and does cost the room its own air.
     */
    public Expedition startWithFullTank() {
        tankMol = TANK_O2_MOL;
        record("start_with_full_tank");
        return this;
    }

    /**
     * Draws a full tank from the room's own air, exactly as
     * {@code EmptyOxygenTankItem} does — refusing if that would leave the room below
     * {@link #MIN_ROOM_PPO2_AFTER_FILL_KPA}.
     */
    public Expedition fillTank() {
        double after = room.gases().get(Gas.OXYGEN) - TANK_O2_MOL;
        double afterPpO2 = after * GasMixture.R * room.temperatureK() / room.volumeM3() / 1000.0;
        if (afterPpO2 < MIN_ROOM_PPO2_AFTER_FILL_KPA) {
            throw new IllegalStateException("filling the tank here would drop the room to "
                    + afterPpO2 + " kPa, below the " + MIN_ROOM_PPO2_AFTER_FILL_KPA + " kPa floor");
        }
        room.removeGas(Gas.OXYGEN, TANK_O2_MOL);
        tankMol = TANK_O2_MOL;
        record("fill_tank");
        return this;
    }

    /**
     * The scrubber's own starting state — {@code SpawnHandler.buildCrewModule}'s
     * {@code scrubber.preloadCartridge()}: one cartridge already seated, full.
     */
    public Expedition preloadScrubber() {
        scrubberCapacityMol = Scrubber.CARTRIDGE_CAPACITY_MOL;
        record("preload_scrubber");
        return this;
    }

    /**
     * Loads a fresh cartridge from inventory — {@code ScrubberBlockEntity.tryLoadCartridge}
     * with a full spare (fraction 1.0; the kit's own spares are unused, not salvaged
     * partials). Consumes one {@link #LIOH_CARTRIDGE_ID} the same way {@link #take} does
     * for any other ingredient — loudly, if there is not one to spend.
     */
    public Expedition swapCartridge() {
        take(LIOH_CARTRIDGE_ID, 1);
        scrubberCapacityMol = Scrubber.CARTRIDGE_CAPACITY_MOL;
        record("swap_cartridge");
        return this;
    }

    public double scrubberCapacityMol() {
        return scrubberCapacityMol;
    }

    /**
     * Lights one candle from inventory — {@code OxygenCandleBlockEntity}'s own real
     * output ({@link #CANDLE_TOTAL_O2_MOL} over {@link #CANDLE_BURN_SECONDS}, a fixed
     * rate independent of anything else happening). A block entity, not the player: it
     * keeps burning in the room whether the player is standing there or out on an EVA —
     * same reasoning as the scrubber (see {@link #tick}).
     */
    public Expedition lightCandle() {
        take(OXYGEN_CANDLE_ID, 1);
        litCandlesSecondsRemaining.add(CANDLE_BURN_SECONDS);
        record("light_candle");
        return this;
    }

    /** How many candles are still burning right now. */
    public int litCandleCount() {
        return litCandlesSecondsRemaining.size();
    }

    public double co2KPa() {
        return room.partialPressureKPa(Gas.CARBON_DIOXIDE);
    }

    /**
     * The vestibule move: a bulkhead shut behind the player. Mining from here on does
     * not touch this expedition's room at all — {@code AirBlockKinds} treats a shut
     * {@code BULKHEAD_DOOR} as airtight, so the far side genuinely is a separate room.
     */
    public Expedition sealBehindMe() {
        detachedFromRoom = true;
        record("seal_behind_me");
        return this;
    }

    /**
     * Mines {@code blocks}, each taking {@code secondsPerBlock}. If the player has not
     * sealed behind them, every block grows the room by one — the same dilution
     * {@code Atmosphere.inheritGas} applies for real, since total moles do not change
     * while volume does. Stops early the instant the reserve would black the player out.
     */
    public Expedition mine(int blocks, double secondsPerBlock) {
        for (int i = 1; i <= blocks && failure == null; i++) {
            if (!detachedFromRoom) {
                room.setVolumeBlocks(room.volumeBlocks() + 1);
            }
            tick(secondsPerBlock, WORKING_ACTIVITY);
            record("mine_block_" + i);
        }
        return this;
    }

    /** Standing still — recovering air, or just letting a candle catch up. */
    public Expedition waitSeconds(double seconds) {
        tick(seconds, RESTING_ACTIVITY);
        record("wait");
        return this;
    }

    /**
     * Mines toward {@code count} pieces of a specific ore, not just generic rock.
     *
     * <p>An ore vein is not every block along a tunnel — most of what a pickaxe hits on
     * the way is barren rock. {@code searchBlocksPerOre} is a documented estimate, not a
     * measured worldgen density (that would need a survey of the actual vein-frequency
     * config, tracked as future work): every block still costs the same time and, if not
     * sealed behind, the same dilution as {@link #mine}, so raising this constant is the
     * knob to turn if a real ore survey ever gives a better number.
     */
    public Expedition mineForOre(String oreId, int count, double secondsPerBlock,
                                 int searchBlocksPerOre) {
        mine(count * searchBlocksPerOre, secondsPerBlock);
        if (failure == null) {
            inventory.merge(oreId, count, Integer::sum);
            record("mined_" + count + "x_" + oreId);
        }
        return this;
    }

    /** Adds items straight to inventory — the kit's own starting loadout, not mined. */
    public Expedition withItems(String itemId, int count) {
        inventory.merge(itemId, count, Integer::sum);
        record("with_" + count + "x_" + itemId);
        return this;
    }

    public int count(String itemId) {
        return inventory.getOrDefault(itemId, 0);
    }

    /** Crafts {@code resultId} once, consuming real ingredients from {@code CraftingTree}. */
    public Expedition craft(String resultId) {
        return craft(resultId, 1);
    }

    /**
     * Crafts {@code resultId} {@code times} times. Refuses — loudly, via exception, the
     * same "never trust a silent shortfall" rule the mod's own recipes follow — if
     * inventory does not actually have what the real recipe costs.
     */
    public Expedition craft(String resultId, int times) {
        CraftingTree.Source source = findCraftable(resultId, null);
        for (int i = 0; i < times; i++) {
            apply(source);
        }
        record("craft_" + times + "x_" + resultId);
        return this;
    }

    /**
     * For results with more than one route (e.g. {@code iron_ingot} smelts from either
     * {@code hematite_ore} or {@code iron_powder}) — picks the recipe whose input matches.
     */
    public Expedition craftFrom(String resultId, String inputId, int times) {
        CraftingTree.Source source = findCraftable(resultId, inputId);
        for (int i = 0; i < times; i++) {
            apply(source);
        }
        record("craft_" + times + "x_" + resultId + "_from_" + inputId);
        return this;
    }

    private CraftingTree.Source findCraftable(String resultId, String inputIdOrNull) {
        for (CraftingTree.Source source : CraftingTree.sources()) {
            String result = switch (source) {
                case CraftingTree.Shaped s -> s.result();
                case CraftingTree.Shapeless s -> s.result();
                case CraftingTree.Cooking c -> c.result();
                default -> null; // WorldSource/Transformation: not a bench/furnace recipe
            };
            if (!resultId.equals(result)) {
                continue;
            }
            if (inputIdOrNull == null || matchesInput(source, inputIdOrNull)) {
                return source;
            }
        }
        throw new IllegalStateException("no craftable recipe for " + resultId
                + (inputIdOrNull == null ? "" : " from " + inputIdOrNull));
    }

    private boolean matchesInput(CraftingTree.Source source, String inputId) {
        return switch (source) {
            case CraftingTree.Cooking c -> inputId.equals(c.input());
            case CraftingTree.Shapeless s -> s.inputs().containsKey(inputId);
            case CraftingTree.Shaped s -> s.keys().containsValue(inputId);
            default -> false;
        };
    }

    private void apply(CraftingTree.Source source) {
        switch (source) {
            case CraftingTree.Shapeless s -> {
                s.inputs().forEach(this::take);
                inventory.merge(s.result(), s.count(), Integer::sum);
            }
            case CraftingTree.Shaped s -> {
                Map<String, Integer> counts = new HashMap<>();
                for (String row : s.pattern()) {
                    for (char c : row.toCharArray()) {
                        String id = s.keys().get(c);
                        if (id != null) {
                            counts.merge(id, 1, Integer::sum);
                        }
                    }
                }
                counts.forEach(this::take);
                inventory.merge(s.result(), s.count(), Integer::sum);
            }
            case CraftingTree.Cooking c -> {
                take(c.input(), 1);
                inventory.merge(c.result(), 1, Integer::sum);
                // A furnace running in the sealed home base costs time, not tank air —
                // it is not out mining, so this deliberately calls waitSeconds, not mine.
                waitSeconds(c.timeTicks() / 20.0);
            }
            default -> throw new IllegalStateException("not a bench/furnace source: " + source);
        }
    }

    private void take(String itemId, int amount) {
        int have = inventory.getOrDefault(itemId, 0);
        if (have < amount) {
            throw new IllegalStateException(
                    "need " + amount + "x " + itemId + " but only have " + have);
        }
        inventory.put(itemId, have - amount);
    }

    private void tick(double totalSeconds, double activity) {
        double remaining = totalSeconds;
        while (remaining > 1.0e-9 && failure == null) {
            double dt = Math.min(SUB_STEP_SECONDS, remaining);
            remaining -= dt;
            elapsedSeconds += dt;

            boolean tankSupplying = suitSeals && wearingSealed && tankMol > 0;
            double roomPpO2 = room.partialPressureKPa(Gas.OXYGEN);
            double ppO2 = Consciousness.inspiredPpO2(tankSupplying, !detachedFromRoom, roomPpO2);

            // SuitLifeSupport.tickWear's own "sealed" gate: HELMET_SEAL, TANK_MOUNT and
            // REGULATOR all stress together whenever the suit is actually holding
            // pressure, independent of whether the tank happens to be empty this exact
            // instant.
            if (suitSeals && wearingSealed) {
                sealedSeconds += dt;
            }

            if (tankSupplying) {
                double drainMultiplier = regulatorRepaired ? 1.0 : 2.0;
                tankMol = Math.max(0, tankMol - NOMINAL_TANK_DRAIN_MOL_PER_S * drainMultiplier * dt);
            } else if (!detachedFromRoom) {
                Breathing.breathe(room, dt, METABOLISM_SCALE);
            }
            // Detached with an empty tank and no enclosure: vacuum. inspiredPpO2 already
            // returned 0 for that case; nothing further to remove.

            // The scrubber and any lit candles are bolted to the room, not the player —
            // ScrubberBlockEntity.serverTick and OxygenCandleBlockEntity both tick off
            // the world clock, with no player-presence check at all, so both keep
            // working in the room whether the player is standing there or out on an
            // EVA. Unlike Breathing (the player's own consumption), these are NOT
            // gated by detachedFromRoom - gating them was this model's own bug, caught
            // when this scenario needed the scrubber to keep working during a real trip.
            if (scrubberCapacityMol > 0) {
                double ppCO2 = room.partialPressureKPa(Gas.CARBON_DIOXIDE);
                double want = Scrubber.absorbedMol(ppCO2, dt);
                double absorbed = room.removeGas(Gas.CARBON_DIOXIDE, Math.min(want, scrubberCapacityMol));
                scrubberCapacityMol -= absorbed;
            }
            if (!litCandlesSecondsRemaining.isEmpty()) {
                double totalO2ThisStep = 0;
                for (int i = litCandlesSecondsRemaining.size() - 1; i >= 0; i--) {
                    double left = litCandlesSecondsRemaining.get(i);
                    double burning = Math.min(dt, left);
                    totalO2ThisStep += burning * CANDLE_O2_MOL_PER_S;
                    double after = left - dt;
                    if (after <= 0) {
                        litCandlesSecondsRemaining.remove(i);
                    } else {
                        litCandlesSecondsRemaining.set(i, after);
                    }
                }
                if (totalO2ThisStep > 0) {
                    room.addGasAt(Gas.OXYGEN, totalO2ThisStep, 340.0); // RELEASE_TEMP_K
                }
            }

            reserve = Consciousness.step(reserve, ppO2, activity, dt);
            if (failure == null && reserve < Consciousness.UNCONSCIOUS_BELOW) {
                failure = new Step("UNCONSCIOUS", elapsedSeconds, roomPpO2, reserve, tankMol,
                        room.volumeBlocks());
            }

            // Independent of the air question entirely: AtmosphereEvents.applyHypothermia
            // runs regardless of what the player is breathing, because heat and oxygen
            // are two separate ways the same cold rock can hurt someone. Detached means
            // exposed to the bare rock; the sealed room stays at whatever it was created
            // at (this model never applies ThermalRelaxation to it).
            double ambientK = detachedFromRoom ? AMBIENT_ROCK_TEMP_K : room.temperatureK();
            coreTemperatureK = Hypothermia.step(coreTemperatureK, ambientK, thermalLayerRepaired,
                    activity, dt);
        }
    }

    private void record(String action) {
        trace.add(new Step(action, elapsedSeconds, room.partialPressureKPa(Gas.OXYGEN), reserve,
                tankMol, room.volumeBlocks()));
    }

    public List<Step> trace() {
        return List.copyOf(trace);
    }

    /** Present once the reserve has crossed into {@code UNCONSCIOUS} — the scenario failed here. */
    public Optional<Step> failure() {
        return Optional.ofNullable(failure);
    }

    public double reserve() {
        return reserve;
    }

    public RoomState room() {
        return room;
    }

    public double tankMol() {
        return tankMol;
    }

    public double coreTemperatureK() {
        return coreTemperatureK;
    }

    public Hypothermia.Severity hypothermiaSeverity() {
        return Hypothermia.classify(coreTemperatureK);
    }

    /** Total time the suit has spent actually sealed - what stresses HELMET_SEAL,
     *  TANK_MOUNT and REGULATOR, per {@code SuitLifeSupport.tickWear}. */
    public double sealedSeconds() {
        return sealedSeconds;
    }
}
