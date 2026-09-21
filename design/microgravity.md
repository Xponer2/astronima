# Plan — v0.45 Microgravity & Locomotion

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–21 — rather than recalling them.

Status: **M1–M4 built, wired and gated; §7's hole is closed.** §1's "a jump is a commitment" is now
delivered — candidate direction #1 (cancel air control, keep momentum), see §7.5. The tether is
deliberately not built — §M4. §8 closes a second, narrower gap in M1 itself: "a suited body
absorbs a bounded amount of it" went unimplemented until an audit (not play) caught it — suit
state had zero effect on impact damage; now fixed, also §8.

---

## 0. The honest number, first

The lore fixes the body: a **large carbonaceous asteroid** (LORE §1). Take a plausible one —
250 km radius, 2000 kg/m³, which is what a big porous C-type actually is:

```
M = 4/3 π r³ ρ = 1.31e20 kg
g = GM/r²      = 0.14 m/s²  =  1/70th of Earth
```

For comparison: Ceres, the largest carbonaceous body there is, manages 1/35th.

**And that number is unplayable, which has to be said out loud rather than quietly rounded.**
Minecraft's jump leaves the ground at 0.42 blocks/tick. At 1/70th gravity that is a **87-block
jump with a two-minute hang time**, during which the player can do nothing at all. It is not a
movement system; it is a cutscene you trigger by pressing space.

## 1. What is actually being modelled — and it is not "jump higher"

**The lazy version of this phase is a gravity multiplier.** Jump higher, fall slower, done.
That changes a number and nothing about what anyone decides, which is rule 8's definition of a
mechanic reskinned.

The real content of microgravity is that **you cannot stop.** Three consequences, none of
which is about jump height:

| Real | Consequence in play |
|---|---|
| Nothing to push against once you leave the ground | A jump is a **commitment**. You aim before you push, not during |
| No air, therefore **no terminal velocity** | A deep shaft accelerates you without limit. Vanilla intuition says low gravity makes falls safe; the truth is the opposite for anything deep |
| Kinetic energy goes as v² | The hazard is your own momentum, and you built it yourself |

**That third one is what makes it fair.** Unlike cold, which happens to you, every dangerous
velocity in this phase is one the player created. So the hazard needs an instrument (rule 7)
and does not need a separate counter: not pushing off that hard is free and always available.

## 2. The compromise, named

Implemented surface gravity is **0.22× vanilla**, not 1/70th.

| | Jump height | Hang time |
|---|---|---|
| Vanilla (Earth-ish) | 1.1 blocks | 0.5 s |
| **0.22× (this)** | **5.0 blocks** | **2.4 s** |
| 1/70th (honest) | 87 blocks | ~2 min |

This is a **twelvefold fudge and it is a playability decision, not a physics claim.** It is
recorded here rather than buried in a constant because the alternative — writing 0.0011 in the
code and letting people assume it was derived — is the sort of quiet dishonesty this project
keeps catching in itself.

**What the compromise preserves is the lesson.** Five-block jumps with a two-and-a-half second
hang still take control away at the moment you commit, still make aiming matter, and still
leave you unable to stop. A jump height nobody can aim teaches nothing except frustration.

### And the depth gradient is dropped, with the arithmetic

PLAN asks for gravity "tunable per depth — near-zero in the core, faint at the surface". That
is real physics — inside a uniform sphere the shell theorem gives `g(r) = g_surface · r/R` — and
on this body it is **numerically meaningless**:

```
dimension height = 384 blocks ≈ 384 m
R = 250 km
so across the entire playable depth range, r/R changes by 0.15 %
```

You would have to dig **25 km** to lose a tenth of your weight. Implementing a gradient a
player could feel would mean inventing a curve the physics does not have, so it is not
implemented. PLAN is corrected rather than satisfied.

**Nothing is lost by dropping it,** because depth already matters more interestingly and for a
real reason: in vacuum there is no terminal velocity, so the deep shaft is the dangerous one.

## 3. Decomposition

```
M1  The physics       MC-free: impact energy, the survivable closure speed, what a fall costs
M2  The instrument    closure rate, before you arrive                       ← rule 7
M3  The hazard        kinetic impact replaces fall damage, any direction
M4  Locomotion aids   magnetic boots, tether — the convenience layer, after
M5  Verification
```

### M1 · The physics *(this slice)*

| | |
|---|---|
| **Does what** | Turns a speed into a consequence. Kinetic energy per kilogram is ½v², so damage goes as **v²** and there is a speed below which a suited body simply absorbs it |
| **Player does what** | Falls, jumps, gets flung. Nothing to learn yet |
| **Player sees what** | Through M2 |
| **Fails how** | A threshold too low makes ordinary movement lethal; too high and the deep shaft — the one genuinely dangerous thing here — costs nothing |
| **Proven how** | Unit tests on the shape of the curve *and* on the specific distances: a room-height drop must be free, a mineshaft must not |

### M2 · The instrument *(this slice — rule 7)*

| | |
|---|---|
| **Does what** | Shows closure rate: how fast you are moving, against how fast you can survive arriving |
| **Player does what** | Reads it while drifting, and does something about it while there is still time |
| **Player sees what** | A speed row on the HUD, coloured at the point where arriving stops being free. Real spacecraft carry closure-rate indicators for exactly this reason |
| **Fails how** | Without it, a fatal velocity and a harmless one look identical — you are floating in both |
| **Proven how** | Unit tests on the reading; the HUD itself needs `runClient` |

### M3 · The hazard *(this slice)*

| | |
|---|---|
| **Does what** | Replaces fall damage with impact damage in **any** direction, computed from the velocity actually arrived at |
| **Player does what** | Pushes off gently, or does not |
| **Fails how** | Being flung into a wall and taking nothing, which is what vanilla does today because it only measures vertical fall distance |
| **Proven how** | A scenario driving a real entity into a wall sideways at speed |

### M4 · Locomotion aids *(this slice)*

**Deliberately after the hazard**, which is the opposite of the thermal phase's ordering and
for a reason: there the counter had to ship with the danger because cold happens *to* you. Here
the counter is free from the first second — push gently — so these are convenience rather than
the thing that makes it survivable.

**Two aids, and they must not be the same mechanic twice** (rule 8). The problem has two halves
and they want different verbs:

| | Answers | Verb | Cost |
|---|---|---|---|
| **Magnetic boots** | *"I cannot stay on the deck"* | **stand** | slow, and only on a metal floor |
| **Grab rails** | *"I pushed off and cannot stop"* | **catch** | you had to build them along the route, in advance |

Boots stop you *leaving*. Rails stop you *travelling*. One is worn and always with you; the
other is infrastructure you planned. Neither substitutes for the other, which is the test rule
8 actually asks.

#### M4a · Magnetic boots

| | |
|---|---|
| **Does what** | Ferromagnetic soles clamp to a metal deck. On metal you walk normally; off it they are dead weight |
| **Real?** | Yes — shipyard and hull-inspection work uses them. They do *not* work on the ISS, because spacecraft are aluminium. They work here **because this mod's metallurgy is iron-nickel**, which is a consequence of the ore chain rather than a convenience |
| **Player does what** | Fits them, and builds floors out of hull plate where they want to walk |
| **Player sees what** | Directly: on metal they walk, off it they float. Plus a grip indicator, because "why are my boots not working" needs an answer that is not silence (rules 9 and 18) |
| **Fails how** | Standing on rock with boots fitted and wondering why nothing changed |
| **Costs what** | **Speed.** You peel each foot off the deck; real magnetic boots are laborious. So they are not simply better than not wearing them, and there is a reason to take them off |
| **Proven how** | Unit tests on the grip decision and the speed cost; a scenario standing a player on metal and on rock |

#### M4b · Grab rails

| | |
|---|---|
| **Does what** | A rail you can catch hold of. Touching one arrests you: no impact damage, and you hold position instead of continuing |
| **Real?** | Every EVA ever performed. The ISS is covered in handrails precisely because there is nothing else to hold, and translation along them is how astronauts actually move |
| **Player does what** | Lines a shaft or a long run with them before using it |
| **Player sees what** | You stop. The absence of the damage you were about to take is the readout |
| **Fails how** | The shaft you did not line. That is a planning failure and it should read as one |
| **Costs what** | Iron, and the foresight to place them before the fall rather than after |
| **Proven how** | A scenario dropping something down a lined shaft and an unlined one |

#### The tether — **deferred, with the reason**

A grapple point and a line that arrests drift. Not built, because it needs a rope entity and
its rendering, and **no automated gate in this project draws a frame** — landing a mechanic
whose entire feedback is a line on screen, unverifiable, is how the field indicators shipped
invisible for months (rule 15's story).

Its function — arresting drift — is covered between the two aids above: rails catch you on a
route you prepared, boots hold you where you are. What the tether would add is arrest on a
route you did *not* prepare, which is a genuine gap and is written down as one rather than
quietly dropped.

## 4. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | speed zero / below the free threshold / just over / far over; vertical, horizontal, diagonal; suited and not; short drop / room height / mineshaft / the full dimension |
| **Player behaviours** | steps off a ledge; jumps normally; sprint-jumps across a chasm; digs straight down a hundred blocks and steps in; rides a long shaft deliberately |
| **World events** | landing in water; landing on a slab; the shaft being dug deeper after the first fall |
| **Expected** | ordinary movement never hurts; a room-height drop is free; a deep shaft is lethal and was readable on the way down; horizontal impacts count |

**The row that matters most:** *ordinary movement never hurts.* A phase whose whole reward is
movement cannot punish the movement it just gave away — and a v² curve gets that wrong very
easily at the bottom end.

**The second:** *the deep shaft is lethal.* That is the one genuinely new danger here, it is
the thing vanilla intuition gets backwards, and if it does not hold, low gravity is a
strictly-safer Minecraft with a longer jump.

**Mutations planned:** make damage linear in v instead of quadratic → the shaft row goes red
while the ordinary-movement row stays green; drop the free threshold to zero → the ordinary
movement row goes red.

## 5. Test plan for M4 (rule 12 — written before these tests)

| Enumerate | Rows |
|---|---|
| **Variants** | boots fitted / not; standing on hull plate / insulated plate / rock / air; rail present on the way down / absent; arriving slowly / fast |
| **Player behaviours** | fits boots and walks a metal deck; fits them and walks on rock; lines a shaft with rails then jumps in; forgets to line it; grabs a rail at lethal speed |
| **World events** | the metal floor being mined out from under them; the rail broken mid-fall |
| **Expected** | boots grip only on metal and cost speed; a rail cancels the impact that would otherwise land; neither aid does the other's job |

**The row that matters most:** *a rail cancels an impact that would otherwise kill.* That is
the counter, and if it does not fire the aid is decoration on a hazard that still kills.

**The second:** *boots cost something.* An aid that is strictly better than not having it is
not a decision, and the phase's reward is movement — boots that were free would delete it.

**Mutations planned, and each hit exactly what it was predicted to:**

| Mutation | Went red |
|---|---|
| Boots grip on everything | `bootsGripMetalAndNothingElse`, `neitherAidDoesTheOthersJob` |
| Gripping costs no speed | `grippingCostsSpeedAndNotGrippingCostsNothing` |
| A rail stops cancelling the impact | `catchingARailCancelsAnImpactThatWouldOtherwiseKill` |

## 6. What building M4 changed

**A block shipped last phase with no texture, and nothing in the project could see it.** The
insulated hull plate went in with a `createTrivialCube` call and no
`block/insulated_hull_plate.png`; build, datagen and seventy-seven gametests all passed, and
the block would have rendered as the missing-texture chequerboard in a habitat wall. A missing
texture is a *legitimate* runtime state in Minecraft, so nothing is logged and nothing fails.

That is rule 15's argument exactly — *if the failure mode is "looks fine until you are standing
in exactly the wrong place", write the arithmetic* — so `TextureCoverageTest` now checks three
things no gate checked before: that generated models, hand-authored models and Curios slot
icons all name textures that exist. Mutation-verified by removing two of them.

**And rule 20 collected another instance, in the place it always collects them.** `ModBlockLoot`
kept two hand-written lists — the `dropSelf` calls and `getKnownBlocks()` — that had to agree.
The grab rail got one and not the other, and datagen failed with *"created block loot tables
for non-blocks"*, a message about the bookkeeping rather than the mistake. Fixed structurally:
`add(Block, LootTable.Builder)` is the single funnel every helper goes through, so overriding it
records the set and the second list is gone.

## 7. The hole: §1's own headline mechanic was never implemented

**Found in play, reported directly:**

> "из-за того что нету силы которая векторно будет кидать персонажа в гравитации (не только по y),
> если гравитация = 0 (за пределами астероида) игрок просто может ходить по воздуху и ему ничего
> мешать не будет"

**This is correct, and it is not a small bug — it is this document's own §1 table, undelivered.**
That table opens by refusing the lazy version of the phase ("a gravity multiplier. Jump higher, fall
slower, done... which is rule 8's definition of a mechanic reskinned") and states the real content
in its first row:

> | Nothing to push against once you leave the ground | A jump is a **commitment**. You aim before you push, not during |

What actually shipped is the gravity multiplier the section refuses. `AsteroidGravity` applies a
modifier to `Attributes.GRAVITY` and nothing else; `LocomotionAidEvents` touches
`Attributes.MOVEMENT_SPEED` only *while gripping*, on the ground, on metal. **Nothing anywhere
reduces mid-air horizontal control**, so vanilla's full air steering survives untouched. A player in
flight still accelerates, turns and stops at will — the exact opposite of "you aim before you push,
not during".

The rim makes it visible. `Microgravity.gravityMultiplierAt` floors at
`GRAVITY_MULTIPLIER × RIM_GRAVITY_FLOOR` = `0.22 × 0.15` ≈ **0.033**, so beyond the body a player
falls at roughly 3% of vanilla while retaining 100% of vanilla's steering. That is not
"low gravity"; from inside the game it is walking on air.

### 7.1 Why every gate missed it

The same reason §4a.0's hole survived: **there was no arithmetic to check, because the missing thing
was never given a home.** `Attributes.GRAVITY` is real, syncable and correct — rule 2's argument for
using it over custom movement code still holds, and the tests that exist all assert things about
*fall rate*, which is genuinely right. Nothing failed. The gap is between two documents' worth of
intent and one attribute's worth of scope, which is invisible to any test that does not know the
design's own prose.

It also cannot be caught by a gametest as this project's harness stands: the harness player cannot
be given real movement input (see the harness-limits note this project already keeps), so "does the
player coast or steer" is a `runClient` question by construction.

### 7.2 What this does *not* license

Not a rewrite into custom movement code. Rule 2's reasoning against reimplementing the fall is
unchanged, and this phase's whole compromise (§2) was chosen to keep vanilla's own physics
authoritative. The fix wants the smallest real addition that makes traction a thing the world grants
or withholds — not a second movement system running beside Minecraft's.

### 7.3 Candidate directions, undecided on purpose

Named so the next session starts from a shortlist rather than a blank page. **None of these is
chosen here** — this section records a hole, and picking between them is its own leaf plan with its
own rule-10 table:

1. **Cancel air control, keep momentum.** While airborne and not gripping, damp the player's
   *input-driven* horizontal acceleration toward zero while leaving existing velocity intact. Closest
   to the real physics and to §1's own words; the open question is how it feels to lose steering the
   instant you leave a surface, and whether that reads as "space" or as "broken controls".
2. **Traction as a real surface property.** Generalise what the magnetic boots already do: grip is
   granted by contact with something, and horizontal control scales with it. Fits the existing
   `LocomotionAids` model and makes the boots a stronger answer to a real problem rather than a
   cancellation of a number.
3. **Something to push off.** If a jump is a commitment, the interesting verb is choosing the push —
   aim, charge, launch, then coast. This is the version with actual gameplay in it, and also the
   largest; §M4's unbuilt tether is its natural partner, since a coasting player with no way to
   arrest is a player who needs a line.

Whichever wins, it must be evaluated at the same position in the same tick as
`gravityMultiplierAt`, for the cancellation-identity reason §1.2 of
[asteroid-body-b2.md](asteroid-body-b2.md) already gives about the boots.

### 7.5 Decided and built: candidate #1

**Reported again, independently, before this section was acted on** — the same symptom, in the
player's own words a second time: "если гравитация = 0 игрок просто может ходить по воздуху,
гравитация влияет только на вертикальную ось что неправильно". Two independent reports of the
same undelivered promise is not a coincidence worth re-diagnosing; it is confirmation to stop
choosing between the candidates and build the one closest to §1's own words.

**Candidate #1 — cancel air control, keep momentum — chosen.** Not #2 (traction as a surface
property): that reframes the whole mechanic around grip, which magnetic boots already own
entirely within the grounded case, and #1 needed no new concept to answer the actual complaint.
Not #3 (something to push off): correctly named as the largest option and the tether's natural
partner — a real gameplay addition, not a bug fix, and out of scope for closing a hole this
document already diagnosed in full.

**Where it lives.** `LivingEntity.getFrictionInfluencedSpeed` reads `onGround() ? <ground speed>
: getFlyingSpeed()` — vanilla's own air-control speed is `getFlyingSpeed()`'s return value alone,
added to `deltaMovement` every tick by `moveRelative`. `AirControlMixin` injects at its return
and replaces it with `0.0F` whenever `Microgravity.hasAirControl(onGround())` is false in the
asteroid dimension — `moveRelative(0, input)` then adds the zero vector regardless of input, so
existing momentum passes through `travelInAir` untouched. `getFlyingSpeed()` is only ever called
from the branch where `onGround()` is already false, so grounded movement — including the
magnetic boots' existing grip and speed cost — is untouched by construction, not by a second
condition that could drift from the first.

**Why this needed no new "traction" concept.** §7.3 described a function of "(grounded?,
gripping?, surface, gravity multiplier)" because candidate #2 was still open. Once #1 was chosen,
gripping and surface dropped out entirely: they only ever matter while grounded, and grounded
movement was never touched. What remained was a pure function of one boolean —
`Microgravity.hasAirControl(onGround)` — honest rather than under-engineered, because the real
physics (Newton's third law: nothing to push against means zero net self-applied force) really is
that simple.

**What this does not change.** Fall damage's replacement by impact damage (M3), the deep shaft's
lack of terminal velocity (`VacuumFallMixin`), and both locomotion aids are untouched — a rail
still arrests drift by zeroing velocity directly, which composes fine with input simply adding
nothing on top.

**Test plan, resolved.** §7.4's boundary cases collapse to the two rows a one-boolean function
actually has: grounded (control) and airborne (none) — no transition-spike case exists because
there is no continuous value to spike, only a per-tick gate matching `onGround()`'s own per-tick
gate exactly. `MicrogravityTest.AirControl` proves the pure function; `MicrogravityWiringTest`
proves the mixin exists, is registered, targets the right method, is gated on the right
dimension, reads the shared fact rather than a second inline condition, and actually cancels the
return rather than merely observing it — the same four-part shape `vacuumHasNoTerminalVelocity`
already established for §6's mixin. **Still deliberately `runClient`:** whether zero air control
reads as "space" rather than "broken controls" is exactly the question §7.4 named and no
automated gate can answer it.

**Mutation record.**

| Mutation | Expected | Result |
|---|---|---|
| `hasAirControl` returns a constant regardless of `onGround` | both `AirControl` tests cannot both pass | red (one of the two goes red for either constant) |
| Remove `ModDimensions.ASTEROID_LEVEL` gate from the mixin's own source | wiring test's dimension-gate assertion fails | red |
| Remove the `cir.setReturnValue` call, leaving the injection a no-op read | wiring test's cancellation assertion fails | red |

### 7.4 Test plan for the fix (rule 12 — written now, before any of it)

**Unit-testable.** Whatever "traction at this position, in this state" becomes, it is a pure
function of (grounded?, gripping?, surface, gravity multiplier) and belongs in `sim/gravity`
alongside `Microgravity` — testable with no Minecraft at all, the same shape `LocomotionAids`
already has. Boundary cases: fully grounded on metal with boots (full control), airborne over the
rim (none), and the transition tick between them, which must not spike.

**Deliberately `runClient`.** Whether it feels like space or like broken controls. That is the whole
question and no automated gate can answer it.

**Mutations to run.** Make traction constant regardless of grounding — the airborne-control test
must go red. Let traction damp *existing velocity* rather than input acceleration — the
"momentum is preserved" test must go red, because damping velocity would silently reintroduce the
air drag this airless body must not have.

## 8. M1's other promise: suit protection against impact, closed

**Found by audit, not in play — the same document, a second unbuilt promise.** §7 is about the
headline mechanic (mid-air control); this one is smaller and sat inside M1's own "Does what" row
the whole time: *"there is a speed below which a suited body simply absorbs it."* `Microgravity`'s
own class doc says the same thing again — *"a suited body absorbs a bounded amount of it."*
Neither ever shipped. `impactDamage(double speed)` took no suit argument, `KineticImpactEvents`
called it with nothing but the closure speed, and the row this document's own §4 test plan
enumerates as a variant — **"suited and not"** — had no code path that could ever tell the two
apart. A fully repaired, sealed, tanked suit and a t-shirt took identical damage from an identical
arrival. `MicrogravityTest` is thorough about the v² shape and says nothing here, for the same
reason rule 87 names: a test cannot assert the existence of a fact nobody wrote.

### 8.1 What "suited" means here

Not "wearing a suit" as an inventory fact. That would score a suit sitting open on a hook, or worn
with the visor up in a pressurised habitat, the same as one sealed and doing its job — rule 88's
own mistake, in a new hazard. A suit's rigid shell and internal padding only brace against the
wearer while it is actually sealed and pressurised; unsealed, it hangs loose and the wearer is
exactly as exposed as bare clothing. So the gate is the same instantaneous fact rule 88 built —
`SuitCondition.isCurrentlySealed` — not a third parallel "is this suit protecting me" computation.

### 8.2 The bound

**"Bounded", not "reduced".** A suit does not scale the whole curve down — a rigid shell has a
fixed amount of give before it behaves exactly like no suit at all, so its protection has to
*shrink as a fraction of the hit* the harder the arrival is, not stay proportional to it forever.
Modelled as a bonus to the free-arrival speed itself (`Microgravity.SUIT_ABSORPTION_SPEED`) rather
than reshaping the curve: the quadratic's shape and its `FATAL_SPEED` anchor are untouched, sealed
or not — only the point where the curve starts climbing moves.

**Chosen value: half of `FREE_SPEED`.** A sealed suit is forgiven again what an unprotected body's
own give already forgives it — not derived from a physical constant (there is no such constant
for a fictional suit's cushioning to derive from), so it is named as a playability choice in the
rule-41 style, sized against a number already in the file rather than picked from nothing, and open
to retuning after a playtest exactly like `GRAVITY_MULTIPLIER` itself.

### 8.3 Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | sealed / not sealed; speed at zero, inside the newly-forgiven band, at `FATAL_SPEED`, far beyond it |
| **Player behaviours** | sprints into a wall with a broken or unsealed suit; sprints into the same wall sealed; free-falls down a shaft sealed the whole way |
| **World events** | none — this is a pure function of speed and suit state, nothing in the world changes it |
| **Expected** | an unsealed or unsuited arrival costs exactly what it costs today, unchanged; a sealed suit forgives a band of speed an unsealed body would already be hurt by; a sealed suit never costs *more* than an unsealed one at the same speed; far beyond `FATAL_SPEED` the sealed and unsealed readings are both severe — the bound has a bound |

**The row that matters most:** *the protection never costs more than having none, and never keeps
scaling.* A suit that cost extra would be a bug in the opposite direction from the one being fixed;
a suit whose forgiveness kept pace with speed forever would quietly delete the hazard the way
rule 8 refuses.

**Mutations planned:** make the suit's bonus a percentage of speed instead of a fixed offset — the
"far beyond `FATAL_SPEED` both readings are severe" test must go red, because a percentage bonus
keeps growing exactly where a bounded one is supposed to run out.
