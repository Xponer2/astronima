# System Design — Chemistry on the Item

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose the work into sub-parts
> and plan each before writing code (rule 10). Every test is a player scenario, never
> an assertion on a number the code just computed (rule 11).

Status: **built** (§2's original three shapes), **then extended** — a fourth shape and
vanilla-item coverage added later; see the Update at the end of this document, which is now the
part that reflects what `Chemistry.java` actually does. Sections 1–4 below are kept as the
original record of why the three-shape design was honest at the time.

## 1. The gap

`sim/chem/Element.java` and `sim/chem/Formula.java` parse real chemistry —
`Formula.parse("Fe3O4")` knows it is 72 % iron by mass, derived from IUPAC atomic
masses, not typed beside it. `Mineral`, `ConductorMaterial` and `Gas` all carry a real
formula string. None of it reaches the player. Pick up a lump of magnetite and the
tooltip says nothing about what it is made of — the chemistry exists entirely inside
the simulation and nowhere on the object a player is holding. `TierTooltip` already
proved the shape that fixes this: one client-side `ItemTooltipEvent` subscriber,
looked up by item id, silently skipping anything it does not know about.

## 2. What can honestly get a composition, and what cannot

A tool, a sensor, a suit — these are assemblies of several materials pressed into one
game object, and giving `wrench` a "formula" would be inventing chemistry the way
`Formula` already refuses to do for kerogen. So the rule mirrors `Formula.tryParse`'s
own honesty: **a composition line appears only where the item actually is a
substance**, and is silently absent everywhere else, exactly as `TierTooltip` skips an
item with no tier.

Three real shapes an item's matter can take, and each gets its own line:

1. **A pure substance with a known formula** — `silicon` (Si), `pure_nickel` (Ni),
   `titania` (TiO₂), `chlorate_powder` (NaClO₃), `chlorate_ore`/`hematite_ore`
   (NaClO₃/Fe₂O₃, the raw vein), `ilmenite_ore`/`crushed_ilmenite` (`Mineral.ILMENITE`'s
   own FeTiO₃), `baked_silicate` (Mg₃Si₂O₇ — the dehydroxylation product
   `sim/ore/Dehydroxylation.java` already names in its own doc comment),
   `sintered_frame` (Fe, sintered from iron powder). Line: the formula, subscripted,
   with its molar mass; second line, the elemental mass breakdown — both computed from
   `Formula`, never re-typed.

2. **A mineral assemblage with no single formula** — `asteroid_rock`/`regolith`
   (`OreBody.chondrite`), `metal_rich_ore` (`OreBody.metalRich`). These are *mixtures*:
   several minerals at once, each with its own formula. The tooltip cannot show one
   formula honestly, so it shows the **aggregate elemental breakdown** — every
   mineral's own mass-fraction of the assemblage, weighted by that mineral's own
   `Formula.massFraction`, summed per element. This is a real derivation, not a second
   hand-typed number: change a fraction in `OreBody.chondrite` and the tooltip changes
   with it. `Mineral.THOLIN` ("kerogen") has no formula by design (`FormulaTest`
   already carries this exception) and is folded into the total as an "organic
   residue" share rather than pretending it has elements. `crushed_ore` gets the same
   treatment but computed **per stack** from its `ORE_BATCH` component's `OreGrade` —
   it already has its own `appendHoverText` (`CrushedOreItem`) for exactly this reason,
   so the aggregate line is added there directly rather than through the static
   lookup the other two use.

3. **Real matter with no fixed formula at all** — `iron_nickel_grains`/`metal_billet`/
   `tool_head` (native Fe-Ni alloy — `Mineral.KAMACITE`'s own formula `(Fe,Ni)` is
   explicitly excluded from the strict mass-fraction check in `FormulaTest` because the
   notation does not carry a real ratio); `mineral_salts` (evaporite salts, several
   species); `sludge`/`tholin_clump` (kerogen-type organics, same as `Mineral.THOLIN`).
   These get a short translated note instead of invented numbers — the same honesty
   `Formula.tryParse` already has for kerogen, now visible on the item rather than only
   in a code comment.

Everything else — tools, machines, sensors, suits, gases (already read live off the
`GasAnalyzerItem`/`AnalyzerHud` instrument, which is the correct venue for something
that is not carried in a stack) — has no line, on purpose.

## 3. Where the data lives

One new Minecraft-free file, `sim/chem/Chemistry.java`, alongside `Formula` and
`Element` (rule 1). A single `Map<String itemId, Entry>`, `Entry` holding an optional
formula-derived `Map<Element, Double>` composition (used by shapes 1 and 2, aggregated
from `OreBody` where there is no single formula) and an optional note key (shape 3).
Built once from data that already exists — `Mineral.formula()`, `OreBody.chondrite()`/
`metalRich()`, `ConductorMaterial`'s own formulas are *not* pulled in here, since a
wire's chemistry is not what a player is asking about when they hold one, and pulling
it in would be adding a fourth shape for one item family with no real question behind
it. Kept out on purpose, not forgotten.

Rendering lives in `client/ChemistryTooltip.java`, one `ItemTooltipEvent` subscriber,
same shape as `TierTooltip`. Formula text is rendered with Unicode subscript digits
(`₀`–`₉`) so `Fe3O4` reads as `Fe₃O₄` without any font or texture work — ordinary
codepoints the default font already draws. `GuiTextTest` only restricts *drawn* text
inside `client/` (a canvas draw call with no width check); an `ItemTooltipEvent` line
is Minecraft's own tooltip list, the same mechanism `TierTooltip` and
`CrushedOreItem.appendHoverText` already use, so it is not in that guard's scope.

## 4. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | a pure substance (`silicon`); a pure substance sourced from an ore vein's own doc comment (`hematite_ore`, `chlorate_ore`); a mineral assemblage with no single formula (`asteroid_rock`, `metal_rich_ore`); real matter with no fixed formula at all (`metal_billet`, `tholin_clump`); a per-stack mixture read off a data component rather than the static roster (`crushed_ore` at both `OreGrade`s and several finenesses); an item with no entry at all (`wrench`, `eva_suit`) |
| **Player behaviours** | hover each variant above in an inventory; crush ore at `CHONDRITE` vs. `METAL_RICH` and compare the resulting composition lines; hold F3+H (advanced tooltips) — the line must not depend on it, since this is not debug information |
| **World events** | none — this is a static lookup plus one data-component read, with no ticking state to perturb it |
| **Expected** | a formula line appears only for shape 1 (substance); the elemental breakdown appears for shapes 1 and 2 and sums with the organic residue share to 1.0; shape 3 shows only its translated note, no invented numbers; the unlisted shape shows nothing, the same silent skip `TierTooltip` already uses |

**Mutations planned:** drop `Mineral.THOLIN`'s fold into `organicResidueFraction` and
let it silently vanish from the sum instead → `everyMixtureAccountsForAllOfItsMass`
goes red (the sum falls under 1.0); typo a digit in `OreBody.chondrite`'s or
`metalRich`'s fractions → `chondriteIsMostlyOxygenAndMagnesium` /
`metalRichHasMoreIronThanChondrite` go red (the ordering between iron and oxygen, or
between the two grades, flips); swap `hematite_ore`'s formula for a different oxide →
`theOreVeinFormulasMatchWhatModBlocksDocumentsThemAs` goes red; route `metal_billet`
through `NOTE_MIXTURE` instead of `NOTE_ALLOY` → `alloysAndOrganicsAreNotesNotInventedFormulas`
goes red.

No gametest: this is a static lookup rendered by a tooltip event, with no world state
and no player action beyond hovering — there is nothing here a `PlayerScenarios`
gametest would be exercising that `ChemistryTest` does not already cover from the data
side. Visual correctness (subscript rendering, line ordering, colour) is a `runClient`
gap named in `BACKLOG.md` already; added to `PLAYTEST.md` §CR for a by-eye check.

## Update — every item, not just the ones with a substance of their own

Reported directly: *"every item needs its own formula — and not only mod items, vanilla ones
this mod's own tree produces too."* §2's own line said outright that a tool or a machine "has no
entry, on purpose" — true of the original three shapes, and exactly the gap the report named.

**A fourth shape closes it: a real, derived assembly.** `Chemistry.deriveAssemblies()` walks
`CraftingTree.sources()` — the same real recipe data `ModRecipeProvider` already emits JSON
from — and for every `Shaped`/`Shapeless`/`Cooking` result with no hand-written entry, combines
its real ingredients' own chemistry, item-count-weighted, into a real elemental breakdown. A
wrench (an iron rod and an iron ingot) shows real iron; a suit shows real iron, chlorine and
sodium, off the same salvaged-circuit chemistry a control board already carries. This is not a
second hand-typed table — change a recipe's ingredients and the derived composition changes with
it, the same "real derivation, not retyped" discipline §2 shape 2 already held itself to for ore
mixtures. A named simplification (rule 8): every ingredient is weighted equally by item count,
never by its own real mass, since this project has no per-component gram figure for most
crafting ingredients (a control board and an iron rod are not the same real mass) — an even
average is the honest default rather than an invented one.

**`CraftingTree.Transformation` is deliberately excluded from derivation.** It names a real
*machine process* for reachability — sodium off a Downs cell, magnesium oxide off a second bake
of baked silicate, slag off a smelter's own flux reaction — not "made of the same substance as."
Deriving magnesium oxide's chemistry from baked silicate's own formula would simply be wrong; a
real reaction's product needs its own real, hand-written formula, the same way shape 1 already
required one. The one Transformation shape safely copied whole is a refill or a state change (a
topped-up gas tank, a snuffed torch) — the physical object has not actually changed, so its
chemistry is copied rather than re-derived.

**Vanilla items this mod's own tree can produce are covered too**, the report's second half:
`Chemistry`'s roster keys were always `"astronima:" + id`; a full `"namespace:path"` id now
passes through unchanged, so `minecraft:iron_ingot` (real iron, hand-written rather than derived
— see below), `minecraft:crafting_table`, `minecraft:furnace` and `minecraft:torch` (all three
genuinely derived from their own real Shaped/Shapeless recipes) sit on the same roster.
`ChemistryTooltip`'s own mod-only namespace filter is gone with it — the tooltip no longer cares
which namespace an item's id carries, only whether `Chemistry` has an entry for it.

**One real trap found deriving `minecraft:iron_ingot`.** `CraftingTree` declares it Cooking from
*both* `hematite_ore` (Fe₂O₃, 69.9% Fe by real mass) and `iron_powder` (already pure Fe) —
smelting is a real reduction reaction, not a phase change, so deriving from whichever recipe the
walk reached first made an ingot smelted from ore read as nearly a third oxygen. Fixed by
hand-writing `iron_ingot` as real, plain iron directly (real smelted iron drives the oxygen off,
whichever way it got there) — the same "a reaction product needs its own formula" rule the
Transformation exclusion above already states, just reached through a Cooking recipe instead.

**The alloys stopped being vague notes.** `iron_nickel_grains`/`metal_billet`/`tool_head` moved
off `NOTE_ALLOY` (now deleted, unreferenced) onto a real binary Fe/Ni alloy at
`ColdWorking.BASE_NICKEL` — the same representative-chondritic-feedstock number the forge's own
notes already cite, not a fabricated one. `mineral_salts` moved from a vague mixture note to
plain `NaCl`, the real halogen residue `ChlorateDecomposition`'s own doc comment already names.
An assembly note key is now generic (`NOTE_MIXTURE` for real matter with no fixed ratio,
`NOTE_MAGIC` for the astra tier's own explicitly-not-real-chemistry items) rather than the item
losing its entry outright, and propagates honestly: an assembly built partly from a note-only
ingredient (a torch's own tholins, an RTG's own deliberately unspecified isotope capsule) becomes
note-only itself rather than silently under-reporting the half of it that has no formula.

**Guard:** `ChemistryCoverageTest.everyProducibleItemHasAChemistryEntry` walks
`CraftingTree.sources()` the same way `NoDeadEndsTest`/`TierTest` already do and fails on any
producible id with no entry at all — 154 items were missing before this pass, 0 after. Also
`ChemistryTest`'s new `assembledToolsDeriveRealElementsFromTheirRealIngredients`,
`vanillaItemsThisModProducesAreCoveredToo`, `anAssemblyWithAnyNoteOnlyIngredientBecomesNoteOnlyItself`
and `alloysCarryTheirRealRepresentativeNickelFraction`.

**Mutations proven (rule 12):**
- Stop `assemble()` from setting `anyNoteOnly`/`anyMagic` when an ingredient has no real data
  (silently skip it instead of propagating) — `anAssemblyWithAnyNoteOnlyIngredientBecomesNoteOnlyItself`
  failed (1 of 12). Reverted.
- Remove the hand-written `minecraft:iron_ingot` entry, letting derivation resolve it from
  whichever `Cooking` recipe the walk reaches first (real risk: `hematite_ore`, 69.9% Fe, sits
  earlier in `CraftingTree` than `iron_powder`) — `vanillaItemsThisModProducesAreCoveredToo` and
  the wrench half of `assembledToolsDeriveRealElementsFromTheirRealIngredients` both failed
  (2 of 12), reproducing exactly the trap named above. Reverted.
- Change `iron_nickel_grains`'s alloy fraction from `ColdWorking.BASE_NICKEL` to `SEAM_NICKEL` —
  `alloysCarryTheirRealRepresentativeNickelFraction` failed (1 of 12). Reverted.
