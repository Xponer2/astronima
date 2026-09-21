# System Design — Breathing, Reserve and Consciousness

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **design, written before code.** Implements PLAN.md v0.31.

## 0. The problem

Two reports, the same root cause:

> *"something giving me hypoxia even when I'm in a suit and with an oxygen tank"*
> *"it is almost impossible to mine something due to lack of oxygen"*

Death by suffocation currently arrives as a state change: you are fine, then you are
taking damage, then you are dead. There is no *interval* during which you can tell it
is happening and act. The biomonitor names the cause afterwards, which is diagnosis
rather than warning.

Real oxygen deprivation is not like that at all, and the real version is better
gameplay.

---

## 1. The physiology worth modelling

A person deprived of oxygen does not fail immediately. They run on **stored oxygen** —
in the lungs, dissolved in blood, bound to haemoglobin and myoglobin — roughly 1.5
litres of it, against a resting consumption near 0.25 L/min.

But the number that matters is not how long the stores last. It is **time of useful
consciousness**: how long you can still do something about it. That is far shorter,
because judgement degrades long before the oxygen runs out, and it is documented
precisely because aviation depends on it:

| Situation | Time of useful consciousness |
|---|---|
| 5 500 m (18 000 ft) | 20–30 minutes |
| 7 600 m (25 000 ft) | 3–5 minutes |
| 10 000 m (33 000 ft) | 1–2 minutes |
| 13 000 m (43 000 ft) | 9–12 seconds |
| Vacuum | 9–12 seconds |

That vacuum figure is the interesting one: it is **circulation time**, the few seconds
for already-oxygenated blood to reach the brain. It cannot be improved by holding your
breath, and holding your breath in vacuum is actively fatal.

**Design consequence:** exposure severity should set how fast the reserve drains, and
the reserve should drain *smoothly and visibly*. Sudden death becomes a countdown you
can watch and act on — which is more frightening, not less.

### 1.1 The curve is not linear, and that matters

The table above spans a factor of ~150 in time across a factor of ~3 in pressure. A
drain rate proportional to the oxygen deficit reproduces the vacuum figure exactly and
is still **fifty times too harsh** at 5 500 m — it turns twenty minutes into twenty
seconds. That single-anchor error is what made thin rooms feel unplayable.

The model is therefore fitted through *two* anchors — circulation time in vacuum, and
the 3–5 minutes at half-neutral oxygen — with a cube law between them:

```
TUC(ppO2) = 11 s + 230 s · ( ppO2 / (16 − ppO2) )³
```

This reproduces every row of the table to within a factor of two. That tolerance is
stated in the test rather than tuned away: one expression will not fit a range this
steep more tightly, and a factor of two across 150× is the honest claim.

**The lesson worth keeping:** matching one measured point is not evidence a curve is
right. `theWholeAviationTableComesOutRight` exists because the vacuum test passed
happily while the rest of the range was badly wrong.

---

## 2. Graded consciousness

Four states, each with a distinct cue, so the player always knows which one they are in:

| State | Reserve | What it feels like |
|---|---|---|
| **Normal** | above 60 % | nothing |
| **Hypoxic** | 25–60 % | breathing sound, slight desaturation of colour |
| **Greyout** | 8–25 % | vision narrows, movement slows, mining is slower |
| **Unconscious** | below 8 % | you fall, you cannot act, damage begins |
| Death | reserve exhausted while unconscious | |

### 2.1 The reserve is the *only* authority on hypoxic harm

Room oxygen used to slow and damage the player on its own schedule (`O2Status`) while
the reserve was still nearly full — being punished twice for one problem. That is the
direct cause of *"it is almost impossible to mine something due to lack of oxygen"*.

`O2Status` now **classifies and reports** but does not punish: it feeds the biomonitor
and the analyzer, and the reserve decides what lack of oxygen costs. Oxygen *toxicity*
stays with `O2Status`, because too much oxygen is a genuinely different mechanism that
nothing in the reserve model would ever produce.

The unconscious state matters: **it is not instant death.** Someone who drags you into
air, or a suit that starts supplying again, saves you. That makes an unconscious player
a rescuable situation rather than a dead one, which is the difference between a
punishing game and a tense one.

**Recovery is slower than depletion** — real reoxygenation takes longer than
desaturation — so a near miss costs you something and cannot be farmed.

---

## 3. What is shown

Per the visual-UI rule, and per the field report asking for the vanilla indicator:

- **A permanently visible pip row for the body's reserve**, drawn in vanilla's own
  grammar — same place, same size, same "row of things that empties" vocabulary. Built
  rather than hijacked from the vanilla air layer, so it can carry a partial pip and a
  severity colour; the point was to reuse the *metaphor*, which costs the player no
  learning, not the texture.
- **A second row above them: suit supply**, distinct from body reserve, because they
  fail differently. A full tank with a broken mount shows a full supply row and a
  draining reserve, which is precisely the confusion reported.
- **Greyout is a screen effect**, not a message. Vision narrowing is what greyout
  actually is.

Nothing here uses chat.

---

## 4. Consumption, rebalanced

Metabolic rate genuinely swings 3–5× between rest and hard work, so sprinting and
mining should cost air and standing still should not. This makes "hold still and think"
a real tactic when supply is short, which is also what actual training teaches.

The existing 60× gameplay time compression stays and stays configurable. It applies to
*room-scale* depletion, not to the reserve — the reserve runs at real physiological
rates for the same reason helmet CO2 does (design/suit.md §3.4): compressing seconds
that are already only seconds makes them nothing.

---

## 5. Definition of done

1. Reserve drains at a rate set by how bad the air actually is, not a flat timer.
2. Four graded states with distinct, non-textual cues.
3. Unconsciousness is survivable if the situation is fixed in time.
4. Recovery is slower than depletion.
5. Body reserve and suit supply shown as two separate rows.
6. All rules in `sim/physio/`, MC-free and unit-tested, including the aviation TUC
   figures as regression anchors.
7. `/astronima physio reserve` sets and reads it (debug-command rule), and
   `/astronima physio tuc` prints the curve so it can be checked in play.
8. The aviation table is asserted across its whole range, not at one point.

## 6. Deliberate simplifications

- **One reserve number** rather than separate lung, blood and tissue stores. The three
  have different time constants and modelling them separately would change nothing a
  player could act on.
- **No CO2-driven breathing reflex.** The urge to breathe is driven by carbon dioxide,
  not oxygen lack — which is why hypoxia is insidious and why people die calmly. The
  mod models the lethality but not the absence of panic, because a game cannot make the
  player not notice a draining bar.
