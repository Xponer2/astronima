# System Design — Pipes and the Gas Network

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **design, written before code.** Implements PLAN.md v0.3 (part 1).
Consumes [`sim/GasFlow`](../src/main/java/play/xponer/astronima/sim/GasFlow.java) and
[`sim/GasTransfer`](../src/main/java/play/xponer/astronima/sim/GasTransfer.java), which
already model passive equalisation and positive-displacement pumping.

## 0. The problem

Gas can currently move between a room and a tank only when they are the same block
space. There is no way to run oxygen from where it is made to where it is breathed,
which means a habitat is a single room by necessity rather than by choice.

Pipes are the thing that turns "a sealed box" into "a system you designed".

---

## 1. The physics worth modelling

Flow through a pipe is not a flat rate. For viscous laminar flow the **Hagen–Poiseuille
equation** gives volumetric flow rate:

```
Q = π · r⁴ · Δp / (8 · μ · L)
```

for radius `r`, pressure difference `Δp`, dynamic viscosity `μ` and length `L`.

The term that matters is **r⁴**. Doubling a pipe's radius gives *sixteen times* the
flow; halving it gives a sixteenth. That single exponent is the whole reason pipe sizing
is an engineering decision rather than a cosmetic one, and it is far more dramatic than
players expect — which makes it worth surfacing rather than smoothing away.

Length is only linear, so a long run of wide pipe still beats a short run of narrow
pipe. That is the trade the network is built around.

### 1.1 Conductance, not resistance

Rearranged as `Q = C · Δp`, each segment has a **conductance**:

```
C = π · r⁴ / (8 · μ · L)
```

This composes exactly like electrical conductance, which is what makes a network
tractable:

- **In series** (a run of pipe), resistances add: `1/C = Σ 1/Cᵢ`
- **In parallel** (two routes between the same points), conductances add: `C = Σ Cᵢ`

So a pipe run between two rooms collapses to one number, and that number goes straight
into `GasFlow.equalize`, which is already unconditionally stable and mass-conserving.
The network does not need its own flow solver — it needs to compute the right
conductance and hand it to the model that already works.

### 1.2 Why laminar is the honest choice here

Real habitat plumbing at these pressures and diameters sits near the laminar/turbulent
boundary, and turbulent flow follows a different law (roughly `Q ∝ Δp^0.5`). Using
Poiseuille throughout is a simplification, named in §6 — but it is the *right* one,
because the r⁴ dependence is the part a player can act on and turbulence would only blur
it.

---

## 2. The network

A **node** is anything that holds gas: a room, a tank, the vacuum outside. An **edge** is
a run of pipe between two nodes.

Resolution is a flood fill over connected pipe blocks, exactly like room detection
already does for air, and for the same reason: the player builds the topology and the
game reads it, rather than the player configuring it in a menu.

Each tick, every edge equalises its two nodes at the run's conductance. Pumps sit on an
edge and move gas *against* a pressure difference using `GasTransfer.pump`, up to their
stall pressure.

**Order independence matters.** Two pipes into one tank must not give different results
depending on which is processed first. Every edge is evaluated against the node states
as they were at the start of the tick, and the results are applied together — otherwise
the network's behaviour depends on block placement order, which is invisible and
maddening.

### 2.1 Rationing, and the trap in it

Evaluating from a snapshot creates a problem it is easy to solve wrongly. Several wide
pipes leaving one small volume each independently decide to take most of what is there,
so together they ask for more than exists.

The obvious fix — clamp each withdrawal so no node goes negative — is **wrong**, and
quietly so. It prevents the negative and destroys the excess: mass vanishes with no
error, visible only as a habitat that slowly empties for no reason anyone can find.

The correct fix is to **scale the competing withdrawals proportionally**. Everyone
drawing on a node gets the same fraction of what they asked for. That conserves mass,
keeps every node non-negative, and is independent of placement order — all three
properties at once, where the clamp bought the second by sacrificing the first.

This is worth stating because the clamp version passed a conservation test: the test
used a short timestep, which never drew enough to trigger it. The guard only found the
bug once it was made to fire.

---

## 2.5 Three parts, three different verbs

Rule 8 forbids one mechanic reskinned with different constants. These are three
genuinely different things, and each is the only part that does its job:

| Part | Verb | Physics | What it cannot do |
|---|---|---|---|
| **Pipe** | *conducts* | Poiseuille conductance; gas moves down its own pressure gradient | Cannot lift pressure. A pipe never moves gas from low to high |
| **Port** | *opens* | A boundary between a run and a room; the room becomes a network node | Cannot move anything itself. Without a port a pipe connects nothing to nothing |
| **Pump** | *lifts* | `GasTransfer.pump`: sweeps a fixed volume per second, stalls at its rated outlet pressure | Cannot exceed its stall pressure, however long it runs |

The distinction that matters is **pipe versus pump**. A pipe equalises — it will happily
drain your habitat into a tank until both are at the same pressure, and no further. A
pump does work: it moves gas *against* a gradient, which is the only way to fill a tank
above room pressure or to pull a room down toward vacuum.

That means the two failure modes are different and legible. A pipe that has stopped
moving gas has reached equilibrium; a pump that has stopped has stalled. Those have
completely opposite fixes — one needs a pump, the other needs a bigger pump — which is
exactly why they must not be the same block with a different number.

### 2.55 The pump, the tank and the valve

Four parts now, still four different verbs:

| Part | Verb | Physics |
|---|---|---|
| Pipe | *conducts* | Poiseuille; down-gradient only |
| Port | *opens* | Boundary between run and room |
| **Pump** | *lifts* | Positive displacement: sweeps a fixed volume per second, stalls at its rated outlet pressure |
| **Tank** | *stores* | A pressure vessel with a working pressure and a burst pressure |
| **Valve** | *restricts* | A variable bore — the same r⁴ law, under your control |

**The pump** sweeps a fixed *volume* per second at inlet conditions, so the moles it
moves fall as the inlet empties (`n = PV/RT`). It cannot compress without limit: past
its rated outlet pressure the swept volume no longer clears and it stalls. That is why
a small pump cannot fill a tank to arbitrary pressure, and why the fix for a stalled
pump is a better pump rather than more time. `sim/GasTransfer.pump` already models
exactly this.

A pump is **inline**: it splits a run into an inlet side and an outlet side and moves
gas from one to the other. It needs exactly one port on each side — a pump has one
inlet and one outlet, and a run teed into three rooms with a pump in the middle has no
defined direction. Rather than guess, an ambiguous pump reports itself as ambiguous.

**"One volume on each side" is not quite the whole test**, and this was answered twice
with two different answers. A room ported to itself — two ports into the same room, a
pump between them — puts exactly one volume on each face by count alone, which is not a
route: there is nowhere to push into that is not also where the gas came from.
`GasPumpBlockEntity`'s real routing decision (and `sim/pipe/PumpRouting.isUsable`, the
predicate it now goes through) checks the two volumes are not the same one; the Jade
tooltip (`compat/jade/MachineStateProvider.appendPump`) reads only the two face counts
sent by `MachineDataProvider` and, not having that check available to it, calls "1 in, 1
out" fully routed regardless — reporting a self-ported pump as merely *stalled* (implying
it would run once the outlet had room) when it structurally never can. `PumpRouting` is
now the one place the real answer lives; the Jade side has not been moved onto it yet,
so the tooltip's wrong reading is still live (PLAN.md, "duplicated pump-connectivity
predicates").

**The tank** is a fixed volume that is *not* a room: it holds gas without holding air
you can breathe. Its working pressure is what it is rated for and its burst pressure is
where it fails. Per rule 7, overpressure has to be instrumentable before it can hurt
you — the tank shows its own pressure against both limits, and a pump stalls at the
tank's working pressure rather than driving it to burst, so the safe path is the
default and bursting takes deliberate effort.

**The valve** is the one that makes a network controllable. A partly closed valve is a
narrower bore, and narrowing a bore is the r⁴ law again — which is why a valve at half
open is not half flow but a sixteenth. That is the counterintuitive thing worth
teaching, and it falls straight out of the physics already in `Conduit`.

### 2.6 Why the port is a block and not an inference

A pipe end could simply vent into whatever air it touches. That would be less to build
and it would be wrong: leaks would become invisible, and the network's shape would stop
being something the player can see. If gas crosses between a pipe and a room, there is a
block there saying so — and it can be broken to stop it.

### 2.7 Tick leadership: a per-tick cache, not yet a persistent one

`GasPortBlockEntity` elects one port per run to drive the shared network update each
interval (§2's ordering rule needs a single owner). Electing that owner meant every port
on the run resolving the whole run, on the same interval, purely to compare positions —
so a run's real cost was **(ports on it) × (its own length)**, despite `PipeNetworks`'
own doc claiming cost scaled with openings alone. A habitat with several ports feeding one
long trunk paid for that trunk's full flood fill once per port, every twenty ticks, for no
reason beyond finding out who goes first.

**The fix actually shipped** is `PipeNetworks.resolveForLeaderElection`, backed by
`sim/pipe/TickMemo` (an MC-free, generic per-tick memoisation utility — kept MC-free so it
can be unit-tested without booting the game, per rule 1). The first port to ask in a given
server tick does the one real walk; every other port the walk actually found on that same
run — including the branch where the run turns out too small to be a network at all — is
answered from the cache instead of walking again. Measured directly: `TickMemoTest`
proves a run with 6 ports over 10 intervals costs 10 walks, not 60. This makes the
class's original claim — cost scales with openings — actually true, because it no longer
matters how many ports share a run, only how many intervals pass.

**What this is not.** It is not the persistent, topology-object cache that would let the
walk run only when the topology actually changes rather than every twenty ticks
regardless. That design, sketched here rather than built (scope: the fix above stayed
inside `pipe/` and `sim/pipe/`; the invalidation hooks below live in block classes several
concurrent changes were touching this same session, so building them now risked a
collision rather than a review):

- **State held.** One object per resolved network: its node set (rooms and tanks), its
  edges and their conductance, and the set of ports/pipes/valves that make it up — in
  effect, a longer-lived `Resolved`.
- **What would invalidate it.** A pipe, port, valve, pump or tank placed or broken
  anywhere in the network's own block set or immediately adjacent to it (a topology
  change); a valve's setting crossing to or from zero (severs or rejoins the run, which
  changes which nodes are even reachable — a mid-range setting change does not, since it
  only changes conductance, not reachability); a pump claimed or released by an airlock
  controller does *not* invalidate it, since that changes whether the pump runs, not what
  it is plumbed to.
- **How leadership would be decided.** The same rule as today — lowest packed position
  among the object's own port list — read off the cached object's port list directly,
  with no walk at all on a tick where nothing invalidated it.

This is Mekanism's and AE2's answer to the same problem (a cached network object,
invalidated by real topology events, rather than a library or a fixed recompute
schedule), named here so the next pass at this has a starting point rather than a blank
page.

---

## 3. What is shown

Per the visual-UI rule, and per the plan's "pipe wrench overlay":

- **Flow direction and rate as arrows along the pipe**, because direction is the thing
  you are debugging when plumbing is wrong.
- **Contents by colour**, using the same gas palette the analyzer already uses, so a
  glance distinguishes an oxygen line from a waste line.
- **A stalled pump reads as stalled**, not as a pump doing nothing — the two look
  identical without a cue and they have completely different fixes.

---

## 4. Definition of done

1. Conductance follows Poiseuille, with the r⁴ dependence asserted directly.
2. Series and parallel composition are correct, tested against hand-computed values.
3. Network resolution is a flood fill; the player builds topology, never configures it.
4. Evaluation is order-independent, asserted by shuffling edge order and comparing.
5. Mass is conserved across the whole network, asserted as an invariant — including
   when several pipes overdraw one node in a single tick, which is where a naive clamp
   silently loses gas.
6. Pumps stall at their rated outlet pressure rather than compressing without limit.
7. No softlock: a broken or blocked network can always be dismantled, and a full tank
   never prevents the room it serves from being breathable.
8. All rules in `sim/pipe/`, MC-free and unit-tested.
9. `/astronima pipe` reports the network a pipe belongs to: its nodes, its total
   conductance and what is actually flowing (debug-command rule).
10. Pipe, port and pump are craftable and proven reachable by `CraftingTree`, and carry
   JEI usage notes, because JEI is the wiki.
11. A gametest builds two rooms, joins them with real placed pipe, and proves gas
   actually crosses — not that the maths works, which unit tests already say, but that
   the blocks are wired to it.

### 4.05 Not yet visual

The pump and valve carry their state on the block (`RUNNING`, `SETTING`) but render one
model for every state, so a stalled pump and a shut valve look like a running pump and
an open valve. The state is readable through `/astronima pipe`, which is a developer
tool rather than the instrument rule 4 asks for. The wrench overlay in §3 and per-state
models are the same piece of work and neither is done.

### 4.1 Outstanding

The plumbing set — pipe, port, pump, tank, valve — is complete. **The reclaiming airlock and the
cargo crate have since been built** (see PLAN.md's own v0.3 entry). Still open from the wider v0.3
scope:

- **The geophone survey** — wants the M.D.A. tablet to draw its cross-section on
  (§0.5.2 of PLAN.md), which does not exist yet as a real held item; genuinely blocked, not merely
  undone.
- **Filters and the membrane separator — investigated at v0.55/v0.33 and found to have no live
  gameplay need, not merely "not gotten to" yet.** The original reasoning ("it belongs with the
  ISRU tier") assumed ISRU would create a demand for concentrating or transporting a gas species
  that nothing else served. It didn't: every gas-consuming ISRU machine built since
  (`SabatierReactorBlockEntity`, `BoschReactorBlockEntity`, `CarbonylRefinerBlockEntity`) reads and
  writes its reagent gas directly against the room's own `Atmosphere`/`RoomState`, exactly the way
  the scrubber already does for CO2 — none of them needed a bottled or piped intermediate. A
  membrane separator would also need genuinely new pipe-network topology to build at all: this
  project's own gas-flow solver (`sim/pipe/GasNetwork`) resolves one network as a single flood-
  filled graph with no concept of routing by content, so "split a mixed stream by species" is not
  an extension of an existing part's mechanism the way the ammonia heat pipe was — it would be new
  branching architecture with no consumer waiting for it. Left named here rather than deleted, so a
  future real need (a machine that specifically wants a *portable, concentrated* gas rather than
  whatever is in the room it's built in) has something to point back to instead of re-investigating
  the same dead end.

## 5. Deliberate simplifications, named

- **Laminar flow throughout** (§1.2). Turbulent runs would follow a different exponent.
- **Isothermal.** Real compression heats the gas and expansion cools it; the thermal
  tier (v0.4) is where that becomes a heat balance rather than an assumption.
- **No gas-specific viscosity.** μ differs between oxygen, CO₂ and methane by tens of
  percent, which is real but is swamped by the r⁴ term and would change no decision.
- **Pipes have no volume of their own.** A run holds nothing; it only connects. Giving
  pipes internal volume would add a transient the player cannot observe or act on.
