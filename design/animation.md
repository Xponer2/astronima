# Plan — Moving Parts (machine-io.md M6)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–12 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **A1 mutation-verified; A2/A3 code-complete and confirmed working in-game by the
player. A4 (impeller) removed on the player's call — it was invisible. Valve reshaped to a
slim inline fitting on the same call.**

Progress:
- **A1 — angle mathematics.** `client/render/MovingParts.java` + `MovingPartsTest`
  (8 tests). The three wheel properties mutation-checked: 360° travel → red, fractional
  stepper → red, all-settings-one-angle → red. The fractional-stepper mutant initially
  survived a too-loose test and forced it to be tightened to assert constant-rate motion —
  recorded because that is the mutation check doing its job.
- **A2 — valve block entity.** `GasValveBlockEntity` holds one client-only unsaved float;
  `GasValveBlock` is a `BaseEntityBlock` with `RenderShape.MODEL` and a client-only ticker.
  Persists nothing — the blockstate stays the sole truth, and the gametests (save/reload,
  shut-valve) still pass, which is the guarantee.
- **A3 — handwheel.** `PlumbingModels.wheel()` (real 3D geometry, verified against the
  ConduitRenderer pose recipe from decompiled sources), drawn by
  `PlumbingIndicatorRenderers.Valve`, turning about the vertical on top. **Confirmed
  working in-game by the player** ("все работает").
- **A4 — impeller. Removed.** It was built to spin in the pump's suction housing, but from
  outside nothing could see it turn: *"зачем у насоса крыльчатка, если её не видно даже"*.
  An animation with no viewer is decoration, which rule 8 forbids, so it was deleted rather
  than kept — the impeller model, its client tick on the pump, and its coast-down maths all
  gone. The pump keeps its status gauge, which *is* readable.
- **Valve reshaped (player request):** *"сделать его меньше как трубу, с вентилем на ней"*.
  It was a full 16³ cube; it is now a pipe-diameter tube in line with the run, with an
  `AXIS` so it sits flush between the pipes on either side, the bore on its ends (read down
  the line), and the handwheel on top. `.noOcclusion()` + a per-axis `VoxelShape`; it now
  classifies LEAKY like the pipe rather than sealing a wall, which is correct — valves live
  in runs, and the port is the boundary. Five hand-authored tube models + an inventory model
  with the wheel baked in so the item is not mistaken for a bare pipe. Datagen dispatches
  SETTING × AXIS.
- **Valve refinements (second round of player feedback):** *"слишком квадратная… слишком
  большой… постоянно сверху… можно же и повернуть… проверить трубу к затвору где нету
  конекта."* Four changes:
  1. **Wheel smaller and rounder** — half the radius, and an octagonal rim (four short axis
     edges + four chamfer corners) instead of a square plate.
  2. **Wheel follows the axis** — the BER reads `AXIS` and puts the bonnet perpendicular to
     flow: on top for a horizontal valve, out to the side (`rotationZ(-90°)`) for a vertical
     one, instead of always capping the top.
  3. **The valve conducts and connects only along its axis** — `GasPipeBlock.connectsToward`
     and `PipeNetworks.conducts` make it a true inline two-port fitting; a pipe on its flank
     no longer draws an arm into solid body or (worse) conducts through it, which had made
     the axis a lie. Existing inline-valve gametests still pass, so the change is safe.
  4. **Gametest** `scenario_valve_conducts_along_axis` — in line, the room is reachable;
     turned across the run, it is not. Mutation-checked. (1) and (2) are visual, so the new
     shape and side-mounted wheel await a `runClient` look; (3)/(4) are proven server-side.

Implements [machine-io.md](machine-io.md) §4 item 2 (M6). The GeckoLib question was
already decided there: **vanilla BER now, GeckoLib at the crusher**, where jaws and drums
are genuinely keyframed multi-bone animation. One bone turning by an angle is
`poseStack.mulPose()`.

---

## 0. What is actually wrong

> *"Сейчас вентиль показывает положение пятью статичными текстурами, это плохо."*

Correct, and it is worth being precise about *why*, because the fix follows from it.

A handwheel is a **continuous control**. Five discrete images of it say "this control has
five positions", which is a lie about the object — a real gate valve's wheel turns
smoothly and its position is read from *how far round it is*. The five-texture version
also cannot show the one thing that makes a control feel like a control: that it
**responds**. You click, and the world snaps rather than moves.

The bore narrowing is a different channel and it is **not** wrong — it is the
distance-readable one, and it stays exactly as it is.

| Channel | Now | After |
|---|---|---|
| Bore aperture | 5 blockstate models, narrows with setting | **unchanged** — still the readable-at-distance channel |
| Handwheel | 5 static poses baked into those models | BER, turns smoothly to the setting |
| Pump impeller | nothing at all | BER, spins while running, coasts down when it stops |

---

## 1. The constraint that shapes the whole thing

**The valve has no block entity.** `GasValveBlock` is a plain `Block` carrying
`IntegerProperty SETTING`. A `BlockEntityRenderer` attaches to a block entity and to
nothing else, so animating the wheel means adding one.

That is a load-bearing decision, because the gas test plan
([test-plan-gas.md](test-plan-gas.md) §3) records the current guarantee as:

> *Save and reload — tank contents survive; **valve/pump state is blockstate, not
> entity***

So the rule for this work:

> **The new block entity persists nothing and decides nothing.** `SETTING` on the
> blockstate stays the sole source of truth. The block entity holds one float — where the
> wheel currently *is* on screen — which is client-only, never saved, never synced, and
> never read by the simulation.

If the block entity ever grows a saved field, that guarantee is gone and `PipeNetworks`,
the save/reload scenario and the shut-valve scenario all start depending on something new.
Stated here so that the next person to touch it has to break the rule *deliberately*.

**Cost, stated honestly:** the baked model loses its wheel rim and spokes (the BER draws
those), so the valve's *item* form needs its own model with a static wheel, or it appears
in the hand as a bare body. That is a real regression on one surface and it is the price
of the wheel moving in the world. Alternative considered and rejected: keep the wheel in
the model and have the BER draw a second one — a wheel that double-images at every angle
except one is worse than a still one.

---

## 2. Decomposition

```
A1  Angle mathematics      Minecraft-free, unit-tested — the part that can be proven
A2  Valve block entity     an animation anchor that persists nothing
A3  Valve handwheel BER    draws A1's angle
A4  Pump impeller BER      spins while running, coasts when it stops
A5  Honest verification    what the gates actually prove, and what only runClient can
```

**A1 first, and separately**, for the same reason `HudScale` is Minecraft-free: it is the
only part of this that a test can hold. Everything downstream is pixels.

---

## A1 · Angle mathematics

New class `client/render/MovingParts.java` (or two small ones), **Minecraft-free**, in the
same spirit as `client/hud/HudScale`: display behaviour separated from drawing so the
behaviour can be unit-tested against the claim it makes.

| | |
|---|---|
| **Does what** | Maps a valve setting to a wheel angle, and advances a displayed angle toward it at a fixed rate per tick. For the pump, advances a spin angle while running and decelerates it when not |
| **Player does** | Clicks the valve; watches the wheel turn. Watches the pump's impeller spin up and coast down |
| **Player sees** | The wheel *travelling* to its new position over ~0.4 s rather than teleporting; the impeller turning while the pump works |
| **Learns it how** | It is a handwheel. Turning it closes the hole — the same lesson the bore already teaches, now in a second channel that reads up close |
| **Fails how** | Not really a failure mode of its own; it fails by looking wrong — a wheel that jitters, overshoots, never arrives, or reads the same shut as open |
| **Proven how** | Unit tests on the four properties below, each mutation-checked |

### The four properties, and why each is a player-visible claim rather than a number

1. **Shut and full open never look alike.** Total travel from setting 0 to setting 4 is
   strictly less than 360°. At exactly 360° a shut valve and an open one are the same
   picture, which is the rule-9 defect this project already shipped once. **45° per step,
   180° total.**
2. **Every setting is a distinct angle.** Five settings, five angles, no two equal — the
   `BlockStateVisibilityTest` guarantee restated for the channel a JSON test cannot see.
3. **The wheel always arrives, and stops.** From any starting angle, stepping toward any
   target reaches it in bounded time and then does not move. A wheel that overshoots and
   hunts around the target forever is a visible bug, and floating-point stepping produces
   exactly that unless it is written not to.
4. **The impeller does not snap back.** When a running pump stops, the spin angle keeps
   advancing by a decreasing amount and settles — it does not jump to zero. Real rotating
   machinery has inertia and coasts down; a spinning thing that vanishes to its start
   position reads as broken.

Property 4 is the one that earns its keep as *science rather than polish*: a pump
coasting to a halt is the visible evidence that it has mass, and it costs one line of
decay to be true instead of arbitrary.

### Test plan for A1 (rule 12 — written before the test)

| Enumerate | Rows |
|---|---|
| **Variants** | setting 0 / 1 / 2 / 3 / 4; displayed angle already at target, below it, above it, wildly out of range; pump running / just stopped / long stopped / restarted mid-coast |
| **Player behaviours** | clicks once; clicks five times fast (target changes while the wheel is still travelling); clicks and walks away; wraps 4→0 in one click, which is the largest single move |
| **World events** | block replaced (blockstate change destroys and recreates the entity — the wheel restarts from its default, which must be *stated* as acceptable rather than discovered); chunk reload; two valves at different settings side by side |
| **Expected outcome** | per the four properties: bounded arrival, exact stop, distinct angles, no snap-back |

The "clicks five times fast" row is the one most likely to expose a bug and least likely
to have been thought of while writing the code: the target moves while the wheel is
mid-travel, and a stepper written as "interpolate 20 % of the remaining distance each
tick" never arrives at all.

**Mutation checks, planned in advance:** make the step overshoot (property 3 red); make
total travel 360° (property 1 red); make the stopped impeller reset to 0 (property 4 red);
make two settings share an angle (property 2 red). Each must be seen failing.

---

## A2 · Valve block entity

| | |
|---|---|
| **Does what** | Exists so a renderer can attach. Holds the displayed angle and its previous value for partial-tick interpolation. Persists nothing |
| **Player does** | Nothing — never sees it, never opens it |
| **Player sees** | Nothing directly; it is the anchor the wheel is drawn from |
| **Learns it how** | n/a — invisible infrastructure |
| **Fails how** | Registered against the wrong block → no renderer runs and the wheel never appears; **`runClient` is the only thing that catches this** |
| **Proven how** | `runClient`, and the registration test below. Honestly: mostly `runClient` |

Ticked **client-side only**, via the block's ticker returning a ticker only when
`level.isClientSide`. Fixed rate per tick, not per frame: a frame-rate-dependent easing
runs at different speeds on different machines, which is the kind of thing that is never
noticed by the person who wrote it on one computer.

---

## A3 · Valve handwheel BER · A4 · Pump impeller BER

| | |
|---|---|
| **Does what** | Draws the wheel / impeller rotated by A1's angle |
| **Player does** | Right-clicks the valve to step it; plumbs the pump so it runs |
| **Player sees** | Wheel turns 45° per step over ~0.4 s. Impeller spins while the pump's lamp is green, coasts down when it stalls or loses its route |
| **Learns it how** | A spinning impeller is the most direct possible statement that a machine is working — and it makes "stalled" legible as *stopped* rather than as *broken*, which is the confusion `PlumbingReadings` already exists to fight |
| **Fails how** | A pump with no route never spins, so a misplumbed pump is visibly inert from across the room rather than only via its indicator |
| **Proven how** | `runClient` — see A5. There is no automated proof and this document does not pretend otherwise |

Both follow the existing `PlumbingIndicatorRenderers` shape: the extract/submit split, a
render state carrying what was read, and the distance gate — a valve out at
`FieldIndicator.FAR_RANGE` should not be animating.

---

## A5 · What the gates actually prove

Recorded plainly, because the project's own history is of green gates and broken pixels —
the Jade `registerClient` crash, the never-registered gametest, the Jade providers wired
to no block.

| Claim | Proved by | Real? |
|---|---|---|
| Angles are correct and well-behaved | JUnit on A1, mutation-checked | **Yes** |
| Shut can never look like open | JUnit property 1 | **Yes** |
| Bore still varies per setting | `BlockStateVisibilityTest` | **Yes**, already |
| Block entity registered against the valve | `runClient` | Launch-only |
| The wheel actually appears and turns | `runClient`, looked at | **Only by eye** |
| The impeller appears and spins | `runClient`, looked at | **Only by eye** |

⛔ **Deliberately not covered:** whether the correct pixels reach the screen. Nothing in
the build renders a frame. This is the same gap already recorded against
[indicators.md](indicators.md) — *"компилируются и регистрируются, но я ни разу не видел,
как они рисуются"* — and this work does not close it; it adds to it. Two ways to close it
exist and both are their own slice:

1. A screenshot harness — `runClient`, place blocks, capture, compare to a reference.
   Real, and how graphics is actually regression-tested.
2. Accept eye verification and say so.

**Recommendation: option 2 for now, option 1 as its own planned slice** once there is more
than a handful of rendered things to justify the harness. But the debt should be written
into `test-plan-gas.md` §5 as an explicit uncovered row rather than left as a thing we
both happen to know.

---

## 3. Order

1. **A1** — the maths and its tests. Standalone, provable, no client needed.
2. **A2 + A3** — valve entity and wheel. `runClient` before it is called done.
3. **A4** — pump impeller. `runClient` again.
4. Record the uncovered row in `test-plan-gas.md` §5.

## 4. Decisions taken

1. **45° per step (180° total travel)**, per `plumbing-rebuild.md` S2. Property 1 forbids
   anything reaching 360°, and `MovingParts.wheelTotalTravel()` is asserted below it.
2. **The baked bore textures were kept unchanged**, which turned out better than the plan
   feared. The five textures carry the bore-narrowing (the distance-readable channel) and
   two faint spoke-notches; the wheel now stands proud on top as real geometry, so there
   is no double-image to remove, and — because nothing was repainted — the **valve item in
   hand is unchanged**, not stripped of its wheel. The residual notch-flip on the block's
   own faces is a couple of pixels under the wheel base and reads as bolt-holes. If it ever
   bothers, the textures can be regenerated to bore-only deterministically; not worth it
   now.
3. **The screenshot harness is logged as debt** ([test-plan-gas.md](test-plan-gas.md) §5),
   not built. One valve wheel and one impeller do not yet justify the harness; it becomes
   worthwhile once several rendered things need regression cover at once.

## 5. The one remaining gate

`runClient`, run by hand, checking exactly:
- A placed valve shows a wheel on top; right-clicking it turns the wheel ~45° smoothly to
  the new setting, and a shut valve's wheel is visibly at a different angle than an open
  one's.
- A running pump shows its impeller spinning in the suction mouth; when it stalls (tank
  full) or is misplumbed, the impeller **coasts to a stop** rather than snapping still.
- The bore still narrows across settings (unchanged channel), and the client launches
  clean — the registration of two new block-entity renderers and two layer definitions is
  exactly the client-only wiring rule 4 was written about.
