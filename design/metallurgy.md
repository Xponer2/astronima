# System Design — Extractive Metallurgy, and the seam it shares with Astra Incognita

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — all of them, opened, not recalled (rule 10). Then decompose each part into sub-parts and write
> a plan for every leaf before writing any code. Every test is a player scenario, never an
> assertion on a number the code just computed (rule 11), and it enters through the door the
> player uses (rule 13). Plan the test before writing it (rule 12), then prove it can fail.

Status: **design, written before code.**

**Companion documents:** [ores.md](ores.md) — the mineralogy and the mechanical tier that is already
built; [carbonyl.md](carbonyl.md) and [fluidized-bed.md](fluidized-bed.md) — the two chemical
machines that already exist; [astra-incognita.md](astra-incognita.md) — the magic tier this
document is deliberately fused to, §7 and §8.7 in particular; [sls.md](sls.md) — the printer that
consumes this tier's powders.

---

## 0. The one-paragraph version

Extractive metallurgy's real difficulty is not that there are many machines. It is that
**you cannot see what you have.** Composition is invisible, every process decision depends on it,
and for three thousand years the only way to learn it destroyed the sample. That single fact is the
spine of this tier: composition is hidden state, proxies are cheap and lie, certainty is expensive.
It also happens to be the exact problem the magic tier's interferometric assay solves — which is
why these are not two branches. **The science tier builds the instruments the magic tier is made
of, and the magic tier answers the question the science tier cannot.**

---

## 1. The thesis: composition is hidden state

Every real metallurgical decision is made under uncertainty about composition:

- How much flux? Depends on how acidic the gangue is. You cannot see it.
- How much carbon in the charge? Depends how oxidised the feed is. You cannot see it.
- Is this batch Invar or is it junk? Depends on whether Ni landed at 36 % or 30 %. **Those two
  billets look identical.**
- Is the sulfur out? Sulfur at 0.05 % makes good steel; at 0.5 % it makes metal that crumbles when
  hot. Same colour, same weight, same everything you can observe.

This is why the assay office was the centre of every mining district, why fire assay survived
unchanged from the Bronze Age into the twentieth century, and why analytical chemistry was worth
more than any furnace. **The mod should make the player live that.**

Three consequences, and each of them is what makes this tier not-GregTech:

1. **Machines report proxies, not truth.** A furnace shows its temperature, its colour (real
   black-body — `BlackBody` already exists and already computes it), its power draw, how the slag
   runs. Every one of those is a genuine clue and none of them is the answer.
2. **Certainty is a purchase.** Fire assay costs a sample, a crucible, flux, heat and time. You do
   it when the answer matters and you guess when it does not — which is exactly the real judgement.
3. **The magic tier's payoff is not a shortcut, it is a different instrument for a problem the
   player has already been losing money to for hours.** Non-destructive assay lands as relief, not
   as a bypass.

**What would make this lazy:** a "scanner" item that prints composition for free at tier 1. That
deletes the entire tier's skill and makes the magic tier pointless. Composition must stay expensive
until the cavity earns it.

---

## 2. What is already built, honestly

Checked against the code, not recalled:

| Piece | Where | State |
|---|---|---|
| Mineral species, 9 of them, with density/susceptibility/metal content/tier | `sim/ore/Mineral` | ✅ |
| Comminution — particle size, liberation | `sim/ore/Comminution` | ✅ |
| Magnetic separation — recovery vs grade | `sim/ore/MagneticSeparation` | ✅ |
| Elutriation / winnowing — density split | `sim/ore/Elutriation` | ✅ |
| Cold working — hardening from nickel content | `sim/metal/ColdWorking` | ✅ |
| Carbonyl refiner — Mond process, Fe/Ni split by temperature | `sim/metal/Carbonyl` | ✅ |
| Centrifugal fluidized bed — ilmenite + H₂ → Fe + TiO₂ | `sim/metal/CentrifugalBed` + `IlmeniteReduction` | ✅ |
| Laser sintering — the (power, speed) plane | `sim/metal/LaserSintering` | ◐ sim only, no machine |
| Vacuum chamber | `sim/metal/VacuumChamber` | ✅ |
| Periodic table with real molar masses and mass fractions | `sim/chem/Element`, `sim/chem/Formula` | ✅ |
| SO₂ as a real toxic gas, with toxicity thresholds and a HUD colour | `sim/Gas`, `sim/tox/GasToxicity` | ✅ modelled and emitted by natural gas pockets — but **no machine has ever produced it** |

**The three holes that matter, in order of severity:**

1. **Sulfides are unreachable.** Troilite (FeS) and pentlandite ((Fe,Ni)₉S₈) are two of the nine
   species and hold most of the nickel. `Mineral.Tier` says `CHEMICAL` for both, but the carbonyl
   refiner takes *metal* feed — it cannot touch a sulfide. So today the player crushes them, the
   magnet ignores them, and they are gangue. **Roasting is the missing gate**, and SO₂ already has
   toxicity thresholds, a HUD colour and a natural source — everything except a machine that makes
   it, which is exactly what a roaster is.
2. **Magnetite is unreachable as metal.** Fe₃O₄ is the most abundant iron mineral in the rock and
   the magnet concentrates it beautifully — into a pile with no consumer. Checked, not assumed:
   `MAGNETITE` appears only in `OreBody`'s own assemblages and in nothing that processes it.
   **Reduction is the missing step.**
3. **There is no composition object.** `ColdWorking.strike(piece, blow, nickelFraction)` takes
   composition as one bare double passed in by the caller. That is fine for one property and
   impossible for alloys, slag chemistry, or assay. **This tier needs a real charge composition,
   and `Formula`/`Element` already provide the vocabulary.**

---

## 3. The spine: `Charge`, banded composition, and mass balance as the invariant

Everything below is one object transformed repeatedly:

```
Charge = { mass_kg, Map<Element, massFraction>, phase }
phase ∈ { POWDER, SOLID, MELT, SLAG, GAS }
```

Minecraft-free, in `sim/metal/`, built on the existing `Element`. Every process is a function
`Charge → Charge[]` (metal, slag, offgas), and **every process conserves element mass across its
outputs.** One property test, run against randomised charges through every process in the chain,
holds the whole tier honest — it is the single easiest thing to break by accident and the thing
that makes the chain physics rather than a lookup table.

### 3.1 Composition on an item must be banded, or the crusher jams again

**This is rule 42, and the mod has already paid for it once.** The crusher stamped its product with
an exact ground gap, drift made every batch a hair different, batches stopped stacking, and the
machine jammed its own output slot — reported as "my crusher stops for no reason". A continuous
value crossing into an item component has to be banded, and the band has to be wider than the drift
the game tolerates.

A raw `Map<Element, Double>` on an item is that same bug with nine times the surface area: every
billet would be unique and no two would ever stack.

**The physics supplies the answer for free again, which is the sign it is the honest model rather
than a patch.** Real metallurgy does not carry exact numbers on a billet — it carries a **grade**:
a specification window with a name. Nobody stamps a bar with 35.984 % Ni; they stamp it *Invar 36*
and attach a certificate saying which window it was measured into. Steel grades, alloy designations
and assay certificates are all exactly this.

So:

- **`Charge` carries exact fractions** — it is the sim object, lives in a machine while processing,
  and is where mass balance is enforced.
- **An item carries a `Grade`** — a banded composition with a name, wide enough that a batch and
  the batch before it stack. Crossing out of a machine bands; crossing back in un-bands to the
  band's centre.
- **The band is the hidden state.** The player does not know which band they landed in until they
  assay. Proxies narrow it; they do not name it.

That also makes §5's assay concrete rather than hand-waved: **an assay returns a band, not a
number**, and a better assay returns a narrower one. The interferometric assay's advantage is
partly that it is non-destructive and partly that it resolves bands the fire assay cannot separate
— which is exactly the real difference between a cupel and a spectrometer.

### 3.2 What this does to `ColdWorking`

`ColdWorking.strike(piece, blow, nickelFraction)` takes composition as a loose double supplied by
the caller. Two callers can disagree about what a billet "has" and nothing would notice — a real
rule-46 hazard sitting in shipped code. It reads the billet's own `Grade` instead, and the loose
parameter goes away.

---

## 4. The processes

Each gets rule 10's table. These are the leaves; each still needs its own sub-plan before code.

### 4.1 The roaster — the sulfide gate

| | |
|---|---|
| **Does what** | `2 FeS + 3 O₂ → 2 FeO + 2 SO₂`, and the same for pentlandite. Oxidises sulfide to oxide so that reduction can reach the metal. The one dial is **how far**: a *partial* roast leaves sulfur behind, a *dead* roast removes it all and costs more oxygen; over-roast and the charge sinters into a lump that later stages cannot penetrate |
| **Player does what** | Charges roasted concentrate, opens the O₂ feed, sets the roast depth, and decides what happens to the offgas: vent it outside (free, and it is now a hazard on their own surface) or route it to a scrubber (costs a scrubber and reagent) |
| **Player sees what** | On the block: an O₂ consumption gauge, a bed-temperature indicator, and a **sulfur-remaining bar that is an estimate, not a measurement** — derived from oxygen consumed against charge mass, which is exactly how you would really infer it. It is honest and it can be wrong if the charge was not what you assumed |
| **Learns it how** | JEI roasting page with the real equation and stoichiometric O₂ per kg; a codex page on why sulfur ruins metal ("hot short" — real, and the reason so much ancient iron was worthless) |
| **Fails how** | Under-roast → sulfur survives into the metal → billets crack when hot-worked, visibly and specifically, not as a generic quality number. Over-roast → sintered bed, next stage yields badly. Venting indoors → SO₂ in the room, and the gas analyser already names it |
| **Proven how** | Scenario: roast a troilite charge with the O₂ line shut → nothing happens and the machine says why. Roast it properly → the downstream reducer produces metal that the forge does *not* crack. Mutation: make sulfur removal unconditional and the hot-short scenario must go green (i.e. the test must go red) |

**Why oxygen is the right cost:** it is the scarcest thing in the mod, it has an entire economy
(v0.33.8) already built around it, and spending it on metal instead of breathing is a real
decision. This is the first machine that makes the player *choose* between the two.

### 4.2 The reducer — the oxide gate, and where carbon becomes a decision

| | |
|---|---|
| **Does what** | `Fe₃O₄ + 4 C → 3 Fe + 4 CO` (carbothermic, using the asteroid's own tholins as the carbon) or `+ 4 H₂ → 3 Fe + 4 H₂O` (the fluidized bed's route, already built for ilmenite). The dial is the **carbon-to-oxide ratio**, and it is the real Fe–C system: too little carbon leaves FeO in the slag (yield loss), too much dissolves into the iron and makes it high-carbon |
| **Player does what** | Sets the charge ratio, runs it, and gets metal whose carbon content they chose — knowingly or not |
| **Player sees what** | Offgas composition on the block (CO vs CO₂ ratio is the real, classic indicator of how reduction is going), the melt's own black-body colour, and a **carbon estimate from gas balance** — again inferred, again fallible |
| **Learns it how** | JEI; and by consequence — the first time a billet shatters under the hammer instead of deforming, the codex page on cast iron vs wrought iron becomes interesting |
| **Fails how** | Over-carburised → **cast iron**: hard, brittle, *castable but not forgeable*. This is not a punishment, it is a different material with a different use (it casts into shapes the forge cannot make). Under-reduced → poor yield, FeO-rich slag that looks visibly wrong |
| **Proven how** | Scenario: run the same oxide charge at two carbon ratios and prove the two products behave differently at the forge — one forges, one cracks and casts. Mutation: make carbon content ignored and the two must stop differing |

**The important design call:** cast iron is a *product*, not a failure. That is real (cast iron
built the industrial revolution) and it stops the carbon dial being a pass/fail check.

### 4.3 Slag and flux — the chemistry that decides what leaves the metal

| | |
|---|---|
| **Does what** | Real slag chemistry via **basicity** `B = (CaO + MgO) / (SiO₂ + Al₂O₃)`. Sulfur and phosphorus only partition out of metal into a **basic** slag; under an acidic slag they stay in the metal no matter how long you run. Slag viscosity from basicity and temperature: too viscous and metal droplets never settle out of it (yield loss you can see as a shiny slag), too fluid and it eats the lining |
| **Player does what** | Adds flux. **The rock supplies its own** — breunnerite `(Mg,Fe)CO₃` is already in `Mineral`, and calcining it gives MgO, a genuine basic flux. So the player learns that the carbonate they were treating as gangue is the reagent that makes their steel good |
| **Player sees what** | A slag window on the furnace: colour, and how it runs when tapped. Real operators judged slag by eye for centuries and were right. Plus a basicity readout once the charge is assayed |
| **Learns it how** | Codex page on the Gilchrist–Thomas process — a real story where understanding one ratio was worth a fortune, and the phosphorus that ruined everyone else's ore |
| **Fails how** | Acidic slag + phosphorus-bearing feed → **cold-short metal**: fine hot, shatters when cold-worked. A different failure from sulfur's hot-short, with a different cause and a different fix, so the two teach separately |
| **Proven how** | Scenario: same feed, two fluxes; the basic run forges cold without cracking and the acidic run does not. Mutation: make partitioning ignore basicity and the difference must vanish |

### 4.4 Vacuum induction melting — the machine that needs no oxygen

| | |
|---|---|
| **Does what** | Melts by eddy current: **no combustion, no oxygen, no flame.** In vacuum, volatile impurities boil off and there is no oxidation loss at all — so the asteroid's vacuum, which kills the player everywhere else in this mod, is here a genuine *advantage*. This is the machine that makes alloying possible |
| **Player does what** | Builds it inside a pumped-down chamber (the gas tier's pump already exists), charges metal, sets power, holds temperature, adds alloy additions, taps |
| **Player sees what** | Coil power draw, melt colour (`BlackBody`, the mod's one colour law), a real temperature gauge, and vacuum quality from the existing room model — with a warning band when pressure is high enough that the melt is oxidising |
| **Learns it how** | JEI + codex; and immediately by comparison, because the same alloy melted at poor vacuum comes out measurably worse |
| **Fails how** | Melting at cabin pressure → oxidation losses, dross, off-spec alloy. Under-powered → never reaches temperature and the player watches the colour stall short |
| **Proven how** | Scenario: melt the same charge at two chamber pressures and prove the vacuum-melted one is closer to spec. This one is important because it is the first time in the mod that **vacuum helps** |

### 4.5 Alloying — and why each alloy exists

Alloying is where hidden composition stops being an interesting idea and becomes the wall.
**These four are chosen because each has a real job in this mod, not because they are famous:**

| Alloy | Real composition | Real property | What in this mod needs it |
|---|---|---|---|
| **Invar** | Fe–36 % Ni | near-zero thermal expansion (Guillaume, Nobel 1920) | The coherence cavity's optical bench. A bench that moves with temperature moves the fringes — the interferometer measures its own thermal drift instead of the sample |
| **Mu-metal** | ~80 Ni / 15 Fe / 5 Mo | very high permeability — diverts magnetic field around a volume | `astra-incognita.md` §5's `τ_field` isolation stage, already named there and currently unbuildable |
| **Kovar** | 29 Ni / 17 Co / bal Fe | expansion matched to borosilicate glass | Every vacuum feedthrough. You cannot get a wire into a sealed cavity without one; mismatched expansion cracks the seal on the first thermal cycle |
| **Stainless** | Fe–Cr–Ni | corrosion resistance | Pressure vessels, the lab tier, anything holding a reagent |

Invar's Ni window is genuinely narrow — the anomaly is sharp around 36 % and gone by 30 %. **You
cannot hit it by guessing**, which is the point: this is the first thing in the mod that is
*impossible to make reliably without an assay*, and it is required by the magic tier.

Chromite `FeCr₂O₄` is real in chondrites and must join `Mineral` for stainless to be reachable.

### 4.6 Zone refining — purity as a spatial process

| | |
|---|---|
| **Does what** | Pfann's process (Bell Labs, 1952), and the most elegant purification ever invented: a narrow molten zone travels along a bar. Impurities with segregation coefficient `k < 1` prefer the liquid, so each pass sweeps them toward one end. Repeat, and purity climbs toward six nines — with the impure end cut off and lost |
| **Player does what** | Sets pass count and travel speed, runs it, and cuts the bar |
| **Player sees what** | The molten zone travelling in-world along the bar (a real, slow, legible animation — rule: no invisible mechanics), a pass counter, and a purity estimate. **And the coherence meter's vibration bar, because this is the join — see §6** |
| **Learns it how** | Codex; and by the fact that the yield shrinks every pass, which teaches the diminishing return without a word |
| **Fails how** | Too fast a travel speed → the zone does not equilibrate and separation collapses. **Vibration → the molten zone convects and mixes, undoing segregation** — real, and the reason this belongs beside the cavity |
| **Proven how** | Scenario: run a bar in a quiet hall and beside a running crusher; the quiet one refines and the loud one does not. This asserts the join directly |

### 4.7 Molten oxide electrolysis — the endgame that makes air

| | |
|---|---|
| **Does what** | Melt silicate to ~1600 °C and pass current: metal at the cathode, **oxygen at the anode** (Sadoway/MIT; NASA studied it for exactly this). Yields Si, Al, Mg, Ti — and O₂ as a byproduct |
| **Player does what** | Feeds it silicate gangue — the tailings pile they have been ignoring since hour one — and enormous power |
| **Player sees what** | Cell voltage and current, oxygen production rate feeding straight into the existing oxygen economy, and the tailings stock going down |
| **Learns it how** | The moment the O₂ line goes *positive* from rock, with no plants and no ice, is the lesson |
| **Fails how** | Under-power → the melt freezes on the electrodes and the cell chokes. Over-current → anode consumption and heat you must dump (the thermal tier already exists to make that hard) |
| **Proven how** | Scenario: run a cell into a sealed habitat and prove room ppO₂ rises from silicate alone |

**This is the tier's ending and it should feel like one:** every earlier oxygen source is a
stopgap. This one turns the rock itself into air, and it is the moment the base stops surviving.

---

## 5. Assay — the information economy

Three ways to learn composition, and the whole tier's shape comes from the gaps between them.

| Method | Cost | Accuracy | When |
|---|---|---|---|
| **Proxies** — melt colour, slag look, offgas ratio, coil draw | free, always on | rough, and genuinely misleading when the feed is unusual | constantly |
| **Fire assay** — crucible, flux, lead collector, cupellation, weigh the bead | **consumes the sample**, plus flux, heat and real time | good | when a decision is worth a sample |
| **Interferometric assay** — magic tier A4 | needs a working cavity, a quiet site, and the player out of the room | exact, **and the sample survives** | once the magic tier is real |

Fire assay is not a placeholder for the magic one. It is a real, complete, satisfying machine that
happens to have one flaw the magic tier removes. **A player who never touches Astra Incognita has a
working assay office and can make Invar by paying for it in samples.** The magic tier makes it
cheap, not possible.

Every metal item carries its assay history: unassayed, assayed-when, or assayed-non-destructively.
The tooltip shows what is *known*, not what is true.

---

## 6. The seam with Astra Incognita — three bridges, and one shared building

This is the part the mod's two halves have been missing, and none of it requires either tier to
become the other.

### Bridge 1 — Magic is built out of metallurgy's products

Already asserted in `astra-incognita.md` §7 and now buildable:

- **mu-metal shield** ← §4.5 alloying (the `τ_field` stage, currently unbuildable and named as such)
- **Invar optical bench** ← §4.5 (new to that document; the honest material for a cavity)
- **Kovar feedthroughs** ← §4.5 (nothing gets a wire into a sealed cavity without one)
- **first-surface mirror** ← carbonyl pure nickel (already built)
- **fused silica optics** ← the solar retort (already built)
- **semiconductor silicon** ← §4.6 zone refining

### Bridge 2 — Metallurgy is unblocked by magic's payoffs

Already asserted in `astra-incognita.md` §8.7 and now with something concrete to unblock:

- **Interferometric assay** → the Invar window becomes hittable without burning a sample per attempt
- **Squeezed-light gravimetry** → ore bodies through rock: prospecting stops being digging
- **Coherent separation** → isotopically pure Si for the *next*, better cavity

That last one is a deliberate spiral, not a deadlock: an ordinary-silicon cavity is good enough to
run the separation that makes the silicon for a better one.

### Bridge 3 — the one that actually fuses them: **one hall, two tiers**

Zone refining and a coherence run have the same enemy and it is not a coincidence.

- A molten zone that is **vibrated** convects, mixes, and stops separating.
- A coherence run that is **vibrated** decoheres (`τ_vibration`, already modelled and already
  metered).

Same physics — an environment disturbing a state that only survives when left alone — same
instrument, same fix. **The isolation stack built for magic is what makes six-nines metallurgy
possible, and the coherence meter the player already carries is the tool that tells them whether
their refining hall is quiet enough.** Real semiconductor fabs and quantum labs are built to the
same standards for exactly this reason.

The player does not choose a branch. They build **one quiet, cold, pumped-down hall** and both
tiers live in it.

### And the trace that closes the loop

`ores.md` §8 defers platinum-group metals because "there is nothing to spend them on". There is
now: **PGM crucibles and mounts are what the highest-purity melts and the most stable optics
actually use**, and PGMs sit at ppm level in chondrite — *far below what any proxy can detect*. So
they are invisible until the player has a non-destructive assay good enough to find them, and they
then unlock the top of both tiers. That is the economic case for asteroid mining in real life, and
here it is the reward for having fused the two halves.

---

## 7. The machines that already exist — what this tier does to each

**None of this is a rewrite.** Every machine below keeps its verb, its dial and its instrument.
What changes is that they stop passing loose numbers to each other and start handing over a real
composition — and that several of them turn out to have an output nothing consumes, or an input
that should have been fussier all along.

| Machine | What it does today | What changes, and why |
|---|---|---|
| **Ore crusher** | Comminution; stamps grade + fineness, banded, already guarded by rule 42's test | Least affected — its banding is the pattern §3.1 copies. Its output gains the assemblage its `OreGrade` already implies, so downstream machines read composition instead of special-casing an enum |
| **Magnetic separator** | Splits ferromagnetic from silicate; recovery vs grade | Its two streams must become two genuinely different things: **native metal grains** (forgeable now) and **magnetite concentrate** (needs M2's reducer). Today both are "concentrate". And its **tailings must become a real item** — they are the silicate feed M6's electrolysis cell eats, so the pile the player has ignored since hour one becomes the endgame's fuel |
| **Winnowing table** | Density split | Same as the separator: streams carry composition rather than a grade label |
| **Cold forge** | `ColdWorking`, hardening from a loose `nickelFraction` | Reads the billet's own grade (§3.2). Gains the two new failure modes it currently cannot express: **hot-short** (sulfur, M1) and **cold-short** (phosphorus, M2) — different causes, different symptoms, different fixes |
| **Solar retort** | Dehydroxylation → water; already outputs `BAKED_SILICATE` | Barely touched, and it is already a magic-seam supplier: baked silicate is the fused-silica precursor `astra-incognita.md` §7 names for optics. Worth stating in *that* document, which currently claims it as future work |
| **Carbonyl refiner** | Mond process, Fe/Ni split by temperature | **Gains a real feed requirement.** The real Mond process runs on *reduced metal* — nickel oxide is hydrogen-reduced first, then CO is passed over it. So the refiner should refuse oxide and sulfide feed and say why, which makes it a genuine consumer of M2's reducer instead of a machine that accepts anything metallic. Its pure-Ni output becomes M4's alloying feed |
| **Fluidized bed** | Ilmenite + H₂ → Fe + TiO₂, centrifugal, spin dial | **Becomes the H₂ reduction route for oxides generally**, magnetite included — rather than adding a second machine that does the same physics with different constants (rule 8). Carbothermic reduction stays a *different* machine because it is genuinely different chemistry: carbon dissolves into the iron and decides cast-vs-wrought, which hydrogen never does |
| **SLS printer** | Sim built, no machine | Its feedstock is the bed's iron powder, and powder purity is a real driver of part quality — so it becomes another consumer of assay rather than a machine with an invented "quality" input |

**The rework order is not free-standing:** M0 (the composition spine) has to land before any of the
above, because every one of these changes is "read composition instead of a loose number". Doing
them piecemeal would leave two representations alive at once, which is the exact rule-46 failure
this tier is supposed to remove.

**And one honest warning.** Changing what a machine stamps on its output changes existing saved
items. Rule 5 (versioned saves with fixture tests) applies: a billet crushed before M0 must still
be readable after it, or the tier ships by silently eating the player's inventory.

---

## 8. Phase plan

Each phase ends playable and tested (rule 4's gate: unit tests, ≥1 gametest, runData, `runClient`).

| Phase | Ships | Playable payoff on its own | Needs |
|---|---|---|---|
| **M0** | `Charge` + `Grade` banding (§3.1) + the mass-balance property test. **`ColdWorking` reads the billet's grade instead of a loose double, and the save fixture proves a pre-M0 billet still loads** | nothing visible — and every later phase is unsound without it | — |
| **M0.5** | **The existing machines adopt it** (§7): separator splits its two streams properly and its tailings become a real item; winnowing carries composition; carbonyl refuses non-metal feed and says why; fluidized bed generalises to oxides | the magnet's output stops being one undifferentiated pile; the tailings pile becomes a resource | M0 |
| **M1** | **Roaster.** Sulfides become feed. SO₂ emitted by a machine for the first time — vented or scrubbed | pentlandite stops being gangue; the nickel supply opens | M0.5, O₂ economy (built) |
| **M2** | **Carbothermic reducer + slag/flux.** Magnetite → iron. Carbon dial → cast vs wrought. Basicity → S and P removal | the magnet's concentrate finally has a consumer; two genuinely different irons | M1 |
| **M3** | **Fire assay.** The assay office | you can finally *know*, at a price | M0 |
| **M4** | **Vacuum induction melting + alloying.** Invar, Kovar, mu-metal, stainless. Chromite joins worldgen | vacuum becomes an advantage; the magic tier's materials become buildable | M2, M3, gas tier |
| **M5** | **Zone refining.** Semiconductor Si, and the vibration join | the coherence meter earns a second job | M4, coherence meter (built) |
| **M6** | **Molten oxide electrolysis.** O₂ from silicate | the oxygen loop closes; tailings become air | M4, M0.5's tailings item, serious power |

M1–M3 are the tier's spine and are worth shipping alone. M4 is where the magic seam becomes load-
bearing. M5–M6 are the endgame.

**Two ordering calls, both deliberate:**

- **M0.5 is not optional and cannot be deferred behind M1.** The moment a new machine speaks
  `Charge` while the old ones still pass loose numbers, there are two representations of the same
  idea alive at once — rule 46's exact failure, in the tier whose whole point is that composition
  is one thing. Retrofitting the old machines *is* part of building the new ones.
- **M3 (assay) lands before M4 (alloying)**, because an alloy you cannot verify is an alloy you
  cannot make. The other order ships correct physics nobody can reach — the failure rule 11 exists
  to prevent.

---

## 9. Test plan (rule 12 — enumerated before any test is written)

**Variants** — every process at: nominal feed, feed missing its key element, feed with an
unexpected element present. Roast depth below/at/above stoichiometric. Carbon ratio below/at/above.
Basicity acidic/neutral/basic against feeds with and without P and S. Melt at high/low vacuum. Zone
refining at 1/5/20 passes and at quiet/loud sites. Electrolysis under/at/over power.

**Player behaviours** — makes Invar by guessing (must fail, repeatedly, in a way that explains
itself). Makes it after an assay (must succeed). Vents SO₂ into their own habitat. Forges an
under-roasted billet and watches it crack hot. Cold-works a phosphorus-rich one and watches it
crack cold. Refines a bar beside a running crusher. Feeds tailings to the electrolysis cell and
watches ppO₂ climb.

**World events** — save/load mid-melt. Chunk unload mid-zone-refine. Power lost mid-electrolysis
(the freeze-up must be recoverable, not a bricked machine). A flare mid-run once v0.79 exists.

**The invariant test, run on every process** — element mass in equals element mass out across
metal + slag + offgas, for randomised charges. This is the single test that keeps the tier physics.

**Deliberately uncovered, and named** — whether a melt *looks* right is `runClient` and the user's
eyes (rule 4). Every number behind the colour is held against `BlackBody` arithmetically.

---

## 10. Refused, and why

| Refused | Why |
|---|---|
| A free composition scanner at tier 1 | Deletes the tier's entire skill and makes the magic assay pointless |
| Ore doubling / tripling as the reward for more machines | The reward for understanding is *reaching new metals*, not a bigger number (rule 8) |
| A generic "quality" stat | Sulfur and phosphorus fail differently — hot-short and cold-short — and collapsing them into one bar destroys the diagnosis |
| Alloys as recipes with fixed ratios | Then composition is not hidden state and §1 is a lie |
| Magic as a faster alternative smelter | That is the branch split the whole document exists to refuse. Magic gives *information*, never throughput |

---

## 11. Open questions

1. **Where does `Mineral.Tier` land for sulfides?** They currently say `CHEMICAL`, which is wrong —
   the carbonyl refiner takes metal, not sulfide. Once M1 exists they are `THERMOCHEMICAL`. The
   enum is the truth and the docs follow it (rule 48); this must be fixed *in code* in M1.
2. **How many alloys is enough?** Four is chosen because each has a named consumer. A fifth without
   a consumer would be rule 13's dead model in item form.
3. **Does cast iron get its own casting machine, or is it a `LaserSintering` feedstock?** Casting is
   the honest verb for it; SLS is for powder. Probably both, but casting is not in this plan and
   should not be smuggled into M2.
4. **Should fire assay consume the *player's* time or the machine's?** Real assay is hours. A
   machine that takes real minutes is honest; a machine that takes seconds is theatre.
