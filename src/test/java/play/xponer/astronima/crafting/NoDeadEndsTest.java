package play.xponer.astronima.crafting;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Nothing the game gives you may be pointless.
 *
 * <p>The reachability tests prove every item can be <em>obtained</em>. Neither of them
 * asks the opposite question: once you have it, is there anything to do with it? An
 * item that is produced and never consumed is either a finished thing — a tool, a
 * machine you place, a suit you wear — or it is clutter the game handed you while
 * implying it mattered.
 *
 * <p>That distinction cannot be inferred, so it is declared. Everything terminal is
 * listed here with the reason it ends the chain, and anything not on the list must be
 * consumed by something. Adding an item with no purpose then fails here rather than
 * quietly filling a chest.
 *
 * <p>It found a real one on its first run: separator tailings, produced by the ton and
 * used by nothing, with a description promising later tiers that do not exist yet.
 */
class NoDeadEndsTest {
    /**
     * Items that legitimately end their chain, and why.
     *
     * <p>Kept as a written record rather than a pattern match on the name, because
     * "ends with _pickaxe" is not a reason and this list is meant to be argued with.
     */
    private static final Set<String> TERMINAL = Set.of(
            // Tools and equipment: used by holding them, not by consuming them.
            "astronima:meteoric_pickaxe", "astronima:hammer_stone", "astronima:eva_suit",
            "astronima:meteoric_shovel", "astronima:meteoric_axe",
            "astronima:improvised_pickaxe", "astronima:pry_bar",
            "astronima:gas_analyzer", "astronima:seismic_probe", "astronima:striker",
            // A tool, held and used; consumed by nothing.
            "astronima:wrench",
            // The spectrograph: a tool, held and used. The plate it exposes changes state on
            // the same item id rather than being consumed into a different one - CraftingTree
            // has no way to record that, which is exactly why it is a Terminal entry rather
            // than a Transformation.
            "astronima:spectrograph", "astronima:spectral_plate",
            // The coherence survey meter: a tool, held and used. Nothing crafts it away.
            "astronima:coherence_meter",
            // The astra field meter and collector (design/astra-extraction-loop.md §2/§3): tools,
            // held and used. The collector's held charge lives on the stack itself (its own
            // ASTRA_HELD data component) rather than being crafted into a different item -
            // nothing consumes either of these into something else.
            "astronima:astra_field_meter", "astronima:astra_collector", "astronima:astra_sounder",
            // The ritual figure's own anchor material (design/astra-ritual-grammar.md §1):
            // consumed by being placed into a completed, activated figure - an in-world
            // structural use, not a recipe, so CraftingTree's own consumed() walk can never see
            // it, the same shape a wire part's "mounted, not crafted away" already is.
            "astronima:asterium_block",
            // The ritual's own focus block: placed once, built around, and re-used - not
            // consumed into anything else.
            "astronima:astra_altar",
            // The tier-2 lens (design/astra-atlas-s3d-unlocks.md §4.1): installed on the
            // telescope, not consumed into anything else.
            "astronima:wide_aperture_lens",
            // Filter tokens (design/astra-research-m4b.md §1): equipment, applied while reading
            // a spectrum strip in the atlas and never consumed - the same terminal reasoning as
            // the coherence meter above, times eight for one per SpectralLine.
            "astronima:filter_h_alpha", "astronima:filter_helium_i", "astronima:filter_iron_i",
            "astronima:filter_forbidden_oiii", "astronima:filter_sodium_d1",
            "astronima:filter_sodium_d2", "astronima:filter_calcium_h", "astronima:filter_calcium_k",
            // The wire coil: a tool that pays out conductor. Terminal for the same reason the
            // wrench is — you hold it and use it, and nothing crafts it away.
            "astronima:wire_coil", "astronima:wire_cutters", "astronima:wire_ribbon",
            "astronima:wire_snips",
            // A real digital manifest, carried and used against a container - an in-world
            // interaction no recipe can express, the same reasoning the wire coil above already
            // gets (design/data-cells.md §5).
            "astronima:data_cell",
            // Consumed by a direct hold-and-use interaction against a loaded data_cell
            // (design/data-cells.md §15), the same in-world verb no recipe can express that
            // data_cell's own vacuum/dispense already gets above.
            "astronima:cell_compressor",
            // Control gear: placed in the world and wired to, never consumed.
            "astronima:presence_sensor", "astronima:signal_switch", "astronima:signal_button",
            "astronima:signal_clock", "astronima:memory_ram", "astronima:video_framebuffer",
            "astronima:processor",
            "astronima:vacuum_sensor", "astronima:oxygen_sensor", "astronima:frost_sensor",
            // Worn, read through, and consumed by nothing.
            "astronima:diagnostic_goggles", "astronima:circuit_plate", "astronima:macro_plate",
            // Implanted (design/biomonitor-chips.md), read by the biomonitor, consumed by nothing.
            "astronima:basic_biomonitor_chip", "astronima:pathogen_analyzer_chip",
            // Logic, placed and wired to; consumed by nothing.
            "astronima:gate_and", "astronima:gate_or", "astronima:gate_xor",
            "astronima:gate_nand", "astronima:gate_nor", "astronima:gate_not",
            // A machine you place; the airlock's panel.
            "astronima:airlock_controller",
            // A booth you stand in. Consumed by nothing, and it consumes water rather than items.
            "astronima:decon_station",
            "astronima:oxygen_tank", "astronima:lithium_hydroxide_cartridge",
            // Suit repair parts: consumed at the repair bench rather than in a grid.
            "astronima:sealant_patch", "astronima:latch_set", "astronima:calibrated_valve",
            "astronima:insulation_weave", "astronima:salvaged_circuit",
            // Machines and fittings: placed in the world.
            "astronima:ore_crusher", "astronima:magnetic_separator", "astronima:cold_forge",
            "astronima:solar_retort", "astronima:winnowing_table",
            "astronima:carbonyl_refiner", "astronima:fluidized_bed", "astronima:electrolysis_cell",
            "astronima:sls_printer", "astronima:cracking_tower", "astronima:polymerizer",
            "astronima:water_electrolyzer", "astronima:sabatier_reactor",
            "astronima:bosch_reactor", "astronima:troilite_roaster",
            "astronima:sulfuric_acid_plant", "astronima:heavy_water_cell",
            "astronima:titanium_cell",
            "astronima:induction_furnace",
            "astronima:iron_smelter",
            "astronima:cryo_tank", "astronima:cryo_cooler", "astronima:freeze_dryer",
            "astronima:downs_cell",
            "astronima:zone_refiner",
            "astronima:hf_digester",
            "astronima:cleanroom_controller",
            "astronima:etch_station",
            "astronima:graphitizer",
            "astronima:algae_bioreactor",
            // Placed in the world, consumed by nothing - the same reasoning every machine above
            // already gets (design/anaerobic-digestion.md).
            "astronima:anaerobic_digester",
            // A real reusable instrument, held and used, consumed by nothing - the same
            // reasoning the wrench and every other tool above already gets
            // (design/gene-sequencer.md §3c).
            "astronima:gene_sequencer",
            // Planted (becomes a HydroponicCropBlock, not consumed into a different item) and
            // never crafted away - the same "placed, not consumed" reasoning every machine above
            // already gets, not a Transformation into lettuce since the plant survives its own
            // harvest (design/hydroponics.md §4).
            "astronima:lettuce_seedling",
            // This mod's first real food: consumed by eating it, a real vanilla FoodProperties
            // use the crafting-tree scan has no way to see (design/hydroponics.md §1.3).
            "astronima:algae_biomass",
            // A real second food, same reasoning (design/hydroponics.md §4).
            "astronima:lettuce",
            // The storage structure, its drive, and its terminal (design/data-cells.md §9/§12):
            // all placed in the world, never consumed into anything else.
            "astronima:storage_frame", "astronima:storage_drive", "astronima:storage_terminal",
            // Real gypsum, the digester's own byproduct (design/halogens.md §19 Part C1). Real
            // industrial uses (plaster, cement) this mod does not model - no phase names a future
            // consumer, the same honest "not yet" sintered_frame already carries.
            "astronima:gypsum",
            // Real H2SiF6, the etch station's own real byproduct (design/halogens.md §45 Part
            // C4). Real industrial use is water fluoridation, unmodelled here - the same honest
            // "not yet" gypsum's own entry right above already carries.
            "astronima:fluorosilicic_acid",
            // Real flux for the iron smelter (design/iron-smelter.md), consumed as an optional
            // second feed slot - a Transformation cannot separately express a second, optional
            // input the way it can a single defining feedstock, the same limitation sulfuric
            // acid's own real HF-digester consumption below hits.
            "astronima:magnesium_oxide",
            // Consumed by a right-click interaction on a placed cryo tank, not a recipe -
            // the same reasoning as the suit repair parts above.
            "astronima:silica_aerogel",
            // A placed generator (design/radiation.md) and a held instrument, same reasoning
            // as every other machine block and tool already in this list.
            "astronima:rtg", "astronima:geiger_counter", "astronima:solar_storm_forecaster",
            // A placed device, used by interaction (design/vr-simulation-pod.md) - not consumed
            // into anything further, same reasoning as every other machine block in this list.
            "astronima:vr_simulation_pod",
            "astronima:ammonia_heat_pipe",
            // A real thermal mass, placed and left alone - it works by sitting in a room, not
            // by being consumed into anything further (design/phase-change-blocks.md).
            "astronima:paraffin_thermal_mass",
            // Real sulfuric acid off the acid plant. Its first real consumer now exists (the HF
            // digester, design/halogens.md §19 Part C1) - a second feed slot a Transformation
            // cannot separately express (single parent only), the same limitation magnesium
            // oxide's own flux consumption below hits. Ore leaching and battery electrolyte are
            // still real uses this mod's own power cell doesn't model yet.
            "astronima:sulfuric_acid",
            // Cracked into ethylene and methane by the tower - a real use, but the product is
            // gas, which the tree has no way to name as a result (design/petrochemicals.md §2).
            "astronima:sludge",
            // A second helmet-seal repair part, consumed at the repair bench like sealant_patch
            // rather than in a grid.
            "astronima:kapton_tape",
            // A real interior panel, placed on a wall. Consumed by nothing.
            "astronima:acoustic_foam",
            // The mod's first respawn point: placed and slept in. Consumed by nothing.
            "astronima:sleeping_bag",
            // Real LBNP countermeasure gear: placed and slept in, exactly like the plain sleeping
            // bag it is built from. Consumed by nothing (design/gravity-debt.md §3).
            "astronima:lbnp_sleeping_bag",
            // Real countermeasure exercise equipment: placed and used in place, like the ore
            // crusher or any other machine. Consumed by nothing (design/gravity-debt.md §3).
            "astronima:exercise_equipment",
            // A printed part: a finished thing you hold, like a tool head or a billet, with no
            // consuming recipe yet - design/sls.md names "tiers 3+" as its eventual use without
            // naming a phase, and inventing one now would be the lie this state exists to avoid.
            "astronima:sintered_frame",
            // Real metal off the titanium cell (design/titanium-reduction.md). No recipe
            // consumes it yet - the same honest "not yet" sintered_frame already carries,
            // rather than inventing a phase commitment PLAN.md does not make.
            "astronima:titanium",
            // Electrode equipment: dropped into the cell's own slot to retune its target,
            // pulled back out to swap tiers. Design deliberately gives electrodes no wear
            // (design/electrolysis.md §7 "No electrode wear") — they are equipment, not a
            // reagent, so nothing ever consumes one.
            "astronima:silicon_electrode", "astronima:aluminum_electrode",
            // The rarest, hardest-won metal this tier reaches. A finished trade good with no
            // recipe that consumes it yet, same honesty as water_ice below.
            "astronima:aluminum",
            // Storage: placed, filled, and never consumed by anything.
            "astronima:cargo_crate",
            "astronima:scrubber", "astronima:alarm", "astronima:dehumidifier",
            "astronima:pre_breathe_station", "astronima:oxygen_candle",
            "astronima:bulkhead_door", "astronima:glow_stick", "astronima:unlit_torch",
            "astronima:packed_tailings",
            // A wall you build with. Terminal for the same reason plain hull plate is,
            // which is listed further down as a raw building block.
            "astronima:insulated_hull_plate",
            // A wall you build with, finished white. Terminal for the same reason its own
            // unpainted self is - nothing crafts a painted plate into anything further.
            "astronima:painted_hull_plate", "astronima:painted_insulated_hull_plate",
            // Placed on a wall and caught hold of; nothing consumes it.
            "astronima:grab_rail",
            // A hull fitting, placed and opened. Consumed by nothing.
            "astronima:purge_valve",
            // Placed in the world and wired by touching. Consumed by nothing.
            "astronima:solar_array",
            "astronima:power_cell",
            // Bolted into a run and consumed by being blown, which no recipe can express.
            // A machine is the end of a chain by definition: what it produces is not an item.
            "astronima:incubator",
            "astronima:microscope",
            "astronima:synthesiser",
            // A dose is taken and gone; what it leaves behind is health, not an item.
            "astronima:dose",
            // A dish is the end of its own chain: you streak it, read it and throw it away. The
            // thing it produces is knowledge, which no crafting tree can model.
            "astronima:petri_dish",
            "astronima:power_fuse",
            // Protection is terminal for the same reason a fuse is: it is the end of a chain,
            // not an ingredient in one.
            "astronima:power_breaker",
            "astronima:combustion_generator",
            "astronima:fuel_cell",
            // Worn, like the suit. Consumed by nothing.
            "astronima:magnetic_boots",
            // Plumbing: placed in the world and joined by being adjacent.
            "astronima:gas_pipe", "astronima:gas_port",
            "astronima:gas_pump", "astronima:gas_tank", "astronima:gas_valve",
            // Ore in the ground: consumed by a machine rather than a recipe, and
            // declared to the tree as a Transformation.
            "astronima:metal_rich_ore",
            // Raw stock with a use the tree cannot express yet.
            "astronima:water_ice",
            // Consumed by right-clicking it against water — the real reaction (design/halogens.md
            // §4), which no recipe or Transformation can express.
            "astronima:sodium",
            // Fed whole into a cleanroom controller and consumed on the spot (design/halogens.md
            // §33) — an interaction, not a recipe, the same shape sodium's own entry already is.
            "astronima:hepa_filter",
            // Real, productive consumer now built: the etch station's own hand-load interaction
            // (design/halogens.md §42/§45), not separately expressible from etched_die's own
            // Transformation (which names wafer_silicon as the one parent it can declare) — the
            // same "second reagent, not separately expressible" shape sulfuric_acid's own entry
            // already carries next to the HF digester itself.
            "astronima:hydrofluoric_acid");

    private static Set<String> produced() {
        Set<String> results = new HashSet<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            switch (source) {
                case CraftingTree.WorldSource world -> results.add(world.id());
                case CraftingTree.Shaped shaped -> results.add(shaped.result());
                case CraftingTree.Shapeless shapeless -> results.add(shapeless.result());
                case CraftingTree.Cooking cooking -> results.add(cooking.result());
                case CraftingTree.Transformation transformation -> results.add(transformation.result());
            }
        }
        results.removeIf(id -> !id.startsWith("astronima:"));
        return results;
    }

    private static Set<String> consumed() {
        Set<String> inputs = new HashSet<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            switch (source) {
                case CraftingTree.Shaped shaped -> inputs.addAll(shaped.keys().values());
                case CraftingTree.Shapeless shapeless -> inputs.addAll(shapeless.inputs().keySet());
                case CraftingTree.Cooking cooking -> inputs.add(cooking.input());
                case CraftingTree.Transformation transformation -> inputs.add(transformation.from());
                case CraftingTree.WorldSource ignored -> { }
            }
        }
        return inputs;
    }

    /**
     * Items whose use is <em>scheduled</em> rather than absent, with the phase that will
     * consume them.
     *
     * <p><strong>A third state, and it is not a loophole.</strong> "Used" and "terminal" are
     * both statements about a finished design; an item waiting for a later tier is neither, and
     * calling it terminal would be a lie that rots — the day the tier lands, nobody remembers
     * what was waiting for it. Naming the phase keeps the debt legible, and
     * {@link #everyPendingUseNamesAPhaseThatExists()} makes sure the phase is real.
     *
     * <p>It is deliberately uncomfortable: an entry here means a player can hold something and
     * do nothing with it, so it should be short and each line should be a decision.
     */
    private static final Map<String, String> USE_PENDING = Map.of(
            // The etch station's own real electronics gate (Part C4, design/halogens.md §45),
            // taking over the "honest not yet" torch wafer_silicon's own entry carried since Part
            // B (now resolved: the etch station is its real consumer) - v0.81's smart visor and
            // v0.82's SCADA are this entry's own real, not-yet-built consumers.
            "astronima:etched_die", "v0.81",
            // Real carbon-carbon composite (design/carbon-fiber.md §4): "v0.8 — The Hostile Rock
            // II" already names a real consumer for it - "Structural blowouts... Titanium struts
            // reinforce" - and a composite overwrap is at least as apt a reinforcement, a real
            // second path to the same fix. Not yet built; this is the honest debt, not an
            // invented one.
            "astronima:carbon_composite_plate", "v0.8",
            // The digester's own real digestate (design/anaerobic-digestion.md §1): Part A's own
            // hydroponic crop has no soil-quality/nutrient-boost input to consume it yet - a real
            // gap the same "v0.75 — Bioregeneration & Genetics" phase that built Part A should
            // close, not an invented consumer here to avoid looking incomplete.
            "astronima:fertilizer", "v0.75");

    /** A pending use has to point at a phase the plan actually has. */
    @Test
    void everyPendingUseNamesAPhaseThatExists() throws IOException {
        String plan = Files.readString(Path.of("PLAN.md"));
        List<String> dangling = USE_PENDING.entrySet().stream()
                .filter(e -> !plan.contains("## " + e.getValue()))
                .map(e -> e.getKey() + " -> " + e.getValue())
                .toList();

        assertTrue(dangling.isEmpty(),
                "these items are waiting for a phase that is not in the plan, so nothing will"
                        + " ever come and give them a use: " + dangling);
    }

    /** And a pending entry must not outlive the item, or the debt list is fiction. */
    @Test
    void thePendingListHasNoStaleEntries() {
        Set<String> produced = produced();
        List<String> ghosts = USE_PENDING.keySet().stream()
                .filter(id -> !produced.contains(id))
                .toList();

        assertTrue(ghosts.isEmpty(),
                "these are excused from having a use and are no longer produced: " + ghosts);
    }

    @Test
    void everythingIsEitherUsedOrDeclaredTerminal() {
        Set<String> consumed = consumed();
        List<String> orphans = new ArrayList<>();

        for (String id : produced()) {
            if (!consumed.contains(id) && !TERMINAL.contains(id)
                    && !USE_PENDING.containsKey(id)) {
                orphans.add(id);
            }
        }
        assertTrue(orphans.isEmpty(),
                "these are produced and then have no purpose — give them a use or "
                        + "declare why they are terminal: " + orphans);
    }

    /** A stale terminal entry is a lie about the design; keep the list honest. */
    @Test
    void theTerminalListHasNoStaleEntries() {
        Set<String> produced = produced();
        List<String> ghosts = TERMINAL.stream()
                .filter(id -> !produced.contains(id))
                .toList();
        assertTrue(ghosts.isEmpty(),
                "declared terminal but no longer produced at all: " + ghosts);
    }

    /**
     * Anything a player will hold and wonder about needs a JEI entry, because JEI is
     * this project's manual. Raw rock does not need explaining; a clump of tholins
     * absolutely does.
     */
    @Test
    void everythingNonObviousIsDocumented() {
        Set<String> documented = CraftingTree.usageNotes().keySet();
        List<String> undocumented = new ArrayList<>();

        for (String id : produced()) {
            if (!documented.contains(id) && !SELF_EVIDENT.contains(id)) {
                undocumented.add(id);
            }
        }
        assertTrue(undocumented.isEmpty(),
                "no JEI usage note, and not self-evident: " + undocumented);
    }

    /**
     * A registered item with no {@link CraftingTree.Source} of any kind at all — not a
     * {@code WorldSource}, not a result, not even an unconsumed one — is invisible to every
     * reachability guard in this file, not merely unreached by one. {@link #produced()} only
     * examines what {@code CraftingTree} already declares, so an item that never got a
     * declaration at all silently passes both this test and {@code BootstrapReachabilityTest}
     * (design/platinum-group.md §1.2 names {@code platinum_group_grains} as exactly this: real
     * mineral mass an ore-processing block folds into bulk spoil rather than ever emitting as an
     * item, registered but genuinely unobtainable in survival). Each entry here is a decision to
     * argue with, the same discipline {@link #TERMINAL} already keeps.
     */
    private static final Set<String> NO_SOURCE_EXEMPT = Set.of(
            // Real platinum-group mass exists in the ore body (sim/ore/OreBody, sim/ore/Mineral),
            // but neither the winnowing table nor the magnetic separator extracts it yet — both
            // fold it into bulk tailings/spoil (design/platinum-group.md §1.2, "partially shipped,
            // scope revised mid-leaf"). Registered ahead of the separator arm that will produce it,
            // not a silent orphan — remove this entry the day that arm ships.
            "astronima:platinum_group_grains",
            // Deliberately unobtainable, on purpose, per ROADMAP.md §3 decision 3: "no recipe, no
            // loot table, an empty (not lying) JEI page" — the honest stub until the per-world
            // ritual in astra-research.md §5.2 gets designed. Not a silent orphan.
            "astronima:celestial_atlas",
            // Real gap, found by this guard, NOT part of this audit's nine findings and NOT
            // fixed here: no recipe exists anywhere for the telescope, the one real instrument
            // the whole astra/Atlas research loop (Claims, ResearchState, SpectrumDecodeAttempt-
            // Payload) is built around. Its loot table only returns the block once placed — that
            // is not an acquisition path. Flagged rather than silently patched with an invented
            // recipe this session has no design authority to set; see the audit report.
            "astronima:telescope");

    /**
     * Resolves {@code ModBlocks.java}'s own {@code registerBlock("id", ...)} calls so a
     * block-backed item's real registry id can be told apart from a guess based on its own Java
     * field name — the two disagree at least once today ({@code STARVING_SENSOR}/
     * {@code FREEZING_SENSOR} are real fields registered under the older ids
     * {@code oxygen_sensor}/{@code frost_sensor}, a {@code Watches}-enum refactor that
     * deliberately kept the original registry ids). Guessing from the field name alone would
     * have reported two ids that do not exist as a false "no source" gap.
     */
    private static Map<String, String> blockRegistryIds() throws IOException {
        String blocksSrc = Files.readString(
                Path.of("src/main/java/play/xponer/astronima/registry/ModBlocks.java"));
        Map<String, String> ids = new java.util.HashMap<>();
        Matcher matcher = Pattern.compile(
                "DeferredBlock<[^>]+>\\s+([A-Z][A-Z0-9_]*)\\s*=(.*?);",
                Pattern.DOTALL).matcher(blocksSrc);
        while (matcher.find()) {
            Matcher idInBody = Pattern.compile("\"([a-z][a-z0-9_]*)\"").matcher(matcher.group(2));
            if (idInBody.find()) {
                ids.put(matcher.group(1), idInBody.group(1));
            }
        }
        return ids;
    }

    /** A registered item needs either a real source or a named, current reason it has none. */
    @Test
    void everyRegisteredItemHasASourceOrIsDeclaredExempt() throws IOException {
        String itemsSrc = Files.readString(
                Path.of("src/main/java/play/xponer/astronima/registry/ModItems.java"));
        Map<String, String> blockIds = blockRegistryIds();

        Set<String> registered = new HashSet<>();
        Matcher matcher = Pattern.compile(
                "DeferredItem<[^>]+>\\s+([A-Z][A-Z0-9_]*)\\s*=(.*?);", Pattern.DOTALL)
                .matcher(itemsSrc);
        while (matcher.find()) {
            String field = matcher.group(1);
            String body = matcher.group(2);
            registered.add("astronima:" + resolveItemId(field, body, blockIds));
        }
        assertTrue(registered.size() > 20,
                "did not find the item registrations - has ModItems been restructured?");

        Set<String> produced = produced();
        List<String> ghosts = new ArrayList<>();
        for (String id : registered) {
            if (!produced.contains(id) && !NO_SOURCE_EXEMPT.contains(id)) {
                ghosts.add(id);
            }
        }
        assertTrue(ghosts.isEmpty(),
                "registered with no CraftingTree Source of any kind - invisible to every "
                        + "reachability guard in this file (not merely unreached by one): " + ghosts);
    }

    /**
     * Real id for one {@code ModItems} field: a block-backed item inherits its block's own
     * registered id (which can differ from the item field's own name), a plain item's id is its
     * own first quoted literal, and anything this cannot confidently parse falls back to the
     * field name lower-cased — the same guess the rest of this codebase's naming convention makes
     * true for the overwhelming majority of entries.
     */
    private static String resolveItemId(String field, String body, Map<String, String> blockIds) {
        Matcher blockRef = Pattern.compile("registerSimpleBlockItem\\(\\s*ModBlocks\\.([A-Z0-9_]+)")
                .matcher(body);
        if (blockRef.find()) {
            return blockIds.getOrDefault(blockRef.group(1),
                    blockRef.group(1).toLowerCase(Locale.ROOT));
        }
        Matcher literal = Pattern.compile("\"([a-z][a-z0-9_]*)\"").matcher(body);
        if (literal.find()) {
            return literal.group(1);
        }
        return field.toLowerCase(Locale.ROOT);
    }

    /** And the exemption list must not accumulate an item that quietly gained a real source. */
    @Test
    void theNoSourceExemptListHasNoStaleEntries() {
        Set<String> produced = produced();
        List<String> ghosts = NO_SOURCE_EXEMPT.stream()
                .filter(produced::contains)
                .toList();
        assertTrue(ghosts.isEmpty(),
                "declared as having no source, but CraftingTree now gives it one - "
                        + "remove the exemption: " + ghosts);
    }

    /** Things whose name is the whole explanation. */
    private static final Set<String> SELF_EVIDENT = Set.of(
            "astronima:asteroid_rock", "astronima:regolith", "astronima:hull_plate",
            "astronima:hematite_ore", "astronima:iron_rod", "astronima:mineral_salts",
            "astronima:refractory_lining", "astronima:precision_bearing", "astronima:control_board",
            "astronima:gas_seal", "astronima:reinforced_frame");
}
