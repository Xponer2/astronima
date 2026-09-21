# System Design — Chronic conditions

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them.

Status: **sim core built.** `sim/physio/Chronic`, `physio/CarriedChronic` and `physio/Chronics`.
PLAN.md places the rest of v0.39 ahead; **the player-facing management verbs were not
re-verified** in the 2026-08-20 consolidation pass.

*v0.39. What is left over after you survive.*

## 0. The trap to avoid

The obvious chronic condition is a permanent debuff: −10 % something, forever, because you were
careless once. That is a punishment, not a mechanic. It gives the player nothing to do, nothing to
learn and nothing to manage — only a number that is worse than it used to be and a save file they
now resent.

**The version worth building changes the *shape* of a system the player already understands rather
than subtracting from it.** After a chronic condition, the instruments they have learned to read
still work, still tell the truth, and mean something different. That is a far stronger feeling than
a smaller bar: *the rules did not change, I did.*

## 1. Two conditions, and what each moves

| Condition | Cause | What it changes |
|---|---|---|
| **Scarred lungs** | repeated spore exposure, hypoxia, corrosive gas | your personal ppO₂ floor rises |
| **Marrow damage** | repeated severe infection, radiation | your immunity falls, permanently |

### 1.1 Scarred lungs move the line, not the bar

Gas exchange happens across a membrane, and scarring means less of it. The consequence in real
physiology is not "less health" — it is that you need a **higher partial pressure of oxygen** to
get the same oxygen into your blood.

So the safe ppO₂ line moves. The habitat standard is 16 kPa; a player with scarred lungs might need
19, and every gauge they have learned to read now has a different safe mark on it — *their* mark.
The instrument does not lie and does not change; the line on it does.

That is manageable, and manageable in a way the mod already has the machinery for: run the habitat
richer, carry more oxygen, and pay for it. It is a permanent increase in your cost of living rather
than a permanent reduction in your capability.

### 1.2 Marrow damage makes immunity worse, and immunity is already a rate

[pathogens.md](pathogens.md) made immunity a **rate** rather than a shield: a healthy, fed body
pushes an infection back faster than it advances, so mild things resolve on their own. Marrow
damage lowers that rate.

Nothing new has to be modelled for this, and that is the point. An infection a healthy body threw
off now establishes; one that used to be survivable now needs the laboratory. The player does not
lose an ability — they lose the *margin* that let them ignore small problems, and every system that
was already there gets sharper.

## 2. It takes repetition, and it is visible before it happens

**A single insult never scars anything.** Both conditions accumulate: a load that rises with
exposure and falls slowly with rest, crossing a threshold that makes the change permanent. Exactly
the same shape as [transmission.md](transmission.md)'s contamination, deliberately — the mod
should have as few different kinds of number as it can.

The load is on the biomonitor **before** it crosses. That is rule 7 and it is also the whole
fairness argument: a permanent consequence a player could not see coming is a punishment, and one
they watched approach for ten minutes while ignoring it is a decision.

## 3. Model (Minecraft-free, rule 1)

* `ChronicCondition` — the two conditions, what insults each, and what it shifts.
* `Chronic` — accumulated insult per condition, `strain(seconds)`, `rest(seconds)`,
  `hasScarred(condition)`, and the two shifts: `ppO2FloorKPa(base)` and `immunityFactor()`.

Both shifts are **stated as functions of the base value**, not as replacement constants, so a
change to the habitat standard moves the scarred player's line with it.

## 4. Test plan (rule 12, before the code)

1. **One bad day scars nothing.** A single long spore exposure gets nowhere near the threshold.
2. **A careless month does.** Repeated exposure with no recovery crosses it.
3. **Rest genuinely undoes it, until it does not.** Insult below the threshold falls back to zero
   with time; once it is over, resting changes nothing — that is what permanent means.
4. **A scarred player's habitat is not safe any more.** A room at exactly the standard 16 kPa
   reads breathable for a healthy player and hypoxic for a scarred one, from the same model.
5. **Marrow damage turns a survivable infection into one that establishes.** The same strain
   against a healthy body and a damaged one, and only the second needs treatment.
6. **You can see it coming.** The accumulated insult is readable before the threshold.
7. **The shifts follow the standard.** Move the habitat's base ppO₂ and the scarred player's floor
   moves with it, rather than staying at a hardcoded number.

Each gets a mutation that must fail it.

## 5. What this does not do

No treatment for a chronic condition — that is the medical bay, and a bay that could undo them
would make them temporary and therefore pointless. **Update (v0.79, design/radiation.md):** marrow
damage now has its second cause — sustained SEVERE-or-worse accumulated gamma dose strains the
same `Chronic.Condition.MARROW_DAMAGE` a severe infection does, folded into one boolean
(`Chronics.tick`'s own `marrowStress` parameter) at the call site rather than two separate strains,
since both scar the same condition the same way.
