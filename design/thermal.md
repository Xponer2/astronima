# Plan — v0.4 Heat & View Factors

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–21 — rather than recalling them.

Status: **complete.** T1–T5 are built, connected and gated. `Atmosphere.relaxTemperature` runs
the real balance for sealed rooms; cold now costs the player something, through a core
temperature that falls over tens of minutes with the reading on screen the whole time.

---

## 0. What is there now, and what it is standing in for

`sim/ThermalRelaxation` says so itself:

> *"**Interim model.** Until the thermal phase gives rooms real heat capacity, radiators, and
> heaters, the surrounding structure is treated as an infinite bath at a fixed temperature.
> That is the conservative choice: it prevents heat accumulating without inventing a freezing
> mechanic players have no way to counter yet."*

So today a sealed room is dragged toward 293 K no matter what, and an unsealed one toward the
rock's temperature. Heat is a *damper*, not a resource. Nothing you build changes it, nothing
you do costs it, and the one place temperature genuinely matters — the retort's window — gets
its heat from a mirror rather than from the room.

That interim note also contains the rule this whole phase has to obey.

## 1. The real mechanism, and why an asteroid makes it interesting

**There is no convection to space.** A habitat on Earth loses heat by conduction into air and
ground; a habitat in vacuum can only *radiate*. Radiated power goes as the fourth power of
temperature (Stefan–Boltzmann), against a sky at 2.7 K — so the loss is enormous at first and
falls away sharply as the surface cools, which is why spacecraft equilibrate cold rather than
freezing instantly.

**And it depends entirely on what a surface can see.** A face looking at open sky radiates
freely. A face looking at rock a metre away exchanges with the rock and nets nearly nothing. A
face looking at another radiator is worse than useless. That is the *view factor*, it is the
single most counter-intuitive thing about spacecraft thermal design, and it is what PLAN
adopts as this phase's refinement:

> *"a radiator's efficiency scales with what its face sees — open dark sky = 100 %, sunlit
> half of the day = reduced, facing rock/another radiator ≈ 0."*

**The consequence that makes it a game mechanic rather than a number:** burying a habitat is
warm, and exposing it is cold. Both are things a player already does for other reasons, so
the thermal layer gives the shape of a base a second meaning — exactly the way the winnowing
table gave the crusher's dial a second meaning.

## 2. Decomposition

```
T1  The balance        MC-free: capacity, radiative loss, view factor        ← built
T2  The instrument     reading a temperature before it can hurt you          ← next
T3  The counter        waste heat from crew and worked machines  ← decided, §T3
T4  The hazard         cold that actually costs the player something
T5  Insulation         not a polish: part of the counter, §T4/T5
T6  Verification
```

**The ordering is forced by rule 7, and it is the whole reason this document exists before
any wiring.** T4 is a danger, so its instrument (T2) and its counter (T3) must ship *in the
same phase* — and in this project's terms, that means the freezing must not be connected
until there is something a player can do about it. `ThermalRelaxation`'s note has been holding
that line for months and it is right.

So T1 lands alone: a tested model with no consumer yet. That is not the rule-13 failure it
resembles — rule 1 explicitly asks for exactly this order ("physics implemented and tested in
MC-free `sim/` before wiring"), and the alternative is wiring a hazard first and bolting the
counter on afterwards.

### T1 · The balance *(built)*

| | |
|---|---|
| **Does what** | Given a volume's temperature, its exposed area and what that area sees, says how much heat leaves in a second and what that does to the temperature |
| **Player does** | Nothing directly |
| **Player sees** | Through T2 |
| **Fails how** | A model that froze a habitat in seconds, or one that never cooled at all, would both be unplayable — and both are easy to write |
| **Proven how** | Unit tests on the physics *and on the timescales*: a bare hull must cool over minutes, not ticks; burying it must visibly slow that; the fourth-power law must actually bite |

**The one modelling decision worth stating.** The structure has vastly more heat capacity
than the gas — a habitat's walls hold hundreds of times the thermal mass of the air inside —
so the *air* is not what cools. Modelling only the gas would make a room's temperature swing
wildly every time a door opened. So a room's thermal mass is its shell, and the gas rides
along with it, which is also why the interim bath model felt plausible for so long.

### T2 · The instrument *(next)*

Temperature already reaches the player: the analyzer reads it, the crosshair readout shows
the retort's. What is missing is the *rate* — a room at 280 K and falling is a different
situation from one at 280 K and steady, and only one of them needs acting on. PLAN's IR
thermometer belongs here.

### T3 · The counter — **decided: waste heat, and no heater block**

The question was what supplies heat in a tier with no power. Answered by looking at what
actually keeps a real habitat warm, which is not a heater:

**Crew and equipment are the heat source, and shedding heat is the hard problem.** The ISS
carries enormous radiators because a sealed can with people and machines in it *overheats*. A
human is a poor engine — about a fifth of intake becomes work and the rest is heat — so a
resting adult is ~100 W and hard work is three or four times that. Hand-cranked machinery is
even simpler: crushing rock and working metal turn the operator's effort into friction and
deformation, all of which stays in the room.

So there is no heater to invent. **The room is warm because you are in it, working.** Three
things follow, and all three are why this is the right answer rather than the convenient one:

- It costs nothing new to craft, so cold does not gate behind another machine.
- It reuses the exertion the breathing model already computes — one metabolic rate with two
  consequences, rather than two numbers that can drift apart.
- It gives the workshop a reason to be *where you live*, which is a placement decision and
  therefore a mechanic rather than a resource bar.

A solar collector was the alternative and is rejected: it is the retort's verb again (point a
mirror at the sun), it only works by day, and it would make the answer to cold "build another
machine" rather than "arrange your base".

### T4 · The hazard · T5 · Insulation — **and T5 is part of the counter, not a later polish**

The arithmetic moved insulation forward. For a 125-block habitat (150 m² of hull):

| Situation | Loss at 293 K | Settles at |
|---|---|---|
| On the surface, exposed | **21 900 W** | −156 °C even insulated and working |
| Buried, bare machined hull | **12 000 W** | −59 °C with someone living in it |
| Buried **and insulated** | **600 W** | −47 °C resting… **+13 °C working, with one machine going** |

So the answer to cold is all three at once: **bury it, insulate it, and be in there doing
something.** No single one of them is enough, which is a far better shape than a heater with
a switch — and it is what a real habitat does.

**And the row that makes it fair rather than merely harsh:** equilibrium is where the room is
*going*, not where it will be when you wake up. The shell holds enough heat that an insulated
buried habitat drifts down over many hours, so sleeping is safe and neglect is not. Pinned by
`aWarmInsulatedHabitatSurvivesANightWithNobodyWorking`.

## 2b. Per-leaf plans (rule 10 — written before any of this was built)

The phase is wired in one slice: **geometry, heat sources, insulation and the instrument
together, and the hazard afterwards.** Rule 7 forbids landing the danger before its counter,
and the arithmetic in §T4/T5 says the counter is all three of burying, insulating and being
in there working — so none of them can be the thing that ships later.

### T2a · The room learns what it can see

| | |
|---|---|
| **Does what** | During the room scan, each boundary face is classified by stepping **one cell outward from the shell**: another solid block means the room is buried against rock or a double wall and that face conducts; anything else means it faces vacuum and that face radiates |
| **Player does what** | Digs in, or builds on the surface. Nothing new to learn — the decision already exists for every other reason |
| **Player sees what** | Through T2b: the thermometer names the *reason* ("mostly buried", "open to sky"), not just the number |
| **Learns it how** | In-world consequence: the same habitat is warmer once it is covered, and the instrument says which faces are doing it |
| **Fails how** | A room whose faces are all misread settles at the wrong temperature and nothing says why. The visible symptom is a buried base that behaves like an exposed one |
| **Proven how** | A scenario that builds one box in the open and one buried in stone and asserts the buried one reports fewer exposed faces — and then that it holds its heat |

**The simplification, named:** looking one cell out means a two-block-thick hull reads as
buried. That is not a bug worth fixing — a double wall genuinely *is* better insulated, so
the cheap rule and the physics agree.

### T3 · The counter — crew and worked machines

| | |
|---|---|
| **Does what** | Adds `metabolicWatts(exertion)` for an occupant and `machineWatts(n)` for machines being worked, into the room's balance. A resting adult is ~100 W; hard work is three or four times that; hand-worked machinery puts the operator's effort into the room as friction |
| **Player does what** | Lives and works in the room. That is the entire interaction, and it is the point |
| **Player sees what** | The thermometer's trend arrow turning from falling to steady while they work |
| **Learns it how** | In-world: the workshop is warm and the store room is not |
| **Fails how** | Heat that does not arrive leaves every room drifting to equilibrium regardless of what is happening in it, which reads as the thermal layer being scenery |
| **Proven how** | A scenario running the same room with and without a worked machine and asserting the temperatures diverge |

### T5 · Insulation — a hull plate that does not conduct

| | |
|---|---|
| **Does what** | An insulated hull plate: same sealing, far lower U-value. Multi-layer insulation is what every real spacecraft is wrapped in, and it is the difference between −59 °C and +13 °C in the table below |
| **Player does what** | Builds the shell out of it, or re-skins an existing one |
| **Player sees what** | The thermometer's reason line naming insulation, and the equilibrium moving |
| **Learns it how** | The recipe sits next to the hull plate; the consequence is immediate and measurable |
| **Fails how** | Insulating only some faces helps only in proportion — which is correct, and the instrument has to make that legible rather than looking broken |
| **Proven how** | A scenario insulating a room's shell and asserting it holds heat the bare one loses |

### T2b · The instrument — the *rate*, not the temperature

| | |
|---|---|
| **Does what** | Temperature already reaches the player (analyzer, crosshair readout). What is missing is which way it is going: a room at 280 K and falling is a different situation from 280 K and steady, and only one needs acting on |
| **Player does what** | Holds the thermometer, in the room |
| **Player sees what** | Three things: the temperature, the **trend**, and where it is heading — plus the one-line reason, which is what turns a number into a decision |
| **Learns it how** | It is the same shape as the gas analyzer they already carry |
| **Fails how** | An instrument that reports only the current number leaves cold indistinguishable from cooling, which is the whole failure this rule-7 obligation exists to prevent |
| **Proven how** | Unit tests on the reading itself, and a scenario asserting a cooling room reads as falling while a heated one does not |

### T4 · The hazard — hypothermia, as a clock rather than a wall

| | |
|---|---|
| **Does what** | The body gets its own heat balance: metabolism in, conduction out through whatever you are wearing, against the air of the room you are standing in. What it produces is a **core temperature**, and the harm is graded by that rather than by the thermometer on the wall |
| **Player does what** | Notices the core reading falling, and does one of the things that fixes it: go somewhere warmer, put the suit's thermal layer back together, or work |
| **Player sees what** | Their core temperature, on the vitals HUD, falling for tens of minutes before anything hurts — the same shape as the oxygen reserve, and for the same reason |
| **Learns it how** | The ailment names it and names the remedy, as every other ailment already does |
| **Fails how** | Standing in a cold room until the core is down four degrees. The failure is gradual and reversible right up to the end, which is what makes it fair |
| **Proven how** | Unit scenarios on the model, plus the wiring guard — a harness player cannot take damage (rule 14), so the amount is asserted in unit tests and the *calling* is asserted by `PhysiologyWiringTest` |

**Why a core temperature and not the room's.** The path that exists today classifies the
*room* and harms immediately below 5 °C. That makes a cold room a wall you bounce off rather
than a clock you can read: you either can be in there or you cannot, and there is nothing to
watch and no interval in which to act. Real hypothermia is a body cooling over tens of
minutes, and the arithmetic is friendly to a game — a human is about 245 kJ/K, so a hundred
watts of net loss costs a degree in forty minutes and a *kilowatt* costs one in four.

**So the same room is survivable for a while and lethal eventually,** which is the difference
between a hazard and a barrier — and it is the shape the oxygen reserve already has, so the
player has learned to read it.

**And it retires a simplification the code itself flagged.** `applyThermalExposure` says of
its own suit check: *"A working layer removes the effect outright rather than reducing it.
That is a simplification the full thermal tier will replace with a real heat balance."* This is
that tier. The thermal layer stops being a gate and becomes what it physically is — a
**conductance**: bare skin sheds heat about eight times faster than an intact suit, which
makes a broken layer dangerous without making an intact one a certificate of immunity.

**The third consequence of one exertion.** Working already costs oxygen (v0.31) and already
warms the room (T3). It now also warms *you*, from the same `exertionOf`. Three consequences,
one number, and no way for them to drift apart.

## 3c. Test plan for T4 (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | room at shirtsleeve / mildly cold / deeply cold / vacuum-adjacent; suit thermal layer intact / stripped / no suit at all; resting / working; core already normal / already depressed |
| **Player behaviours** | stands in a cold store room "just for a minute"; works in it instead; walks back into the warm; keeps going with a stripped thermal layer; sleeps in a cool habitat |
| **World events** | the room cooling while they are in it; walking between two rooms of different temperature |
| **Expected** | a comfortable room holds the core steady; a cold one drops it over tens of minutes, not seconds; working slows or reverses the drop; an intact suit slows it greatly but does not stop it; warming back up recovers |

**The row that matters most:** *a cold room takes tens of minutes, not seconds.* If the core
falls in seconds this is the old wall wearing a new number, and every remedy in the list
becomes unreachable before the player can reach it.

**The second:** *working reverses it in a merely cool room.* That is what makes T3's counter a
personal decision as well as an architectural one, and if it does not hold, the only answer to
cold is to leave — which is the barrier again.

**Deliberately uncovered:** hyperthermia. The suit's existing hot-side path is unchanged and
this phase is about cold; folding both into one model now would be inventing a mechanic
nothing in the game currently produces.

**Mutations planned:** make the suit's thermal layer a gate again → the intact-suit row goes
red; drop the body's heat capacity to something small → the timescale row goes red; ignore
exertion → the working row goes red.

## 3. What each slice retired

Both notes this document was carrying have now been discharged, which is worth recording
because both were promises the code made about itself.

| The note | Where it lived | What discharged it |
|---|---|---|
| *"the surrounding structure is treated as an infinite bath… until the thermal phase gives rooms real heat capacity"* | `ThermalRelaxation` | T1–T3 + T5. `ThermalRelaxation` is now only what an **unsealed** volume does, which is the one case it was always right about |
| *"A working layer removes the effect outright rather than reducing it… a simplification the full thermal tier will replace with a real heat balance"* | `applyThermalExposure` | T4. The thermal layer is now a **conductance**, not a gate |
| *"if T3 is not built, T1 is dead weight and should be deleted"* | this document | T3 was built |

**And one authority per hazard.** `applyThermalExposure` now owns only the *hot* side;
everything below `HOT_STRESS_C` is `Hypothermia`'s. Leaving both in would have given one
danger two models, two thresholds and two different answers — which is the shape of every
identity bug rule 16 is about.

## 3d. What building T4 changed

**The first draft modelled a naked person, and the tests caught it as a gameplay fault rather
than a physics one.** Bare skin is about 8 W/m²/K, which puts break-even at **26 °C** — so a
player would have chilled slowly and forever inside their own shirtsleeve habitat. That is
perfectly true of a nude human and a completely wrong description of someone in coveralls,
which is what the crew of a mining vessel is wearing. At 3.7 W/m²/K the numbers land where the
design wants them:

| | Break-even ambient |
|---|---|
| Clothed, resting | **+18 °C** — a warm cabin holds you, a cooling one starts a clock |
| Clothed, working | **−12 °C** — effort is a real remedy, exactly as T3 promised |
| Suited, resting | **−23 °C** |
| Suited, working | **−134 °C** |

**And the join nobody was checking.** A room that gets cold and a person who chills in cold
rooms only add up to a mechanic if the temperature the room actually reaches is below the
temperature a person can actually sustain — one number against another, with neither model
looking at it. `scenario_a_neglected_habitat_gets_cold_enough_to_hurt` is that assertion and
nothing else: above the line the whole of T4 is unreachable code.

## 3b. Test plan for the wiring slice (rule 12 — written before these tests)

T1's plan below covered the model. This covers connecting it, which is a different set of
ways to be wrong: the model can be perfect and the room still read its own walls backwards.

| Enumerate | Rows |
|---|---|
| **Variants** | a shell entirely in rock / entirely in vacuum / half each; bare plate / insulated / partly insulated; a room with nobody in it, someone resting, someone working a machine; sealed / unsealed / over-cap |
| **Player behaviours** | digs the habitat into the rock; builds it on the surface; re-skins one wall in insulated plate and expects a proportional gain; leaves a machine idling and expects it to heat the room |
| **World events** | a wall broken open mid-cool; the room rescanned after a block is placed; save and reload |
| **Expected** | a buried room cools far slower than an exposed one; insulating part of a shell helps in proportion to the part; cranking a machine warms the room and idling one does not; an unsealed volume still tracks the rock and does not run a radiative balance |

**The row that matters most:** *a buried room cools far slower than an exposed one.* That is
the mechanic — the reason the shape of a base becomes a decision — and if the one-cell-outward
rule reads faces wrongly it fails silently, with every number still looking plausible.

**The second:** *cranking warms the room and idling does not.* The counter has to be something
the player <em>does</em>, not something they place, or T3 is a heater block wearing a costume.

**Deliberately uncovered:** the exact equilibrium temperatures in the §T4/T5 table. They are
arithmetic on `HeatBalance`, already covered by T1's own tests, and pinning them again at the
world level would be asserting the same multiplication twice.

**Mutations planned:** make every face read as exposed → the buried row goes red; make
`uValue` ignore its argument → the insulation row goes red; charge work heat on every tick
rather than only while cranked → the idling row goes red.

## 4. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | a hull seeing open sky / half-buried / fully buried; hot / cold / at equilibrium; large room / small room; zero exposed area |
| **Player behaviours** | builds on the surface; digs in; buries one side against rock; builds two habitats touching |
| **World events** | day and night on the surface; a wall broken open |
| **Expected** | radiated power rises steeply with temperature; burying reduces it in proportion to what is covered; a fully buried room loses nothing; nothing ever goes below the sky's own temperature |

**The row that matters most:** *the timescale is playable.* A model that is physically perfect
and cools a habitat in four seconds is wrong for this game, and it is the failure a
Stefan–Boltzmann term produces if the thermal mass is the air rather than the shell.

**The second:** *a buried room does not cool.* That is the mechanic — the reason base shape
becomes a decision — and if it does not hold, the view factor is decoration.

**Mutations planned, and each hit exactly what it was predicted to:**

| Mutation | Went red |
|---|---|
| Ignore the view factor (everything sees sky) | `aFullyBuriedRoomHoldsItsTemperature`, `buryingAHabitatSlowsTheLoss…`, `aRoomWithNoVolumeRadiatesNothing` |
| Loss linear in temperature instead of quartic | `aHotHullShedsHeatFarFasterThanACoolOne`, `anExposedHabitatCoolsOverMinutesNotSeconds` |
| Thermal mass from the gas volume instead of the shell area | `aBiggerHabitatDoesNotCoolAnySlower` |

## 4b. What wiring it changed

**Two confounded gametests, both caught by their own guards rather than by inspection.**

The first draft of the burying and insulation scenarios built two boxes side by side, four
blocks apart. They overlapped: the second box's shell was written straight through the first
one's interior, so the comparison was a 27-cell room against an 18-cell one. The burying test
*passed* like that — for a reason with nothing to do with burying anything. The size guard in
the insulation test is what exposed it, and both were restaged to run **the same cubic metres
twice in a row**, which is the only arrangement where size, shape and position cannot differ.
It also brought the footprint back inside the area the test owns (rule 21).

**And a wiring fault with a perfect disguise.** `addHeatJoules` was called with the machine's
own block position — but a machine is a *solid block*, so the room scan walks past that cell
and no room owns it. The crusher ran, the handle turned, and the room cooled at exactly the
rate it did with the machine idle. Heat from a block goes into the air touching it; the fix is
one neighbour lookup and it is also the physics.

## 5. What building T1 changed

**The thermal mass was wrong on the first pass, and the timescale test is what caught it.**
Capacity was written per *block of volume*; a hull is a *surface*. A 125-block habitat came out
with a three-hour time constant — not a mechanic, a rounding error with a temperature attached
— and the fix is one line and one order-of-magnitude of realism.

It also produced the phase's most useful non-obvious result, which was not in the plan when it
was written: with loss and capacity both scaling with hull area, **the rate of cooling barely
depends on the size of the base.** A cupboard and a hangar cool at about the same speed. So
"build bigger" is never the answer to cold — only cover, insulation, or heat — which is
exactly the set of answers T3 and T5 are meant to be. That is worth more to the design than
the number it came from, and it is pinned by `aBiggerHabitatDoesNotCoolAnySlower`.
