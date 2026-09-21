# Plan — v0.55c The Selective-Laser-Sintering Printer

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–21 — rather than recalling them.

Status: **built and gametested.** S1 (the sim core, `LaserSintering`) shipped first, with
`/astronima sinter` as its honest first consumer, exactly as planned below. S2–S4 (the
`SlsPrinterBlock`/`SlsPrinterBlockEntity`, `sintered_frame`, and their own registration/JEI/codex
sweep) landed in the same increment as the block's own two-axis screen — the first literal *plane*
control in the mod, a heatmap of `LaserSintering.regime` the player drags a marker across, sent to
the server as one packet (`SlsControlPayload`) rather than the single-float
`MachineSettingPayload` every wrench-free dial before it used, because this is the first control
here with two independent axes rather than one. `scenario_sls_printer_follows_the_plane` is the
gametest: a fresh printer's own default already prints a sound part for free, and dragging the
marker into the keyhole corner — same crank, same everything else — prints a genuinely weaker one,
which is `design/sls.md` §5's own "row that matters most." `sintered_frame` carries its own
soundness on the item (mirroring `METAL_QUALITY`'s "the item remembers how it was made" shape) and
is declared `TERMINAL` rather than `USE_PENDING`: "the crafting backbone of tiers 3+" names no
concrete phase to point at yet, and inventing one would be the lie that state exists to avoid.

---

## 1. What PLAN named

> *"**SLS printer** turns metal powders into complex machine casings (the crafting backbone of
> tiers 3+)."*

Selective laser sintering / melting (SLS/SLM, LPBF): a laser scans a bed of metal powder and
fuses it, track by track and layer by layer, into a solid part. It is how you make a *shape* out
of a *powder* without a mould — which is exactly what a castaway with iron powder off the
fluidized bed and no foundry needs. The feed already exists: `iron_powder`, reduced from ilmenite
one bench over.

## 2. The one thing that must feel different from every machine before it (rule 8)

Every processing machine so far controls **one scalar** and the player hits a **point or a window
on a line**:

| Machine | The dial | The shape of the answer |
|---|---|---|
| Solar retort | mirror focus → temperature | a window on a line (too cold / done / fused) |
| Carbonyl refiner | setpoint temperature | a line whose *middle* is the trap |
| Fluidized bed | drum speed | a band on a line (blow out / boil / pack) |
| **SLS printer** | **laser power × scan speed** | **a pocket in a *plane*** |

If the SLS printer were "set the laser energy, hit the window", it would be the retort reskinned
with keyholing where the retort has fusing — the exact thing rule 8 forbids. So it is not one dial.
It is **two**, and the real reason is real: what fuses a powder bed is the **volumetric energy
density**

```
VED = P / (v · h · t)        [J/mm³],  P laser power, v scan speed, h hatch, t layer
```

and the same VED reached two ways does **not** give the same part. High power run fast and low
power run slow can deliver identical energy per mm³ and yet one keyholes while the other balls.
So the good region is a **pocket in the (power, speed) plane**, not a point on a line — the first
two-axis control in the mod, and the honest one, because AM process development *is* mapping that
plane.

**The two failures are on different axes, and a third is on the speed axis alone:**

- **Too little energy** (low power *or* high speed) → the powder never fully melts:
  **lack-of-fusion** porosity. The part is there but weak, shot through with unmelted voids.
- **Too much energy** (high power *or* low speed) → the melt pool vaporises and collapses:
  **keyhole** porosity, trapped gas, a defective part. Also wastes power and warps from heat.
- **Too fast, at any energy** → the molten track breaks into beads before it can fuse to its
  neighbours (Plateau–Rayleigh): **balling**. A part can sit at a perfect VED and still be ruined
  by scanning it too fast, which is why VED alone cannot be the whole model.

The good pocket is where the energy is in the window **and** the speed is below the balling limit.

## 3. Why it is a v0.55 machine

It needs a lot of electricity (a laser and a heated bed) — the power tier, same gate as the
carbonyl refiner and the fluidized bed. Its waste heat is already the v0.5 law: every watt drawn
is a watt into the room. And its feed is v0.55's own product, iron powder, so it lands exactly
where the powder does.

## 4. Decomposition

```
S1  The sintering physics   MC-free: (power, speed) → energy density, relative density, regime, soundness  (LaserSintering)
S2  The printer             the block: powder in, a printed part out; the two dials; the regime indicator
S3  The part                a sintered frame item that higher-tier machine recipes need
S4  Verification
```

**This document covers S1 (the sim core). The block, the item and the recipes are the next
increment** — the same sequencing the fluidized bed used, and for the same rule-13 reason: a
`sim/` model with no consumer fails the build, so the sim lands with the honest first consumer,
the `/astronima sinter` debug command, and the block follows. No new item ships this increment, so
nothing becomes a dead end (`NoDeadEndsTest`).

### S1 · The sintering physics — `LaserSintering`

| | |
|---|---|
| **Does what** | Given the laser power and the scan speed (hatch and layer fixed), says the volumetric energy density, the relative density of the part it would build, which regime that is (lack-of-fusion / sound / keyholing / balling), and an overall soundness 0..1 |
| **Real science** | `VED = P/(v·h·t)`; relative density a hump in VED (lack-of-fusion below a threshold, near-full in a window, keyhole porosity above); balling a separate breakdown above a scan-speed limit, independent of VED |
| **Player does what** | trims *two* dials — power and speed — to land in the pocket where the energy is in the window and the speed is under the balling limit |
| **Player sees what** | the regime on the block (rule 9): LACK OF FUSION / SOUND / KEYHOLING / BALLING, and the relative density |
| **Fails how** | outside the pocket the printed part is porous or defective — present but weak, so it fails when used, not a stall you can wait out |
| **Proven how** | the regimes appear at the powers and speeds the VED window predicts; the same VED reached two ways gives *different* regimes when one side balls; a sound pocket exists and is neither the whole plane nor empty |

## 5. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | VED below window / in window / above window; speed below / above the balling limit; the four regimes; the corners (low P low v, low P high v, high P low v, high P high v) |
| **Player behaviours** | turns the power up until it prints (and overshoots into keyholing); speeds up to print faster (and balls it); finds a matched pair; reaches the same VED two different ways and gets two different parts |
| **World events** | n/a for the sim core — those land with the block (power cut, feed out) |
| **Expected** | a matched pair prints a near-full-density sound part; too little energy prints a porous one; too much keyholes; too fast balls whatever the energy |

**The row that matters most:** *the same energy density, reached fast versus slow, gives a
different part.* Without it the two dials collapse to one and the machine is the retort with a
laser — the whole rule-8 point of it gone.

**Mutations planned (S1):**

| Mutation | Should go red |
|---|---|
| Make relative density depend only on VED (drop the balling term) | `theSameEnergyReachedTooFastBallsInsteadOfPrinting` |
| Remove the keyhole rollover (density only ever rises with VED) | `tooMuchEnergyKeyholesRatherThanImproving` |
| Widen the window to the whole plane | the regime tests, which pin real (power, speed) corners |

**Client debt (runClient, not mine) → PLAYTEST when the block lands:** the printer block model, the
two dials on the screen, the regime lamp, and the part texture.
