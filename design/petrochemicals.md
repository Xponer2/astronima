# System Design — Petrochemicals & Polymers (v0.58)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose the work into sub-parts
> and plan each before writing code (rule 10). Every test is a player scenario, never
> an assertion on a number the code just computed (rule 11).

Status: **built and gametested.**

## 1. What this phase is for

`ModItems.SLUDGE`'s own doc comment already says it: *"carbon and sulfur compounds...
PLAN already schedules as the v0.58 petrochemical feedstock."* `THOLIN_CLUMP` is the
same story — organic kerogen, `Mineral.THOLIN`, present in every chondrite and burned
for nothing but furnace fuel today. Two items the mod has carried since Tier 1, waiting
for the machine that actually uses them, plus `TITANIA` — reachable since the ilmenite
chain, `TERMINAL` in `NoDeadEndsTest` with no consuming recipe. This phase gives all
three a real use, and opens five new craftable items behind it.

## 2. The chain

```
tholin_clump / sludge  --[Cracking Tower]-->  ethylene (gas) + methane (gas, byproduct)
ethylene (gas, room) + titania (catalyst)  --[Polymerizer]-->  polyethylene (item)
polyethylene  --[crafting table]-->  mylar, kapton tape, acoustic foam, sleeping bag
```

**Cracking tower.** Thermal cracking of a long-chain hydrocarbon really does split it
into a shorter alkene and lighter gases — that reaction is real. What is not real is
giving kerogen (`Mineral.THOLIN` has no formula; `Formula.tryParse("kerogen")` is
empty by design, see `FormulaTest`) an exact stoichiometric equation — kerogen is a
class of organic macromolecules with no fixed composition, and inventing one would be
exactly what rule 14 exists to refuse. So the tower is an **engineering yield split**,
named as such: a charge of tholin/sludge converts entirely to gas, most of it ethylene
and the rest methane, in a fixed mass ratio (`Cracking.ETHYLENE_MASS_FRACTION`). No
solid residue is tracked — real cracking leaves coke, and tracking a byproduct item
that then also needs its own consuming recipe is exactly the scope the ordering
principle in `ores.md` §8 already argues against for a difference no player could act
on differently. Named here rather than silently dropped.

Feed: `tholin_clump` or `sludge`, either accepted (mirrors `hasFeed()` accepting more
than one item id, same shape `FluidizedBed`'s `feedMicrons()` already reads off
whichever crushed-ore item is present). Output: ethylene and methane vented into the
tower's own sealed room — the exact `receivingRoom()` / `WorkState.BACKPRESSURE`
pattern `ElectrolysisCellBlockEntity` already uses, reused rather than reinvented.

**Polymerizer.** Addition polymerization is the simplest real polymer chemistry there
is: *n* C₂H₄ → (C₂H₄)ₙ, needs a catalyst and does not consume it stoichiometrically.
Real industrial polyethylene is made with Ziegler-Natta catalysts — titanium
compounds. `TITANIA` (TiO₂) is already in the mod, already reachable off the ilmenite
chain, and already has no consuming recipe. Using it as the polymerizer's catalyst
item is not a coincidence dressed up after the fact — titanium-based catalysts are the
real reason polyethylene plants exist at all. The catalyst is consumed in the
mod (a small amount per batch, a simplification named here: a real catalyst is not
stoichiometrically spent, but "loaded once and never again" would make titania
`TERMINAL` again the moment a player has one, which is worse).

Feed: `titania` (catalyst, `SLOT_INPUT`). Reagent: ethylene, read from the tower's own
room the same way `FluidizedBedBlockEntity` already reads hydrogen — `roomTouching`,
`room.gases().get(Gas.ETHYLENE)` — except consumed **once per finished batch**
(`finishBatch`), not continuously per tick, because polyethylene's yield does not
depend on a spin regime the way `CentrifugalBed` does; batching it is the honest
shape for what is actually a simple stoichiometric reaction. No reagent reads as its
own `WorkState` (`NO_ETHYLENE`), the same shape `NO_REAGENT` already established for
the fluidized bed, with its own label rather than reusing the hydrogen-specific text.
Output: `polyethylene` (`SLOT_OUTPUT`).

**Downstream, at a crafting table — no third machine.** Mylar (BoPET) and Kapton
(polyimide) are, in real chemistry, different polymer families from polyethylene —
naming that rather than pretending otherwise. Building a distinct machine step and a
distinct precursor chain for each would multiply this phase by three for a difference
no player can act on differently, the same ordering-principle cut the cracking tower
already makes for its own byproduct. So `polyethylene` is the mod's one general
engineering-plastic stock, and `mylar` / `kapton_tape` / `acoustic_foam` /
`sleeping_bag` are ordinary shaped/shapeless recipes off it — ordinary content, not a
new mechanic, which is exactly what makes them cheap to add and worth adding four of
in one phase.

## 3. What each new item actually does

- **`polyethylene`** — the base stock. `Chemistry` gets it as `NOTE_POLYMER`
  (new note key): a polymer has no single molar mass, and claiming one would be the
  same dishonesty `Formula.tryParse` already refuses for kerogen. `mylar` and
  `kapton_tape` get the same note; `acoustic_foam` and `sleeping_bag` are manufactured
  goods (foam + backing; fabric + fill) and get no `Chemistry` entry at all, the same
  as any other assembled item.
- **`mylar`** — a second `SuitRepairItem` for `THERMAL_LAYER`, alongside the existing
  `insulation_weave`. Not a replacement: a second path to the same fix is a real
  choice (which one a player has on hand), not a tier bump on existing content — the
  existing recipe is untouched.
- **`kapton_tape`** — a second `SuitRepairItem` for `HELMET_SEAL`, alongside
  `sealant_patch`. This is the item `ModItems.SEALANT_PATCH`'s own precedent and
  `PLAN.md`'s v0.58 line both point at ("finally the sealant"): the real material next
  to the recipe that has stood in for it.
- **`acoustic_foam`** — a real, placeable block, crafted from polyethylene. Its
  thematic job (bringing a loud room under `Acoustics.REST_BLOCKED_ABOVE_DB`) needs a
  block-aware absorption model `sim/Acoustics` does not have yet — it currently
  combines point sources and spreads them with distance, with no notion of what is
  between source and listener. Building that is a real, separate acoustics feature,
  not a one-line hook, and is named in `BACKLOG.md` rather than bolted on half-built
  here (rule: no half-finished implementations). The block itself is genuine content
  today — an interior panel — same standing as any other decorative/insulating block
  in the mod before its full mechanic lands (`PACKED_TAILINGS` shields before any
  radiation model consumes it).
- **`sleeping_bag`** — a real placeable block, not a decoration: `use()` calls
  vanilla's own `Player.startSleepInBed`, which sets a respawn point and, given
  in-game night and a sleeping player, skips it — vanilla's own mechanic, reused
  rather than reinvented. Deliberately real rather than shipped inert: an item named
  "sleeping bag" that does nothing when used is worse than not shipping it at all,
  which is the same reasoning `BACKLOG.md` already applies elsewhere. Nothing in this
  mod currently lets a player set a respawn point at all — this is that mechanic's
  first entry, kept small on purpose: a single block, vanilla's sleep API, no new bed
  geometry.

## 4. Polymer embrittlement

*"Polymer embrittlement below −20 °C (existing heat rule) now bites your own
products."* The existing heat rule is `RoomState.temperatureK()`, already read by
every machine in this chain. Rather than a hard refusal (which would make a repair
part sometimes simply unusable, with no visible reason on the item itself), this
reuses a mechanism that already exists and already means exactly this:
`EvaSuitItem.repair(stack, subsystem, quality)` already takes a starting-life
`quality` — *"a rushed field fix works now and fails sooner, "* the doc already says.
`SuitRepairHandler.apply` is the one place that calls it, server-side, already holding
the item stack before it applies the repair. A new `Polymer.embrittledQuality(base,
temperatureK)` (Minecraft-free, beside `Formula`) derates that quality when the
player's own room is below 252.15 K (−20 °C) **and** the part in hand is one of the
two polymer repair items — cold plastic really does go brittle, and a rushed-looking
patch that fails sooner is the honest way to show it, using a number the suit already
tracks rather than inventing a new one.

## 5. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | tholin_clump feed vs. sludge feed to the cracking tower; a tower with no sealed room (`BACKPRESSURE`); a polymerizer with titania but no ethylene (`NO_ETHYLENE`); a polymerizer with ethylene but no titania (`STARVED`); repairing with kapton_tape/mylar above −20 °C vs. below it; repairing with an ordinary (non-polymer) part in the cold, which must be unaffected |
| **Player behaviours** | crack a charge, walk the gas to a sealed room with a gas pump (existing plumbing, no new transport built), run the polymerizer there; hold a suit and kapton_tape outside in the cold and repair the helmet seal; place a sleeping bag and sleep in it |
| **World events** | the receiving room losing its seal mid-batch (tower stalls, same as the electrolysis cell); the room cooling through −20 °C between crafting the tape and using it (the check reads temperature at the moment of repair, not of crafting) |
| **Expected** | ethylene+methane mass-conserve against the feed charge; polyethylene requires both titania and ethylene, in that both being absent is reported as two different, correctly-worded stalls; a cold-applied polymer repair starts with less life than the same part applied warm; an ordinary part's quality is untouched by temperature; sleeping in the bag sets the player's respawn point |

**Mutations planned:** swap `ETHYLENE_MASS_FRACTION` for a value that does not sum to
1.0 with the methane fraction → the mass-conservation test goes red; route
`NO_ETHYLENE` through the same check as `NO_REAGENT` instead of its own gas read → the
"titania present, ethylene absent" row reports the wrong stall; drop the
`SuitRepairHandler` temperature check for one of the two polymer items but keep it for
the other → the row asserting *both* kapton_tape and mylar derate goes red for
whichever was dropped; apply the embrittlement check to a non-polymer part by mistake
→ the "ordinary part unaffected" row goes red.

## 6. Deliberate simplifications, named

- **No solid residue from cracking.** Real coke, left untracked — named in §2.
- **Titania is consumed, not merely installed.** A real catalyst is not
  stoichiometrically spent; tracking "installed once" would make titania `TERMINAL`
  again the moment one is owned — named in §2.
- **One polymer stock for four different real polymer families.** Mylar and Kapton
  are chemically distinct from polyethylene in reality; the mod gives all four
  downstream items the same `polyethylene` precursor rather than three more
  machine-and-precursor chains for a difference no player can act on differently —
  named in §2 and §3, and `Chemistry` reflects it honestly by giving all three a
  `NOTE_POLYMER` ("no single formula") rather than a fabricated one.
- **Acoustic foam does not yet dampen sound.** The absorption model it would need is
  a separate acoustics feature, named in `BACKLOG.md` rather than built half-sized
  here — §3.
