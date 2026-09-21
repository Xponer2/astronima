# System Design — Electric Induction Furnace (v0.33 tier 2)

Status: **built** — the sim layer (`InductionMelting`), its full test plan, `/astronima
induction`, and the real machine (`InductionFurnaceBlock`/`BlockEntity`, the JEI page, the
crafting recipe, every datagen site) are all in and green. Not yet checked in a running client.
PLAN.md v0.33 Tier 2: *"Electric induction furnace:
melts and casts without burning oxygen — the reason to abandon combustion heating indoors."*

---

## 1. The gap this closes, and why it was already half-written

`AbstractFurnaceBlockEntityMixin` exists today and does exactly what its own doc comment
promises and defers: *"Smelting indoors competes directly with the player's lungs, which is the
tension that later makes the electric induction furnace worth building."* A vanilla furnace in
this mod stalls in vacuum, and while lit it genuinely draws real oxygen from the room and exhales
CO2 (`ASTRONIMA$O2_PER_TICK`, real charcoal-combustion-rate scaled to the mod's own clock). That
mixin was written with this furnace already in mind and left the debt explicit rather than
silent — this is that debt paid.

## 2. The real physics

Melting a solid metal takes two real, separate quantities of energy, not one:

1. **Sensible heat** — raising the metal from ambient to its melting point:
   `Q_sensible = m * c * deltaT`, `c` the real specific heat capacity.
2. **Latent heat of fusion** — the energy the metal absorbs *at* its melting point to actually
   change from solid to liquid, at constant temperature: `Q_fusion = m * L_f`.

For iron — the one metal this mod already smelts (`iron_powder -> iron_ingot`, a plain vanilla
cooking recipe) — the real numbers are `c = 449 J/(kg*K)`, melting point `1811 K`, `L_f =
247 000 J/kg`. Starting from a heated habitat's own ambient (`293 K`, real room temperature, not
the asteroid's own cold vacuum — the furnace sits indoors):

```
Q = m * (c * (1811 - 293) + L_f)
  = m * (449 * 1518 + 247000)
  = m * 928582 J/kg  (~0.258 kWh/kg)
```

An order of magnitude cheaper than titanium's real ~30 kWh/kg (design/titanium-reduction.md) —
correctly, since melting already-reduced metal is a far smaller job than reducing an oxide from
nothing, and the design doc for that machine names the same contrast.

## 3. What is simplified, and said so (rule 8)

**Iron only, for now.** The mod has exactly one existing smelting recipe
(`iron_powder -> iron_ingot`); this machine gives that recipe an oxygen-free path rather than
inventing casting recipes for metals nothing yet smelts. `InductionMelting`'s own formula is
generic (`energyJPerKg(specificHeatJPerKgK, meltingPointK, latentHeatFusionJPerKg, ambientK)`),
so a second metal is one call site, not a new class, whenever one exists to smelt.

**No slag, no flux.** PLAN.md's own Tier 2 also names "fluxing and slagging" as a separate,
not-yet-built line — a real gangue-removal chemistry this mod has no model for yet. Melting
already-reduced metal powder has no gangue left to flux out; that mechanic belongs to a smelting
or roasting step further upstream; it is a different, undecided piece of work, not folded in
here.

**No casting shapes.** "Casts" in the PLAN line is read as "produces the ingot," the same shape
the vanilla recipe it replaces already has — not a mould system. Nothing in this mod's own
metal-working chain (the cold forge presses grains, not cast shapes) needs one yet.

## 4. What is not simplified

The oxygen-free part is real and total: this machine's `finishBatch` never touches
`Atmosphere`/`RoomState` at all — the actual mechanical proof that it does not compete with the
player's own lungs the way the vanilla furnace mixin's own doc says a furnace does.

## 5. Threading

- `sim/metal/InductionMelting.java` (Minecraft-free): the formula above, plus the real iron
  constants (`IRON_SPECIFIC_HEAT_J_PER_KG_K`, `IRON_MELTING_POINT_K`,
  `IRON_LATENT_HEAT_FUSION_J_PER_KG`, `AMBIENT_ROOM_K`).
- `InductionFurnaceBlockEntity`/`Block` (new `ProcessingMenu.Kind`, one feed slot for
  `iron_powder`, one product slot for vanilla `minecraft:iron_ingot`, no dial — reacts whatever
  it is fed, the same shape the heavy water and titanium cells already share). Draws power
  through the same shared crank/wire mechanism every processing machine already has; `BATCH_WORK`
  is set from the real energy figure via the mod's own declared watt-per-machine rate
  (`HeatBalance.WORKED_MACHINE_W`), the same conversion every other machine's own "how long does
  a batch take" already is.
- No new item: `minecraft:iron_ingot` is already reachable (the existing vanilla `Cooking`
  recipe), so no `CraftingTree` `Transformation`/`TERMINAL` entry is needed for the product —
  only the furnace block itself needs a crafting recipe.
- `/astronima induction` — the honest first consumer (rule 13).

## 6. Test plan (rule 12)

1. **The energy formula matches its own derivation** — computed independently from the real
   constants, not read back from the production method.
2. **Sensible heat and latent heat both contribute** — zeroing either term changes the total;
   neither is a no-op fold.
3. **More mass never costs less energy** — monotonic.
4. **Compared against titanium's own real figure** — this mod's own second real energy-per-kg
   number should land an order of magnitude below titanium's, matching §2's own claim.

## 7. Mutation, performed and reverted

`IRON_LATENT_HEAT_FUSION_J_PER_KG` was changed from the real `247_000.0` to a wrong-but-plausible
`0.0`, and `ironEnergyMatchesTheRealFormula` failed exactly as expected. Reverted after
confirming the failure — and worth naming precisely which test caught it:
`bothSensibleAndLatentHeatContribute` did not, because it calls `energyJoules` directly with the
real `247_000.0` passed as a literal argument rather than reading the production constant, so it
proves the *formula* treats both terms as real but would not itself have caught this specific
constant being wrong. The two tests check different things, and only one of them was ever going
to catch a mutated constant.
