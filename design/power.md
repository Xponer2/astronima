# Plan — v0.5 Power, and the Heat It Arrives With

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–21 — rather than recalling them.

Status: **P1–P10 built, wired and gated. The RTG is blocked — §P11, with the reason.**

---

## 1. What would make this lazy, named first

The lazy version of a power tier is Forge Energy: a number in a box, cables that move the
number, machines that consume it. Every tech mod has it, it is a resource bar with a wire
attached, and it teaches nothing about anything.

**Two things make electricity on an asteroid genuinely different, and both are already built
into this mod's physics:**

| Real | Why it bites here |
|---|---|
| **Every watt you use becomes heat you must shed** | On Earth you ignore it. In vacuum there is no convection, so the only way out is radiating — which is why the ISS's hard problem is cooling rather than power |
| **Sunlight in the belt is feeble** | 187 W/m² at 2.7 AU against 1361 at Earth. A panel gives **37 W** |

The first is the phase's identity. v0.4 spent itself teaching the player to fight *for* heat —
bury it, insulate it, work in it. **Power inverts that fight without changing a single
instrument:** the same trend arrow, the same room balance, the same insulated walls, and now
they are the problem rather than the solution. A well-insulated habitat is the worst possible
place to run a machine.

That is not a mechanic bolted next to the thermal tier. It is the thermal tier read backwards,
and it costs nothing new to learn.

## 2. The honest numbers

**Solar, at 2.7 AU (main belt), 20 % panel efficiency:**

```
1361 W/m² / 2.7²  = 187 W/m² incident
        × 0.20    =  37 W per one-metre panel
```

| | |
|---|---|
| One panel | **37 W** |
| A hand-cranked machine, from `HeatBalance.WORKED_MACHINE_W` | 250 W |
| Panels to replace one person on a handle | **seven** |

**That is the number this phase turns on, and it is not a nerf — it is the belt.** Seven square
metres of array to do what one person does with a crank. It makes the first generator feel like
what it is, it explains why every real outer-system probe carries an RTG instead, and it earns
the rest of PLAN's chain (fuel cell, RTG) rather than announcing it.

**And combustion is worse than it looks**, which is the payoff of the oxygen tier: burning
anything costs oxygen, and oxygen is now the most expensive substance in the game. A combustion
generator is a machine that trades your breathing for your machining. That tension exists
*because* the oxygen economy was built first — it needs no new rule at all.

## 3. Units: watts and joules, not an invented currency

The mod is SI throughout — moles, kPa, kelvin, watts — and power stays in it. A machine drawing
250 W puts 250 W into `HeatBalance`, with no conversion factor anywhere to get wrong.

**An invented energy unit would make the central mechanic impossible to state.** "This machine
uses 40 FE/t and produces 12 heat" is two numbers with a fudge between them; "this machine uses
250 W and puts 250 W into the room" is one number and a law. Storage is joules, which is
watt-seconds, which is what a battery holds.

## 4. Decomposition

```
P1  The model        MC-free: generation, storage, draw, and the heat that comes with it
P2  The source       solar array — feeble, and dependent on the sky the retort already needs
P3  The store        a cell holding joules
P4  The consumer     a machine that runs faster on power (machines.md §7: faster, never better)
P5  The consequence  waste heat into the room, through v0.4's existing balance
P6  The instrument   what the array makes, what the cell holds, what the room is doing about it
P7  Cables            a run that loses some of what it carries — as heat, where it runs
P8  Combustion        the night source, and mostly a stove
P9  The fuel cell     clean, efficient, cool — and it needs the deep gas
P10 Fouling & sludge  an engine that degrades for reasons you chose
P11 RTG — blocked, see below
```

### P1 · The model *(this slice)*

| | |
|---|---|
| **Does what** | Watts in from sources, joules in a store, watts out to draws — and the rule that every watt consumed is a watt of heat |
| **Player does what** | Nothing directly |
| **Player sees what** | Through P6 |
| **Fails how** | A store that gains more than it was given, or a machine that draws power without heating anything, which would make the phase's whole point invisible |
| **Proven how** | Unit tests on conservation *and* on the coupling: draw and heat must be the same number |

### P2 · The source *(this slice)*

| | |
|---|---|
| **Does what** | A panel. Output scales with sun on it, exactly as the retort's mirror does |
| **Player does what** | Puts it where the sky is — which is the retort's placement problem again, and deliberately so: it is the same physical fact, so it should be the same decision rather than a new one |
| **Player sees what** | Its output on the block (rule 9), and zero at night |
| **Fails how** | Roofed over, or built inside. The panel must say it is making nothing rather than looking broken |
| **Proven how** | A scenario with a panel under open sky and one buried |

### P3/P4/P5 · Store, consumer, consequence *(this slice)*

Deliberately together, because none of them is a mechanic alone: a store with nothing to store
for is a number, a consumer with no supply is a broken machine, and generation without waste
heat is the tech-mod version this document opened by rejecting.

The consumer is the **ore crusher**, because `machines.md` §7 already wrote the contract:
*"powered crushers should be faster, not better — the physics must not change with the energy
source."* So power buys the crank rate, and nothing else. The grind, the liberation and the
cost curve are untouched.

### P6 · The instrument *(this slice)*

Rule 7 does not strictly bind — nothing here kills you directly. But the *thermal* instrument
already exists and now has a second meaning, so the work is small: the analyzer's trend arrow
turning to RISING while a machine runs is the readout, and it is already built.

What is new is the array and the cell reporting themselves on the block, per rule 9.

### P7 · Cables *(this slice)*

**The shipped tier does not quite work, and cables are why.** A cell has six faces and the
machine takes one, so at most five panels can touch it: 5 × 37 = **187 W against a rated
250 W**. A machine can never reach full rate. Partial supply buying a partial rate is by design
— but *full* rate being unreachable is not, and it is the honest motivation for this slice
rather than "networks are the next feature".

#### It must not be the gas pipe with electrons in it (rule 8)

The *shape* is reused deliberately — a flood fill that collects the parts it meets, exactly as
`PipeNetworks` does — because it is the same graph problem and inventing a second answer to it
would be worse than sharing one. What must differ is the **physics**, and it does:

| | Gas pipe | Cable |
|---|---|---|
| What limits it | **pressure**, and a valve throttles it | **length** |
| What a long run costs | nothing; gas arrives | a share of what you sent |
| Where that goes | — | **heat, in the corridor it runs through** |

**Resistive loss is I²R and it comes out as heat along the conductor.** That is not a detail
bolted on to make cables interesting; it is what a cable does, and it lands squarely on this
tier's identity — power is heat with a job on the way through. A long run does not merely waste
watts, it warms the passage it is laid in.

**And in this game that is not purely a punishment**, which is the part worth building. v0.4
made cold the enemy; a lossy run through a cold corridor is a heater you were installing
anyway. So the decision is not "always run short cables" but *where do I want the loss*, which
is a placement question and therefore a mechanic.

| | |
|---|---|
| **Does what** | Carries power from sources to stores to draws, losing 1 % per block and depositing that loss as heat where the cable is |
| **Player does what** | Lays a run. Chooses whether to put the array near the machine or accept the loss |
| **Player sees what** | The cell filling more slowly on a long run, and the corridor's temperature trend rising — both instruments already exist |
| **Fails how** | A run so long that most of what the array makes never arrives. It should be *visible* as heat rather than silently missing |
| **Proven how** | A scenario charging the same cell through a short run and a long one, and asserting both the shortfall and the heat |

### P8 · The combustion generator *(this slice)*

**Solar makes nothing for half the day**, and a cell holds fifteen minutes. That is the gap,
and PLAN's chain names combustion as what fills it.

#### The honest arithmetic, and it is the design

| | |
|---|---|
| One mole of methane | 890 kJ (lower heating value) |
| A small engine converts | **25 %** → 222 kJ = **one power cell**, or 15 machine-minutes |
| The other 75 % | **668 kJ of heat, into the room** |
| It costs | **2 mol O₂** and returns **1 mol CO₂** per mole of fuel |

**So a generator is mostly a stove.** Three quarters of the fuel becomes heat, and that is not a
balance choice — it is why cogeneration exists on Earth and why a real habitat treats its
generator as a heater that also makes electricity. It puts this tier's law at its most extreme:
a cable loses one per cent per block, an engine loses three quarters of everything.

**And that makes it a placement decision at ten times the cable's stakes.** In a cold habitat
the generator is the answer to two problems at once; in a warm one it is the thing that cooks
you. v0.4's instruments read it without modification.

#### Fuel is the hazard you already had

The mod has methane, and it comes from **gas pockets a player breaches while mining** — pure
hazard until now. A burner turns the thing that nearly killed you into the night's power, which
is this mod's recurring theme and needs no new substance.

**The engine breathes the room it is in**, so getting fuel to it is the plumbing tier's job:
pump a pocket into a tank, plumb the tank to the burner room. Nothing new is needed, and an
existing system gets a second purpose.

#### It is not `Flammability` with a wire on it (rule 8)

They ask different questions and get different answers. `Flammability` asks *will this room
explode* — which depends on the mixture being between its limits. An engine asks *is there fuel
and oxidiser to draw*, because it mixes its own charge at the ratio it wants. A room far too
rich to ignite runs an engine perfectly, and that difference is real rather than a convenience.

| | |
|---|---|
| **Does what** | Draws CH₄ and O₂ from its room, returns CO₂ and H₂O, makes 25 % of the energy as power and 75 % as heat |
| **Player does what** | Gets methane into the room, keeps oxygen in it, and decides where they want 668 kJ per mole of warmth |
| **Player sees what** | Its output on the block, and the room's trend arrow climbing hard |
| **Fails how** | No fuel, or no oxygen — and it must say which, because they need opposite responses |
| **Costs what** | Oxygen, scrubber cartridges (40 mol of CO₂ each = 40 moles of fuel), and a room that gets hot |
| **Proven how** | A scenario burning in a sealed room: power out, oxygen down, CO₂ up, temperature up |

### P9 · The hydrogen fuel cell *(this slice)*

**Not the generator with a different fuel** (rule 8). Five things differ, and each changes a
decision:

| | Combustion generator | Fuel cell |
|---|---|---|
| Efficiency | 25 % | **60 %** |
| Waste heat at 250 W | **750 W** — mostly a stove | **167 W** — barely warm |
| Exhaust | CO₂, which the scrubber must eat | **water**, which the dehumidifier bottles |
| Oxygen per megajoule | 9.0 mol | **2.9 mol** |
| Intake | breathes the room | **piped, pure gases from a vessel** |
| Fuel | methane — common, and shallow | **hydrogen — 12 % of deep pockets only** |

**So the two are opposites in every way that matters.** The generator is the cheap, hot, dirty
one you build first and put where you want the warmth. The fuel cell is the efficient, cool,
clean one you build when the habitat is already too warm — and it costs you a trip into the deep
rock and a plumbing run to get its fuel there.

**Three times the oxygen efficiency is the headline**, because after v0.33.8 oxygen is the most
expensive substance in the game. The fuel cell is not "better power"; it is *cheaper power in
the currency that hurts*.

**It cannot breathe the room, and that is real rather than a restriction.** A fuel cell needs
pure hydrogen and pure oxygen at its electrodes; a trace of hydrogen in cabin air is nothing it
can use. So it draws from vessels bolted to it — which is what the pump, the port and the tank
already exist for, and a third purpose for the plumbing tier.

**Electrolysis — running it backwards — is deliberately NOT here.** v0.6 owns the electrolyzer,
and `design/oxygen.md` §1 lists water electrolysis as gated behind exactly that. A regenerative
cell shipped now would make oxygen out of water and quietly steal the payoff of the tier that
was built to earn it.

**Update (PLAN.md rule 122, game-design audit #2, finding C):** keeping the regenerative cell
*out* of this machine did not, on its own, keep the refusal real. The standalone `water_electrolyzer`
plumbed straight to this cell — with a `dehumidifier` closing the loop back to a fresh bottle —
reopened exactly the thing this paragraph refused, because the electrolyzer ran on `IDLE_RATE`
with zero power at all. Fixed at the electrolyzer, not here: it is now the one machine in the mod
that makes no progress whatsoever without real power (`WaterElectrolyzerBlockEntity
.canRunWithoutPower() == false`), so the "payoff of the tier" this section protects is actually
paid for again.

| | |
|---|---|
| **Does what** | Draws H₂ and O₂ from vessels touching it, returns water vapour to the room, makes 60 % of the energy as power |
| **Player does what** | Digs deep for a hydrogen pocket, pumps it into a tank, plumbs it to the cell |
| **Player sees what** | Its output on the block, and *which* gas it is short of — they are different journeys |
| **Fails how** | One vessel with hydrogen and none with oxygen. That must be named: the fixes are in opposite directions |
| **Proven how** | A scenario running it off two vessels: power out, both gases down, water into the room |

### P10 · Fouling and sludge *(this slice)*

PLAN's line is *"combustion and filtration produce solid waste that accumulates in the machine;
unshoveled machines jam"*. Taken literally that is a durability bar with a shovel, which is the
lazy version and worth naming before building anything else.

#### What makes it not a durability bar

**The rate is set by two decisions the player is already making**, so the sludge is *information*
rather than a timer:

| Cause | Real | The decision behind it |
|---|---|---|
| **Running rich** — not enough oxygen for complete combustion | soot; it is why a starved engine cokes up | trying to save oxygen by running the burner in a thin room |
| **Sour gas** — sulfur compounds in the charge | corrosion and deposits; it is why gas is *sweetened* before use anywhere on Earth | which pocket you tapped, and whether you mixed several into one tank |

So a player who feeds the engine clean methane and plenty of air runs it for a long time; one
who pipes a hydrogen-sulfide pocket into the burner room and keeps the oxygen low is shovelling
it out constantly. **Neither is wrong** — the second is getting power out of a pocket the first
would have had to vent — and that is what makes it a trade instead of a chore.

And the output **falls as it fills** rather than working perfectly until it stops. A machine
that dies without warning is a trap; one that gets visibly worse is a schedule.

#### Waste becomes a resource, again

The sludge is carbon and sulfur, and it is the v0.58 petrochemical feedstock PLAN already names.
The mod's recurring theme, and the third time this tier has used it: the gas pocket was a hazard
that became fuel, and now the fouling is a nuisance that becomes stock.

| | |
|---|---|
| **Does what** | Accumulates in the generator at a rate set by air sufficiency and sulfur; throttles output as it fills; stops at full |
| **Player does what** | Shovels it out, and decides whether a dirty pocket is worth the maintenance |
| **Player sees what** | The block's readout naming **FOULED** — distinct from *no fuel* and *no air*, because the fix is a shovel rather than a pipe (rule 18) |
| **Fails how** | Ignoring it: the generator quietly makes less and less |
| **Proven how** | A scenario running the same engine on clean and on sour gas, and asserting the difference — plus that shovelling restores it |

### P11 · The RTG — **blocked, and the reason is in PLAN itself**

Not built, and not deferred for time. PLAN **v0.79** already lists the RTG as a source in its
gamma/neutron dose split, and the mod has no radioisotope of any kind. Shipping one now would
mean either a radioactive block with no radiation model — *a hazard with no instrument, which
rule 7 forbids outright* — or dragging the radiation tier forward to serve one generator.

Its role here is covered: the fuel cell is the quiet, efficient source and the combustion
generator is the one that runs on what you find. What the RTG would add is *power that needs no
fuel at all*, and that belongs with the tier that can make it dangerous.

## 5. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | array in sun / at night / roofed; cell empty / part / full / overfull; machine drawing with supply / without / with a partial supply; several draws on one cell |
| **Player behaviours** | builds one panel and expects a machine to run; builds seven; runs a machine in a sealed insulated room and watches the temperature; runs it in a vented one |
| **World events** | night falling mid-batch; a block placed over the array; the cell broken while charged |
| **Expected** | joules are conserved; a machine draws only what it needs and only what there is; every watt drawn appears as heat; an unlit array makes nothing |

**The row that matters most:** *every watt drawn appears as heat.* That is the phase's identity;
if it does not hold, this is Forge Energy with SI labels on it.

**The second:** *seven panels replace one crank.* If a single panel runs a machine, the belt's
feebleness — the thing that motivates the whole rest of the chain — is gone.

**P7's rows, added when cables were built:** a run of one block against a run of twenty; a run
through a sealed room against one through vacuum; a cable with no source, and one with no draw.

| Enumerate | Rows |
|---|---|
| **Player behaviours** | lays the array right beside the machine; lays it forty blocks away across the surface; runs the cable through a cold corridor on purpose |
| **Expected** | a long run delivers measurably less; the missing watts appear as heat where the cable is, not nowhere; a cable with nothing on either end does nothing at all |

**P8's rows:** fuel present / absent; oxygen present / absent / just enough; room sealed /
vented; the CO₂ building past what a scrubber eats.

**The row that matters most for P8:** *the exhaust is real.* A generator that made power out of
methane and returned nothing would be a fuel-to-watts converter with a chemistry-flavoured
name; one that takes your oxygen and hands back carbon dioxide is a machine you have to plan
around — and every consequence of that is already built.

**The row that matters most for P7:** *the loss appears as heat rather than vanishing.* A cable
that simply delivered less would be a tax; one that puts the difference into the corridor is
the same law this tier is built on, applied to a wire.

**And that row could not be staged in the world — rule 14, with the arithmetic.** One array
makes 37 W and a fifteen-block run keeps 5.6 W of it; a buried, insulated room's whole heat
budget is 216 W, so the cable is under three per cent of it and **not measurable as a
temperature**. Twenty arrays would make it visible and would be staging an experiment no player
will ever run.

So the assertions moved and are recorded at both ends: conservation is `TransmissionTest`
(delivered + heat = sent), delivery is `scenario_a_long_cable_run_delivers_less`, and *that the
heat half is wired at all* is `PowerWiringTest` — which was written precisely because mutating
`PowerRun.shedAlong` into a no-op produced no failure anywhere.

**The honest scale, stated rather than oversold:** at this tier the cable's heating is a
conservation law, not a thermal effect a player will feel. It becomes one when generation
scales — the fuel cell and the RTG are kilowatt devices, and a lossy run from one of those is a
genuinely warm corridor.

## 10. What building P10 changed

**The fouling rate was a tenth of what it needed to be, and only arithmetic showed it.** At the
first draft's figures a generator ran for **twenty hours at its filthiest** before choking —
a mechanic no player would ever have met, and one that every test still passed because the
sludge did accumulate, just imperceptibly. Sizing it against the intervals the design actually
asked for gives fifteen hours on clean gas and half an hour on sour, which is the spread that
makes it a consequence rather than a clock.

**And the compiler caught the rule-18 half before any test did.** Adding `FOULED` to the stall
enum made the block's readout switch non-exhaustive, so it refused to compile until the new
fault had a label of its own. That is the best possible place for that check to land — a fourth
state that silently reused a third state's label is exactly the failure rule 18 describes, and
here it was impossible.

## 9. What building P9 changed

**One fault, and it was the scenario's rather than the machine's.** The battery was placed
diagonally from the fuel cell and gained nothing — which is correct, because there are no cables
in that scenario and a diagonal neighbour is not connected to anything. Worth recording because
the failure message read *"the power goes nowhere"*, which is exactly what a broken delivery
path would say.

**And the mutation set came out clean on the first pass**, which is unusual enough in this
project to note: naming the two empty feeds apart, the exhaust reaching the room, and the
oxygen advantage over the burner each failed the scenario or the unit test they were predicted
to. The reason is probably that this machine reused three shapes that were already
mutation-hardened — the engine's throttle-rather-than-refuse, the cable run's delivery, and the
generator's own-tick-counter instead of a world-clock gate.

## 8. What building P8 changed

**Three faults, all in the scenarios, and each hid behind a plausible story.**

The generator's fuel rate was typed as a round 0.0011 mol/s and came to **244.75 W against a
machine's 250** — an ornament by five watts. It is now derived from what it exists to replace,
so it cannot drift when either the heating value or the efficiency is retuned.

**Then the room vented and it read exactly like combustion.** An ordinary shelled test box was
not sealing, so every mole of fuel and oxygen vanished in five seconds — which looks precisely
like an engine burning furiously, and two scenarios failed blaming the engine. The setup now
*asserts* the room is sealed before anything else happens.

**Then the room was replaced underneath the scenario.** Placing the power cell after the scan
rescanned the room, and the new one took the old one's gas in proportion — so both species fell
by the same 96 % and it read, again, like an engine burning furiously. Everything is placed
before the scan now, and the assertion re-fetches the room and checks its id rather than holding
a reference across a rescan.

**And the stove scenario was vacuous until the cadence gate came out.** The block gated on
`getGameTime() % INTERVAL`, which no hand-driven loop can satisfy, so a scenario stepping it 600
times did nothing at all and passed. It counts its own ticks now — identical in the world, and
drivable outside it. *The purge valve taught this once already*, which is the argument for the
change rather than for another workaround.

**The number that forced hand-driving, worth recording:** a buried insulated habitat's shell is
**632 kJ/K**, so 750 W moves it one kelvin in **fourteen minutes**. No amount of real ticking
inside a gametest's twenty-second budget will ever show that; stepping the atmosphere directly
buys three hundred seconds of simulated time in a few hundred iterations.

## 7. What building P7 changed

**It closed a hole the previous slice shipped with.** A cell has six faces and the machine takes
one, so at most five panels could touch it: 5 × 37 = **187 W against a rated 250 W**. Full rate
was unreachable, not by design but by geometry. Adjacency still works — a run of length zero
loses nothing — so nothing anyone had already built stopped working.

**And the machine asks for what it needs *before* the run takes its share**, which is the one
subtlety in the wiring. Drawing the rated amount and then losing part of it in the cable would
have quietly forgiven the loss on the way back: a machine at the end of a long run has to be
starved, not subsidised.

**Mutations planned, and two of the three exposed vacuous scenarios before they exposed
anything else:**

| Mutation | Went red |
|---|---|
| Drawing power stops heating the room | `scenario_a_powered_machine_heats_the_room` |
| The array stops asking about the sun | `scenario_a_roofed_solar_array_makes_nothing` |
| The cell lookup searches along an axis instead of at the neighbour | `scenario_an_array_charges_only_the_cell_beside_it` |

## 6. What building it changed

**The headline scenario measured nothing, twice, and mutation is the only reason anyone knows.**

Its first draft ran the crusher in an ordinary exposed box. That radiates about **eight
kilowatts** at shirtsleeve temperature, against which a 250 W machine moves the temperature by
**four hundredths of a kelvin** — so the test compared two numbers identical to five decimal
places and passed whatever the code did. Zeroing the waste heat produced no failure at all.

Restaging it buried and insulated brought the loss down to 216 W, so the machine is more than
the room's whole budget. That is not a contrivance to make a test work: it is this document's
actual claim — *a well-insulated habitat is the worst possible place to run a machine* — and
the scenario now asserts it rather than gesturing at it.

**Then it failed backwards**, with the powered room coming out *colder*. The power cell is a
solid block, and placing it only in the powered run made that room one cell smaller: less
thermal mass, faster cooling. **The same confound as the thermal phase's overlapping boxes,
found again in a different costume.** The cell is now present in both runs and only *charged*
in one, so the geometry is identical and the single difference is the joules.

**And the third scenario proved nothing either**, for a quieter reason: the unwired cell was
placed off to one side, where no plausible mistake in the lookup would have reached it. Moved
squarely in line with the array, four blocks away, a lookup that searched along an axis instead
of at the neighbour now fails it.

**One structural change fell out of the wiring.** The retort and the array ask the same physical
question — *can this thing see the sun right now* — and had two copies of the answer. A player
who roofs one over expects both to stop, so the logic moved to `atmosphere/SkyExposure` and both
call it. Two copies would have drifted the first time either was tuned, and the symptom would
have been one machine working under a ceiling that stopped the other.
