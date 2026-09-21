# Plan — The display: RAM you can see, not a shift register

> Re-read [PLAN.md](../PLAN.md) rules 1–63 before working from this, plus
> [wire-parts.md](wire-parts.md) (the parts tier and why a gate stopped being a block),
> [memory-chips.md](memory-chips.md) (§3 especially — the cross-part refresh limit this whole
> document turns on), [bus.md](bus.md) (Phase 4, which is what makes this affordable to wire), and
> [computer.md](computer.md) Phase 5 (the paragraph this expands, and partly corrects).

Status: **built and gametested, §2.5's own tiling claim now taught, not just claimed, and the old
block finally removed (§8).** `PartType.FRAMEBUFFER` (`"video_framebuffer"`) is exactly this
design — reusing `RAM`'s pad layout and `MemoryLogic` whole, see §6 for the mutation table.

**§7 (2026-09-10): the player asked for exactly §2.5's own claim, and it needed teaching, not
code.** Reported as *"displays should be able to merge into one larger screen"* — investigated
before building anything, because the obvious reading (extend the old `DisplayBlock`'s own
merge-detection cosmetics, `DisplayBlockRenderer.isMatchingDisplay`) would have been real
engineering spent on the block this document already argues should be removed. The actual answer
was already written in §2.5: tiling multiple framebuffers needs no engine code at all, and the one
real gap it named — a decoder so one address bus spans several tiles — is explicitly "a `PLATE` a
player can build today out of gates, not engine work." Checked directly against `ramPads()`: every
edge of the twelve-by-twelve housing carries real pads (`we`, `clk`, address, both data ports), so
a *rendering* fix that widened the eight-by-eight matrix toward a neighbouring tile would cover a
real connection point on whichever edge it grew into — confirming the intended picture is a real
tiled mosaic (bezels included, like an actual video wall), not a borderless merge, and that this
document's own "two 8×8 tiles making a 16×8 picture" wording already said so. So nothing in the
engine needed to change; what was missing was that no codex page taught the pattern at all —
`codex/electrical/framebuffers.md`/`.ru.md` now do, including a real, correct two-gate decoder
(`NOT` + two `AND`, gating the shared `we` per tile off one extra address line) using only parts
that already ship.

**§8 (2026-09-10, same session): the old block itself, actually removed.** `block/DisplayBlock.java`
+ `DisplayBlockEntity` + `DisplayBlockRenderer` — the 8-terminal block §1.3 already argued
against, confirmed genuinely unreachable in play (zero `CraftingTree` source, flagged rather than
given an invented recipe) — are gone: the classes, the registry entries (`ModBlocks`, `ModItems`,
`ModBlockEntities`), the renderer registration, every datagen site (lang EN/RU, loot, model,
creative tab), the hand-authored model and its three textures, and the now-stale test exemptions
that named it (`ArchitectureRulesTest.EXEMPT_FROM_READOUT`, `NoDeadEndsTest`'s unreachable-item
list, `JeiCoverageTest.DELIBERATELY_BARE`). `PartType.FRAMEBUFFER` was already the real, reachable
screen; nothing in this pass changed how it works. Full gate green afterward (`compileJava`,
`test`, `runData` — three stale generated files correctly swept, `runGameTestServer`).

Asked for, in the player's own words: *"хочу пушнуть прям в процесор и графику дисплеи
видеокарты"*.

---

## 1. The plan said "shift register." The arithmetic says no.

[computer.md](computer.md) Phase 5 and the earlier parts plan both scoped this as *"a serial
shift-register protocol, 2–3 lines instead of eight raw address terminals — a real 74HC595/MAX7219
shape, which is what a player would actually reach for."*

That was the right instinct about **real hardware** and the wrong answer for **this** hardware, and
the reason is one number.

### 1.1 A serial protocol costs 250 ms per bit here

`WireTicker.REFRESH_TICKS = 5`, so parts exchange one pad-state per **four times a second**, and
[memory-chips.md](memory-chips.md) §3 already established that no internal-stepping trick crosses
between two parts. So one clock pulse into a shift register moves exactly one bit, and costs a
refresh:

| Protocol | Bits per refresh | Refreshes for one 8×8 frame | Wall-clock |
|---|---|---|---|
| Serial shift register (`DATA`+`CLK`) | 1 | 64 | **16 s** |
| The existing block's direct addressing | 1 | 64 | **16 s** |
| 4-bit addressed nibble (this design) | 4 | 16 | 4 s |
| …but a *partial* update (one nibble) | 4 | 1 | **0.25 s** |

**Sixteen seconds to draw one frame is not a display.** A real 74HC595 shifts at megahertz, so
trading time for pins is free; here the trade is catastrophic, because time is the scarce thing and
pins are merely awkward. Copying the shape of the real chip without checking its own trade-off
against this mod's clock would have shipped a part that is authentic and useless.

### 1.2 And Phase 4 already removed the reason serial was attractive

The whole case for a serial protocol was *"eight raw terminals is too many to wire."* That was true
when every line was a separate hand-routed run. [bus.md](bus.md) shipped 4- and 8-lane ribbons that
land on a chip's pad row in **one gesture**, so a parallel port is now cheaper to wire than a serial
one is to drive. The constraint that motivated the design was removed by the phase before it — which
is exactly the order [computer.md](computer.md) §3 argued for, and this is the first place that
ordering pays off visibly.

### 1.3 The existing block was never finished, and this is the evidence

`DisplayBlock` publishes `x0`,`x1`,`y0`,`y1` — two bits each, so x ∈ 0..3 and y ∈ 0..3 — and
`DisplayBlockEntity` indexes `y * 8 + x` into an **8×8** grid. Direct addressing therefore reaches
sixteen of the sixty-four pixels, scattered in four broken rows, and *the block's own javadoc says
so in passing*: "Address bits for X (0 to 3 within block)." Nothing tested it, so nothing said.

That is not the reason to replace it — the form factor is (§2.1) — but it is the reason not to
treat the block as a working thing being upgraded.

## 2. What this is: a RAM chip whose contents are visible

### 2.1 A part, not a block — the same argument gates already won

`wire-parts.md`'s opening still applies verbatim: a component a metre on a side says the scale is
decoration, two of them side by side leave nowhere for the wire between them, and it cannot be
buried in a wall the way the whole tier promises. A screen is not exempt.

### 2.2 The interface is `RAM`'s interface, unchanged, and that is the whole design

The addressed-nibble port §1.1 arrives at — four data lines, four address lines, a write-enable and
a clock, writing 4 bits of a 64-bit store on a rising edge — **is character-for-character the
interface [memory-chips.md](memory-chips.md) already built.**

So this part does not get a protocol of its own. It *is* a `RAM` chip, with one difference: it draws
its sixty-four bits on its own face instead of only answering them on `q0`–`q3`.

| | `RAM` | `FRAMEBUFFER` |
|---|---|---|
| Pads | `a0`–`a3`, `d0`–`d3`, `q0`–`q3`, `we`, `clk` | identical |
| Store | one `long`, 16 cells × 4 bits | identical |
| Write | edge-triggered, gated by `we` | identical |
| Read | `q0`–`q3` shows the addressed cell | identical |
| **And also** | — | **all 64 bits are drawn as an 8×8 matrix** |

**This is memory-mapped video, which is what a real framebuffer actually is.** A VGA or CGA card is
a region of RAM the video hardware scans out; it is not a chip you send drawing commands to. So the
faithful answer and the simple answer are the same one here, which is the sign the shape is right.

Three things fall out for free:

- **Nothing new to learn.** A player who can drive `RAM` can drive the screen, and the JEI page can
  say exactly that in one line instead of teaching a second protocol.
- **`MemoryLogic` is reused unchanged** — one implementation, one set of tests, one edge-detection
  rule. No second place for the level-versus-edge mistake (rule 63) to be made again.
- **The client already has the pixels.** `WirePart.memory` has been persisted *and stream-synced*
  since Phase 3 (`WireChunk.STREAM_CODEC` writes the `long`), so the renderer can draw VRAM with
  **zero new networking**. A display whose state could not be read off the record could not be drawn
  at all (`PartRenderer`'s own standing rule); this one already can.

### 2.3 Bit layout: an address is a half-row

Pixel *(x, y)* is bit `y * 8 + x` — the layout `DisplayBlockEntity.pixelAt` already uses, kept so the
old block and the new part cannot disagree about what a picture looks like.

`MemoryLogic` puts cell *N* at bits `4N..4N+3`, so:

```
cell 2y     = row y, pixels x = 0..3   (left half)
cell 2y + 1 = row y, pixels x = 4..7   (right half)
```

**Sixteen cells is eight rows of two halves**, which is a mental model a player can hold: *the
address picks a half-row, the data is its four pixels.* Not a coincidence to be discovered — it is
why 8×8 and 16×4 are the right pair of numbers, and it should be stated on the JEI page.

### 2.4 Monochrome, and one `long`, deliberately

One bit per pixel. Colour would mean either more bits per pixel (a 64-pixel screen no longer fits a
`long`, and every part in this tier stores exactly one) or a second store — and a monochrome LED
matrix is the real part this is, not a compromise standing in for a colour one. Named here so that
"add colour" is recognisable later as a real extension with a real cost, rather than an oversight.

### 2.5 Bigger screens are more parts, and that needs no code at all

Two framebuffers mounted side by side are two 8×8 tiles making a 16×8 picture, wired from the same
address bus with different `we` lines — which is precisely how real panels are tiled, and how the
old block's javadoc *claimed* multi-block monitors worked. It falls out of parts being parts. The
one thing worth building for it later is a decoder so one address space spans several tiles; that is
a `PLATE` a player can build today out of gates, not engine work.

## 3. The honest limits

- **A full 64-pixel redraw takes sixteen refreshes — about four seconds.** Partial updates are one
  refresh (0.25 s), which is the common case: a counter's value, a bar, a changed row. This is a
  slow terminal, not a monitor, and the JEI page should say so rather than let a player discover it.
- **No double buffering.** You watch a full redraw fill in, nibble by nibble. A real `595` solves
  this with a latch pin, and adding one here is a real, small extension — a pad and a second `long`.
  Not built now because the common case is a partial update, where a latch buys nothing.
- **The display cannot scan an external RAM chip**, and this is the one thing in
  [computer.md](computer.md) Phase 5 that is genuinely out of reach: *"a part that reads a region of
  RAM and draws it."* Moving 64 bits between two parts in one refresh would need 64 input pads, and a
  12×12 housing has room for about sixteen. A real GPU reads its VRAM over a dedicated 128-bit local
  bus precisely because you cannot do it over a general-purpose one — and this mod's wire layer is a
  general-purpose one, one bit per pad per refresh, by design. **So the framebuffer holds its own
  VRAM instead of scanning somebody else's**, which is the same answer real integrated graphics
  gives. Named rather than left as a gap someone re-discovers.
- **It is 8×8.** That is a scoreboard, an icon, a waveform, or one glyph — not a text console. Tiling
  (§2.5) is the answer, and a 2×2 array of these is 16×16, which is a character cell you could
  actually draw letters in.

## 4. What gets built

A new `PartType.FRAMEBUFFER` (`"video_framebuffer"`), 12×12, with `RAM`'s own pad layout, plus:

1. **`PartType.ramPads()` shared** between `RAM` and `FRAMEBUFFER` rather than copied — one pad
   order, so `MemoryLogic`'s index convention cannot drift between the two parts that use it.
2. **`WireTicker.refresh`'s `RAM` branch widened** to cover both types. It already special-cases
   `PartType.RAM`; this becomes the two memory-backed types, and everything else is untouched.
3. **`PartRenderer` draws the matrix**: the interior 8×8 of the housing (u,v ∈ [2,9]) reads
   `part.memory()` bit `y*8+x`, lit pixels bright against a dark panel. The pads sit on the border
   ring (u or v ∈ {0, 11}) so nothing collides — verified against `ramPads()`'s own coordinates.
4. The rule-20 registration set, every site: recipe, tier, JEI usage note, `en_us` + `ru_ru`,
   texture, `NoDeadEndsTest` terminal, `WireReadout` state line, creative tab.

**The existing `DisplayBlock` is left alone in this pass.** Removing it would break any world that
has one placed, and its replacement wants to prove itself first; it should be marked superseded on
its JEI page and removed in a later pass once the part has shipped. Its addressing bug (§1.3) is
*not* worth fixing in the meantime — that is work spent on a part being replaced.

## 5. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | a freshly placed panel (all pixels dark); one nibble written at address 0; one at address 15; every one of the sixteen addresses written to a distinct value and read back; the same address written twice, second value winning; a write with `we` low (must not appear on screen); `clk` held high while the data lines change (must not write a second time); every pixel lit; every pixel lit then one nibble cleared |
| **Player behaviours** | wires a switch bank to address and data and draws a shape by hand, one nibble at a time; wires a running counter's output into the address lines and watches `q0`–`q3` follow the picture with no clock at all; lands a 4-lane ribbon on `d0`–`d3` and another on `a0`–`a3` in two gestures and drives it from a plate; mounts two panels side by side and confirms each shows only its own tile |
| **World events** | a chunk saves and reloads with a picture on the screen — a display that forgets on reload is a display nobody will use for anything; a chunk unloads mid-write (the pre-edge `held` bit must survive too, or the next refresh misfires an edge that never happened); the part is mined and re-placed (a fresh panel, dark — VRAM does not ride the item) |
| **Expected** | pixel *(x,y)* is lit exactly when bit `y*8+x` of `memory` is set; address *N* addresses bits `4N..4N+3` and nothing else; a write only takes on a real rising edge with `we` live; `q0`–`q3` always reads back the addressed nibble of what is actually on screen; contents survive save/reload bit for bit; two panels never share a pixel |

**The row that matters most:** *what is on the screen must be what is in `memory`, at every one of
the sixty-four positions.* This is the whole part. A test that lights one nibble and checks "some
pixels are on" would pass on a transposed layout, an off-by-one address decode, or a renderer
reading `outputs()` (four bits) instead of `memory()` (sixty-four) — all three of which are bugs a
player would see as *the picture is wrong* and be unable to describe further. So the assertion is
per-pixel over the whole grid, against a hand-computed expectation, not a spot check.

**The second:** *the renderer must read `memory`, not `outputs`.* `outputs()` is the addressed
nibble — four bits that change as the address line sweeps. A renderer wired to it would draw a
screen that flickers with whatever the address bus is doing, which looks like a hardware fault and
is a one-word mistake to make. `PartRenderer` is client-side and cannot be reached by a gametest
directly, so this is checked by asserting the *function that decides a pixel* — extracted as a
Minecraft-free helper so it can be — rather than by screenshotting.

### Mutations planned (rule 12 — a test never seen failing is unverified)

| Mutation | Must go red |
|---|---|
| Bit layout transposed (`x * 8 + y` instead of `y * 8 + x`) | the per-pixel grid assertion, on any non-symmetric picture |
| Address decode off by one nibble | the sixteen-distinct-addresses test, and the "address picks a half-row" mapping test |
| The pixel function reads `outputs()` instead of `memory()` | the per-pixel assertion for every pixel outside the currently addressed nibble |
| The pixel function reads bit `index` rather than `index` of the *stored* long (e.g. drops the `>>>`) | the same |
| `FRAMEBUFFER` omitted from `WireTicker`'s memory-backed branch | every write test — nothing ever lands |
| `FRAMEBUFFER` falls through to `PartType.evaluate`'s `default` gate branch | a placement test — a part with no `Gate` takes the server down, which is exactly the crash `FUSE`/`BREAKER`'s own explicit case was added to stop |
| Write made level-sensitive (no edge check) | the clk-held-high-while-data-changes case |
| `memory` not persisted for this type | the save/reload scenario |
| The 8×8 matrix drawn over the pad ring (interior bounds widened to [1,10]) | a coverage assertion that no drawn pixel coincides with any pad of `ramPads()` |

## 6. Mutations run

Built as `PartType.FRAMEBUFFER` (reusing `RAM`'s pad layout and `MemoryLogic` whole),
`MemoryLogic.pixelAt` (the pure bit-to-pixel function, Minecraft-free), `PartRenderer`'s
`isScreenPixel`/`SCREEN_LIT`/`SCREEN_DARK` (the actual housing draw), `MemoryLogicTest` (six
Minecraft-free unit tests on `pixelAt`), and two gametests —
`scenario_a_framebuffer_shows_exactly_what_was_written` (writes four cells, checks all 64 pixels,
then proves the edge-trigger the same way `aRamChipWritesOnlyOnTheRisingEdge` already did) and
`scenario_two_framebuffers_never_share_a_pixel`.

| Mutation | Went red |
|---|---|
| Bit layout transposed (`x * 8 + y` instead of `y * 8 + x`) | Every `MemoryLogicTest` case building on a real bit pattern (`eachBitLightsExactlyOnePixelAndNoOther`, `cellTwoYIsTheLeftHalfOfRowYAndTheNextCellIsTheRightHalf`) — at the Minecraft-free layer, before a gametest is even needed. |
| Write address decode off by one nibble (`(address + 1) % 16` in `MemoryLogic.evaluate`) | All three write-exercising gametests at once: both new framebuffer scenarios *and* the pre-existing `aRamChipWritesOnlyOnTheRisingEdge` — confirming this is genuinely shared code, not a copy that could drift. |
| `FRAMEBUFFER` omitted from `WireTicker`'s memory-backed branch | Exactly the two framebuffer gametests, nothing else — the write silently never lands, read back as a permanently dark screen. |
| `FRAMEBUFFER` falls through to `PartType.evaluate`'s gate `default` branch (`case RAM ->` alone, no `FRAMEBUFFER`) | **Not the gametest layer** — caught by `PartTypeTest.everyPartCanBeEvaluated()`, a Minecraft-free loop over every `PartType` calling `evaluate()`, with a `NullPointerException` on `FRAMEBUFFER`'s null `gate` field. Worth naming precisely: my first pass checked only `runGameTestServer` for this one and it passed, because nothing in the gametest suite happens to call `PartType.evaluate()` on a live framebuffer (`WireTicker`'s own memory branch calls `MemoryLogic.evaluate` directly, never `PartType.evaluate`) — the mutation is real and does crash the server the instant anything reads the part's pad through `PartLogic.evaluate` (an upstream gate, `driving()`, the wrench), just not through either of these two scenarios. The Minecraft-free test is what actually proves it, and proves it faster. |
| Write made level-sensitive (`clockNowHigh` alone, dropping the `!clockWasHigh` term) | Both `aRamChipWritesOnlyOnTheRisingEdge` and, after a real bug in this design's own test was found and fixed (below), `aFramebufferShowsExactlyWhatWasWritten`. |

**A bug in the test itself, caught by running its own planned mutation — kept rather than
smoothed over:** the first version of the framebuffer scenario's edge-trigger check changed the
data lines and asserted nothing had changed, *without ever holding `clk` closed first* —
`writeCellSequence`, the helper the four setup writes share, always leaves `clk` and `we` open
behind it once it returns, so the "tamper while held high" step was tampering while `clk` was
already low. The level-sensitive mutation above did not turn this test red on the first attempt
because of that, not because the design was sound. Fixed by giving the check its own real edge — a
genuine write to cell 0, confirmed on screen, *then* the data lines changed with `clk` still closed
— after which the same mutation was re-run and did fail exactly this scenario. The false negative
existed for one edit; it is recorded here rather than left implicit, the same discipline
`computer.md`'s own mutation log already keeps.

**Verified by inspection, not by an automated test, and why:** the interior 8×8 matrix
(`SCREEN_MARGIN = 2`, `u,v ∈ [2,9]`) never colliding with any of `ramPads()`'s fourteen pads (all at
`u`/`v` 0 or 11) — `PartRenderer` imports `PoseStack`/`SubmitNodeCollector` at the top of the file,
so the class cannot be loaded outside a running client at all, the same limit `isDieDot`'s own
pad-freedom claim was already resting on unverified by a test. And `memory` surviving a save/reload
for this type specifically — `WirePart`'s codec does not discriminate by `PartType` for that field,
so there is nothing for a `FRAMEBUFFER`-specific mutation to target that RAM's own Phase 3 codec
work did not already cover identically.
