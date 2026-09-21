# System Design — Ore and Extractive Metallurgy

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **all three tiers built and gametested.** `Comminution`/`MagneticSeparation`
(Tier 1) and `sim/metal/Carbonyl` (Tier 2) landed first; `sim/ore/MoltenElectrolysis`
(Tier 3, the `ElectrolysisCellBlockEntity`) closed the last "Definition of done" item
— see [electrolysis.md](electrolysis.md) for that design and its own status note.

This is the answer to "the early game is boring and there is nothing to do". The
problem is not that there are too few items — it is that there is no *process*. You
mine, and you have things. Nothing is transformed, so nothing is learned.

---

## 1. What a C-type asteroid actually contains

Astronima's asteroid is carbonaceous — the CI/CM chondrite class, the most common and
the most useful. This is not a fantasy rock, and what is in it is well characterised:

| Mineral | Formula | Why it matters here |
|---|---|---|
| Phyllosilicates (serpentine, saponite) | hydrated Mg-Fe silicates | **Bound water**, ~10 % by mass. Heat them and they release it |
| Magnetite | Fe₃O₄ | Strongly magnetic — separable with no reagents at all |
| Troilite | FeS | Iron, but locked to sulfur; needs roasting you cannot afford early |
| Pentlandite | (Fe,Ni)₉S₈ | The nickel ore. Also sulfide |
| Kamacite / taenite | native Fe-Ni alloy | **Already metal.** No smelting required, ever |
| Olivine, pyroxene | (Mg,Fe)₂SiO₄ etc. | Silicate gangue early; the oxygen source late |
| Carbonates | (Mg,Fe)CO₃ | Decompose to CO₂ — a feedstock, not waste |
| Organics / tholins | complex kerogen | Carbon. The reason the carbonyl tier is possible |
| Water ice | H₂O | Only in permanently shadowed volumes |

**The single most important fact:** chondrites contain *native metal*. Meteoric iron
is metal already, which is why bronze-age cultures worked it before they could smelt
anything. A castaway does not need a blast furnace to get iron. They need a hammer and
a magnet.

That fact is what makes a science-based early game possible at all, and it is the
spine of everything below.

---

## 2. Why the vanilla loop cannot be reused

Minecraft's answer is "put ore in furnace". That fails here on physics, not on taste:

- **Smelting needs oxygen.** Combustion is already correctly forbidden without it
  (v0.29). A furnace on an asteroid is a sealed box of cold rock.
- **Smelting sulfides needs *more* oxygen.** Roasting FeS to drive off sulfur consumes
  O₂ and emits SO₂ — a toxic gas the mod already models. Doing it inside your only
  pressurised room should be a mistake you can make.
- **Oxygen is the scarcest thing you have.** Any process that spends it must be a
  deliberate trade, never a default.

So the progression is not "better furnaces". It is **three genuinely different
physical principles**, each unlocking what the previous one could not touch.

---

## 3. The three tiers

### Tier 1 — Mechanical: crush, then magnet
*No oxygen. No heat. No reagents. Available in the first ten minutes.*

1. **Comminution.** Crush ore to liberate mineral grains from each other. This is the
   whole game of ore dressing and it is purely mechanical: a hand mortar, then a
   pedal-driven jaw crusher. Particle size is the only variable, and it decides
   everything downstream.
2. **Magnetic separation.** Magnetite and native Fe-Ni are ferromagnetic; silicates
   are not. A magnet sorts them with no input but motion.

**Yield:** native Fe-Ni metal grains and magnetite concentrate. The metal grains are
*directly workable* — cold-forge them into tools. This is the fix for "I crashed and
somehow have an iron pickaxe": you make your first pickaxe out of meteoric iron, by
hand, exactly as people did.

**The tension:** grind too coarse and grains stay locked in silicate, so recovery is
poor. Grind too fine and the magnet drags gangue along with the values, so grade is
poor. **You cannot maximise both** — this is the real recovery-versus-grade trade that
every mineral processing plant lives with, and it is the tier's entire skill.

### Tier 2 — Chemical: the carbonyl process
*Costs carbon monoxide and precise heat. Yields pure metal. Can kill you.*

The Mond process, and one of the genuinely serious proposals for real asteroid mining:

```
Fe + 5 CO  →  Fe(CO)₅        (~150 °C, elevated pressure)
Ni + 4 CO  →  Ni(CO)₄        (~50-60 °C, ambient pressure)
```

Both are gases. Then run the reaction backwards at a higher temperature and the metal
plates out pure while the CO is **released and reused** — a genuine catalytic cycle
that consumes no oxygen at all.

Why this is the right mid tier:
- **It separates iron from nickel by temperature alone.** Nickel forms its carbonyl
  near 50 °C, iron needs 150 °C. Run cold, you get nickel. Run hot, you get iron. One
  machine, two products, decided by a dial — which is a *decision*, not a recipe.
- **CO is already in the mod**, already toxic, already tracked as a blood dose.
- **Nickel tetracarbonyl is famously lethal** — it kills at concentrations far below
  what you can smell, with a delay of hours. A leak should be a genuine emergency, and
  the biomonitor's delayed-onset machinery already exists to model it.
- The carbon comes from the asteroid's own organics. Nothing is imported.

**Feeds:** pure nickel and iron for real alloys — stainless, invar, superalloys — which
is what pressure vessels and machines need.

### Tier 3 — Electrolytic: molten regolith
*Costs enormous power. Yields metal **and oxygen**.*

Molten oxide electrolysis: melt silicate rock to ~1600 °C and pass current. Metal
collects at the cathode; **oxygen evolves at the anode**. NASA has studied it for
exactly this reason.

This is the endgame because it closes the loop the whole game is about: the rock
itself becomes breathable air. Every earlier oxygen source — candles, ice, plants — is
a stopgap. This one is not, and it should feel like the moment you stop surviving and
start living there.

**Yields:** iron for free (no electrode needed), silicon or aluminium with the
matching crafted electrode installed — and O₂ as a *byproduct*, straight into the
sealed room the cell sits in. Magnesium and titanium were both real candidates
(§1) and both deliberately cut before building; see
[electrolysis.md](electrolysis.md) §7 for why.

---

## 4. Why this is three tiers and not three recipes

| | Tier 1 | Tier 2 | Tier 3 |
|---|---|---|---|
| Principle | Mechanical | Chemical | Electrochemical |
| Input | Motion | CO + heat | Power |
| Oxygen | none | none | **produces it** |
| Reaches | native metal, magnetite | pure Fe, Ni | Si, Al, Mg, Ti, O₂ |
| Cannot touch | anything bonded | anything strongly bonded to oxygen | — |
| Skill | recovery vs grade | temperature discipline | throughput vs power |
| Kills you by | nothing | carbonyl poisoning | heat |

Each tier reaches minerals the previous one physically cannot. A magnet will never
extract nickel from pentlandite. Carbonyl chemistry will never break a silicate bond.
Only electrolysis touches oxygen-bonded metals. **The progression is the chemistry,**
which is why it cannot collapse into "same thing, bigger number".

---

## 5. The simulation model

All of it MC-free in `sim/ore/`, unit-tested, per the architecture rule.

- **`Mineral`** — the species above, each with density, magnetic susceptibility,
  metal content, and what tier can process it.
- **`OreBody`** — a mass fraction per mineral. What a mined block actually contains.
- **`Comminution`** — particle size from crusher setting and effort. Produces a
  **liberation fraction**: how much of each mineral is free rather than locked in a
  composite grain. Finer means better liberation, with diminishing returns.
- **`MagneticSeparation`** — given liberation and field strength, returns recovery
  *and* grade. Must reproduce the real trade: locked particles report to the wrong
  stream, and fines entrain regardless of magnetism.
- **`CarbonylProcess`** — temperature windows per metal, conversion rate, and the CO
  inventory. Must model that CO is recycled, not consumed, and that leaks are lethal.
- **`MoltenElectrolysis`** — energy per mole, oxygen yield, and the melting point that
  gates it.

**The invariant that keeps it honest:** mass balance. Every process must conserve mass
across its output streams, and a test asserts it for randomised inputs. It is the one
property that makes the whole chain physically meaningful rather than a lookup table,
and the easiest thing to break by accident.

---

## 6. What the player does, first hour

1. Mine chondrite with the bare-handed rock you started with.
2. Pound it in a stone mortar. Watch the particle-size readout.
3. Drag a lodestone magnet through the powder. Get metal grains and tailings.
4. Notice the recovery/grade readout and realise your grind was wrong.
5. Cold-forge the grains into a real pickaxe.
6. Mine faster. Find pentlandite. Discover the magnet does nothing to it.
7. Start wanting tier 2.

That is a loop with a decision in it, which is the thing the early game is missing.

---

## 7. Definition of done

1. Ore blocks whose contents are a real mineral assemblage, not a loot table.
2. Crusher with a variable setting that genuinely matters.
3. Magnetic separator reporting recovery *and* grade, with the trade unavoidable.
4. Cold-forging: first tools from native metal, no furnace involved.
5. Carbonyl reactor with temperature selecting the product, and lethal leaks.
6. Electrolysis producing oxygen as a byproduct.
7. Mass balance conserved, asserted by test, across every process.
8. `/astronima ore` inspects assemblages and forces every stage (debug-command rule).
9. Every product reachable in `CraftingTree`, so the reachability test covers it.

## 8. Deliberate simplifications, named

- **Grain-size distribution is a single number.** Real comminution gives a
  distribution; carrying one is not perceivable in play and would triple the model.
- **Carbonyl pressure is ignored**; only temperature selects the product. Pressure
  matters industrially but adding a second dial would obscure the one that teaches
  the chemistry.
- **No trace elements.** Platinum-group metals are genuinely present in chondrites and
  are the actual economic case for asteroid mining. They are omitted for now because
  there is nothing to spend them on; when there is, they belong here.
