# System Design — Bioregeneration & Genetics (v0.75)

> Before working from this document, re-read PLAN.md rules 1 (sim first), 8 (name
> simplifications), 9 (stateful blocks are readable), 10 (decompose before you build), 12
> (plan the test before writing it), 13 (same door the player uses), 16/46/96 (a second
> guarded copy, not a shared dependency, when two systems must agree), 20 (iterate a
> published list rather than writing N lines).

Status: **scoped; Part D has its own leaf design now ([design/carbon-fiber.md](carbon-fiber.md)),
nothing built yet.** PLAN.md's own v0.75 roadmap line bundles three real, largely independent
systems into one bullet list; §0 splits them the same way `design/halogens.md` split v0.7, and for
the same reason — bundling them would be the two(-plus)-new-mechanisms failure mode that
document's own §0 already named once and refused.

## 0. Scope, and what already exists

A real survey (not memory — every claim below was checked against the actual source tree)
found the roadmap's own three bullets in very different states:

- **"Bosch reactor + ... exhaled CO2 → carbon"** — **already fully built**, and already shipped
  under v0.6, not v0.75: `BoschReactorBlockEntity` reacts `CO2 + 2 H2 -> C(s) + 2 H2O` over an
  iron catalyst today (`design/chemistry-loop.md` §2.5). What the roadmap line actually still
  owes is the **rest** of that same sentence — "(graphite → carbon fiber)" — which does not
  exist: `astronima:carbon_powder` is `NoDeadEndsTest.TERMINAL` today, a real feedstock with an
  honest "not yet," the same standing `astronima:aluminum` already has, and that doc's own §2.5
  says so explicitly ("no PLAN.md phase names that yet"). **This session's v0.75 is that phase.**
  See Part D.
- **"Bosch reactor + anaerobic digester ... waste → methane + fertilizer"** — the digester half
  does not exist at all, and must **not** be confused with two real, already-built neighbours
  that share vocabulary with it: `HfDigesterBlockEntity` is unrelated fluorite chemistry that
  merely shares the word "digester," and `SabatierReactorBlockEntity` already owns real
  `CO2 + 4 H2 -> CH4 + 2 H2O` — a genuinely different real process (gas-phase catalysis on room
  atmosphere) from real anaerobic digestion (bacterial breakdown of solid organic waste into
  biogas + digestate). A new digester needs its own, different real input — biological waste,
  not room CO2/H2 — or it would just be Sabatier with an invented reskin, exactly what rule 8
  refuses. See Part E.
- **Hydroponics/algae, CO2-coupled growth** — **does not exist at all.** Not a stub, not a
  placeholder block — zero player-grown food of any kind exists in this mod today. This is not
  a surprise: `design/oxygen.md` §1's own real-routes table already lists "Plants / algae" as a
  real oxygen source and marks it "no — v0.75" by name, written long before this session. See
  Part A.
- **Macronutrients (protein/carb/fat) replacing hunger** — **does not exist at all.** Hunger
  today is untouched vanilla `FoodData`. Exactly one physiology system reads it, and only reads
  it: `Infections.immunityOf(Player)` takes `getFoodData().getFoodLevel() / 20.0` as one input to
  immune strength. Any macronutrient system has to either keep exposing a comparable 0..1
  "how well-fed" scalar for that one call site, or explicitly rewire it. See Part B.
- **Gene sequencer, radiotrophic-fungus splicing** — **does not exist at all, and has no design
  doc either** — not even a stub. The only trace anywhere in the repository is one speculative
  paragraph in `dependencies.md`'s library wishlist naming BioJava as a hypothetical dependency
  for an imagined future sequencing minigame. See Part C.

**The real dependency graph, not the roadmap's own bullet order:**

```
Part A (hydroponics/algae)  ──────┬──> Part B (macronutrients: needs real grown food to matter)
                                    └──> Part C (gene sequencer: needs a crop to splice a trait into)

Part D (graphite/carbon fiber)  ── independent — resolves existing carbon_powder debt today

Part E (anaerobic digester)  ── methane output already has a real consumer (CombustionGenerator);
                                 fertilizer output's real consumer is Part A's own hydroponics
```

Part A is load-bearing for two of the other four parts and is, on its own, comparable in size to
the whole of `design/halogens.md`'s Part C (a new player-facing production loop plus a real
change to core physiology touches at least as much surface as a new hazard + a new room quantity
did there). It gets decomposed further, into its own sub-parts, the moment it is actually picked
up — rule 10 refuses treating "hydroponics" as one leaf just because the roadmap wrote it as one
bullet.

Parts D and E are the two genuinely small, independent, low-risk pieces: each is "one more
machine, real chemistry, no new player-physiology system, no puzzle UI to invent," the same
shape most of `design/halogens.md`'s own parts already were before Part C needed the deeper
split. **Recommended build order, not a promise:** D, then E (E's fertilizer output gets a real
honest "not yet -> Part A" the same way HF's own contact hazard got parked behind C2 while C1
shipped alone), then A, then B and C once A exists to found them on.

## 1. Part A — Hydroponics & algae (A1 and A2 both built and gated — see [design/hydroponics.md](hydroponics.md))

**The real science, stated up front so the eventual design doc does not have to rediscover it:**
real photosynthesis is `6 CO2 + 6 H2O + light -> C6H12O6 + 6 O2` — a room-gas exchange this mod's
own atmosphere system is already built to simulate exactly the way every other gas-producing
machine already does (`room.addGasAt`/`removeGas`), plus a light input this mod does not yet read
in any machine (day/night and sky-exposure both already exist for other systems — the solar
retort already reads real sunlight — so the sensor half is not new, only the crop consumer of it
is). Algae bioreactors are the real, ISS-literature-backed lower-light-requirement alternative to
plant crops proper, and are a real, separate design decision (a bioreactor slurry with a real
CO2-in/O2-out balance, vs. a lit greenhouse with a real crop item and a growth stage) rather than
two skins on one mechanic (rule 8's "one mechanic per kind of work").

**Split exactly that way.** [design/hydroponics.md](hydroponics.md) gives A1 (the algae bioreactor)
a full leaf-by-leaf breakdown and leaves A2 (the lit greenhouse crop) at survey level until it is
picked up, the same granularity `design/halogens.md` needed for its own Part C.

## 2. Part B — Macronutrients (built and gated — see [design/macronutrients.md](macronutrients.md))

Real macronutrient balance (protein/carbohydrate/fat) replacing raw hunger as the health
modifier, kept gentle per PLAN.md's own line: imbalance debuffs, never instant death. The one
real integration point already known: `Infections.immunityOf(Player)` (`physio/Infections.java`)
currently reads vanilla `getFoodData().getFoodLevel()/20.0` as its sole nutrition input — this
part either keeps that call site fed a comparable 0..1 scalar or explicitly rewires it, named
here so it is not rediscovered as a surprise regression later (rule 16: one identifier, one real
fact — "how well an immune system is fed" must not quietly start meaning two different things).
Needs Part A's own real grown food to have a reason to exist — building it against vanilla
Overworld food alone would be tracking three numbers for no real gameplay decision.

## 3. Part C — Radiation-hardened crops via a gene sequencer (built and gated — see [design/gene-sequencer.md](gene-sequencer.md))

Splice radiotrophic-fungus traits (real biology: fungi at Chernobyl demonstrably use melanin to
turn gamma exposure into a metabolic resource, radiosynthesis, the real fact this mechanic is
named for) into a crop so surface greenhouses survive flare season, through a real puzzle UI —
not a progress bar. **The one existing precedent worth mirroring the shape of, found this
session:** the medical lab's plate-reading bench (`DishBody.java`, `sim/lab/GramStain.java`,
`DiscDiffusion.java`) is a real "read a signal, make a call, get it wrong if you rush or misread"
minigame already shipped and tested — Gram-stain decolorizing is a press-and-hold action that
punishes over-holding with a false read, and disc-diffusion is read with an in-UI ruler against a
rendered zone. A gene-sequencer puzzle should mirror that real shape rather than inventing a new
interaction language. **Explicitly not the spectrogram minigame** `PLAYTEST.md` describes in the
magic tier: that one is aspirational — the shipped `SpectrographItem` is an instant capture on
aim-within-tolerance, its own doc comment says so, and `design/astra-research.md` states outright
"the research minigame — not built, no design either." Needs Part A's own crop to splice a trait
into; has no reason to exist before then.

## 4. Part D — Carbon closing: graphite and carbon fiber (built and gated — see [design/carbon-fiber.md](carbon-fiber.md))

Real graphitization — annealing amorphous carbon at real high temperature (the Acheson process,
industrially ~2500-3000 °C) reorders it into crystalline graphite — is the honest next real step
for `astronima:carbon_powder`, itself real amorphous soot off the Bosch reactor. **Real carbon
fiber is not literally "graphite, respun"** — the dominant real industrial routes (PAN-based and
pitch-based) both carbonize a spun polymer or pitch *precursor*, not a graphitized powder
directly — so the eventual design here owes an honest accounting of that gap rather than quietly
skipping it the way a lazier pass would (rule 8's own "what would make this lazy" question). One
real, existing candidate worth checking before inventing a new precursor item: this mod's own
`sludge` (a real cracking-tower feedstock already in the crafting tree) may already be a
plausible real pitch-analogue — if so, a real pitch-based carbon-fiber chain (sludge -> spun
pitch fiber -> carbonized carbon fiber) is more honest than a graphite-powder shortcut, and worth
checking against `sludge`'s own real composition before deciding. Small in scope either way: one
or two new machines, a real high-temperature step, no new player-physiology system, no puzzle UI
— the safest, most self-contained starting point of the five parts.

## 5. Part E — Anaerobic digester: waste to methane and fertilizer (built and gated — see [design/anaerobic-digestion.md](anaerobic-digestion.md))

Real anaerobic digestion: bacteria break down organic waste in the absence of oxygen into biogas
(real, roughly 50-70% methane, the rest mostly CO2) and digestate (a real, genuine fertilizer —
nitrogen/phosphorus/potassium-bearing solid/liquid residue). **The real, load-bearing design
question this part cannot skip:** what counts as "waste" for a player to feed it, honestly, in
this mod's own fiction — crop waste from Part A's own harvest byproduct is the most obvious real
answer once Part A exists (the same "give the debt to the part that can actually pay it" shape
`wafer_silicon`/`hydrofluoric_acid` used across the whole of `design/halogens.md`), but the real
question of whether *anything* pre-Part-A could honestly feed one (food scraps? nothing at all
yet?) needs a real answer before code, not an invented one to avoid looking incomplete (rule 14).
Methane's own real consumer already exists and needs nothing new (`CombustionGeneratorBlockEntity`
already burns `Gas.METHANE`); fertilizer's real consumer is Part A, and until Part A exists,
fertilizer is exactly the kind of item that gets a named, honest `NoDeadEndsTest.USE_PENDING`
entry pointing at it — the same shape this mod has used at every step of `design/halogens.md`
rather than inventing a use to satisfy reachability.

## 6. What this document deliberately does not do

It does not design any of the five parts down to a buildable leaf plan — rule 10 requires that
per-part, immediately before that part's own code, not speculatively for all five at once here.
What it does do: state, with real citations back to the actual source tree, what already exists
(nothing, for four of the five — Part D's chemistry precursor is the only one with existing state
to build on), so the next session that picks any part up starts from checked fact rather than the
roadmap's own one-line summary.

**Test plan and mutations, by rule 12's own honest-disclosure standard:** this document plans no
code of its own, so it records neither — a fabricated test plan for five parts none of which have
a leaf design yet would be exactly the theatre rule 12's own guard refuses (`ArchitectureRulesTest`'s
`PREDATE_RULE_12` doc comment: "a fabricated plan is worse than an absent one"). Each part's real
test plan and mutation record belongs in that part's own leaf document, written immediately before
that part's own code — Part D's is the first: [design/carbon-fiber.md](carbon-fiber.md) §6-7.
