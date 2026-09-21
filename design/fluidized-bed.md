# Plan — v0.55b The Fluidized-Bed Reduction Reactor

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–21 — rather than recalling them.

Status: **built and gated server-side (B1–B4): sim core, `Mineral.ILMENITE`, ilmenite ore +
worldgen, the crusher branch, the `FluidizedBedBlock` machine, reachability, JEI, datagen, a
gametest. Client rendering (block model, spin dial + regime readout, lamp, textures) is
`runClient` — logged in PLAYTEST §Z.** See §9 for the increment.

**Update:** the spin dial described throughout §3, §4, §6, §9 below is gone — *"убери крутилки у
машин сделай просто автоматически... крутилки тупо бесполезны"*, the same removal the retort and
the carbonyl refiner already went through (see `design/calibration.md`'s update note). The player
no longer "trims the spin to match the grind" — `FluidizedBedBlockEntity#setting()` computes
`FluidizedBedControl#matchedDialFor(feedMicrons())` itself: a bisection search brackets the
`BOILING` band for whatever grind is actually in the feed and returns its midpoint, every time
the feed changes, with no player action at all. The two hazards
this document built the whole machine's identity on — spinning too slow (blows the bed out) and
too fast (packs it to the wall) — cannot happen through the real block any more, so
`theWrenchRezeroesADialWithoutMovingIt` and the three-spin comparison half of
`scenario_a_fluidized_bed_must_match_the_spin_to_the_grind` were removed; the underlying
fluidization physics they proved is still guarded directly, Minecraft-free, by `FluidizedBedTest`
(now including `matchedDialAlwaysLandsInTheBoilingBand` and
`matchedDialSitsAwayFromBothEdgesOfItsOwnBand`, which guard the automatic policy itself). The
rest of this document — the chemistry, the worldgen, the product chain — is unaffected and left
as written below; read "the player trims the spin" as "the drum matches its own spin" throughout.

---

## 1. The reaction PLAN already named

> *"**Fluidized-bed reactor:** FeTiO₃ + H₂ → Fe + TiO₂ + H₂O (ilmenite joins worldgen).
> TiO₂ feeds v0.62 paint and (reduced, vacuum arc) titanium."*

Hydrogen reduction of ilmenite — the mineral the Apollo samples made famous, and the
canonical lunar/ISRU oxygen-and-iron reaction. It is balanced one-for-one:

```
FeTiO₃  +  H₂   →   Fe  +  TiO₂  +  H₂O
151.71     2.02      55.85   79.87    18.02      (g/mol; 153.73 in, 153.73 out)
```

It separates *and* transforms in one step: the iron oxide half of the ilmenite is reduced to
metal, the titanium half is left as titania. Out comes iron powder, TiO₂ for v0.62 albedo paint
and (vacuum-arc reduced) titanium, and water for the loop.

**And the hydrogen is consumed — a deliberate contrast with the carbonyl refiner one bench over.**
The Mond process's carbon monoxide is a *carrier* that comes back; here the H₂ gives up an
electron pair to the oxygen and leaves as water. One machine hands its gas back and one spends
it, and the player should feel that difference: CO you hunt once and keep, H₂ you must keep
supplying.

## 2. The problem this machine exists to solve, which is the whole mod's problem

**A fluidized bed does not work on an asteroid.** A classic bed is a balance: gas drag lifting
the particles up against their *weight* pulling them down, and the bed hangs suspended — boiling
— in between. Take the weight away and there is nothing for the drag to balance. At the body's
honest ~1/70 g ([microgravity.md](microgravity.md) §2) the minimum-fluidization and
entrainment velocities both collapse toward zero and the "bed" is a dust cloud that the faintest
draught carries off. You cannot hold a dense, well-mixed bed in free fall.

The real answer, and it is a real space-ISRU proposal, is to **make your own gravity: spin the
bed.** A rotating (centrifugal) fluidized bed replaces `g` with the centripetal acceleration
`a = ω²r` at the drum wall. Spin the drum and the particles are flung outward against the
perforated wall exactly as weight would hold them to a floor; blow the reducing gas *inward*
through that wall and it fluidizes them against the artificial gravity you dialled up.

So the microgravity that is a hazard everywhere else in the game becomes this machine's **control
knob**. That is the design in one sentence: *the thing that makes a normal fluidized bed
impossible here is the thing the player operates.*

## 3. The single verb (rule 8): spin

Every processing machine so far controls a different quantity, and this one is no exception:

| Machine | The dial | Fails by |
|---|---|---|
| Solar retort | temperature | over-baking (sinter / chlorine) |
| Carbonyl refiner | temperature *band* | parking in the gap (poison) |
| Winnowing table | *no dial* — the crusher sets it | too-coarse feed won't classify |
| **Fluidized bed** | **drum speed → artificial gravity** | too slow blows the bed out; too fast packs it to the wall |

The gas flow is **fixed**, not a second dial: the machine runs the hydrogen at the rate the
chemistry needs — enough to reduce, and enough to keep sweeping the product water away so the
reaction does not stall at equilibrium. What the player trims is the spin, and the spin alone.

**The two failures bracket the good band and are physically opposite:**

- **Spin too slow** → artificial gravity too weak to hold the bed against that fixed flow → the
  particles are carried up and **out of the exhaust**. You lose feed *and* freshly-made iron out
  the vent, unrecovered. (`Ugas ≥ U_terminal`.)
- **Spin in the band** → the bed **boils** — vigorous gas–solid contact, water swept, iron
  reduced. (`U_mf ≤ Ugas < U_terminal`.)
- **Spin too fast** → artificial gravity so strong the fixed flow can no longer lift the bed → it
  **packs to the wall** as a fixed bed, the gas channels through it, and reduction stalls. Also
  wastes motor power. (`Ugas < U_mf`.)

## 4. The window is the crusher's again, and the lesson is the opposite of the winnowing one

Both minimum-fluidization and terminal velocity scale with particle size, so the whole spin
window slides with how finely the ilmenite was ground:

| Grind | Usable drum speed (fixed 0.15 m/s flow, 0.40 m drum) |
|---|---|
| 30 µm — fine dust | **60 – 570 rpm** — must spin *fast* to pin the dust |
| 120 µm — grain size | 15 – 142 rpm |
| 500 µm — coarse | **4 – 34 rpm** — spin gently, or it packs |

So the crusher dial gets a *third* distinct consequence (liberation was the first, density
classification the second). And it is the **opposite** lesson from the winnowing table: there,
finer is simply better; here there is no "better" grind, only a **match** — the finer you
ground, the faster you must spin, and a fine grind run slow blows out exactly as a coarse grind
run fast packs solid. The window is always about a 9.5× speed range, forgiving enough to find
and tight enough to miss.

## 5. Why it is a v0.55 machine

It needs ~1000 °C held (a heater, so electricity) and a motor to spin the drum (more
electricity). Two reasons it could not exist before the power tier, same as the carbonyl refiner.
Its waste heat is already accounted for by v0.5's law: every watt drawn is a watt into the room.

The hazard it *handles* is hydrogen — flammable across a wide range, already modelled in
`sim/burn` with the analyzer and alarm to read it — which is why the **VR simulation pod ships
this same phase**: the plan wants players to learn H₂ handling in a dimension where a mistake
resets instead of levelling the base. No new poison is invented here; the carbonyl refiner
already did that, and rule 8 says one hazard per phase earns one instrument.

## 6. Decomposition

```
B1  The fluidization physics   MC-free: grind + spin → regime, contact, entrainment (CentrifugalBed)
B2  The reduction chemistry    MC-free: stoichiometry, H2-limited conversion, entrained losses (IlmeniteReduction)
B3  The mineral                ilmenite in the Mineral registry + worldgen + block/item/textures
B4  The machine                drum block, spin dial, regime indicator, power, I/O slots
B5  Verification
```

**This document covers B1 and B2 (the sim core) — the rest is the next increment.**

### B1 · The fluidization physics — `CentrifugalBed`

| | |
|---|---|
| **Does what** | Given the crushed grain size and the drum speed, says which regime the bed is in (packed / boiling / blowing out), how good the gas–solid contact is, and how hard it is losing solids out the exhaust |
| **Real science** | `a = ω²r`; Wen & Yu minimum-fluidization velocity and Haider–Levenspiel terminal velocity, both with `a` in place of `g`; H₂ gas properties at 1273 K |
| **Fails how** | A window too wide makes the spin a formality; too narrow and it is unusable. Grounded in the real velocities, the window is ~9.5×, checked in the tests against the same arithmetic |
| **Proven how** | The three regimes appear at the drum speeds the physics predicts, and the blow-out floor rises as the grind gets finer |

### B2 · The reduction chemistry — `IlmeniteReduction`

| | |
|---|---|
| **Does what** | Steps a bed of ilmenite + product through reduction: consumes H₂ one-for-one, makes iron, titania and water, and blows a fraction of the *whole* bed out the exhaust when it is entraining |
| **Real science** | FeTiO₃ + H₂ → Fe + TiO₂ + H₂O, 1:1:1:1:1; conversion rate driven by the bed's contact quality; H₂ as the hard limit, because it is consumed |
| **Player does what** | Feeds crushed ilmenite, pipes in hydrogen, draws power, sets the spin |
| **Player sees what** | The bed regime on the block (per rule 9): PACKED / BOILING / BLOWING OUT, and what it is short of |
| **Fails how** | Spun too slow, the recovered iron is a fraction of the charge because the feed left out the vent before it reduced; spun too fast, nothing reduces at all |
| **Costs what** | Power, hydrogen, and the attention to match the spin to the grind |
| **Proven how** | A clean run gives equal moles of iron, titania and water with stoichiometric H₂ spent; a blowing-out run loses the bed; a packed run reduces nothing |

## 7. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | packed / boiling / blowing out; fine grind vs coarse; H₂ ample / scarce / none; charge full / empty; powered / not |
| **Player behaviours** | grinds fine and spins slow (dust out the vent); grinds coarse and spins fast (packed solid); sets it right and walks away; feeds it no hydrogen; feeds it too little hydrogen |
| **World events** | power failing mid-batch; the drum's supply of H₂ running out mid-batch |
| **Expected** | a matched run reduces the ilmenite to iron + titania + water, spending one H₂ per iron; a slow-spun run recovers a fraction; a fast-spun run recovers nothing; the fluidization window slides with the grind |

**The row that matters most:** *spun too slow, you lose the feed out the exhaust.* Without it the
spin is a formality and the machine is a button — the winnowing-table mistake in a new costume.

**The second:** *the hydrogen is spent, not returned.* If a completed reduction handed the H₂
back, this would be the carbonyl refiner with different constants (rule 8), and the contrast the
whole phase is built on — carrier vs reagent — would be gone.

**Mutations planned:**

| Mutation | Should go red |
|---|---|
| Make entrainment lose nothing (bed never leaves) | `spinningTooSlowBlowsTheFeedOutTheExhaust` |
| Let reduction proceed while packed (contact ignored) | `aBedPackedToTheWallReducesNothing` |
| Return the H₂ instead of consuming it | `theHydrogenIsSpentNotHandedBack` |
| Widen/slide the regime thresholds | the `CentrifugalBed` regime tests, which pin real drum speeds |

## 8. What building it changed

**The substitution is everywhere or nowhere.** The two velocities have to be computed with the
artificial gravity `a` in place of `g` *everywhere it appears* — inside the Archimedes number as
well as in `a = ω²r`. A draft that left `g` in the Archimedes group froze the window: the regime
stopped moving with the spin, which is the entire machine gone. The `CentrifugalBed` regime tests
pin absolute drum speeds (14.9 / 142 rpm at 120 µm, 59.5 / 568 at 30 µm) computed independently in
Python, and the mutation that freezes `artificialGravity` to a constant turns five of them red at
once — the guard against exactly that draft.

**The four planned mutations all landed** (rule 12): entrainment losing nothing, reduction
ignoring contact, the hydrogen not being consumed, and the frozen artificial gravity each turned
the named test red before being reverted.

**Rule 13 made the sequencing honest.** The sim core cannot land alone: `ArchitectureRulesTest`'s
rule-13 guard fails a build the instant a model in `sim/` has no consumer outside its package, so
"sim first, block later" is not a state the repository will hold green. The first consumer is
therefore the debug command the project's own debug-command rule requires anyway —
`/astronima fluidbed sweep <µm>` and `/astronima fluidbed at <µm> <rpm>` print the regime,
artificial gravity, contact, entrainment and iron recovered, driving the same two-call path
(`CentrifugalBed` → `IlmeniteReduction`) the block will. So the model is genuinely exercised and
readable before the block exists, which is what rule 1 asks for.

**Still owed (B3, B4) — the next increment.** The block itself, and with it: ilmenite in the
`Mineral` registry and worldgen, a crushed-ilmenite feed and titania product, the drum-speed
dial reusing `ProcessingMenu`'s `setting()` channel, and the regime surfaced through new
`WorkState` values (`PACKED`, `BLOWING_OUT`) so no new client rendering is needed. The in-world
regime indicator and the block model are `runClient` work and go in PLAYTEST when they land.

---

## 9. B3 + B4 — the mineral and the machine (this increment)

> Re-read rules 1–21 before working from here — not from memory. This section was written
> against them.

**Why B3 and B4 land together, not one then the other.** B3's product is crushed ilmenite; the
only thing that consumes it is the fluidized bed, which is B4. Shipping B3 alone leaves crushed
ilmenite (and ilmenite ore behind it) as a **dead end**, which `NoDeadEndsTest` fails on an
ordinary build — the same guard that caught the tailings stream. So the gate-passing unit is the
whole chain: **ilmenite ore → crush → crushed ilmenite → fluidized bed → iron powder + titania +
water.** The two velocities' sim (§8) already landed with the debug command as its first
consumer; the block is the *real* consumer, and it arrives with a feed to eat and products that
each have somewhere to go.

### The product/consumer chain, and how each end avoids a dead end

| Thing | Where it comes from | Where it goes (so it is not a dead end) |
|---|---|---|
| `ilmenite_ore` (block) | worldgen, deep rock | crusher feed → `crushed_ilmenite` (a `Transformation`) |
| `crushed_ilmenite` (item) | ore crusher, carrying the grind µm | fluidized-bed feed |
| `iron_powder` (item) | the bed's reduced iron | **smelts to an iron ingot** — an immediate, real use (reduced-iron powder metallurgy). Later the SLS printer sinters it too |
| `titania` (item, TiO₂) | the bed's titania half | **`USE_PENDING → v0.62`** — the plan's albedo paint (`## v0.62` exists). Honest debt, not an invented use |
| water | the bed's H₂O | added to the room as `WATER_VAPOR`, exactly as the refiner hands CO back — the dehumidifier bottles it. No item |

The hydrogen is drawn **from the room** and **consumed** (added to nothing), which is the whole
contrast with the refiner one bench over (§1). It is 12 % of deep gas pockets — the same supply
the fuel cell wants — so the player already has a route to it.

### B3 · The mineral, the ore, and the feed

**Leaf B3a — `Mineral.ILMENITE`.**

| | |
|---|---|
| Does what | Names the real mineral: `FeTiO₃`, ρ 4.79 g/cm³ (the very density `CentrifugalBed.SOLID_DENSITY_KGM3` already assumes), non-magnetic, a new `Tier.THERMOCHEMICAL` (hydrogen reduction, not carbonyl chemistry) |
| Player does what | reads it in JEI / the ore tooltip — it is documentation, the honest home for the formula |
| Player sees what | the formula and name where every other mineral shows theirs |
| Learns it how | JEI + the mineral's own display name |
| Fails how | a wrong density here would silently move the whole fluidization window; it is pinned to 4790 which `CentrifugalBed` already uses |
| Proven how | `MineralTest`: ILMENITE is non-magnetic, not native metal, formula `FeTiO3`, density 4.79 |

**Leaf B3b — ilmenite ore in worldgen.** A single-block ore in deep rock, placed by the same
positional-hash pass in `AsteroidChunkGenerator` that scatters hematite and chlorate — a
distinct depth band so it reads as its own find. Mined with bare hands like every other ore
(drops itself). Crusher feed.

**Leaf B3c — `crushed_ilmenite`, carrying the grind.** A dedicated item (not `crushed_ore`,
which is an *assemblage*; ilmenite is a pure mineral). It carries the crusher setting as a new
`GRIND_FINENESS` data component (permille, the `SETTING_SCALE` grammar), from which
`Comminution.particleSizeMicrons` gives the µm the bed's window slides on. Its tooltip shows the
µm and the spin hint, the way `CrushedOreItem` shows liberation — because a batch whose only
difference is a hidden component is the invisible-processing bug rule 9 exists for.

The crusher branches: `ilmenite_ore` → `crushed_ilmenite`; rock/seam → `crushed_ore` as before.
One dial, three consequences now (liberation, density classification, and the bed's spin
window) — rule 8 intact, because it is still *the same grind* being read three ways downstream.

### B4 · The machine

**Leaf B4a — the drum block + entity (`FluidizedBedBlockEntity extends ProcessingBlockEntity`).**

| | |
|---|---|
| Does what | Feed crushed ilmenite; each server tick reads the room's H₂, computes contact + entrainment from the feed's grind and the drum speed (`CentrifugalBed`), steps `IlmeniteReduction` (H₂ **consumed**, water to the room), and at batch end outputs iron powder + titania **scaled by what survived** |
| Player does what | grinds ilmenite, feeds it, pipes H₂ into the room, powers it, and **trims the spin to match the grind** |
| Player sees what | the regime on the block, per rule 9: `PACKED` (spun too fast — stalled), `BOILING` (working), `BLOWING_OUT` (spun too slow — losing the bed out the vent), and the stall's remedy |
| Learns it how | JEI machine page; the WorkState remedy names the fix; the recovered-mol readout |
| Fails how | spun too fast → `PACKED`, bar holds, nothing reduces (fixable, no loss). Spun too slow → `BLOWING_OUT`, the batch runs but entrains the charge out the exhaust → a fraction recovered. No H₂ → `NO_REAGENT`, holds |
| Proven how | gametest: a matched spin recovers iron+titania; a slow spin recovers a fraction (the feed left the vent); H₂ is drawn down from the room. Unit: WorkState mapping from regime |

The dial is the **spin**, mapped from `ProcessingMenu.setting()` 0..1 geometrically onto rpm so
the good band sits mid-dial for a 120 µm grind and *slides* with the grind — reusing the retort's
`setting` channel, no new sync slot. Two new `WorkState` values (`PACKED`, `BLOWING_OUT`) and one
gas stall (`NO_REAGENT`); `PACKED`/`NO_REAGENT` are non-working (bar holds), `BLOWING_OUT` works
(so the loss lands — the lesson).

**Block is a simple cube** (machine housing kit, like the carbonyl refiner) so
`BlockModelIntegrityTest` is trivially satisfied and there is no new geometry to get wrong at
half-pixel resolution (rule 15). The regime is text/lamp state, not a bespoke render.

### Test plan for B3+B4 (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | feed present/absent; H₂ ample/scarce/none; regime packed/boiling/blowing-out; product slots full/free; powered/hand |
| **Player behaviours** | grinds fine + spins slow (blows out, recovers little); grinds coarse + spins fast (packs, stalls); matches spin to grind (full recovery); feeds no H₂ (stalls); walks away mid-batch |
| **World events** | H₂ runs out mid-batch; power cut mid-batch; block broken mid-batch drops the feed; save/load mid-batch keeps progress + charge |
| **Expected** | matched run → iron powder + titania out, H₂ drawn down, water into the room; slow run → a fraction; packed run → bar holds, feed intact; no H₂ → holds |

**The row that matters most (same as §7):** *spun too slow, you lose the feed out the exhaust* —
the gametest asserts a slow-spun batch recovers strictly less iron than a matched one, driving
the block through the same door the player does (rule 13). **The second:** *the H₂ in the room
actually falls* — assert the consumer, not the number (rule 13).

**Mutations planned:**

| Mutation | Should go red |
|---|---|
| Let the bed reduce while `PACKED` (ignore the stall gate) | `packedBedStallsAndKeepsTheFeed` |
| Make `BLOWING_OUT` a non-working state (no loss) | `aSlowSpunBatchRecoversLessThanAMatchedOne` |
| Skip drawing H₂ from the room | `theBedDrawsHydrogenFromTheRoom` |
| Drop `PACKED`/`BLOWING_OUT` from the WorkState mapping | the WorkState unit test |

**Client debt (runClient, not mine) → PLAYTEST:** the drum block model and its faces, the spin
dial on the screen, the regime lamp/indicator colour, and the crushed-ilmenite / iron-powder /
titania / ilmenite-ore textures reading correctly. Everything server-side (sim consumption,
worldgen, crusher branch, reachability, datagen, the gametest) is gated here.
