# Plan — v0.55a The Carbonyl Refiner

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–21 — rather than recalling them.

Status: **built, wired and gated.** **Update:** the player-set temperature dial described
throughout §2–§7 below is gone — *"убери крутилки у машин сделай просто автоматически...
крутилки тупо бесполезны"*. `CarbonylRefinerBlockEntity#setpointK()` now runs the vessel at
{@code Carbonyl.DECOMPOSING_COMPLETE_K} continuously, the whole time there is a charge or held
gas: `Carbonyl.formingFraction` never falls away above its own threshold, so running hot the
whole batch still lifts nickel into the gas at full rate, and `decomposingFraction` is also 1 up
there, so nothing accumulates. The vessel is now structurally never in the `HOLDING` gap §4/§6/§7
below built the whole hazard around — `scenario_a_refiner_parked_in_the_gap_poisons_the_room`
drove that exact mistake through the real machine and has been removed because the mistake can no
longer happen; the underlying chemistry it proved (the gap forms poison and never destroys it) is
still guarded directly, Minecraft-free, by
`CarbonylTest#theGapBetweenTheTwoTemperaturesFormsPoisonAndNeverDestroysIt`. The rest of this
document is the original design and is left as written below for the history — read "the player
sets the temperature" as "the vessel now sets it" throughout §2–§7.

**Second update (PLAN.md rule 116):** "nothing accumulates" above was the intent, not yet the
fact — `Carbonyl.step`'s `breaking` fraction used to throttle decomposition by the same per-tick
`rate` as forming, so at this single always-both-saturated setpoint the held intermediate still
built up to a real, substantial peak (sequential kinetics, equal rate constants: about 1/e of a
whole charge) before draining, and `CarbonylRefinerBlockEntity.leak()` bled roughly 9% of an
entire charge's nickel and carbon monoxide for good on every run, correct operation included —
not merely when parked in the gap. Fixed: decomposition no longer shares forming's throttle once
past the gap, so it empties the same tick it forms rather than over dozens of them. The gap
hazard itself (§4/§6/§7, `theGapBetweenTheTwoTemperaturesFormsPoisonAndNeverDestroysIt`) is
unaffected — `decomposingFraction` is still exactly 0 there.

---

## 1. The idea PLAN already had, and why it is the best one in the phase

> *"**Carbonyl refiner (Mond process):** impure iron/nickel + CO ⇌ metal carbonyls → ultrapure
> metal, releasing the CO again. Uses the **toxic gas the player fears** as an industrial tool —
> CO pockets become valuable."*

Carbon monoxide has been a pure hazard for the whole game: it has toxicity thresholds, a dose
model, an ailment that names it, and no use whatever. This turns it into a tool.

**And it is a different kind of inversion from the two this project has already done.** The
combustion generator burnt a hazard; the sludge sold a nuisance. Here **the gas is not
consumed** — carbon monoxide goes in, carries the metal across, and comes back out. It is a
*carrier*, not a fuel. You need it once and keep it, and what you actually spend is heat, time
and attention.

## 2. The real process, which is genuinely this strange

The Mond process, 1890, and still how the purest nickel in the world is made:

```
50 °C    Ni  +  4 CO   →  Ni(CO)₄        the metal walks into the gas
230 °C   Ni(CO)₄       →  Ni  +  4 CO    and walks back out, pure
```

**Iron does not follow.** Iron pentacarbonyl needs far higher pressure to form, so at these
conditions the nickel leaves and the iron stays behind. That is precisely why the process
exists industrially, and it is what makes it a *separator* rather than a purifier:

| In | Out |
|---|---|
| Iron-nickel grains, 7 % nickel — whatever the rock gave you | **Pure nickel** and **iron**, apart |

## 3. Why that matters here, and it is not "purity is nice"

`ColdWorking.hardeningRate(nickelFraction)` already makes nickel content a real property of a
billet: **more nickel work-hardens faster, and spends its ductility faster with it.** Chondritic
metal is 7 %, a seam is 17 %, and the player has never been able to choose.

So the refiner does not hand out "better metal". It hands out **the choice** — you can now mix
the alloy you want for the tool you are making, instead of taking what the ore happened to
contain. The existing trade becomes a dial.

## 4. The hazard, and why it lands on machinery that already exists

**Nickel carbonyl is one of the most toxic industrial substances known** — far worse than the
carbon monoxide it is made from, dangerous at parts per million, and with a delayed onset that
makes it notorious. A refiner leaking is a genuinely frightening thing to have in a habitat.

Rule 7 asks for the instrument before the hazard, and **it is already built**: the analyzer
reads composition, `GasToxicity` grades it, `ContaminationVerdict` will name it and — because
nothing filters it — send the player to the purge valve. That whole chain was built two phases
ago for chlorine, and a new poison arrives to find its instrument, its diagnosis and its remedy
waiting. Nothing new is needed.

## 5. Why it is a v0.55 machine and not a v0.33 one

It needs **50 °C and 230 °C, held**, and something to hold them. The retort is a mirror pointed
at the sun and reaches 1287 K; it cannot *hold* a low temperature. What can is a heater, and a
heater needs electricity — which is why this machine belongs after the power tier and could not
have been built before it.

That also means its waste heat is already accounted for: it draws watts, and every watt drawn is
a watt into the room (v0.5's law). A refiner is another thing making the workshop warm.

## 6. Decomposition

```
C1  The chemistry     MC-free: what forms at what temperature, what comes back, what leaks
C2  The gas           nickel carbonyl as a species, with its thresholds
C3  The machine       two stages, a temperature the player sets, CO that cycles
C4  The hazard        leaking, and the existing instrument finding it
C5  Verification
```

### C1 · The chemistry

| | |
|---|---|
| **Does what** | Given a temperature and a charge, says how much nickel is carried, how much comes back, and how much carbonyl escapes as gas |
| **Fails how** | A window too wide makes the machine a button; too narrow and it is the retort's dial again with a worse failure |
| **Proven how** | Unit tests on the two temperatures and on the CO returning — the carrier must not be consumed |

### C3 · The machine

| | |
|---|---|
| **Does what** | Holds a temperature the player sets, cycles the charge through both stages, returns nickel and iron separately |
| **Player does what** | Feeds grains, pipes in carbon monoxide once, sets the temperature, draws power |
| **Player sees what** | Which stage it is in and what it is short of — CO, power, or the right temperature |
| **Fails how** | Held between the two temperatures: it forms carbonyl and never decomposes it, so the machine fills with the most poisonous thing in the game and eventually vents it |
| **Costs what** | Power, and the attention to hold a band |
| **Proven how** | A scenario running it correctly and one holding it in the gap, asserting the poison in the second |

## 7. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | too cold / forming / in the gap / decomposing / far too hot; CO present / absent; grains present / absent; powered / not |
| **Player behaviours** | sets it and walks away; holds it in the gap and wonders why nothing comes out; runs it with no CO; runs it in a sealed workshop and gasses themselves |
| **World events** | power failing mid-cycle; the room being purged while it runs |
| **Expected** | nickel and iron come out separately; the CO count is unchanged by a completed cycle; a machine held in the gap leaks carbonyl; the analyzer names it and sends the player to purge |

**The row that matters most:** *the carbon monoxide comes back.* If the process consumes it, it
is a fuel with an unusual name and the whole inversion — the hazard that becomes a permanent
tool — is gone.

**The second:** *stopping in the gap is dangerous.* Without it the temperature is a formality
and the machine is a button with a warm-up.

**Mutations planned, and the middle one took three attempts to land:**

| Mutation | Went red |
|---|---|
| Consume the CO instead of returning it | `scenario_a_refiner_parked_in_the_gap_poisons_the_room` |
| Close the gap entirely | the same scenario — *eventually*, see below |
| Let iron follow the nickel | `scenario_refining_separates_nickel_from_iron` |

## 8. What building it changed

**Three faults, and the third is the most interesting thing here.**

The iron was being destroyed. `finishBatch` pushed nickel and iron into one output slot, the
nickel filled it, and the iron vanished — in a machine whose entire point is that it is a
*separator*. It has two output slots now, for the same reason the magnetic separator does.

**The carrier test was measuring the wrong span.** It compared carbon monoxide before and after
a run that deliberately included a long leaking phase — and leaked carbonyl takes four moles of
CO with it, permanently. So the carrier *was* being returned and the test said it was not. The
loss is real and worth having: parking in the gap does not only poison the room, it eats the
resource that made the process worth building. The assertion now spans the clean cycle only.

**And the gap mutation could not fail, because the test derived the gap from the constants
being mutated.** The scenario picked its "in the gap" temperature as the midpoint of
`FORMING_COMPLETE_K` and `DECOMPOSING_K`; closing the gap moved the midpoint with it, so the
reading stayed inside whatever the gap had become and the mutation passed twice.

That is **rule 19's shape applied to a test** — *an answer must not be derived from something
that moves* — and it is worth writing down because it is invisible: the test looks more rigorous
for computing its input rather than hard-coding one. It now uses a fixed 130 °C, which the
design's own numbers put squarely between 80 and 180.

*(A first attempt at that mutation was also badly chosen: it made `decomposingFraction` return a
negative number in the gap, which the caller's `> 0` guard filtered out, so the model behaved
identically. A mutation that the code ignores proves nothing either.)*
