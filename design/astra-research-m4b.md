# Leaf plan — M4b: the decode verb, a spectrum read for real

Status: **built, revised once already from real feedback, not yet playtested end to end.**
`sim/magic/Spectrum` (`decoys`/`intensity`/`decode`), `ObservationTarget.dopplerShiftNm`,
`FilterTokenItem` (8 registered, now creative-tab-visible — PLAN.md rule 86),
`SpectrumDecodeAttemptPayload` (armed-filter + inventory-ownership, not hand placement), a
`ClaimResolvePayload` reading `identifiedObjects`, and an atlas spectrum-strip that actually
renders as a rainbow (§3's "Fixed, not shipped as a simplification") are all in and green across
`compileJava`/`test`/`runData`/`runGameTestServer`. `SpectrumTest` proves the sim layer directly
(mutation-checked). **Not yet proven the way §2.3's own camera work was** — no `runClient` session
has armed a filter from the new palette, opened a strip, and clicked a real peak; the exact pixel
layout, palette usability, and click-to-wavelength mapping are still unverified outside of reading
the LDLib2 sources they're built against. Separately, the user has asked for a full visual
redesign of the atlas itself (real animated sky objects, Thaumonomicon-style node/line animation,
matching skybox animation work) — out of scope for this leaf, tracked as its own future initiative,
not folded in here.

Parent: [astra-research.md](astra-research.md) §12's phase table, M4b ("§4a's decode verb: the
spectrum-strip/filter-token interaction, `ResearchState.withIdentified` actually earned through
play, `ClaimResolvePayload` reading identified objects rather than raw captures"). Depends on M4
(built — [astra-research-m4a.md](astra-research-m4a.md)) per the phase table; written now because
the user gave the explicit go-ahead to start it after the telescope's camera work (§2.3) landed
and was confirmed working in real multiplayer play.

---

## 1. Scope, and the decisions §4a left to this leaf

§4a.4 named three things as leaf-plan questions rather than deciding them in the parent doc. This
section answers all three, plus the tuning numbers §14's open question 9 deferred.

**Node pane, not a dedicated pane.** Built against `AtlasUi`'s existing single-card screen, per
§4a.4's own stated hypothesis ("the mockup is built against the node-pane hypothesis since it
reuses a screen this document already plans"). `AtlasUi`'s flat-marker visual style is already
flagged for a future §6a redesign (kind-shaped icons) — this leaf does not wait for that redesign;
the spectrum strip is a new sub-view opened from a node click, and a later re-skin of the node
markers themselves does not touch it.

**Input gesture: click the curve, apply whatever filter token is in hand.** No separate filter
picker widget. The physical token the player is holding when they click the curve *is* the tool
being used — the same tactile pattern the spectrograph already uses (hold the plate, right-click;
here: hold the filter, left-click the candidate position). This keeps the verb to one gesture
instead of two (pick a filter from a list, then click), and it is the natural reading of §4a.2 step
4's "applies a filter token to \[a marked candidate]."

**Identification is per-object, one matched line is enough.** `ResearchState.identifiedObjects`
is already `Set<String>` with no per-line field, and §4a.2 step 4 says a single match "writes
`ResearchState.withIdentified(objectId)`" — not "writes it once every real line is matched." This
leaf keeps that: the first correct filter placement on an object's strip identifies the whole
object. §14's open question 3 already named "how many real lines does a claim ever need matched at
once" as its own future tuning question, independent of this one — not decided here, and not
needed here, since `same_elements` only requires each of its two objects to be `identified`, not a
specific line matched on each.

**Scope of objects actually exercised: Orion Nebula and Helix Nebula.** Both already carry
`H_ALPHA`, `HELIUM_I`, `FORBIDDEN_OIII` with no new content needed, and both already have a
`NamedSkyObjects.Placement` (per M4a §1's own reasoning for the same pair). This leaf's generic
decode verb works for every `ObservationTarget`, but the one claim it is built to make real —
`same_elements` — only needs these two, and they are also the only two whose real lines are spaced
far enough apart (68.7 nm and 86.9 nm gaps) that the tolerance window below cannot confuse two real
lines on the same strip. `SUN` and `ANDROMEDA_GALAXY` both carry a sodium doublet only 0.6 nm apart
— tighter than double this leaf's match tolerance — which would make those two specific strips
genuinely ambiguous with the numbers picked here. That is a real, named hazard for whichever future
leaf makes the Sun identifiable (`SUN` has no `Placement` yet either, per M4a §1), not a bug in this
one: the verb is not scoped to those objects, and the ambiguity is not silently inherited.

**Filter tokens: one item per `SpectralLine` catalogue entry, reusable.** Eight items total
(`H_ALPHA`, `SODIUM_D1`, `SODIUM_D2`, `CALCIUM_H`, `CALCIUM_K`, `HELIUM_I`, `IRON_I`,
`FORBIDDEN_OIII`), registered from a loop over `SpectralLine.values()` rather than eight hand-typed
entries, so a ninth catalogue line (should one ever get added) cannot silently ship without its own
token. Reusable per §4a.2 step 5's own bug-report finding — applying one never consumes or damages
it. **Recipe, corrected during implementation:** crafted from the spectrograph/plate/coherence
meter's shared optics material (`astronima:baked_silicate`) alone — the design's first instinct was
one dyed to match each line's own colour, but this mod's own `CraftingTree` has no dye chain at
all (an asteroid has no flowers), so "the vanilla dye matching `WavelengthColor.rgb`" was never a
reachable recipe and would have failed the bootstrap reachability test the moment it was written.
Each of the eight is shapeless silicate at a distinct count (1 through 8) instead — unambiguous
and fully reachable with nothing new, at the cost of the colour-matched flavour text being a later
polish pass rather than this leaf's own. §14's open question 7's remaining half (crafted vs. found
vs. claim-unlocked) is still answered as crafted, for the same reason M4a substituted a real pair
over inventing a new mechanism: it is the option that needs nothing new.

## 2. Rule-10 table

| | |
|---|---|
| **Does what** | Opens a spectrum-strip view for a captured, not-yet-identified object; lets a player mark a candidate position and apply a held filter token against it; on a real match, writes `ResearchState.withIdentified(objectId)` |
| **Player does what** | Captures Orion Nebula and Helix Nebula (telescope + spectrograph, existing verbs), opens the atlas, clicks each node to open its strip, holds a filter token, clicks the curve where they judge a real peak to be |
| **Player sees what** | A noisy curve: a few broad low decoy bumps and one or more narrow tall real peaks, each real peak shifted from its catalogue position by this object's own (invented-magnitude, real-mechanism) Doppler shift. A correct click+filter locks the peak, names the line, colours it by `WavelengthColor.rgb`. A wrong one does not lock, and says which of the two honest reasons it failed |
| **Learns it how** | The three-outcome message itself (§4a.2 step 4) is the only teaching surface this leaf adds — no new codex entry; the plain-language line meaning shown on lock is §6a.4's existing jargon rule, not new prose invented here |
| **Fails how** | Clicking bare noise, or clicking a real peak with the wrong filter, costs nothing (§4a.3) — the strip stays open and unlocked, distinguishable messages, no penalty, matching §4.1's already-established reasoning for wrong claim resolves |
| **Proven how** | Unit tests on the pure decode function (candidate wavelength + held filter's line + object's real shifted lines → one of three outcomes), independent of any Minecraft class; `runClient` for the strip actually rendering and the click landing in the right place, named rather than skipped, same as every prior visual row in this document's tradition |

## 3. The interaction, concretely

**New data, `sim/magic`:**
- `ObservationTarget` gains a `dopplerShiftNm` field (signed, added to a line's catalogue
  `wavelengthNm()` to get its real on-strip position). First-pass values, explicitly a playtest
  number per §14's open question 9, not a balance-final one:
  `ORION_NEBULA = +4.0`, `HELIX_NEBULA = -3.0` — opposite sign on purpose, so the two objects'
  shared `H_ALPHA` visibly sits in two different places and §4a.6's proof ("the same line, shifted
  differently") is not trivial to notice by accident. `SUN = 0.0` (rest-frame reference, once it
  gets a `Placement`). `PLEIADES = +1.5`, `ANDROMEDA_GALAXY = -6.0` — the sign on Andromeda is not
  arbitrary: the real Andromeda Galaxy is genuinely blueshifted (one of the few galaxies
  approaching us rather than receding), so even the exaggerated number keeps a real fact honest,
  matching this project's "invent the magnitude, never the mechanism" precedent
  ([[feedback-magic-can-invent-physics]]).
- `Spectrum` gains a pure `List<NoiseBump> decoys(ObservationTarget target)`: 3–5 broad
  (15–30 nm wide), low (30–60% of a real peak's fixed display height) bumps, positioned by a
  `new Random(target.ordinal())` (deterministic — the same object always shows the same decoys, so
  a player can genuinely learn to read one, and the shape is unit-testable), rejected and re-rolled
  if a bump would land within the match tolerance of any of the object's own real (shifted) lines —
  decoys must never accidentally become a fourth, unintended outcome.
- `Spectrum` gains a pure decode function, e.g.
  `DecodeResult decode(ObservationTarget target, double candidateNm, SpectralLine appliedFilter)`,
  returning one of three states (`NOT_ABOVE_NOISE`, `WRONG_FILTER`, `MATCH`) plus, on `MATCH`, the
  matched `SpectralLine`. Match tolerance: **±1.5 nm**, also a first-pass playtest number — safe for
  every real-line gap on `ORION_NEBULA`/`HELIX_NEBULA` (smallest gap 68.7 nm) with wide margin, and
  explicitly *not* safe for `SUN`/`ANDROMEDA_GALAXY`'s 0.6 nm sodium doublet, per §1 above.

**New item, `item/FilterTokenItem.java`:** same tooltip/registration *feel* as `SpectralPlateItem`,
but the line is a **plain constructor field** (`FilterTokenItem(properties, SpectralLine)`),
mirroring `LogicPartItem`/`PartType` rather than reaching for a data component — a token's line
never changes after crafting, so there is no per-stack state to carry (a `ModDataComponents.FILTER_LINE`
was built first, then deleted the same session on noticing this). Eight `DeferredItem`s registered
from `SpectralLine.values()` into `ModItems.FILTER_TOKENS` (a `Map<SpectralLine, DeferredItem<...>>`,
again `PARTS`'s own shape). `appendHoverText` shows the line's name, wavelength, and whether it's
forbidden. Recipes added as `Shapeless` entries in `CraftingTree.sources()` — corrected during
implementation from the design's first instinct (silicate dyed to match each line's colour) to
silicate alone at a distinct count per line, since this mod's own crafting tree has no dye chain at
all; datagen recipes and both reachability tests are derived from `CraftingTree.sources()` directly,
so no separate reachability-test edit was needed.

**New network payload, `network/SpectrumDecodeAttemptPayload.java`:** client → server, same shape
as `ClaimResolvePayload`. Carries `(String objectId, double candidateNm, SpectralLine appliedFilter)`
— **revised from the first cut**, which read whatever `FilterTokenItem` sat in the player's main
hand server-side and made the client hold nothing but click. The server confirms the sending player
actually owns a `FilterTokenItem` for `appliedFilter` **anywhere in their inventory**
(`Inventory.getItem(int)` walked across its full `getContainerSize()`, which already covers the 36
main slots plus every equipment slot including off hand in one pass — this mod's `Inventory` has no
separate public `items`/`offhand` fields to iterate directly), looks up the target's real
captured-and-shifted lines, calls `Spectrum.decode(...)`, and on `MATCH` calls
`ResearchState.withIdentified(objectId)` and syncs it back — the only place this leaf writes
`identified`.

**`ClaimResolvePayload.java` changes (closing §4a.0's hole):**
- `Claims.evidenceFor(claim, before.identifiedObjects())` replaces the current
  `before.capturedTargets()` read.
- The loop that currently calls `after.withIdentified(objectId)` as a side effect of holding a
  claim is deleted — identification is earned by decoding, never granted by resolving.
- `announce(...)`'s "still haven't observed" wording changes to "still haven't identified," since a
  captured-but-unidentified object is now a real, distinct, reachable state.

**UI, `AtlasUi.java`:** clicking an already-`captured` node opens a new strip sub-view (reusing the
existing `atlas_dynamic` live-refresh layer M4a already built) — a bar column per sample across
380–780 nm, coloured by each sample's own real wavelength (`WavelengthColor.rgb`, always — see the
first fix below), height from `Spectrum.intensity(target, wavelengthNm)`. A click handler converts
pixel position to `candidateNm` linearly (same mapping `SpectrographItem` already uses the other
direction). Below the curve, a palette of the player's own owned filters (see the second fix below)
lets the player arm one; clicking the curve with one armed sends `SpectrumDecodeAttemptPayload`. An
identified line's nearest sample gets a small bright tick above it rather than a colour change —
the colour was already correct, so identification marks position, not hue. The three outcomes get
three distinct, short, plain-language chat messages per §4a.2 step 4 (not collapsed into one
failure, per rule 18).

**Fixed, not shipped as a simplification — two real corrections found in the very first playtest:**

1. **The strip's own colour, not just its shape.** The first cut coloured every bar a flat neutral
   grey until identified, reasoning that colour should be *earned*. Reported back immediately as
   unreadable — "все полосочки тупо белые, как понять спектр непонятно". Re-reading §4a.2 step 1,
   this was always wrong: the strip *is* meant to be "the real, continuous rainbow a prism spreads
   white light into" from the first click, unconditionally — only the curve's height (decoy vs.
   real peak, by shape) is the thing to actually read. Colour was never the reward; the sample's
   own wavelength already fixes it honestly, identified or not. Fixed by colouring every bar by its
   own sample wavelength always, and moving the identified-state payoff to a small tick mark above
   the locked bar instead of a colour swap.
2. **Holding a filter in a hand a screen cannot see.** The first cut required the applied filter to
   be held in the main hand specifically, silently doing nothing if tried in the off hand (the
   spectrograph's own convention, which this verb does not share) or if nothing was held at all.
   Reported back the same session as simply not working. The real problem was the interaction
   model, not the hand check: a filter is reusable equipment, owned rather than wielded, and no
   hand placement can show the atlas screen itself which one is "selected". Fixed by adding a
   filter palette to the strip (every `FilterTokenItem` line the player owns, scanned from their
   own inventory client-side for display only), letting the player arm one by clicking it; the
   network payload now names the armed line explicitly, and the server checks ownership anywhere
   in the inventory rather than hand placement.
3. **A guard test with a blind spot for its own registry's second shape.** Filter tokens shipped
   invisible in the creative inventory — found by the user in play, not by any automated gate,
   including `CreativeTabCoverageTest`, which exists specifically to catch this. Its regex only
   ever matched a plain `DeferredItem<T> NAME =` field; `ModItems.FILTER_TOKENS` (and, it turns
   out, `PARTS` before it) is declared as `Map<Enum, DeferredItem<T>> NAME = ...`, a shape the
   regex never considered. Full account and fix in PLAN.md rule 86; the test itself now also
   requires `NAME.values()` to appear in `ModCreativeTabs` for any map-shaped registry field.

## 4. Test plan (rule 12)

**Variants.** Candidate well below the noise floor (no bump at all nearby) → `NOT_ABOVE_NOISE`.
Candidate on a real peak with the wrong filter → `WRONG_FILTER`. Candidate exactly at a real peak's
shifted position with the correct filter → `MATCH`. **Corrected during implementation:** the
original plan for this section said a candidate on a real peak with the *correct* filter but just
outside the ±1.5 nm tolerance should read `WRONG_FILTER` — wrong once actually coded. The real rule
is simpler and reads better: "found the peak" is itself gated by the tolerance, so anything outside
it is `NOT_ABOVE_NOISE` regardless of which filter was applied, and `WRONG_FILTER` only exists for a
candidate that *did* land on a real peak. The candidate-at-the-rest-wavelength case (un-shifted) is
also `NOT_ABOVE_NOISE`, which is the whole point of the shift existing. The same line (`H_ALPHA`)
matched on both Orion and Helix, at their two different shifted positions, each with the same
physical filter token (§4a.6's own proof) — and clicking Orion's own shifted position on *Helix's*
strip must miss, proving the two are genuinely independent reads, not one shared pixel.

**Player behaviours.** Opens a captured-but-unidentified object's strip. Clicks with an empty main
hand. Clicks holding an unrelated item (not a `FilterTokenItem` at all). Clicks, misses, clicks
again at a corrected position (must not be penalised or blocked — §4a.3). Identifies Orion, then
Helix, then opens the `same_elements` line in the atlas and resolves it — must now depend on both
being `identified`, and must NOT resolve if both are merely `captured`.

**World events.** `ClaimResolvePayload` sent for `same_elements` when both objects are captured but
neither is identified — must refute, not silently hold (this is the exact bug this leaf exists to
close).

**Expected outcome.** `Spectrum.decode` is a pure function tested directly with constructed
`ObservationTarget`/`SpectralLine` values — no gametest needed for the three-outcome logic itself.
`Spectrum.decoys` tested for determinism (same target, same list, twice) and for the
never-within-tolerance-of-a-real-line invariant, across every `ObservationTarget` that has at least
one real line.

**Deliberately uncovered.** Whether the strip actually renders at the right pixel positions and the
click lands where the player expects — `runClient`, same as every other visual row in this
document's tradition. The `SUN`/`ANDROMEDA_GALAXY` doublet-ambiguity hazard named in §1 — not
exercised by this leaf's tests since neither object is in scope here; whichever future leaf gives
the Sun a `Placement` inherits the obligation to either widen the gap, tighten the tolerance, or
prove the doublet is meant to be a genuinely hard case.

**Then prove the test can fail.** `decodeToleranceBoundaryIsInclusiveThenExcludesJustPastIt` feeds
`decode` a candidate exactly at the ±1.5 nm boundary (must `MATCH`) and one 0.01 nm past it (must
read `NOT_ABOVE_NOISE`) — a mutation that changes the boundary check from `>` to `>=`, or widens the
tolerance constant, flips one of these two assertions.

## 5. Mutation record

| Guard | Mutation | Result |
|---|---|---|
| `decodeAtRestWavelengthMissesAShiftedObject` | (found live, not planted) the first draft of `decode` had no test proving the *rest* wavelength fails once an object is shifted — nothing would have caught a `dopplerShiftNm()` typo that left it at `0.0` for every object | red once written — confirmed the shift is actually load-bearing, not decorative |
| `decodeToleranceBoundaryIsInclusiveThenExcludesJustPastIt` | tolerance check changed from `nearestDistanceNm > DOPPLER_MATCH_TOLERANCE_NM` to `>=` | red — the exactly-at-boundary case flips from `MATCH` to `NOT_ABOVE_NOISE` |
| `noDecoyEverMasqueradesAsARealLineOnAnyTarget` | rejection-sampling radius in `decoys` changed from `2.0 *` tolerance to `1.0 *` tolerance | red on `ANDROMEDA_GALAXY`/`SUN`'s tighter internal line spacing before it would ever show up in actual play |
| `sameLineIdentifiesBothSharedObjectsAtTheirOwnDifferentShiftedPositions` | `ORION_NEBULA`/`HELIX_NEBULA` given the same-sign shift instead of opposite signs | red — the "click Orion's spot on Helix" assertion catches it even though both objects would still individually decode correctly |

Pending — filled in once `Spectrum.decode`/`Spectrum.decoys` and their guard tests exist.
