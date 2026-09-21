# Leaf plan — precipitation: the first astra material, named and real

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **built, 2026-08-30.** Roadmap leaf 4 of [astra-field-live.md](astra-field-live.md) §5.
Depended on leaf 2 ([astra-extraction-loop.md](astra-extraction-loop.md), built) for the real
collector this leaf attaches to. Elaborates [astra-systems.md](astra-systems.md) §6.2 and
[astra-core.md](astra-core.md) §6's resolved materials structure (kind 1 of three: precipitated
matter) into one real, named, reachable item — because "the roster has a structure" is not the same
claim as "the roster has a member," and rule 6's guard only ever proves the second one.

**What is actually built, and one real gap this leaf's own plan had not fully closed:** the
mechanic needed §1.2's leak to be *real*, not assumed — leaf 2 had only given the collector's
buffer a placeholder with no leak modelled, so this leaf also built
`sim/astra/AstraVessel.afterLeak` (exponential decay toward zero, a genuinely different shape from
the ground's own diffusion-toward-baseline, mutation-tested) and
`sim/astra/AstraPrecipitation` (the threshold/yield/remainder arithmetic, property-tested for
conservation — the first test written for it was accidentally tautological, caught and replaced
with a real one before it could hide anything). The held charge is now `sim/astra/AstraCharge`
(pure data; its codec lives in `ModDataComponents` after `sim/`'s own Minecraft-free architecture
guard caught the first draft importing `com.mojang.serialization` there). `asterium_grains` is a
real item — craftable... no, precipitated: a `CraftingTree.Transformation` from the collector
itself, reachable, tiered, fully localised, with a generated icon sharing the same astra-blue
reference hue the ambient glow and the two instruments already use.

**The verb, real and reachable:** plain right-click sweeps (unchanged from leaf 2); **sneak +
right-click** attempts precipitation, giving whole `asterium_grains` for whatever whole units are
held above threshold and leaving the fractional remainder to keep leaking. Proven through the real
door: `scenario_astra_collector_precipitates_a_sufficient_charge` drives `AstraCollectorItem#use`
with the player sneaking and asserts the items given, the remainder left behind, and the refusal
path below threshold all match `AstraPrecipitation`'s own pure predictions — mutation-tested
(leaving the held charge untouched after precipitating was planted, confirmed to fail with an exact
diagnostic, then reverted). Full suite green: unit tests and 594 GameTests, only the two
pre-existing, unrelated KilaGraph locale failures untouched.

**Simplified, still exactly as named in §4 below:** no alloys yet — `asterium_grains` is honestly
`USE_PENDING` in `NoDeadEndsTest`, pointing at "The magic tier's brief" (itself refreshed this
session to actually cite the current astra-core.md frame rather than the superseded one) rather
than a phase that does not exist.

---

## 0. Why this material, first, argued rather than assumed

**It solves the tier's own bootstrap problem.** Every later material kind needs asterium: alloys
are asterium alloyed with what the metal tier already makes (§6.3 there); metastable matter is
built *from* something (§6.4); the ritual grammar's anchors are asterium parts
([astra-content.md](astra-content.md) §7.1). The core itself is asterium and is unreachable
(shape B/C, [astra-core.md](astra-core.md) §2.4/§10). Without precipitation, the entire kind-1
branch of the roster has no root, and rule 6's `CraftingTree` walk from an empty world has nowhere
to start any of it. **The player has to make their own first asterium**, or nothing downstream is
reachable at all.

**It is the tier's best beat, independently, per two documents.** [astra-systems.md](astra-systems.md)
§6.2: "the moment a player realises they have built a millionth-scale model of the thing at the
centre of their world." [astra-content.md](astra-content.md) §10 step 7 flags it the same way. Two
documents converging on the same one-line pitch, unprompted, is itself evidence this is the right
next leaf rather than an arbitrary pick.

**It is real physics, not an invented gate (rule 47).** Sufficiently concentrated energy/field
condensing into matter is not a fantasy license — it is the same relationship `E = mc²` states in
the other direction, and the mod already treats the core's whole existence as "concentration taken
to its limit, over four billion years." The player's compression cascade
([astra-systems.md](astra-systems.md) §4.1) doing a diminished version of the same thing is the
honest miniature, not a metaphor.

---

## 1. The mechanic

### 1.1 What precipitates, and out of what

A **vessel** (§5, [astra-core.md](astra-core.md) — small, leaky, built in leaf 2) holding astra
above a concentration threshold, for long enough, precipitates a fraction of what it holds into
**solid asterium** — real matter, which does not leak, because it is no longer field. This is not
a new machine: it is a state the vessel itself can reach, the same way `Atmosphere` volumes can
reach "burnt" without a dedicated burnt-ground block.

### 1.2 The real tension this creates — a rule-41 number, stated as an experience

A vessel leaks (§5, resolved). Concentration takes time to build (the compression cascade,
[astra-systems.md](astra-systems.md) §4.1). So a vessel approaching precipitation threshold is a
**race**: hold it longer and the yield is bigger, but every minute held is also a minute of leak.
**The player's actual decision, stated the way rule 41 wants:** "precipitate now for a small
amount, guaranteed, or wait for a fatter one and risk losing the difference to the leak" — the same
family of choice §4.1's "wait, or move" already trains, applied to *time* instead of *place*. The
exact threshold and leak/precipitation rates are playtest numbers for leaf 2/4's actual
implementation, not fixed here; what is fixed is that precipitation must be **slower than instant**
and the leak must be **live during the wait**, or the tension does not exist.

### 1.3 The visible moment — already scoped by the phenomena document

[astra-phenomena.md](astra-phenomena.md) §9's table already names this exactly:
"**Precipitation** — emitter → collapse → item; the moment astra becomes matter; the tier's best
single beat." This leaf's own job is only to make that moment *real* (a real item actually leaves
the vessel) — the Photon timeline itself, and its `PhotonSignals` firing the item-spawn on the
frame the visual says it does rather than a second, drifting timer, is this leaf's own presentation
half, built with the same "gameplay step fires on the visual's own timeline signal" discipline
[astra-content.md](astra-content.md) §9 already specifies.

---

## 2. The item

**`asterium_grains`** — a fine, freshly-condensed raw form, matching this mod's own existing
naming convention for a concentration/separation product rather than a direct ore
(`iron_nickel_grains`, the magnetic separator's own output, is the exact sibling pattern: not mined,
made). Refining grains into a workable ingot, plate, rod or wire is the next item in the group
(§4) and is explicitly not this leaf's job — one material, reachable, first.

**What it deliberately is not, yet:** an alloy, a tool, a vessel component. It is the roster's root
node and nothing consumes it in this leaf — §7.2's reachability guard is satisfied by the raw
grains being *producible*, not by anything downstream existing to use them.

---

## 3. Reachability (rule 6), stated before it is built

`CraftingTree` needs a **new leaf**, not a new `Source` kind: precipitation is a
**`Transformation`** (its existing shape already covers "device converts input state into an
item" — the same kind an ordinary machine recipe already uses), with its input being *a vessel in
a specific, timed field state* rather than an inventory slot. This is worth naming now because it
is the first `Transformation` in the mod whose input is a **live simulation state** rather than a
static item stack, and `ReachabilityTest`'s walk has to treat "a vessel that has been held near a
rich site long enough" as a reachable precondition, not an item, or the guard will report
`asterium_grains` unreachable from an empty world even once the mechanic works correctly. This is
exactly the class of guard-versus-reality gap `astra-research.md` §5.2's own open question 6 named
for the Atlas ritual — the same fix applies here, smaller.

---

## 4. Named but not built here — the next tranche, so the roster keeps moving

Per [astra-core.md](astra-core.md) §6's own rule (populate per group, per leaf, never all at once),
naming these now is enough to keep the "pile of content" visibly growing without lumping it into
this leaf:

| Item | Kind | Made from | Real reason to exist |
|---|---|---|---|
| `asterium_ingot` | refined precipitate | `asterium_grains`, pressed/smelted through whatever the metal tier's existing grains→ingot step already is | the workable form every alloy and part below needs |
| `asterium_nickel_alloy` (name TBD) | astra-bearing alloy | `asterium_ingot` + `pure_nickel` (already the mu-metal/mirror material, [astra-incognita.md](astra-incognita.md) §7) | a vessel wall that leaks slower — the alloy's whole reason to exist is answering §1.2's own tension |
| a collector-core alloy (name TBD) | astra-bearing alloy | `asterium_ingot` + whatever the fixed extractor's own build material turns out to be (leaf 2) | a wider sweep radius — deferred until leaf 2 names the extractor's own material |

None of these three is designed to leaf-10 rigour here — they are named so the next session does
not have to rediscover that "vessel wall, slower leak" and "collector core, wider sweep" are the
obvious first two alloys once raw asterium exists, per
[astra-content.md](astra-content.md) §6's own roster shape.

---

## 5. Rule-10 plan

| | |
|---|---|
| **Does what** | Lets a vessel holding sufficiently concentrated astra, for long enough, precipitate a fraction of what it holds into a real, solid, non-leaking item — the tier's first material that cannot otherwise exist |
| **Player does what** | Fills a vessel from a collector (leaf 2), watches its concentration climb, and decides when to let it precipitate rather than keep charging it — a live judgement call, not a menu choice |
| **Player sees what** | [astra-phenomena.md](astra-phenomena.md) §9's own moment: an emitter building, a collapse, and grains landing in the vessel's own output — the beat, not a progress bar reaching 100% |
| **Learns it how** | The vessel's own readout (rule 9: a block holding state the player can act on exposes it) shows concentration climbing against the leak visibly falling behind it — the race in §1.2 is legible before the player ever loses one |
| **Fails how** | Precipitating too early yields little, honestly, not an error; a vessel left too long loses more to the leak than it gained waiting, and the readout shows exactly why, matching §5's own "the leak was visible the whole time" standard |
| **Proven how** | A scenario that charges a vessel, times a precipitation against the model's own predicted yield at that concentration and elapsed time, and asserts the item that actually leaves the vessel matches it — rule 13's shape, entered through the vessel's real interaction, not a direct call into the yield formula |

---

## 6. Test plan (rule 12), written before any test

**Variants.** Concentration at: below threshold, just at threshold, well above it. Elapsed hold
time: none, short, long. A vessel precipitating while also actively leaking. A vessel precipitating
while its chunk is unloaded (must resume correctly on reload, not lose or duplicate the pending
state). Two vessels at different concentrations precipitating at the same moment.

**Player behaviours.** Precipitates immediately at the first moment it is legal, for a small yield.
Waits far longer than useful and loses the difference to the leak. Breaks the vessel mid-charge
(must not duplicate or silently destroy the held astra — matches this mod's existing block-broken
discipline elsewhere). Fills a vessel from a burnt site (should never reach threshold at all, which
is itself a real, informative outcome, not a bug).

**World events.** Save/load mid-charge. Chunk unload/reload mid-charge — **does the pending
concentration survive, the same headline claim astra-core.md §13 already makes for field
depletion?** A flare's astra spike arriving mid-charge (should speed the climb toward threshold,
consistent with §4.3's "harvest window").

**Expected outcome.** The headline claims: the item's yield is a real function of concentration and
hold time, not a flat drop; the leak genuinely competes with the charge (a vessel that leaks faster
than it charges never precipitates, and says so); and a save/load or chunk reload never loses or
duplicates a vessel's pending state.

**Deliberately uncovered.** Whether the precipitation beat *feels* like the tier's best moment —
`runClient` and a `PLAYTEST.md` entry, matching every other purely-felt claim in this tier's test
plans.

**Then prove each test can fail (rule 12's second half).** Remove the leak's competition with the
charge (let charge always win) and confirm the race-tension scenario goes red. Make yield a flat
constant regardless of concentration and confirm the yield test catches it. Drop the pending-state
field from whatever persists the vessel and confirm the chunk-reload scenario catches it, the same
mutation astra-core.md §13 already names for the field's own depletion state.

---

## 7. Open questions

1. ~~**The exact threshold and yield curve** (§1.2).~~ **First-pass numbers landed, not yet
   playtested:** threshold 3.0 (`AstraPrecipitation.THRESHOLD`), 1:1 whole-unit yield, a 300-second
   leak time constant (`AstraVessel.LEAK_TIME_CONSTANT_S`). Named rule-41 numbers, tuned by
   playtest, not fixed forever — and reaching threshold from one site alone is bounded by that
   site's own baseline density, which is itself an open, likely intentional, balance question
   (does it genuinely require visiting more than one site, matching astra-core.md §4.1's "wait or
   move," or does it need retuning once played).
2. ~~**Whether precipitation needs a dedicated block at all.**~~ **Resolved as built: no block.**
   The existing collector item reached precipitation via a sneak-click, exactly the "any vessel"
   leaning already recorded here.
3. ~~**The `CraftingTree` `Transformation`-over-live-state shape** (§3).~~ **Resolved as built:**
   confirmed the existing shape already fits — `Transformation("astronima:asterium_grains",
   "astronima:astra_collector")` needed no new `Source` kind, unlike the harder Celestial Atlas
   ritual case; reachability walks through the collector like any other Transformation input.
4. **The two named-but-undesigned alloys** (§4) — still real future leaves, unblocked now that
   leaf 2's extractor material exists (`hull_plate`/`baked_silicate`/`pure_nickel`/`iron_rod`, the
   same optics palette the collector itself uses).
