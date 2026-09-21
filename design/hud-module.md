# System Design — The HUD module

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them.

Status: **built and guarded.** `client/hud/HudLayout` is the bidding solver this document asked
for; PLAN.md rules 34 and 36 are its scars, and `HudLayoutTest` (eleven scenarios, seven
mutations) plus `GuiTextTest.everyOverlayEitherAsksForAPlaceOrHoldsTheOneItTakes` are its gates.

## 0. What is being asked for, and why the current thing is wrong

> *"Make a HUD module where panels are added with animations, and where it is checked where they
> can be placed — the best placement by cost, where it is best for them to stand. In future it will
> simplify the HUD enormously: not hardcoding their positions but modular — it sees free space and
> a cost for each element at particular points. So: you are looking at a wire, and at the same time
> start looking at a machine; the machine's panel has a higher cost for the goggles' spot than the
> goggles do, so the goggles panel moves aside nicely and the machine's Jade-style panel takes its
> place. And if there is no room at all — the ability to switch screens, like a second desktop."*

Every floating readout in this mod currently decides its own position with literals, and the two
that collide resolve it by **one of them refusing to draw**. That is why looking at a machine with
a wire on it loses the machine's data: the wire panel drew, said *I drew*, and the block panel
stood down.

Suppressing a readout is not a layout decision. It is the absence of one.

## 1. The idea: panels bid for places

Three things, and nothing else:

* **A place** — a named anchor that resolves to a rectangle once the screen size and the panel size
  are known. `UNDER_CROSSHAIR`, `ABOVE_HOTBAR`, `TOP_RIGHT`, and so on.
* **A cost** — how good that place is *for this panel*. Lower is better. A wire readout is happy
  near the crosshair and nearly as happy at the right edge; a hazard alarm is only ever acceptable
  where the eye already is.
* **A priority** — how much this panel matters when two of them want the same place.

The module takes the set of panels that want to be on screen and answers **where each one goes**.
Nothing hardcodes a position ever again; adding a readout means declaring its costs.

### 1.1 Cost and priority are different things and both are needed

Priority alone gives *the important one wins and the other vanishes* — today's behaviour with extra
steps. Cost alone gives *everyone takes their favourite spot* and they collide.

Together they give the behaviour actually asked for: the machine panel wants the crosshair badly
(low cost there, high cost elsewhere) and outranks the goggles, so it takes the spot — and the
goggles, whose second choice is nearly as cheap, **move there rather than disappear**. Both stay
readable. That is a layout, not a fight.

## 2. Placement, stated as a rule

For the panels that want to be shown, in priority order:

1. Take the cheapest place that is free.
2. If the cheapest place is held by something less important, and moving it costs less than the
   improvement, **move it** and take the place. The displaced panel repeats this rule.
3. If nothing is free, the panel goes to the **next page**.

Deterministic: the same set of panels on the same screen always produces the same layout, or a HUD
flickers between two equally good answers, which is the most distracting thing a screen can do.

### 2.1 Pages, not dropping

When a screen genuinely cannot hold everything, the answer is not to hide the least important
readout silently. It goes to page two, the player is told there is a page two, and a key flips
between them — a second desktop. **A readout that is missing without saying so is worse than one a
keypress away.**

## 3. Movement

A panel that changes place does not teleport, and a panel that appears does not blink into
existence. Both are the same short eased motion, and there is one rule that matters more than the
curve: **a panel that is already on screen and merely moving does not fade out and back in.** It
slides. Restarting it would make looking from one machine to the next flicker, which is the exact
complaint that started this.

## 4. Model (Minecraft-free, rule 1 and 25)

* `HudPlace` — the anchors, each resolving `(screenWidth, screenHeight, width, height)` to a point.
* `HudPanel` — `id`, size, `priority`, and `cost(place)`.
* `HudLayout.place(screen, panels)` → for each panel: a place, a rectangle and a page.
* `HudMotion` — where a panel is drawn *right now*, given where it was, where it is going and how
  long it has been going there.

The solver is arithmetic over rectangles and integers. It has no idea what a wire or a machine is,
which is the point: the next readout somebody adds declares its costs and is placed correctly
without touching this file.

## 5. Test plan (rule 12, before the code)

1. **One panel gets its favourite place.** The trivial case must not regress.
2. **Two panels that want the same place do not overlap.** Ever, on any screen size.
3. **The important one wins the contested place, and the other one moves rather than vanishing.**
   The scenario from the report, exactly: goggles at the crosshair, machine panel arrives, machine
   takes it, goggles are still on screen somewhere.
4. **The displaced panel goes somewhere it is cheap, not just somewhere.** A panel exiled to its
   worst corner is a panel nobody reads.
5. **Nothing is ever placed off screen**, at any screen size, including absurd ones.
6. **Overflow goes to page two rather than being dropped**, and the player can be told so.
7. **The layout is deterministic** — the same input twice gives the same answer, so nothing
   flickers.
8. **A moving panel slides and does not restart**, and one that is arriving fades.

Each gets a mutation that must fail it.

## 6. What this replaces

`HudStack` — a first attempt from the same day that stacked panels under the crosshair and dropped
the ones that did not fit. It solved the collision and nothing else: no costs, no priorities, no
places other than a column, and a dropped panel was still a lost readout. It is superseded rather
than extended, because a column is a special case of a placement and not a foundation for one.
