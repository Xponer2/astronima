# Leaf plan — M1: the research state model

Status: **built.** `sim/magic/Research`, `ResearchState`, `ModAttachments.RESEARCH`,
`/astronima research` (status/hold/revoke/identify/plate/resolve), `ResearchTest`/
`ResearchStateTest`, mutation-verified.

Parent: [astra-research.md](astra-research.md) §12's phase table. M1 needs nothing; it is the
first buildable step of the research layer. Written per rule 10 before any of the code below.

---

## 1. Scope — deliberately narrow

astra-research.md's own phase table draws the line: M1 ships **the mechanism**, M4 ships **the
first three real claims** (§3.3). This leaf builds the machinery a claim runs on, not the claims
themselves — the claim registry (open question 5, "where do claims live as data") is left open on
purpose, the same way `SpectralPlateItem`'s own doc names its darkroom step as "not built yet"
rather than silently missing it.

Concretely:

- `sim/magic/Research` — Minecraft-free. A `Claim` value (id + the evidence ids it wants) and a
  pure `resolve` function, taking the claim as a parameter rather than looking it up in a global
  registry — so M1 does not have to answer open question 5 to ship.
- `sim/magic/ResearchState` — per-player, immutable, the same shape `Unlocks` already
  established: held claims, identified objects, refuted combinations, all plain `Set<String>`.
- `registry/ModAttachments.RESEARCH` — synced *is not required yet*: no client screen reads this
  before M2, and rule 26 is about state a client draws, not state that merely persists. **Update,
  M2a:** now synced — the atlas (design/astra-research-m2a.md) is that first client reader, so
  this graduated exactly where this note said it would. Persisted
  and codec'd the same way `UNLOCKS` is (`ModAttachments`, not the record itself — `Unlocks`'s own
  doc already explains why `com.mojang.serialization` cannot live on the sim class).
- `/astronima research` — list / hold / revoke / grant-plate, per astra-research.md §8's own
  words, plus **identify** (an object goes from held-a-plate to identified) — added beyond §8's
  literal list because `ResearchState` carries `identifiedObjects` as real state, and this
  project's standing rule is that every mechanic ships a command that can set *and* read
  everything it persists; a field with no way to set it via the command is the gap rule 9 exists
  to catch, just at the command layer instead of the block layer.

## 2. Rule-10 table

| | |
|---|---|
| **Does what** | Models a claim (a piece of worked-out understanding) as something that either holds or is refuted against a specific set of evidence, and remembers, per player: which claims are held, which objects are identified, and which (claim, evidence) combinations were already tried and failed |
| **Player does what** | Nothing yet, through a screen — there is no atlas until M2. The real door for M1 is `/astronima research`, the same standing this project already gave `/astronima magic coherence` before the coherence meter existed (rule 13) |
| **Player sees what** | Chat feedback from the command: a list of held claims, identified objects and refuted attempts; confirmation when a claim is granted, revoked, or a plate is handed over |
| **Learns it how** | Nothing is taught yet — M1 has no content, only mechanism. The claims that teach anything are M4's |
| **Fails how** | Resolving a claim with evidence that does not match its requirement consumes nothing and is recorded as refuted, not silently ignored and not punished (§4.1) — the same combination proposed twice stays refuted, not re-attempted for free each time an atlas screen might one day allow |
| **Proven how** | `ResearchTest` (the `resolve` function, mutation-checked), `ResearchStateTest` (the same shape of behavioural test `UnlocksTest` already uses for `Unlocks`), and `ArchitectureRulesTest.rule13_everySimModelHasAConsumerOutsideItsPackage` — the guard that fails the build if `Research`/`ResearchState` have no consumer outside `sim/magic`; `/astronima research resolve` is that consumer, the same standing `/astronima magic coherence` already has for `Coherence`. No gametest: this project has none for any existing debug-only `/astronima magic`/`phasechange` command either — a gametest here would mostly exercise Brigadier's own parser, not this leaf's logic |

## 3. Test plan (rule 12)

**Variants.** Offered evidence exactly matches a claim's requirement (holds). Missing one id
(refuted). Extra ids beyond what is required (refuted — a claim wants exactly its own evidence,
not a superset, or "just bring everything" becomes the dominant strategy). Empty evidence against
a claim that wants some (refuted). A claim with zero required evidence (degenerate but not
disallowed — resolves immediately). Resolving a claim that is already held (idempotent: still
holds, state unchanged, nothing double-consumed). The same wrong combination proposed twice
(refuted both times, no crash, no duplicate entries created if backed by a `Set`). Revoking a
claim that was never held. Granting a plate of an unknown/misspelled target name.

**Player behaviours.** Runs `/astronima research list` with nothing granted yet (empty, not an
error). Grants themselves a claim, then a different one, and lists both. Revokes a claim, then
resolves it again with the correct evidence (must be grantable again, not permanently blocked by
its own earlier refuted record from before it was ever held — only the *specific offered
evidence* that was previously refuted is precluded from ever double-counting, not the claim
itself). Grants a plate of `sun`, then of a name that does not exist and reads the error.

**World events.** Command run before any player attachment has ever been touched (must read as
the default `ResearchState.NONE`, not throw). Two players on the same server run the command —
neither one's state leaks into the other's (attachments are per-entity by construction, but the
scenario asserts it rather than trusting the platform silently).

**Expected outcome** — per row above. Headline: `resolve` is order-independent and consumption-free
on a miss (§4.1's actual guarantee, not just described in prose); a claim held once stays held
across an unrelated revoke-then-regrant cycle of a *different* claim.

**Deliberately uncovered.** Whether the claim registry (where real `Claim` values eventually come
from) is correct — there are no real claims yet; that roster and its own reachability proof
(`ResearchReachabilityTest`, `ResearchCoverageTest`) are M4/M5's job, not M1's, and building them
against an empty roster would be testing nothing.

**Then prove each test can fail (rule 12's second half).** Flip `resolve`'s equality check from
`offeredEvidence.equals(claim.requiredEvidence())` to `offeredEvidence.containsAll(...)` and
confirm the "extra ids" variant goes red. Delete the refuted-combination check that makes a second
identical wrong attempt a no-op-on-the-set and confirm the "proposed twice" variant still passes
only because a `Set` de-duplicates anyway — i.e. prove the test is checking behaviour, not
accidentally checking a collection's own contract.

## 4. Mutation record

| Guard | Mutation | Result |
|---|---|---|
| `ResearchTest.extraEvidenceBeyondWhatIsWantedRefutes` | `resolve`'s `offeredEvidence.equals(claim.requiredEvidence())` → `offeredEvidence.containsAll(claim.requiredEvidence())` | red — exactly that test, no other |
| `ArchitectureRulesTest.rule13_everySimModelHasAConsumerOutsideItsPackage` | (found live, not planted) the initial build called `ResearchState`'s own setters directly from the command and never called `Research.resolve` anywhere outside `sim/magic` | red — `[Research]` reported unconsulted; fixed by adding `/astronima research resolve`, a real ad-hoc-claim consumer, rather than weakening the guard |
