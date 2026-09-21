# The Atlas's scope — one book, more than one realm

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **◐ decision taken 2026-08-30; the Understanding realm's first real astra content built
and proven the same day.** Resolves [astra-core.md](astra-core.md) §14's question 4 (does
[astra-research.md](astra-research.md)'s Atlas survive as the home for astra content, or does it
need to become "a map of the rock" instead). Cross-cutting: it touches `astra-research.md`'s whole
progression layer, [astra-content.md](astra-content.md) §2's Atlas proposal, and `AtlasUi.java` —
already built for the sky, and under active leaf-by-leaf construction
([astra-atlas.md](astra-atlas.md) and its S1–S5 sub-plans) — which is why this is its own document
rather than a section in any of theirs, the same reasoning [asteroid-body.md](asteroid-body.md)
gave for splitting out §2.4's decision. **The Rock (the new spatial realm, §3/§5) is still concept
only.**

**§4's hard requirement, checked rather than assumed:** `sim/magic/Research`, `ResearchState` and
`Requirement` turned out to already be fully subject-agnostic — evidence is a plain string,
requirements are a closed Identified/Holds/Owns/HandsIn set answered from either `ResearchState` or
a real inventory, and `AtlasUi`'s Understanding rail already renders "one row per `Claims.ALL`
claim" with no per-subject branch. Adding astra's first real claim needed zero changes to the
engine itself — only new data (`Claims.ASTRA_GRADIENT`) and one new evidence-producing action
(`item.AstraFieldMeterItem` identifying a real `sim/magic/AstraEvidence` token — the field's rich
end or its poor end — the moment a real reading lands at either). `ASTRA_GRADIENT` teaches
astra-core.md §2.4/§4.1's own two facts — the field is a real radial gradient, and a real, finite,
depleting resource — evidenced by two genuine readings, owning both real instruments, and handing
in two `asterium_grains`, exactly the "observe / instrument / commit" shape `same_elements`
already uses. Proven end to end (two real GameTest scenarios, both mutation-tested): a reading at
ordinary working depth identifies nothing (the discriminating case a missing or inverted threshold
would break), and the claim resolves through the exact same `ClaimStageCompletePayload` handler a
sky claim uses, starting from evidence a real meter use produced, not an injected flag. One real,
pre-existing gap found along the way: `ResearchReachabilityTest` assumed every piece of evidence
was a catalogued `ObservationTarget` — true until this claim, fixed by naming astra's own tokens as
a second, equally real category rather than special-casing this one claim.

---

## 0. The decision

**The Atlas does not choose between the sky and the rock. It gains a realm.**

One item (`CelestialAtlasItem`), one book, more tabs. The sky realm — spectroscopy, claims, object
nodes at their real positions — is unaffected: it is real, tested, partly built, and nothing about
`astra-core.md`'s reframe makes any of it wrong. Astra's own subject — a field under the player's
feet, and a body of dependency knowledge about how to work with it — gets a **second realm**, built
for what it actually is, instead of being squeezed into the shape the first realm needed for a
different subject.

---

## 1. The tension, both sides taken seriously

`astra-core.md` §9 states it plainly: `astra-research.md`'s progression "was built around
*photographing the sky*, and this frame's subject is *under your feet*." Both
[astra-systems.md](astra-systems.md) §10 and `astra-content.md` §12 call this "the biggest single
call" in their own documents, and both guess the same direction — "the atlas becomes a map of the
rock" — while flagging it, correctly, as a guess neither document was positioned to actually
decide. Neither is wrong to flag it: a whole designed, partly-built layer is at stake, and getting
it wrong wastes real work in either direction — discarding a good screen, or bolting a subject onto
a visual metaphor that does not fit it.

---

## 2. The precedent already sitting in this codebase

This exact shape of fight already happened once, one level down, and was already resolved —
without my needing to invent a resolution pattern. [astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md)
§2 names it directly:

> `astra-research.md` §2: **"the tree is the sky"** — node position is *given* by the real sky.
> `astra-atlas-redesign-v2.md` §4: the tree must be laid out by **dependency depth**; a
> sky-positioned chart structurally cannot do that.
>
> Both are right, and the argument only exists because both were fighting over one field. The
> resolution is the four-tab split: *The Sky* keeps real positions ... *Understanding* lays out by
> depth and never pretends to be the sky; *The Lines* and *Instruments* are catalogues and do not
> pretend either.

That is the identical fight this document is refereeing, one level up: two kinds of true position
— "where a thing really is" and "what a thing really depends on" — cannot share one visual without
one of them lying. The existing leaf plan already chose "give each kind of truth its own tab"
over "pick a winner." Astra's subject is a *third* kind of true position (where astra really is,
under the ground, at a real point in a real bounded body — [asteroid-body.md](asteroid-body.md)),
and the answer is the same move again, not a different one.

---

## 3. What a realm means, concretely

| Realm | Content | Visual | Status |
|---|---|---|---|
| **The Sky** | Spectroscopy, claims, object nodes | The real equirectangular sky chart, object icons at real positions | Exists / under active leaf construction. **Untouched by this decision.** |
| **Understanding** | The dependency graph of *all* magic-tier progression | [astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md) §5's derived, depth-laid-out graph — edges from requirements, never authored | **Generalises.** This is where [astra-content.md](astra-content.md) §5's 21-branch/253-node tree actually lives — as data inside the *existing* Understanding tab's layout, not a new screen. A sky claim and an astra node are the same kind of thing to this tab: a node with requirements |
| **The Rock** (new) | Astra's own spatial site data — extraction sites, wells, the burn map, crust-sounding readings | A real plan/cross-section of the asteroid's actual bounded body, core at `(0, 16, 0)`, per [asteroid-body.md](asteroid-body.md) — **not** a sky projection, because the data is not sky data | New realm, new tab. Concept only — see §5 |
| **The Lines** | Spectral-line catalogue | Unchanged, stable ordering | Extends naturally — astra doesn't add new lines |
| **Instruments** | Instrument catalogue | Unchanged, tier order | Extends naturally — the field meter, the sounder and the magnetometer join the list as they're built |

**One book, five tabs, not two atlases.** This is also the literal, concrete shape of
`astra-content.md` §2.1's own assumption — reusing the one `CelestialAtlasItem` — and of the user's
own framing for this session's task: astra content is *pulled into* the Atlas, not given a rival.

---

## 4. The one hard requirement this creates

**One claim/evidence/resolve engine, generalised — not two.** Rule 8 forbids a second copy of a
mechanic the mod already has, and progression tracking is a mechanic exactly like the power network
or the fluid network: `sim/magic/Research`'s claim registry, evidence rules and resolve function
extend to accept astra's evidence types (a field reading, a crust-sounding signature, a
precipitation result, a completed ritual) alongside the plate it already knows. The **verb** — lay
what you hold, resolve, refuted stays drawn, no penalty for a wrong attempt
([astra-research.md](astra-research.md) §4.1) — does not fork by subject. What forks, correctly, is
only the *rendering*: Understanding draws every node's dependency position the same way regardless
of subject; The Rock draws astra's own nodes at their real spatial position, which a sky claim
never had and never will.

This also answers `astra-research.md` §7's rule-6 problem at the new scale before it is
rediscovered: `CraftingTree`'s reachability walk over research gates ([astra-research.md](astra-research.md)
§7.2) already has to become a walk over *one* generalised claim graph, not "the sky's gate-checker
plus a second one for astra" — `astra-content.md` §11 already says this in different words
("the research tree must be generated too... reachability proved over the generated space").

---

## 5. What is NOT decided here — deferred to its own mockup-gated leaf

This document resolves **scope** (what belongs where), not **execution** (how it is drawn). Per
this session's own standing lesson — taste and visual calls with more than one reasonable answer
get a mockup before real code, not a guess — the following stay open, on purpose, for the leaf
that actually builds The Rock:

1. **The Rock's exact visual.** A literal plan-view cross-section of the bounded oblate body
   (the natural reading of "map of the rock," and the direct visual sibling of The Sky's
   equirectangular projection) is the leading idea, not a decision. Whether it is a flat plan,
   a cutaway, or something else is a drawing question, per `astra-research.md` §14's own precedent
   for exactly this kind of call ("decide with a drawing, not in prose").
2. **How a crust-sounding reading actually renders** — discrete markers per survey point, or a
   continuous field, once enough readings exist to make one meaningful.
3. **Whether The Rock is a fifth tab or a mode switch inside an existing one.** Leaning tab, for
   the same reason Understanding and The Sky are separate tabs rather than a toggle: the two kinds
   of position do not blend at any zoom level.
4. **Multiplayer.** Already an open question one level up
   ([astra-research.md](astra-research.md) §14 Q4) and this document does not narrow it.

---

## 6. Rule-10 plan

| | |
|---|---|
| **Does what** | Settles what the Atlas is a book *of*: the sky realm keeps its subject and its shape; astra's subject gets a realm built for what it actually is — real spatial site data on one hand, dependency knowledge on the other — inside the same book, the same item, the same claim engine |
| **Player does what** | Opens the same Atlas they always did. Finds a new tab once they have their first astra reading. Everything they already knew how to do (lay evidence, resolve, read a locked node's shape) works identically in the new realm |
| **Player sees what** | Nothing changes about The Sky. A new tab — a real map of the ground they are standing on, not a second sky — appears once there is anything to put in it |
| **Learns it how** | The tab bar itself: a new name appearing is the same "region of the map lighting up" pleasure `astra-content.md` §2.3 already names as Thaumcraft's real achievement, applied to the book gaining a chapter instead of a node lighting up inside one |
| **Fails how** | An astra node with no sky-claim relationship must still resolve and unlock correctly through the shared engine — if it silently needs a second code path, this decision was not actually followed |
| **Proven how** | No render code is proven here — this is a scope decision, not a leaf. Its own guard is upstream: whichever leaf first adds an astra evidence type to `sim/magic/Research` must do so without adding a second `resolve()`, and that leaf's own test plan (rule 12) states the mutation that would catch a fork |

---

## 7. Test plan (rule 12) — for the leaves this decision unblocks, not for this document itself

**Variants.** An astra node with zero relationship to any sky claim. A claim that references both
an astra reading and a spectral plate as evidence, once that becomes possible. A player who has
never opened The Sky tab opening The Rock tab directly.

**Player behaviours.** Resolves an astra node the same way they already resolve a sky claim, with
no new verb to learn. Switches tabs mid-read. Searches (per
[astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md) §6) for an astra term and expects it
findable the same way a sky term is.

**World events.** A resource reload with The Rock tab open. Two players with different survey
coverage of The Rock viewing their own atlases on one server (ties to the same multiplayer
question named in §5.4).

**Expected outcome.** The headline claim guarding this whole decision: **`sim/magic/Research`
gains astra evidence types without gaining a second resolve path** — a source-scan guard in the
established pattern (`ArchitectureRulesTest`'s shape), asserted the first time an astra claim is
added, not deferred until it is convenient to check.

**Then prove it can fail.** Add a second, parallel `resolveAstra()` deliberately and confirm the
guard goes red. If it stays green, the guard is checking that a resolve function exists, not that
there is only one — rule 33's exact trap.

---

## 8. Open questions

1. **The Rock's exact visual** (§5.1) — needs a drawing, decided at its own leaf.
2. **Tab versus mode** for The Rock (§5.3).
3. **Multiplayer atlas state**, carried forward unresolved from
   [astra-research.md](astra-research.md) §14 Q4.
4. **When The Rock tab is allowed to appear at all** — always present but empty (matching
   Understanding's own "renders its named empty state" requirement,
   [astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md) §7), or gated behind a first
   reading the way a branch is gated behind cartography (`astra-research.md` §2a)? Leaning the
   latter, for consistency with that already-designed rule, but not decided here.
