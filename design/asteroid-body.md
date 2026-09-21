# The body — the asteroid as a finite object

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **decision taken 2026-08-21, written before code.** Resolves
[astra-core.md](astra-core.md) §2.4 (the core's geometry), which was that document's first
blocking question. Cross-cutting: it touches worldgen, the resource economy, the magic tier's
field model and the endgame at once, which is why it is its own document rather than a section
in one of theirs.

---

## 0. The decision

**The asteroid becomes a bounded, oblate body with a logical centre**, instead of an infinite
plane. The core sits at that centre.

| | |
|---|---|
| Centre | `(0, 16, 0)` — and the core is there |
| Vertical radius | 80 blocks |
| Equatorial radius | **240 blocks** (tunable — §6.1) |
| Flattening | 3 : 1 |
| Extent | y −64 … 96 vertically, 480 blocks across |
| Rock volume | ≈ 19.3 million blocks |

Past the rim there is no terrain. **You can walk to the edge and look over it into space.**

---

## 1. The arithmetic, and a coincidence worth noticing

The existing generator already fits this body exactly, which is why the change is smaller than it
sounds. From `AsteroidChunkGenerator`:

- `SURFACE_BASE_Y = 96` — and a spheroid centred at y16 with a vertical radius of 80 has its top
  at **y96**.
- `getMinY() = −64` — and that same spheroid has its bottom at **y−64**.

So the two constants that already exist *are* the poles of a body centred at y16. Nothing needs
re-tuning; the generator was already describing this shape without a rim.

**What actually changes:** `surfaceHeight()` gains a radial term. Surface height falls from y96 at
the centre to the rim at r = 240, with the existing `SURFACE_RELIEF` noise riding on top of that
curve rather than on top of a constant. Past the rim, the column fill loop produces nothing.

That is one function and one loop guard. It is not a new generator.

---

## 2. What bounding buys

Five things that were abstract become concrete, and each was blocking something:

1. **The core is a place.** [astra-core.md](astra-core.md) §2.4's shape B, chosen. There is one
   point in the world where it is, and it can be reached, surveyed and eventually torn out.
2. **The endgame has a side to push on.** [astra-core.md](astra-core.md) §10's ejection and
   one-sided burn are geometry now, not a scripted cutscene.
3. **The field gets a real gradient.** Astra density falls with **distance from the core** — not
   with depth. That is better in every way: moving *outward* thins the field as much as moving
   *up* does, so the map has real structure and the rim is the poorest ground on the rock.
4. **You can see the shape of your world.** Standing at the terminator, looking over the edge, is
   the strongest single image this mod can produce and it costs a radial term in one function.
5. **You end up knowing the whole rock.** 480 blocks across is intimate. By the endgame the player
   knows every part of the thing they are about to fly into a planet, which is exactly the
   relationship the ending needs.

---

## 3. The cost, stated plainly

**Resources become finite.** In an infinite world "run out" is impossible; in a 19-million-block
body it is arithmetic. This is the real price of the decision and it is not hand-waved below.

It is also, stated honestly, **the mod's own thesis arriving in the terrain**: Astronima is about a
closed system, ISRU, recycling, and the `Homestead` ending is literally *"the sim audits ten days
of zero net loss"*. A world you cannot exhaust quietly contradicts all of that.

So the answer is not "make it big enough that nobody notices". The answer is five mechanisms, in
the order a player meets them.

---

## 4. Five answers to finite resources

### 4.1 Bulk rock is not actually the problem — the arithmetic

An oblate spheroid of 240 × 240 × 80 holds **≈ 19.3 million blocks**.

A player mining continuously at two blocks a second for **five hundred hours** removes 3.6 million
— **under twenty percent**, and that is a pace nobody sustains. Bulk asteroid rock, regolith,
tailings and the common ores are not exhaustible by play. The fear is real; this particular version
of it is not, and saying so with the number is better than reassuring.

**What *is* exhaustible** is the rare end: metal-rich seams, ilmenite, chlorate, water ice, tholins.
The next four answers are about those.

### 4.2 Recycling — already the mod's spine

Metals re-smelt. The regenerative loop (Sabatier, Bosch, water electrolysis) already closes on
water, hydrogen and carbon. The scrubber's cartridges are reloadable. Nothing in the science tier
is truly consumed except **energy**, and energy comes from the sun.

This is not a new mechanic; it is the existing one finally having a reason to be mandatory rather
than tidy. A bounded world turns recycling from good practice into the way the game is played.

### 4.3 The richness gradient — running low sends you inward

Ore density rises **toward the core**. The rim is poor, the centre is rich, and the same is true
going down.

The elegance is that this is one gradient serving two systems: **the direction resource pressure
pushes you is the direction the magic tier was already sending you.** A player who mines out their
neighbourhood does not hit a wall — they get a reason to go deeper and inward, which is the
progression the whole design already wanted.

It is also physically right. A differentiated body concentrates metal toward its centre; that is
what differentiation *is*, and it is already the reason the core is metallic
([astra-core.md](astra-core.md) §0).

### 4.4 Impacts — the belt keeps delivering

**`ImpactSchedule` and `RegolithBallistics` already exist in `sim/sky`.** The asteroid gets hit,
and each impact is fresh material arriving at the surface.

- **Physically true.** A belt object is struck constantly; that is where its regolith came from.
- **Renewable by construction.** Impacts are on a schedule, so the supply is a rate, not a stock.
- **Real gameplay.** An impact is an event with a location: go and work the crater, and get there
  before the good stuff is buried.
- **Costs nothing new to justify** — the systems are built, and this gives them a consumer, which
  is rule 13's own shape.

This is the answer to "I stripped the rim and now what": the sky refills it, slowly, somewhere new
each time.

### 4.5 Astra precipitation — the magic tier's economic purpose

[astra-systems.md](astra-systems.md) §6.2 already establishes that sufficiently compressed astra
**condenses into matter**, and that this is where the player's first asterium comes from.

Extended, this is the endgame answer to scarcity: **at high enough concentration, astra
precipitates other elements too.** Expensive, slow, and gated behind most of the magic tier — but
it means there is no hard dead end anywhere in the game.

And it gives the magic tier something it did not have: **an economic reason to exist.** Magic is
not only new toys, it is the loop the science tier cannot close on its own. The mod's two halves
need each other in the direction that was previously missing.

### 4.6 The order these arrive in

| When | What carries the player |
|---|---|
| Early | bulk is effectively infinite (§4.1) |
| Mid | recycling becomes mandatory rather than tidy (§4.2) |
| Mid–late | pressure pushes inward and down, where it is richer (§4.3) |
| Anytime | impacts deliver, somewhere new (§4.4) |
| Late | astra makes matter (§4.5) |

No stage has a wall, and each hand-off is a progression beat rather than a patch.

---

## 4.7 Gravity — the question a curved world asks immediately

On a body with a centre, real gravity points **at the centre**, not at −Y. Minecraft's does not.
This is the first thing a bounded world breaks and it deserves its own answer.

### The split: direction is simplified, magnitude is not

**Direction stays −Y, and that is a named simplification (rule 8), not an oversight.** Gravity's
*direction* is assumed by movement, block placement, fluid flow, pathfinding, item drops and
rendering orientation — every one of them, throughout the engine. Changing it is not a feature, it
is a different mod. Named here so nobody later reads the curved terrain and assumes the physics
under it curved too.

**Magnitude becomes a function of position, and that is real physics, not a consolation.**

### The spin argument, which fixes the shape as well as the gravity

A rubble pile that spins fast **becomes oblate** — that is *why* it is flattened. Bennu and Ryugu
are spinning-top shaped for exactly this reason. On such a body the effective gravity is gravity
minus the centrifugal term:

- at the **poles**, full strength
- toward the **equator — the rim — it falls away**, and near the spin limit it approaches nothing
- which is why loose material migrates equatorward, which is what makes the body oblate in the
  first place

So the 3 : 1 flattening stops being a compromise forced by Minecraft's 384-block Y range and
becomes **the shape a spun-up rubble pile actually takes** — and that shape *predicts* the gravity
gradient rather than having one bolted on.

### What it does for the game, with no new mechanic

- **The rim becomes genuinely dangerous by itself.** Gravity thins as you walk out, jumps get
  longer and flatter, a stumble carries further, and the edge is somewhere you can leave the
  asteroid by accident. The most spectacular place on the rock is also the most lethal, and neither
  property had to be authored.
- **Three existing systems get the place where they matter most.** Grab rails (*"touch one while
  travelling and you stop dead"*), magnetic boots (*"gripping costs you about half your speed, so
  they are a trade rather than an upgrade"*) and the whole microgravity locomotion tier are
  currently good-everywhere and essential-nowhere. At the rim the boots stop being a trade and
  become the only way to work there.
- **The slope reads correctly.** With gravity still −Y and the surface curving down, walking
  outward is walking downhill — which is exactly how real small bodies look in photographs. Itokawa
  and Bennu read as hills you are standing on.

### Where it lands in code

`AsteroidGravity` already applies `Microgravity.GRAVITY_MULTIPLIER` as an
`ADD_MULTIPLIED_BASE` modifier on the vanilla `GRAVITY` attribute, **re-checked every tick on every
living entity**. The change is that the modifier's value is computed from the entity's position
instead of read from a constant — the tick loop, the add/remove logic and the composition with
other effects all stay exactly as they are.

**Gravity must not reach exactly zero at the rim**, or the last stretch is unstandable rather than
hard. It falls to a floor, and that floor is the number that decides whether the rim is a place you
work with equipment or a place you only look at. Rule 41's kind of number: stated as *"at the rim
you cannot stay down without boots"*, tuned by playtest.

---

## 5. What this does to the magic tier

Three of [astra-core.md](astra-core.md)'s and [astra-systems.md](astra-systems.md)'s open items
resolve or change:

- **§2.4's geometry question: answered.** Shape B — the core is one place.
- **The field's gradient is radial, not vertical.** `ρ` falls with distance from `(0, 16, 0)`.
  Every "deeper is richer" statement in the astra documents becomes "closer to the core is
  richer", which subsumes it.
- **The extraction spacing shrinks.** "Move a thousand blocks" does not fit a 480-block body.
  Sites end up **80–160 blocks** apart, and the rotation is held by **refill time** rather than by
  walking distance. That is the better version anyway — [astra-core.md](astra-core.md) §4.3 already
  flagged that a mechanic sending you a kilometre away in a game where leaving costs oxygen is
  either the best thing in the tier or the most tedious, and this removes the risk.

---

## 6. Cost to build, and the honest risks

### 6.1 The equatorial radius is a tunable, and it is the one number that matters

240 gives a 3 : 1 body — a defensible shape for an irregular fragment, and 181,000 blocks² of
surface. Larger values give more room and a flatter, less plausible body:

| R | Across | Flattening | Surface area |
|---|---|---|---|
| 240 | 480 | 3 : 1 | 181,000 |
| 320 | 640 | 4 : 1 | 322,000 |
| 400 | 800 | 5 : 1 | 502,000 |

**This is rule 41's kind of number** — it is not a slope, it is *"how long does it take to walk
across your world"* — and it wants a playtest rather than a decision here. 240 is the proposal
because the intimacy is worth more to this mod than the room.

### 6.2 The real risks

- **Existing saves.** Changing terrain generation changes every world already generated. This needs
  the migration story written before it ships, not after (rule 60's shape, one layer up).
- **A rim is a rendering and physics edge.** What happens at the boundary — fog, fall-off,
  what an entity does when it walks off — is its own leaf with its own surprises.
- **Player-built structures past the rim.** Building out into space over the edge is going to
  happen. Whether that is allowed, and what it means, is undecided.
- **A small world can feel small.** §6.1's number is the mitigation and the playtest is the check.

---

## 7. Rule-10 plan

| | |
|---|---|
| **Does what** | Makes the asteroid a real, finite body with a centre, a rim and a metallic core at the middle of it |
| **Player does what** | Lives on it. Eventually walks to the edge and looks over. Digs inward rather than only down, because inward is richer. Works impact craters as they arrive. Finally goes to the centre |
| **Player sees what** | The ground falling away toward the rim; space over the edge; ore getting richer as they go in; a crater that was not there yesterday |
| **Learns it how** | By walking. The shape teaches itself, which is the cheapest teaching in the mod. The richness gradient is visible on the instruments they already carry |
| **Fails how** | Walking off the rim is exactly as survivable as any other vacuum mistake, and the mod already models that. Mining out a neighbourhood is not a fail state — it is the push inward |
| **Proven how** | Geometry held arithmetically: no terrain past the rim, terrain everywhere inside it, the surface curve matching the spheroid at sampled radii. Resource density really rising inward. An impact really depositing reachable material. A save from before the change still loading |

---

## 8. Test plan (rule 12)

**Variants.** Columns at r = 0, r = R/2, r = R−1, r = R+1, r ≫ R. The four cardinal directions and
two diagonals (a radial term written against `x` only would pass a one-axis test). y at the top of
the spheroid, at the centre, at the bottom, and below the floor. Ore density sampled at several
radii. An impact at the centre, near the rim, and past it.

**Player behaviours.** Walks from the centre to the rim in a straight line. Digs straight down at
the rim, where there is almost no rock. Builds a platform out past the edge. Mines out one area
completely and looks for the next. Waits for an impact instead of travelling.

**World events.** Chunk generation at the rim boundary from both sides. A save generated before the
bound is applied, loaded after. Chunk unload/reload at the rim. An impact landing in an unloaded
chunk.

**Expected outcome** — per leaf. The headline claims: **no terrain exists past the rim in any
direction**; terrain exists everywhere inside it; the surface height at a sampled radius matches the
spheroid within the relief band; ore density at r = 0 exceeds ore density at r = R/2 exceeds
density near the rim; and an impact deposits material a player can actually pick up.

**Deliberately uncovered.** Whether 480 blocks *feels* right (§6.1) — that is `PLAYTEST.md`, and it
is the single most important thing to check by hand in this whole change.

**Then prove each test can fail (rule 12's second half).** Remove the radial term from
`surfaceHeight` and confirm the rim test goes red — if it stays green the test is sampling only
inside the body and proves nothing about the boundary, which is the trap a geometry test falls into
most easily. Flatten the ore gradient and confirm the richness test catches it. Make the radial
term depend on `x` alone and confirm the diagonal samples catch it. Every mutation a real code
change, never a commented line (rule 33).

---

## 9. Open questions

1. **The equatorial radius** (§6.1). Playtest, not prose.
2. **What the rim looks and behaves like** — fog, fall-off, the edge of the last chunk, what
   happens to an entity that walks off. Its own leaf.
3. **Migration for existing saves** (§6.2). Needs answering before this ships.
4. **Building past the rim.** Allowed, blocked, or allowed-and-meaningful.
5. **How rich the inward gradient should be** (§4.3). Too steep and the rim is worthless; too flat
   and it does not pull. Rule 41 again.
6. **Whether impacts should be steerable or predictable** (§4.4). A forecast makes them plannable;
   a surprise makes them events. Probably both, at different tiers.
