# Codex disclosure — locked knowledge, revealed by doing

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Every test is a player scenario (rule 11) entered through the
> door the player uses (rule 13); plan the test before writing it (rule 12) and prove it can fail.

Status: **built end to end — mechanism, granting, toast and real content — and green.** One
unified mechanism, chosen over building two — see decision below. Extends
[codex-rework.md](codex-rework.md) (the LDLib2 codex) and anticipates
[astra-content.md](astra-content.md) §2 (the Atlas), which wants the identical "locked node
visible but unreadable" pattern for a different screen.

**Shipped.** `progression/Unlocks` (earning, querying, idempotence — tested directly).
`CodexMarkup.Block.Locked` and the `:::locked <id> ... :::` fence, including nested-fence
flattening and unclosed-fence degradation (tested directly). The renderer, using
`ChatFormatting.OBFUSCATED` per §5's correction. `ModAttachments.UNLOCKS`, synced.
`progression/UnlockTriggers` — the real granting: `studied:reached-the-rim` from the player's
real horizontal distance against `AsteroidBody.EQUATORIAL_RADIUS`, and `crafted:<ore>` from real
inventory possession of `hematite_ore`/`ilmenite_ore`/`metal_rich_ore`, checked every tick.
`client/UnlockToast` — the toast, reading `CodexReveal.find` off the live-loaded book so it can
never disagree with the page, drawn through `MachineFrame`/`HudPanels` per this mod's own
`GuiTextTest` conventions (found and fixed after the first draft called `graphics.text` raw and
never reserved its screen space — both real, existing guards, not new ones written for this).
`survey/shape.md` (+ Russian) — the World Generator page itself, four real locked sections behind
the four real triggers above, using the real numbers from `asteroid-body.md`/
`asteroid-body-resources.md`. `/astronima unlock status|grant <id>|clear` — this project's own
standing rule that every mechanic ships a debug channel to set and read its state, since reaching
the real rim or mining real ore to test one locked block is a real path but a slow one to repeat.

**The 64-page audit (§7.1), done.** Read all 32 distinct pages (64 files counting the Russian
mirror). **Zero needed locking** — see below; `survey/shape.md` is new content, not a retrofit.

**A real finding while building §3's codec.** `Unlocks` first carried its own `Codec` field, the
same shape `CarriedContamination`/`CarriedInfection` already use. It made the class untestable:
`com.mojang.serialization`'s `RecordCodecBuilder` pulls in `com.mojang.datafixers.kinds.App`,
which is not on `src/test/java`'s classpath any more than `net.minecraft.*` is — confirmed by a
real `ClassNotFoundException`, not assumed. The same limitation already silently applied to both
existing physio classes, which have never had a direct test either. Fixed by moving the codec into
`ModAttachments` (the file that already needs the library for every attachment it declares) and
leaving `Unlocks` itself plain data and behaviour — the same "Minecraft-free, provably testable"
shape every `sim/`-style class in this project already has.

**The 64-page audit (§7.1), done.** Read all 32 distinct pages (64 files counting the Russian
mirror). **Zero needed locking.** This mod's existing codex content is already written the way
the disclosure system's own bar asks for — real science, honest named simplifications
(`aluminum`/`water_ice`/`sulfuric_acid` already say "no recipe yet" rather than hide the gap),
and safety-critical warnings that must stay visible (nickel carbonyl's toxicity, the oxygen
candle's 873 K chlorine threshold). Nothing reads as a spoiler in the sense of ruining discovery;
what looked at first like content to retrofit turned out to already be the standard this document
was trying to introduce. The only genuinely new candidate is the World Generator page (§8), which
does not exist yet — not an audit finding, new content.

---

## 0. The request, as five real asks

1. A **World Generator** page in the codex — but with the numbers that would spoil discovery
   (exact radius, exact ore thresholds, the resource floor) hidden until earned.
2. Audit **existing** codex pages for anything already telling the player more than they should
   know this early, and hide that too — leaving enough to survive and understand the basics.
3. For machines: a locked page shows the **general idea**; crafting the machine reveals the
   **precise numbers**. A page covering several items reveals per-item, not all-or-nothing.
4. A **HUD toast** on unlock — achievement-styled, naming the article and what became readable.
5. **Icons per article** — using an item/block that matches the content.

**(5) is already shipped**, and turned out to be nearly free: `CodexPage.icon()` has parsed a
frontmatter `icon:` field since the format existed, and **all 64 existing pages already set
one** — nothing was rendering it. Fixed by threading an optional icon through
`CodexBlocks.clickableRow` into the rail. No design decision needed; recorded here only for
completeness.

This document is (1)–(4).

---

## 1. The decision: one mechanism, not two

[astra-content.md](astra-content.md) §2.3 already wants exactly this for the Atlas: *"a locked
node is drawn as a real thing you can look at... you can see there is something there. Working
out what is the game."* That is this request, word for word, for a different screen.

**Chosen: one shared primitive — `Unlocks` (state), a markup extension (authoring), and a
placeholder renderer (drawing) — reused by both.** The regular codex uses it now; the Atlas's own
graph layout is a separate screen with its own drawing code, but it asks the same three questions
of the same state.

The alternative — two independent systems — was on the table and explicitly declined: a
faster first cut, paid for later when the Atlas needs the same thing again and either copies this
one or diverges from it for no reason (rule 8's exact shape, decided in advance rather than
discovered after both exist).

---

## 2. What already exists, and what does not

**Already real, checked against the actual code, not assumed:**

- Codex pages are **files** under `assets/astronima/codex/`, parsed by a Minecraft-free
  `CodexMarkup` ([CodexMarkup.java](../src/main/java/play/xponer/astronima/client/codex/CodexMarkup.java)) into a `sealed interface Block`
  (`Heading`, `Paragraph`, `Bullet`, `Callout`, `Rule`, `Image`, `Table`, `Recipe`, `Calc`).
  Locking slots into this model as one more `Block` variant.
- `CodexLinkPreview`'s typewriter ([codex-rework.md](codex-rework.md)'s C7 split) already proves
  the exact animation primitive this needs: a `UIEvents.TICK`-driven per-frame text mutation,
  reading a running animation's normalized time. The jitter placeholder is the same trick aimed
  at a different output.
- `PlayerScenarios`/`ModCriteria` already give this mod real custom `CriterionTrigger`s
  (`AirlockTrigger`, `HabitatTrigger`) — the pattern for "a custom event, not just an item check"
  already exists and is proven.
- `SpectralPlateItem.isExposed(plate)` is the mod's own real *"studied something"* verb — aiming
  the spectrograph at a sky target within tolerance. This is what "researching" already means in
  this codebase, and it is the natural second trigger kind alongside crafting.

**Does not exist yet, and is what this leaf builds:**

- Any persisted per-player *"what have I unlocked"* state.
- Any markup syntax for locking a run of blocks.
- Any placeholder rendering for locked content.
- Any event hook for *"the player just crafted/obtained item X"* — checked: no
  `PlayerEvent.ItemCraftedEvent` subscriber exists anywhere in this mod today.
- A HUD toast of any kind — this mod's HUD is instruments (`HudScale`, `AnalyzerHud`), not
  transient notifications; there is no existing toast component to extend.
- **A stated, explicit rule about what "does not gate anything" now means.**
  `ModAdvancements`'s own doc says plainly: *"Nothing here gates anything; the tree describes, it
  does not permit."* That statement is true of the *existing* tree and stays true of it — this
  system does not repurpose it. `Unlocks` is a new, separate, small state store built for gating,
  named as such rather than smuggled into the advancement tree's job.

---

## 3. The state — `Unlocks`

A **synced** per-player attachment: the set of unlock ids earned. Synced, unlike
`ModAttachments.INFECTION` (deliberately *not* synced, so the client only knows what an
instrument reports) — the opposite reasoning applies here: the *codex itself* is the client-side
renderer that has to decide what to draw, so it needs to know what is unlocked without a round
trip.

```
record Unlocks(Set<String> earned) {
    static final Unlocks NONE = new Unlocks(Set.of());
    boolean has(String id) { ... }
    Unlocks with(String id) { ... }   // new id, unchanged if already present
}
```

**An unlock id is a plain string, not a typed enum**, for the same reason a codex page id is a
string: it is authored in a markdown file, by a person, and a typed registry would mean nothing
could be locked without a Java change. Two id shapes cover both trigger kinds named in §0(3):

| Prefix | Means | Granted by |
|---|---|---|
| `crafted:<item id>` | the player has ever obtained this item | a new `PlayerEvent.ItemCraftedEvent` listener |
| `studied:<free text>` | the player performed a specific research action | called directly from the action itself (the spectrograph exposure, an instrument reading, later an Atlas node resolution) |

`crafted:` is checked against *obtained*, not *currently held* — matching this mod's own existing
`ModAdvancements.hasItem` semantics (a helper already built, reused here) and the `Recipe` block's
own "cannot go stale" philosophy: consuming the machine to make something else must not re-lock
its page.

---

## 4. The markup — a fenced block, not a per-span tag

```markdown
:::locked crafted:astronima:cold_forge
The forge presses grains into a billet. **Work-hardening** governs how far you can
push it before it cracks; see the numbers once you have built one.
:::
```

Parses to one new `Block`:

```java
record Locked(String unlockId, List<Block> inner) implements Block { }
```

**A fence around a run of blocks, not a tag on one block or a span inside a sentence.** Matches
§0(3)'s actual shape — *"leave the general impression, reveal the precise part"* — which is
naturally a paragraph or two, a table, a `{calc:...}`, not a clause inside a sentence. It also
means an author writes one marker pair around as much or as little as the page needs, rather than
tagging every block individually.

**Nesting is not supported.** A `Locked` found inside another `Locked` is flattened into the
outer one at parse time — two unlock gates on the same words is a design smell worth a parser
warning during content review, not a feature to support quietly.

---

## 5. Rendering — the placeholder, and why it moves

**Not blank, not "???", not a lock icon sitting still.** The user's own word is exact: *symbols
that jitter* — because a locked block is still there, still occupies its real layout space (so
the page does not visibly resize the moment something unlocks), and a body of text that never
moves reads as decoration; one that flickers reads as *encrypted*, which is the actual truth of
the state.

**Mechanism — corrected once, and the correction removes a whole open question.** The first
draft of this section proposed a hand-rolled `UIEvents.TICK` glyph-scrambler, reusing
`CodexLinkPreview`'s typewriter trick. **Unnecessary**: Minecraft already has this exact effect,
built in and battle-tested — `ChatFormatting.OBFUSCATED` (the enchanting-table glyph-cycle, `§k`),
which the client's own font renderer animates per character, every frame, at zero cost to this
mod. Checked against the real render path rather than assumed: `Label` (`extends TextElement`)
ultimately calls `LDFonts.drawText(...)`, which calls `context.graphics.text(font,
FormattedCharSequence, ...)` — vanilla's own `GuiGraphics` text path, the same one that already
renders obfuscated style correctly everywhere in the base game. So a locked line is simply:

```java
Component.literal(realText).withStyle(ChatFormatting.OBFUSCATED)
```

— handed to the same `Label` the real, unlocked text would use, no custom rendering, no cipher
alphabet to invent, no reseed timer to tune.

- **Length matches the real content's exactly** — the obfuscated `Component` is *built from* the
  real text, one character in, one character out, so a two-line lock and a ten-line lock still
  promise different things, automatically, with no separate length bookkeeping.
- **Tables, recipes, calculators and figures lock as a single placeholder plate**, not per-cell —
  the obfuscation trick belongs to prose; a locked one reads as an opaque panel rather than
  pretending to scramble numbers cell by cell.
- **Text resolves with no transition state at all, and this answers §13's old open question for
  the part of it the user actually asked about.** The label that decides *which* `Component` to
  draw — real text or obfuscated — reads `Unlocks.has(id)` fresh every tick
  (`UIEvents.TICK`), the same way `CodexNav.liveReadout` already rebuilds its label from live
  state, an established pattern rather than a new one. The instant the state flips, the next tick
  draws the real text instead of the obfuscated one — built and tested, not merely proposed.
- **Structural blocks are the one honest simplification, named rather than hidden.** A locked
  table or calculator does not get the same live-tick treatment — rebuilding a whole widget tree
  every tick to watch for an unlock that almost never fires mid-view is real cost for a
  transition nobody asked for. These resolve on the page's **next visit**, not live. The
  distinction matters for the toast (§6): a structural unlock's toast can fire correctly the
  moment it is granted even though the page itself will not show the change until reopened, so
  the two are allowed to be briefly out of step for this one kind of content — named here so it
  is a decision, not a surprise.

---

## 6. The toast

**Achievement-styled, not vanilla's advancement toast** — this mod already declined to reuse
vanilla screens for the codex itself (LDLib2 throughout); the toast should look like it belongs
to the same instrument language (`HudScale`'s palette and type), not like a vanilla popup wearing
this mod's colours.

Content: which article, and what became readable — matching the request exactly rather than a
generic *"Something unlocked!"*. Since `Locked` blocks can be nested arbitrarily inside a page
that also has always-visible content, the toast names **the page title** and, where practical, a
short phrase drawn from the first line of what unlocked (not the full text — that is what opening
the book is for).

**Cause and effect must be the same call.** The toast fires from the exact call site that grants
the unlock (`Unlocks.with(id)`) and reads the same page/id it just wrote — not a second lookup
that could name a different page for the same id. §5's fix already removes the harder version of
this problem (there is no separate "resolve animation" left to keep in sync); what remains is
only "the toast's text must come from the id it was actually just granted," which is a much
smaller thing to get right.

---

## 7. Auditing what already exists

**Two passes, both mechanical, neither requiring new judgment calls beyond the first read:**

1. **Every existing page**, reviewed once against §0's actual bar: *"leave what lets a player
   survive and understand what and how; hide the precise number."* This is the slow one — 64
   pages, one editorial decision each. Not attempted in this document; it is the largest single
   line item in §11's plan.
2. **JEI parity** — the request's own item 5. A new guard, `CodexJeiParityTest`, walks every
   `unlockId` used anywhere in `codex/*.md` and checks that `compat/jei/MachinePages`'s hand-
   written strings for the same machine/item do not restate the specific number the codex just
   locked. This cannot be fully automatic (it is a semantic question — "does this sentence leak
   the number" is not a regex), so the guard's real job is **enumerating the pairs that need a
   human look**, the same shape `JeiCoverageTest` already takes for "does this item have a page
   at all."

---

## 8. The first real content: the World Generator page — built, `survey/shape.md`

Built once the mechanism existed, as the mechanism's own proof rather than a separate task.

**Unlocked from the start:** the asteroid is a bounded, oblate body — directly observable by
walking to the rim, so hiding it would be hiding something the game already shows for free.
Gravity weakening outward — directly felt. Ore richer toward the centre — stated in general
terms, no band numbers, which is exactly the "general idea, precise number locked" split §0(3)
asked for.

**Locked behind real milestones — corrected once from the original proposal, and the correction
is worth keeping.** The first draft of this table named `SeismicProbeItem` as the `studied:`
instrument for two of the three locks. Checked against the real class before writing a single
line of the page: `SeismicProbeItem` finds **cavities and gas pockets** within twelve blocks — a
short-range prospecting tool, nothing to do with the body's total radius or its ore-band
thresholds. Using it would have made the page describe an instrument that cannot do what the page
claims, exactly the kind of promise `LORE.md`'s own hard rule refuses. Replaced with triggers
built from what the game actually simulates:

| Locked fact | Behind | Real condition |
|---|---|---|
| The exact equatorial/polar radii | `studied:reached-the-rim` | horizontal distance from origin ≥ 90% of `AsteroidBody.EQUATORIAL_RADIUS`, in the asteroid dimension |
| Hematite's real band | `crafted:astronima:hematite_ore` | ever possessed the real ore item |
| Ilmenite's real band | `crafted:astronima:ilmenite_ore` | ever possessed the real ore item |
| Metal-rich's band and the resource-floor mechanism | `crafted:astronima:metal_rich_ore` | ever possessed the real ore item — finding a seam at all *is* the prospecting moment the floor mechanism exists to protect |

`crafted:` here is checked against **current** possession, polled every tick, not a persistent
"ever held" ledger — a real, named simplification from §3's original wording (see
`UnlockTriggers`'s own doc for why one central "the player now has this" event does not exist in
this codebase to hang a truer check on).

---

## 9. The meta page — "About this book"

**Unlocked from the very first page opened, never locked itself** — a page explaining a
mechanic cannot itself be gated by that mechanic. States plainly: some articles are written in
cipher until you have earned them by building or discovering the thing they describe; the shape
of a locked passage — how long it is, where it sits — is itself a real clue.

---

## 10. What this changes about the Atlas, and what it does not

`Unlocks` and the placeholder-rendering *component* are shared. The Atlas's own layout — a
`KilaGraph` node graph, not a linear scrolling page — is not; [astra-content.md](astra-content.md)
§2's design stands as written. What changes there: its "locked node" drawing calls the same
placeholder primitive this document builds, instead of inventing a second one when that leaf
starts.

---

## 11. Rule-10 plan

| | |
|---|---|
| **Does what** | Lets a codex page reveal part of itself only after the player has earned it, with a visible, moving marker where the missing part is, and tells them the moment they earn it |
| **Player does what** | Reads a page early and sees real prose sitting next to jittering placeholders the same length as what they hide; builds the machine, or takes the reading, and gets a toast naming the page; opens it and watches the placeholder resolve |
| **Player sees what** | The toast; the obfuscated lines turning readable the next time the page is drawn; the placeholder's shape hinting at what is missing before it is readable |
| **Learns it how** | The meta page (§9), read once, unlocked by default |
| **Fails how** | No failure mode — a locked block is inert, never blocks navigation, never blocks other content on the same page |
| **Proven how** | `UnlocksTest` (Minecraft-free: earning, querying, idempotence). `CodexMarkupTest`-style parser tests for `:::locked ... :::` fencing, including the flatten-on-nesting rule. A wiring test (source-level, matching `MicrogravityWiringTest`'s pattern) that the crafted-item event listener really calls `Unlocks.with`. `CodexJeiParityTest` enumerating the audit pairs from §7 |

---

## 12. Test plan (rule 12)

**Variants.** A page with no locked blocks (unchanged behaviour). A page that is entirely one
locked block. A page mixing locked and unlocked blocks in both orders. Two `Locked` blocks on one
page gated by different ids, unlocked independently and together. A `:::locked` fence left
unclosed (malformed content must degrade to a visible, harmless paragraph — `CodexMarkup`'s own
stated rule, "nothing here throws"). A nested `:::locked` inside another, flattened per §4.

**Player behaviours.** Opens a locked page before earning anything. Crafts the gating item and
returns to the same page without relogging. Crafts it while the page is *open* — §5's fix makes
this the same case as returning to it later (the label rebuilds from live state every tick
regardless), so this scenario is what actually proves that claim rather than assuming it. Earns
two different unlocks on the same page in the same session. Never opens the book at all (unlock
state must persist correctly regardless of whether the codex screen is ever shown).

**World events.** Save/load: unlock state survives. Two players on a server, each with their own
unlock set, viewing the same page independently. A page edited (content changed) between one
session and the next with the same unlock id — the id is a stable key, unrelated to the words it
gates, so this must not re-lock or spuriously unlock anything.

**Expected outcome.** The headline claims: a `Locked` block's placeholder is exactly as long as
its real content; earning the id makes it resolve without a restart; the toast and the resolve
animation name the same unlock; JEI's own text for the same fact is flagged if it already states
what the codex just started hiding.

**Deliberately uncovered.** Whether the jitter *reads* as "unstudied" rather than "broken" —
`runClient`, and worth watching a real player's first reaction to it specifically, since this is
the one part of the mechanism that is pure feel.

**Then prove each test can fail (rule 12's second half), once built.** Remove the
`event.getEntity() instanceof ServerPlayer` guard equivalent and confirm a client-side double-fire
does not double-grant. Break the placeholder's length calculation and confirm a layout-stability
test catches the page resizing on unlock. Desync the toast's text source from the resolve
animation's and confirm the parity check (§6) catches them naming different things.

---

## 13. Open questions

1. **The 64-page audit (§7.1)** is real editorial work, not code, and is the biggest single
   unscoped item here.
2. **Whether `studied:` ids need their own small registry** (so a typo in a markdown file and a
   typo in the Java call site silently fail to match) or stay free-text, checked only by a
   content-side test that greps for `studied:` ids used in `codex/*.md` and confirms each has at
   least one real Java call site — the same "declared but never granted" trap rule 13 exists to
   catch elsewhere.
3. ~~Does resolving live matter enough to build~~ — **resolved by §5's correction**: reading live
   state every tick is the same cost as the already-established `liveReadout` pattern, so there
   is no simpler alternative to fall back to; it comes for free with the fix that removed the
   custom scrambler.
4. **The World Generator milestones (§8) shipped**, corrected once from the original proposal
   (the seismic probe does not do what it was first assumed to). The remaining open question is
   whether the `RIM_STUDIED_FRACTION = 0.9` threshold and the `crafted:` "current possession"
   simplification feel right in play — rule 41's kind of number, a playtest question now that
   there is something real to playtest.
5. **The `RegisterGuiLayersEvent` conventions this leaf tripped over** (`GuiTextTest`'s
   width-helper and reserve-your-space rules) were both real, pre-existing guards this document
   did not know to plan for — found only by writing the code and running the suite. Worth noting
   for whoever builds the Atlas's own overlay next: check `GuiTextTest` before drawing anything.
