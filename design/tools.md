# System Design — Cold Forging and Tools

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **design, written before code.**

The mechanical tier produces iron-nickel grains and there is nothing to do with them.
This is what they are for, and it is the answer to "how do you make a pickaxe on a rock
where fire is impossible".

---

## 1. The two pieces of real physics this rests on

### 1.1 Cold welding — and why it only works out here

On Earth, two clean pieces of metal pressed together do not join. They cannot: every
metal surface carries an oxide layer microseconds after it meets air, and that layer is
what keeps them apart.

**In vacuum there is no oxide layer.** Clean metal surfaces brought into contact simply
bond — the atoms cannot tell which side they belong to. This is not a curiosity; it is
a genuine spacecraft engineering hazard, and it is why deployment mechanisms get
dry-film coatings before they fly. Galileo's high-gain antenna failing to unfurl is
usually attributed to exactly this.

So the asteroid gives with one hand what it takes with the other. There is no fire, so
there is no forge — but there is hard vacuum, so **loose metal grains can be pressed
into a solid billet with nothing but force.** No mod I know of has used this, and it is
the single most on-theme mechanic available to this game.

**Design consequence — corrected after playtesting.** The first version required the
*room* to be oxygen-free, so metalwork meant standing in an unbreathable space in a
suit. That was a knot — the suit needs parts, the parts need metal, the metal needs the
forge — and the reported objection was exactly right: "how do I even survive in this
room?"

It was also not how any real vacuum process works. **You evacuate a chamber, not a
building.** A bell jar, a glove box, a vacuum press: the operator stands in shirtsleeves
and the hard vacuum is inside a box the size of the work. So the forge pumps its own
chamber down and runs perfectly well in a pressurised habitat.

Where you build still matters, it is simply no longer a gate. Pumping down from habitat
pressure costs about two dozen strokes of real cranking; a forge standing in a vacuum
tunnel starts evacuated and never leaks, because there is nothing outside to leak in. A
cold shop out in the airless rock is an optimisation you can earn rather than a wall you
must climb first.

### 1.2 Work hardening — and the trap it sets

Hammering metal does two things at once. It deforms the grain structure and multiplies
dislocations, so the metal gets **harder and stronger**. Those same dislocations get in
each other's way, so it also gets **less ductile** — it can absorb less deformation
before it cracks.

Every smith in history has known the consequence: you can only cold-work a piece so far
before it must be annealed, and annealing needs heat. On an asteroid with no fire, there
is no annealing.

**Design consequence:** the forging interaction has a genuine optimum with failure on
both sides.

- **Under-worked:** soft. The tool works but wears out fast.
- **Well worked:** hard and still sound. The good tool.
- **Over-worked:** hard and brittle. It **cracks**, and you lose part of the metal.

That is a real skill test with a real cost, from real metallurgy, and it needs no
invented mechanic on top.

---

## 2. Why nickel content matters

Meteoric iron is not iron; it is an Fe-Ni alloy, typically 5–20 % nickel. Nickel makes
it harder, tougher and far more corrosion-resistant — it is why meteoric blades survive
millennia. It also makes it **harder to work**: more force per blow, and it work-hardens
faster.

So the grade of the seam you mined follows through into the metal. A metal-rich seam
yields higher-nickel grains, which make a better tool *if* you can forge them without
cracking, and are less forgiving if you cannot. The prospecting decision reaches all the
way to the tool.

---

## 3. The player's loop

1. Build a cold forge and put grains in it. Anywhere will do.
2. **Consolidate**: the forge pumps its chamber down, then presses the grains into a
   billet that remembers its nickel content. Pumping from habitat pressure takes a
   while; a forge sited in a vacuum tunnel skips it entirely.
3. **Forge**: work the billet toward a tool. Each blow raises hardness and spends
   ductility. Watch both.
4. **Stop at the right moment.** Too early is a soft tool; too late cracks it.
5. Fit the head to a haft and you have a pickaxe that did not require a single degree
   of heat.

---

## 4. The machine

A **cold forge** — an anvil block, worked by hand, following `design/machines.md`:
inventory, work over ticks, a screen, no chat.

| | |
|---|---|
| Slots | 1 input (grains or billet), 1 output (billet or tool head) |
| Control | **blows per stroke** — light taps or heavy strikes |
| Readouts | hardness, remaining ductility, nickel %, and a plain-language verdict |
| Failure | over-working cracks the piece and returns part of the metal as grains |
| Vacuum | its own pumped chamber, shown as a gauge; ambient pressure sets how long pumping takes |

Light taps raise hardness slowly and spend little ductility; heavy strikes are fast and
expensive. That is the same shape of trade as the crusher's jaw gap, which is
deliberate — one idea taught twice rather than two mechanics to learn.

---

## 5. What the tools are

| Tool | From | Note |
|---|---|---|
| Meteoric pickaxe | 1 billet | The first real tool. Mines what bare hands cannot |
| Meteoric hammer | 1 billet | Needed to work *further* billets efficiently |
| Hammer stone | asteroid rock | The bootstrap: crude, wears out, but needs no metal |

The bootstrap matters for reachability: the first consolidation must be possible with a
rock, or the tier is unreachable and the reachability test will say so.

---

## 6. Definition of done

1. Consolidation evacuates its own chamber, so it runs anywhere; ambient pressure
   changes how long that takes rather than whether it is possible.
2. Work hardening has an optimum with real failure on both sides.
3. Nickel content carries from seam to grains to billet to tool.
4. A screen showing hardness, ductility and a plain-language verdict; no chat.
5. A JEI category explaining the trade, per the wiki rule.
6. `/astronima forge` inspects and forces the state (debug-command rule).
7. Every tool reachable in `CraftingTree`, starting from a bare hand and a rock.
8. All rules in `sim/metal/`, MC-free and unit-tested.

## 7. Deliberate simplifications, named

- **One work-hardening curve for all compositions**, scaled by nickel, rather than a
  real stress-strain model. The shape is right; the absolute numbers are not.
- **No recrystallisation.** Correct here — there is no heat — but it means the later
  thermal tier has to introduce annealing, which is the intended unlock.
- **Cold welding is treated as reliable in vacuum.** In reality it needs genuinely
  clean surfaces and pressure; freshly separated grains are a fair case for it, but a
  real process would need more than pressing them together.
- **The chamber is a single pressure number**, not a gas mixture. What actually blocks
  welding is oxygen rather than pressure, so a chamber pumped down to 0.5 kPa of pure
  nitrogen would weld fine in reality. Tracking chamber composition would be more
  correct and would not change any decision the player makes.
