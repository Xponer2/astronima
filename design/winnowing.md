# Plan — The Winnowing Table (density separation)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–19 — rather than recalling them.

Status: **built.** See §5.

---

## 0. Why, and why now

PLAN v0.33 Tier 1 lists it and calls it the interesting one:

> *"**Winnowing / density table**: separates heavy metal grains from light silicate — in
> microgravity this is done by controlled gas puffs, not falling, which is a lovely
> asteroid-specific twist."*

Two things make now the right moment.

**The magnet has a hole in it, on purpose.** `MagneticSeparation` is honest that no field
strength will pull nickel out of pentlandite, and the design says watching good nickel ore go
to the tailings is *the intended way to discover the chemical tier has to exist*. That is
right, but it leaves tier 1 with exactly one separation verb and one axis — magnetism — so a
player holding pentlandite has nothing to do with it at all. Density is a second axis that
tier-1 equipment can genuinely exploit, and pentlandite at 4.8 g/cm³ against olivine at 3.3
is a real, workable difference.

**`Mineral.densityGPerCm3` already exists and nothing consumes it.** It has been sitting in
the enum, correct and unread, since the minerals were written — the exact shape of the
rule-13 failure this project keeps catching. Density is what winnowing sorts on.

## 1. The real mechanism

Air classification, or elutriation: blow a controlled gas stream up through a bed of crushed
ore. Drag carries the light particles over the lip; the dense ones are not lifted and stay.
It is one of the oldest separation methods there is (winnowing grain is the same physics) and
it is still industrial practice.

**Two consequences that are the whole design:**

1. **It needs gas.** Drag is proportional to gas density, so in vacuum there is nothing to
   carry anything and the machine simply cannot classify. On an asteroid that is not a
   contrivance — it is the constraint. A habitat at pressure can winnow; the surface cannot.
2. **Size confounds density, and that is the classic trap.** A particle's drag depends on its
   size *and* its density, so a large light grain settles exactly like a small heavy one —
   the "equal-settling" problem every mineral-processing text opens with. Classification only
   works on a **narrowly sized** feed. Coarse, ragged ore cannot be separated by density at
   all, however good the machine is.

## 2. Why it is not the magnet with different constants (rule 8)

| | Magnet | Winnowing table |
|---|---|---|
| **Sorts on** | magnetism | density |
| **Costs** | nothing but motion | a pressurised room |
| **Player's control** | a field dial on the machine | **none on the machine** — the crusher's dial |
| **Fails because** | the mineral is not magnetic | the feed is not sized |
| **Recovers** | kamacite, magnetite | pentlandite, troilite — what the magnet leaves |
| **Yields, today** | native metal | native metal, *and a banked sulfide concentrate that is not metal yet* (§5.1) |

**The table has no setting of its own, deliberately.** Its performance is set by how finely
the feed was ground, which is a dial that already exists on a machine the player already
owns. That is what stops this being a third slider: it gives the crusher's dial a *second,
different* consequence, so a setting chosen for the magnet may be wrong here, and the player
has a genuine reason to run two grinds.

## 3. Decomposition

```
N1  The separation      MC-free: what a gas stream does to a sized bed
N2  The block           feed, heavies, lights; stalls when the room has no air
N3  Legibility          the stall, the split, and why the grind matters
N4  Craft & teach       recipe, reachability, JEI
N5  Verification
```

### N1 · The separation

| | |
|---|---|
| **Does what** | Splits a feed by density, with the split sharpened by how narrowly sized the feed is and by how dense the gas is |
| **Player does** | Nothing directly |
| **Player sees** | Through N3 |
| **Fails how** | A coarse feed comes out barely separated; a thin atmosphere separates nothing |
| **Proven how** | Unit tests: a fine feed in good air concentrates the heavies; the same feed coarse does not; the same feed in near-vacuum does not; mass is conserved |

### N2 · The block

| | |
|---|---|
| **Does what** | Three slots — feed, heavies, lights — and a stall when the room cannot supply drag |
| **Player does** | Crushes fine, puts the powder in, cranks it in a pressurised room |
| **Player sees** | The lamp: `Needs air to winnow` in vacuum, otherwise the batch advancing |
| **Learns it how** | It stalls the moment it is carried outside, which is a lesson delivered exactly once |
| **Fails how** | Run it on the surface and it does nothing, and says which nothing |
| **Proven how** | Gametest: same feed, sealed room versus vacuum; and the crank/stall states through the same channel the panel draws |

### N3 · Legibility

The stall is a `WorkState` — `UNPRESSURISED` — so it arrives on the block's lamp, the
crosshair readout and the machine panel at once, through the machinery already built. The
*quality* of the split is the two output stacks: heavies and lights are different items and
the player can see the pile sizes.

## 4. Test plan (rule 12 — written first)

| Enumerate | Rows |
|---|---|
| **Variants** | feed fine / coarse / unground; room at habitat pressure / thin / vacuum; empty feed; product slots full |
| **Player behaviours** | feeds it straight from the crusher at the magnet's setting; grinds finer and runs it again; carries it outside; runs it on ore that has no heavy minerals in it at all |
| **World events** | the room is evacuated mid-batch (the airlock next door cycles) |
| **Expected** | fine feed in air separates; coarse feed does not; vacuum stalls and says so; nothing is created or destroyed in any of them |

**The row that matters most:** *a fine feed in a pressurised room must concentrate the dense
minerals* — if it does not, the machine has no reason to exist.

**The second:** *the same feed, coarse, must not* — that is the lesson, and without it the
crusher's dial is decoration here.

**Mutations planned:** ignore the sizing term → the coarse test goes red; ignore gas density
→ the vacuum test goes red; drop the stall → the vacuum gametest goes red.

## 5. Built

`sim/ore/Elutriation` holds the separation, MC-free and unit-tested;
`WinnowingTableBlockEntity` is a three-slot `ProcessingBlockEntity` that reads the pressure of
the room it touches and stalls as `WorkState.UNPRESSURISED` when there is not enough gas to
carry anything.

### 5.1 The bug the first version shipped with, and what it cost the design

The table converted its **whole heavy stream** into metal grains. Density concentrates the
sulfides beautifully — that is the entire point of the machine — but concentrating
pentlandite is not reducing it: the nickel is bonded to sulfur and stays that way until the
chemical tier exists. So every gram of sulfide and oxide it caught came out as usable metal,
and the machine quietly skipped two tiers of chemistry.

`MagneticSeparation` says this out loud and has always obeyed it — *"only native metal leaves
this tier as usable metal; magnetite reports to the concentrate too, but its iron is bonded
to oxygen and stays that way"*. The table simply did not. Measured by the test that now
guards it: **31 grains against the magnet's 2**, from the same rock.

**Fixed:** grains come from the native metal in the heavy stream and nothing else. Everything
that is not native metal — in either stream — is spoil, because today nothing can process it.
No new item was invented for the sulfide concentrate, deliberately: an item produced by the
ton with nothing to do with it is exactly what `NoDeadEndsTest` exists to catch, and it would
be a description promising a tier that does not exist yet.

**And the honest consequence, which the first write-up of this document overstated.** With no
chemical tier, the table does **not** out-produce the magnet on metal and is not supposed to.
Its tier-1 payoff is a clean split and a grind that can go as fine as you like without the
entrainment that ruins a magnetic concentrate; its real payoff — the nickel — is owed to
tier 2/3 and is stated as owed rather than quietly paid early. §0's claim that "a player
holding pentlandite has nothing to do with it" is still true; what changed is that they can
now *concentrate* it while they wait.

**One thing the build changed.** The first cut had the split depend on absolute pressure, so a
habitat at 101 kPa separated slightly better than one at 80 — a difference no player could
ever act on, dressed up as a decision. It now reads as a **threshold**: below roughly a fifth
of an atmosphere there is not enough gas to classify at all, and above it the atmosphere is no
longer the limiting factor. That is both closer to the truth (drag stops mattering once it
dominates the particle's inertia) and honest about which of the two inputs the player is
actually meant to be thinking about — the grind.
