# Sub-leaf plan — S3d: the gate, the guards, and what a claim actually gives

Status: **partial** - S3d-1 (grants and both guards) and S3d-2 (the `CraftingTree` gate) are
built, plus S3d-3a's item half. `CraftingTree.RESEARCH_GATES` gates
`astronima:wide_aperture_lens` on `same_elements` (corrected from this document's own first
draft, which specified `metal_assay` — a real circular dependency, found and fixed before
shipping, see §4.1). `sim/magic/ResearchReachability` is the joint item+research fixed-point
walk this needed, proven by `ResearchReachabilityTest`'s two new assertions plus a
self-contained proof of the circular-gate bug class, and given a real first consumer,
`/astronima research reachable`, per rule 13. The item is real: registered, recipe-gated,
tiered, in a creative tab, textured, documented (EN+RU, codex page and JEI note both).

**What S3d-3a does not yet do: the gate is not enforced by the game.** `ModRecipeProvider`
emits `wide_aperture_lens` as an ordinary vanilla recipe — nothing today refuses or voids the
craft for a player who has not held `same_elements`, and `NamedSkyObjects.reachableWithLensTier`
still has no caller anywhere in the game. §4.1's own text records exactly why this was not
folded into the same pass. S3d-3b remains undesigned, per §4.2.

Three builds inside it, each sized for its own
pass: **S3d-1** (grants and the two guards), **S3d-2** (the `CraftingTree` gate and JEI), **S3d-3**
(the first real unlocks — S3d-3a detailed here; S3d-3b named and deferred with its own pointer).
Sibling of [astra-atlas-s3-progression.md](astra-atlas-s3-progression.md) (the model, lands first)
and [astra-atlas-s3c-completion.md](astra-atlas-s3c-completion.md) (the verb that fires these
grants).

Parent: [astra-atlas.md](astra-atlas.md) §S3. Answers demand 2's first half — *"что открывает"* —
because until this sub-leaf exists, **there is no true answer to print**, which is
[astra-atlas.md](astra-atlas.md) §1.2's finding and [astra-atlas-s2-entry.md](astra-atlas-s2-entry.md)'s
hard dependency.

---

## 1. What exists today, read from the source

- `progression.Unlocks` is a set of earned string ids with an idempotent `add`; **its only writer
  is `UnlockTriggers.ORE_UNLOCKS`** — a per-tick possession check granting ore unlocks. The grant
  mechanism, the sync (the attachment is synced so the codex can render client-side), and the
  consumer all exist and work.
- The consumer is `CodexMarkup.Block.Locked(unlockId, inner)` — progressive disclosure already
  wired, already rendered, already tested. **A research grant and a codex locked block already
  speak the same currency.** This is the single most valuable fact in this sub-leaf: stage grants
  need no new presentation path at all.
- `CraftingTree` walks recipes from an empty inventory and has **no gate of any kind** — confirmed
  by grep this session. [astra-research.md](astra-research.md) §7.1 names the exact danger: the
  first gated recipe makes the rule-6 proof *false without breaking it* — the tree reports
  craftable what no player without the claim can ever make.
- The two guards §7.2 designed — `ResearchReachabilityTest`, `ResearchCoverageTest` — **do not
  exist**. They are this sub-leaf's most important deliverable, and per the parent's own words
  they land *before* the first gated recipe.

## 2. S3d-1 — grants, and the two guards

### 2.1 The grant path

Stage completion (S3c) calls, per grant id in the completed stage: `Unlocks.add(unlockId)`.
Grant ids live in one namespace with the ore unlocks so `Locked` blocks cannot tell the
difference between an earned unlock by route. **Codex `:::locked` content opens automatically**;
recipe widgets and page links render as the claim entry's unlock section (S2 §3.3) by walking the
stage's `grants` lists — generated, never authored.

The two guards, designed in the parent §7.2, built here, *before* S3d-2's gate:

- **`ResearchCoverageTest`** — walks `Claims.ALL` → stages → grants. Every claim has at least one
  grant across its stages (rule 32: a claim the player is right to ignore is worse than no
  claim); every grant id resolves to something real (a recipe id in `CraftingTree`, a known codex
  unlock id, or a claim id); **and no grant id appears in two claims** (rule 29's mirror: an
  unlock with two owners answers "what did *this* claim give me" with two truths).
- **`ResearchReachabilityTest`** — every claim is reachable from an empty world: its evidence
  objects are capturable by a reachable instrument, at a lens tier that is itself reachable
  through claims reachable before it — a joint walk over items *and* research, which is exactly
  the proof rule 6 becomes once gates exist.

| | |
|---|---|
| **Does what** | Makes a stage grant real things, and makes "a claim that gives nothing" and "a claim nothing can reach" build failures |
| **Player does what** | Completes a stage; the locked codex section it earned opens; the claim entry's unlock section stops saying "nothing yet" |
| **Player sees what** | `:::locked` prose becoming readable at the moment of completion — the existing locked-block presentation, consumed by research for the first time |
| **Learns it how** | The grant *is* the lesson's payoff: the page said what stage 2 would give; completing stage 2 gives it |
| **Fails how** | Coverage or reachability red at build time, naming the claim; a dangling grant id named at test time |
| **Proven how** | §6's mutations — each guard must be seen failing on its own specific mutation |

## 3. S3d-2 — the gate, and JEI pointing at it

`CraftingTree` recipe nodes gain an optional gate: a claim id. A gated recipe is reachable iff
its ingredients are reachable **and** its gate claim is reachable (the joint walk from §2.1).
Everything downstream of rule 6 — the crafting ladder, the JEI info generation, every existing
reachability test — keeps working unchanged, because the gate is *inside* the walk rather than
beside it. That is the whole design: **the proof stays one proof.**

JEI (the existing `compat/jei` plugin) shows a gated recipe with the claim that opens it and its
state for this player — the same "why can I not make this" answer the rule-6 ecosystem already
gives for unobtainable-by-ingredient recipes, extended rather than duplicated.

The trap §7.1 named, and the reason S3d-1 lands first: a gate added without the joint-walk guard
would silently break rule 6 while every existing reachability test stayed green. The guard's
mutation (§6) exists to make that exact betrayal visible.

| | |
|---|---|
| **Does what** | Extends rule 6's single reachability proof to cover research-gated recipes |
| **Player does what** | Finds a recipe in JEI they cannot craft; JEI names the claim; the claim entry names its current stage |
| **Player sees what** | The gated recipe's JEI page carrying the claim, and — on holding the claim — the recipe becoming craftable |
| **Learns it how** | The chain, walked in three clicks: recipe → claim → stage → what to do next |
| **Fails how** | A gated recipe uncraftable for a reason the tree did not predict is the joint walk going red — the guarantee stays about the right thing |
| **Proven how** | The mutation in §6: remove the gate check from the walk and the loop scenario must go red; if it stays green the test asserted "the claim was held", not "the gate did anything" (rule 13's trap, which the parent's §11 already named) |

## 4. S3d-3 — the first real unlocks

### 4.1 S3d-3a — the tier-2 lens, one honest pass

`astra-research.md` §2b's upgraded lens: the first object a base telescope can point at but never
resolve (Pleiades, Andromeda, M32 — `requiredLensTier = 2`, waiting since M2a). The build:

1. A lens item (`astronima:wide_aperture_lens`; a tiered family per the
   `FilterTokenItem`/`LogicPartItem` pattern is deferred until a real tier 3 exists — one honest
   item, not a guessed-at family for a case that is not built), gated on **`same_elements`**.

   **Correction, found while implementing rather than assumed from this document's own first
   draft:** the lens cannot be gated on `metal_assay`. `METAL_ASSAY`'s own two evidence objects
   — `ANDROMEDA_GALAXY` and `M32` — are *both* `requiredLensTier = 2` (checked directly against
   `NamedSkyObjects`). Once lens-tier is actually enforced (point 3, below), gating the lens
   behind the one claim that structurally cannot be completed without it is a real, permanent
   softlock: `metal_assay` becomes unreachable and stays unreachable from any state, which is
   exactly the silent rule-6 betrayal §3's own joint walk exists to catch. `SAME_ELEMENTS` needs
   only `ORION_NEBULA`/`HELIX_NEBULA`, both tier 1, so it is reachable with the base telescope
   alone — the correct gate, and the one `sim/magic/ResearchReachability` (§6's guard) now
   proves rather than assumes.
2. The telescope *accepts* it — the install verb and its saved shape are telescope-side changes
   under [astra-telescope.md](astra-telescope.md)'s contract, named here because S3d-3a is the
   reason they happen. **Not built in the pass that added the item and its gate** — a real,
   separate interaction change to the capture verb, deliberately deferred rather than rushed
   alongside a crafting-tree change.
3. **S3e-2's consumer ships with this, by name:** server-side `reachableWithLensTier` enforcement
   in the capture payload, and the reticle explanation client-side. An optical gate that fails
   silently is the bug report §2b was written to prevent. **Also not built yet**, for the same
   reason as point 2 — and because it depends on point 2 existing first (there is nothing to
   enforce lens tier *against* before a lens can be installed at all).

**Status, stated plainly rather than left to the phase table alone:** the `CraftingTree` gate
(§3) and the item + its recipe exist, and `sim/magic/ResearchReachability` proves the whole
claim graph — including the gated lens — is reachable from an empty world. **The gate is not yet
enforced by the game itself**: `ModRecipeProvider` emits `wide_aperture_lens` as an ordinary
vanilla recipe, so a crafting table lets anyone make one from the first tick of a new world.
Real enforcement (refusing or voiding the craft server-side without the claim) needs a mechanism
this codebase has never had before — nothing here today cancels a vanilla craft — and building
that safely is its own pass, not a rider on this one. Named here so the gap is a known fact, not
a discovered one.

| | |
|---|---|
| **Does what** | Makes lens tier a real, player-moveable boundary for the first time, and wakes the lens gate that has slept since M2a |
| **Player does what** | Holds `metal_assay`; crafts the lens; installs it; captures what was always visible and never resolvable |
| **Player sees what** | The reticle saying *"needs a tier-2 lens"* instead of a capture bar that never finishes |
| **Learns it how** | §2b's real lesson: aperture is light, not magnification — and the unlock page says so in prose (S2c-4's entry carries it) |
| **Fails how** | Installing without the claim is refused with the claim named; capturing past tier without the lens says so at the reticle, not in a log |
| **Proven how** | The lens-gate unit tests (`reachableWithLensTier` finally has a caller and a test); the install-refusal gametest; §6's mutation |

### 4.2 S3d-3b — the narrowband filter and its dazzle: **its own document when it is due**

`astra-research.md` §2c designs a real narrowband filter with a real cost (§2c.2's dazzle) — a
whole mechanic, not an item drop. It is **not planned in detail here**, and saying so is the
point: sizing it as part of this sub-leaf would be exactly the "large thing dressed as small"
move this plan tree exists to stop. What is fixed now: it becomes buildable only after S3d-3a
ships, its content design already lives in §2c (which is to be lifted, not re-derived — rule 46),
and it gets its own leaf document with its own rule-10/12 tables before any code. Until that
document exists, **no stage may grant a narrowband filter** — `ResearchCoverageTest`'s
resolves-to-something-real check makes a grant pointing at an unimplemented unlock a red build,
which is the guard doing precisely its job.

## 5. Ordering, carried from the umbrella and made specific

1. **S3d-1 before everything else in S3d** — the parent's own §7.2 words: the guards land before
   the first gate.
2. **S3d-2 second** — the gate is what makes the guards *matter*; the reverse order is the trap.
3. **S3d-3a third** — it is the first *customer* of both: a claim-granted item whose recipe is
   gated, whose reachability the joint walk must prove.
4. **S3d-3b last**, and only under its own document.

## 6. Test plan (rule 12), written before any test

**Variants.** A claim with zero grants across all stages (coverage red). A grant id that is not a
recipe, not a codex unlock, not a claim (dangling red). The same grant in two claims (ownership
red — and it must be a **different assertion** from the zero-grants one; if one mutation trips
both, the test is counting, not checking). A recipe gated on a claim whose evidence needs a
tier-3 lens in a world where only tier 2 is reachable (reachability red). A gated recipe whose
ingredients are themselves gated (the walk must recurse). A claim reachable only through itself
(a grant cycle — the walk must report the cycle, not loop). JEI info generated for a gated
recipe; for a recipe gated on an unknown claim id (data error, red).

**Player behaviours.** Holds the claim and crafts the gated recipe (the happy path through the
gate). Does not hold it, tries to craft, reads JEI's reason. Completes the final stage and finds
the `:::locked` codex section open without reloading the book (F3+T must not be required —
`CodexLoader` is a reload listener, so this needs the unlock-sync path checked, not assumed).

**World events.** Two players, one holds the claim, one does not — the second cannot craft what
the first can, on the same server, same tick. A save where the claim is held but the unlock id is
absent from `UNLOCKS` (grant and claim out of sync — the loader must reconcile by the stage
record, not by hope; this is rule 5's fixture shape).

**Mutations that must be seen to fail:**

- `ResearchCoverageTest`: delete every grant from one claim → red. Add a grant id
  `"does_not_exist"` to another → red, by a different assertion.
- `ResearchReachabilityTest`: gate a recipe on a claim whose object needs an unreachable lens →
  red.
- The gate: remove the gate check from the walk, keep the JEI marker → the loop scenario red. If
  the tree stays green with the check removed, rule 6 was never actually covering gates and this
  whole sub-leaf is decoration — which is why this mutation is listed first in the build's own
  checklist.
- S3d-3a: make `reachableWithLensTier` return `true` unconditionally → the capture-refusal
  gametest red; also the *reticle* explanation must then be a lie, which is why the reticle row
  is a source-scan assertion in the established pattern, not an assumed side effect.

**Deliberately uncovered:** whether holding a claim *feels* like an achievement once the unlock
exists. Gates, guards and grants are testable; meaning is not. `runClient`, and the player.

## 7. Refused, and why

- **A second unlock registry for research.** Two currencies for `Locked` blocks means two sync
  paths and a translation layer nobody will keep honest. One set, one sync, one consumer — the
  grant route differs, the currency does not.
- **Gating inside recipe output checks instead of the reachability walk.** It would make
  *crafting* fail while the tree still said *craftable* — the exact silent lie §7.1 forbids.
- **Shipping the gate before the guards.** §5; also the single easiest way to betray rule 6
  without any test noticing, which is precisely why the guards are this sub-leaf's headline.
- **Sizing the narrowband filter here.** §4.2.
- **Granting stat bonuses or passive buffs.** The parent's §7.3 already set the currency: things
  you can build and things you can now read. Nothing else.

## 8. What no gate here can prove

Whether unlocking the tier-2 lens feels like the sky *opening* — the moment §2b designed — is the
best `runClient` session this tier will get, and no guard can substitute for it. The guards here
prove the chain is honest; only a player can say whether the chain was worth walking.
