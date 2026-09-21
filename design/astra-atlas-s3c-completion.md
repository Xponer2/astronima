# Sub-leaf plan — S3c: the completion verb, and what a stage costs

Status: **built, revised once from a fact this document did not check** - the stage-3 "Owns
celestial_atlas" it designed was an unobtainable gate (the item is deliberately recipeless,
`JeiCoverageTest.DELIBERATELY_BARE`), and `ResearchReachabilityTest` is the guard that refuses
exactly that shape; the commitment stage became the plate hand-in instead, and the revision is
recorded in `Claims.staged`'s own doc comment. The verb shipped as
`ClaimStageCompletePayload` + `ClaimResolvePayload` over one shared `completeStage` path, so
the Complete button and the stroke click pay exactly the same price; both consumption and
index-trust mutations were planted and watched going red.

Parent: [astra-atlas.md](astra-atlas.md) §S3, §7.4. Answers round 3's demand 3 as *experienced*:
"несколько етапов… в некоторых нужны предметы из матрицы и т.д" — the stage you press, and the
items it takes from you.

---

## 1. What exists to build on

`ClaimResolvePayload` is the verb today, and it is a good one to extend because it already does the
important things right: the server decides; evidence is read from `identifiedObjects` through
`Claims.evidenceFor`; failure is the loudest thing on screen (a red chat line naming what is
missing, plus a sound — rule 18, already living in this file); already-held is a no-op.

What it does not do: carry a stage index; look at the inventory; consume anything. Both halves of
this sub-leaf are additions to a working pattern, not a rewrite of it — the same reasoning
`ClaimResolvePayload`'s own doc already states for why the server decides.

## 2. The completion verb (S3c-1)

### 2.1 The payload and its validation

`ClaimStageCompletePayload(String claimId, int stageIndex)` — the client names what it pressed;
the server decides what that means:

1. The claim exists, and `stageIndex` equals the claim's **current** stage — not a stage the
   client was looking at a minute ago, not stage `next+1`. A stale index is refused with the
   current stage named (rule 18 applies to a refusal's *content* too: "you are on stage 2" is
   information, "invalid" is a shrug).
2. Every requirement of that stage evaluates met — re-deriving `Identified`/`Holds` from the
   attachment and counting `Owns`/`HandsIn` against the **real inventory**, which was possibly
   different from what the client last saw.
3. `HandsIn` items are **consumed server-side, after** every check passes — never before, so a
   refused completion consumes nothing. The consumption loop is an `ItemStack#shrink` per stack
   walking the player's own inventory; no GUI-side "slots" are involved (§7.4 of the umbrella:
   the hand-in is from the inventory, not a matrix).

On success: `stageProgress` advances; grants fire (S3d reads the stage's `grants` list); the claim
marks held if that was its final stage; the announcement upgrades from today's chat line to the
atlas entry itself (S2b's tick-refresh makes the page change while it is open), **keeping** the
chat line and sound — the loud path stays loud.

### 2.2 The failure modes, each named

| Failure | Response |
|---|---|
| Stale/wrong stage index | Refused; message names the current stage |
| An item left the inventory between the click and the packet | Refused; nothing consumed; message names the short row (this is the duplication-vulnerability row: a client-trusted hand-in is a duping bug, not a UI bug) |
| Already completed this stage | No-op returning success — idempotent, matching every `ResearchState` mutator's own convention |
| Final stage of a held claim | No-op (the "already held" rule, unchanged) |
| Unknown claim id | Silent return (matches the existing payload's own convention for a nonexistent claim — a client that guessed an id gains nothing by being told it was wrong) |

| | |
|---|---|
| **Does what** | Makes completing a stage a server-validated act that consumes what it says it consumes, advances the claim, and fails loudly naming what is short |
| **Player does what** | Presses the stage's Complete control and watches the entry change |
| **Player sees what** | The stage struck through, the next stage's prose appear, and — final stage — the claim held |
| **Learns it how** | The act itself: press, the page rewrites, the thing it named is given |
| **Fails how** | §2.2's table, every row loud and naming the missing thing |
| **Proven how** | Gametest for the server path (§5); source-scan for the client-side wiring, in `AtlasUiRebuildGuardTest`'s established pattern |

## 3. Which items, per stage (S3c-2)

### 3.1 The split, and the refusal

Azanor's own schema (umbrella §2.1) splits *hand in and lose* (`required_item`) from *must have
made* (`required_craft`). Astronima adopts the same two shapes, names them `Owns` and `HandsIn`,
and the refusal is: **the lazy version is making everything `Owns`.** It would pass every gate
and cost nothing — the player would never feel a stage take anything, and "нужны предметы" would
technically be true while being empty. Likewise refused: making everything `HandsIn` — the filter
tokens' own doc records they must stay reusable, and a claim that ate the instrument it just
taught you to read would be a trap.

The honest split, applied to the two claims that exist:

**`same_elements`** — three stages, each teaching one act the tier will need forever:

1. **Stage 1 — observe.** Identify Orion and Helix (the existing resolve, unchanged in
   experience). Grants: nothing material; the right to be asked stage 2.
2. **Stage 2 — instrument.** `Owns filter_token_h_alpha` ×1 — you cannot go further in this
   branch without the tool that reads H-α; it is *not* consumed because a filter is equipment
   (its own doc's rule). `HandsIn spectral_plate` ×2 — the exposures themselves, which the claim
   consumes as the evidence they physically are (`SpectralPlateItem` already has a blank/exposed
   distinction, so an exposed plate being spent is the one place in this tier where an item
   genuinely *is* ammunition). Grants: the H-α codex page's `:::locked` addendum.
3. **Stage 3 — commit.** `HandsIn filter_token_h_alpha`... **refused.** (See below.) Instead:
   `Owns celestial_atlas` — the branch's *capstone condition* is that the player carries the book
   they are writing; not consumed, because the atlas item is the player's own and has no recipe
   by design (`JeiCoverageTest.DELIBERATELY_BARE`). Grants: `same_elements` held; the branch's
   unlock (S3d-3).

**Stage 3 deliberately does not hand in the H-α token.** A filter ground for one line is the
prerequisite for reading *every* object's H-α peak forever; consuming it would make stage 3 of
`same_elements` a tax on every later claim. The instrument stage owns the item's cost; the
commitment stage asks for something the player *keeps*.

**REVISION, recorded by rule 46 so the doc cannot out-vote the code:** the stage-3
"Owns celestial_atlas" above was refused at build time. That item is
`JeiCoverageTest.DELIBERATELY_BARE` - nothing produces it until the ritual system
exists - so requiring it is the unobtainable-gate rule-6 betrayal S3d's own mutation
list exists to catch, and `ResearchReachabilityTest` did catch exactly that
substitution when planted as a mutation. Built instead: stage 3 for both claims is
the plate hand-in (`HandsIn spectral_plate` x2, consumed), with the grant on stage 3;
same_elements instruments with `filter_helium_i` + `filter_forbidden_oiii` (the lines
its two objects actually share through the real decode verb - H-alpha is *not* what
metal_assay keys on), metal_assay with `filter_iron_i`. The original tables stay
below for the record, not as the design of record.

**`metal_assay`** — three stages, same skeleton, different lesson:

1. Identify Andromeda and M32.
2. `Owns filter_token_iron_i` ×1; `HandsIn spectral_plate` ×2.
3. `Owns celestial_atlas`; grants the branch unlock (S3d-3's lens/filters).

### 3.2 The numbers are a first tuning, not physics

Every count above is an experience-first starting point (rule 41: "two plates handed in" must be
stated as what the player feels — the exposures they took and spent — not as a slope of 2.0 per
stage). They are expected to move in playtesting; **the model does not care**, which is the point
of putting them in one table in one document rather than distributed across the code.

| | |
|---|---|
| **Does what** | Decides what each existing stage actually asks for, and which asks are permanent versus spent |
| **Player does what** | Grinds the filter the stage names, exposures and all; keeps the filter; hands in the plates; carries the atlas |
| **Player sees what** | The requirement rows tick as they acquire, and the Complete control appear only when every row is met |
| **Learns it how** | By being refused precisely: "you do not carry a filter ground for H-α" teaches the filter's purpose better than any prose |
| **Fails how** | The §2.2 table, unchanged |
| **Proven how** | The consumption gametest; the coverage test in S3d proves each named item exists and is obtainable |

## 4. Test plan (rule 12), written before any test

**Variants.** Complete with exactly met / over-met / under-met inventory (over-met consumes only
what is asked). `Owns` met by an item in a non-main-hand slot (offhand, hotbar, cargo — the
inventory walk must be honest about where it counts). `HandsIn` with items split across two
partial stacks. Two complete packets in one tick (second must no-op). Stale stage index; future
stage index; negative index. Claim held mid-packet by a second player's action (idempotency row).
Server restart between click and arrival (packet lands after reload — must re-validate cleanly
against the reloaded state). The `celestial_atlas` item held in a curios slot — **open question
named**: curios slots may not be walked by a vanilla inventory scan; if the atlas-in-curios case
is not visible to the scan, `Owns` must say so in its failure message rather than lie with
"not carrying".

**Player behaviours.** Presses Complete with the requirement rows ticking live, then throws one
item on the ground before pressing again (the race case, staged deliberately). Presses Complete
on a stage whose filter is in a chest. Completes stage 3 of the first claim and immediately opens
the second claim's entry.

**World events.** Another player picks up the plates mid-press (multiplayer race). A hopper or
crate automation draining the relevant items between render and click.

**Mutations that must be seen to fail:**

- Move consumption *before* validation: the "nothing consumed on refusal" gametest must go red —
  this is the mutation this sub-leaf exists for.
- Trust the client's stage index: the stale-index test must go red.
- Count curios slots when the scan is declared not to: the honest-failure test must go red (and if
  it cannot be made to go red, the scan is silently curios-aware and the doc comment saying
  otherwise is lying — either way the test caught it).

**Deliberately uncovered:** whether two plates *feels* like a real cost. `runClient`, and the
player's hands.

## 5. Refused, and why

- **Everything `Owns`.** §3.1 — costless stages are the round-2 failure wearing a new label.
- **Everything `HandsIn`.** §3.1 — the filter token's own doc forbids it, and it would teach
  players to hide their instruments.
- **A physical matrix/station block.** §7.4 of the umbrella, decided there, not reopened here.
- **A GUI with item slots for the hand-in.** Umbrella §7.4 again: the hand-in is an inventory
  transaction validated server-side; item slots in the atlas would be a second inventory to keep
  honest, and rule 25 says the screen must not decide.
- **Recording handed-in items in `ResearchState`.** S3a §3 — second copy, drifts.
- **Consuming the H-α filter token at stage 3.** §3.1 — the instrument stage owns the cost; the
  commitment stage must not tax every later claim through it.

## 6. What no gate here can prove

Whether handing in two plates reads as *commitment* or as *loss* is a `runClient` session and the
user's reaction. The server-side honesty (nothing consumed on failure) is gametestable and will
be; the *feeling* of spending an exposure is not, and this sub-leaf does not pretend otherwise.
