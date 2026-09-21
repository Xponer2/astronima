# System Design — Titanium Reduction (v0.33 tier 3 / closes the v0.55 vacuum-arc deferral)

Status: **built** — the sim layer (`TitaniumReduction`), its full test plan, `/astronima
titanium`, and the real machine (`TitaniumCellBlock`/`BlockEntity`, the JEI page, the crafting
recipe, every datagen site) are all in and green. Not yet checked in a running client. PLAN.md
v0.55: *"Vacuum arc furnace for titanium —
deferred: honestly TiO2->Ti needs a reduction step (Kroll, or FFC-Cambridge molten-salt
electrolysis, the electrolytic tier) that does not exist yet."* This is that reduction step.

---

## 1. The gap this closes

`titania` (TiO2) has been a real, produced, consumed item since the fluidized bed shipped —
consumed by the polymerizer as a catalyst and by albedo paint as pigment, never *reduced*. The
mod has had a hole in its own periodic table since then: the one metal PLAN.md names twice
(v0.33's own tier-3 list, v0.55's own deferral note) and never gives a way to actually make.

## 2. The real chemistry, and the real choice between two real processes

`TiO2 -> Ti + O2`. Two industrially real routes exist to run it, and the choice between them is
itself worth stating rather than assuming:

- **Kroll process**: TiO2 -> TiCl4 (chlorination) -> Mg + TiCl4 -> Ti + MgCl2 (reduction). Real,
  dominant industrially, but needs chlorine gas handling this mod already has a whole hazard
  chain for (v0.7) and a magnesium reagent this mod does not have at all yet.
- **FFC-Cambridge process** (Fray-Farthing-Chen, Cambridge, ~2000): TiO2 stays solid, as a porous
  cathode, in a bath of molten CaCl2 at ~900 degC. Applied current pulls oxide ions straight out
  of the solid lattice; they travel through the melt and are lost at a carbon anode as CO/CO2.
  No chlorine, no separate reduction stage — genuinely a *simpler* real process for this to model,
  which is why PLAN.md names it as the alternative.

**FFC-Cambridge is what this builds.** Not because Kroll is unrealistic, but because it would
require a whole magnesium-and-chlorine supply chain this mod has no other use for yet — the same
"real, but not this mod's real" call `design/electrolysis.md` already made choosing molten-oxide
electrolysis over the (also real) Hall-Heroult process for aluminium.

**The real decomposition potential is a calculated number, not a guessed one.**
TiO2(s) -> Ti(s) + O2(g), the reverse of TiO2's own real formation enthalpy
(delta-G-f(TiO2, rutile) = -944.7 kJ/mol at 298 K). Ti4+ + 4e- -> Ti draws 4 electrons per Ti
atom, so:

```
E = delta-G / (n * F) = 944700 J/mol / (4 * 96485 C/mol) = 2.448 V
```

Notably **lower** than aluminium's own real decomposition potential (~2.73 V by the identical
calculation from Al2O3's delta-Gf). Titanium's real difficulty is not raw voltage — it is slow
solid-state oxygen diffusion and extreme sensitivity to recontamination, neither of which this
mod's own tick-based batch model represents. `TitaniumReduction.DECOMPOSITION_VOLTS = 2.448` is
carried and quoted (JEI, `/astronima titanium`) as the honest number; the *gameplay* cost (why
this machine is slow and power-hungry) is carried separately, in §3.

## 3. What is simplified, and said so (rule 8)

**No separate sponge, no vacuum arc furnace.** A real FFC-Cambridge cathode comes out as a porous
metal sponge that a real plant then melts and consolidates (historically, in a vacuum arc
furnace — the machine PLAN.md's own v0.55 line named and deferred). This mod's carbonyl refiner
already makes the identical simplification for the Mond process — pure metal directly, no
separate consolidation step modelled — and titanium reduction makes the same call for the same
reason: consolidation is a real step but not an interesting *decision*, and a second machine
whose whole job is "wait some more" would be ballast. **This closes the v0.55 deferral entirely**
rather than leaving a second machine pending: there is no more sponge-vs-ingot distinction left
to build.

**Energy cost is real-industrial-scale, not decomposition-voltage-scale.** Titanium sponge
production genuinely costs on the order of 30 kWh per kilogram industrially — dominated by real
process inefficiency (current efficiency well under 100%, resistive losses in a 900 degC molten
salt bath) that this mod does not model term-by-term. Rather than inventing a fake efficiency
curve to make the real 2.448 V number alone produce that cost, the machine's own `workRequired()`
is declared long enough to read as genuinely the hardest, latest-tier reduction in the mod —
named here as a constant tuned for pacing, not derived from the voltage above.

**One item, one declared mass.** `titania` has no `OreBody`/gram backing the way crushed ore
does — it is a plain crafted item. `TITANIA_GRAMS_PER_ITEM = 1000.0` is declared here the same
way `TroiliteRoasterBlockEntity.CHARGE_GRAMS`/`ElectrolysisCellBlockEntity.CHARGE_GRAMS` already
invent a real-feeling mass for an otherwise-abstract item stack.

## 4. The maths

`TitaniumReduction.titaniumGramsFrom(double titaniaGrams)` returns
`titaniaGrams * (Ti molar mass / TiO2 molar mass)` = `titaniaGrams * (47.867 / 79.866)` -
real stoichiometry, ~59.9% by mass, the same "real molar-mass ratio" shape
`MoltenElectrolysis.oxideMolarMassGPerMetalMol` already uses for iron/silicon/aluminium.

## 5. Threading

- `sim/ore/TitaniumReduction.java` (Minecraft-free): the constants and formula above.
- `ModItems.TITANIUM`: a plain metal item, `TERMINAL` in `NoDeadEndsTest` (honest "no consuming
  recipe yet" — the same call already made for `carbon_powder`/`sintered_frame` rather than
  inventing a phase commitment PLAN.md does not yet make).
- `TitaniumCellBlockEntity`/`Block` (new `ProcessingMenu.Kind`, one feed slot for `titania`, one
  product slot for `TITANIUM`, no dial — the same "reacts whatever it is fed" shape the seven
  gas-reaction machines and the heavy water cell already share).
- `/astronima titanium` — the honest first consumer (rule 13), the same role every other sim
  model's own debug command already plays before its block exists.

## 6. Test plan (rule 12)

1. **The decomposition voltage matches its own derivation** — computed independently in the test
   from delta-G and Faraday's constant, not read back from the production constant. Also checked
   against aluminium's own equivalent (~2.73 V), the design doc's own "notably lower" claim.
2. **The mass yield matches real molar masses** — `titaniumGramsFrom` against the real Ti/TiO2
   ratio, computed independently.
3. **Zero (and negative) in, zero out** — no titania, or a nonsense negative feed, is not a batch
   that quietly produces titanium from nothing.
4. **Monotonic** — more titania never yields less titanium.

## 7. Mutation, performed and reverted

`TITANIUM_MOLAR_MASS` was changed from the real `47.867` to a wrong-but-plausible `90.0`, and
`massYieldMatchesTheRealMolarMassRatio` failed exactly as expected (the computed yield no longer
matched the independently-derived expected value). Reverted after confirming the failure — the
test plan above has now actually been watched fail once, not merely written.
