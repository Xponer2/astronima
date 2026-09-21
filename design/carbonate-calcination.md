# System Design — Carbonate Calcination (breunnerite's own stated purpose)

Status: **built** — `sim/ore/Calcination` (Minecraft-free, including the temperature-gated
`bake()` added this pass), its full test plan and mutation record, `/astronima calcination`,
and the real machine path (`RetortProcess.CALCINATION`, `SolarRetortBlockEntity`'s third arm,
the real `magnesium_oxide` item, CO2 venting) are all in and green. §5 records the phasing this
took and why the extraction question resolved the way it did.

`Mineral.CARBONATE`'s own doc comment: *"Carbonate. Decomposes to CO2 — a feedstock for the
carbonyl tier, not waste."* `OreBody`'s standard chondrite already carries it at a real 4% mass
fraction. This closes v0.33's own explicitly-named gap and gives PLAN.md's "fluxing and
slagging" line the one thing it was actually missing: a real flux to react with silicate gangue.
The gangue-reacting machine itself is the next, separately-scoped step — see PLAN.md v0.33's own
updated line.

---

## 1. Real chemistry

Breunnerite is the magnesium-rich member of the real siderite-magnesite solid-solution series,
`(Mg,Fe)CO3` — the same "solid solution, dominant real end-member" simplification `Mineral`'s own
class doc already uses for kamacite, olivine and the rest. Magnesite's own real decomposition:

```
MgCO3 -> MgO + CO2       (calcination, real and endothermic, ~+117 kJ/mol)
84.31   40.30   44.01 g/mol   (balances exactly)
```

Real industrial calcination runs 900-1000 degC. **This is not comfortably inside the retort's own
range the way the original draft of this line assumed** — the 1287 K it can cite is the mirror's
own absolute physical ceiling (`SolarConcentrator.MAX_CONCENTRATION = 900`, full sun and full
focus: `235 K * (900)^0.25 ≈ 1287 K`), not a working temperature with headroom, the way chlorate's
own 773-873 K window or dehydroxylation's 673-973 K sit well clear of it. Calcination genuinely
sits at the very edge of what a modest solar concentrator can achieve — real difficulty, not
invented: `Calcination.ONSET_K = 1173.15` (900 degC), `COMPLETE_K = 1250.15` (977 degC), leaving
only 37 K of margin to the hard ceiling. Past `DECREPITATION_K = 1280.15` the charge fractures
and scatters as fines rather than dead-burning the way real magnesia does at far higher
temperatures (1500 degC+, unreachable here) — decrepitation is the real failure mode this rig can
actually produce, not a borrowed one that would need a temperature this mirror cannot reach.

## 2. Why CO2 specifically matters here

This mod already has a real carbon/CO2 economy: the Sabatier and Bosch reactors both consume room
CO2 (with H2) to make methane/water or carbon/water, and the carbonyl refiner's whole mechanic
runs on CO2's own reduced cousin, CO. Right now the only CO2 sources are the player's own
exhalation and a furnace's combustion (`AbstractFurnaceBlockEntityMixin`) — both small and
incidental. A real mineral that hands over CO2 on demand, at the cost of real heat, is the first
*deliberate* CO2 source in the mod, closing a real gap in an economy that already has three real
consumers for exactly this gas and no supplier worth the name.

## 3. What is simplified, and said so (rule 8)

**One real end-member, not a solid-solution average.** Magnesite's own numbers stand in for
breunnerite's whole (Mg,Fe)CO3 range, the same simplification every other solid-solution mineral
in this mod already carries silently in `Mineral`'s own class doc — named explicitly here rather
than left implicit a second time.

**A hardcoded assumed carbonate fraction, not a per-item composition.** `BAKED_SILICATE_CARBONATE
= 0.045` on `SolarRetortBlockEntity` is a constant, not something read off the specific charge in
the slot — exactly the same shape `TAILINGS_HYDRATION`/`ROCK_HYDRATION` already use for
dehydroxylation, and for the identical reason: `ElectrolysisCellBlockEntity` already treats one
`TAILINGS` item as one fixed assumed `OreBody.chondrite(CHARGE_GRAMS)` charge rather than reading
a real per-batch composition, an explicitly-named simplification (`design/electrolysis.md` §3/§7)
this pass reuses rather than re-litigates. 0.045 is chondrite's own real 4% whole-body fraction,
concentrated once for the magnet already having removed kamacite (the same "removing one
component raises everyone else's share" logic `TAILINGS_HYDRATION` itself carries relative to raw
rock) and again for dehydroxylation already having removed the charge's water — rounded to
something a player can reason about, the same way every `OreBody` fraction already is.

## 3a. Why baked silicate, not raw tailings

The feed had to be a single, unambiguous item identity: `SolarRetortBlockEntity.processOf` picks
exactly one `RetortProcess` per item, with no player-facing way to choose between two
interpretations of the same stack. `TAILINGS` already means dehydroxylation; overloading it for
calcination too would leave the machine unable to decide which reaction a tailings charge was for.

Feeding it `BAKED_SILICATE` instead — the dehydroxylation arm's own residue — resolves this with
no new item and no ambiguity, and it is real, sequential thermal chemistry rather than a
convenient reuse: a mixed rock sample genuinely gives up its structural water at a few hundred
degrees before its carbonate gives up CO2 at nine hundred, so baking the same sample twice, hotter
the second time, is what a real furnace run of this rock actually looks like. Two extraction
alternatives were considered and rejected:

- **A dedicated `crushed_carbonate` item off the winnowing table or magnetic separator** — both
  machines currently fold every non-recovered mineral (including carbonate) into one flat
  `TAILINGS` item with no per-mineral tracking (confirmed by reading both machines' own `run()`
  methods). Carving out a genuine third product would mean a real container-size change rippling
  through `ProcessingMenu`/`MachineBody`/`ProcessingUi` and their own test coverage — a much larger
  change for a mineral whose own real abundance (4%) does not obviously earn it a dedicated slot
  the way olivine's 18% or a whole separate ore body might.
- **Raw `CRUSHED_ORE` fed directly to calcination** — it already carries a real per-batch
  `OreGrade` composition, which would be the most honest option in isolation, but the residue left
  behind after removing only its carbonate share is still whole crushed ore (kamacite, troilite,
  olivine and all), not usable flux — the separation step still has to happen *somewhere*, and
  skipping it here would just move the same unresolved problem downstream.

## 4. Threading

- `sim/ore/Calcination.java` (Minecraft-free): the real molar masses, `ONSET_K`/`COMPLETE_K`/
  `DECREPITATION_K`, and `bake(carbonateGrams, temperatureK)` — the same onset-complete-spoil
  shape `ChlorateDecomposition.bake` already uses, real decrepitation mass loss standing in for
  chlorate's own chlorine side-reaction as this process's own way of going wrong.
- `sim/ore/RetortProcess.java`: `CALCINATION`, a third enum constant carrying `Calcination`'s own
  three temperatures — no change to the enum's own shape.
- `block/entity/SolarRetortBlockEntity.java`: `processOf`/`residueFor`/`finishBatch` all gained a
  third arm (`finishCalcination`), `BAKED_SILICATE_CARBONATE` (§3), and `Gas.CARBON_DIOXIDE`
  vented into the receiving room exactly the way `finishChlorate` already vents oxygen/chlorine
  and `finishWater` vents steam. The pre-existing `lastSintered` field/getter, never wired to any
  readout, was renamed to `lastSpoiled` (NBT key kept as `"lastSintered"` for save compatibility)
  since it now has to honestly cover both dehydroxylation's fusing and calcination's decrepitation.
- `registry/ModItems.java`: `MAGNESIUM_OXIDE`, a plain item — the real flux.
- `compat/jei/ProcessingRecipe.retortPage`: generalised from a two-way `chlorate` boolean to a
  proper switch over `RetortProcess`, adding calcination's own page (input/residue/notes/chart)
  alongside the existing two rather than bolting a third boolean on.
- `crafting/CraftingTree.java`: a `Transformation` (`magnesium_oxide` from `baked_silicate`) and a
  JEI usage note; `NoDeadEndsTest.USE_PENDING` names `magnesium_oxide -> v0.33`, the phase whose
  own line explicitly defers the flux-consuming smelter as the next, separately-scoped step.

## 5. Test plan (rule 12)

1. **CO2 yield matches the real molar-mass ratio** — computed independently.
2. **Mass balance**: MgO mass + CO2 mass recovered equals the carbonate mass fed, to within
   floating-point tolerance — calcination loses no mass, it only changes form.
3. **Zero (and negative) in, zero out.**
4. **Monotonic.**
5. **Below onset, `bake` yields nothing** — the same hard floor every retort process has.
6. **Conversion rises linearly between onset and complete** — checked at the midpoint, not just
   the endpoints.
7. **A clean bake (at or above complete, below decrepitation) still balances mass exactly** — the
   mass-balance property has to survive the temperature gate, not just the pure stoichiometry
   functions it is built from.
8. **Decrepitation loses real mass, not a different split of the same mass** — and what survives
   is still MgO and CO2 in the same real ratio, since decrepitation scatters product rather than
   transmuting what is left the way chlorine's disproportionation does.
9. **`co2Moles` matches the molar mass** — the unit conversion the room's own gas mixture needs.

## 6. Mutation, performed and reverted

`OXIDE_MOLAR_MASS` was changed from the real `40.30` to a wrong-but-plausible `56.0` (roughly
FeO's own molar mass, a real number for the wrong end-member), and both
`oxideYieldMatchesTheRealMolarMassRatio` and `massBalancesExactly` failed exactly as expected —
the mass-balance test catching it independently of the direct-ratio test is worth noting: it
would have caught a wrong oxide constant even without a test written specifically against it.
Reverted after confirming the failure.

`bake`'s decrepitation branch was changed from `reacted * (1 - DECREPITATION_LOSS)` to a bare
`reacted` (silently dropping the loss), and `decrepitationLosesRealMassRatherThanChangingTheProduct`
failed exactly as expected — the clean and decrepitated bakes recovered identical total mass,
which the test's own inequality check catches directly. Reverted after confirming the failure.
