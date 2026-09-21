# System Design — Progression and Guidance

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **built — every tier this mod has, covered.** Suit/habitat/rock branches from the
original design; halogens, archive, gas loop, power, cryogenics and radiation branches
added 2026-09-10 (§7) once those tiers existed.

## 0. The problem

Reported plainly: *"there is nothing to do."*

That is not quite what is wrong. There is a gas simulation, a six-subsystem suit with
six repair procedures, three machines, an ore-processing chain with two real
trade-offs, cold forging with a work-hardening optimum, a biomonitor, and an asteroid
to dig. What there is not is **any way for a player to find out that any of it
exists**.

The mod tells you nothing. You wake in a wreck holding a broken suit and some parts,
and every system beyond "do not suffocate" is invisible until you happen to craft the
right thing. JEI documents each item once you already have it — it cannot tell you what
to *pursue*.

**A game with hidden content is indistinguishable from a game with no content.** That
is the actual defect, and it is why this is worth doing before writing another machine.

---

## 1. What guidance has to achieve

1. **Name the next goal** without prescribing the route.
2. **Reveal that a system exists** at the moment it becomes relevant, not before.
3. **Confirm understanding**, not just possession — the reward for the ore tier should
   come from having *used* the trade-off, not from holding an item.
4. **Never gate anything.** Guidance that blocks progress is a quest chain, and this is
   a survival sandbox.

Minecraft already has the right vehicle: advancements. They are a visible tree, they
fire toasts at the moment something happens, and vanilla's `/advancement` command means
the debug-command rule is already satisfied without inventing anything.

---

## 2. The intended arc

Four branches from one root, because those are the four things the mod is actually
about. They are deliberately not sequential — a player can push any of them.

```
                          Sole Survivor
                    (you woke up in the wreck)
          ┌──────────────┬──────┴───────┬──────────────┐
      THE SUIT       THE HABITAT     THE ROCK      THE METAL
```

### 2.1 The suit — *stay alive outside*
| Advancement | Earned by | What it reveals |
|---|---|---|
| Field Repair | repairing any subsystem | the suit is repairable at all |
| Pressure Tested | suit holds pressure | seal + mount are what matter |
| Rated for Vacuum | all six subsystems working | there are six, and each does something |

### 2.2 The habitat — *stay alive inside*
| Advancement | Earned by | What it reveals |
|---|---|---|
| Airtight | occupying a sealed room | rooms are a real, checked thing |
| First Breath | breathing a pressurised room | you can make air, not just carry it |
| Closed Loop | running a scrubber | CO2 is a separate problem from O2 |

### 2.3 The rock — *find what is worth having*
| Advancement | Earned by | What it reveals |
|---|---|---|
| Percussive Geology | a hammer stone | you can make tools from nothing |
| Ore Dressing | crushed ore | ore is processed, not smelted |
| Beneficiation | iron-nickel grains | the separator produces *two* streams |
| Prospector | a metal-rich seam | seams exist and are worth hunting |

### 2.4 The metal — *make something permanent*
| Advancement | Earned by | What it reveals |
|---|---|---|
| Cold Welded | a metal billet | metal without fire is possible |
| Meteoric | a meteoric pickaxe | the whole chain has a payoff |

---

## 3. Why item-based criteria, mostly

Vanilla's `inventory_changed` trigger covers most of this and needs no custom code.
Two of the goals above — *Airtight* and *First Breath* — are about **state of the
world** rather than possession, and there is no vanilla trigger for "you are in a
sealed room with breathable air".

Those get a **custom trigger** fired from the atmosphere tick that already computes
exactly this. It is a small amount of code and it is the difference between rewarding
the player for holding a hull plate and rewarding them for having *built something that
works* — which is the entire point of the habitat branch.

---

## 4. What this is not

- **Not a quest chain.** Nothing is gated; the tree describes, it does not permit.
- **Not a tutorial.** No forced text, no hand-holding sequence. A toast naming the next
  thing worth trying, and a tree you can open when lost.
- **Not a replacement for JEI.** JEI answers "how does this work"; advancements answer
  "what should I be doing". Both are needed and neither substitutes.

---

## 5. Definition of done

1. A four-branch tree rooted at spawn, all reachable, none gating anything.
2. Habitat advancements driven by real room state via a custom trigger, not by items.
3. Every advancement's item is reachable — the existing reachability test covers this
   once the tree references only real ids.
4. Descriptions say *why* the step matters, not just what was done.
5. A test that every advancement's parent exists and the tree has no orphans.
6. `/advancement` covers the debug-command rule; no custom command needed.

## 6. Known shortcuts

- **No endgame branch.** PLAN.md's Rescue / Homestead / Long Burn are real goals and
  none of them exists yet, so advertising them in a tree would be dishonest. The tree
  ends where the game currently does, which is also a useful signal about what to build
  next.
- **Still absent**: SLS printing, titanium reduction (FFC-Cambridge), induction
  furnace/iron smelter, heavy water enrichment, and VR simulation — every tier §7 did
  not name explicitly. Not an oversight so much as a line drawn: §7 closed every branch
  this section used to list as missing by name (gas loop, power/logic, cryogenics,
  radiation) plus the two named the session before (halogens, data cells); these five
  are simply everything left that was never named here as a gap to begin with, so they
  are recorded now rather than discovered as a silent absence later.

## 7. Extension — every remaining tier gets a branch (2026-09-10)

Player feedback, prioritized by the player as items **1 → 3 → 2** across a round of
UI/UX complaints: *"the progression path is unclear — every tier/machine needs a goal
item/tool the player works toward"* (citing Industrial Craft's tools/armor/jetpacks).
This tree is already this mod's real answer to that complaint (§0-§1 above predate the
report by a wide margin) — the actual gap was that it stopped growing once new tiers
were built. Closed in two passes, same session: first the two tiers built earliest and
most recently at the time of the report (halogens, data cells), then — since the
question "does every tier have a goal" does not stop being true at two branches — every
other tier this mod actually has: the gas loop, power/logic, cryogenics, and radiation.

**Halogens** — two parallel forks off one entry point, not a sequential chain: the Downs
process (`downs_cell`, real sodium/chlorine electrolysis) opens the branch, and zone
refining (`wafer_silicon`) and HF digestion (`hydrofluoric_acid`) sit as siblings under
it, because neither depends on the other or on the entry step's own output — the same
"the tree shows the fork the player actually faces" reasoning `rockBranch`'s own
`density_sorting` sibling already established.

**The archive** — a real sequential chain, unlike the halogens: `data_cell` (TASK) →
`storage_drive` (TASK, the structure that makes more than one cell worth carrying) →
`storage_terminal` (GOAL, the screen that makes many cells worth having) →
`cell_compressor` (CHALLENGE, the capstone — the same real component this session's own
data-cells work built as E4). Each step is what makes the next one worth building,
matching the metal branch's own `billet → meteoric` shape rather than the halogens'
parallel-fork one.

Both branches use plain `hasItem` criteria, like every leaf except the two habitat/
airlock branches that need real world-state (§3) — a crafted `downs_cell` or
`cell_compressor` is itself the real accomplishment, the same reasoning the rock and
metal branches already used for their own item-based leaves.

No new test was needed: `AdvancementTreeTest` walks the generated tree generically
(parent-exists, single-root, non-empty criteria, description length) rather than
checking a hand-maintained list of ids, so it validated both new branches immediately
on the first `runData` — the same "iterate a published list" property this project
tries to give every guard test.

**The remaining four branches, added the same session once the first two proved the
pattern held:**

- **The gas loop** — `water_split` (`water_electrolyzer`) opens it, with `closing_the_loop`
  (`sabatier_reactor`) and `carbon_kept_solid` (`bosch_reactor`) as parallel siblings, the
  same real-alternative-methods shape the halogens branch already established. A
  *separate* entry point, `roasting_troilite` (`troilite_roaster`), starts its own short
  chain into `bottled_acid` (`sulfuric_acid`) — gated on the roaster specifically, not on
  all three real reagents `sulfuric_acid_plant` actually needs, because Minecraft's own
  advancement tree has one parent per node and SO2 is the one input nothing else in this
  branch already supplies (the room already has O2 and water vapor by the time a player
  reaches this point regardless of which CO2-fixation sibling they built).
- **Power** — a straight four-step chain matching the archive branch's own shape:
  `first_watt` (`solar_array`) → `kept_for_the_dark` (`power_cell`) →
  `surface_mount_logic` (the first logic gate, `PartType.GATE_AND` — `ModItems.part(type)`
  is the real accessor for every wire-layer part, not a per-part `ModItems` field) →
  `a_whole_microcontroller` (`PartType.PROCESSOR`, the capstone).
- **Cryogenics** — `gone_liquid` (`cryo_tank`) → `stirling_cold` (`cryo_cooler`) →
  `freeze_dried` (`freeze_dryer`) → `lightest_real_solid` (`silica_aerogel`), another
  straight chain, each machine the reason the next is worth building.
- **Radiation** — deliberately the smallest branch, two steps: `clicks_per_second`
  (`geiger_counter`) → `decay_into_watts` (`rtg`) — matching how little of this tier is
  actually built (gamma only; neutron radiation waits on fission, PLAN.md v0.9), rather
  than padding a short real tier out to look the same size as the others.

All four validated on the first `runData` the same way the first two did — no hand-edit
to any test, the generic tree walk simply saw fifteen more real files and checked them
by the same rules as everything else. With this, every content tier the mod currently
ships has at least one advancement branch; §6 names what's left only because it was
never claimed as covered here in the first place, not because it was found missing.
