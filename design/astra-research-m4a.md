# Leaf plan — M4a: the first claim, drawn and resolvable

Status: **built.** `sim/magic/Claims`, the connecting figure in `AtlasUi`, click-to-resolve via
`ClaimResolvePayload`. `ClaimsTest`, mutation-verified.

Parent: [astra-research.md](astra-research.md) §12's phase table, M4 ("laying evidence, resolve,
refuted marks, the first three claims"). M4 depends only on M2 (not M3's drift/twinkle), so this
can build on [astra-research-m2a.md](astra-research-m2a.md) directly. Written after the user asked
for the atlas to actually *do* something, pointing at Thaumcraft's research table as the feel
wanted: nodes joined by lines, an action that lights one up.

---

## 1. Scope, and one real substitution

**One real claim, not three.** §3.3's own first claim wants Sun + an emission nebula as evidence.
The Sun has no `NamedSkyObjects.Placement` — it is not a fixed sky-space direction the way the
four deep-sky objects are (it moves; the whole chart, per M2a, is static) — so charting it needs
its own leaf (where does a moving object sit on a static chart?), not a guess made here.

**Substituted:** the same claim, evidenced by **Orion Nebula + Helix Nebula** instead of Sun +
Orion Nebula. Both are real H-alpha emitters (`ObservationTarget.ORION_NEBULA`/`HELIX_NEBULA` both
carry `SpectralLine.H_ALPHA`), both already have a `NamedSkyObjects.Placement`, and the claim's
own real point — *the same line, from two unrelated objects, is how we learned the universe has
one chemistry* — holds exactly as well for two nebulae as for a star and a nebula. Not the
specific historical pairing named in §3.3's prose, but the same real claim, honestly substituted
and named here rather than silently reassigned.

Claims 2 ("Fe I from a heated sample" — no heated-sample observation mechanism exists yet) and 3
("forbidden vacuum" — needs the same object as two different evidence ids, a self-loop on the
chart) are still open, for reasons specific to each, not bundled into this leaf.

## 2. Rule-10 table

| | |
|---|---|
| **Does what** | Draws the "same elements everywhere" claim as a line joining Orion Nebula and Helix Nebula's real chart positions, and lets a player attempt to resolve it against whatever plates they are holding |
| **Player does what** | Exposes a plate of each nebula (`/astronima research plate` stands in for the spectrograph until it is the only door), opens the atlas, clicks the line between the two nodes |
| **Player sees what** | The line: faint grey (unresolved), bright H-alpha red (held), dim red (refuted — wrong plates offered). The two endpoint nodes light up together with the line once held, since holding the claim is itself evidence both objects are identified |
| **Learns it how** | Nothing new taught by this leaf specifically (no codex link yet) — the resolve/refute distinction itself is the lesson §3.2 already names |
| **Fails how** | Clicking with the wrong plates (or none) refutes visibly and consumes nothing (§4.1) — the line dims rather than nothing happening, which is the exact complaint this leaf answers |
| **Proven how** | `ClaimsTest` (the claim's own shape — id, evidence — mutation-checked against `Research`'s already-proven `resolve`); server-side inventory scanning is `runClient`, named rather than skipped, the same as M2a's own colouring row |

## 3. The interaction, concretely

- `sim/magic/Claims.SAME_ELEMENTS` — a `Research.Claim` constant: evidence
  `{"orion_nebula", "helix_nebula"}`.
- `AtlasUi` draws a thin rotated rectangle between the two projected node positions
  (`Transform2D.rotation`, pivot centre — verified against LDLib2 sources, not guessed) and
  registers a click listener on it.
- Click sends `network.ClaimResolvePayload(claimId)` to the server (client → server, the same
  shape `CircuitPlatePayload` already uses). The handler scans the sending player's inventory for
  exposed `SpectralPlateItem`s, collects their `CapturedSpectrum.target()` names as the offered
  evidence, calls `Research.resolve`, and writes the result back with `player.setData`.
- **Fixed, not shipped as a simplification:** the first cut of this leaf did not live-refresh the
  open screen on the sync packet landing (close-and-reopen only) — called a "named simplification"
  in an earlier draft of this section, correctly rejected as dressing up an unfinished feature. It
  is a real `UIEvents.TICK` listener now: once a tick, the screen compares its last-seen
  `ResearchState` against the live synced copy and rebuilds the line + markers only on an actual
  change, in a dedicated `atlas_dynamic` layer so the static title above it is untouched.
- **Also fixed in the same pass:** resolving `SAME_ELEMENTS` now marks both its evidence objects
  identified, not just the claim held — without this a held claim's line lit up while its own two
  endpoint markers stayed the "unresolved" grey next to it, which is not a state §3.1 describes.

## 4. Test plan (rule 12)

**Variants.** Holding both correct plates. Holding one. Holding neither. Holding the correct two
plus an unrelated third (still resolves — `Research.resolve` already proved extra *required*
evidence refutes, but *extra plates in inventory beyond what a claim asks* must not, since a
player will realistically carry more than one exposure). Holding two plates of the *same* nebula
(only one distinct evidence id — must not double-count as two).

**Player behaviours.** Clicks the line with no plates at all. Exposes both, clicks, then clicks
again (idempotent, per `Research.resolve`'s own already-proven behaviour). Exposes the wrong pair
(e.g. two Pleiades plates), clicks, sees it refute, then exposes the right pair and clicks again.

**World events.** The claim clicked by a player with no `ResearchState` attachment ever touched
(must read as `ResearchState.NONE`, not throw — already proven at the state level by M1's own
tests; this leaf's new surface is only "which evidence set do we build from an inventory").

**Expected outcome.** The evidence set built from an inventory is exactly the *distinct* target
names among exposed plates, regardless of stack count or extra unrelated plates — proven at the
unit level (a pure `evidenceFor(Claim, List<CapturedSpectrum>)` helper, not scanning a real inventory in
a unit test) rather than only in a harder-to-stage gametest.

**Deliberately uncovered.** Whether the line actually renders at the right angle and position —
`runClient`, same as every other visual row in this document's own tradition.

**Then prove the test can fail.** Feed `evidenceFor` two plates of the same target and confirm a
mutation that (wrongly) counts stack size rather than distinct targets is caught.

## 5. Mutation record

| Guard | Mutation | Result |
|---|---|---|
| `ClaimsTest.evidenceForCollapsesDuplicateTargets` | `evidenceFor` counted occurrences instead of collecting a `Set` | red |
| `ClaimsTest.anUnrelatedThirdPlateDoesNotPreventResolving` | (found live, not planted) the first draft collected *every* held plate's target unconditionally (`evidenceFrom(plates)`, no claim filter) — `Research.resolve`'s own already-proven exact-match rule (§4.1: extra evidence refutes) then refuted a resolve carrying one unrelated plate, which this test caught the moment it ran | red — fixed by filtering to the claim's own required evidence first (`evidenceFor(claim, plates)`), not by loosening `resolve`'s rule |
