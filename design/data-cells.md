# System Design — Data Cells (v0.83)

> Before working from this document, re-read PLAN.md rules 1 (sim first), 8 (name
> simplifications), 12 (plan the test before writing it), 13 (same door the player uses),
> 20 (iterate a published list rather than writing N lines).

Status: **All four parts — E1 (the capacity model), E2 (the structure and drive block), E3 (the
terminal and its real screen), and E4 (cell upgrades) — built and gated this session.**
Player-requested,
2026-09-10, across several rounds of clarification — data cells that hold other items the way
Applied Energistics' storage cells hold bytes, but built Astronima's own way rather than
reskinned; then a real structure the player builds, with a drive block and a terminal block, real
slot-and-compression capacity math, and cell upgrades that must never erase existing contents.

## 0. Scope, stated up front — revised after the real conversation

The first pass at this scope (a standalone cell with no network) undershot what was actually
asked for and was corrected mid-session — see §6's own account of that, since a wrong turn found
and fixed in the room is as real a design fact as anything else here. The real, confirmed scope:

- **E1 — the capacity model (this session, built).** `sim/storage/DataLedger.java`'s real
  slots-and-compression math: how many real items one cell can index, and how upgrading changes
  that without touching what is already stored. Minecraft-free, fully testable in isolation, and
  everything else in this system is built on top of it.
- **E2 — the structure and drive block (this session, built).** A physical structure the player builds
  (any connected shape, not a fixed-size recipe — the same flood-fill connectivity this mod's own
  room scan and `DisplayBlockRenderer`'s multi-display detection already use), with a drive block
  where real `data_cell` items are inserted. More connected structure, more inserted cells, more
  real capacity — the size the player actually builds is the lever, not the cell alone.
- **E3 — the terminal and its screen (this session, built).** A second block whose click opens a
  real, sortable list (name/count/type) of every item logged across the drives it directly
  touches. Dropping an item into the terminal auto-distributes it across whichever cells have
  room. Keeps working, live, while the screen is open — recomputed every tick, not cached from
  when it was opened. See §14 for the real scope revision this session made (54 fixed rows, not
  a genuinely virtualised infinite list) and the two real engine gotchas building it found.
- **E4 — cell upgrades (this session, built).** A real component item that raises an
  already-loaded cell's own compression tier in place. `DataLedger.upgraded` (§2) already made
  this safe — content survives an upgrade by construction — so E4 was exactly what §0 predicted:
  the interaction and the item, no new sim logic. See §15.

The physical "why does a small structure hold more than it looks like" question is answered by
the player themselves, not evaded: a real compression/dimensional effect, explicitly tied to this
mod's own magic/astral tier rather than invented hard science for it — the same license
`feedback-magic-can-invent-physics` already grants "when real physics under-delivers visually,"
here applied to when real physics has no answer at all rather than an ugly one.

## 1. The one real question: what does "a chip holds a chair" actually mean here

AE2's own answer is that a storage cell converts matter into energy and back — explicitly
science-fantasy, never claimed as real. This mod's entire identity is the opposite of that
(`feedback-depth-and-audience`), so copying AE2's literal fiction would be the one wrong way to
do this "своим способом."

**The honest answer already exists in this mod.** `Atmosphere`/`RoomState` do not track where any
individual gas molecule is inside a sealed room — a room's air is a real quantity (mol, kPa,
temperature) with no position finer than "somewhere in this room." Nobody has ever called that
fake, because it is a named, load-bearing simplification a real physicist would recognise: gas in
a well-mixed volume genuinely does not need molecule-level position to model correctly.

**A data cell makes the identical move for solid items.** It does not store matter — it stores a
real digital ledger, an inventory manifest (`sim/storage/DataLedger.java`): which item, and how
many, with no position finer than "logged in this cell." What actually happens to the physical
item when it is logged is exactly as undefined as what happens to a "sealed room's own oxygen" —
which is to say, the question does not arise, the same way it does not arise for a gas mol. Real,
named, and precedented by this mod's own oldest system, rather than invented for this feature.

## 2. Real capacity — slots, not bare type count

The first draft of this section gave a cell an unlimited count per logged type, with only
distinct-type count as the real limit. The player corrected this directly: **real item count has
to consume real capacity too**, the same way it would on a real storage medium — 64 of one item
is a materially different load than 6,400 of it, and the model has to say so.

`sim/storage/DataLedger.java`'s own numbers, chosen and named (rule 8) rather than derived from a
formula that does not exist for "how many bytes is a stack of iron":

- **`SLOT_CAPACITY = 128`** — fixed for the life of a cell, from the same `BYTES_PER_TYPE = 8`
  callback to `memory_ram`'s own real capacity (sixteen 4-bit cells, 64 bits, 8 bytes —
  `wire/MemoryLogic.ADDRESS_BITS`) over a real binary kilobyte (`TIER_1_BYTES = 1024`). Upgrading
  never changes this number — only `itemsPerSlot` (below) does.
- **`itemsPerSlot`**: how many real items of *one* type fit in one slot. Base tier is exactly
  vanilla's own stack size, `64` — unmodified compression buys a player one real stack per slot,
  nothing invented. A type's own real slot cost is `ceil(count / itemsPerSlot)`: 64 iron ingots is
  one slot, 65 is two, 128 is two, 129 is three. Two different types always cost separate slots
  regardless of how few of either exist.
- **`ITEMS_PER_SLOT_TIERS = {64, 128, 256, 512, 1024}`** — five real compression tiers, each
  doubling the last the same way real flash memory density roughly doubles per generation (a
  named, real-flavoured progression, not a literal fabrication simulation). This is the player's
  own real upgrade path (E4): a better component makes each slot hold twice as much, which can
  retroactively *free* slots for content already logged — 65 items costing two slots at the base
  tier costs one slot the moment the cell is upgraded to 128-per-slot.
- **Upgrading must never erase what is already there** — the player's own explicit requirement.
  `DataLedger.upgraded(newItemsPerSlot)` only ever replaces `itemsPerSlot`; every logged entry
  survives unchanged, and since a higher `itemsPerSlot` only ever needs the same or fewer slots
  for the same content, an upgrade can never retroactively make an already-legal ledger illegal.

## 3. The item and its two real verbs (E1's own slice)

`astronima:data_cell` — no separate structure yet for E1: the cell itself is the container, the
literal first thing asked for ("ячейка хранила в себе другие предметы"), before the structure and
terminal (E2/E3) were named as the real target to build toward.

- **Sneak-right-click a container block** (a cargo crate, any vanilla-shaped `Container`): logs
  every stack in it into the cell's own ledger, up to the real slot budget (§2). A stack whose
  item is already logged always tries to grow that entry (possibly costing another slot once it
  crosses a multiple of `itemsPerSlot`); a stack of a new type needs at least one free slot. A
  cell that runs out of real slots mid-vacuum leaves the rest of the container untouched — a real
  "the index is full" outcome, not a silent drop. **Sneaking is not a convenience modifier here,
  it is the only door in** — see §6's own account of why a plain right-click can never reach this
  interaction at all.
- **Use the cell in open air** (no block targeted): the reverse — every logged entry drops back
  into the world as real `ItemStack`s (this mod's own standing "nothing ever eats a player's
  items" rule, `CargoCrateBlockEntity`'s own doc names it first), and the ledger empties
  completely. Putting things back into a *specific* container is the terminal's own job (E3), not
  this cell's — building that twice would be the exact duplicated effort rule 20 refuses.
- **The tooltip is the read-out** (`DataCellTooltip.java`, `ChemistryTooltip`'s own shape): every
  entry, item name and real count, plus a `slots used/128 (Nx compression)` line — a player never
  needs a screen to know what a cell holds, matching rule 7's "an instrument, not a debug command"
  for the smallest possible version of this feature.

No custom GUI in E1 on purpose: a screen for browsing/withdrawing individual entries is E3's own
terminal, once there is a reason to browse a cell without physically holding it.

## 4. Test plan (rule 12)

| Variant | Covered |
|---|---|
| `DataLedger` add, new type, under slot budget | entry created, real count |
| `DataLedger` add, existing type, under a slot boundary | count grows, no new slot |
| `DataLedger` add, existing type, crossing a slot boundary | one more real slot consumed |
| `DataLedger` add, new type, at slot capacity | rejected, unchanged |
| `DataLedger` add, existing type, growing past capacity | rejected, unchanged — the same as a new type |
| `DataLedger` remove, to zero | entry dropped, its slots freed |
| `DataLedger` remove, partial | count shrinks, can free a slot without losing the rest |
| `DataLedger.upgraded` | contents unchanged; can reduce `slotsUsed()` for the same content |
| Player-scenario: sneak-right-click a crate holding three real item types into an empty cell | all three logged, crate empties |
| Player-scenario: use the loaded cell in open air | every real item drops back into the world, ledger empties |

## 5. Reachability (rule 6) and item coverage

- `astronima:data_cell`: `CraftingTree.Shapeless` from `memory_ram` + `salvaged_circuit` +
  `metal_billet` — a real chip wrapped in driver electronics and a housing, the same
  chip-plus-electronics-plus-frame family `memory_ram`/`video_framebuffer`/`processor` already
  are, no exotic new material.
- `NoDeadEndsTest.TERMINAL`: consumed by being carried and used against a container, an in-world
  interaction no recipe can express — the same reasoning `wire_coil`/`spectrograph` already carry.
- `Chemistry.java`: no entry. A data cell's own real material (the housing) is not what it *is*
  for gameplay purposes any more than a wrench's steel is the point of a wrench — same reasoning
  every other tool in `SELF_EVIDENT`/`TERMINAL` already gets.

## 6. What actually happened building E1 — two real course corrections

**The scope itself was wrong twice before it was right**, both caught by the player directly
rather than found later: the first pass built a standalone cell with no structure at all (missed
"a physical structure the player builds, connected to a system"); the second pass still gave a
cell unlimited count per type (missed "64 of one item is already a real cost"). Recorded here
rather than smoothed over, because both are the actual reason this file's §0/§2 read the way they
do now, and a future session re-deriving "why slots, why a structure" from scratch would waste the
exact conversation that already happened.

**A real, load-bearing engine limitation, found the hard way.** `DataCellItem.useOn` was first
written to branch on `player.isShiftKeyDown()` for vacuum-vs-dispense, with no sneak requirement
to even reach it. In real Minecraft, a plain right-click on any container opens that container's
own menu *before* an item's `useOn` ever runs — sneaking is what makes a client skip the block's
own use and try the held item instead. `GameTestHelper.useBlock` does not model that skip at all:
reading its own source shows it always tries `BlockState.useItemOn` then `useWithoutItem` first,
with no sneak check anywhere, so `CargoCrateBlock.useWithoutItem` (which always opens the crate,
unconditionally) claims the interaction every time and this item's `useOn` never ran — not what a
real client does, but a real, worth-knowing limit of this specific test helper
(`reference-gametest-harness-limits.md`'s own kind of finding, added there). Fixed two ways: the
item's own contract now requires sneaking to do anything at all against a container (matching what
a real client actually delivers to `useOn` for a container block), and the gametest constructs a
`UseOnContext` and calls `useOn` directly rather than trusting `useBlock`'s own simplified
dispatch to reproduce sneak-bypass it does not implement.

## 7. Mutations to prove (rule 12)

- Change `DataLedger.BYTES_PER_TYPE` from `8` to `4` — `slotCapacityAndBaseTierMatchTheRealNumbers`
  must fail, since the real 128-slot figure it asserts would be wrong.
- Change `DataLedger.slotsFor`'s ceiling division to plain integer division (drop the real
  rounding-up) — confirmed against the real suite: 6 of 11 `DataLedgerTest` cases failed, since
  almost every one depends on a partial slot still costing a whole one. Reverted.

## 8. Phasing

Sim layer (`DataLedger`) and its unit tests first. Then the data component (`ModDataComponents`),
the item and its two verbs (`DataCellItem`), the tooltip, then every datagen/reachability/lang
site, then the player-scenario gametest. E2 (structure + drive), E3 (terminal + screen) and E4
(upgrades) are named in §0 and not yet designed in their own right — each needs its own decompose-
and-plan pass before code, the same discipline this file itself just needed twice. Verified by
`./gradlew compileJava compileTestJava test`, `runData`, and `runGameTestServer` each run
standalone (PLAN.md rule 111). `runClient` remains the
player's own check per rule 4, recorded in PLAYTEST.md.

---

## 9. E2 — the structure and drive block

**The real engineering question E2 has to answer**: a vanilla `Container`'s slot count is fixed
at construction, but the player's own ask is "a structure that can grow" — the size is not known
until the block is actually opened. Rather than build a genuinely resizing container (real, but a
novel and much larger engineering problem than the mechanic needs), E2 fixes the *ceiling* and
gates *access*: the drive's own container always has `MAX_CELL_SLOTS = 54` real slots (a double
chest's own worth, `ChestMenu.sixRows`, a recognisable real number rather than an invented one),
and `canPlaceItem` only accepts a cell into slot `i` while the *live* structure actually provides
capacity for it. Building more structure unlocks more of the 54 slots for real use; nothing about
the menu itself has to change shape when it does.

- **`astronima:storage_frame`** — a plain block, no block entity, the shell the player builds
  (any connected shape, not a fixed recipe — real hull-plate-style placement). Deliberately inert:
  all it does is exist and be adjacent to other frame blocks or the drive.
- **`astronima:storage_drive`** — the settings/insert block. `StorageDriveBlockEntity` walks its
  own 6-connected neighbours counting connected `storage_frame` blocks, via a new
  `sim/storage/ConnectedRegion.java` — a plain, generic, Minecraft-free breadth-first flood fill
  (rule 1), the same shape `Atmosphere`'s own room scan and
  `DisplayBlockRenderer.isMatchingDisplay`'s adjacency check already use, wired to real
  `BlockPos`/`Level` only at the block-entity call site. Usable slots = `1 + connectedFrameCount`
  — the drive always gives one slot for free, chosen (rule 8) so a bare drive with no structure at
  all is still a real, if modest, working device, not a brick that needs building around first.
- Real instrument, per the standing debug-command rule: `/astronima storage <pos>` reports the
  live connected-frame count and usable slot count for a drive at that position. **Not the whole
  fix**, though — see §11: rule 9's own architecture guard correctly refused a debug command as
  the *only* readout, so the drive also publishes a real `BlockReadings` gauge (crosshair/lamp),
  the mechanism every other machine's invisible state already uses.

### Test plan (rule 12)

| Variant | Covered |
|---|---|
| A bare drive, no frame blocks | 1 usable slot |
| A drive with N connected frame blocks | 1+N usable slots |
| Frame blocks in an L-shape / disconnected branch, all still 6-connected | all counted — real BFS, not a straight line or a fixed cube |
| A frame block *not* touching the connected group | not counted |
| Inserting a cell into a locked slot (beyond live capacity) | refused |
| Breaking a connected frame drops the usable-slot count live, not on the next open | covered |
| Player-scenario: build a drive with a real handful of connected frames, insert cells up to the unlocked count, confirm the next one is refused |

### Mutations to prove (rule 12)

- Change the BFS to stop following the search past the first neighbour ring (a shallow, wrong
  flood fill) — `connectedFrameCount` must undercount an L-shaped or branching structure. Proven
  by `ConnectedRegionTest.anLShapedBranchingRegionIsFullyCounted`.
- Remove the `+1` free slot — a bare drive must go from 1 usable slot to 0.

## 10. Phasing (E2)

`StorageDriveBlockEntity`'s own flood-fill and slot-gating first, unit-tested against a fake
neighbour lookup where practical; then the two blocks, the menu, the debug command, then every
datagen/reachability/lang site, then the player-scenario gametest. E3 (the terminal's own real
screen) and E4 (upgrades) remain their own future passes.

## 11. What actually happened building E2 — a real engine gap, found by building the mechanic

**"No new screen needed for E2" was half right.** `ChestMenu.sixRows` does render the drive's 54
slots for free, exactly as planned — but building the actual gate uncovered that a plain vanilla
`Slot.mayPlace(ItemStack)` **never calls `Container#canPlaceItem` at all**; it hard-returns `true`.
Only automation (a hopper, specifically) consults `canPlaceItem`. That meant the entire mechanic
this session set out to build — a slot that refuses a cell past the structure's own live
capacity — silently did nothing for the one path that matters most: a player's own click. Confirmed
by reading `Slot.java`/`AbstractContainerMenu.java` from the decompiled sources (rule 2) rather
than assumed, since the class hierarchy alone gives no reason to expect vanilla to route a menu
click through a `Container` method most containers never override.

**Fixed with `menu/StorageDriveMenu.java`**, a small `ChestMenu` subclass that swaps its own first
`MAX_CELL_SLOTS` plain `Slot`s for a `CellSlot` whose `mayPlace` delegates to
`container.canPlaceItem(index, stack)` — the same real number `/astronima storage` already reads.
The client still predicts against a plain vanilla `ChestMenu` (reused by `MenuType.GENERIC_9x6`'s
own registered supplier, which this deliberately keeps to avoid a bespoke synced menu type for a
capacity gate this modest), so a locked slot is not visually greyed out — the server is
authoritative and simply refuses the placement, the same class of correction vanilla itself makes
constantly. A per-slot visual would need a fully custom, synced `MenuType`; judged disproportionate
to what E2 actually needs, and named here rather than silently skipped.

**A second, related gap: rule 9 (every stateful block is readable) correctly refused the debug
command as a complete answer.** Its own assertion is explicit — *"a block whose only readout is a
debug command is not finished."* Building the fix required a real architectural choice:
`StorageDriveBlockEntity` cannot extend both `BaseContainerBlockEntity` (Java single inheritance)
and `ReadableBlockEntity` (the one class that actually gets a gauge to the client — rule 26), so it
now implements `Container`/`MenuProvider` directly and extends `ReadableBlockEntity`, the same
shape `ProcessingBlockEntity` already established for exactly this combination. `BlockReadings.of`
now has a real case for it (`PlumbingReadings.storageDrive`), so the crosshair/lamp reports usable
slots and connected-frame count live — the actual, player-visible answer to "how much room do I
have," not a GM-only command a survival player could never run anyway.

**Polling, not a neighbour-change hook**, per the standing
`reference-world-events-vs-player-events` rule: placing or breaking a `storage_frame` next to a
drive fires no event the drive is told about, so `StorageDriveBlockEntity.tick` rechecks every 20
ticks and calls `setChanged()` when it is time — `usableSlots()` itself is never cached, so the
mechanic (`canPlaceItem`) is always live; only the *published gauge* needed the poll.

---

## 12. E3 — the terminal and its real screen

The player's own confirmed shape (message-for-message, this session): **two blocks, not one.**
The drive (E2, built) is where cells physically live — its own screen is a plain chest grid,
deliberately unremarkable. The terminal is the second block: right-clicking it opens the actual
browsing interface — one visual row per distinct item type, name and real count, sortable by
name/count/type, and it must keep working live while the screen stays open, because nothing else
in this mod's automation pauses for a player's own window either.

### 12.1 Scope for this pass — one terminal reads the drive(s) it directly touches

A full ME-style network (a terminal anywhere reading every drive anywhere in one connected system)
is a real, larger feature than this pass needs, and rule 8's own "name the simplification" applies:
**a `storage_terminal` reads every `storage_drive` it is directly 6-adjacent to** — not the whole
connected `storage_frame` structure. A player builds a drive, sets a terminal against its face (or
against a second drive touching the first), and the terminal shows the union of both. This is a
real, complete, useful mechanic on its own (several real storage-mod lineages ship exactly this
before a network layer), stated up front as a scope decision rather than a shortcut discovered
later — a future pass can widen "directly touching" to "anywhere in the connected frame group"
without changing anything below it, since the aggregation model (§12.2) does not care where its
input drives come from.

### 12.2 The aggregation model — Minecraft-free, the same discipline `DataLedger` set

`sim/storage/TerminalView.java` — combines every `DataLedger` carried by every `data_cell` stack
found across a set of source containers into one sorted, read-only view:

- **`TerminalView.of(List<DataLedger> ledgers)`** — sums `countOf` per item id across every
  ledger into one `Map<String, Long>`, exactly the union a player expects ("how much of this do I
  have, total, anywhere in this drive").
- **`sortedBy(Sort)`** — `NAME` (alphabetical item id), `COUNT` (descending real total), `TYPE`
  (insertion-encounter order — the closest real meaning "type" has once every entry is already
  one distinct item id; matches the player's own three-way sort request without inventing a
  fourth axis nothing asks for).
- **Real verbs, both expressed as a plan the caller executes** (the model stays Minecraft-free;
  wiring `ItemStack`s happens at the block-entity call site, the same split `ConnectedRegion` and
  `StorageDriveBlockEntity` already use):
  - **`withdrawalPlan(itemId, amount)`** — walks the source cells in a fixed order, taking from
    each until `amount` is satisfied or every cell is exhausted; returns a
    `List<Withdrawal(cellIndex, amount)>` the caller applies with real `DataLedger.withRemoved`
    calls, one per named cell. Refuses (empty plan) if the combined total is short.
  - **`depositPlan(itemId, amount, slotCapacityPerCell)`** — the auto-distribute the player asked
    for: walks the same cells in order, offering each cell `DataLedger.withAdded` up to its own
    real slot budget, moving to the next cell only once one is full; returns a
    `List<Deposit(cellIndex, amount)>`, short (not zero) if every cell's real capacity is
    exhausted before all of `amount` placed — the terminal drops whatever plan leaves over, the
    same "never eat the player's items" rule the cell itself already keeps.

### 12.3 The block and its real screen — rebuilt onto LDLib2 after shipping, see §17

- **`astronima:storage_terminal`** — a real `BlockEntity` (`StorageTerminalBlockEntity`), not the
  BE-less "read `Level` at open time" option §13 originally floated: it needs somewhere to hold
  the one real input slot and to tick every server tick (§12's own live-refresh requirement),
  which a bare `MenuProvider` built fresh on each open cannot do between opens. Implements
  `Container` directly (the same shape rule 26/E2 already established for
  `StorageDriveBlockEntity`); the real menu/screen now lives in `StorageTerminalUiHolder`, not on
  the block entity itself (§17). Reads every `storage_drive` it is directly 6-adjacent to (§12.1).
- **Fixed rows, not a virtualised infinite list**: `MAX_VISIBLE_ROWS = 54` real display slots —
  §14 explains why this shipped instead of LDLib2's `VirtualScrollerView`. Each row is a real,
  live `ItemStack` (real item, real total count, rendered by vanilla exactly as any other slot),
  rebuilt from `TerminalView` every tick.
- **One real input slot** (slot 0): drop a stack in and `StorageTerminalBlockEntity.tick` runs
  `depositPlan` against the connected drives every tick, shrinking the held stack by whatever was
  actually absorbed and leaving any remainder in place — the auto-distribute the player asked for,
  matching the physical "one slot you drop things into" shape from the original description
  rather than a click-anywhere-to-deposit scheme.
- **Clicking a display row withdraws a real stack, through a dedicated packet, not a slot
  remove**: every display row's own `Slot` (built by `StorageTerminalUi`) refuses both `mayPlace`
  and `mayPickup` unconditionally — §17 explains why removal alone was not enough once the menu
  became LDLib2's own `ModularUIContainerMenu` (rule 133) — and a `MOUSE_DOWN` listener on the
  row's `ItemSlot` sends `TerminalWithdrawPayload(pos, itemId)`, whose server handler calls
  `StorageTerminalBlockEntity#withdraw` directly: a real, capped `TerminalView.withdrawalPlan`
  against the connected drives.
- **Three sort buttons** (name/count/type) send `TerminalSortPayload` to the server, which calls
  `StorageTerminalBlockEntity.setSort` — the next tick's `refreshView()` re-derives `sortedBy` and
  the client sees the reordered rows through ordinary slot-sync, no special sort-sync needed.

### 12.4 Syncing — vanilla slot-sync, not a new mechanism

The terminal's own container is real (§12.3), so every display row and the input slot sync to the
client exactly the way `StorageDriveBlockEntity`'s own 54 slots already do — no `ReadableBlockEntity`
gauge needed (its whole state is visible by opening it, the same reasoning `CargoCrateBlockEntity`
gets, formalised in `ArchitectureRulesTest`'s own `EXEMPT_FROM_READOUT` list). This held even after
the §17 rebuild onto LDLib2: `StorageTerminalUiHolder`'s client-side constructor builds a fresh
disconnected `SimpleContainer` and reads the real `BlockPos` out of the open-screen packet's extra
data (the same `IContainerUIHolder` two-constructor split every other machine screen in this mod
already uses), and vanilla's own slot-sync fills every real stack in regardless of which object
backs the menu locally — the sort buttons and withdrawal packet both need that position to address
their own server packets.

### 12.5 Test plan (rule 12)

| Variant | Covered |
|---|---|
| `TerminalView.of` with two ledgers holding disjoint item ids | union, both totals correct |
| `TerminalView.of` with two ledgers holding the same item id | totals summed |
| `sortedBy(COUNT)` | descending by real total |
| `sortedBy(NAME)` | alphabetical |
| `withdrawalPlan` for an amount split across two cells | plan spans both, in order |
| `withdrawalPlan` for more than the combined total | empty plan, nothing touched |
| `depositPlan` that fills one cell then spills into a second | plan spans both |
| `depositPlan` that exceeds every cell's combined free capacity | short plan, caller drops the remainder |
| Player-scenario: place a terminal against a drive holding two loaded cells, open it, confirm both entries and their real totals appear | covered |
| Player-scenario: withdraw a stack through the terminal, confirm the real item arrives and the ledger total drops | covered |
| Player-scenario: drop a stack onto the terminal, confirm it is logged into the drive's own cells | covered |

### 12.6 Mutations to prove (rule 12)

- Swap `TerminalView.of`'s sum for a plain overwrite (last ledger wins) — the disjoint-and-shared
  union tests must fail.
- Make `withdrawalPlan` stop after the first cell regardless of whether it satisfied the amount —
  the split-across-two-cells test must fail.

## 13. Phasing (E3)

`sim/storage/TerminalView.java` and its unit tests first (Minecraft-free, same discipline as
`DataLedger`/`ConnectedRegion`) — built, mutation-proven (§12.6). Then
`StorageTerminalBlockEntity`/`StorageTerminalBlock`, the real menu (a plain vanilla
`AbstractContainerMenu` at first, then LDLib2's own `ModularUIContainerMenu` after the §17
rebuild), the `TerminalSortPayload`, the screen, every datagen/reachability/lang site, then the
player-scenario gametest. E4 (upgrades) remains its own future pass.

## 14. What actually happened building E3 — a scope revision and two real engine gotchas

**Superseded by §17**: the "why not LDLib2" reasoning immediately below was the actual mistake —
see §17 for what shipping it looked like in practice and why it was rebuilt. The duplication bug
and the menu-local-index trap further down are still real history about the vanilla menu that
existed at the time; §17's rule 133 found the same duplication class again in LDLib2 itself.

**LDLib2's `ModularUIContainerMenu`, planned in §12.3's first draft, was not used.** Every other
screen in this mod goes through it, but all of them sync a handful of fixed values via vanilla
`ContainerData` ints — none of them touch LDLib2's own `SyncValue`/`UISyncManager` binding layer,
which is what a genuinely dynamic list would have needed. With no existing consumer of that layer
anywhere in this codebase to check assumptions against, and no way to launch a graphical client in
this environment to see whether a first attempt actually rendered, adopting it blind was judged too
risky for a feature whose whole value is a list a player can trust. The terminal instead reuses
100%-proven mechanisms this session already exercised end-to-end: a plain vanilla
`AbstractContainerMenu` (real, own `MenuType` via `IMenuTypeExtension.create`, registered the same
way — `ModMenus.STORAGE_TERMINAL`), and vanilla's own slot-sync, the identical mechanism
`StorageDriveBlockEntity`'s 54 slots already proved correct in §11. The trade taken: 54 fixed rows
rather than a truly unbounded virtualised list (a real, generous cap, the same "declared, not
infinite" choice `StorageDriveBlockEntity.MAX_CELL_SLOTS` already made), and a screen
(`StorageTerminalScreen`) that reuses vanilla's own double-chest texture and blit recipe by hand
rather than a component-based UI toolkit. **Not yet checked in a running client** — this
environment cannot launch one, so slot placement and button position are only as correct as the
decompiled `AbstractContainerScreen`/`ContainerScreen`/`Button` source (rule 2) makes them; a real
`runClient` pass is the honest next step before calling the pixel layout itself proven, the same
gap the LDLib2 machine-screen work already carried at the end of its own session.

**A real, load-bearing duplication bug, caught before it shipped.** The first draft of
`StorageTerminalMenu#quickMoveStack` let a shift-click on a display row fall through to the
generic `moveItemStackTo`. Reading its real source showed it mutates a slot's `ItemStack` object
directly (`.shrink()`/`.setCount()`) and never calls `Slot#remove` — fine for an ordinary slot
whose displayed stack *is* the stored one, but a display row's stack is a fresh, computed
representative rebuilt from `TerminalView` every tick. Shift-clicking it would have handed the
player a real item while the source ledger the row claimed to represent never lost anything — a
genuine duplication exploit, not a cosmetic glitch. Fixed by refusing `quickMoveStack` outright for
every slot inside the terminal's own container; a normal single click still works, since that path
runs through `Slot#tryRemove` → `Slot#remove`, both real. Recorded as PLAN.md rule 131.

**A second, smaller trap: menu-local slot index is not container slot index.** The first draft of
the player-scenario gametest asked `menu.getSlot(StorageTerminalBlockEntity.FIRST_DISPLAY_SLOT)`
for "the first display row" and got back the *second* row instead — `AbstractContainerMenu.slots`
is indexed by the order slots were added to the menu (display rows first, 0..53, then the input
slot), which is a different numbering from `Container`'s own slot indices (`FIRST_DISPLAY_SLOT`
offset by the real input slot at 0). The gametest itself caught this immediately (`runGameTestServer`
failed with the exact wrong item and count), fixed by addressing the menu's own row 0 rather than
the container's — a real, if minor, reminder that a menu and its container do not have to share
numbering, confirmed the moment the test asked a specific question of the real code rather than a
mocked one.

Full gate green afterward: `compileJava`, `compileTestJava`, `test` (2063 tests), `runData`, and
`runGameTestServer` (the new scenario passing on its own, only the two pre-existing
`kilagraph:*` locale failures remaining) — verified as separate, standalone runs (PLAN.md rule
111). `runClient` remains the one honest gap, named rather than smoothed over.

---

## 15. E4 — cell upgrades

Exactly the shape §0 predicted once `DataLedger.upgraded` existed: a real component item,
`astronima:cell_compressor`, applied directly to a loaded cell — no crafting-grid recipe, because
a vanilla shapeless recipe cannot preserve a specific input stack's own data components (the
ledger itself), and this mod already has the right-shaped precedent for exactly that problem:
`SuitRepairItem`'s own "hold the target in one hand, use the part in the other" interaction
(`design/suit.md`), simplified here to a single direct application rather than a repair bench,
since a compression upgrade has no procedure to walk through — it either applies or it does not.

- **`CellUpgradeItem#use`**: reads whichever hand is *not* the one holding the compressor; if that
  is a real `data_cell`, advances its ledger exactly one step up `DataLedger.ITEMS_PER_SLOT_TIERS`
  (`64→128→256→512→1024`) via `ledger.upgraded(nextTier)`, preserving every logged entry by
  construction (§2's own guarantee, proven again here rather than merely trusted), and consumes
  one compressor. A cell already at the top tier refuses with a real message rather than silently
  eating the component.
- **One reusable component, not four**: rule 20's own "iterate a published list, don't write four
  near-identical items" — a single `cell_compressor` applied repeatedly climbs every tier, rather
  than a distinct item per step for a four-step ladder nothing else in this mod's own component
  family does either (compare `salvaged_circuit`'s own single, reusable role across every machine
  that wants "a circuit").

### 15.1 Test plan (rule 12)

| Variant | Covered |
|---|---|
| Upgrading a cell with real logged content one tier up | `itemsPerSlot` advances, every entry's `itemId`/`count` unchanged |
| Upgrading crosses a slot boundary the content already needed | `slotsUsed()` for the same content drops or stays the same, never rises |
| Upgrading a cell already at the top tier | refused, ledger and held items both unchanged |
| Using the compressor on something that is not a `data_cell` | no effect (`PASS`), nothing consumed |
| Player-scenario: log 65 of one real item into a fresh cell (2 slots at the base 64-per-slot tier), apply a compressor, confirm the same 65 items now cost 1 slot at the new 128-per-slot tier | covered |

### 15.2 Mutations to prove (rule 12)

- Have the item advance the ledger by setting `itemsPerSlot` to a fixed value instead of the next
  real tier in `ITEMS_PER_SLOT_TIERS` — a cell already above that fixed value would be downgraded
  by "upgrading" it; the top-tier-refusal test and the tier-advance test both catch this.
- Skip the "already at top tier" check — applying a compressor to a maxed cell would silently
  consume it for nothing; the refusal test catches this directly.

## 16. Phasing (E4)

No new sim logic (`DataLedger.upgraded` already exists and is already tested — §2/§7). Just
`item/CellUpgradeItem.java`, its registration, datagen (lang EN/RU, recipe, tags, creative tab),
`CraftingTree`/`Tiers`/`NoDeadEndsTest` entries, a texture, and the player-scenario gametest.
With E4 done, all four parts named in §0 are built and gated — the whole feature the player asked
for across this session's several rounds of clarification.

## 17. What actually happened after shipping — the vanilla-UI rebuild onto LDLib2

**The report.** With E1-E4 done and gated, the player opened both `storage_drive` and
`storage_terminal` in a real world and reported both back directly, with screenshots: flat,
textureless grey slots with no visible background, no way to tell one slot from another, and the
terminal apparently unable to accept an item at all — *"что єто за говно где нормальные
интерфейсы... почему с кодексом у тебя всё получилось нормально, а дальше ты постоянно делаеш
говнище"* (why does the codex work and everything else come out broken). This is the first time
this session's own work was checked against a real running client rather than only against the
gates this environment can run without one.

**The root cause.** Both blocks had shipped on hand-rolled vanilla menus — `storage_drive` on a
`ChestMenu` subclass, `storage_terminal` on a plain `AbstractContainerMenu` with a hand-drawn
`AbstractContainerScreen` reusing vanilla's own double-chest texture — reasoned at the time (§14)
as the lower-risk choice specifically *because* this environment cannot launch a real client to
check a screen visually. That reasoning had it backwards. Every other machine screen in this mod
(crusher, incubator, microscope, synthesiser, airlock) draws through this project's own
`MachineFrame` panel/well/divider language, built in direct response to an earlier, similar
complaint about a flat, forgettable look (`client/hud/MachineFrame`'s own class doc:
*"худ вообще не поменялся мне он пиздец как не нравится тупо ии слоп"*). A hand-rolled vanilla
menu/screen never calls into any of that — it can only ever look like bare vanilla, or (for a bare
LDLib2 `ItemSlot`) LDLib2's own default flat grey `ITEM_SLOT_TEXTURE`. No gate this project can run
without a client — `compileJava`, the unit suite, `runData`, `runGameTestServer` — renders a frame,
so a menu that gated and synced correctly passed every one of them while looking like nothing the
mod would ship. Recorded as PLAN.md rule 132.

**The fix.** Both blocks rebuilt onto the exact `IContainerUIHolder`/`ModularUIContainerMenu`/
`UIElement`+`Body`-and-renderer pattern every other machine screen already uses
(`reference-ldlib2-machine-screen-pattern`), reusing the drive's real `canPlaceItem`-gating `Slot`
override (rule 130) and the terminal's real withdrawal logic verbatim, just moved into the new
architecture:

- `StorageDriveUiHolder` / `StorageTerminalUiHolder` — the menu split (`MenuProvider` +
  `IContainerUIHolder`), replacing `StorageDriveBlockEntity`/`StorageTerminalBlockEntity`'s own
  `MenuProvider` implementations.
- `StorageDriveBody` / `StorageTerminalBody` — `MachineFrame.panel`/`slot`/`divider`/`feedSlot`
  drawn under real `ItemSlot`s the same way `IncubatorBody`/`MicroscopeBody` already do, each
  `@LDLRegisterClient`-registered.
- `StorageDriveUi` / `StorageTerminalUi` — the real slots and click overlays, `GuiSlots.at` used
  throughout so the hand-drawn well shows through underneath each `ItemSlot`.
- The old `StorageDriveMenu`, `StorageTerminalMenu` and `StorageTerminalScreen` deleted outright,
  not kept alongside the new path.

**A second, harder bug found in the process.** Porting the terminal's display rows onto LDLib2
surfaced a third instance of PLAN.md rule 131's duplication class — `ModularUIContainerMenu`'s own
`quickMoveStack` mutates a slot's live `ItemStack` directly (via `Slot#safeInsert`→
`ItemStack#split`, not vanilla's `.shrink()`, but the identical hazard), and checks only
`mayPickup`, not `mayPlace`, before doing so. The original plan of reusing rule 130's
`mayPlace=false` technique alone would *not* have been sufficient in LDLib2 — every display row
now refuses `mayPickup` as well, and withdrawal moved to a dedicated
`TerminalWithdrawPayload(pos, itemId)` packet reached only from a `MOUSE_DOWN` listener, never
from any generic slot-removal path. Recorded as PLAN.md rule 133.

**Verified**: `compileJava`, `compileTestJava`, `test`, `runData`, and `runGameTestServer` all
green (the only two failures anywhere in the 615-test gametest run being the pre-existing,
unrelated `kilagraph:convert_number_format`/`string_format` locale mismatches). The rebuilt
`scenario_storage_terminal_browses_withdraws_and_deposits` now asserts the `quickMoveStack`
refusal directly — the exact regression rule 133 exists to prevent — rather than only the
single-click path the original test covered. **`runClient` remains the one honest gap**: this
environment still cannot confirm pixel-for-pixel correctness, but the screens are now built from
the identical pattern every other machine screen in this mod uses, and — per the player's own
report on that pattern — that pattern is the one confirmed to actually render right.

## 18. A second feedback wave — three more real bugs, and open scope questions

Immediately after §17's rebuild, the player reported a dense list of further issues. Three were
concrete, confirmed bugs, fixed the same session:

- **Withdrawal always took a full stack.** `TerminalWithdrawPayload` hardcoded
  `getMaxStackSize()` as the requested amount regardless of how the row was clicked, so taking
  "one item, or anything less than a stack" was simply impossible. Fixed: the payload now carries
  a real `amount`, decided client-side from the mouse button in `StorageTerminalUi`'s row
  listener (left-click → full stack, right-click → one) — the server still caps to one real stack
  per call (`StorageTerminalBlockEntity#withdraw`'s own existing cap), unchanged.
- **`DataCellItem`'s open-air dump could silently pre-empt `cell_compressor`.** Recorded in full
  as PLAN.md rule 134 (see also [[reference-dual-hand-item-dispatch-order]]): vanilla always
  tries the main hand's own `Item#use` before the off hand's, so holding the loaded cell in the
  main hand and the compressor in the off hand — the natural way to hold "the thing being
  upgraded" — let `DataCellItem#use`'s unconditional dump-everything behaviour fire first and
  consume the whole interaction before the compressor ever got a turn. Fixed by requiring
  sneaking for the dump, matching the sneak-only gate `useOn` (vacuuming) already had.
- **"Compression x64" read as a hard cap, not a per-slot density.** A cell logging far more than
  64 of one item type was correctly accepted (real cap is `SLOT_CAPACITY × itemsPerSlot`, e.g.
  8192 at the base tier) but the tooltip only ever showed the bare `itemsPerSlot` value next to
  "x", which reads as "maximum 64" rather than "64 per slot, up to 128 slots." `DataCellTooltip`
  now shows each entry's real count *and* the real slot count it costs side by side, and the
  summary line is worded "N per slot" instead of "xN."

**Not started — scope needs the player's own priority, not a guess.** The same report also asked
for several substantially larger changes bundled together: real scrolling for the terminal's list,
visually removing the input slot in favour of drag-and-drop or shift-click-only depositing, icons
and hover tooltips on the sort buttons (possibly collapsed into one cyclable button), unspecified
"settings" on the drive, and an unnamed "bunch of other functions." Asked back explicitly rather
than guessed, per [[feedback-confirm-scope-before-big-builds]] (already named once this session
for this same feature) — the player picked scrolling as the next thing to build; the rest remain
unstarted.

## 19. Real scrolling for the terminal's list — the 54 slots become a viewport, not a cap

The 54 real display slots were always a real, generous cap (§12's own "declared, not infinite"
choice) — but with no way to reach anything past them, a drive logging more than 54 distinct item
types made the rest simply invisible, not merely off-screen. `TerminalView#entries()` itself was
never bounded; the cap was purely `StorageTerminalBlockEntity#refreshView` writing straight from
`entries.get(row)` into slot `row` with no offset. Fixed by windowing instead of truncating:

- **`scrollRow`**: which page of `COLUMNS`-wide (9) real grid rows currently occupies the 54 real
  slots — `refreshView` now writes `entries.get(scrollRow * COLUMNS + row)` into slot `row`, and
  re-clamps `scrollRow` to `[0, totalRows - VISIBLE_ROWS]` on every single refresh (every tick),
  so a drive that shrinks while scrolled down (a cell pulled, everything withdrawn) can never
  strand the view past the real end of the list.
- **A real, synced scrollbar**, not a decorative one: `StorageTerminalUiHolder` carries a two-int
  `ContainerData` (`scrollRow`, `totalRows`), and `StorageTerminalBody` draws the track and a
  thumb sized/positioned from those two real numbers — proportional, not guessed. Mouse wheel
  over the panel moves one row at a time (`StorageTerminalBody#onWheel`); clicking or dragging
  inside the track jumps straight to the row that position represents
  (`StorageTerminalUi#addScrollbar` + `StorageTerminalBody#onTrackInteracted`), the same "click
  the bar, land there" feel `IncubatorUi`'s own dial handle already established for a continuous
  drag. A new `TerminalScrollPayload(pos, row)` carries the request; the server re-clamps
  regardless of what the client asked for.

**What actually happened — a real sync gap found underneath, in every other machine screen too.**
Wiring the scrollbar's `ContainerData` to the client surfaced PLAN.md rule 135: `AbstractContainerMenu
#addDataSlots(ContainerData)` — the one vanilla call that actually registers a `ContainerData` for
`broadcastChanges()`'s per-tick sync — is never called anywhere in this project, meaning
`IncubatorUiHolder`, `AirlockUiHolder`, `ProcessingUiHolder`/`ProcessingMenu`, and
`SynthesiserUiHolder` have all been building a `ContainerData` that never actually reaches a real
client (their own `SimpleContainerData` copies start at zero and stay there). Fixed here only for
the terminal, since `addDataSlots` is `protected` and unreachable from an unrelated
`IContainerUIHolder` class: `menu/StorageTerminalMenu.java` is a one-method
`ModularUIContainerMenu` subclass whose constructor calls `addDataSlots(holder.data())`, used by
both `StorageTerminalUiHolder#createMenu` and `ModMenus.STORAGE_TERMINAL`'s client-side factory in
place of the bare shared class every other registry entry there uses. The other four holders were
flagged as a follow-up rather than fixed in this pass — a real, separately-scoped bug, not the
scrolling feature this section is about. **Closed in §20, below.**

Full gate green: `compileJava`, `compileTestJava`, `test`, `runData`, `runGameTestServer` — a new
`scenario_storage_terminal_list_scrolls_past_the_first_page` logs 63 distinct real items into one
cell (one more full row of 9 than the 54-slot/6-row viewport shows), confirms the 63rd item is
invisible before scrolling, confirms `setScrollRow` clamps correctly at both ends, and confirms
scrolling to the real maximum makes it visible — the only failures anywhere in the 616-test
gametest run remain the two pre-existing, unrelated `kilagraph:*` locale mismatches.

## 20. The rule 135 follow-up, closed — the other four holders wired the same way

`IncubatorUiHolder`, `AirlockUiHolder`, `ProcessingUiHolder` (via `ProcessingMenu#dataFor`), and
`SynthesiserUiHolder` get the identical, already-verified fix §19 built for the terminal: a new
one-method `ModularUIContainerMenu` subclass per holder (`IncubatorMenu`, `AirlockMenu`,
`SynthesiserMenu`, `ProcessingUiMenu`) whose constructor calls `addDataSlots(holder.data())`, a
package-visible `data()` accessor added to each holder, and both `createMenu()` and the matching
`ModMenus` entry's client-side factory lambda repointed at the new subclass. `ProcessingMenu`'s own
name was already taken by the pure-static domain class it sits beside, so its menu subclass is
`ProcessingUiMenu` (matching `ProcessingUiHolder`'s own naming) rather than a nested class inside
a file whose whole shape is "no instances, only static utilities."

Every live number these four screens draw was reading a permanently-frozen zero on any real client
until this landed: the incubator's own thermostat setpoint and the door-window/dial rendering that
reads it, the airlock's own status gauges, every processing machine's progress bar and setting
dial across all sixteen kinds sharing one holder, and the synthesiser's own selected recipe.

A guard now exists that §19 could not add — only a live client could have caught the original bug,
and this environment cannot launch one, but a source-level check can at least confirm the one call
that makes the sync possible is actually present. `ArchitectureRulesTest
#rule136_everyHoldersContainerDataActuallyReachesTheClient` reads every `menu/*UiHolder.java`
declaring a `ContainerData` field and fails the build if its `createMenu()` still constructs the
bare `ModularUIContainerMenu`, or constructs a subclass that never calls `addDataSlots`. Recorded
as PLAN.md rule 136.

Full gate green: `compileJava`, `compileTestJava`, `test`, `runData`, `runGameTestServer` — every
gametest exercising these four machines still passes, the only failures anywhere in the run
remaining the two pre-existing, unrelated `kilagraph:*` locale mismatches. `runClient` remains the
one honest gap no gate in this environment can close.

## 21. Withdrawing onto the cursor, not straight into the inventory — tried, and reverted (§22)

The terminal's first click handling (§18) always handed a withdrawal straight to
`player.getInventory().add(...)`, chosen for simplicity — but the player pointed out this isn't
how a real slot behaves at all: clicking an ordinary item in this game picks it up onto the
*cursor*, and the player decides where it lands from there, the same way clicking a chest slot
never magically teleports the item into a random inventory slot. Reworked to match:

- **Plain left-click**: withdraws 1, onto the cursor.
- **Plain right-click**: withdraws a full stack, onto the cursor. (There is no vanilla "split a
  stack" gesture that means anything here — a computed row has no literal stack to split, unlike
  an ordinary slot's `Slot#safeInsert`-based half-pickup.)
- **Shift-click, either button**: withdraws a full stack straight to the inventory — vanilla's own
  quick-move shape, where the button never changes the amount.

Only proceeds onto the cursor if it is empty or already holds the exact same real item — there is
nothing sensible a computed row could "swap" a differently-held cursor stack for, the same
`mayPlace`-style refusal this system has used from the start (rule 130). Implemented entirely in
`TerminalWithdrawPayload`'s own handler via `AbstractContainerMenu#getCarried`/`setCarried` (real,
public vanilla API for exactly this — a mod setting a player's carried stack programmatically),
never a generic slot-remove path, so rule 131/133's own duplication finding still cannot apply:
the server decides the real amount and constructs a real `ItemStack` for the cursor itself, the
same way it already did for the inventory-bound path.

Full gate green at the time: `compileJava`, `compileTestJava`, `test`, `runData`,
`runGameTestServer` (only the two pre-existing `kilagraph:*` locale failures). **Reverted the same
session** once real play showed it corrupts the screen's own rendering — see §22 for the full
incident and PLAN.md rule 137. Kept here, not deleted, because the reasoning above ("a real slot
picks items up onto the cursor") is still correct in the abstract; the concrete implementation of
it (`setCarried` from a custom packet) is what turned out to be unsafe, and the next attempt at a
real drag-and-drop feel needs to know why this one didn't just get lucky-fixed.

## 22. The cursor experiment corrupted the display — root-caused, reverted, and two more real bugs
found along the way

Reported directly, and confusingly at first: two different display rows showed two different wrong
numbers — a `storage_frame` row (real total in the hundreds) stuck at 64, a `snowball` row stuck at
16 — both frozen at exactly that value no matter how much more was logged, surviving even a full
close-and-reopen of the screen. See PLAN.md rule 137 for the full mechanism (the short version:
§21's `setCarried` call, made from a custom packet instead of a real click sequence, leaves
vanilla's own `AbstractContainerScreen#isQuickCrafting` stuck true forever, and `ItemSlot`'s own
renderer then permanently substitutes a "how much would land here" preview —
`Math.min(carried.getMaxStackSize(), slot.getMaxStackSize(carried))` — for the slot's real item;
64 and 16 are `storage_frame`'s and `snowball`'s own real vanilla stack sizes, not a shared cap).

**The path to the actual cause was not short**, and is worth naming so it is not re-walked: a new
`/astronima terminal <pos>` debug command (written mid-investigation, per the standing
debug-command rule) proved the real server-side slot held the correct, growing number the whole
time — ruling out the aggregation model (`DataLedger`/`TerminalView`, already unit-tested with no
cap) and the write into the slot (`StorageTerminalBlockEntity#refreshView`, confirmed correct via
the same command). Reading `GuiGraphicsExtractor#itemCount`'s real decompiled source ruled out
"vanilla just cannot render past 64" — it draws `String.valueOf(stack.getCount())`, no cap, ever.
Only the *two different, item-specific* freeze values (64 vs. 16, not a shared number) pointed at
a per-item vanilla formula rather than a data or rendering-limit bug — the same formula
`Slot#getMaxStackSize(ItemStack)` already uses for `mayPlace`/insertion logic elsewhere.

**The fix**: `TerminalWithdrawPayload` no longer touches the cursor for any click — every
withdrawal goes straight to the inventory (or drops if it has no room), exactly as it did before
§21's experiment. Two more real, unrelated bugs surfaced and were fixed in the same pass:

- **Shift-click amount, briefly wrong while re-deriving it after the revert**: for a moment,
  "full stack" only applied when shift was combined with the right mouse button, so
  shift+left-click silently requested 1 instead of a stack. Fixed by checking
  `event.isShiftDown()` on its own, independent of which button — matching vanilla's own
  shift-click convention, where the button never changes the amount.
- **A full-stack request against a row with less than a stack withdrew nothing at all.**
  `StorageTerminalBlockEntity#withdraw` forwarded whatever amount was requested straight into
  `TerminalView#withdrawalPlan`, which is deliberately all-or-nothing by design (refuses outright
  rather than a silent short-count — correct for that pure function's own contract). That is wrong
  for a "give me up to a stack" request: shift-clicking a row with only 30 logged asked
  `withdrawalPlan` for 64, and it refused the whole request rather than giving the real 30. Fixed
  by clamping the requested amount to the real available total *before* it reaches the planner, so
  the planner's own tested contract never has to change. Guarded by a new gametest,
  `scenario_storage_terminal_withdraw_gives_whats_there_even_under_a_stack`.

**On "real infinite scrolling like AE2"**: raised again during this investigation, and worth
stating plainly — §19 already built exactly that. `TerminalView#entries()` has no size limit of
its own; the 54 real display slots are a *reusable viewport* that windows through however many
distinct item types actually exist (`scrollRow`/`totalRows`, re-clamped every tick), which is the
same architecture AE2's own terminal uses under the hood (a bounded number of real widgets scrolled
across an unbounded list) — not a smaller version of it. There is no further scrolling work
outstanding; the confusion in this round was entirely the cursor/quick-craft display bug above,
not a scrolling limitation.

Full gate green: `compileJava`, `compileTestJava`, `test`, `runData`, `runGameTestServer` (617
gametests; the only failures anywhere in the run remain the two pre-existing, unrelated
`kilagraph:*` locale mismatches). `runClient` remains the one honest verification this specific
fix still needs and this environment cannot give — but the mechanism is now understood precisely
enough (not just "reverted and hoped") that the fix should be verifiably complete once the player
tests a rebuilt client.

## 23. §22's fix did not hold — the display froze the same way with the cursor already reverted

The very next real-play test, with §22's own `setCarried` revert already shipped, showed the
identical freeze: `storage_frame` still stuck at 64, `snowball` still stuck at 16, real server data
still correct throughout (same debug command). The quick-craft theory was real and worth keeping
fixed regardless (see below), but it was not, in the end, this freeze's actual cause.

**What got checked and ruled out, each by reading the real decompiled source rather than trusting
a plausible claim (PLAN.md rule 138 has the full list)**: the aggregation model, the write into the
real slot, every `ItemStack` network codec touching count, `AbstractContainerMenu`'s own
server-side diffing and client-side apply, and even LDLib2's own mixins into vanilla's menu/screen
classes. None of them clamp anything. The exact mechanism was never found.

**The fix that shipped anyway**: stop trusting vanilla's/LDLib2's own item-count rendering for
this one screen. `StorageTerminalCountOverlay` — a new element added to the tree *after* every
display slot, so it paints on top — blacks out the small corner vanilla's own count badge occupies
and draws this system's own real number there instead, read directly off the same synced
`Container` the slot itself uses. If that number is ever wrong, everything else in the screen is
wrong too, and nothing in this investigation ever showed that.

**Closed defensively, from the same investigation**: `AbstractContainerMenu#canDragTo(Slot)`
returns `true` unconditionally by default, never checking `mayPlace` — a player holding any item
and drag-clicking across the grid could still trigger vanilla's own quick-craft preview on a
display row (even though the actual drop would still be refused). `StorageTerminalMenu#canDragTo`
now delegates to `slot.mayPlace(ItemStack.EMPTY)`.

Full gate green: `compileJava`, `compileTestJava`, `test`, `runData`, `runGameTestServer` (617
gametests, the same two pre-existing `kilagraph:*` failures only — `GuiTextTest` also required the
new overlay's own number to go through `MachineFrame.overlay`, a width-fitting helper, rather than
a raw text draw, rule 27). `runClient` is still the one honest gap — but this fix does not depend
on ever finding the exact original mechanism, so it should hold regardless of what that turns out
to have been.

## 24. §23's own overlay found the real root cause by accident — `SimpleContainer` truncates

The overlay drew the identical wrong number the vanilla badge showed — because it read
`container.getItem(index)` off the *same* client-side container the real `Slot` already used, and
that container genuinely held the truncated value. `StorageTerminalUiHolder`'s client constructor
used a bare `new SimpleContainer(...)` purely as a place for vanilla's own slot-sync to write into
— but `SimpleContainer#setItem` is real vanilla code, and real vanilla inventories enforce real
stack limits: `itemStack.limitSize(this.getMaxStackSize(itemStack))`, called on every single
incoming update via `Slot#set → container.setItem(...)`. `Container#getMaxStackSize(ItemStack)`'s
own default is `Math.min(container's own limit, item's own real max)` — for a bare
`SimpleContainer` that is `Math.min(64, item's max)`, which is exactly `storage_frame`'s own 64
and `snowball`'s own 16, the fingerprint both §22 and §23 chased without finding this.

Neither §22 nor §23 checked this because both were asking "is the value being *sent* correct" and
"is *rendering* a correct value wrong" — never "can *storing* a correct value into the disconnected
client container itself be lossy." A `SimpleContainer` reads as an inert bag of `ItemStack`s
everywhere else this exact pattern is used in this project (every other machine's own disconnected
client-side placeholder container), which is precisely why nobody suspected it had an opinion about
how large a stack it will hold.

**The fix**: `StorageTerminalUiHolder`'s client container is now a small anonymous `SimpleContainer`
subclass overriding both `getMaxStackSize()` and `getMaxStackSize(ItemStack)` to return
`Integer.MAX_VALUE` — removing only the one assumption a container built to hold *aggregated*
totals larger than any real stack was never supposed to make. Nothing else about `SimpleContainer`
changes, and nothing about the input slot or player inventory is affected (real amounts there never
approached this limit in the first place).

Full gate green: `compileJava`, `compileTestJava`, `test`, `runData`, `runGameTestServer` (617
gametests, same two pre-existing `kilagraph:*` failures only). Recorded as PLAN.md rule 139.

**§23's own overlay removed immediately after**, once §24's real fix made it redundant — and
because it was actively harmful: sitting on top of the real `ItemSlot`s in document order (this
mod's own z-order convention) meant it intercepted hover too, so a display row stopped
highlighting on mouseover the moment the overlay shipped. With the real container no longer
truncating anything, vanilla's own count badge is correct on its own — `StorageTerminalCountOverlay`
served its purpose as a working-around-an-unknown-cause measure and is gone now that the actual
cause is fixed and named.

## 25. §24's fix landed, then the real request: make it behave like a sorted chest

With counts finally correct, the player's next report was the most complete one this whole feature
had gotten (translated): *abbreviate 4+ digit counts (e.g. "1k"); middle-click (creative pick-block)
wrongly also triggers a withdrawal; left-click should pick items up onto the cursor, not shove a
stack straight into the inventory; drag-and-drop depositing needs to work — pick an item up, hover
the terminal's grid, click to deposit, and hovering a mismatched item must do nothing; overall, the
whole thing should behave like an ordinary sorted chest.*

§21 had already tried the cursor-based approach once and reverted it (custom `setCarried()` calls
corrupting quick-craft state, PLAN.md rule 137) — but that attempt kept the display rows
`mayPlace=false`/`mayPickup=false` and routed every interaction through a hand-written `MOUSE_DOWN`
listener plus a bespoke `TerminalWithdrawPayload`. That design could never have produced free drag,
hover, or middle-click behavior, because none of vanilla's own click protocol ever ran for these
slots at all — every one of those bespoke listeners had to reimplement, one gesture at a time, what
a plain `Slot` already does.

**The real redesign**: make display rows plain, ordinary `Slot`s, and let `AbstractContainerMenu
#doClick`'s real vanilla protocol drive everything. Read directly off decompiled source
(`Slot#tryRemove`/`Slot#remove`, `Slot#safeInsert`/`Slot#setByPlayer`), a normal single click
reaches `Container#removeItem`/`Container#setItem` — the container's own real, safe methods —
never the direct-mutation shortcut `quickMoveStack`/`moveItemStackTo` (shift-click) uses. So:

- `StorageTerminalBlockEntity#removeItem(slot, amount)` on a display-row index now calls the
  existing `withdraw(itemId, amount)` (already clamped to both the item's real max stack size and
  the real available total, PLAN.md rules 130/139) and returns a real `ItemStack` of whatever was
  actually withdrawn.
- `StorageTerminalBlockEntity#setItem(slot, stack)` on a display-row index now computes how much is
  *new* relative to what that row already showed, and deposits exactly that delta through a new
  `depositReal(itemId, amount)` helper (shared with the input-slot absorption path) built on
  `TerminalView.depositPlan`.
- `StorageTerminalMenu#quickMoveStack` is the one remaining manual override, intercepting
  shift-click on display rows specifically and routing it through `withdraw` directly — the one
  path that still needs it, since `quickMoveStack`'s generic implementation is the unsafe one
  (PLAN.md rule 133).
- `StorageTerminalUi.addDisplaySlots` no longer registers a `MOUSE_DOWN` listener at all, and
  `TerminalWithdrawPayload` (and its `ModNetworking` registration) is deleted outright — nothing
  reads it anymore now that real single-click pickup/placement handles what it used to fake.

**What this buys back for free, simply by no longer standing in vanilla's way**: cursor-based
pickup and placement (real drag-and-drop, not a custom payload), hover highlighting, tooltips, and
— the specific bug reported — creative middle-click. `ContainerInput.CLONE` was always handled
entirely inside vanilla's own `doClick`, completely independent of any slot-level override; the
"double withdrawal" was never CLONE itself misbehaving, it was this mod's own now-deleted
`MOUSE_DOWN` listener firing *in addition to* it on the same click.

**A real aliasing bug found via a failing gametest, not manual play.** The first version of
`setItem`'s delta computation read `items.get(slot)` as "the value before this call" — but
`Slot#safeInsert`'s own real source fetches the slot's live item, **mutates it in place**
(`slotStack.grow(...)`), and only then calls `setItem` with that same object. `getItem(int slot)`
was handing back that same live reference, so the "previous" value and the incoming `stack` were
already identical by the time `setItem` ran, and every deposit onto an existing row silently did
nothing. A gametest performing the exact real sequence a click produces — `Slot#remove(10)`, then
`Slot#safeInsert` of that same stack back onto the same row — caught it immediately: the ledger
stayed at 20 instead of returning to 30. Fixed by making `StorageTerminalBlockEntity#getItem`
return `items.get(slot).copy()` for display-row indices, breaking the aliasing. Recorded as
PLAN.md rule 140.

**Mismatched-item protection verified, not just assumed.** The player specifically asked that
hovering a mismatched item over an occupied row must not take or add anything. Read directly off
`Slot#safeInsert`'s decompiled source: it computes a transferable amount before checking item
identity at all, but only ever actually merges through the `slotStack.isEmpty()` branch or the
`ItemStack.isSameItemSameComponents(...)` branch — a mismatched, non-empty target hits neither, so
the row is left untouched and the full input stack comes back exactly as given. A gametest
(`storageTerminalBrowsesWithdrawsAndDeposits`) now depositing `metal_billet` onto the still-occupied
`hull_plate` row asserts the full stack is refused and both items' real ledger totals are
unchanged, rather than trusting the source-reading alone.

**Explicitly deferred**: the 4+ digit count abbreviation ("1k" style). §22/§23's own overlay
mistake (a hand-drawn patch over the vanilla count badge broke hover highlighting) means any future
attempt needs either a dedicated `ItemSlot` subclass with its own complete renderer, or acceptance
of vanilla's unabridged number for now — not another overlay sitting on top of a real slot.

Full gate green: `compileJava`, `compileTestJava`, `test`, `runData`, `runGameTestServer` (617
gametests, same two pre-existing `kilagraph:*` failures only).

## 26. §25's deferred piece, closed: abbreviating large counts without a second rendering layer

§21-24's own scar (a hand-drawn overlay over the real `ItemSlot` breaking hover) had made "add a
dedicated `ItemSlot` subclass with its own complete renderer" sound like the only safe way to
shorten a 4+ digit count. Reading `GuiGraphicsExtractor` (rule 2) properly this time — not just
the one private method §22/§23 already knew about — showed that assumption was wrong:

```java
public void itemDecorations(Font font, ItemStack itemStack, int x, int y, @Nullable String countText) {
    ...
    this.itemCount(font, itemStack, x, y, countText);
    ...
}

private void itemCount(Font font, ItemStack itemStack, int x, int y, @Nullable String countText) {
    if (itemStack.getCount() != 1 || countText != null) {
        String amount = countText == null ? String.valueOf(itemStack.getCount()) : countText;
        this.text(font, amount, x + 19 - 2 - font.width(amount), y + 6 + 3, -1, true);
    }
}
```

Vanilla itself already threads an optional replacement string all the way through its own
count-drawing routine. LDLib2's `DrawerHelperClient#drawItemStack` — the method every `ItemSlot`
calls to paint its contents — just never uses it (`context.graphics.itemDecorations(font,
itemStack, x, y)`, the 4-arg overload, always `null`). Nothing needed building; something needed
calling correctly.

**The fix**: a small `CompactCountItemSlot` (a private `ItemSlot` subclass — LDLib2's own class is
`public`, not `final`, and `drawItemStack` is `protected`, specifically reusable this way) that
reproduces `DrawerHelperClient#drawItemStack`'s own two lines exactly, but computes the
`countText` argument as `itemStack.getCount() >= 1000 ? CompactCount.format(count) : null`
instead of hard-coding `null`. Same position, same drop shadow, same item bar/cooldown/NeoForge
item-decorator hook — the *only* thing that changes is which string gets handed to the font, for
rows whose real aggregate happens to be four digits or more. `StorageTerminalUi.addDisplaySlots`
now builds each display row as a `CompactCountItemSlot` instead of a plain `ItemSlot`; every other
screen's slots (built through the shared `GuiSlots.at(Slot, int, int)` helper) are untouched.

`CompactCount.format(int)` itself is a small, pure, fully unit-tested static method — `k`/`M`/`B`
suffixes, one decimal place only below `10` of whatever magnitude it lands on, no decimal above
that (`1000→"1k"`, `1500→"1.5k"`, `12_000→"12k"`, `999_000→"999k"`, `1_000_000→"1M"`,
`1_000_000_000→"1B"`). No Minecraft types anywhere in it, so `CompactCountTest` exercises every
boundary directly rather than only through a gametest that cannot render anything to look at.

**The rule** (PLAN.md rule 141): before reaching for a second rendering layer to patch a value
some other element already draws, check whether the real drawing call already exposes a way to
override just that value. A NeoForge "extractor" class is written to be reused piecemeal and
often already threads an optional override parameter through exactly the step that needs
replacing — an overlay-on-top is the right tool only once that check comes back empty.

Full gate green: `compileJava`, `compileTestJava`, `test` (including the new `CompactCountTest`),
`runData`, `runGameTestServer` (617 gametests, same two pre-existing `kilagraph:*` failures only).

**Still needs a human in `runClient`**: whether "1k"/"1.5M"-style text actually reads well at this
screen's real scale, and whether the threshold (four digits, matching the player's own wording)
feels right in practice.

## 27. The input slot itself was redundant — removed, not just hidden

§25 made every display row a real, ordinary `Slot`, and the player noticed the natural
consequence before anyone else did: *"why is there still a dedicated input slot if I only ever
put items in either by drag-and-drop or shift-click?"* Once a display row accepts real vanilla
placement, a separate "drop it here" slot has nothing left to do that a row itself doesn't already
do — dragging an item onto a matching or empty row deposits it (`Slot#safeInsert` → `setItem`), and
shift-clicking an item from the inventory reaches the same destination through LDLib2's own
generic `quickMoveStack` (`ModularUIContainerMenu#performQuickMoveStack`), which tries filled
slots first (merging into a matching row) and then empty ones (a brand new item type landing on
whichever row is currently blank) — both through `Slot#safeInsert` on the destination, the same
safe call single-click placement already uses.

**Removed, not just unregistered from the screen.** Leaving `INPUT_SLOT` wired up server-side
while only dropping its `ItemSlot` from the UI would have kept dead code (`absorbInput()`, its own
`tick()` call, the `slot == INPUT_SLOT` branches in `removeItem`/`removeItemNoUpdate`/`setItem`)
and a wasted container slot no player could reach. Instead:
- `FIRST_DISPLAY_SLOT` is now `0` and `CONTAINER_SIZE` is exactly `MAX_VISIBLE_ROWS` — every real
  slot is a display row, no offset to reason about.
- `absorbInput()` is gone; `tick()` just calls `refreshView()`.
- `isEmpty()`/`removeItemNoUpdate()`/`clearContent()` all reflect the honest truth that nothing is
  ever physically held here — `isEmpty()` is always `true`, `removeItemNoUpdate` always returns
  `ItemStack.EMPTY`, `clearContent()` is a no-op (the next `refreshView()` would recompute the same
  rows regardless).
- `StorageTerminalBody`'s own feed well and its extra divider are gone from the panel; the display
  grid now runs straight into one divider, then the player's own inventory — the panel shrank by
  the exact height that row used to occupy, not left as a blank gap.

**A brand new item type still has somewhere to land without an input slot**: whichever display
row is currently empty (there almost always is one, since 54 slots rarely all hold a distinct
item at once). `StorageTerminalBlockEntity#setItem`'s own delta logic already handled this case
correctly before this change (a deposit onto a still-empty row counts its whole incoming stack),
so nothing about the deposit logic itself needed to change — only the dedicated slot that used to
front it.

The gametest's own final deposit step now exercises exactly this: after the shift-click test
above empties `metal_billet`'s own row, that same row (now blank) receives 50 `iron_rod` via a
real `Slot#safeInsert` — the same call a drag-and-drop deposit onto an empty row produces — and
the ledger picks it up correctly.

Full gate green: `compileJava`, `compileTestJava`, `test`, `runData`, `runGameTestServer` (617
gametests, same two pre-existing `kilagraph:*` failures only).
