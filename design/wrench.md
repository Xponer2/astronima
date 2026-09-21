# Plan — The Wrench

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–12 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **built and verified.** `item/WrenchItem` rotates FACING / HORIZONTAL_FACING / AXIS;
`GasValveBlock` yields to it so a wrenched valve turns instead of stepping its setting. Two
gametests (`scenario_wrench_turns_a_pump`, `scenario_wrench_turns_axis_not_setting`), both
mutation-checked red. Craftable at the iron tier (`R R / I / R`), in the creative tab, JEI
page written; reachability / no-dead-ends / creative-tab / texture-quality gates all green.
The 16×16 icon reads as a spanner and passes the shading+outline checks; a `runClient` look
is the only thing left, and it is cosmetic.

**Gotcha found:** a gametest needs *both* the `TEST_FUNCTION` registration in code *and* a
hand-authored `data/astronima/test_instance/<name>.json` — without the JSON the function
registers but never runs, and every gate stays green while the test silently does nothing.
The two wrench tests were invisibly absent until that file was added.

---

## 0. Why

> *"ставить блоки под правильным поворотом очень неудобно, вот был-бы ключ какой, как в
> mekanism… который удобно поворачивает было-бы славно"*

Placing a pump or a port facing the right way means aiming at exactly the correct face as
you place it, and getting it wrong means breaking it and trying again. A directional block
is easy to build wrong and tedious to fix. Every tech mod solves this with a wrench, and it
is the right solution: a held tool that rotates the block you click, in place, no break-and-
replace.

This also **already exists as a stub in the plan**: [plumbing-rebuild.md](plumbing-rebuild.md)
D3 called for a wrench as a *diagnostic* tool (show flow and fault labels while held). That
is a second mode for the same object; this slice builds the rotation mode the player asked
for, and D3's diagnostic mode is noted as a later mode on the same tool rather than a second
item. **D3 is built too now — see §4.**

---

## 4. D3 · The survey (built)

Every fitting in the mod carries a gauge. The **line between them** never did, and the line
is what people get wrong: a pipe joined to one room, a pipe with a shut valve in the middle
of it, a pipe that is simply fine. All three look identical from outside — a pipe, doing
nothing — and all three were reported from play in that shape.

**The click was already there and was doing nothing.** A pipe and a tank have no orientation,
so a wrench click on one passed straight through. That dead click is now the survey: *tell me
about this line.*

| | |
|---|---|
| **Does what** | Walks the run the clicked fitting belongs to and names the one thing worth fixing |
| **Player does** | Holds the wrench they already have and clicks the pipe they are staring at |
| **Player sees** | An action-bar line — *"Line: shut valve on this line - open it"* — and a bulb click, low for a fault and high for a healthy run |
| **Learns it how** | It is the tool already in their hand at the moment they are asking the question |
| **Fails how** | On anything that is not plumbing it passes the click through exactly as before, so it never gets in the way |
| **Proven how** | `RunDiagnosisTest` for the ordering; `scenario_the_wrench_surveys_the_line` drives the real item through the real click across three builds |

**Why the action bar and not a gauge**, when rule 9 prefers instruments: a run is not a
block. There is nowhere to hang a lamp, and the fittings on it already have their own. This
is a one-off answer to a deliberate question, which is what PLAN §0.5.0 reserves the action
bar for.

**The ordering is the whole design**, and it is what `sim/pipe/RunDiagnosis` exists to make
provable without a world. A run can have three things wrong at once; naming the least
important one sends the player to the wrong block, which is worse than silence because they
will act on it. Shut valve first (nothing past it is even reachable), then a line that
reaches nothing, then throttling — which is not a fault at all, but is worth stating in
*flow* rather than bore, since a half-open valve passes a sixteenth.

**One thing the build changed.** `PipeNetworks` stops its walk dead at a shut valve, so from
either side the run genuinely resolves as "joins one volume" — technically true and useless,
because the player can see there is more pipe past it. The survey therefore looks one block
past the end of the walk for a shut valve and reports that instead. Found by the scenario:
asked from the port, it said `GOES_NOWHERE` about a line whose only problem was a closed
valve two blocks away.

**The "colour-coded contents" half is built too, in words rather than colour.** The survey's
own `Verdict.FLOWING`/`IDLE`/`THROTTLED` labels now name the dominant gas pooled across every
volume the run joins — `RunDiagnosis.dominantGas(List<RoomState>)`, Minecraft-free, fed by
`PipeSurvey` reading the same `PipeNetworks.Resolved` the diagnosis itself already walks. A run
carrying oxygen now says so; nothing new was invented, the survey just stopped stopping short of
a fact it already had in hand. First cut lived on `PipeSurvey` itself and failed at test
*runtime* rather than compile time — a class that also touches real Minecraft blocks forces the
JVM to resolve every method signature in it, including ones a plain unit test never calls, so
loading it at all threw `NoClassDefFoundError` on a classpath with no Minecraft on it. Moved the
pooling itself onto `RunDiagnosis`, already Minecraft-free, and it loaded cleanly. Mutation
proven: `moles > bestMoles` weakened to `moles >= 0` (always true, so the last gas enumerated
always "wins") failed all four `DominantGasTest`s exactly as expected; reverted.

**Still not built, and named rather than dropped:** the *"flow arrows on every pipe while
held"* half of D3 — specifically the passive, no-click, world-space rendering part. Investigated
directly: a real per-pipe *direction* (not just contents) would need either a continuous
client-server sync channel for network topology and live room pressure (there is no precedent
for this in the mod — every other passive HUD reads state the client already has, and pipe
network topology is resolved server-side, on demand, exactly because caching it is expensive to
keep correct per design/plumbing.md §2.7) or a genuinely new world-space rendering pipeline (no
`RenderLevelStageEvent`/`RenderHighlightEvent` hook exists anywhere in the mod yet). Both are
real, bounded pieces of work, just not small ones, and not one to start speculatively without
the sync architecture question actually being decided. The survey answers the *contents*
question completely now; *direction*, and doing either without a click, remain the honest gap.

---

## 1. The one plan (rule 10)

| | |
|---|---|
| **Does what** | Rotates the block you use it on, in place. A `FACING` block steps through all six directions; an `AXIS` block cycles X→Y→Z; a horizontal block cycles the four compass ways. Sneak reverses the cycle |
| **Player does** | Holds the wrench, right-clicks a pump / port / valve until it points the way they want. Sneak-right-clicks to go back a step |
| **Player sees** | The block turns immediately — the pump's discharge stub, the port's open bore, the valve's body all swing to the new orientation — with a ratchet click. The thing that changed is the block itself, which is the whole point (rule 9): no menu, no readout, the world *is* the readout |
| **Learns it how** | It is a wrench. Anyone who has played a tech mod reaches for it; the JEI entry states it in one line, and the first right-click teaches the rest |
| **Fails how** | On a block with nothing to rotate (a tank, a wall) it does nothing and says nothing — it passes the click through, so it never gets in the way of a block's normal use. With the wrench *not* in hand, a valve still steps its setting on right-click as before; the wrench is what distinguishes "rotate" from "operate" |
| **Proven how** | Gametest: place a pump facing north, use the wrench, assert the facing advanced; use it on the valve, assert the axis cycled and the setting did **not** change; use it on a plain block, assert nothing changed. Reachability + tab + no-dead-ends tests keep it craftable, findable and non-clutter |

**On the debug-command rule:** the wrench has no hidden state of its own. The only thing it
changes — a block's orientation — is on the blockstate and visible in the world, already the
most direct readout there is. A `/astronima` command to print a block's facing would restate
what the player can see by looking, so none is added; the block is the instrument.

---

## 2. Decomposition

```
W1  Rotation logic     which property, which way — the mechanic
W2  The item           WrenchItem.useOn, sound, atmosphere invalidation
W3  Craftable          CraftingTree source + description, recipe datagen, reachability
W4  Findable & named   creative tab, lang, flat model + texture
W5  Proven             the gametest above, plus the wiring tests staying green
```

### W1 · Rotation logic

Generic on the property, not the block, so it covers every directional block at once —
the mod's pump/port (`FACING`) and valve (`AXIS`), and vanilla directional blocks for free:

- `FACING` (6-way): step by 3D data value, `(v+1) % 6`, so repeated clicks reach all six.
- `HORIZONTAL_FACING` (4-way): rotate clockwise.
- `AXIS`: X→Y→Z→X.
- none of these: pass the interaction through unchanged.

Sneak reverses the step. No support-validation: the blocks this targets accept any
orientation, and a wrench that refused an orientation the placer would have accepted would
be a surprise.

### W2 · The item

`useOn` on the server: read the state, rotate per W1, `setBlock(UPDATE_ALL)`, invalidate the
atmosphere at that position (a rotated port opens into a different room; cheap for a manual
action), and play `ITEM_FRAME_ROTATE_ITEM` — the literal rotate click. Returns `SUCCESS` so
the block's own right-click (e.g. the valve stepping its setting) does not also fire: wrench
in hand means rotate, not operate.

### W3 · Craftable

A cheap shaped recipe at the iron tier — the same tier as the plumbing it orients, so it is
available exactly when the directional blocks are. `CraftingTree` gets the `Shaped` source
(which feeds both the recipe datagen and `BootstrapReachabilityTest`) and a one-line usage
description (which becomes the JEI page). It is terminal — a tool, consumed by nothing — so
it goes on `NoDeadEndsTest`'s terminal list with that reason.

### W4 · Findable & named

`ModCreativeTabs` (a test fails if any item is missing from a tab), `ModLanguageProvider`
for the name, `ModModelProvider.generateFlatItem` + a 16×16 sprite.

---

## 3. Test plan (rule 12 — before the test)

| Enumerate | Rows |
|---|---|
| **Variants** | target has `FACING` / `AXIS` / `HORIZONTAL_FACING` / none; sneaking or not |
| **Player behaviours** | wrench a pump round several clicks (reaches every facing); wrench a valve (axis cycles, setting untouched); wrench a plain block (nothing); empty-handed right-click a valve still steps the setting |
| **World events** | a wrenched port re-resolves onto the new room it now opens into |
| **Expected** | the orientation property advances, nothing else changes, non-directional blocks are untouched |

**Mutation checks planned:** make the FACING step `+0` (no rotation) → the pump gametest
red; let the wrench fall through on the valve so the setting steps instead of the axis → the
"setting untouched" assertion red. Each seen failing before done.

⛔ **Not automated:** that the turned block *looks* turned on screen — same render gap as the
rest of the plumbing, a `runClient` check. The gametest proves the state changed, which is
what the render reads.
