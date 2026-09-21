# Plan — The Oxygen Economy

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–21 — rather than recalling them.

Status: **built and gametested.** §2's retort decomposition is `sim/ore/ChlorateDecomposition`
+ `SolarRetortBlockEntity.finishChlorate`, guarded by `bakingChlorateMakesBreathableOxygen`. The
mirror aims itself now (no player-set focus dial — see `design/calibration.md`), and the
never-spoils invariant that used to need a gametest of its own is now proven for every sunlight
level by the Minecraft-free `RetortAutoFocusTest`. §7's bank is `GasTankBlockEntity` +
`GasTankBlock.useItemOn`,
guarded by `scenario_charge_a_bottle_off_a_vessel`. Found stale — marked "plan" — while auditing
the oxygen economy for `design/progression-economy.md`; corrected rather than left for the next
person to rediscover. Original report, for the record: *«кислородная свеча слишком мало, нужно
расширять геймплей»*.

---

## 0. What is actually wrong, measured

| | |
|---|---|
| Consumption (resting, at the 60× scale) | 65.7 mol/h |
| Consumption (working) | 197 mol/h |
| One chlorate candle | 100 mol → **91 min resting, 30 min working** |
| Candle costs | 4 chlorate powder **+ 1 iron ingot** |
| Therefore | ~23 min of resting life per chlorate crystal; ~8 min if you are working |

So every half hour of active play means finding four chlorate crystals **and smelting iron**.

**The number is not the real problem.** Doubling the yield would buy an hour and change
nothing: the loop is *find chlorate → craft candle → burn candle → find chlorate*, and there
is no decision anywhere in it. It is the only system in this mod with no engineering in it at
all — the plumbing has pressure and routing, the ore chain has two axes and a grind, the
airlock has commissioning, and oxygen has a treadmill.

**And the iron cost is worse than it looks.** Iron is the metal everything else is made of, so
breathing competes directly with tools. That is a tension a survival game can have on purpose,
but not one nobody chose.

## 1. What is scientifically available before power exists

Worth writing down, because it is what rules most of the obvious answers out. Electrolysis —
of water, of brine, of molten oxide — is how oxygen is really made, and every one of those
needs electricity, which is v0.5. So the honest pre-power list is short:

| Route | Real? | Available now? |
|---|---|---|
| Chlorate/perchlorate decomposition | yes — every SFOG canister, ISS and submarines | **yes** |
| Water electrolysis | yes | no — power (v0.6) |
| Molten oxide electrolysis of silicate | yes, and the plan schedules it | no — power (v0.33 tier 3) |
| Two-step thermochemical water splitting (ceria, ZnO) | yes | **no — needs 1500–2000 K; the retort reaches 1287 K** |
| Superoxide (KO2) CO₂→O₂ exchange | yes, mine-rescue gear | no — KO2 is made *by burning potassium in oxygen you do not have* |
| Plants / algae | yes | no — v0.75 |

**And the oxygen already in the habitat is being thrown away.** CO₂ is 73 % oxygen by mass,
and the LiOH scrubber locks it into carbonate for good. Recovering it is exactly what the ISS
does and exactly what PLAN v0.6 schedules — with electrolysis. So the loop cannot be closed
yet, and pretending otherwise would be inventing chemistry.

**Conclusion: the pre-power economy has to be built on chlorate.** The fix is not a new
substance, it is to make chlorate into a *process* with decisions instead of a recipe.

## 2. The change — the solar retort decomposes chlorate

Sodium chlorate gives up its oxygen at about **500 °C (≈770 K)**. The retort reaches **1287 K**
at full sun and full focus. So the machine that already bakes water out of rock can decompose
chlorate directly, and a candle stops being the only way to breathe.

**A candle is a chlorate bed that heats itself.** The iron powder in it is *fuel* — it burns to
sustain the decomposition, because an emergency canister has no other heat source. Given a
solar furnace you do not need the fuel, which is why this route drops the iron cost: **it is
not a discount, it is the reason the iron was there.**

### Why this is not the retort reskinned (rule 8)

The verb looks the same — find the window on the dial — but everything that makes it a
decision is different:

| | Water from serpentine | Oxygen from chlorate |
|---|---|---|
| **Window** | 670–970 K, sintering above 1120 | **773–873 K — a narrow slice sitting *inside* the water window** |
| **Overshoot costs** | the charge fuses and keeps its water | **chlorine gas into your habitat** |
| **Feed** | tailings, rock — bulk, everywhere | chlorate — scarce, and you carry it |
| **Product goes** | into the room as vapour, then a dehumidifier | into the room as the air you breathe |

**And the windows overlap, which is better than them being far apart.** Chlorate's 100 K band
sits inside the water window's 450 K, so roughly a fifth of the settings that bake rock are
also safe for chlorate — the trap is real but not a formality, and the dial parked where rock
comes out properly dry (above 970 K) is comfortably into the chlorine. Corrected here after
`theSameDialReadsDifferentlyForRockAndForChlorate` failed against the first draft of this
paragraph, which claimed any rock setting would gas you.

The overshoot is the real difference and it is real chemistry: heated too hard, chlorates
disproportionate and the halogen comes off as **Cl₂** rather than staying as salt. Chlorine is
already a modelled toxic gas in `sim/tox`, and the analyzer already reads room composition —
so the hazard arrives with its instrument already built (rule 7).

**That turns the dial from "find the window" into "find the window or poison yourself",** on a
machine the player has already learned, with a feedstock they already have a reason to hunt.

### What the player gains

- **Oxygen stops costing iron.** Breathing no longer competes with tools.
- **A reason to build a second retort, and to put it where the sun is** — which the thermal
  phase is about to make an interesting place to be.
- **A real choice per crystal:** a candle is portable, instant and self-heating and works at
  night in a hole; the retort is cheaper per crystal, needs sun, a sealed room and attention,
  and can gas you. Neither is strictly better.

## 3. Decomposition

```
O1  The chemistry      MC-free: yield, window, and what comes off when it is too hot
O2  The retort's second feed   chlorate as a charge, with its own window on the dial
O3  The hazard         chlorine into the room, and the panel saying so before it happens
O4  Balance            what a crystal is worth by each route
O5  Verification
```

## 4. Test plan (rule 12 — written first)

| Enumerate | Rows |
|---|---|
| **Variants** | below the window (nothing), in it (oxygen), above it (oxygen **and** chlorine), far above; charge present / absent; sealed room / vacuum |
| **Player behaviours** | feeds chlorate at the water setting and gasses themselves; hunts the window; runs it at night; runs it in an unsealed room |
| **World events** | sun moving off the mirror mid-batch; the room being evacuated by the airlock next door |
| **Expected** | oxygen only inside the window; chlorine strictly above it; nothing at all without sun; a crystal is worth more here than as a candle |

**The row that matters most:** *the window produces oxygen and the overshoot produces
chlorine.* If overshooting is merely less efficient, the dial is a slider again and this is
the retort with different constants.

**The second:** *a crystal is worth more through the retort than through a candle.* If it is
not, nobody will ever build this and the treadmill stands.

**Mutations planned:** make chlorine come off inside the window → the window test goes red;
make the yields equal → the balance test goes red.

## 5. Deliberate simplifications, named

- **No perchlorate as a separate species.** Real chlorate decomposition goes through
  perchlorate as an intermediate and the mod has no NaClO₄ item. Modelling the intermediate
  would add a substance nobody can act on.
- **The loop stays open.** The oxygen in exhaled CO₂ is still lost to the scrubber. Closing it
  is v0.6 and needs power; doing it here would be inventing chemistry to dodge a tier.

---

## 6. The opening, measured — *«невозможно копать»*

Reported from play: every broken block drops the pressure, and breathing fails after ten
blocks or fewer. **The report is exact, and the arithmetic is worse than it sounds.**

A mined block adds a cubic metre to the room and no gas comes with it. At the breathable
floor that is `pV/RT = 16 000 · 1 / (8.314 · 293)` = **6.57 mol of oxygen per block**, forever,
just to stand still where the rock used to be.

| | |
|---|---|
| Crew module interior (`SpawnHandler`) | 7 × 4 × 7 = **196 m³** |
| Charged with Earth air | 1712 mol O₂, ppO2 **21.3 kPa** |
| Dilution headroom before hypoxia (21.3 → 16 kPa) | **65 blocks** |
| One oxygen candle (100 mol) | **15 blocks** |
| Recharging the module from empty | 1287 mol = **12.9 candles** |
| Candles in the starting kit | 4 carried + 1 fitted = **76 blocks** |

So the module's slack runs out after sixty-five blocks — about one room — and from then on the
entire remaining oxygen supply of the game is **seventy-six blocks of digging**, which is not
enough to reach the ore chain that makes more.

### The structural fault

**There is no oxygen source in this mod. There is one battery and several wires.**

`OxygenCandleBlockEntity` is the only `addGas(OXYGEN, …)` in the whole of `src/main`. The suit
tank does not make oxygen — `EmptyOxygenTankItem` *takes 12 mol out of the room you are
standing in* and hands it back later. The airlock's pump moves gas between rooms. The retort
makes water. Every one of these is a wire. So the opening is a strictly decreasing quantity
with no loop anywhere in it, and the entry price of the loop — chlorate *and* an iron ingot,
therefore crusher, separator and forge, all of them built and placed in volume that must
itself be pressurised — costs more oxygen than the player is ever given.

### And the deeper mistake: the mine is pressurised

Nobody pressurises a mine. You dig in vacuum, in a suit, and the airlock is the boundary — and
this mod already has suits, airlocks, pumps and pressure vessels built. The reason the player
is instead mining their own habitat wider is that suited work is not survivable:

- the suit tank holds **12 mol — eleven minutes**, and
- it can be filled **only from a pressurised room**, i.e. only out of the air you live in, and
- there is no bulk oxygen store to draw on instead.

So the game quietly forces the one behaviour its own physics punishes hardest.

## 7. The fix — a source, a bank, and a reason to dig in vacuum

Three changes, and they are one system rather than three balance knobs.

| | What it does | Why it is not just a bigger number |
|---|---|---|
| **The retort decomposes chlorate** (§2) | the **source** — 4000 g of NaClO₃ per charge = **56 mol**, and **no iron** | it is a window to find, with chlorine as the cost of getting it wrong |
| **Bulk storage, and suit tanks filled from it** | the **bank** — a charged cylinder, not the air you breathe | refilling stops taxing the habitat, which is what made EVA self-defeating |
| **Vacuum mining becomes the intended way** | the **reason** — an unpressurised drift costs nothing to extend | it makes the airlock the boundary it was built to be |

**What changes for the player, in the terms of the complaint:** a mined block stops costing
6.57 mol, because the drift it extends was never pressurised. Digging costs *suit time* and
*tank charges* — both renewable off the retort — instead of costing the habitat's air.

**And the number that has to hold:** a chlorate crystal must be worth several candles through
the retort, not a few percent more. Pinned by
`aCrystalIsWorthMoreThroughTheRetortThanAsACandle`, which on its first draft passed by 1.5 %
on an 1800 g charge and was therefore proving nothing.

## 8. Test plan for §7 (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | retort loaded with rock / chlorate / nothing; dial cold, in the window, just past it, far past it; receiving room sealed / open to space; a vessel holding oxygen / holding none |
| **Player behaviours** | loads chlorate and leaves the dial where the rock wanted it; hunts the chlorate window; charges a bottle off a vessel; charges one off the room; **cuts out through the vestibule with the inner door shut — and with it open** |
| **World events** | night falling mid-batch; the tunnel growing block by block |
| **Expected** | oxygen into the room only inside the window; chlorine strictly above it; a bottle charged off a vessel does not touch the habitat's air; a drift extended behind a shut bulkhead leaves habitat pressure unmoved |

**The row that matters most:** *digging behind a shut inner door leaves the habitat's pressure
alone.* That is the reported bug in one sentence, and if it does not hold, none of the rest of
this matters — the player still cannot get out.

**The second:** *a chlorate charge is worth several candles, not a few percent more.* The first
draft of that assertion passed by 1.5 % and was proving nothing.

**Mutations planned:** let the vestibule's inner door count as sealed while open → the digging
row goes red; make the vessel fill draw from the room instead → the bottle row goes red; give
chlorate the water window → the overshoot row goes red.
