# Leaf plan — the ritual grammar's first pass, and the first real ritual

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **◐ the mechanic and a real, buildable multiblock both built and proven, 2026-08-30 —
the live burnt-radius VFX and richer boundary vocabulary (§1, §5) not yet.** Roadmap
leaf 5 of [astra-field-live.md](astra-field-live.md) §5. Depended on leaf 2
([astra-extraction-loop.md](astra-extraction-loop.md), built) and leaf 4
([astra-precipitation.md](astra-precipitation.md), built, for `asterium_grains` to cost). Elaborates
the grammar policy [astra-core.md](astra-core.md) §7 already resolved (focus/arms/anchors/boundary,
adopted from [astra-systems.md](astra-systems.md) §7.2 and [astra-content.md](astra-content.md) §7)
into one small, real vocabulary and one real ritual built from it — the same discipline
[astra-precipitation.md](astra-precipitation.md) applied to the materials side: a structure is not
a member, and rule 6's guard only ever proves the second.

**What is actually built:** `sim/astra/AstraRitual` — the live-draw-vs-refill outcome model §2
describes, as pure code: given a list of real tap points (one per arm — density and baseline, from
wherever the caller reads them), it runs a shared pool down against a per-second draw rate that
scales with arm count, letting each tap point refill independently via the same
`AstraField.refilled` the ground already uses, and reports completion (with the exact total drawn)
or a stall (with the exact elapsed time and exact partial total) — never a scripted outcome.
Mutation-tested: both named claims below (never draws more than the pool can give; more arms drain
faster) were planted, confirmed to fail, and reverted. Given its honest first consumer per rule 13:
`/astronima magic astra ritual <arm_count> <baseline_density>`, the same "hypothetical site" shape
`/astronima magic astra <baseline_density>` already uses, since no real arm-tip positions exist in
the world yet to read for real.

**A real finding, checked rather than assumed, worth recording before it is rediscovered:** because
both the draw rate *and* the tapped pool scale with arm count together, a figure built over
*uniformly* rich ground is roughly equally hard to sustain at any arm count — arm count alone does
not make a figure harder. The real difficulty differentiation §1's own table promises ("a bigger
footprint... a harder site to sustain") has to come from arms actually reaching into ground that is
*not* uniformly rich — a neighbour already burnt, a reach toward the rim — which only real
per-position wiring (the multiblock leaf below) can supply, because inventing that unevenness in
the pure model would be asserting a site richness no real position was ever asked to hold.

**Extended, 2026-08-30, toward the real block entity this mechanic will eventually run inside:**
`AstraRitual` was refactored so a single `step` advances exactly one real second and returns
immediately — the shape a block entity ticking once per real second needs, so a player watches the
draw happen rather than seeing an instant result. `run` (the debug command's own door) is now
`step` called in a loop, not a second implementation, so the two can never quietly disagree
(rule 46). `step` is idempotent once a ritual is no longer running — proven with a real mutation:
the first attempt at that proof used a stalled, empty pool and passed even with the guard removed,
because a second failed draw against an already-untouched pool reproduces itself either way; caught
before it shipped, replaced with a *completed* state (still rich, so a missing guard would draw
again and push time and total past the required duration) — the real, discriminating case. Also
added: `AstraFieldStorage.drawAt` — draw a specific amount rather than a fixed fraction (`sweep`'s
own verb), clamped to what is really there, mutation-tested and proven through a real GameTest
before any block calls it.

**The multiblock, built and proven, 2026-08-30:** `block/AstraAltarBlock` +
`block/entity/AstraAltarBlockEntity` — §1's vocabulary made real and placeable. `asterium_block`
(new: a compressed 9:1 anchor material) terminates each of 2–4 cardinal arms (`detectArms`, up to
`MAX_ARM_LENGTH` 6 blocks); a closed square boundary ring one block past the longest arm
(`hasClosedBoundary`) gates activation. `useWithoutItem` (the same door a right-click always uses)
calls `activate`, which detects the figure fresh every time (rule 25), consumes every anchor
immediately regardless of outcome (§2's own "the anchors are spent regardless"), and starts a real
per-second draw — not `AstraRitual.step`'s own in-memory pool, but the block entity's own
`serverTick` reading and persisting each tap's real density straight through
`AstraFieldStorage.densityAt`/`drawAt` at that tap's real world position, so a player who checks a
tap with a meter mid-ritual reads exactly what the ritual actually left, never a number invented on
the side. `AstraRitual.drawRatePerSecond`/`stepSeconds`/`drawShares` stay the one shared fact
(rule 46) driving both the pure model and this real loop. On completion, drops real
`asterium_grains` sized by a new `AstraPrecipitation.itemsYieldedFromRitual`.

**Two real findings, both caught by `astraAltarActivatesAndCompletesARealRitual` (a GameTest
through `useWithoutItem`, letting the block's own real `BlockEntityTicker` run the ritual to
completion over 1200 real ticks — not a direct `serverTick` call, which would only prove the method
works, not that the game ever calls it):**

1. **Every real figure's arms share one storage cell.** `AstraGrid.CELL_SIZE_BLOCKS` (32) was
   tuned for the collector's own single-point sweep; `MAX_ARM_LENGTH` (6) means a real altar's arms
   — and its whole boundary footprint — can never span more than one such cell. §1's own table
   ("more/longer arms reach a wider volume") is aspirational until a later leaf gives arms genuine
   spatial separation from the storage grid; today, more arms means *faster demand against the same
   shared pool*, not access to a bigger one. `AstraRitual`'s own unit tests never caught this
   because they hand it independent per-tap densities directly — a fiction the real world's shared
   cell does not honour. Retuned `DRAW_RATE_PER_ARM_PER_SECOND` down (0.008 → 0.003) so a real
   figure over rich (not literally core-exact) ground can actually complete instead of stalling
   under its own shared-pool demand — first-pass, not measured, same as before.
2. **A real ground draw can never reach §2's "large batch... at a scale a vessel could not
   attempt" on its own.** One shared cell's total extractable astra in sixty seconds is bounded by
   roughly one baseline's worth (order 1.0) — nowhere near `AstraPrecipitation`'s own
   vessel-oriented `THRESHOLD` (3.0), which assumes many separate sweeps accumulating over multiple
   trips. Reusing that same 1:1 conversion for a ritual's own draw would make the mechanic
   structurally incapable of ever producing a single grain, contradicting §2's own stated goal
   outright. Resolved with a new, separately-tested `AstraPrecipitation.itemsYieldedFromRitual`: the
   *same* conversion underneath (rule 46 — it still calls `itemsYielded`), scaled first by a named
   `RITUAL_CONCENTRATION_FACTOR` (20.0, first-pass) representing the structure's own sustained draw
   concentrating what a patient vessel never could — the honest place §2's claim actually gets paid
   off, not a second, quietly-diverging conversion.

Also fixed along the way, in the test rather than the mechanic: a real altar's chunk sits outside
any GameTest structure's own bounding box, so unlike a structure's own chunks it is not
force-loaded by the framework — without `ServerLevel#setChunkForced`, the real `BlockEntityTicker`
above simply never fires and a ritual sits at 0.0s elapsed forever, indistinguishable from a
mechanic that was never wired up at all.

**Deliberately not built yet, named rather than hidden:** the live burnt-radius VFX, richer
boundary vocabulary (§1's "future vocabulary, §5" — a boundary material that raises the draw-rate
cap), giving a figure's arms genuine access to more than one storage cell (the real fix the first
finding above names, not a workaround), and the `CraftingTree` "N of an item in a built shape"
reachability gap §3 names (sidestepped here by marking `asterium_block`/`astra_altar` as
`CraftingTree` terminals rather than solved). This leaf proves the mechanic is real and a player can
build and watch it; the vocabulary is still deliberately thin.

---

## 0. Why this ritual, first, argued rather than assumed

**It escalates a verb the tier already has, instead of inventing a new one.** `astra-core.md` §5.1
(resolved) already gives every ritual its mechanic: draw live from the surrounding field, burn
outward visibly, stall if the site cannot sustain the draw. `astra-precipitation.md` already gives
the tier its first "astra becomes matter" beat, small and patient, at vessel scale. **The first
ritual should be the same beat, at ritual scale, at risk** — a player who has patiently charged a
vessel for their first pinch of `asterium_grains` now gets to spend some of it building something
that attempts a large batch at once, live, in front of them, with a real chance of stalling out.
Nothing about the *payoff* is new; what is new is doing it as a built structure that draws directly,
rather than a held container that waits.

**It needs nothing leaf 4 didn't already provide.** The vocabulary below is built entirely from
`asterium_grains` (the one item that exists after leaf 4) and ordinary mineable stone/mineral
blocks — no astra-bearing alloy, no metastable matter, no second material leaf has to land first.
This is deliberate: a first ritual that needs an unbuilt alloy is a leaf that cannot be built when
it says it can.

**It proves §5.1's own claim against real code for the first time.** Everything astra-core.md §13
promises about rituals — a live draw, a visibly growing burnt radius, a real stall — has existed
only in prose and in the pure `AstraField` model until this leaf. This is where it becomes a
structure a player builds and watches.

---

## 1. The vocabulary — first pass, four parts, no more

Per [astra-core.md](astra-core.md) §7's resolution, a figure is a sentence in a vocabulary. This
leaf authors exactly enough of that vocabulary for one sentence — the full grammar (many foci,
many anchor materials, many boundary shapes) is future work, named, not designed, in §5 below.

| Part | What it is, here | What it controls |
|---|---|---|
| **Focus** | The altar block, at the figure's centre — draws directly on the field beneath and around it, per §5.1; it does not hold an item, because this ritual acts on the field itself, not on a placed material | Where the draw is centred |
| **Arms** | A small number of straight lines of blocks radiating out from the focus | **How many, and how long** — together, these set the draw's radius: more/longer arms reach a wider volume, which is more astra per run but a bigger burnt footprint and a harder site to sustain (§5.1's own stall mechanic, made literal) |
| **Anchors** | A block of `asterium_grains`, set — terminating each arm | **What it does it with.** This is the vocabulary's one real material cost per figure, and it is the reason a bigger figure is a real investment of leaf 4's own patient output, not a free scale-up |
| **Boundary** | A closed ring of blocks around the whole figure | **How hard it can push** — the boundary's own material sets the maximum draw rate the figure can sustain before it necessarily outstrips diffusion refill. A plain-stone boundary caps low (safe, small yield); a richer boundary material (future vocabulary, §5) raises the cap |

**The sentence this first pass can compose:** *focus, N arms of length L, asterium-grain anchors,
a stone boundary* — one degree of freedom that matters (arm count/length), because a first pass
with one real knob is enough to prove the mechanic, and a vocabulary with fifty knobs on day one is
indistinguishable from a hand-authored altar with extra steps.

---

## 2. The first ritual — the Precipitation Rite

**What it does.** Activating a completed figure opens a direct draw on the field beneath and around
the altar, exactly per [astra-core.md](astra-core.md) §5.1: no stockpile, the burnt radius growing
outward visibly while it runs. If the site can sustain the draw for the figure's required duration,
the ritual completes and precipitates a large batch of `asterium_grains` at the altar — the same
verb [astra-precipitation.md](astra-precipitation.md) §1.3 already built, at a scale a vessel could
not attempt. If the site cannot sustain it, the ritual **stalls**: visible, not silent, per §5.1's
own resolved language — the field going dead under a structure still trying to pull from it.

**What it costs to attempt.** The anchors' `asterium_grains` are consumed on activation regardless
of outcome — building the figure is the price of the attempt, matching this tier's existing
no-penalty-for-a-wrong-attempt philosophy applied to a different verb (`astra-research.md` §4.1):
the real cost already happened in gathering the grains, and a stalled ritual does not additionally
punish beyond the burnt ground and the spent anchors, which are punishment enough and are both
already visible.

---

## 3. Reachability (rule 6), stated before it is built

The figure's completeness check (every arm present, every anchor real `asterium_grains`, the
boundary closed) is a **structural** precondition, the same shape `astra-research.md` §7.2 already
solved for a claim's evidence — reachable if its parts are reachable. `CraftingTree`'s walk needs
no new `Source` kind here (unlike the Celestial Atlas ritual, which does — `astra-core.md` §7):
this ritual's ingredients (`asterium_grains`, plain mineral blocks) are all already-reachable items,
so the ritual itself is reachable the moment `asterium_grains` is. **What the guard has to add** is
the ability to express "N of this item, arranged in a specific multiblock shape" as a single
reachable node, rather than only "these items, combined" — a real, general gap
[astra-research.md](astra-research.md) never had to close because nothing before this used a
built structure as a recipe.

---

## 4. Rule-10 plan

| | |
|---|---|
| **Does what** | Builds one real ritual out of one small, real vocabulary — a figure that draws live on the field per astra-core.md §5.1, and either completes (a large batch of asterium) or stalls (visibly, honestly) depending on whether the site it was built on can sustain it |
| **Player does what** | Spends patiently-gathered `asterium_grains` on anchors, decides how many/long arms to build (a real bet on the site's own richness), activates the figure, and watches |
| **Player sees what** | The burnt radius growing outward from the altar in real time while the ritual runs — the same "ground reads dead" language astra-core.md §4 already established, now advancing live and centred on something the player built |
| **Learns it how** | The figure itself, once seen once, teaches the vocabulary — a bigger figure is visibly a bigger bet, before any number is shown |
| **Fails how** | A stalled ritual is legible as a stall, not a crash or a silent no-op: the field visibly dies under the still-drawing structure, matching §5.1's own resolved failure language exactly |
| **Proven how** | A scenario that builds a figure over a site whose richness is known, runs it to completion or stall against the real field model (not a scripted outcome), and asserts the result matches what `AstraField`'s own depletion/refill arithmetic predicts for that site and figure size |

---

## 5. Test plan (rule 12), written before any test

**Variants.** A figure with the minimum arm count/length, and a larger one. Built over a rich,
undisturbed site; over ground already half-burnt; over ground fully burnt (must refuse to complete
before it even starts drawing, a cheaper failure than a mid-run stall — rule 18: the failure path
must be the loudest, and refusing early is louder and kinder than stalling late). A figure missing
one arm, one anchor, or with an open boundary. Two figures drawing on overlapping ground at once.

**Player behaviours.** Builds the smallest figure that can complete, safely, and gets a small yield.
Builds an ambitiously large figure on a site that cannot sustain it and watches it stall. Rebuilds
a stalled figure's anchors and tries again immediately, on ground the first attempt already burnt
(should read poorer, honestly, per the field's own real depletion state). Breaks an arm block
mid-run (must stop the ritual honestly, not silently continue with a smaller effective figure it
never validates against).

**World events.** Chunk unload mid-ritual. Save/load mid-ritual — **does a running ritual's state
survive, the same headline claim astra-core.md §13 already makes for ordinary field depletion?** A
flare's astra spike arriving mid-run (a real, harvest-window boost, per §4.3, or a destabilising
surge — decide at implementation, name whichever is chosen). A second player breaking the altar
block while the first is watching it run.

**Expected outcome.** The headline claims: a figure's completion or stall is a real consequence of
the real field model at that position, not a scripted probability; the burnt radius drawn matches
the model's own depletion arithmetic at every sampled moment during the run, not just at the end;
and a ritual's running state survives a save/load and a chunk reload exactly as ordinary field
depletion already must.

**Deliberately uncovered.** Whether watching a ritual run *feels* tense rather than merely visible
— `runClient` and a `PLAYTEST.md` entry, per this tier's own standing practice for felt claims.

**Then prove each test can fail (rule 12's second half).** Make the ritual's draw rate ignore the
figure's own arm count/length (a fixed rate regardless of size) and confirm the size-matters
scenario goes red. Make a stall silently do nothing instead of visibly killing the field and
confirm the stall-legibility scenario catches it. Drop the ritual's running state from whatever
persists it and confirm the reload scenario catches it — the identical mutation
[astra-precipitation.md](astra-precipitation.md) §6 already names for a charging vessel, proven
again here because a ritual's own persistence is new code, not shared code, and rule 12 does not
let a proof done once elsewhere stand in for a proof owed here.

---

## 6. Open questions

1. **The exact draw-rate-vs-figure-size formula and the completion duration** — `astra-core.md`
   §5.1 itself already names this as left for "whichever ritual gets built first." This is that
   ritual; the actual numbers are a playtest question (rule 41), not fixed in this document.
2. **What a stall costs beyond the burnt ground and spent anchors** (§2) — also named as open by
   §5.1 and not resolved here; the honest floor stated there (the burnt ground and the spent
   anchors are enough) is assumed unless playtesting says otherwise.
3. **The rest of the vocabulary** — richer boundary materials, a second focus type (acting on a
   held material rather than the bare field, for the eventual infusion branch), more anchor
   materials once astra-bearing alloys exist. Named in
   [astra-content.md](astra-content.md) §7.3's own "roughly forty named figures," not designed
   here — this leaf deliberately authors the smallest vocabulary that composes into one real
   ritual, not the whole grammar at once.
4. **The `CraftingTree` "N of an item in a specific built shape" gap** (§3) — a real, general
   addition to the reachability guard, needed by every ritual after this one too, and worth
   building once, generally, rather than special-cased for this figure alone.
