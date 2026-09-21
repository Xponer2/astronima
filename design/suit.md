# System Design — The EVA Suit

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **partially implemented**; this document defines the finished system and is
the contract the code must meet. Written before further implementation, per the
design-first rule.

**Update (PLAN.md rule 118):** `astronima:eva_suit` used to exist only as a
`CraftingTree.WorldSource` — "you are already wearing it" — with no recipe at all, found
auditing for cross-system softlocks: the item has completely ordinary Minecraft item
behaviour (drops on death, burns in lava, can drift away untethered, despawns like anything
else), so a genuinely lost original permanently closed the entire EVA half of the game for
the rest of the save. A real `Shaped` recipe now exists (6 `hull_plate`, 1
`salvaged_circuit`, 2 `iron_rod` — the same weight class as `incubator`, deliberately not the
cheapest thing this tier has and not free). A freshly built suit starts exactly as broken as
the wreck's own — `SuitCondition.WRECKED` is the data component's own default, and the
recipe sets nothing — so the repair loop this whole document describes stays real rather
than being sidestepped by building a second suit.

---

## 1. What is actually being modelled

A real pressure suit is not armour. It is a **closed life-support machine worn by a
person**, and every part of it exists to solve one physical problem:

| Real subsystem | Physical problem | Failure mode if absent |
|---|---|---|
| Pressure garment + helmet seal | Vacuum boils body fluids and offers no partial pressure of oxygen | No pressure differential can be held; the suit is clothing |
| Gas supply (tank + mount) | You must carry your own oxygen | Nothing to breathe, regardless of seal |
| Regulator | Gas must be delivered at usable pressure and rate, not dumped | Waste; a tank empties long before its rated duration |
| CO2 scrubber | Exhaled CO2 accumulates in a closed volume and is toxic before oxygen runs out | Hypercapnia inside your own helmet |
| Thermal control | Vacuum removes heat only by radiation; sunlight adds it fast | Freezing in shadow, cooking in sunlight |
| Instrumentation | You cannot sense ppO2, dose, or leak rate unaided | Blind operation of a life-critical machine |
| Gloves / outer layer | Contact hazards: sharp regolith, contamination, abrasion | Punctures, and (from the medicine tier) infection |

**Design consequence:** the suit's subsystems are not upgrade tiers. They are
independent physical functions, and the interesting gameplay is that they *fail
independently and interact*: a sealed helmet with no supply is useless, supply with no
scrubber kills you slowly rather than quickly.

---

## 2. Player-facing model

### 2.1 Wearing the suit
The suit is **worn**, not carried, and it is composed of parts that are themselves
worn. This is the case for dedicated equipment slots (Curios), because:
- The loadout must be *visible* — you should be able to see at a glance that you have
  no scrubber cartridge fitted.
- The loadout must be *finite* — carrying six spare tanks in your pockets and hot-
  swapping them removes all tension from an EVA.
- Later systems (visor, radiation lining, chips, jetpack) want the same treatment, so
  the slot model is designed once, here.

| Slot | Holds | Notes |
|---|---|---|
| `suit` | The pressure garment itself | Carries the repair state; everything else depends on it |
| `tank` | Oxygen tank | Drawn from only when the suit can hold pressure |
| `cartridge` | LiOH scrubber cartridge | Consumed while breathing inside the suit |
| `chip` ×2 | Implants (medicine tier) | Competing slots — diagnosis vs. quality of life |

### 2.2 Consumables are *fitted*, not "used"
Right-clicking a cartridge into thin air is not fitting a cartridge. Consumables go
into their slot and are consumed **in place**, so the suit reports its own state:
tank at 62 %, cartridge at 18 %, and the failure when one runs out is legible.

### 2.3 The suit's own display
Repairing the status display turns the suit into an instrument: it drives the suit
panel on the HUD (supply, scrubber, seal integrity, thermal). **Before that repair,
those readouts are absent, not zeroed** — an unrepaired suit does not lie to you, it
tells you nothing, which is the honest version of "flying blind".

---

## 3. Repair — and where the current implementation is lazy

### 3.1 The problem with what existed — now fixed
The shipped repair used to be *one* mechanic — a sweeping needle with a tolerance
band — parameterised six different ways. That is one mechanic pretending to be six,
and changing constants is not designing an interaction.

It has been replaced. `sim/suit/repair/` now holds six separate rule classes, one per
verb below, and `RepairProcedure` (the old shared minigame) has been deleted rather
than left around. A unit test asserts that no two subsystems share a procedure class,
so the shortcut cannot quietly come back.

### 3.2 The rule for doing it properly
**Different physical work demands different verbs.** Each subsystem is repaired by an
interaction that resembles the actual task:

| Subsystem | Real task | Interaction | Why this verb |
|---|---|---|---|
| Helmet seal | Apply sealant, then pressure-test and watch for decay | **Hold** to apply, then *wait* while a pressure trace either holds flat or droops; abort and redo if it droops | Tests patience and reading a graph, not reflexes |
| Tank mount | Torque several latches to spec, in sequence | **Sequence**: latches light in order; click each in turn, over-torque if you hold too long | Tests order and restraint |
| Regulator | Calibrate flow against a reference | **Dial**: drag a slider to null out an error needle that drifts | Tests fine analogue control |
| Scrubber bay | Slide a cartridge home until it seats | **Push**: hold to slide in, resistance rises; release exactly at seat | Tests a single committed motion |
| Thermal layer | Thread insulation through channels | **Path**: trace a route between anchor points without leaving the channel | Tests steadiness over time |
| Status display | Solder joints without bridging | **Precision taps**: hit small targets; a miss bridges and must be reworked | Tests accuracy under no time pressure |

Shared requirements for all of them:
- **Failure costs time and materials-in-progress, never the part itself.** A player who
  keeps trying always succeeds; the cost is minutes, not a softlock.
- **Quality is recorded.** A sloppy repair yields a subsystem that works but degrades
  faster — a real consequence rather than a score.
- **All rules live in `sim/suit/`, MC-free and unit-tested.** The screen renders and
  collects input; it decides nothing.

### 3.3 Degradation, so repair is not one-and-done
Subsystems wear with use — seals under pressure cycling, the regulator with flow, the
thermal layer with temperature swings. Repair quality sets the starting condition, so
a rushed field fix is a decision with a tail. This is what stops the suit becoming a
solved problem after the first hour.

---

### 3.4 Sizing the scrubber cartridge — a deliberate inconsistency, named

Tank duration runs on the **gameplay clock**: 12 mol at the compressed metabolism is
about 11 minutes, where real physiology would give 11 hours. Helmet CO2 runs on the
**real clock**, because compressing it makes a sealed suit lethal in under a second
(§ HelmetAtmosphere). The two are therefore not on the same timescale, and no
mole-accurate cartridge figure can be correct in both.

The cartridge is consequently sized in **sealed-suit minutes**, not moles: about 20
minutes, or roughly two tanks. That gives a deliberate rhythm — you swap tanks
routinely and the cartridge every other time, so it is the thing you forget about
until it bites. This is the one place the mod knowingly trades physical fidelity for
a coherent clock, and it is written down rather than hidden.

---

### 3.5 Where the parts come from — the gap that made repair a dead end

**Found while chasing a play report, not designed on purpose.** *«чинить костюм
нереально без ресурсов»* turned out to be literally true: `SEALANT_PATCH`,
`LATCH_SET`, `CALIBRATED_VALVE`, `INSULATION_WEAVE`, `SALVAGED_CIRCUIT` and the LiOH
cartridge have **no recipe anywhere in `CraftingTree`.** Three of the six
(`CALIBRATED_VALVE`, `INSULATION_WEAVE`, `SALVAGED_CIRCUIT`) are not even in the
starting kit, so `REGULATOR`, `THERMAL_LAYER` and `STATUS_DISPLAY` cannot be repaired
**at all, ever, by any player** — and the three that are given (sealant, latches, two
cartridges) are one-shot: spend the kit's copy and the subsystem it fixes is broken
forever, since nothing ever restocks it. `BootstrapReachabilityTest` never caught this
because it only walks items that are *already in* the tree — it has no way to notice
one that was never added. That blind spot is itself worth naming: a reachability test
proves everything it knows about is reachable, not that everything exists.

**The fix has to use materials already reachable this early**, because these parts gate
the very EVA that would let a player go get anything harder. Everything below is
buildable from what a player can already reach with a crafting table, a furnace, and
one trip outside: `hematite_ore → iron_ingot` (furnace), `regolith → mineral_salts`
(shapeless, 4:1), `tailings`/`asteroid_rock → baked_silicate` (in-world transformation,
no machine), and the `tholin_clump` already in the kit. No new ore, no new machine.

| Part | Subsystem(s) | Recipe | Why this is the right material |
|---|---|---|---|
| `SEALANT_PATCH` | Helmet seal | Shapeless: 2× `baked_silicate` + 1× `mineral_salts` | A silicate sealant is real chemistry — silicone/glass-forming compounds are Si–O based — and both inputs are zero-machine (rule 8: not inventing a substance, reusing what baking rock already gives) |
| `LATCH_SET` | Tank mount | Shapeless: 2× `iron_rod` + 1× `iron_ingot` | Plain mechanical hardware; matches the existing hardware-recipe shape used for other iron fittings in the tree |
| `CALIBRATED_VALVE` | Regulator | Shapeless: 1× `iron_ingot` + 1× `iron_rod` + 1× `mineral_salts` | A precision valve is a latch set plus the calibration/lubrication `mineral_salts` already supplies elsewhere in the tree (line pattern shared with other iron+salts fittings) — priced a notch above the latch set because "calibrated" is doing real work |
| `INSULATION_WEAVE` | Thermal layer **and** sealed gloves | Shapeless: 2× `baked_silicate` + 1× `tholin_clump` | Molten silicate drawn into fibre is mineral wool/fibreglass, a real insulator; tholin's tar is a plausible binder resin holding the weave together — one recipe, because the enum's own text already named one material for both faults (rule 57) |
| `SALVAGED_CIRCUIT` | Status display | Shapeless: 1× `wire_coil` + 1× `iron_rod` | Reuses the wire-layer's own cheapest part rather than inventing a second "circuit" concept; `wire_coil` is already this cheap (2 iron rod + 1 ingot) and already stands in for a circuit in `wire_cutters`'s own recipe |
| LiOH cartridge | Scrubber bay (repair) **and** the worn slot (ongoing) | **Open — no recipe yet** | Real LiOH needs lithium, and this mod has no lithium-bearing mineral: `Mineral.java`'s nine species (kamacite, magnetite, troilite, pentlandite, serpentine, olivine, carbonate, tholin, ilmenite) name none. Faking a source would be inventing chemistry (the exact thing §5 of [oxygen.md](oxygen.md) refuses to do for potassium superoxide). This is a real hole in `design/ores.md`'s mineral table, not a suit problem, and it should be closed there — a lithium mineral (spodumene-bearing pegmatite is the real analogue) added to the ore chain, then this recipe follows for free |

**What this does and does not fix.** Five of six subsystems become genuinely
sustainable — wear the seal out, mine a little iron and rock, patch it again, forever.
The scrubber bay stays kit-limited until ores gets a lithium source, which matters
because it is the one that governs sustained EVA time. Until then, the two cartridges
in the kit are what they always were: enough for the first real trip, not for a
campaign. That is now written down as an open dependency rather than a silent gap.

**Guard, so this exact shape of bug cannot recur silently.** Extend
`BootstrapReachabilityTest`'s sibling in `crafting/` with a check that every
`SuitRepairItem` id registered in `ModItems` also appears as a `CraftingTree.Source`
result *or* is explicitly listed as an intentional kit-only exception (mirroring
`CraftingTree.LIFE_CRITICAL`'s pattern) — so a future repair part shipped without a
recipe fails the build instead of waiting for a play report.

## 4. Interactions with existing systems

- **Breathing** (`AtmosphereEvents`): the suit decides whether tank gas is available at
  all, and the regulator sets the rate. Already wired.
- **Scrubber cartridge**: while sealed, exhaled CO2 goes into the *suit*, not the room,
  and the cartridge is what removes it. A sealed suit with no cartridge is a hypercapnia
  timer — the Apollo 13 problem in miniature, and the reason the scrubber bay matters.
- **Thermal** (v0.4): the layer resists the room's temperature reaching the wearer.
- **Decompression** (`DecompressionModel`): suit pressure is the ambient pressure for
  bubble formation; a lower suit pressure is safer for EVA but requires pre-breathing —
  which is exactly the real trade NASA makes.
- **Medicine tier**: gloves and filter become transmission barriers.

---

## 5. Definition of done

1. ✅ The suit is worn in a dedicated slot; tank and cartridge are fitted into their
   own slots and consumed in place.
2. ✅ Six subsystems, six genuinely distinct repair interactions, all rule-side tested.
3. ✅ Repair quality recorded and driving degradation over time.
4. ✅ A suit panel that appears only once the status display works.
5. ✅ Every subsystem's effect is felt in gameplay, not just listed in a tooltip.
6. ✅ `/astronima suit` sets and reads all of it (debug-command rule).

### 5.1 What each subsystem now actually does

| Subsystem | Repair verb | Failure you feel |
|---|---|---|
| Helmet seal | Apply sealant, watch a pressure trace | Cannot hold pressure at all |
| Tank mount | Torque six latches in a star pattern | No tank can feed you |
| Regulator | Null a drifting error needle and hold it | Tank drains twice as fast |
| Scrubber bay | One committed push to the detent | CO2 builds in your own helmet |
| Thermal layer | Trace insulation through a channel | Heat and cold reach you |
| Status display | Solder pads without bridging | The suit panel is absent |

### 5.2 Worn equipment is visible

The suit, tank and cartridge render on the wearer, parented to the humanoid skeleton
so they animate with the body rather than needing their own transforms. The suit has
two textures and shows the damaged one until every subsystem is repaired — the
cheapest honest instrument in the mod, and the only one that tells *other people*
whether you are ready to follow them into vacuum.

### 5.3 Degradation

Repair quality (0.4–1.0) becomes a subsystem's starting life, spent by the stress that
physically wears that part: sealed time for the seal, gas flow for the regulator,
thermal exposure for the layer. A suit on a hook does not degrade. At zero life the
subsystem reads as broken again and is repaired the same way — wear is never a dead
end.

## 6. Known shortcuts to remove

- ~~Single reskinned minigame~~ → done, six distinct verbs in `sim/suit/repair/`.
- ~~Suit sits in inventory rather than a worn slot~~ → done, Curios slots.
- ~~Cartridge cannot be fitted~~ → done; tank and cartridge are consumed in place.
- ~~Thermal layer and status display have no effect~~ → both done. The display gates
  the suit panel; the thermal layer decides whether ambient temperature reaches you.
- ~~Repair quality is not recorded~~ → done, quality sets starting life (`SuitWear`).
- ~~No suit panel~~ → done, gated on the status display as §2.3 requires.
- Procedurally generated textures throughout — now including the worn models, which
  are readable but plainly programmer art.
- The thermal layer is binary — a working layer removes the effect outright rather
  than resisting it. The v0.4 heat tier replaces this with a real heat balance; what
  ships now is honest about being a threshold, not a simulation.
- The repair benches have no sound design, which costs the tactile verbs (the detent,
  the torque spec) more than the visual ones.

---

## 7. What the life-support loop actually does now

Implemented in `item/SuitLifeSupport`, ticking once per player tick:

1. **Seal decision.** Below 16 kPa ambient ppO2 the visor closes, provided the suit
   can hold pressure. Above it, the helmet vents — you are simply breathing the room.
2. **Supply.** Gas is drawn from the *fitted* tank only. A faulty regulator doubles
   the draw. A spent tank is replaced in the slot by its empty shell rather than
   vanishing, because an empty tank is the thing you refill.
3. **Scrubbing.** Exhaled CO2 goes into the helmet, not the room. A fitted cartridge
   in a working scrubber bay removes it and is consumed doing so; without one the
   helmet passes the danger threshold in well under a minute.
4. **Consequence.** Helmet hypercapnia reports through the same vitals monitor as
   every other ailment, so the player is told it is the *suit* and not the room —
   otherwise the obvious move is to vent a perfectly good cabin.
5. **Reporting.** The suit panel (`client/SuitHud`) draws the two consumables and,
   while sealed, helmet CO2 — but only once the status display is repaired. A slot
   with nothing in it draws a dash rather than an empty bar, because "no cartridge
   fitted" and "cartridge spent" are different emergencies.

Fractional wear is accumulated rather than rounded: per-tick wear is a fraction of a
durability point, and truncating it would mean nothing ever ran out.
