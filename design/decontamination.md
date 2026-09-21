# System Design — Decontamination

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them.

Status: **sim core built.** `sim/pathogen/Decontamination` exists and is this document's own
named model. **The block-side verbs were not re-verified in the 2026-08-20 consolidation pass** —
treat its surface list as unconfirmed until somebody checks it against the registry.

*Closes the loop opened by [transmission.md](transmission.md): a player can get dirty and has no
way to get clean.*

## 0. The hole this fills

Transmission shipped with three ways to pick something up and exactly one way to put it down —
waiting. Vacuum weathers a load off in minutes and a warm habitat takes hours, so the honest
summary of the current game is *"go outside and stand there"*. That is not a mechanic, it is an
absence with a workaround.

## 1. The one real idea: you cannot reach zero, you reach *enough*

Sterilisation does not work by removing a fixed amount. **Every equal dose kills the same
fraction of what is left.** In microbiology this is the D-value: the dose that takes a population
down by one decade. Ten times the survivors need one more D to get back where you were.

```
survivors = load × 10 ^ (−dose / D)
```

That single equation is the whole machine, and it is worth building a block around because it is
counter-intuitive in a useful way:

* **The first half of the job is free and the last half is expensive.** Going 1.0 → 0.1 costs
  exactly what 0.1 → 0.01 costs. A player who assumes a progress bar will misjudge every time.
* **There is no "sterile" button.** You choose a target and pay for it. The instrument therefore
  shows *decades*, not a percentage — a log scale is the honest axis, and it is the same axis the
  Kirby–Bauer plate in [laboratory.md](laboratory.md) already taught.
* **Twice the lamp is not twice as good, it is one more decade in the same time.** Which is what
  makes an upgrade meaningful without being a multiplier.

## 2. Two methods, and neither is strictly better

| | Ultraviolet | Chemical rinse |
|---|---|---|
| Speed | fast — a decade in seconds | slow |
| Reach | **line of sight only** | everywhere it runs |
| Cost | power | water, consumed |
| Fails when | anything is shadowed | you run dry |

**Shadowing is the reason both exist.** UV cleans what it can see, and a suit has folds, a glove
has a palm, and a boot has a sole. A real decon booth has this exact problem and solves it the
same way: light for the bulk of it, then wipe down what the light could not reach.

**Update (PLAN.md rule 124, game-design audit #2, finding G):** "Cost: power" above was the
intent, not yet the fact — the lamp ran unconditionally, with no wiring to `CableNetworks` at all,
making it the one Power-tier machine in the mod immune to a power outage. Fixed at
`DeconStationBlockEntity`: the lamp phase now draws real power (`HeatBalance.WORKED_MACHINE_W`)
and scales its exposure by whatever fraction actually arrived; with zero power it is simply never
useful, so the booth falls through to the rinse it already has rather than stalling. The rinse's
own "water, consumed" cost is unaffected.

So the machine has a fixed shadowed fraction that ultraviolet simply cannot touch. Run the lamp
alone and the readout stalls at that fraction with the bar refusing to fall any further — which is
the failure the player must *see* rather than be told, or they will stand there wondering.

### 2.1 Why not make UV eventually get there

Because the interesting decision disappears. If light alone reached everything, water would be a
worse lamp and nobody would plumb one in. The shadowed fraction is what makes the second control
exist, and it is also true.

## 3. Model (Minecraft-free, rule 1)

`Decontamination`:

* `D_ULTRAVIOLET`, `D_RINSE` — dose per decade for each method.
* `SHADOWED_FRACTION` — the share of a load ultraviolet cannot reach.
* `afterUltraviolet(load, seconds, wattsPerSquareMetre)`
* `afterRinse(load, seconds, litres)`
* `decadesRemoved(before, after)` — for the readout, because the instrument's axis is decades.
* `secondsToReach(load, target, method)` — so the machine can tell a player what it will cost
  *before* they commit, rather than after.

## 4. Test plan (rule 12, before the code)

1. **Ten seconds under the lamp takes off as much as the next ten seconds does — proportionally.**
   Equal doses, equal decades. If this fails the model is linear and the whole idea is gone.
2. **The lamp alone stalls.** Run ultraviolet forever and the load stops at the shadowed fraction
   rather than reaching zero.
3. **The rinse finishes what the lamp cannot.** Same run, plus water, and it goes under the dose.
4. **Rinse alone works and costs more time.** Both routes reach the same place; one is slower.
5. **A player who leaves early leaves dirty, and the readout said so.** Whatever the machine
   promised for a duration is what the model actually delivers — no rounding the last decade up.
6. **Nothing reaches literally zero.** Because that is what the mathematics says, and a machine
   claiming sterile would be lying to the player about the one thing this system is teaching.

Each gets a mutation that must fail it.

## 5. What this does not do

No UV damage to the player standing in it (real, and it needs the door interlock to be interesting
rather than annoying — that is the airlock's job and it already exists). No contamination on
blocks yet, so the station cleans people and the things they carry, not rooms.
