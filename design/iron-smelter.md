# System Design — Iron Smelter: Real Fluxing and Slagging (v0.33's last Tier 2 line)

Status: **built** — `sim/metal/Fluxing` (Minecraft-free), its test plan and mutation record
below, and the real machine (`IronSmelterBlockEntity`/`Block`, a genuinely new two-feed
`ProcessingBlockEntity` shape, full datagen/JEI/crafting-tree wiring) are all in and green. This
closes v0.33's own explicitly-named remaining gap: *"adding the right flux changes yield and
leaves slag; wrong flux ruins the batch. Recipe knowledge, not recipe memorization."*
`design/carbonate-calcination.md` built the flux itself (`magnesium_oxide`); this reacts it.

---

## 1. The gap, and why it needed a new machine rather than a recipe tweak

`hematite_ore -> minecraft:iron_ingot` has been a plain vanilla `Cooking` recipe
(`CraftingTree.java`) since before the mineral-realistic ore tier existed — no gangue, no flux,
no slag, exactly the "just throw it in a furnace" shortcut v0.33's own opening line names as the
thing this whole phase exists to move past. A vanilla smelting recipe structurally cannot take a
second ingredient, so there was never a way to require flux through it at all; the only honest fix
was a real machine.

**The old recipe is not removed.** `minecraft:iron_ingot` gains a *second, better* route rather
than losing its worst one — the same shape the fluidized-bed's `iron_powder -> iron_ingot` cooking
route and the induction furnace already coexist in. A player who never builds the smelter still has
iron; a player who does gets a real yield improvement for real chemistry knowledge, which is a
carrot rather than the stick an outright removal would have been.

## 2. The real chemistry

Real hematite ore carries real silicate gangue — quartz and associated silicates intergrown with
the ore, typically 5-15 % of real ore by mass. A real blast furnace adds a flux (limestone, real
CaO) specifically to react with that gangue into a fluid slag that floats clear of the molten
metal:

```
CaO + SiO2 -> CaSiO3        (the textbook real flux reaction)
```

This mod's own real flux is MgO instead of CaO — not a simplification, a *different real
alternative*: dolomitic/magnesian flux is genuine, documented real steelmaking practice, and it is
what this mod's own ore chemistry actually produces (`design/carbonate-calcination.md`) rather
than requiring a second carbonate mineral (limestone) nobody mines here:

```
MgO + SiO2 -> MgSiO3        (magnesium silicate slag, real, 1:1 molar)
40.30 60.08  100.38 g/mol   (balances)
```

`sim/metal/Fluxing.smelt(oreGrams, fluxGrams)` computes `fluxRatio` — how much of the gangue's
own real stoichiometric flux need was actually supplied, 0..1 — and both real yields scale off it:
slag mass directly (only reacted gangue becomes slag), and iron mass between a real unfluxed floor
and a full-flux ceiling (§3).

## 3. What is simplified, and said so (rule 8)

**A hard-coded gangue fraction, not per-batch composition.** `GANGUE_FRACTION_OF_HEMATITE = 0.10`
stands for real hematite's own 5-15 % range — the same shape `SolarRetortBlockEntity`'s
`TAILINGS_HYDRATION`/`BAKED_SILICATE_CARBONATE` and `ElectrolysisCellBlockEntity`'s own fixed
`OreBody.chondrite(CHARGE_GRAMS)` already take for exactly the same reason: `hematite_ore` is a
standalone block outside the `Mineral`/`OreBody` system entirely (it predates the mineral-realistic
rewrite and was never folded into it), so there is no real per-batch composition to read.

**No "wrong flux," only "how much of the right one."** PLAN.md's own line names both failure
modes — a yield/slag penalty for insufficient flux, and a batch-ruining penalty for the *wrong*
flux. Only the first is built: this mod has exactly one real flux material
(`magnesium_oxide`), so a second, deliberately-wrong flux item would exist for no reason but to be
wrong, which is the exact kind of item `NoDeadEndsTest` exists to refuse. The mechanic PLAN.md
actually wanted — flux amount is a real decision with a real, gradual consequence, not a
memorized fixed recipe — is fully present without it.

**An unfluxed batch still yields crude iron, at a real floor (`UNFLUXED_IRON_FRACTION = 0.2`), not
zero.** Real bloomery iron predates deliberate fluxing by millennia — smelting without flux is
real, established, historical metallurgy, just dirtier and lower-yielding than a fluxed batch. A
hard zero would have made flux an arbitrary lock on the *process* rather than real chemistry
improving an already-real one, and would have made a player's first, flux-less attempt read as
"broken" rather than "crude."

## 4. What is not simplified

Both real reactions are exact stoichiometry, not tuned constants: MgO/SiO2/MgSiO3's real molar
masses balance to two decimal places, and Fe2O3's real 69.95 % iron mass fraction
(`IRON_FRACTION_OF_HEMATITE`) is the textbook figure, not adjusted for game feel. `fluxRatio`
clamping at 1.0 is real too — flux beyond what the gangue can react with does not un-react into
more slag, the same way over-fluxing a real furnace wastes reagent rather than helping further.

## 5. Threading

- `sim/metal/Fluxing.java` (Minecraft-free): `fluxRatio`, `smelt` — the whole reaction, real
  molar masses, no world calls.
- `block/entity/IronSmelterBlockEntity.java`: the first `ProcessingBlockEntity` in this mod with
  **two consumed feed slots at once** (`SLOT_ORE`, `SLOT_FLUX`) rather than the base class's own
  hardcoded single `SLOT_FEED = 0` — `hasFeed`, `canPlaceItem`, `getSlotsForFace` and
  `canPlaceItemThroughFace` are all overridden rather than inherited, since the shared base class's
  own doc names `SLOT_FEED` as a fact "every automation rule hangs off," true for every other
  machine in this mod and false for this one. `hasFeed()` requires only ore — flux is optional,
  matching §3's own "crude but real without it" design; `finishBatch()` reads whatever flux is
  actually present (0 or 1 item) rather than requiring a full charge.
- `block/IronSmelterBlock.java` / registry wiring: the ordinary machine-block checklist
  (`reference-adding-a-processing-machine.md`'s own ~17 sites), same as every other machine this
  mod has added.
- `menu/ProcessingMenu.java`: a new `Kind.IRON_SMELTER`, a fourth slot-count case alongside
  `oneSlot`/`threeSlots` (two feeds, two products), and `feedAccepts` checks the two feed slots by
  index rather than by a single kind-wide predicate — the first machine that needed slot-aware
  feed acceptance rather than one predicate per `Kind`.
- `compat/jei/ProcessingRecipe.java` / `ProcessingCategory.java`: rather than widening the existing
  `input` field itself — which would have touched all ~19 existing factory methods for no benefit
  to them — `ProcessingRecipe` gained a new `List<ItemStack> extraInputs` field plus an auxiliary
  constructor that defaults it to `List.of()`, so every existing call site is untouched. Only
  `ironSmelter()` uses the new field (`extraInputs = List.of(flux)`), and `ProcessingCategory`
  gained a small loop that renders `recipe.extraInputs()` below the primary input slot when the
  list is non-empty — one new, additive code path instead of a signature change everyone has to
  ripple through.

## 6. Test plan (rule 12)

1. **No ore yields nothing.**
2. **No flux still yields real crude iron, not nothing** — the unfluxed floor, both halves.
3. **Stoichiometric flux reaches full iron yield** — the ceiling, computed independently from the
   real molar-mass ratio.
4. **Excess flux does not help further** — clamped, both iron and slag.
5. **Iron yield rises monotonically with flux** — swept across the whole 0..1 ratio.
6. **Slag scales with how much flux actually reacted** — half the needed flux gives exactly half
   the slag, not a step function.
7. **More ore never yields less iron at the same flux ratio.**
8. **Iron plus slag never exceeds the ore they came from** — a physical sanity bound the formula
   does not enforce by construction, so it is worth checking directly.

## 7. Mutation, performed and reverted

`smelt`'s iron-fraction formula was changed from `UNFLUXED_IRON_FRACTION + (1 -
UNFLUXED_IRON_FRACTION) * ratio` (a real 0.2-to-1.0 interpolation) to a bare
`UNFLUXED_IRON_FRACTION + ratio` (which overshoots past 1.0 the moment `ratio` exceeds 0.8), and
both `stoichiometricFluxReachesFullIronYield` and `ironYieldRisesMonotonicallyWithFlux` failed
exactly as expected — the full-yield test caught the wrong ceiling directly, and the monotonic
sweep caught the same bug from an independent angle. Reverted after confirming the failure.
