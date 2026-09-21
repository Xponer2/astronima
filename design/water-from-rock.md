# Plan — Water from Rock (the solar retort)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–15 — rather than recalling them. Sim first (rule 1),
> design before code (rule 8), every stateful block is readable (rule 9), decompose and
> plan each leaf (rule 10), test the player and not the number (rule 11), plan the test
> before writing it and prove it can fail (rule 12), enter through the same door the
> player does (rule 13), move an assertion rather than dropping it (rule 14), and check
> geometry arithmetically rather than by eye (rule 15).

Status: **built and mutation-verified — see §5.**

---

## 0. Why this, and why now

Two facts sitting next to each other in the existing code, unconnected:

- `OreBody.chondrite` is **52 % serpentine**. Every block of rock the player crushes is
  mostly hydrated silicate, and after the magnet takes the metal it all becomes tailings.
- `Gas.WATER_VAPOR` exists, `Humidity` models it, and `DehumidifierBlockEntity` already
  condenses it into bottles.

So the game already has the source and already has the sink, and there is nothing in
between. Water — the thing a castaway needs most and the thing an asteroid genuinely has
most of — is currently obtainable only by finding ice, which is a lottery, not a process.

**And the science is not a stretch.** Dehydroxylation of phyllosilicates is *the* asteroid
ISRU reaction. Essentially every serious water-mining architecture that has been proposed
is some arrangement of "heat carbonaceous rock and catch the steam". It is the most
real thing that could be added to this mod right now.

---

## 1. The real mechanism

Serpentine is `Mg3Si2O5(OH)4`. The water is not ice and it is not damp — it is **hydroxyl
bonded into the crystal lattice**, about 13 % of the mineral's mass. Heating drives the OH
groups to pair up and leave as steam, collapsing the structure to anhydrous silicate:

```
Mg3Si2O5(OH)4   →   Mg3Si2O7  +  2 H2O↑          (~400–700 °C)
serpentine           forsterite + silica    steam
```

Three properties of that reaction are the whole mechanic, and each is a decision:

| Property | Real number | What it means in play |
|---|---|---|
| **There is a floor.** Below the onset the bond simply does not break, however long you wait | onset ≈ 400 °C | A retort run cold produces *nothing*. Not slowly — nothing. Waiting is not a strategy |
| **It completes in a band** | complete by ≈ 700 °C | The useful range is narrow and has an actual right answer to find |
| **There is a ceiling.** Past it the residue sinters into glassy clinker | ≈ 800 °C | Overheating is **irreversible** and ruins the residue. Underheating is not — you can re-bake |

That asymmetry is the lesson: **creep up on it.** Too cold costs you a batch of time; too
hot costs you the rock. It is the same shape as the forge's hardness-versus-ductility
trade, but reached by a different verb and with a different failure — one is a curve you
ride, this is a window you find.

### Where the heat comes from

`design/machines.md` §5 fixes this: **no power in tier 1**, deliberately, because a
castaway in the first hour has none. Combustion is already forbidden without oxygen (v0.29)
and spending oxygen to make water would be an absurd trade.

So the retort is **solar**, which is also how it is actually proposed. A concentrating
mirror needs no grid, no fuel and no oxygen — only sky and daylight. That gives the block
two constraints that are physical rather than arbitrary:

- **It must see the sky.** No mirror, no heat.
- **It only works in daylight.** The asteroid has a day; now the day is worth something.

And it creates the build the reaction really wants: the retort goes **in the roof** — the
mirror on the surface, the vessel opening into a sealed room, because steam released to
vacuum is steam lost. That is a genuinely interesting placement puzzle and it is the
correct one.

---

## 2. Decomposition

```
W1  Dehydroxylation      the yield curve and the sintering ceiling, MC-free
W2  Insolation           what temperature a mirror reaches: sky access x daylight x focus
W3  The retort block     feed, residue, focus dial, steam into the room it touches
W4  Instruments          the panel and the in-world gauge - rules 7 and 9
W5  Reachability         craftable from what tier 1 already makes; residue has a use
W6  Tests                the curve, and the player scenario end to end
```

---

## W1 · Dehydroxylation — the model

| | |
|---|---|
| **Does what** | Given a mass of feed, its serpentine fraction and a temperature, returns the water released, the residue produced, and whether the residue sintered |
| **Player does** | Nothing directly — this is the physics the dial talks to |
| **Player sees** | Through W4: a predicted yield that moves as they move the focus |
| **Learns it how** | The readout changes *before* they commit, so the window is discoverable without losing a batch |
| **Fails how** | Below onset the yield reads a flat zero, which is visibly different from "slow" |
| **Proven how** | Unit tests: nothing below onset; complete by the upper bound; sintering only above the ceiling; **mass conserved** across water + residue for randomised inputs |

**Constants, and where they come from:** onset 673 K (400 °C), complete 973 K (700 °C),
sinter 1073 K (800 °C), and 0.13 water mass fraction of serpentine — the stoichiometric
value for `Mg3Si2O5(OH)4`, not a tuned number.

**What would make this lazy:** a single `yield = temperature / max` ramp. It would have no
floor, no ceiling and no window, and the dial would become "bigger is better" — which is
precisely the non-decision rule 8 forbids.

## W2 · Insolation — what the mirror actually reaches

| | |
|---|---|
| **Does what** | Peak temperature from sunlight fraction and mirror focus |
| **Player does** | Places the retort where it can see the sky; drags the focus |
| **Player sees** | Temperature climbing as they focus, and falling to nothing at night |
| **Learns it how** | Bury it and it never heats; the panel says why |
| **Fails how** | No sky → dead. Night → cooling. Both named, not silent |
| **Proven how** | Unit tests on the curve; a scenario placing a retort under rock and asserting the panel says so |

**Deliberately simple, and named as such:** one insolation number, no seasonal or latitude
variation, no thermal mass. The retort reaches its steady temperature quickly. Real thermal
transients belong to v0.4 and will replace this; the interface is chosen so they can.

## W3 · The retort block

| | |
|---|---|
| **Does what** | Bakes a batch of feed, releases `WATER_VAPOR` into the room it touches, leaves residue |
| **Player does** | Sets it into the habitat roof, feeds it tailings, sets the focus, walks away |
| **Player sees** | Steam raising the room's humidity on the analyzer; the dehumidifier filling with it |
| **Learns it how** | The loop closes visibly: rock → steam → bottles, with instruments at every step |
| **Fails how** | On the surface with no room, the steam is **lost to vacuum** — and the panel says "venting to space", not nothing |
| **Proven how** | A scenario that bakes in a sealed room and watches the room's water vapour rise, then the same retort with no room and no rise |

**Feed:** tailings, and raw regolith at a worse rate. This gives tailings — currently
near-waste — a real second life, which is the correct shape: in mineral processing the
tailings stream is where the *volume* is.

## W4 · Instruments

Rule 7 says the instrument ships with the hazard, rule 9 says the block is readable:

- **Panel:** a temperature bar with the **window marked on it**, so the target is a place
  you can see rather than a number to memorise. Predicted yield beside it.
- **`WorkState`** gains what this machine can be stopped by. The M7 work already built the
  grammar; this is the first machine to reuse it, which is the test of whether it was a
  general mechanism or a one-off.
- **In-world:** the existing field-indicator gauge, showing temperature against the window.

## W5 · Reachability

Craftable from tier-1 output only — hull plate and worked metal, no imports. Residue keeps
its existing use as shielding, so no output is a dead end. `CraftingTree` covers it.

---

## 3. Test plan (rule 12 — before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | focus at zero; below onset; mid-window; at the upper bound; past the sinter ceiling; empty feed; feed with no serpentine in it at all (pure metal grains); night; no sky |
| **Player behaviours** | sets the focus to maximum immediately, because bigger is usually better; buries it; puts it on the surface with nothing sealed behind it; feeds it raw regolith instead of tailings; re-bakes already-baked residue |
| **World events** | night falling mid-batch; the room being breached mid-batch; a block placed over the mirror; chunk reload mid-batch |
| **Expected** | water only inside the window, residue ruined only above the ceiling, steam only where there is a room to receive it, and every stall named |

**The row that matters most:** *maximum focus must be a mistake.* If cranking the dial to
the top is simply the best play, the mechanic is a slider with a right answer of "right",
and none of the chemistry is doing any work. The test asserts that a run at full focus
yields ruined residue.

**The second row that matters:** *re-baking already-dry residue must yield nothing.* Water
comes out of the rock once. A retort that kept producing from the same material would be a
free water fountain and would quietly delete the whole reason to mine.

**Mutations planned:** remove the onset floor → the cold-run test goes red; remove the
sinter ceiling → the full-focus test goes red; let the residue keep its serpentine → the
re-bake test goes red; release steam without checking for a room → the surface test goes
red.

---

## 4. Deliberate simplifications, named

- **No thermal mass or warm-up transient.** The retort reaches its steady temperature in
  one batch step. v0.4 owns real heat flow and will replace this.
- **One water number, no partial hydration states.** Real phyllosilicates lose water in
  distinguishable steps; carrying that would add a second dial that teaches nothing the
  first does not.
- **The mirror is not a separate block.** It should be, eventually — a real concentrator is
  a field of heliostats and placing them is the interesting part. One block first, so the
  chemistry lands before the construction toy does.

---

## 5. Built

`Dehydroxylation` and `SolarConcentrator` (`sim/ore`), `RetortAdvice`, `SolarRetortBlock`
and its block entity, `WorkState.UNLIT / TOO_COLD / BACKPRESSURE`, the marked-window
control, the in-world gauge, and `scenario_baking_rock_gives_water`.

**The loop now closes with nothing new downstream:** rock → steam into the room → the room's
humidity rises where the analyzer already shows it → `DehumidifierBlockEntity` condenses it
into bottles. Every instrument in that chain already existed; only the source was missing.

### What changed during the build, and why

- **The ceiling had no cost.** As first written, sintering happened at a temperature where
  conversion was already complete — so ruining the charge cost *nothing*, and "wind it to
  maximum" was still the best play with a cosmetic penalty attached. Fixed by modelling
  what over-firing a phyllosilicate really does: the grains fuse, the escape paths close,
  and the remaining hydroxyl is **sealed into the glass**. Full focus now yields ~60 % of
  the window's water *and* a ruined charge. The test that would not pass until then is
  `fullFocusRuinsTheChargeRatherThanBeingTheBestPlay`.
- **Leftover hydration was expressed against the wrong mass.** The residue is lighter than
  the charge by exactly the water that left, so keeping the same *fraction* silently
  destroyed water on every re-bake. Caught only by "two half bakes must equal one full
  bake". Fixed by carrying `residueHydration` on the `Bake` record, where a caller cannot
  compute it wrongly.
- **Any room counted as somewhere to vent.** A retort standing free on the surface also
  touches a "room" — the exterior — so it ran happily and sent every gram to space with
  nothing said. Now the receiving room must be **sealed and not open to space**, which is
  what turns a silent loss into a stall the panel names.
- **`canSeeSky` is a tick stale.** Laying a plate straight onto the mirror left the retort
  reporting full sun, which is exactly the mistake a player makes and exactly the moment
  the machine has to notice. The cover is now scanned directly, with `canSeeSky` kept as
  the backstop for deep burial.

### Mutations run

| Mutation | Caught by |
|---|---|
| remove the onset floor | `aRetortBelowTheOnsetProducesNothingHoweverLongItRuns` |
| remove the sinter ceiling | `fullFocusRuinsTheChargeRatherThanBeingTheBestPlay` |
| residue keeps all its water | `anUnderbakedChargeKeepsWhatItDidNotGiveUp`, `residueBakedProperlyHasNoWaterLeftToGive` |
| over-firing no longer seals water in | the scenario's full-focus half |
| accept any room, sealed or not | the scenario's back-pressure half |
| a roof no longer blocks the mirror | the scenario's unlit half |

### Deliberate simplifications, added to §4

- **No clinker item.** Over-firing costs water and nothing else material; the residue is
  still `baked_silicate`. A separate ruined-product item is more surface for a cost the
  yield already carries.
- **Sky is binary per column.** Partial shading, angle of incidence and self-shadowing are
  all ignored. v0.4's view factors own that and will replace this.

### Fixed in passing

The **dehumidifier**, which is the last link of this chain, had no readout but a chat
line — so the payoff of everything upstream was invisible until you walked over and
right-clicked it, and "nothing for you yet" looked exactly like "broken". It now carries a
gauge: grey with a percentage while filling, green with a count once a bottle is ready.

### Owed to `runClient`

The marked window on the focus dial, the in-world gauge, and that the humidity actually
climbs on the analyzer while a retort runs above your head.
