# System Design — Tool Wear and the Tool Ladder

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **design, written before code.** Implements PLAN.md v0.34.
Depends on [tools.md](tools.md) for the forging physics this consumes.

## 0. The problem

> *"I don't think that when I crashed into an asteroid accidentally I have an iron
> pickaxe with me."*

Correct, and the spawn kit still contains `minecraft:iron_pickaxe`. That one line
undoes the whole opening: every interesting thing the mod asks you to do — find native
metal with a magnet, crush it, cold-forge it — is optional busywork if you already have
a better tool than the one you would make.

The second problem is the shape of vanilla durability. A tool at 1 durability is exactly
as good as a new one, and then it evaporates. That is backwards on both counts, and it
is a softlock risk: lose your last pickaxe in a sealed room and there may be no way back
to metal.

---

## 1. The physics of a tool going blunt

Tools do not fail by running out of a hidden number. Two real mechanisms:

**Abrasive wear** is described by Archard's equation:

```
V = K · W · L / H
```

wear volume `V` from normal load `W` over sliding distance `L`, against the hardness `H`
of the softer material, with `K` a dimensionless wear coefficient. The part worth
keeping is **wear rate is inversely proportional to hardness**. A harder tool lasts
longer, in direct proportion.

This matters because hardness is already a real number in this mod. `sim/metal/ColdWorking`
produces a piece with a hardness that depends on how well it was worked. So the forging
minigame stops being a one-off quality roll and becomes the thing that governs the
tool's entire working life. Work it well and it stays sharp through three times the rock.

**Chipping** is the other mechanism, and it is what happens to metal worked past its
ductility limit. `ColdWorking` already models cracking. A cracked piece makes a tool that
holds an edge beautifully and then loses a piece of it — sudden, partial, and not fatal.

Two mechanisms, two behaviours, both already anchored in the existing metal model.

---

## 2. Blunt, not broken

**A worn tool never disappears.** It goes blunt: the edge radius grows, so the same cut
needs more force, so the same rock takes longer. A blunt pick still moves rock — slowly,
badly, but it moves it.

| Edge | Speed | What it feels like |
|---|---|---|
| Sharp | 100 % | as forged |
| Dulled | ~65 % | noticeably slower, still fine |
| Blunt | ~35 % | painful, obviously time to do something |
| Spent | ~15 % | it still works, and that is the point |

The floor is deliberately not zero. **The softlock invariant is that no sequence of
events can leave the player unable to obtain metal**, and a tool that always keeps some
of its bite guarantees it structurally rather than by hoping the player kept a spare.

### 2.1 Resharpening, and why it is finite

Grinding an edge back is a real operation and it restores the tool completely. It also
**removes material**, which is equally real: a chisel resharpened enough times becomes a
stub. So each tool head carries a number of resharpenings it has left, and when those are
gone the tool is permanently blunt — still usable at the floor speed, still not gone.

That gives a tool three lives rather than one, and gives "look after your kit" a meaning
beyond carrying spares.

---

## 3. The ladder

| Tier | Tool | From | Character |
|---|---|---|---|
| 0 | **Pry bar** | the wreck | Salvage. Opens panels, breaks weak rock slowly. Never wears out — it is a lever, not an edge |
| 0 | Hammer stone | asteroid rock | Crude, wears fast, needs no metal |
| 1 | Improvised pick | cast grains, unforged | Brittle, few uses, exists within minutes |
| 2 | Meteoric pickaxe | forged billet | Proper. Its life is set by how well it was forged |
| 3 | Powered drill | v0.5 | Trades charge for speed |

### 3.1 The improvised tool is a green compact

"Cast" is the wrong word — there is no heat, so nothing melts. What you can actually do
with loose metal grains and a hammer is **press them**, and that is a real process:
powder compaction produces a *green compact*, a body held together by cold welding at
the grain contacts and by mechanical interlocking, with no sintering to follow.

Green compacts are famously weak. Green strength is a small fraction of the fully
processed material, because the grains are touching rather than continuous. That is
exactly the character the ladder wants at this rung: a tool you can have within minutes
of getting your first grains, which is visibly worse than one made properly.

So the improvised head is not a badly-forged head — it is a *differently made* one:

| | Improvised (green compact) | Forged (work hardened) |
|---|---|---|
| Process | grains pressed once | billet worked to an optimum |
| Hardness | ~0.2, fixed | 0.35–1.0, earned |
| Grinds | 1 | 3 |
| Why | grains merely touching | continuous work-hardened metal |

Its hardness is **fixed and low** rather than rolled, because nothing about pressing
grains admits of skill. The way to get a better tool is not to press more carefully; it
is to go and forge one. That is what makes this rung a rung rather than a destination.

The pry bar is the honest answer to what a crash survivor actually has: something wedged
out of the wreckage. It is deliberately **not** a mining tool. It gets you into panels
and through the weakest rock, slowly enough that you want something better immediately.

**Vanilla tool recipes are removed**, and the spawn kit's iron pickaxe with it. The
`CraftingTree` reachability test is extended to prove the ladder is climbable from bare
hands and a rock — if removing vanilla tools makes anything unreachable, the test says so
rather than a player discovering it four hours in.

---

## 4. What is shown

Per the visual-UI rule, wear is not a number in a tooltip:

- **The durability bar is repurposed as edge condition** and coloured by band, so a
  glance says sharp/dulled/blunt without reading.
- **Resharpenings left** appear as pips on the tooltip, because that is a countable
  resource and pips count.
- No chat messages. A tool going blunt is something you feel in how long the rock takes.

---

## 5. Definition of done

1. Wear rate is inversely proportional to hardness, so forging quality governs tool life.
2. Cracked pieces chip: sudden partial edge loss, not death.
3. No tool ever disappears; the worst state is a floor speed that still works.
4. Resharpening restores the edge and is finite.
5. The spawn kit contains no vanilla tools; the pry bar replaces the iron pickaxe.
6. Vanilla tool recipes removed, and `CraftingTree` proves the ladder is still climbable
   from bare hands. The iron pickaxe went first, being strictly better than the meteoric
   one for the price of a smelted ingot; the shovel and axe followed once meteoric
   equivalents existed, so nothing was taken away, only redirected.
7. `/astronima tool` reads and sets edge and resharpenings (debug-command rule).
8. All rules in `sim/tool/`, MC-free and unit-tested, including the softlock invariant
   as an explicit test rather than an argument.

### 5.1 What is not done yet

Nothing outstanding; see §3.1 for the green-compact rung and §5 item 6 for the vanilla
recipes that could finally go once meteoric shovel and axe existed.

## 6. Deliberate simplifications, named

- **One wear coefficient for all rock.** Archard's `K` genuinely varies with the material
  pair; using one value means granite and regolith wear a tool identically. The later
  hardness-of-rock work is where this earns a second number.
- **Edge condition is one scalar**, not a geometry. Real blunting is a change in edge
  radius with a load-dependent effect; a single 0–1 edge reproduces the felt behaviour
  without pretending to model the geometry.
- **Chipping is a step, not a fracture model.** A cracked piece loses a fixed slice of
  edge rather than propagating a crack through the head.
