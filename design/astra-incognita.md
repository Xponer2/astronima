# Astra Incognita — the magic layer

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — all of them, opened, not recalled (rule 10). Then decompose each part into sub-parts and
> write a plan for every leaf before writing any code. Every test is a player scenario, never an
> assertion on a number the code just computed (rule 11), and it enters through the door the
> player uses (rule 13). Plan the test before writing it (rule 12), then prove it can fail.

Status: **frame superseded 2026-08-21 by [astra-core.md](astra-core.md) — mechanisms still current.
The previous implementation is condemned; see §1.**

> **REVISED 2026-08-21 — read [astra-core.md](astra-core.md) first.** This document's *frame* —
> §0's "magic is macroscopic quantum coherence", §3, §4's Thaumcraft mapping, §5's `τ_observer`
> clamp, and §8.4–8.6 (the cavity, decoherence debt, burned ground) — is replaced. Magic now has a
> **source**: a metallic core that eats sunlight and emits a field called astra, which is
> everywhere, imperceptibly thin, and used up where you work. Coherence survives as **one subsystem
> among many**, not as the foundation. `astra-core.md` §1 is the exact change record.
>
> **Still current and still the reference, read from here:** §1 (the demolition record and what it
> cost), §2 (the refusals, as amended by `astra-core.md` §11), §6 (the spectral-line alphabet), §7
> (materials — no new ore, as amended), §9 (the whole presentation program: every effect is a
> calibrated instrument), §10 (the integration contract), and §11.1's progress record for what is
> actually built.

**Companion documents, both written for this branch and both useful without it:**
[presentation.md](presentation.md) — the mod-wide sensory standard (particles, sound, animation,
instrument aesthetic) whose steps P0/P1 this tier is blocked on; and
[codex-calculator.md](codex-calculator.md) — live calculators embedded in the codex that call the
real physics models, five of which belong to this tier.

---

## 0. The one-paragraph version

Magic in Astronima is **macroscopic quantum coherence**. The asteroid is cold, airless, still and
shielded — the four conditions a real laboratory spends millions to manufacture — and deep in the
rock there are volumes where quantum behaviour survives at a scale you can see. Coherence is not
an energy you generate and spend. It is a **quality of a place that you protect**, and everything
that makes a habitat livable — heat, machinery, light, radio, air, your own warm body — destroys
it. The magic tier is therefore not a second tech tree bolted alongside the science one. It is the
science tier turned against itself: *to do magic you must switch your factory off, pump the room
down, cool it, shield it, and leave.*

---

## 1. The demolition record

The shipped `magic/` package — 43 main classes, 8 test classes, ~2 600 lines — is removed in full.
This is not a taste judgement. Every item below is a named architecture rule broken, and the
reason none of it was caught is worth keeping.

| # | What is wrong | Evidence | Rule |
|---|---|---|---|
| 1 | **The entire branch is unobtainable in survival.** `astral_crystal`, `solar_shard`, `void_shard`, `gravity_shard` and `astral_wood` are declared `WorldSource` in `CraftingTree` with a sentence of prose each ("found in deep space asteroids"). There is no worldgen feature, no loot table, no drop and no machine anywhere in the mod that produces one. They exist only in the creative tab. | `CraftingTree.java:888,903,920`; nothing in `worldgen/` or any loot table names them | 6, and **33** — the reachability guard passed because `WorldSource` is taken on faith. A guard satisfied by prose |
| 2 | **The tested physics is dead code.** `PrismaticCollector` carries Wien's displacement law and Stefan–Boltzmann, and has **no consumer**. `PrismaticCollectorBlockEntity` re-implements collection from scratch with a different set of constants (`15.0 × sun`, `12.0`, `10.0 + 2n`, `18.0`) and never touches it. | `energy/PrismaticCollector.java` vs `PrismaticCollectorBlockEntity.java:47–90` | 13, 46 — and it escaped `ArchitectureRulesTest` because that guard walks `sim/` only, and this was written in `magic/` |
| 3 | **A gauge that freezes on its last good reading.** `genRate` and `fluxType` are assigned *before* the `if (rate > 0)` guard, and `setChanged()` is only called *inside* it. A collector that loses sky view goes on publishing its old generation rate for ever. | `PrismaticCollectorBlockEntity.java:84–89` | 26 — the exact fault the rule was written for, reintroduced |
| 4 | **Every magic test asserts arithmetic.** `assertEquals(5.015e-7, calculatePeakWavelengthMeters(5778.0))` proves that division works. `assertEquals(36.0, conduit.transmit(…, 40.0, 10.0, true))` proves that `40 × 0.9` is `36`. Not one of the eight test classes builds anything, ticks anything, or looks at anything a player could see. | `AetherEnergyTest`, `AstralResonanceAltarTest`, `EndgameMagicTest`, … | 11, 13 |
| 5 | **The flux type is a `String`** on the block entity (`"Solar"`, `"Cryo"`, `"Gravity"`, `"Void"`) while an `AetherType` enum exists three packages away. | `PrismaticCollectorBlockEntity.java:20` | 16, 39 |
| 6 | **`meteorite_iron_ingot` is smelted from `asteroid_rock` in a furnace** — one step, from the first block you dig, to an iron better than the one the whole ore→metal ladder exists to produce. | `CraftingTree.java:889` | 8 — a parallel tree, which is the thing the tier system exists to refuse |
| 7 | **The altar's "physics" is arithmetic with no referent.** `stability = 1.0 − 0.3·(wrong moon) − 0.1·(dirty blocks)`, on an asteroid that **has no moon**, with "dirty" undefined anywhere. | `altar/AstralResonanceAltar.java:50–58` | 8 |
| 8 | **The Void Shade contradicts the mod's stated tone.** LORE.md §1 records, in an explicit correction, that Astronima is *"не про монстров в тёмных коридорах"* — the horror is that vacuum kills by physics and without malice. A wall-phasing aggro mob spawned by a sanity meter is the other mod. | `magic/entity/VoidShadeEntity.java`; LORE.md §1 | 0.5.1.5 |
| 9 | **Five codex pages teach mechanics whose numbers match nothing.** `codex/magic/{altar,collector,conduit,madness,wand}.md` describe behaviour the code does not have, in a documentation system that has a guard specifically for this. | `assets/astronima/codex/magic/` | 30, 0.5.1.5 |
| 10 | **The endgame shells are three records and a `boolean`.** `PocketAsteroidOrbit`, `AstralTerraforming`, `SingularitySphere` — 142 lines that create nothing, consumed by nothing, tested by asserting their own constructors. | `magic/endgame/` | 13 |
| 11 | **The mod's entire `sounds.json` is six dead magic aliases.** All six entries are `magic.*`, all six point at vanilla sounds (`entity.blaze.shoot`, `block.beacon.ambient`, `ambient.cave`, `entity.phantom.ambient`…), **no `DeferredRegister` registers a single one**, so none can be played by its `astronima:` id — and the magic code plays the vanilla sounds directly instead. A hand-written resource file, registered by nothing, referenced by nothing. | `assets/astronima/sounds.json`; no `Registries.SOUND_EVENT` anywhere in `src/main` | 3, 13 |

**The general lesson, and it goes in PLAN.md as a rule:** *a package outside the guarded
directories is unguarded.* Seven architecture rules are mechanised by
`ArchitectureRulesTest`, and every one of them scopes itself to `sim/`, `client/` or the registry
classes. `magic/` was written as a sibling of all of them and inherited none of their gates —
2 600 lines with a green build the whole time. **Any new top-level package is either inside the
guards' perimeter on the day it is created, or it is a second mod with no rules.**

### 1.1 What is removed, exactly

| Kind | Items |
|---|---|
| Java (main) | all of `magic/**` — 43 files |
| Java (test) | all of `test/…/magic/**` — 8 files |
| Blocks | `prismatic_collector`, `core_matrix`, `spectral_pedestal`, `astral_wood` |
| Block entities | the three above, plus their `BlockReadings` arms and `PlumbingReadings.{collector,pedestal,coreMatrix}` |
| Items | `spectral_catalyst_wand`, four `lens_*`, `astral_crystal`, `meteorite_iron_ingot`, `solar_shard`, `void_shard`, `gravity_shard`, `singularity_sphere` |
| Entity | `void_shade` + its attributes + renderer registration |
| Registry | `MagicCreativeTab`, the `MAGIC` rung in `Tiers.java`, the magic block in `ModCreativeTabs` |
| Data | the magic arm of `CraftingTree`, `ModRecipeProvider` id map entries, `ModModelProvider` entries, en_us/ru_ru strings, all five codex pages |
| Commands | `MagicCommands` (`/astronima magic …`) |
| Ticker | `MadnessTicker`'s `EntityTickEvent` subscription |
| Sound | all six `magic.*` entries in `sounds.json` — which empties the file, and the replacement is datagen'd from a registered set (`design/presentation.md` §4.3) |

Removal is a phase of its own (§11, **A0**) and its exit gate is: `./gradlew build` green, `runData`
clean, `runClient` reaches the title screen, and `TierTest` / `NoDeadEndsTest` / `JeiCoverageTest`
pass with the rung gone.

---

## 2. The refusal

Five things this layer will not be, stated first because every one of them is the path of least
resistance and the previous attempt took all five.

1. **Not a second energy network.** There is a power tier with wires, breakers, fuses and a pixel
   router. A parallel "flux" that flows down beams is the same mechanic with different constants,
   which rule 8 exists to refuse.
2. **Not a parallel material tree.** No magic ore, no magic ingot, no crystal that falls out of
   the sky. Every material in this tier is a **purity grade or an alloy of something the science
   tier already makes** (§7). If magic needs a mirror, it needs the carbonyl refiner's nickel.
3. **Not a sanity bar with hallucinations.** Screen-shake, phantom sounds and forced levitation
   are a punishment the player cannot instrument, which breaks rule 7 at the root. The price of
   this tier is paid in **instrument reliability** (§8.5), which is the most frightening currency
   a mod like this has and is also what actually happens.
4. **Not monsters.** LORE.md already refused this once and in writing.
5. **Not astrology.** No moon phases (no moon), no constellations that grant bonuses. The sky
   matters, but it matters the way it matters to an observatory: the sun is a noise source, a
   flare aborts a run, and the perihelion cycle already planned for v0.84 is the only calendar.

---

## 3. The frame

### 3.1 Why coherence is the right answer

Thaumcraft's actual loop, stripped of its fantasy: **the world has a hidden layer that only your
instruments can see; learning to read it is the progression; and looking at it changes it.** That
is not an analogy for quantum mechanics — it is a description of it. The mapping is not forced,
and every piece of it is a thing that is true:

- Decoherence is caused by *the environment measuring the system*. Heat, light, gas, vibration
  and stray fields are literally what destroys quantum behaviour.
- Coherence times run from nanoseconds at room temperature to **hours** in the right conditions
  (nuclear spins in isotopically pure silicon at millikelvin). The span is real and enormous, and
  the whole of it is bought by engineering the environment.
- Cosmic rays cause **correlated, run-ending errors** in superconducting qubits. This is a
  known, published, expensive problem — and it means a solar flare genuinely ruins your work.
- Interference fringe **visibility is the readout**. Contrast falls as `exp(−t/τ)`. The pretty
  picture *is* the measurement, which is the answer to "make the VFX not be decoration".

### 3.2 The fiction it attaches to

LORE.md already has the hook and does not need a new one. Helios-7 was sent because of *"аномальные
температурные и радиационные колебания"*; Apex dug too deep and found ice lenses. The secret layer
becomes:

> The ice lenses are not only biology. Deep, cold, dark and undisturbed for four billion years,
> the rock around them holds states that have never been measured. Apex's drills measured them.
> The "anomalous fluctuations" Helios-7 was sent to survey are that collapse, still spreading.
> You are the second party to arrive with instruments, and the first with any idea what you are
> looking at.

This is a horror premise with no monster in it, which is the mod's register exactly.

---

## 4. Thaumcraft, translated

| Thaumcraft | Astra Incognita | The real thing |
|---|---|---|
| Vis / aura in a chunk | **Coherence time τ of a volume** — not stored, not spent; protected or destroyed | decoherence theory, T₂ |
| Aspects — the hidden alphabet | **Spectral lines** — every material has a fingerprint you read off a plate | atomic spectroscopy: how we know what stars are made of |
| Thaumonomicon | **The plate archive** — physical glass plates in a cabinet, each one a spectrum you took | observatories filed plates until the 1990s |
| Goggles of Revealing | **The interference viewer** — the only way to see a superposed state without ending it | — |
| Node hunting | **The coherence survey** — finding cold, quiet, shielded pockets | siting a quantum lab / LIGO |
| Infusion altar | **The cavity** — a trap you build, pump, cool, shield and then *leave* | optical cavities, ion traps, matter-wave interferometry |
| Wand + foci | **The probe** — a handheld coherent source; "foci" are modes of one instrument | — |
| Warp | **Decoherence debt** — your instruments start agreeing when they should not | an entangled detector gives correlated outcomes |
| Taint | **Burned ground** — volumes measured so hard they are classically pinned for ever | — |
| Golems | *refused* — automation is the SCADA tier's job (v0.82) | — |

---

## 5. The model — τ, and why every term is a system you already own

**One number, six causes, and the causes are the entire rest of the mod.** Decoherence rates add:

```
1/τ  =  1/τ_thermal + 1/τ_vibration + 1/τ_radiation + 1/τ_field + 1/τ_gas + 1/τ_observer
```

That single line is the whole design. It means **the worst term dominates**, so there is always
exactly one thing worth fixing next, and the instrument that shows which one is the instrument
that teaches the system.

| Term | Driven by | Which existing system | The fix, and the tier it comes from |
|---|---|---|---|
| `τ_thermal` | temperature of the cavity | v0.4 thermal sim, already per-block | passive radiator → LN₂ → LHe → dilution stage (v0.65 cryogenics) |
| `τ_vibration` | local sound pressure in dB | `sim/Acoustics` — **already models dB and already has `REST_BLOCKED_ABOVE_DB = 60.0`** | shut the plant down, or a pneumatic isolation table (gas tier), or distance |
| `τ_radiation` | ambient dose | v0.79 radiation | rock overburden, water jacket, and **timing runs between flares** (v0.8 forecasting) |
| `τ_field` | live unshielded cable within range | the wire/power tier | mu-metal shield — **nickel-iron, which the magnetic separator already produces** |
| `τ_gas` | room pressure | the gas sim, which knows kPa exactly | pump down; the existing gas pump gets a second stage |
| `τ_observer` | **you, in the room** | the physiology tier — a 310 K body that breathes, moves and carries powered electronics | **there is no upgrade. You leave.** |

`τ_observer` is deliberately a hard clamp with no research path: while a player is inside the
shield, τ cannot exceed roughly the low-microsecond floor, whatever else is perfect. Every run
above the simplest assay therefore has to be started remotely — with the signal switches, sensors
and logic gates that already exist in the electrical tier. **The magic tier's tutorial for
automation is that magic does not work while you are watching.**

### 5.1 What a run is

A run has a required **hold time** `t`. It does not pass or fail on a threshold; it succeeds with
probability `exp(−t/τ)`, which is also the **fringe contrast** the player is watching. So:

- The instrument and the mechanic are the same object (§9).
- Improving τ improves odds smoothly — no cliff, no wasted upgrade.
- Difficulty is set by `t` alone: an assay wants ~100 µs, isotope separation ~10 ms, the deep read
  wants seconds.

A failed run **collapses**, releasing the energy that was held in superposition. Small runs fail
harmlessly. Large runs scar the site (§8.6). That is the escalation curve, for free, from one
equation.

---

## 6. The alphabet — spectral lines

The "aspects" of this tier are **real emission and absorption lines**, and the research verb is
photographing them.

| Line | nm | Why it is worth having in a game |
|---|---|---|
| H-α (Balmer) | 656.3 | the red of every nebula picture ever taken |
| Na D₁/D₂ | 589.6 / 589.0 | the classic doublet; sodium contamination is a real lab plague |
| Ca II H & K | 396.8 / 393.4 | how you see stellar activity |
| He I | 587.6 | **found in the sun before it was found on Earth** — the codex writes itself |
| Fe I forest | many | how you know a rock is iron before you crush it |
| [O III] | 500.7 | a **forbidden line** — for sixty years believed to be a new element, "nebulium". It only appears in near-perfect vacuum, because in any denser gas the atom is knocked out of the state first |

The forbidden lines are the design's gift: a genuine historical mystery, a genuine physical
condition (you need a *better vacuum than a laboratory can make* — which is the asteroid), and a
progression gate that is not arbitrary. **You cannot photograph [O III] until your chamber is
better than any chamber on Earth.**

Reading a plate identifies materials **without destroying them** — which is the first thing this
tier gives the science game, and the reason phase A1 is worth shipping on its own.

---

## 7. Materials — no new ore

| Needed | Made from | Where it already exists |
|---|---|---|
| Fused silica optics | baked silicate, re-melted to optical grade | `solar_retort` (v0.32.6) |
| First-surface mirror | polished pure nickel | `carbonyl_refiner` → `pure_nickel` (v0.55) |
| Diffraction grating | ruled speculum, later a natural crystal | metal tier + precision |
| Mu-metal shield | ~80 % nickel–iron | **`iron_nickel_grains` — the magnetic separator's own product** |
| Photographic plate | silver halide on glass | silver from ore + halogens (v0.7) |
| Superconducting shield | Nb / NbTi | v0.65 cryogenics + v0.7 |
| Isotopically pure Si substrate | single-crystal silicon | v0.7 semiconductors |
| The sites themselves | **the ice lenses already in worldgen** | `CraftingTree.java:487` |

Nothing here is invented. The whole tier is downstream of chemistry, metallurgy, cryogenics and
semiconductors, which is exactly the integration the previous attempt claimed and did not have.

---

## 8. The systems, decomposed

Each leaf gets rule 10's table. These are the *plans*; each will need its own sub-plan before
code, per rule 10's second half.

### 8.1 The spectrograph and the plate archive — *the research verb*

| | |
|---|---|
| **Does what** | Disperses light from a target across a photographic plate. Lines present in the source appear as bands at wavelengths fixed by real physics; the grating's ruling density and the geometry set the dispersion |
| **Player does what** | Aims the instrument at a target (the sun, a heated sample, an RTG's glow, an ice lens), loads a plate, exposes for a time, develops it in the darkroom, then reads it against the catalogue in the archive cabinet |
| **Player sees what** | **The plate's own item texture is generated from the spectrum it holds** — every plate is physically different and readable in the inventory. The archive cabinet's screen overlays a plate against the catalogue and names the lines it matches |
| **Learns it how** | A codex page per line, unlocked by first capture, teaching the actual atom. JEI shows the plate as an ingredient in what its lines unlock |
| **Fails how** | Under-exposed: a faint plate with unreadable lines. Over-exposed: saturated, lines washed out. Wrong target temperature: a continuum with no lines at all. Every failure is visible **on the plate**, not in chat |
| **Proven how** | A scenario that exposes a plate at a real target and asserts the developed plate carries the lines that target emits — and that a plate exposed at the wrong thing does not. The generated texture's band positions are held against the wavelength table arithmetically (rule 15/46) |

### 8.2 The coherence survey — *node hunting*

| | |
|---|---|
| **Does what** | Measures τ at a point, decomposed into its six terms |
| **Player does what** | Carries the meter into the rock and walks. Deep, cold, quiet, shielded volumes read long |
| **Player sees what** | **A Pareto bar per term**, so the longest bar is the next thing to fix. Not a single number — the point of the instrument is naming the bottleneck. Later, a vision mode (folds into v0.81's visor) renders the τ field volumetrically: quiet places still and cold, your own crusher visibly spraying noise |
| **Learns it how** | The meter itself teaches by decomposition; a codex page per term, cross-linked to that term's own tier |
| **Fails how** | A site that reads well and is next to a corridor you will later run a pipe through. The mistake is discovered when the plant starts and the site dies — and the meter says which bar did it |
| **Proven how** | A scenario that reads a site, starts a crusher twenty blocks away, and asserts the vibration bar — and only the vibration bar — moves |

### 8.3 The isolation stack — *the build*

| | |
|---|---|
| **Does what** | Each stage attacks one term: radiator/cryostat (thermal), isolation table (vibration), mu-metal can (field), pump-down and getter (gas), overburden and water jacket (radiation) |
| **Player does what** | Builds them in the order the meter tells them to, which is different for every site |
| **Player sees what** | The bar that stage attacks shortens, and a different one becomes the longest. The stack is legible as a build: you can look at somebody's cavity and read which problems their site had |
| **Learns it how** | Each stage is craftable from its own science tier, and its JEI page names the term it fixes |
| **Fails how** | Over-building the wrong stage costs materials and moves nothing — visible immediately, and the meter said so beforehand. A cryostat with no power warms up and the bar grows back |
| **Proven how** | A scenario per stage: build it, assert its own term improves and the others do not (rule 28's shape — a readout belongs to the thing it measures) |

### 8.4 The cavity and the run — *the altar*

| | |
|---|---|
| **Does what** | Holds a sample in superposition for a hold time `t`, succeeding with probability `exp(−t/τ)`. Two arms, recombined; what emerges depends on the phase difference, and the phase difference depends on the sample |
| **Player does what** | Loads the sample, sets the hold time, seals the chamber, **leaves**, and starts the run remotely from a signal switch or a logic condition. Watches the fringes through the viewer from outside |
| **Player sees what** | **Interference fringes on the cavity's output screen, whose contrast is the live success probability.** Fringe spacing is derived from the real path difference; contrast decays visibly as the hold runs. This is the readout and the effect at once |
| **Learns it how** | The first assay is reachable at phase A4 and pays immediately: identify a sample without consuming it. The codex explains visibility as the measurement |
| **Fails how** | Contrast falls to nothing and the run collapses. Small runs: sample unchanged, time lost. Large runs: scarring (§8.6). Entering the room mid-run collapses it *instantly and visibly*, which is the lesson |
| **Proven how** | Scenarios for: a valid run started remotely; the same run with the player inside (collapses); the same run with a machine started nearby (contrast drops, then collapse); a run with a gap in the shield. Held-against: the drawn fringe contrast versus `exp(−t/τ)` from the Minecraft-free model (rule 46) |

### 8.5 Decoherence debt — *the price*

| | |
|---|---|
| **Does what** | Being present during a run, or collapsing one, entangles the apparatus with **your instruments**. Their readings acquire a correlated error: not noise, a bias, and the same bias across several instruments at once |
| **Player does what** | Nothing, at first — that is the point. Debt is silent |
| **Player sees what** | Their gas analyzer reads a little off. Then their thermometer agrees with it in a way two independent instruments should not. **The game never announces this.** The instrument for the hazard (rule 7) is a *second kind of instrument*: an analog, unpowered, unentanglable backup — a spring pressure gauge, a mercury column, a chemical O₂ badge — ugly, imprecise, and always right. The player learns to cross-check, which is what a real lab does |
| **Learns it how** | The analog set is cheap and craftable before the first run, and its codex page says plainly what it is for. LORE gets an Apex log from somebody who stopped trusting their panel |
| **Fails how** | Acting on a lying instrument — venting a room that was already thin, or trusting an O₂ reading that is 3 kPa high. The failure is the mod's existing lethality, reached through a new door. Recovery is **recalibration against a standard**, which reuses the wrench-and-drift verb from `design/calibration.md` — a new cause for an existing cure, not a new mechanic |
| **Proven how** | A scenario: run with the player present, then assert two independent instruments report the *same* wrong value while the analog gauge reports the true one. Mutation: remove the correlation and the scenario must go red |

**The escalation, and its ceiling.** Debt accrues only from presence and from failure. Do it
properly — leave the room, drive it from a logic gate — and it costs nothing. At the top tier the
player themselves becomes a measuring device and can no longer hold a run at all; the way out is a
long, deliberately dull period of living classically (no powered instruments) rather than a
consumable. This is the only place the design permits a soft-lock-shaped mechanic, and it must be
signposted for hours beforehand by the analog cross-check drifting further every time.

### 8.6 Burned ground — *taint, without goo*

| | |
|---|---|
| **Does what** | A high-energy collapse pins the volume classically. τ there is zero, permanently, and nothing will ever hold a superposition in it again |
| **Player does what** | Loses the site they surveyed for. Moves |
| **Player sees what** | **Colour drains from the volume. Ambient particles stop. The reverb goes out of the sound.** The scar is recognised by *absence* — the quietest, stillest, least decorated place in the game. No purple, no goo, no fog |
| **Learns it how** | The meter reads a flat zero with every bar at maximum, which is a state nothing else produces |
| **Fails how** | It *is* the failure. What it must not do is chase the player or spread — a scar is a place, not an enemy |
| **Proven how** | A scenario: force a high-energy collapse, assert the volume's τ is pinned and stays pinned across a save/load and a chunk reload (rule 12's world-events row) |

### 8.7 What coherence is for — *the payoffs, all of which feed the science tree*

| Payoff | The verb | Real basis | What it unblocks |
|---|---|---|---|
| **Interferometric assay** | identify a sample without consuming it | standard technique | ore identification, Apex artifacts, ice-lens contents |
| **Squeezed-light gravimetry** | see density through solid rock | LIGO beats the shot-noise limit exactly this way | **prospecting**: ore bodies and voids visible through walls. The endgame of the seismic probe |
| **Coherent separation** | route by mass through interference | matter-wave interferometry | deuterium for v0.62; enrichment as an *alternative* to the v0.9 centrifuge cascade — slower, colder, quieter, no cascade hall |
| **Entangled pairs** | tamper-evident link; synchronised clocks | QKD is real and deployed; entangled clocks are real | a link you cannot eavesdrop on **and cannot send data over** — the no-communication theorem is taught by the game refusing, once, with a codex page, and the honest use is offered in the same breath |

### 8.8 The deep read — *the endgame, and the story*

The ice lenses hold states that have been undisturbed for four billion years. A cavity good enough
— seconds of hold time, which needs every stage of §8.3 at its best and a flare-free window — can
interfere against one and read it. What comes out is the Apex record, and under that, something
that predates the colony by a great deal.

This is the only place in the tier where the payoff is narrative rather than mechanical, and it is
deliberately last. It must land in the same phase as an instrument that makes the reading legible,
or it does not land at all.

---

## 9. What the player sees, hears and touches

Explicitly the "better than Thaumcraft" requirement. The mod-wide standard —
particle/sound/animation infrastructure, the pressure attenuation model, the instrument
aesthetic — lives in **[presentation.md](presentation.md)**, and its steps **P0 and P1 land before
this tier**, because the best effects here are *subtractive* and you cannot take away what was
never there.

The design's answer to "make it cool" is a rule rather than a wish:

> **Every effect in this tier is a calibrated instrument.** Nothing is drawn or played that is not
> derived from the model, and every derivation is arithmetic a unit test can reach.

That is what beats Thaumcraft rather than imitating it. There, the particles are atmosphere and
the numbers are in a book. Here **the beautiful thing is the gauge** — the player learns to read
the effect, and reading it correctly is how the tier is played.

### 9.1 The visual program

| Effect | What it draws | The number behind it |
|---|---|---|
| **Superposition** | the object rendered twice, both ghosted, alpha per state = \|ψ\|², the two beating slowly against each other at the phase difference | the actual amplitudes. **Looking at it with an unaided eye collapses it** — mechanically, not only visually, which is the one place in Minecraft where where you point your head is a game mechanic and it is *correct* |
| **Fringes** | light/dark bands on the cavity's output screen, and thrown across the floor under the beam | **spacing derived from the real path difference and wavelength; contrast = `exp(−t/τ)`**. The prettiest object in the mod is also its primary gauge, and `CodexPortTest`'s successor holds the drawn spacing against the model |
| **The τ field** | the survey vision mode: long-τ volumes render *still, cold and clean*; short-τ volumes boil. Your own crusher is visibly spraying noise across the room you were about to build in | the six-term model per volume. A fourth entry in the visor's mode registry, not a new system |
| **Beam** | a coherent beam that is **invisible in a clean chamber** and only appears where there is something to scatter off | residual gas and dust — so a visible beam is a *fault report*: your pump-down is not finished |
| **Collapse** | a spherical wavefront, fringes gone within one frame, the object snapping to one state, a shove of pressure and heat into the room | the energy that was being held. Scales with the run, which is what makes a big collapse frightening |
| **Burned ground** | colour drains from the volume; ambient particles **stop**; the reverb goes out of the sound; the air is optically *too clear* | the pinned volume. **Horror by subtraction** — the quietest, stillest, least decorated place in the game, and nothing else in the mod looks remotely like it |
| **Entangled pair** | two motes joined by a thread with no travel time — perturb one and the other answers **on the same frame**, across any distance | true, unsettling, and the setup for the lesson that you still cannot send anything down it |
| **The plate** | the developed spectrum **as the item's own generated texture** — every plate physically different and readable in the inventory, at inventory size | the lines actually captured. Filing a cabinet of them is a visual record of everything you have ever looked at |
| **The cavity, running** | the shell is opaque and *nothing shows* — all the beauty is on the instrument face and the projected fringes, because the chamber is sealed and you are outside | the fiction and the physics agreeing: you never see the experiment, only its measurement |

### 9.2 The audio program

The tier's sound design is the strongest argument for doing [presentation.md](presentation.md) §4
first, because **a coherence lab's signature is silence** and silence only reads as silence in a
game that is otherwise alive.

| Sound | What it carries |
|---|---|
| **The chamber going quiet** | pump-down driven: as the cavity evacuates, the sound of it *leaves*, following the same pressure attenuation model as every other sound in the mod. You hear the vacuum arrive |
| **Photon counter** | **one click per photon.** The click rate is the count rate — a Geiger counter for light, and the tier's most-listened-to instrument. When the fringes are strong the clicks come in a rhythm; when coherence is lost it goes to hiss |
| **Lock-in amplifier** | a pure reference tone; the beat against it is the signal drifting. An audible null-detector — how these were actually used |
| **The cryostat** | pulse-tube knock at its real cycle period, and the pitch of the compressor tracks load. A cryostat losing its cold is a machine you hear start working harder |
| **Collapse** | a hard snap with no tail, and then the room's ambience returning — because the collapse dumped gas and heat and there is suddenly a medium again |
| **Burned ground** | **reverb removed.** Footsteps land flat. Nothing else in the mod does this, and it is instantly recognisable |
| **Debt** | nothing. Deliberately. The hazard whose whole point is that it does not announce itself gets no audio cue, and the analog gauge is the only tell |

### 9.3 The interface program

The cavity's face, the survey meter and the plate archive are the tier's three screens, and each
has a distinct job. All obey the existing kit: reserved boxes (rule 27), width-taking text
(rule 31), one region for draw/hover/tooltip/hit (rules 20, 23).

- **The survey meter** — six bars, one per term, sorted longest first, so the instrument's own
  ordering names the next thing to fix. Needle-and-bar hybrid: bars for the decomposition, a
  needle for total τ, with the needle's overshoot showing whether the site is *steady* or
  fluctuating (a site that reads well on average and swings badly is a bad site, and only the
  needle says so).
- **The cavity face** — a fringe window, a hold timer, a live success probability, and a large,
  unambiguous **remote-arm state**, because the entire mechanic is "you are not in the room" and
  the player must be able to see from the doorway whether it is armed.
- **The plate archive** — a cabinet screen: your plates down one side, the line catalogue down the
  other, and the overlay in the middle where you drag one onto the other. Matching a line is the
  research verb and it should feel like *finding* something. Identified lines light and stay lit;
  the unidentified ones are the tier's to-do list, which is the Thaumonomicon's actual pleasure
  reproduced honestly.

### 9.4 The calculators

Per **[codex-calculator.md](codex-calculator.md)**, the codex embeds live calculators that call the
real models. This tier gets five — **the roster lives in
[codex-calculator.md](codex-calculator.md) §5.3 and is not repeated here**, because it was repeated
here, and two copies of a roster is the failure rule 20 names: adding a sixth calculator meant
editing two tables and one of them was going to be missed.

The coherence budget calculator is the flagship of the whole feature: it is the isolation stack's
planning tool, it makes this tier learnable at a desk instead of by losing sites, and it is the
clearest demonstration of the calculator system's argument — the book is computing with the game's
own physics, so it cannot be wrong about it.

---

## 10. The integration contract

Both directions, because a branch that only consumes is a dead end and one that only produces is a
cheat.

**Magic consumes, and cannot be reached without:** the retort (optics), the carbonyl refiner
(mirrors), the magnetic separator (mu-metal), the gas tier (pump-down), the thermal tier and
cryogenics (τ_thermal), the wire and logic tiers (remote start, shielding), radiation (τ_rad),
semiconductors (substrates), and the acoustics model (τ_vib).

**Magic gives back, into systems that already exist:** non-destructive assay (ore identification),
gravimetric prospecting (the seismic probe's endgame), deuterium (v0.62), an alternative enrichment
route (v0.9), synchronised clocks and a tamper-evident link (v0.82 SCADA), and the analog
instrument set — which is useful to a player who never touches magic at all, and is the honest
signal that the two halves are one mod.

**And the trade-off that binds them:** a working factory is loud, hot and electrically noisy. A
working cavity needs none of those. **You cannot run both at once**, and the whole mid-game shape
of this tier is the player either scheduling around their own plant or building far from it — a
decision the base game currently has no equivalent of, and which makes the magic branch change how
the science branch is laid out.

---

## 11. Phase plan

Each phase ends in a playable, tested build (the prime rule) and gives the player something worth
having on its own. Placement is proposed, not fixed — the dependency column is the real constraint.

Two prerequisites are **not** part of this branch and are listed because this branch is blocked
on them: [presentation.md](presentation.md) **P0** (sound and particle infrastructure, and the
guards) and **P1** (the pressure attenuation model). Both are small, both improve the existing game
on their own, and the magic tier's best effects are subtractive — they need something to subtract.

| Phase | Name | Needs | Ships | Playable payoff on its own |
|---|---|---|---|---|
| **A0** | Demolition | — | §1.1 removed, build/data/client green | a smaller, honest mod |
| **A1** | *Light has a fingerprint* | chemistry (v0.55), calculator system | spectrograph, plates, darkroom, archive, line catalogue, codex per line, **the plate's generated texture**, the exposure calculator | **identify any sample without destroying it** |
| **A2** | *The quiet places* | thermal (v0.4), power (v0.5), acoustics, P0 | the τ model, the six-bar survey meter, the survey, **the coherence budget calculator**, the τ vision mode | you learn where your base is loud, and why |
| **A3** | *The isolation stack* | cryogenics (v0.65), gas, wire, P1 | the five stages, each attacking one term; the cryostat's audio; the chamber going quiet as it pumps down | a site that reads milliseconds |
| **A4** | *The first run* | A1–A3, logic gates | the cavity, the run, **fringes as the gauge**, superposition rendering, the photon counter, collapse, **decoherence debt tier 1 and the analog instrument set**, the hold-time and fringe calculators | interferometric assay, and the first reading that should not be possible |
| **A5** | *What it is for* | A4, v0.62 | squeezed-light gravimetry, coherent separation | **see ore through rock**; deuterium |
| **A6** | *Entanglement* | A5, SCADA (v0.82) | pairs, QKD link, entangled clocks, the no-communication lesson, the same-frame thread | a link nobody can listen to |
| **A7** | *The deep read* | A6, radiation (v0.79) | the ice-lens read, the Apex record, **burned ground at full scale — colour, particles and reverb removed** | the answer to why any of this happened |

**A1 is the hook and must be shippable and worth having with nothing after it.** If A1 does not
justify itself to a player who never builds a cavity, the frame is wrong and the rest should not
be built.

### 11.1 Progress

- **A0** ✅ done.
- **P1a** (`presentation.md` §4.1's core, taken early — see §14.5) ✅ done: `Acoustics.pressureVolumeFactor`
  and `PressureSoundAttenuation` — vacuum genuinely carries no sound now, for every diegetic sound
  in the mod, wired through the same `LAST_AMBIENT_KPA` field barotrauma already keeps current
  (rule 13). Contact-conducted sound (§14) stays deferred.
- **A1 ◐ playable, minimally:** `sim/magic/{SpectralLine, Spectrum, ObservationTarget}` — the line
  catalogue (real wavelengths), Wien's-law continuum peak (the demolished `PrismaticCollector`'s
  formula, now with an actual consumer), and the forbidden-line vacuum threshold, all
  mutation-verified. Landed with its honest first consumer per project precedent
  (`/astronima magic spectrum`), the same way the wire and ore tiers landed their physics before
  their blocks.

  On top of it: a real, reachable, tested vertical slice. `SpectrographItem` +
  `SpectralPlateItem` — craftable from existing Chemistry/Ore/Metal materials (no new ore, §7),
  placed on the Medical rung pending a dedicated tier (§11's own note on this). Right-click under
  open sky with a blank plate in the off hand captures the Sun's real spectrum onto it; the
  tooltip lists every line found, computed fresh from `Spectrum.capture` every time it is read
  rather than a stored snapshot (rule 46). Two GameTest scenarios drive the real `Item#use` path
  (rule 13) — the capture succeeding, and refusing cleanly with no blank plate to expose.

  **The capture has a real visual now, not just a sound:** `sim/magic/WavelengthColor` — the
  standard wavelength-to-RGB approximation, so H-α renders red and [O III] would render the same
  teal every nebula photograph shows it as, because it is the same physics the plate's tooltip
  already prints as numbers. `SpectrographItem` spawns one coloured `DustParticleOptions` cluster
  per captured line on a successful exposure, laid out left-to-right by wavelength like a real
  dispersed spectrum — a vanilla particle type with a computed colour, not a custom-textured
  `ModParticles` entry (§9.1/§7 of presentation.md's own particle infrastructure is still
  unbuilt). Mutation-verified against a wrong-channel mutation.

  **Simplified from the design, named per rule 8 rather than hidden:**
  - Only the Sun is reachable. `RTG_GLOW` and `ICE_LENS` stay debug-command-only — no RTG exists
    in the mod before v0.79, and no ice-lens block exists yet either.
  - Exposure is instant on success rather than timed and spoilable. Honest for a target as bright
    as the Sun; worth revisiting once a fainter target makes the difference matter.
  - The materials chain skips the design's named intermediate steps (re-melted "optical grade"
    silica, a separately-crafted mirror) and builds directly from `baked_silicate` +
    `pure_nickel` + `hull_plate` + `iron_rod`.
  - No darkroom: "exposed" and "developed" are the same state. A plate is immediately readable.
  - No generated plate texture yet — a real, procedurally-drawn static icon
    (`tools/textures.py`) stands in; the per-spectrum generated art in §9.1 is unbuilt.
  - No archive screen, no exposure calculator — `codex-calculator.md`'s system does not exist
    yet (open question 6). One codex page does exist now: `codex/spectroscopy/lines.md`, a new
    "Spectroscopy" section (7th section, 22nd page) covering the continuum peak, all six real
    lines, the forbidden-line story, and how to use the instrument — teaching only what is
    actually built, per rule 0.5.1.5's constraint on lore promising a mechanic the code lacks.
    The page carries a real diagram now too: `codex/spectrum.png`, a generated 380–780 nm band
    coloured by the same `WavelengthColor` port the particle effect uses, with every line
    ticked at its true position (the forbidden line taller and warm-coloured). Generated, not
    painted — `tools/textures.py`'s `_wavelength_rgb` is checked against the real Java class by
    `CodexPortTest` (rule 46), and the check caught a planted gamma drift that the plain unit
    test's qualitative assertions missed, which is exactly the gap rule 46 exists to close.

- **A2 ◐ started:** `sim/magic/Coherence` — the six-term reciprocal-sum model from §5, as real
  code: every term (`thermalSeconds`, `vibrationSeconds`, `radiationSeconds`, `fieldSeconds`,
  `gasSeconds`, `observerSeconds`) plus `breakdown`/`totalSeconds`/`worstFirst`, mutation-verified.
  Landed with its honest first consumer, `/astronima magic coherence`, reading real room state —
  `Atmosphere.readingNear` for temperature and pressure (the same reading barotrauma already
  trusts), `Atmosphere.noiseDbAt` for vibration (the same number that blocks rest above 60 dB) —
  and reporting the survey twice, with and without the player counted as present, so the
  observer-clamp lesson is visible from the very first command rather than waiting for a real
  instrument.

  **The gas stage of the isolation stack (§8.3) needs no new block at all — proven, not just
  claimed.** `scenario_pumping_down_a_room_improves_its_coherence` builds the mod's existing gas
  pump rig, reads `Coherence.gasSeconds` before and after 200 ticks of real pumping, and fails if
  the reading does not improve. It is the exact rule-13 shape: a model that gets better in a unit
  test but never moves when a player does the real thing in the real world is a number nothing in
  the game can actually reach — the class of bug the whole demolished branch was made of. 133/133
  GameTests green, this one included.

  **The six-bar survey meter (§8.2/§9.3) is now a real in-world instrument, not just a debug
  command.** `astronima:coherence_meter` — craftable (same optics palette as the spectrograph,
  §7's no-new-ore rule), holds it in either hand and the live `CoherenceHud` panel appears: six
  bars sorted worst-first via `Coherence.worstFirst` (the shortest bar names the next thing worth
  fixing), plus a needle for total τ. The needle is driven by a genuine damped-spring model
  (`HudPaint.springStep`) rather than simple smoothing — underdamped on purpose, so it visibly
  overshoots and settles, which is presentation.md §2's own "the swing is a rate-of-change
  readout" element, built for the first time here and general P4 infrastructure now that it
  exists. `CoherenceReading` (the same reading `/astronima magic coherence` now delegates to,
  deduplicated rather than left as two copies of the same query) syncs to the client every
  atmosphere tick while held, the same wire `AnalyzerHud` already proved out. A right-click prints
  the same reading to chat, no HUD required. New codex section: "Coherence / The quiet places".

  **Proven against the design's own claim, not just built.**
  `scenario_a_running_machine_moves_only_the_vibration_bar` reads a sealed room, waits out the
  40-tick noise-survey cache, places a running scrubber, and asserts the vibration term — and
  only the vibration term — moves (rule 28's shape: a readout belongs to the thing it measures).
  Mutation-verified: zeroing the scrubber's rated dB turns the assertion red. Simplified from the
  design's own "a crusher twenty blocks away" per rule 8 — the ore crusher is not wired into
  `RoomNoise`'s rated-source list yet, and `Atmosphere.noiseDbAt` is a same-room model (real
  attenuation, but not through rock at range) rather than a long-distance one; a wall-mounted
  scrubber proves the identical claim with what already exists. 134/134 GameTests green, this one
  included.

  **Not yet built:** thermal and vibration *isolation* stages (both need systems this mod does not
  have yet — cryogenics is v0.65, and nothing dampens `Atmosphere.noiseDbAt` today, so the meter
  can read a loud site but nothing yet quiets one), the τ vision mode, and the coherence budget
  calculator. Radiation dose and field exposure are named terms with no real-world reading behind
  them yet — honest zeros, not missing bars, matching the same shortcut A1 took with its two
  unreachable targets.

---

## 12. Test plan

Per rule 12, enumerated before any test is written.

**Variants** — τ at each of: room-temperature unshielded, each isolation stage added in turn, all
stages, all stages plus the player present. Hold times far below, near and far above τ. Runs
during a flare, between flares. A site before and after scarring. Plates: under-, correctly and
over-exposed; right and wrong target. Debt at zero, one run, many runs, ceiling. Instruments:
digital entangled, digital clean, analog.

**Player behaviours** — starts a run and stays to watch (the obvious mistake, and it must teach
rather than merely punish). Starts it remotely. Walks in halfway. Leaves a crusher running.
Surveys a site, builds the stack, then runs a pipe past it. Reads a lying instrument and acts on
it. Cross-checks against the analog gauge. Photographs a target that emits no lines. Files a plate
they cannot read yet.

**World events** — chunk unload during a hold. Save/load mid-run. Server restart with a scar
present. A solar flare arriving mid-run. Power lost to the cryostat. The block behind the shield
broken by an explosion (rule 24 — poll, do not chase hooks). Two cavities running at once.

**Expected outcome** — stated per row when each leaf's own plan is written; the headline claims
are that the fringe contrast a player sees equals `exp(−t/τ)` from the model, that presence
clamps τ regardless of every other stage, and that a scar survives every form of reload.

**The presentation half gets the same treatment**, because §9 promises that every effect is a
gauge and a promise like that needs a gate. Held arithmetically: fringe spacing against the path
difference, fringe contrast against `exp(−t/τ)`, superposition alpha against |ψ|², photon-counter
click rate against the count rate, τ-mode shimmer against the model's τ, burned-ground
desaturation against the pinned volume. Held structurally by
[presentation.md](presentation.md) §7's guards: every sound registered and subtitled, every
particle emitter in the published set with a declared reading and a rate ceiling, every sound
through the attenuation model.

**And the calculators are held against the machines** (`codex-calculator.md` §2.3): the coherence
budget calculator must predict the τ a built site actually reports, and the fringe calculator must
predict the spacing actually drawn. A calculator that agrees with itself proves nothing.

**Deliberately uncovered, and named:** the visual reading of superposition and the burned-ground
desaturation are `runClient` checks (rule 4). Everything numeric behind them is arithmetic held
against the model (rule 25), and `PLAYTEST.md` gets an eyes-on section per phase.

---

## 13. Refused, and why

| Refused | Why |
|---|---|
| Golems | automation is the SCADA tier's verb (v0.82). Two automation systems is rule 8's exact failure |
| Pocket dimension | the endgame is the Long Burn (v0.95). A private safe pocket deletes the reason the asteroid is frightening |
| Terraforming | contradicts the premise of the mod |
| Combat wands / attack lenses | the probe measures. This mod has no combat and should not grow one here |
| A magic ore | §7 |
| Moon phases | there is no moon |
| Aether beams as a power network | rule 8 |

---

## 14. Open questions

1. **Placement.** A1 could land as early as after v0.55, which would put the research verb in
   players' hands long before the cavity exists. Attractive — it makes magic arrive as a *tool*
   rather than an announcement — but it means the branch is open for several phases with no
   payoff beyond assay.
2. **How hard the debt ceiling bites.** §8.5's terminal tier is the only soft-lock-shaped mechanic
   in the design. It can be softened to "expensive and slow to clear" without losing the lesson.
3. **Enrichment.** Offering coherent separation as an alternative to the v0.9 centrifuge cascade
   is strong integration but risks making the cascade — a showcase piece — optional. The likely
   answer is that separation is *better per unit and far slower*, so it is the route for a player
   who has no cascade hall and never the route for one who does.
4. **Whether the deep read (A7) should be a mechanic at all,** or whether it is LORE's payoff
   delivered through an existing verb.
5. **Whether P0/P1 ship as their own release before A0.** The sound and particle infrastructure and
   the pressure attenuation model change how the *existing* game feels more than any single machine
   would, and they are prerequisites here. Shipping them as a standalone version is honest and
   gives the current playerbase something; folding them into A2/A3 keeps the branch continuous but
   hides work that deserves its own line.
6. **How much of the calculator system is in scope before A1.** A1 wants the exposure calculator,
   which means the whole `{calc:}` block, the registry and the three guards land first. That is a
   good thing — every science machine gets one out of it — but it is a phase of its own and it is
   not a magic phase.
