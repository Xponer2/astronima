# System Design — Heavy Water Extraction (v0.62, second half)

> **Before working from this document:** re-read PLAN.md rules 1, 8, 12, 13 (rule 1: Minecraft-free
> sim first; rule 8: name simplifications rather than hide them; rule 12: plan the test before
> writing it; rule 13: a sim class needs a real non-sim consumer, not just a `/astronima` hook).

Status: **built** — the sim layer (`HeavyWaterCascade`), its full test plan, `/astronima
heavywater`, and the real machine (`HeavyWaterCellBlock`/`BlockEntity`, the
`HEAVY_WATER_FRACTION` component, the panel, the JEI page, the crafting recipe and every datagen
site) are all in and green. Not yet checked in a running client — the honest gap every screen in
`design/ui-ldlib2-machines.md` carries too.
v0.62's own line: *"Heavy-water extraction: slow
multi-stage electrolysis/distillation cascade concentrating trace D2O from ice-melt water.
Deliberately industrial-scale patience — the endgame fission/beyond fuel starts accumulating now."*

---

## 1. The gap this closes

Every other machine phase in this mod converts a resource once: ore into metal, gas into polymer,
water into hydrogen and oxygen. Nothing here has ever asked a player to run the *same* process on
its *own output*, repeatedly, to slowly concentrate something already present in vanishing trace.
That is deliberate — v0.9 (Fission) needs a moderator, and a reactor that could be fed the instant
it was unlocked would have no economy behind it. This phase is the first deposit into that account.

## 2. The real physics

Natural water is not pure H₂O. About **156 parts per million** of its molecules (by mole fraction)
are HDO or D₂O — deuterium is real, and it is exactly this rare in every litre of water in the
solar system, ice-melt included. `HeavyWaterCascade.NATURAL_D2O_FRACTION = 1.56e-4`.

**Why electrolysis concentrates it at all.** Electrolysis breaks O–H bonds faster than O–D bonds —
the kinetic isotope effect, the same reason a D–H swap changes a reaction rate elsewhere in
chemistry. Ordinary water electrolyses away preferentially; the water *left behind* is measurably
richer in D₂O than what you started with. This is not a metaphor: it is the actual mechanism the
1934 Vemork plant (and every heavy-water plant since) used, real enough that it was a strategic
sabotage target in 1943.

**The maths is a cascade, on the isotope *ratio*, not the fraction.** One stage does not add a
fixed amount of purity — it multiplies the ratio of D₂O to H₂O by a real, measured constant, the
**separation factor** α. Historical electrolytic separation factors for water sit in the 5–8
range; this mod uses **α = 6.0** (`HeavyWaterCascade.ELECTROLYTIC_SEPARATION_FACTOR`), the same kind of
single declared-and-tested constant `Comminution`/`HeatBalance` already use elsewhere.

```
ratio r = fraction / (1 - fraction)        (D2O molecules per H2O molecule)
r(after one stage) = r(before) * α
fraction(after)     = r(after) / (1 + r(after))
```

Run that from natural water (156 ppm) and it takes **eight stages** to cross 99.5 % D₂O — a real,
checkable number (`log(target_ratio / natural_ratio) / log(6.0) ≈ 7.85`), not a tuned "feels
right" curve. `sim/chemistry/HeavyWaterCascade.fractionAfterStages(double startFraction, int
stages)` is exactly this formula, and it is exact enough that a unit test can assert the eighth
stage crosses 99.5 % and the seventh does not.

## 3. What is simplified, and said so (rule 8)

**One block does every stage, rather than a physical N-cell cascade.** The real 1934 plant was a
building: dozens of cells in series, because water only flows one way through a pipe. Requiring
the player to build and plumb eight (or more) separate blocks to run one campaign would be a
plumbing puzzle wearing a chemistry costume — the interesting number here is the *isotope maths*,
not pipe routing this mod's own wire/gas systems already cover elsewhere. `HeavyWaterCellBlock`
performs one stage per batch; feeding its own output back into its own feed slot *is* the cascade,
the same way running crushed ore back through the magnetic separator a second time is already
this mod's own idiom for "purify again."

**Yield loss per stage is real chemistry, named and then deliberately not enforced as an item
cost.** A real cascade loses most of its volume at every stage — `OUTPUT_FRACTION_PER_STAGE = 0.2`
and `BOTTLES_PER_BATCH = 5` are that real ratio, and `/astronima heavywater sweep` and this
machine's own JEI page both quote it. **The block itself does not consume five bottles a batch**
— it consumes one, the same item economy `WaterElectrolyzerBlockEntity` already has, for a
mundane reason worth naming rather than hiding: vanilla potion stacks cap at one item, so a feed
slot literally cannot hold five bottles to begin with. Modelling the real 5:1 loss as an enforced
item cost would need either a second, house-made "bulk water" item (a second water-carrying
concept sitting beside vanilla's own, the exact thing §5 already ruled out once) or a multi-slot
feed bay this phase's own single-feed/single-product shape does not have. Neither bought enough to
be worth it over the honest alternative: **one bottle in, one bottle out, one stage per batch** —
the patience the PLAN line asks for comes from needing eight real passes, each real batch-work
time, with the player manually feeding one machine's own output back into itself eight times, not
from a bulk item cost this mod's own inventory model cannot represent.

**The purity is carried on the item, not on the block.** A `heavy_water` item stack carries its
own D₂O fraction as a data component (`HeavyWaterContents`, a `double` in `[0, 1]`) — the same
"the number lives on the thing, not on the machine that made it" shape `METAL_QUALITY` already
uses for a forged tool. Feeding a partly-enriched bottle back in reads its own carried fraction as
the stage's starting point, so two players' bottles at different stages are genuinely different
items, not a machine-side counter that forgets what it was given.

## 4. What is *not* simplified

The isotope maths itself is exact, tested against the real formula, and the same constant α
applies at every stage — there is no "stage 6 is secretly easier" fudge. `Chemistry` is
Minecraft-free (rule 1) so a test can assert the whole curve without a level, a block entity, or a
running game.

## 5. Threading

- `sim/chemistry/HeavyWaterCascade` (new, Minecraft-free): the formula above, plus
  `bottlesConsumedFor(int fedBottles)` (`Math.max(1, fedBottles / 5)`) and
  `NATURAL_D2O_FRACTION`/`ELECTROLYTIC_SEPARATION_FACTOR`/`OUTPUT_FRACTION_PER_STAGE` as the three
  declared constants this whole phase rests on.
- `HEAVY_WATER_FRACTION` (new `float` data component) carried on the exact same vanilla water-bottle
  potion stack `WaterElectrolyzerBlockEntity.isWaterBottle` already recognises — not a new item.
  A bottle with no component is natural water (`NATURAL_D2O_FRACTION`, implicit); one stamped with
  the component is a partway (or finished) cascade product. This is a deliberate simplification
  (rule 8): a whole new item, its own model, texture and tooltip would be a second "water bottle"
  concept sitting beside vanilla's own for no reason the fiction needs — the number is what
  changed, not the container.
- `HeavyWaterCellBlockEntity`/`Block` (new `ProcessingMenu.Kind`, one feed slot, one product slot):
  feed is one ordinary water bottle (fraction implicitly `NATURAL_D2O_FRACTION`, no component) *or*
  one previously-enriched bottle (fraction read from the component); `finishBatch` computes
  `HeavyWaterCascade.fractionAfterStages(feedFraction, 1)` and stamps it onto the one output
  bottle's own component, consuming the one feed bottle — §3's own note on why this is one-for-one
  rather than the real 5:1 loss ratio.
- The panel reads and shows the *current* stage's own fraction as a live percentage — the honest
  number the player is actually cascading toward, in the same "instruments, not chat text"
  grammar every other machine screen here already uses (`feedback-visual-ui`).

## 6. Test plan (rule 12 — written before the tests)

Enumerated before writing anything, because the whole risk here is silent arithmetic drift in a
formula nobody will glance at twice after it ships:

1. **The formula matches its own derivation.** `fractionAfterStages(NATURAL_D2O_FRACTION, 0)` is
   the input unchanged (zero stages does nothing). `fractionAfterStages(NATURAL_D2O_FRACTION, 1)`
   matches a hand-computed value from the ratio formula to several decimal places.
2. **Monotonic increase.** Every additional stage strictly increases the fraction, for any
   starting fraction in `(0, 1)` — a cascade that ever went backwards would be a sign error.
3. **The named "eight stages" claim is real, not decorative.** Stage 7 from natural water is below
   99.5 %; stage 8 is at or above it — the exact number §2 and the PLAN line both cite, checked
   rather than asserted in prose only.
4. **Saturates, never exceeds 1.0 or goes negative.** Extreme stage counts approach but never
   cross the fraction's own valid range — a property test over many stage counts, not just the
   one number above.
5. **`bottlesConsumedFor` matches `OUTPUT_FRACTION_PER_STAGE` and never rounds to zero.** Feeding
   1–4 bottles still consumes 1 (the stated floor); feeding 10 consumes 2; feeding 39 consumes 7 —
   the boundary the "minimum 1" floor exists for.
6. **Player-scenario (rule 11), once the block exists:** running eight batches of a cascade
   starting from plain water bottles, each batch's output fed into the next, produces a final
   bottle whose carried fraction crosses 99.5 % — the end-to-end claim, not just the unit formula.

## 7. Mutations proven

**A real bug, found live rather than planted.** `neverExceedsValidFractionBoundsEvenAtExtremeStageCounts`
failed on the first run, before this document's own code had ever been played with:
`Math.pow(6.0, stages)` overflows to infinity somewhere past ~400 stages, and IEEE 754 defines
`infinity / (1 + infinity)` as `NaN`, not `1.0` — which then fails every bounds check downstream,
silently, since `NaN` compares false against everything. Fixed by returning `1.0` directly once
the ratio has gone infinite (physically "fully enriched," which is exactly what an unreachable
stage count should mean).

**A planted mutation, to check the headline claim specifically.** `ELECTROLYTIC_SEPARATION_FACTOR`
was changed from `6.0` to `3.0` — a wrong but plausible separation factor, not an absurd one — and
`eightStagesFromNaturalWaterCrossNinetyNinePointFivePercent` failed exactly as expected (eight
stages at α=3 falls well short of 99.5 %). Reverted after confirming the failure. Between this and
the organic bug above, every claim §6 makes has now actually been watched fail once, which is the
whole point of rule 12: a test suite nobody has seen fail is a test suite nobody has verified.

## 8. Phasing — done

Built in two passes: the sim layer and `/astronima heavywater` first (rule 13's honest first
consumer, the same role `/astronima fluidbed sweep` played before `FluidizedBedBlock` existed),
then the real machine from §5 in full — `HeavyWaterCellBlock`/`BlockEntity`, the
`HEAVY_WATER_FRACTION` component on the vanilla water bottle, `MachineBody`'s own two-line
readout, the JEI page, and every datagen/reachability site (`CraftingTree`'s own `Shaped` entry
and usage note, `Tiers` placement, block loot/tags/model/language). Verified the same way every
other machine in `design/ui-ldlib2-machines.md` was: `compileJava`/`compileTestJava`/`test` all
green, not yet checked in a running client.
