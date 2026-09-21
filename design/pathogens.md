# System Design — Pathogens

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> rather than recalling them. Decompose into sub-parts and plan each (rule 10). Every test is a
> player scenario, never an assertion on a number the code just computed (rule 11). Plan the test
> before writing it: enumerate the variants and player behaviours first, then prove it can fail
> (rule 12).

Status: **sim core.** Implements PLAN.md v0.36–v0.39. **§5's own "not done yet" list is stale as
written** — [transmission.md](transmission.md), [decontamination.md](decontamination.md) and
[biomonitor-chips.md](biomonitor-chips.md) shipped after this document and answer sources,
transmission and the chip ladder it names; only the laboratory (v0.38) is still genuinely open.

## 0. The problem this solves

A disease in a game is usually a debuff with a timer. You catch it, a bar appears, you drink the
potion, the bar goes away. Nothing about that is a *decision* — there is no diagnosis, because the
game told you the answer the moment it happened, and there is no treatment, because there was only
ever one.

The tier exists to make illness the same shape as everything else in this mod: **something with a
cause you can find, an instrument that tells you a little more than the last one, and a mistake
that is genuinely yours to make.**

## 1. Symptoms are borrowed, and that is the hook

A pathogen does not invent a status effect. It expresses through the ailments the player already
knows — nausea, weakness, vision going, pressure irregularity — so an infection first reads as
**"the environment is doing something to me"**.

That ambiguity is the whole opening move. The player checks the atmosphere, finds nothing wrong,
and has to work out that the thing wrong with them is not the room. `Ailment.UNKNOWN_INFECTION`
already exists for exactly this; a strain's symptoms are drawn from the same list every other
hazard uses.

> **Consequence for the guard:** no strain may name a symptom that is not already an ailment
> something else can cause. A symptom that only ever comes from a disease is a label saying
> "you are ill", which is the debuff bar wearing a costume.

## 2. Four things that make it a disease rather than a timer

| Behaviour | Why it is not a timer |
|---|---|
| **Incubation** | Infection is silent for a while, so the cause is not obviously the thing you just did. A timer starts when you can see it start. |
| **Progression** | Untreated illness worsens through stages, each adding symptoms. You are not "sick"; you are at a point on a curve, and how far you let it go is your choice. |
| **Immune response** | A rested, well-fed body fights back. A mild infection in a healthy person clears unaided — which means the correct answer is sometimes *nothing*, and knowing that is knowledge. |
| **Resistance** | Treating with the wrong countermeasure, or stopping early, breeds a strain that countermeasure will never touch again. Real, and the most interesting trap in the mod. |

Resistance is the one that changes how people play. It makes a *guess* expensive in a way that
losing a few materials never is: the wrong guess does not cost you a dose, it costs you that
treatment **for ever, against this organism**. That is what the assay bench is for — proving a
countermeasure on a cultured sample before you put it in your arm.

## 3. The model

MC-free in `sim/pathogen/`, because every one of these is a decision and rule 25 puts decisions
where a test can reach them.

- **`Strain`** — what an organism *is*: where it came from, how it spreads, how long it hides, how
  hard it pushes, and which borrowed symptoms it expresses at each stage.
- **`Stage`** — HIDDEN, EARLY, ESTABLISHED, SEVERE. Named rather than numbered, because the
  biomonitor has to say something and "stage 3" says nothing.
- **`Infection`** — the running state on one person: how long it has been there, what stage it has
  reached, and which treatments it has already learned to shrug off.
- **`Immunity`** — one number, 0..1, from rest and nutrition. It is a *rate*, not a shield: a
  strong immune system makes the illness go backwards, it does not make you immune to catching it.
- **`Treatment`** — a countermeasure, and what it is effective against.

### 3.1 Why immunity is a rate

A shield would make the answer binary: either you are healthy enough to be untouchable or you are
not. As a rate it produces the behaviour the tier wants — a healthy person shrugs off a mild
strain, the same person loses to an aggressive one, and an exhausted person loses to both. One
number, three outcomes, no special cases.

### 3.2 Why resistance is per strain and per treatment

Not "the disease is now resistant". A strain that shrugged off one antimicrobial is still
answerable to another, which is the entire reason for having more than one — and the reason the
assay bench is worth building rather than guessing twice.

**Update (PLAN.md rule 125, game-design audit #2, finding F):** the principle above was real but
`Infections.targetsOf()` did not actually hold it for four of six sources — DUST, RECYCLER, SUIT
and WRECK each had exactly one working drug, so "still answerable to another" was false for them
specifically. Fixed by widening `LAST_RESORT` to answer every source (real pharmacology already
supports a last-resort drug being broad-spectrum by nature) and adding WRECK to `NARROW`. Every
source now has a real second line, guarded by `InfectionsTest
.everySourceIsAnsweredByAtLeastTwoRealTreatments`.

## 4. Test plan (rule 12, before the code)

Variants and player behaviours to cover:

1. **Incubation is silent.** No symptom at all before the incubation period is up, whatever the
   strain. Otherwise the cause *is* obviously the thing you just did.
2. **It worsens if you leave it**, and each stage adds symptoms rather than swapping them.
3. **A healthy body clears a mild strain unaided** — the correct answer is sometimes nothing.
4. **The same strain beats an exhausted body.** One number, opposite outcomes.
5. **An aggressive strain beats a healthy body**, so immunity is not a get-out.
6. **The right treatment, taken to the end, clears it.**
7. **The wrong treatment breeds resistance**, and that treatment never works on this strain again.
8. **Stopping early breeds resistance too** — the trap that punishes impatience rather than
   ignorance.
9. **Resistance is per treatment**: a strain that shrugged off one is still answerable to another.
10. **Every symptom is borrowed** — a guard over every strain in the game.

Mutations to run: incubation ignored; stages never advance; immunity applied as a shield rather
than a rate; resistance recorded against the strain instead of the pair; a symptom invented rather
than borrowed.

## 5. What this slice does not do

At the time this was written: no sources in the world, no transmission, no laboratory, no chips.
Shipping the model alone was the honest order — a hazard with no instrument is what rule 7
forbids, and the instrument was named explicitly as v0.35's own job rather than bolted on here.

**Since then:** [transmission.md](transmission.md) gave it real sources and real routes,
[decontamination.md](decontamination.md) gave a player a way to get clean again, and
[biomonitor-chips.md](biomonitor-chips.md) is that instrument — the biomonitor no longer tells
everyone everything for free. **Still genuinely open:** the laboratory (v0.38 — sample collection,
incubator, microscope, assay bench, synthesizer) and everything tier 3 of the chip ladder depends
on it to mean, and v0.39's chronic-condition/med-bay follow-through.
