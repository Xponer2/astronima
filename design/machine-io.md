# Plan — Machine I/O: where things go in, where they come out

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–15 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **M3/M4/M6/M7 done. M1 deferred with reason (§4). M2/M5 planned.**

**The nozzle failure, recorded:** M4 called for *geometry* — a protruding spout, a
recessed bore. It was implemented as flat 16×16 textures painted to look like those
shapes, and at normal viewing distance both pump faces read as the same dark square.
A painted hole is not a hole. Real fix: model elements that stick out and cut in, like
the pipe's arms already do. Until then the Jade tooltip carries the meaning.

Decisions taken: vanilla BER rotation now with GeckoLib deferred to the crusher;
nozzle geometry rather than configurable sides; pump first as the proving ground.

---

## 0. The problem

> *"we need better system like in mekanism... where is output, where is input, what slot
> output what slot is input, also it is best choice for pump, becouse i still didnt
> understand how it works nothing is explaining this to me"*

Three separate failures, and it is worth naming them separately because they need
different fixes:

| # | Failure | Where it bites |
|---|---|---|
| 1 | **Faces are unmarked.** Nothing on a machine says which side takes input and which gives output | Every machine, worst on the pump |
| 2 | **Slots are unlabelled.** A container screen shows boxes; nothing says which is feed and which is product | Crusher, separator, forge |
| 3 | **JEI describes physics, not usage.** I rewrote it once and it is *still* a lecture | Everywhere |

The pump is the acute case: it has an inlet face and an outlet face, that distinction is
the entire mechanic, and **the block says nothing about it.** An arrow was added last
slice, which tells you the direction it pushes but not that the face behind it is where
gas must come from.

---

## 1. The real system to copy — and it is not Mekanism

Mekanism's side config is a good *interface*. But there is a real-world convention that
is better, because it is readable **without opening anything**, and process plant depends
on exactly that:

### 1.1 Nozzles are physical

Real equipment does not have "configurable sides". It has **nozzles** — physical
openings, sized and flanged, at fixed places. You can tell a pump's suction from its
discharge by looking at it: suction is larger (to avoid cavitation), discharge is
smaller and higher pressure. **The geometry is the label.**

This is better than a config menu because it cannot be got wrong, cannot be hidden, and
teaches by being looked at.

### 1.2 Colour marking is a standard

Pipe and vessel marking is codified — BS 1710, ANSI/ASME A13.1, ISO 5145 for cylinders.
Service is identified by colour at every point a line can be traced:

| Service | Marking | Used here for |
|---|---|---|
| Oxygen | white | O₂ lines |
| Nitrogen | black | N₂ |
| Carbon dioxide | grey | scrubber outlet, waste |
| Flammable | yellow | methane |
| Toxic | orange | CO, SO₂ |
| Water/steam | green | the water loop, later |

**Consequence:** a player can trace a line across a habitat by colour, exactly as an
operator does. This is not decoration — it is the thing that makes a multi-line habitat
comprehensible instead of spaghetti.

### 1.3 Equipment tags

Real plant labels every item: `P-101` pump, `V-201` vessel, `FCV-301` flow control
valve. Cheap to render, and it makes a diagram, a JEI page and a block refer to the same
thing by the same name.

---

## 2. Decomposition

```
M1  Nozzle geometry        every machine face is physically inlet / outlet / blank
M2  Service colour         lines and ports carry the gas they hold, by standard colour
M3  Slot roles             container screens label feed vs product, in the vanilla grammar
M4  The pump, specifically the acute case, done first as the proving ground
M5  JEI as usage           rewritten around "what do I build", physics demoted to a footnote
M6  Animation decision     GeckoLib or vanilla BER rotation — §4
M7  Why it stopped         a stalled machine names its stall and its remedy
```

**M4 first.** The pump is the thing that is actually broken for the player right now, and
it exercises M1, M2, M3 and M5 on one block. If the approach does not make the pump
obvious, it will not make anything else obvious either, and better to find that out on
one block.

---

## M4 · The pump, as the proving ground

| | |
|---|---|
| **Does what** | Positive displacement; draws from its inlet face, pushes to its outlet face, stalls at rated pressure |
| **Player does** | Places it so the inlet faces the pipe from the room and the outlet faces the pipe to the tank |
| **Player sees** | **Suction nozzle**: a large recessed bore, visibly a mouth. **Discharge nozzle**: a small raised flanged stub with the arrow. The two faces do not resemble each other at all |
| **Learns it how** | Geometry. A big hole takes gas in and a small stub sends it out, and that is true of every pump anyone has seen |
| **Fails how** | Backwards → the big mouth faces the tank, visibly wrong. Nothing plumbed → lamp dark, indicator "no route". Two volumes on a side → "two outlets" |
| **Proven how** | Model test (facing × running distinct — already passing). New gametest: a *backwards* pump moves nothing, asserted rather than assumed |

**The key change:** stop relying on an arrow, which is a symbol you must learn. Use two
visibly different nozzles, which is a shape you already understand.

---

## M1 · Nozzle geometry, generalised

Every machine that takes or gives something gets faces that are one of three shapes:

| Role | Shape | Reads as |
|---|---|---|
| Inlet | large recessed bore, dark interior | a mouth, something goes in |
| Outlet | small raised stub with a flange | a spout, something comes out |
| Blank | plain plate | nothing happens here |

Applied to: pump (done in M4), crusher, separator, cold forge, scrubber, tank, port.

**Fails how:** a machine placed so its inlet faces a wall is visibly a mouth against
stone.

---

## M3 · Slot roles in container screens

The existing screens show unlabelled boxes. Fix, in the vanilla grammar rather than
inventing one:

- **Feed slots** get a recessed dark socket and a faint down-arrow watermark.
- **Product slots** get a raised bright socket and a faint up-arrow.
- Hovering names the role: "Feed — crushed ore", "Product — concentrate".
- Slots that reject an item **say why** on hover instead of silently refusing.

That last point matters: right now a wrong item just does not go in, and silent refusal
is indistinguishable from a bug.

---

## M5 · JEI, rewritten as usage

Current text is still a physics lecture with steps bolted on. The structure becomes:

```
GAS PUMP
Moves gas from its suction face to its discharge face.

TO USE
  1. Pipe from a port on the room  →  the pump's BIG face
  2. Pipe from the pump's SMALL face  →  a tank
  3. That is all. It runs by itself.

WHEN IT WON'T RUN
  Lamp dark, "no route"      nothing plumbed to one of the faces
  Lamp dark, "two outlets"   more than one tank or room on a face
  Lamp amber, "stalled"      the tank is full. This is success

WHY (background)
  Positive displacement: fixed swept volume per second...
```

Physics last, marked as background. **Rule for all JEI text from now on:** if a player
cannot build the thing from the entry without reading the physics, the entry is wrong.

---

## 3. GeckoLib — the honest answer

**We do not have it.** It has a 1.26 build; it was never added to `build.gradle`. So this
is a decision, not an oversight.

**Where it genuinely wins:** keyframed, multi-bone animation. A crusher with jaws that
close, a separator drum that tumbles, a forge press with a stroke.

**Where it does not:** rotating one bone by an angle. A handwheel turning to match a
valve setting, or an impeller spinning while a pump runs, is `poseStack.mulPose()` in an
ordinary block entity renderer — which this mod already has for the field indicators.
GeckoLib would add a hard dependency to do something twelve lines of vanilla code does.

**My recommendation:**

| Now | A vanilla BER that rotates the handwheel smoothly to the setting, and spins the pump impeller while running. No new dependency, and it replaces the five static textures you are objecting to |
| Later | Add GeckoLib when we reach the crusher and separator, where jaws and drums are genuinely keyframed animation |

You are right that five static textures for a turning wheel is crude. The fix is smooth
rotation; the question is only whether it needs a dependency, and for one bone it does
not. **If you would rather add GeckoLib now for consistency, say so** — it is a
reasonable call and I will plan the migration instead.

---

## 4. Order

1. ~~**M4** — the pump, with nozzle geometry and its JEI entry rewritten.~~ **Done.**
   Suction is a large recessed mouth, discharge a small raised flanged spout with the
   arrow. The gametest now asserts a reversed pump draws from the tank rather than
   filling it, so the geometry cannot become a lie.
2. ~~**M6** — BER rotation for valve handwheel and pump impeller.~~ **Built and
   headless-verified; awaiting `runClient`.** Vanilla BER, no GeckoLib, as decided. Angle
   maths unit-tested and mutation-checked; geometry drawn from the ConduitRenderer pose
   recipe. See [animation.md](animation.md).
3. **M1** — nozzles rolled out to the other machines. **Port and tank done** (2026-07):
   the port's bore is now real recessed geometry behind a rim — hand-authored model, the
   painted-hole failure §0 records finally paid off — and the tank is a modelled pressure
   vessel (octagonal shell, foot ring, top boss) instead of a cube. **Crusher / separator /
   forge / scrubber deliberately deferred:** none of them has sided item or gas automation
   yet, so an inlet mouth or outlet spout on their faces would be geometry that takes and
   gives nothing — decoration, which rule 8 forbids. Their nozzles land together with
   sided IO when that ships.
4. ~~**M3** — slot roles.~~ **Done** (2026-07). Feed slots are the dark socket with a
   down-arrow watermark, product slots are a brighter well with an up-arrow — which is
   which reads before any item is in either (`MachineFrame.feedSlot`/`productSlot`). A
   feed slot now **refuses** what its machine cannot use (`ProcessingMenu.FeedSlot`), and
   the screen says *why* on hover: "Feed — crushed ore", or "Won't take this — feed is …"
   when carrying a rejected item. That last part closes M3's named failure: a wrong item
   used to sit in the slot while the machine did nothing, a silent refusal
   indistinguishable from a bug. Gametest `scenario_feed_slot_refuses_wrong_items`,
   mutation-checked; the hover text is client-only, so `runClient`.
5. ~~**M7** — why it stopped.~~ **Done** (2026-07). See below.
6. **M2** — service colour on lines.
7. **M5** — every remaining JEI entry rewritten to the same shape.

## M7 · Why it stopped

> *"если вынуть предмет прогрес сохраняется но останавливается"*

Filed as a possible bug; it is not one. Keeping the batch is deliberate — half-crushed rock
does not un-crush itself, and a machine you have to babysit is a chore. **The defect was
that the kindness was invisible.** A bar frozen at 40 % with nothing to explain it is
indistinguishable from a machine that has broken, which is rule 9 exactly: state the player
can act on must be exposed, or it may as well not exist.

| | |
|---|---|
| **Does what** | Names which of four stalls this is, and what to do about it |
| **Player does** | Opens the machine, sees the bar not moving, and needs to know whether to fetch ore, empty the output, turn the handle, or bin a ruined piece |
| **Player sees** | The bar turns **amber** while holding; under it the stall's name, and under that its remedy — the same grammar `Ailment` uses |
| **Learns it how** | The remedy is an instruction, not a diagnosis: "Put something in the feed slot", not "starved" |
| **Fails how** | Each stall names a *different* action, so following the wrong one is impossible rather than merely unlikely |
| **Proven how** | `scenario_machine_says_why_it_stopped` drives it through the menu's synced data — the exact channel the screen draws from (rule 13) — and checks the batch is *held*, that each stall is named distinctly, and that clearing the output starts it again |

**The state that would not have existed without writing the table first:** a cold forge
holding a **cracked billet** is fed and has a free press, so the generic rule calls it "no
feed" and sends the player for more metal — for a piece that will never be anything else.
`WorkState.SPOILED` names it. That row came out of enumerating variants, not out of the code.

**Ordering matters and is asserted:** an empty machine whose product slot is also full says
*"No feed"*, never *"Product full"*. With nothing in the feed there is no batch to be
blocked, and blaming the output sends the player to tidy something that is not the problem.

**Mutations run:** swap the ordering → the empty-machine test red; delete the state from the
menu's data channel → the scenario red on its first assertion; make a lost feed reset the
batch → the scenario red on "threw away 40 work".

## 5. Questions

1. **GeckoLib now, or vanilla BER rotation now and GeckoLib at the crusher?**
2. **Nozzle geometry instead of a config menu** — agreed, or do you specifically want
   Mekanism-style *configurable* sides where the player assigns roles?
3. Start with **M4 (the pump)** as proposed?
