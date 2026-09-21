# System Design — Chemistry I: Closing the ISS Loop (v0.6, first slice)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose the work into sub-parts
> and plan each before writing code (rule 10). Every test is a player scenario, never
> an assertion on a number the code just computed (rule 11).

Status: **built and gametested — the regenerative loop and the full sulfur chain
(roasting and acid-finishing); see §5 for what v0.6 still owes.**

## 1. What "closing the loop" actually means

PLAN.md's v0.6 line names five things at once: electrolyzer, reduction furnace,
Sabatier, water plumbing, sulfur chain. That is a whole tier's worth of machines, not
one phase — this slice builds the two that are actually *one system*, the pair the
title is named for, and names the rest as owed rather than guessing at them (§5).

**The real ISS technology.** The ISS Water Recovery System does exactly this: the
Sabatier reactor takes the CO₂ the crew exhales (already captured, here already a real
gas in the room — nothing new to build) and the H₂ a water electrolyzer makes as its
own byproduct, and reacts them into water and methane. The water goes back into the
loop; only the methane is genuinely lost mass, vented to space on the real station.
This mod already has somewhere for that methane to go that is *not* lost:
`COMBUSTION_GENERATOR` already burns methane for power. That is not a coincidence
engineered after the fact — it is the same synergy real mission designers would want
and do not have, because the ISS has no use for fuel gas in vacuum.

```
water bottle --[Electrolyzer, power]--> O2 (breathe) + H2 (room)
CO2 (exhaled, room) + H2 (room) --[Sabatier, nickel catalyst]--> CH4 (room) + H2O vapor (room)
CH4 --[existing COMBUSTION_GENERATOR]--> power
H2O vapor --[existing DEHUMIDIFIER]--> water bottle, and the loop closes
```

Both new machines' gas products vent into the room they stand in, and both new
machines' gas reagents are read straight off that same room — the identical
`roomTouching`/`receivingRoom` shapes `FluidizedBedBlockEntity`, `PolymerizerBlockEntity`
and `CrackingTowerBlockEntity` already established this session. **No new gas is
declared.** Every species this loop touches — `OXYGEN`, `HYDROGEN`, `CARBON_DIOXIDE`,
`METHANE`, `WATER_VAPOR` — already exists in `sim/Gas.java`.

**A real, named tension, not a bug.** `ScrubberBlockEntity` already removes CO₂ from a
room and simply discards it. A room running both a scrubber and a Sabatier reactor has
them competing for the same molecule — which is exactly what real ISS mission
planners balance between the CDRA and the Sabatier system. Named here so it reads as
intended: a player who wants the reactor fed keeps the scrubber's demand low, or builds
the reactor in the room the CO₂ is thickest.

## 2. The two machines

**Water electrolyzer.** `2 H2O → 2 H2 + O2`, real electrolysis, power-driven — the same
shape `CrackingTowerBlockEntity` already established: one feed slot, no solid product,
vents straight into its own sealed room, `BACKPRESSURE` when there is nowhere to vent.
Feed is a water bottle (`Items.POTION` + `Potions.WATER`) — the exact item
`DehumidifierBlockEntity` already produces, so the loop's own byproduct is directly the
next machine's own feed, no new item invented. No catalyst item: real electrolyzer
electrodes are durable equipment, not a reagent, and inventing a consumed part for a
process that genuinely does not need one would be dishonest in the other direction from
the polymerizer's titania (deliberately not the same shape as the Sabatier reactor
below, and it should not be — a design that gave every machine a consumed catalyst
"for consistency" would be pattern-matching over chemistry).

**Sabatier reactor.** `CO2 + 4 H2 → CH4 + 2 H2O`, over a nickel catalyst — real,
industrial, and Ni is already in the mod (`PURE_NICKEL`, the Mond process's own
product). The same named simplification the polymerizer's titania already carries
(`design/petrochemicals.md` §2/§6): a real heterogeneous catalyst is not
stoichiometrically spent, and a small amount is consumed per batch anyway, because
"installed once, forever" would leave `PURE_NICKEL` with one fewer real use than it
has today. Reagents: CO₂ and H₂, **both** read off the room, mirroring
`PolymerizerBlockEntity`'s ethylene read — the one new shape is that this machine
needs two room reagents at once rather than one, so it gets its own `WorkState`
(`NO_FEEDSTOCK_GAS`) rather than overloading `NO_REAGENT`, whose label is hard-coded
to the fluidized bed's own hydrogen (rule: a `WorkState` label belongs to the machine
whose remedy it actually states, the same lesson `NO_ETHYLENE` already recorded).

Neither machine gets a JEI chart (no dial to sweep, the same reasoning
`design/petrochemicals.md` §2 gives the cracking tower and the polymerizer); both get a
usage note explaining the loop.

## 2.5. The Bosch reactor — the real alternative to Sabatier

Real ISS/Mars mission literature treats Sabatier and the Bosch reaction as the two
genuine candidates for closing the carbon loop, and they trade off against each other
rather than one simply being better: `CO2 + 2 H2 -> C(s) + 2 H2O`. Same room reagents
as the Sabatier reactor — the same real, named tension applies (§1: three machines can
now compete for one room's CO2 and H2, not two) — but a **real, different**
stoichiometry: Bosch needs only half the hydrogen per CO2 that Sabatier does
(`H2_PER_BATCH_MOL = 4.0` against Sabatier's `8.0`, for the same `CO2_PER_BATCH_MOL =
2.0`), because the carbon leaves as a solid instead of being built into methane. The
real trade a player is offered: cheaper on hydrogen, but the carbon has to be dealt
with rather than simply burned for power the way Sabatier's methane can be.

**Catalyst: iron, not nickel.** Real Bosch reactors traditionally run over an iron
catalyst (nickel works too, but iron is the more common literature choice, and it is
also the one that keeps this machine's own bill of materials distinct from the
Sabatier reactor one bench over). `IRON_POWDER` is already reachable off the fluidized
bed with two existing uses (smelting, the SLS printer); this is a third.

**Same shape as `PolymerizerBlockEntity`**, with a bonus: a solid item feed and a
solid item product (`carbon_powder`, new), plus a room reagent read exactly like the
Sabatier reactor's own two-gas check — the first machine to combine both shapes at
once. Water vapor vents into the room as a genuine byproduct, same as Sabatier's.

**Carbon's own honesty.** `carbon_powder` is `TERMINAL` (§4 of `NoDeadEndsTest`) with
no invented use: real steelmaking alloys carbon into iron, and this mod's own
`ColdWorking` hardness model already has a place a carbon-bearing "steel" billet could
plug into — but no PLAN.md phase names that yet, and inventing one now to satisfy the
reachability test would be exactly the lie rule 14 exists to refuse. A real feedstock
with an honest "not yet", the same standing `ALUMINUM` already has.

## 2.6. The troilite roaster — the sulfur chain's own first half

PLAN.md's v0.6 line also names a **sulfur chain**, and troilite (`FeS`, already one of
`OreBody`'s minerals, its own doc comment already saying "the sulfur has to go
somewhere") is where it starts. Real roasting: `4 FeS + 7 O2 -> 2 Fe2O3 + 4 SO2`,
balanced and gametested (`sim/ore/TroiliteRoasting.java`). This is the **roasting**
half only — SO2 genuinely vents into the room, real and dangerous, but the
SO2 -> SO3 -> H2SO4 acid-finishing chain `Gas.SULFUR_DIOXIDE`'s own doc comment already
names as a future use is **not** built here (still owed, §5).

**Reads a whole ore batch, not a dedicated concentrate item.** Fed `crushed_ore`
already carries its own `OreGrade` in `ModDataComponents.ORE_BATCH`
(`ElectrolysisCellBlockEntity` established reading a whole assemblage off one
representative item this same session) — the roaster computes the troilite fraction of
whatever grade it is handed rather than requiring a separate "troilite concentrate"
item nobody has a reason to smelt down to first. Ordinary chondrite carries troilite at
6% by mass (`OreBody.chondrite`); metal-rich seams carry more.

**Same shape as the Bosch reactor**: a real item feed, a real solid product
(`hematite_ore` — the same oxide `ILMENITE_ORE`'s own smelt-to-iron path already uses,
so no new downstream item was invented for it), and a room reagent read exactly like
Sabatier's and Bosch's own gas checks, reusing `WorkState.NO_OXYGEN` rather than
inventing a fourth reagent-shortfall label for what is structurally the same "the room
doesn't have what this batch needs yet" state the other two already report.

**A third machine now competing for the room's own chemistry.** Sabatier and Bosch
already compete for CO2 and H2 (§2.5); the roaster adds a third, independent contest —
it wants the room's oxygen, the same gas a player is breathing and the same gas a
combustion generator or fuel cell in the same room would also be drawing down. Named
here rather than treated as a bug: a player who wants the roaster fed keeps other
oxygen-hungry machines out of the same sealed room, or builds it somewhere with real
airflow to spare.

## 2.7. The sulfuric acid plant — the sulfur chain's second half

The roaster (§2.6) makes SO2; this closes the chain PLAN.md's line names and
`Gas.SULFUR_DIOXIDE`'s own doc comment already promises: the real industrial **Contact
Process**, `2 SO2 + O2 -> 2 SO3` over a catalyst, followed by absorption into water,
`SO3 + H2O -> H2SO4`. Combined into one net, balanced equation the same way the
roaster's own doc comment already folds oxidation and decomposition into one honest
line:

```
2 SO2 + O2 + 2 H2O -> 2 H2SO4
```

**Three room reagents at once — a first.** Sabatier and Bosch each read two gases from
their room; the acid plant reads **three**: `SULFUR_DIOXIDE`, `OXYGEN`, and
`WATER_VAPOR` — the exact gas Sabatier and Bosch already vent as their own byproduct.
Build a roaster, a Sabatier or Bosch reactor, and an acid plant in the same sealed room
and every reagent this machine needs is already being produced there by something
else — the loop the whole of §1–§2.6 has been building toward finally has a sink that
turns waste gas into a carried, tradeable liquid rather than just venting it. Gets its
own `WorkState` (`NO_ACID_FEEDSTOCK`) rather than overloading `NO_FEEDSTOCK_GAS`, whose
remedy text is hardcoded to name CO2 and H2 specifically (the same rule §2.5 and §2.6
already followed: a `WorkState` label belongs to the machine whose remedy it actually
states).

**Catalyst, honestly named.** The real Contact Process runs over platinum (the
original 1831 patent) or, in every modern plant, vanadium(V) oxide — neither exists as
a mineral in this mod, and inventing a vanadium ore vein for one recipe would be scope
creep this slice doesn't need. `hematite_ore` (Fe2O3) — the roaster's own product, one
bench over — is used here instead: a real, documented catalytic pathway for SO2
oxidation in atmospheric and mineral-dust chemistry, but honestly **not** the
industrial-standard choice, named exactly the way §2.5 already named iron over nickel
for Bosch as "the more common literature choice" rather than pretending there is only
one right answer. Consumed in a token amount per batch, the same simplification every
catalyst in this loop already carries.

**Product: a new item, not a room gas.** `sulfuric_acid` — a plain item (a sealed
container, not a fluid system this mod doesn't have), the loop's first product that
leaves the room as something a player carries rather than something vented or burned
in place. `TERMINAL` with an honest not-yet-used note (§4 of `NoDeadEndsTest`): real
uses are ore leaching and lead-acid battery electrolyte, and this mod's own
`POWER_CELL` doesn't model battery chemistry yet — the same standing `carbon_powder`
and `ALUMINUM` already have, not a lie invented to satisfy the reachability test.

## 3. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | electrolyzer fed a water bottle vs. empty; electrolyzer with no sealed room (`BACKPRESSURE`); Sabatier with nickel and both gases vs. nickel and only one of the two vs. no nickel at all; a room running a scrubber and a Sabatier reactor at once; roaster with crushed ore and plentiful vs. starved oxygen; acid plant with hematite and all three of SO2/O2/water vapor vs. missing any one of the three |
| **Player behaviours** | dehumidify a room, carry the bottle to an electrolyzer, carry the H2/O2-vented room's own oxygen into breathing, carry the Sabatier's methane to a combustion generator, carry its water vapor back through a dehumidifier, roast crushed ore for hematite and SO2, feed hematite and the room's own SO2/O2/water vapor into the acid plant for bottled sulfuric acid — the whole loop, hand to hand |
| **World events** | the receiving room losing its seal mid-batch on any machine; CO2 draining because a scrubber in the same room is also running; multiple machines in one room competing for the same gas (CO2/H2 between Sabatier and Bosch, O2 between the roaster and a player breathing, SO2/O2/water vapor all three at once for the acid plant) |
| **Expected** | electrolyzer conserves H and O (2:1 mole ratio between the H2 and O2 it vents); Sabatier only runs with nickel loaded **and** both gases present, and reports which is missing when it is not; both gases are drawn down, never conjured; the methane it makes is real `Gas.METHANE`, usable by the generator that already exists; the roaster only runs with enough oxygen for the fed batch's own troilite fraction; the acid plant only runs with all three reagents present, and every one of them is drawn down for real, never conjured |

**Mutations planned:** swap the electrolyzer's H2:O2 output ratio away from 2:1 → the
mole-conservation test goes red; let Sabatier run with only one of the two gases
present → the "both gases required" row goes red; route `NO_FEEDSTOCK_GAS` through
`NO_REAGENT` instead of its own value → the reported remedy names hydrogen specifically
when carbon dioxide was the one actually missing; let the acid plant run with only two
of its three reagents present → the "all three required" row goes red; drop one of the
acid plant's reagent draw-downs → the conservation row catches acid conjured from
nothing.

## 4. Deliberate simplifications, named

- **No literal joule accounting for electrolysis' real ~237 kJ/mol.** Power buys rate,
  never a different reaction, on every machine in this mod (`machines.md` §7) — this
  one is no exception, named rather than silently assumed.
- **Sabatier's nickel is consumed in a token amount per batch**, the same named
  simplification the polymerizer's titania already carries. The water electrolyzer
  deliberately does **not** get an equivalent consumed part — real electrolysis
  genuinely does not need one, and a matching item here would be decoration, not
  chemistry.

## 5. What v0.6 still owes

The reduction furnace is built (§2.5 — the Bosch reactor), and the whole sulfur chain
is now built: roasting (§2.6 — the troilite roaster, real FeS + O2 -> Fe2O3 + SO2) and
acid-finishing (§2.7 — the sulfuric acid plant, real SO2 + O2 + H2O -> H2SO4). Water
plumbing is built too, in the shape `design/water-plumbing.md` actually argues for
(automation, not a second liquid-pipe medium): the dehumidifier is a real `Container`
now, hopper-drainable from below, closing the one water-related step in the whole loop
that used to need a player's own hand every time. Ammonia heat pipes are built too — see
`design/ammonia-heat-pipes.md` — a sealed, passive conductor moving real watts between
two rooms at the real effective conductivity of an ammonia loop heat pipe. PVC and
biocides sit downstream of the acid chain further still and are not built.
**Phase-change material blocks are built too**, in their own doc rather than here —
see `design/phase-change-blocks.md` — closing out everything this slice named as owed.
