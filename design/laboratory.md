# System Design — The Medical Laboratory

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> rather than recalling them. Every test is a player scenario (rule 11). Plan the test before
> writing it and prove it can fail (rule 12).

Status: **identification core.** Implements PLAN.md v0.38, and it is where
[design/pathogens.md](pathogens.md) stops being a hazard and becomes a subject.

## 0. The thing to avoid

> *"Not just brew a potion and drink it."*

Almost every game with disease in it has one machine, one input and one output. You put the sick
thing in, you get the cure out, and the "research" is a progress bar. There is nothing to be wrong
about, so there is nothing to be right about either.

**Real clinical microbiology already is a game.** It is a sequence of physical operations, each
producing a datum that eliminates possibilities, with real ways to get each one wrong. It does not
need inventing — it needs implementing honestly.

## 1. The actual workflow, which is what ships

This is what a diagnostic laboratory really does, in order. Every step below is a real method with
its real failure mode.

| # | Step | The real method | What it tells you | How it goes wrong |
|---|---|---|---|---|
| 1 | **Collect** | Swab a surface, draw blood, settle-plate the room air | *Where* it came from, and a viable population | A swab of the wrong site grows the wrong thing |
| 2 | **Streak** | Four-quadrant streak onto agar in a Petri dish | Isolated single colonies rather than a lawn | Streak badly and you get confluent growth you cannot pick from |
| 3 | **Incubate** | 35–37 °C, 18–24 h | Colonies you can see and count | Too cold: nothing. Too hot: nothing, and you have killed it |
| 4 | **Colony morphology** | Look at the plate | Size, edge, elevation, pigment, haemolysis | — |
| 5 | **Gram stain** | Crystal violet → iodine → **alcohol** → safranin | Cell wall type. Halves the search space in one test | **Over-decolorize and a Gram-positive reads as Gram-negative.** The classic error, and it sends you down the wrong branch |
| 6 | **Microscopy** | 1000× oil immersion | Shape and arrangement: cocci/bacilli, clusters/chains/pairs | — |
| 7 | **Biochemical tests** | Catalase, oxidase, coagulase | Each is one yes/no that splits the remaining candidates | Testing from an old plate gives false negatives |
| 8 | **Susceptibility** | **Kirby–Bauer disc diffusion**: lawn the organism, lay antibiotic discs, incubate, **measure the clear zone in millimetres** | Susceptible / Intermediate / Resistant, per drug, against published breakpoints | Too thick a lawn shrinks every zone and reads everything as resistant |
| 9 | **Treat** | The drug the plate said was susceptible | — | The wrong one breeds resistance ([[pathogens]] §2) |

**The player does all nine.** Each is a machine or a hand operation, each produces an item, and the
item carries what has been learned so far. Nothing is a progress bar.

## 2. Why this gives real knowledge rather than game knowledge

Everything the player learns here is true outside the game:

- **Gram-positive purple, Gram-negative pink**, and *why* — the thick peptidoglycan wall of a
  Gram-positive retains crystal violet when the alcohol comes through; the thin-walled
  Gram-negative loses it and takes up the counterstain.
- **Cocci in clusters** is a staphylococcus; **cocci in chains** a streptococcus; **cocci in pairs**
  a diplococcus. That is how they are named — *staphylē*, a bunch of grapes; *streptos*, twisted.
- **Catalase splits hydrogen peroxide** and it bubbles. Staphylococci do; streptococci do not. One
  drop of peroxide separates the two commonest Gram-positive cocci, and it is the first test any
  student learns.
- **A bigger zone means a more susceptible organism** — and the reason is diffusion: the drug
  spreads out from the disc down a concentration gradient, and growth stops wherever the local
  concentration is still above the minimum inhibitory concentration. The zone edge *is* the MIC
  contour, which is why the diameter carries a number rather than a feeling.
- **Breakpoints are not opinions.** A zone of 21 mm and a zone of 19 mm are on opposite sides of a
  published line, and that line is set by what the drug can actually reach in a body.

> **The test for whether this is real:** a player who has done it here should be able to read a
> genuine antibiogram and know what they are looking at. That is the bar.

## 3. The mistakes worth building

Rule 8 asks what the verb is. Here it is *narrow down*, and every mistake is a way of narrowing
wrongly rather than a way of losing materials.

**Over-decolorization.** Leave the alcohol on and your Gram-positive reads negative. You now
believe you have a different organism, you pick from the wrong drug list, you treat with something
that was never going to work, and you have bred resistance to it. **One slip at step 5 costs you a
drug for ever** — and the only way to catch it is that the microscope will show cocci in clusters
while the stain says Gram-negative, which is a contradiction a careful player will notice.

**A lawn that is too heavy.** Every zone comes out small and everything reads resistant. The plate
is internally consistent and completely wrong, which is exactly why real laboratories standardise
the inoculum against a turbidity standard.

**Reading the plate too early.** Zones are still growing; everything looks susceptible.

**A plate incubated at the wrong temperature.** Nothing grows, and it is not obvious whether that
is because the sample was sterile or because you cooked it.

## 4. The model

MC-free in `sim/lab/`, because every one of these is a decision.

- **`Organism`** — the real traits: Gram reaction, cell shape, arrangement, catalase, oxidase, and
  an **MIC per antibiotic** in µg/mL. Those traits *are* the identification.
- **`GramStain`** — the four reagents, in order, with a decolorization time. Wrong order or too
  long gives the wrong answer rather than an error message.
- **`Culture`** — a plate: what is on it, how well it was streaked, how long and how warm it has
  been, and therefore whether there are countable colonies.
- **`DiscDiffusion`** — zone diameter from MIC and inoculum density, and the S/I/R call against a
  breakpoint. Real relationship: **zone ∝ −log(MIC)**, which is the Hill–Bailey relation the whole
  method rests on.
- **`Antibiogram`** — the finished sheet: one row per drug, with the zone and the call.
- **`IdentificationKey`** — the dichotomous key. Give it observations, it gives back which
  organisms remain. Not a lookup: it is the actual narrowing, so partial information gives a
  partial answer.

### 4.1 Why MIC rather than a susceptibility flag

A flag makes every drug either "works" or "does not", and then the whole of step 8 is a lookup with
extra ceremony. An MIC is a number the physics of diffusion turns into a *measurable distance*, so
the player reads a ruler and applies a rule, which is what the real test is. It also makes
intermediate results possible — and an intermediate result is a genuine decision: it will work at a
higher dose, in a place the drug concentrates.

### 4.2 Why the key is a narrowing rather than a lookup

Because the interesting state is **partial**. Gram-positive cocci in clusters is three organisms,
not one; add catalase and it is one. A model that only answered when it had everything would make
the intermediate steps pointless, and the intermediate steps are the game.

## 5. Test plan (rule 12, before the code)

1. **A correct stain reads correctly**, both ways, for both wall types.
2. **Over-decolorization turns a Gram-positive negative** — and nothing else does.
3. **The reagents out of order give nothing usable**, rather than a lucky right answer.
4. **A plate needs time and warmth**: too cold, too hot, or too soon and there is nothing to read.
5. **A bad streak gives confluent growth** you cannot pick a colony from.
6. **A lower MIC gives a bigger zone**, monotonically — the relationship the whole method rests on.
7. **A heavy inoculum shrinks every zone**, so a whole plate can read resistant while being wrong.
8. **The breakpoint call matches the published bands** at, above and below the line.
9. **The key narrows**: each observation removes candidates, and the order they arrive in does not
   change the answer.
10. **The key never lies**: partial information returns several candidates rather than a guess.
11. **A contradiction is visible** — Gram-negative plus clusters is not any real organism, which is
    how a player catches their own bad stain.

Mutations: zone independent of MIC; decolorization ignored; the key returning one candidate when
several fit; breakpoints compared the wrong way round; inoculum ignored.

## 6. What this slice does not do

No machines, no items, no screens. This is the model all of them need, and it is the half that has
to be right — a laboratory whose chemistry is wrong is a laboratory that teaches something false,
which is worse than not having one.
