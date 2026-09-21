# Leaf plan — S3: research progression, stages and costs

Status: **built** (S3a + S3b + S3c + S3d-1 shipped in one pass; S3d-2 and S3d-3 still designed
only, per their own documents). The stage model, the saved shape, the completion verb and both
§7.2 guards landed together: sim/magic/Requirement, ResearchStage, StageEvaluation,
StageCompletion, ResearchState.stageProgress behind an optionalFieldOf (rule 60, second
application in that codec), ClaimStageCompletePayload + ClaimResolvePayload running one
shared completion path, ResearchCoverageTest/ResearchReachabilityTest, and four gametests
with both load-bearing mutations planted and watched going red (client-trusted stage index;
skipped consumption) before being believed.

Parent: [astra-atlas.md](astra-atlas.md) §S3. Answers round 3's third demand — *"в таумкрафте там
несколько етапов изучения в некоторых нужны предметы из матрицы и т.д"*.

This is the **first** system to land. [astra-atlas-s2-entry.md](astra-atlas-s2-entry.md) cannot
honestly say what an entry unlocks until this grants something, and
[astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md)'s tree cannot show depth until claims
can depend on each other.

---

## 1. What research is today, read out of the code

`Research.Claim(String id, Set<String> requiredEvidence)`. `Research.resolve` compares the offered
set to the required set; equal → `withHeld`, otherwise → `withRefuted`. `ClaimResolvePayload` builds
the offered set itself from `ResearchState.identifiedObjects()` and calls resolve.

So a claim is **one boolean**. Two objects identified, press a button, done. There is no first step,
no second step, no cost, and nothing to be part-way through. `ClaimProgress` has four values, but
three of them (`UNSTARTED`/`PARTIAL`/`READY`) are derived views of the same binary condition, not
states the player advances through.

Thaumcraft's entry, from Azanor's own schema: an ordered `stages[]`, each with **its own text**, its
own requirements (`required_item`, `required_craft`, `required_knowledge`, `required_research`), and
a Complete button that consumes what it asked for. Progress is a position in a list, and the page
says something different at each position.

## 2. Two things in `ResearchState` are already saved and never written

Checked directly, not assumed — and both are rule 87's exact shape, in a system that has already
been caught by rule 87 once:

| Field / fact | Status |
|---|---|
| `ResearchState.openedBranches` | a real, saved, `optionalFieldOf`-migrated set. `grep withOpened` across `src/main/java` returns **only** `ModAttachments`' codec reference. **Nothing ever writes it.** This is [astra-research.md](astra-research.md) §2a's cartography verb, designed and never built |
| `NamedSkyObjects.requiredLensTier` + `reachableWithLensTier` | a real per-placement field and a real predicate. `grep` across `src/main/java` finds **zero consumers** outside the declaring file. Two of the five objects are marked tier 2 and both are capturable today |

Neither is this leaf's job to build, but both must be named here, because a plan that adds a third
saved-but-unwritten field to the same record would be the same failure a third time. **S3a's design
rule: no field lands in `ResearchState` in the same pass that does not also land its writer.**

## 3. The stage model

### 3.1 The refusal

The lazy version is **a counter**: `Map<String claimId, Integer stage>`, a Next button, and stage
text authored per index. It would satisfy "research has stages" literally and deliver nothing —
because a stage with no distinct requirement is a page-turn wearing the word "stage", and the player
would click through three of them to reach the same binary they have now.

**A stage earns its existence only by asking for something the previous stage did not.** That is the
acceptance test for S3a, and if the first claim's three stages all ask "identify these two objects"
the model was built and the design was not.

### 3.2 The shape

```
Claim
  id
  stages: List<Stage>          // ordered, at least one
Stage
  id
  requirements: List<Requirement>   // all must be met
  grants: List<Grant>               // what completing this stage opens
Requirement  (a sealed interface — the compiler enumerates the sites)
  Identified(objectId)         // an object decoded through the spectrum verb
  Captured(objectId)           // photographed, not yet decoded — a real weaker step
  HandIn(itemId, count)        // physical items, consumed on completion (S3c)
  Held(claimId)                // another claim — this is what gives the tree depth
  Witnessed(eventKind)         // saw a scheduled sky event happen (S2c-1's payoff)
```

Four notes on why these five and not others:

- **`Captured` and `Identified` are genuinely different steps**, and splitting them is the cheapest
  real multi-stage claim available: stage 1 "photograph both of these", stage 2 "now read what is in
  them". That is the mod's own already-built two-verb loop finally being *shown* as two steps,
  rather than a hidden internal distinction the player never sees named.
- **`Held(claimId)` is what makes the tree a tree.** Today both claims are depth 1 and
  [astra-atlas-redesign-v2.md](astra-atlas-redesign-v2.md) §4.1 says so plainly — the rail was
  "built to hold real depth" and there has never been any. This requirement kind is the thing that
  creates it.
- **`Witnessed` is deliberately included even though nothing records witnessing yet.** §2's rule
  applies to it: it does not land until its writer does. It is in the model as a named, unbuilt kind
  with no claim using it, or it is not in the model at all — **the leaf must pick one and say
  which.** Recommendation: leave it out of the first pass entirely and add it with S2c-1's event
  entries, precisely so this document does not become the fourth thing to describe an unbuilt half.
- **No research points, no currency.** [astra-research.md](astra-research.md) §13 already refused
  this and the reason still holds: the plates were the currency, and now the observations are.

### 3.3 What refutation becomes

`refutedCombinations` currently records a wrong `(claim, evidence)` pairing, and nothing has ever
displayed one. With staged requirements there is no free-form combination left to get wrong — the
requirements are stated, so a "wrong guess" is not possible in the same way.

**Do not delete it.** Two reasons: the save field exists and removing it is a rule-60 migration for
no benefit, and [astra-research.md](astra-research.md) §4.1's argument — an atlas filling with
struck-out attempts is a working observer's notebook — is still right and still unbuilt. It gets its
display in S2b and stays where it is. If a later stage kind reintroduces a real guess, it has a
record waiting.

## 4. The leaves

### 4.1 S3a — the staged claim model

| | |
|---|---|
| **Does what** | Turns a claim from one boolean into an ordered list of stages, each with its own requirements and its own grants, as an MC-free model |
| **Player does what** | Nothing yet — this is the model. Its honest first consumer is S3e's command |
| **Player sees what** | Through S3e, and then through S2's entry: which stage they are on, what it wants, what is ticked |
| **Learns it how** | Not yet. S2 is where it is taught |
| **Fails how** | A claim with zero stages, a stage with zero requirements, a requirement naming an object that does not exist, a `Held` requirement forming a cycle. **Every one of these is a build failure, not a runtime surprise** — they are all statically checkable and a cycle in particular would hang the reachability walk |
| **Proven how** | Pure JUnit over `sim/magic`: stage advance, stage advance when a requirement is unmet, advance past the last stage, a claim whose stage 2 requires a claim held at stage 1. **Mutation: make `advance` ignore one requirement kind and confirm a test goes red** — with five kinds, a test suite that only exercises `Identified` would stay green, which is rule 12's whole point |

**`ClaimProgress` changes meaning and that is a real migration**, not a rename: it currently answers
"can this be resolved right now" and must answer "which stage, and is this stage's requirement set
met". Its four values may survive; their derivation does not. `ClaimProgressTest` exhaustively covers
every current transition and will need rewriting rather than extending — say so, and do not let the
old test's greenness be read as evidence about the new model.

### 4.2 S3b — the save migration

| | |
|---|---|
| **Does what** | Carries every existing save forward: a claim already held stays held, at its last stage |
| **Player does what** | Loads a world made before this change and loses nothing |
| **Player sees what** | Their held claims, still held, with every stage shown complete |
| **Learns it how** | Ideally never notices |
| **Fails how** | The dangerous failure is silent: a decode fails to migrate and a player's finished research reappears as unstarted. Rule 18 says the error path must be the loudest — a save that cannot be read must say so, not quietly reset |
| **Proven how** | A fixture test (rule 5) with a real pre-change NBT blob checked into the repo, decoded and asserted. **Mutation: change a field name in the codec and confirm the fixture goes red.** Rule 60 applies: this is changing a saved record's wire format, which changes every save that already exists |

The precedent is in the file already: `opened_branches` was added with `optionalFieldOf(..., Set.of())`
and a comment naming rule 60. Stage positions follow the same shape — absent means "held claims are
at their final stage, everything else at stage 0".

### 4.3 S3c — the completion verb and its cost. Too big; its own document

"Some stages need physical items" is a whole interaction: where the items go, what the player drags,
whether they are consumed, what happens if the screen closes mid-hand-in, and whether the server can
trust any of it. Three previous rejections were all interface failures, so the interface half of this
gets planned properly rather than assumed. See [astra-atlas-s3c-completion.md](astra-atlas-s3c-completion.md).

### 4.4 S3d — grants, and the rule-6 gate. Too big; its own document

Making a claim unlock something breaks the mod's central reachability proof in a way that leaves it
**green and wrong**, which is the worst failure mode a guard has. That gets its own plan, and it
lands before the first gated recipe. See [astra-atlas-s3d-unlocks.md](astra-atlas-s3d-unlocks.md).

### 4.5 S3e — the debug command, which lands with S3a

The project's standing rule: a mechanic ships with a way to set and read everything it persists.
`/astronima research` already has `status`, `hold`, `revoke`, `identify`, `plate`, `resolve`.

| | |
|---|---|
| **Does what** | Extends the command to the stage model: show which stage each claim is on and what its current stage wants; set a claim to a stage; grant/revoke a single requirement |
| **Player does what** | (Developer.) Puts a save into any state the model allows without playing to it |
| **Player sees what** | A real listing of stage, requirements, and which are met |
| **Learns it how** | n/a — a debug channel |
| **Fails how** | Naming a stage that does not exist says so and lists the real ones |
| **Proven how** | It is itself the honest first consumer (rule 13) of S3a, the same standing `/astronima magic coherence` had before the meter existed. A gametest drives the loop **through this door**, since it is the door that exists before S2's UI does |

This is also what makes S3 landable before S2: without it, S3a would be a model with no consumer at
all, which is precisely the shape rule 13 exists to refuse.

## 5. Test plan (rule 12), written before any test

**Variants.** A claim with one stage; two; five. A stage with one requirement; with all five kinds at
once; with zero (must fail at build time). A requirement met before the stage is reached. A
requirement un-met. A `Held` requirement pointing at a claim that is itself stage 1 of 3. A `Held`
cycle A→B→A (must fail at build time). A requirement naming a non-existent object / item / claim.
A claim already held from an old save. A save with no stage data at all. Every claim held; none held.

**Player behaviours.** Completes stage 1 and immediately looks for stage 2. Meets stage 2's
requirement *before* completing stage 1, then completes stage 1 — does stage 2 show as instantly
completable, and **should it**? (It should: the requirement is met, and pretending otherwise would be
busywork. Written down because it is the kind of thing that gets decided by accident.) Grants
themselves a stage with the command, then plays forward from it. Revokes a stage they had completed
and checks the grants are withdrawn — or are deliberately not, which is a decision S3d owns and must
state. Two players on one server, neither's stage position visible in the other's atlas.

**World events.** Stage completion while the entry is open (S2b's live-tick path). A claim's stage
list changing across a version, with a save from before it (rule 60). Server restart mid-stage.
Dimension change. Player death — `RESEARCH` is not copied on death by design, matching `UNLOCKS`:
*knowledge is not equipment*. That is already true and must stay true; it is listed so a stage
position does not accidentally become the first research fact that dies with the player.

**Expected outcome per row.** Model rows asserted in plain JUnit; the loop asserted in a gametest
entered through S3e's command (rule 13). **Deliberately uncovered:** whether three stages feel like
progress or like three clicks — that is play, not a gate, and §7.

**Mutations that must be seen to fail:**

- Make `advance` ignore `HandIn` requirements → the hand-in test red. Repeat per requirement kind;
  **five mutations, five different tests.** One mutation catching all five means the tests are
  asserting "advance returns true", not "advance checked".
- Make a stage advance without consuming a `HandIn` → S3c's consumption test red.
- Remove the cycle check → the A→B→A build guard red.
- Decode an old save with the stage field absent and assert the claim is at its **final** stage, not
  stage 0 → then mutate the default to stage 0 and confirm red. This is the migration mistake that
  would silently un-finish a player's research.
- Give a claim a stage whose requirements are identical to the previous stage's → **there is no
  automated catch for this**, and the plan says so rather than inventing one. It is §3.1's
  acceptance question and it is a review item.

## 6. Refused, and why

- **A stage counter with no distinct requirements.** §3.1.
- **Research points / knowledge as a currency.** [astra-research.md](astra-research.md) §13,
  unchanged. The observation is the cost.
- **Deleting `refutedCombinations`.** §3.3.
- **Adding `Witnessed` before anything records witnessing.** §3.2, and §2's rule.
- **Warp.** Thaumcraft's forbidden-research cost. This tier's equivalent is decoherence debt
  ([astra-research.md](astra-research.md) §9), which is M6, already designed, and explicitly out of
  scope here — named so it is not built by accident under a different name.
- **Letting a stage roll back on revoke without deciding what happens to its grants.** S3d owns that
  decision; this leaf refuses to leave it implicit.

## 7. What no gate here can prove

Whether staged research *feels* like research. A test can prove stage 2 will not complete without its
requirement; it cannot prove that reaching stage 2 was worth doing, that the second stage asked for
something interesting, or that the player understood what it wanted.

That is `runClient` and play — and it is the specific thing round 3 was complaining about, so it is
the specific thing a green build must not be mistaken for.
