# design/ — the index

> **Generated from the documents themselves by `tools/design_index.py`.** Do not edit by hand —
> regenerate with `python tools/design_index.py`. The status column is each document's own
> `Status:` line, condensed; if a status here looks wrong, the document is what needs fixing.

Every design document declares a status in its first lines (rule 8's companion: a document that
cannot say whether it is current will be believed anyway). `DesignIndexTest` fails the build when a
document has no status line, or when this file is stale.

| Marker | Means |
|---|---|
| **built** | shipped and, where the document says so, guarded |
| **partial** | some phases in, some named as not |
| **designed** | written before code; nothing built from it yet |
| **superseded** | kept as history; something else is the design of record |

| Document | What it designs | Status | Its own words |
|---|---|---|---|
| [airlock.md](airlock.md) | Plan — The Airlock | **built** | The airlock works end to end |
| [albedo-paint.md](albedo-paint.md) | Albedo Paint (v0.62, first half) | **built** | built |
| [ammonia-heat-pipes.md](ammonia-heat-pipes.md) | Ammonia Heat Pipes (v0.6, adopted addition) | **built** | built |
| [anaerobic-digestion.md](anaerobic-digestion.md) | Anaerobic Digester: Waste to Methane and Fertilizer (v0.75 Part E) | **built** | built and gated, verified end to end via `scenario_anaerobic_digester_runs_with_no_power_at_all` |
| [animation.md](animation.md) | Plan — Moving Parts (machine-io.md M6) | **built** | A1 mutation-verified; A2/A3 code-complete and confirmed working in-game by the player |
| [asteroid-body-b1.md](asteroid-body-b1.md) | Leaf plan — B1, the bounded body | **designed** | leaf plan, written before code |
| [asteroid-body-b2.md](asteroid-body-b2.md) | Leaf plan — B2, gravity toward the rim | **designed** | leaf plan, written before code |
| [asteroid-body-resources.md](asteroid-body-resources.md) | Leaf plan — resource floors for the bounded body | **designed** | leaf plan, written before code, implemented |
| [asteroid-body.md](asteroid-body.md) | The body — the asteroid as a finite object | **designed** | decision taken 2026-08-21, written before code |
| [astra-atlas-redesign-v2.md](astra-atlas-redesign-v2.md) | The atlas, redesigned again — a real tree, not a sky with two lines on it | **built** | B1, B2 and B3 built and tested; B4 not yet |
| [astra-atlas-redesign.md](astra-atlas-redesign.md) | The atlas, alive — the research surface and the sky behind it | **built** | A1, A2, A3, A4 and A6 built and unit/mutation-tested; A5 (skybox tuning) already shipped separately as [sky.md](sky.m… |
| [astra-atlas-s1-depiction.md](astra-atlas-s1-depiction.md) | Leaf plan — S1: object depiction, one look everywhere | **built** | built (S1a + S1b), one revision recorded |
| [astra-atlas-s1c-per-object.md](astra-atlas-s1c-per-object.md) | Sub-leaf plan — S1c: an object looks like *itself*, not like its category | **designed** | sub-leaf plan, written before code |
| [astra-atlas-s2-entry.md](astra-atlas-s2-entry.md) | Leaf plan — S2: entry content, what a page actually says | **designed** | leaf plan, written before code |
| [astra-atlas-s2c-writing.md](astra-atlas-s2c-writing.md) | Sub-leaf plan — S2c: the writing | **designed** | sub-leaf plan, written before code — and most of it is not code at all |
| [astra-atlas-s3-progression.md](astra-atlas-s3-progression.md) | Leaf plan — S3: research progression, stages and costs | **built** | built (S3a + S3b + S3c + S3d-1 shipped in one pass; S3d-2 and S3d-3 still designed only, per their own documents) |
| [astra-atlas-s3c-completion.md](astra-atlas-s3c-completion.md) | Sub-leaf plan — S3c: the completion verb, and what a stage costs | **built** | built, revised once from a fact this document did not check - the stage-3 "Owns celestial_atlas" it designed was an u… |
| [astra-atlas-s3d-unlocks.md](astra-atlas-s3d-unlocks.md) | Sub-leaf plan — S3d: the gate, the guards, and what a claim actually gives | **partial** | partial - S3d-1 (grants and both guards) and S3d-2 (the `CraftingTree` gate) are built, plus S3d-3a's item half |
| [astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md) | Leaf plan — S4: navigation, the shape of the whole thing | **designed** | leaf plan, written before code |
| [astra-atlas-s4c-chart.md](astra-atlas-s4c-chart.md) | Sub-leaf plan — S4c: the chart tab, and the projection it lives on | **designed** | sub-leaf plan, written before code |
| [astra-atlas-s5-presentation.md](astra-atlas-s5-presentation.md) | Leaf plan — S5: presentation — the frame, the furniture, the motion, the sound | **partial** | partial — S5c started (sound, and the rail's first pulse) |
| [astra-atlas-scope.md](astra-atlas-scope.md) | The Atlas's scope — one book, more than one realm | **partial** | ◐ decision taken 2026-08-30; the Understanding realm's first real astra content built and proven the same day |
| [astra-atlas.md](astra-atlas.md) | The Atlas — umbrella plan: the five systems the research interface is made of | **partial** | partial - S3 (progression: stages, saved shape, completion verb, both guards) is built and mutation-verified; the oth… |
| [astra-content.md](astra-content.md) | Astra — the content plan | **designed** | adopted 2026-08-30 as the target shape (was: proposal) |
| [astra-core.md](astra-core.md) | Astra — the core, the field, and what magic actually is | **designed** | frame, agreed 2026-08-21 in conversation, written before code |
| [astra-crust-sounding.md](astra-crust-sounding.md) | Leaf plan — crust sounding, the tier's aspect system | **partial** | ◐ the model and the real instrument built and proven, 2026-08-30 — the real per-position glow colour not yet |
| [astra-extraction-loop.md](astra-extraction-loop.md) | Leaf plan — the field remembers: real depletion storage, the meter, and the collector | **built** | built, 2026-08-30 — leaf 2 complete |
| [astra-field-live.md](astra-field-live.md) | Leaf plan — the field, live: astra at a real position, and its first visible consequence | **partial** | ◐ built, 2026-08-30, not yet verified in `runClient` |
| [astra-incognita-gdd.md](astra-incognita-gdd.md) | the original "Astra Incognita" GDD | **superseded** | superseded |
| [astra-incognita.md](astra-incognita.md) | Astra Incognita — the magic layer | **superseded** | frame superseded 2026-08-21 by [astra-core.md](astra-core.md) — mechanisms still current |
| [astra-phenomena.md](astra-phenomena.md) | Astra — the visible half, and where the volume comes from | **designed** | adopted 2026-08-30 (was: proposal) |
| [astra-precipitation.md](astra-precipitation.md) | Leaf plan — precipitation: the first astra material, named and real | **built** | built, 2026-08-30. Roadmap leaf 4 of [astra-field-live.md](astra-field-live.md) §5. Depended on leaf 2 ([astra-extrac… |
| [astra-research-m1.md](astra-research-m1.md) | Leaf plan — M1: the research state model | **built** | built |
| [astra-research-m2a.md](astra-research-m2a.md) | Leaf plan — M2a: object nodes on the sky | **built** | built |
| [astra-research-m4a.md](astra-research-m4a.md) | Leaf plan — M4a: the first claim, drawn and resolvable | **built** | built |
| [astra-research-m4b.md](astra-research-m4b.md) | Leaf plan — M4b: the decode verb, a spectrum read for real | **built** | built, revised once already from real feedback, not yet playtested end to end |
| [astra-research.md](astra-research.md) | Astra Incognita: the research layer | **designed** | partial — M1 built (see [astra-research-m1.md](astra-research-m1.md)); M2-M6 design, written before code |
| [astra-ritual-grammar.md](astra-ritual-grammar.md) | Leaf plan — the ritual grammar's first pass, and the first real ritual | **partial** | ◐ the mechanic and a real, buildable multiblock both built and proven, 2026-08-30 — the live burnt-radius VFX and ric… |
| [astra-systems.md](astra-systems.md) | Astra — the systems | **designed** | adopted 2026-08-30 (was: proposal) |
| [astra-telescope.md](astra-telescope.md) | the telescope: a real instrument, not a picture on the screen | **partial** | rewrite (v2) — the interaction, camera and visual layer, again, after v1's own eyepiece render was rejected on sight |
| [barotrauma.md](barotrauma.md) | Plan — Barotrauma | **built** | built and mutation-verified — see §5. |
| [biomonitor-chips.md](biomonitor-chips.md) | The Biomonitor Chip Ladder (v0.35) | **built** | phase 1 built |
| [bioregeneration.md](bioregeneration.md) | Bioregeneration & Genetics (v0.75) | **designed** | scoped; Part D has its own leaf design now ([design/carbon-fiber.md](carbon-fiber.md)), nothing built yet |
| [breathing.md](breathing.md) | Breathing, Reserve and Consciousness | **designed** | design, written before code |
| [bus.md](bus.md) | Plan — Buses: eight lines as one gesture, and none of them a new thing to store | **built** | built and gametested |
| [calibration.md](calibration.md) | Calibration, drift, and the end of the slider | **built** | built |
| [carbon-fiber.md](carbon-fiber.md) | Carbon Closing: Graphite & Carbon Fiber (v0.75 Part D) | **built** | built and gated |
| [carbonate-calcination.md](carbonate-calcination.md) | Carbonate Calcination (breunnerite's own stated purpose) | **built** | built — `sim/ore/Calcination` (Minecraft-free, including the temperature-gated `bake()` added this pass), its full te… |
| [carbonyl.md](carbonyl.md) | Plan — v0.55a The Carbonyl Refiner | **built** | built, wired and gated |
| [cargo-crate.md](cargo-crate.md) | Plan — The Cargo Crate | **built** | built |
| [chemistry-loop.md](chemistry-loop.md) | Chemistry I: Closing the ISS Loop (v0.6, first slice) | **built** | built and gametested — the regenerative loop and the full sulfur chain (roasting and acid-finishing); see §5 for what… |
| [chemistry-tooltip.md](chemistry-tooltip.md) | Chemistry on the Item | **built** | built (§2's original three shapes), then extended — a fourth shape and vanilla-item coverage added later; see the Upd… |
| [chronic.md](chronic.md) | Chronic conditions | **partial** | sim core built |
| [circuit-editor.md](circuit-editor.md) | Plan — The circuit editor: a board you place parts on, not a list you fill in | **built** | specified here, built in this pass |
| [codex-calculator-c4a.md](codex-calculator-c4a.md) | Leaf plan — C4a, the first calculator, end to end | **built** | built 2026-08-21. `sim/codex/Calculator` + `Calculators` (the comminution calculator), `{calc:}` markup, the panel (`… |
| [codex-calculator.md](codex-calculator.md) | The codex calculator | **built** | C4a built 2026-08-21 — see [codex-calculator-c4a.md](codex-calculator-c4a.md) |
| [codex-disclosure.md](codex-disclosure.md) | Codex disclosure — locked knowledge, revealed by doing | **built** | built end to end — mechanism, granting, toast and real content — and green |
| [codex-rework.md](codex-rework.md) | The codex, reworked | **designed** | C0/C1/C2/C6/C7 shipped, on a different stack than planned below — see the implementation note |
| [commissioning.md](commissioning.md) | Plan — Commissioning: the player binds the devices | **built** | built |
| [computer.md](computer.md) | Plan — A computer you can actually build, and actually run programs on | **built** | Phases 1-5 built and gametested (`flattened()` memoised, `CLOCK`, `RAM`/`ROM` parts, bus wiring, the `FRAMEBUFFER` pa… |
| [contamination.md](contamination.md) | Plan — Getting a Poison Back Out of the Air | **built** | built, wired and gated |
| [cryogenics.md](cryogenics.md) | Cryogenics (v0.65) | **built** | built |
| [data-cells.md](data-cells.md) | Data Cells (v0.83) | **designed** | All four parts — E1 (the capacity model), E2 (the structure and drive block), E3 (the terminal and its real screen), … |
| [decontamination.md](decontamination.md) | Decontamination | **partial** | sim core built |
| [display.md](display.md) | Plan — The display: RAM you can see, not a shift register | **built** | built and gametested, §2.5's own tiling claim now taught, not just claimed, and the old block finally removed (§8) |
| [door-interlock.md](door-interlock.md) | Plan — The Door Interlock (L1, properly) | **built** | built |
| [electrical.md](electrical.md) | Plan — Electrical: wires you route, circuits that are solved | **built** | E0-E6 built, plus E11-E12 and E19. Wire is routed, drawn, persisted and carries power; logic lives in the wire layer … |
| [electrolysis.md](electrolysis.md) | Plan — Molten regolith electrolysis: ores.md Tier 3 | **built** | built and gametested (`ElectrolysisCellBlockEntity`, `scenario_electrolysis_cell_targets_the_installed_electrode`) |
| [eva-mobility.md](eva-mobility.md) | Leaf plan — true 6DOF EVA: orientation, push-off, and the tether | **designed** | ● §1 (orientation), §2 (push-off), §3 (the tether), and §3.5 (RCS thrust and the prograde/retrograde marker) all buil… |
| [fluidized-bed.md](fluidized-bed.md) | Plan — v0.55b The Fluidized-Bed Reduction Reactor | **partial** | built and gated server-side (B1–B4): sim core, `Mineral.ILMENITE`, ilmenite ore + worldgen, the crusher branch, the `… |
| [gene-sequencer.md](gene-sequencer.md) | Radiation-Hardened Crops via a Gene Sequencer (v0.75 Part C) | **built** | built and gated, verified end to end via `scenario_radiation_hardened_crop_survives_a_real_flare` |
| [gravity-debt.md](gravity-debt.md) | Physiology II: Gravity Debt (v0.78) | **built** | Parts A (osteopenia) and B (exercise/LBNP counters) built and gated; Part C (the centrifuge habitat) scoped at survey… |
| [halogens.md](halogens.md) | Halogens, Cleanrooms & Semiconductors (v0.7) | **built** | Part A built and gated (rock salt → sodium + chlorine, the Downs process) |
| [heavy-water.md](heavy-water.md) | Heavy Water Extraction (v0.62, second half) | **built** | built — the sim layer (`HeavyWaterCascade`), its full test plan, `/astronima heavywater`, and the real machine (`Heav… |
| [hostile-rock-2.md](hostile-rock-2.md) | The Hostile Rock II (v0.8) | **built** | Part A (solar storm forecasting) built and gated; Parts B (micrometeorites), C (triboelectric charging) and D (struct… |
| [hud-module.md](hud-module.md) | The HUD module | **built** | built and guarded |
| [hydroponics.md](hydroponics.md) | Hydroponics & Algae (v0.75 Part A) | **built** | A1 (algae bioreactor) and A2 (the lit greenhouse crop) are both built and gated, verified end to end via `scenario_al… |
| [indicators.md](indicators.md) | Field Indicators | **built** | reworked after play — see §6; the sync fault is §7. Implements PLAN.md rules 9 and 26. |
| [induction-furnace.md](induction-furnace.md) | Electric Induction Furnace (v0.33 tier 2) | **built** | built — the sim layer (`InductionMelting`), its full test plan, `/astronima induction`, and the real machine (`Induct… |
| [iron-smelter.md](iron-smelter.md) | Iron Smelter: Real Fluxing and Slagging (v0.33's last Tier 2 line) | **built** | built — `sim/metal/Fluxing` (Minecraft-free), its test plan and mutation record below, and the real machine (`IronSme… |
| [laboratory.md](laboratory.md) | The Medical Laboratory | **partial** | identification core |
| [machine-io.md](machine-io.md) | Plan — Machine I/O: where things go in, where they come out | **built** | M3/M4/M6/M7 done |
| [machines.md](machines.md) | Machines | **designed** | design, written after a justified rejection of the first attempt |
| [macronutrients.md](macronutrients.md) | Macronutrients (v0.75 Part B) | **built** | built and gated, verified end to end via `scenario_starving_one_macro_debuffs_and_drops_immunity` |
| [memory-chips.md](memory-chips.md) | Plan — RAM: a chip, not fourteen thousand hand-placed gates | **built** | specified here, built in this pass |
| [metallurgy.md](metallurgy.md) | Extractive Metallurgy, and the seam it shares with Astra Incognita | **designed** | design, written before code |
| [microgravity.md](microgravity.md) | Plan — v0.45 Microgravity & Locomotion | **built** | M1–M4 built, wired and gated; §7's hole is closed |
| [mold-growth.md](mold-growth.md) | Procedural Mold Growth (v0.28 follow-up) | **built** | built — `sim/MoldGrowth` and `sim/MoldBranching` (both Minecraft-free), their test plans and mutation records below, … |
| [ores.md](ores.md) | Ore and Extractive Metallurgy | **built** | all three tiers built and gametested |
| [oxygen.md](oxygen.md) | Plan — The Oxygen Economy | **built** | built and gametested |
| [pathogens.md](pathogens.md) | Pathogens | **partial** | sim core |
| [petrochemicals.md](petrochemicals.md) | Petrochemicals & Polymers (v0.58) | **built** | built and gametested |
| [phase-change-blocks.md](phase-change-blocks.md) | Phase-Change Material Blocks (v0.6, closing the phase) | **built** | built |
| [platinum-group.md](platinum-group.md) | Leaf plan — platinum-group metal | **partial** | partially shipped, scope revised mid-leaf |
| [plumbing-rebuild.md](plumbing-rebuild.md) | Plan — Rebuilding Plumbing, Properly | **designed** | plan only |
| [plumbing.md](plumbing.md) | Pipes and the Gas Network | **designed** | design, written before code |
| [power.md](power.md) | Plan — v0.5 Power, and the Heat It Arrives With | **built** | P1–P10 built, wired and gated |
| [presentation.md](presentation.md) | Presentation: interfaces, particles, sound, animation | **designed** | design, written before code |
| [processor.md](processor.md) | Plan — The processor, its instruction set, and the programs you write for it | **built** | built and gametested |
| [progression-economy.md](progression-economy.md) | Design — A real player-progression economy model | **built** | built |
| [progression.md](progression.md) | Progression and Guidance | **built** | built — every tier this mod has, covered |
| [radiation.md](radiation.md) | Radiation (v0.79, gamma only) | **partial** | building this session |
| [sky.md](sky.md) | The sky over the asteroid | **built** | S0–S5 built and iterated through many rounds of `runClient` feedback |
| [sls.md](sls.md) | Plan — v0.55c The Selective-Laser-Sintering Printer | **built** | built and gametested |
| [suit.md](suit.md) | The EVA Suit | **partial** | partially implemented; this document defines the finished system and is the contract the code must meet |
| [test-plan-gas.md](test-plan-gas.md) | Test Plan — the gas system | **designed** | plan |
| [thermal.md](thermal.md) | Plan — v0.4 Heat & View Factors | **built** | complete |
| [titanium-reduction.md](titanium-reduction.md) | Titanium Reduction (v0.33 tier 3 / closes the v0.55 vacuum-arc deferral) | **built** | built — the sim layer (`TitaniumReduction`), its full test plan, `/astronima titanium`, and the real machine (`Titani… |
| [tool-wear.md](tool-wear.md) | Tool Wear and the Tool Ladder | **designed** | design, written before code |
| [tools.md](tools.md) | Cold Forging and Tools | **designed** | design, written before code |
| [transmission.md](transmission.md) | Transmission | **built** | built |
| [ui-ldlib2-machines.md](ui-ldlib2-machines.md) | Machine screens, rebuilt on LDLib2 | **built** | built, all of it — machines (§1-§7), biomonitor (§8), airlock (§9), incubator (§10), microscope (§11), synthesiser (§… |
| [vfx-craft.md](vfx-craft.md) | Design — VFX craft: making an honest reading also worth looking at | **partial** | v1, v2, and S1's first build all rejected by the user; v3 planned here; S1 and S2 now built on Photon |
| [vr-simulation-pod.md](vr-simulation-pod.md) | The VR Simulation Pod (v0.55's last line) | **built** | phase 1 built — the pod block, the void dimension, creative-mode building inside it, and the "an explosion resets you… |
| [water-from-rock.md](water-from-rock.md) | Plan — Water from Rock (the solar retort) | **built** | built and mutation-verified — see §5. |
| [water-plumbing.md](water-plumbing.md) | Water Plumbing (v0.6) | **built** | built |
| [winnowing.md](winnowing.md) | Plan — The Winnowing Table (density separation) | **built** | built |
| [wire-parts.md](wire-parts.md) | Plan — Logic in the wire layer: parts the size of the wire, not blocks | **built** | specified here, built in this pass |
| [wrench.md](wrench.md) | Plan — The Wrench | **built** | built and verified |

---

## Where to start

[../ROADMAP.md](../ROADMAP.md) — which document, in which order, and what the current front is.
