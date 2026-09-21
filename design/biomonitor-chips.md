# System Design — The Biomonitor Chip Ladder (v0.35)

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> rather than recalling them. Decompose into sub-parts and plan each (rule 10). Every test is a
> player scenario, never an assertion on a number the code just computed (rule 11). Plan the test
> before writing it (rule 12).

Status: **phase 1 built.** The tier ladder, both diagnosis chips, and the biomonitor's own
tier-gated rendering are in. **Deliberately deferred:** a med-bay requirement to install/remove a
chip (today it is the ordinary Curios panel, like every other slot in this mod), sample collection
and transmission-route logging (v0.38's own job), and tier 3 itself — "research complete" has
nothing to complete against yet, since the microscope that would complete it is also v0.38.

[pathogens.md](pathogens.md) §5 named this exactly: *"a hazard with no instrument is what rule 7
forbids, and the instrument... is v0.35's job."* [transmission.md](transmission.md) and
[decontamination.md](decontamination.md) shipped since, and turned out to already answer most of
v0.36-v0.37 — this document is what finally answers v0.35 itself, and was prompted directly by a
live playtest report: the biomonitor showed everything, all the time, to everyone, which is not
diagnosis, it is a debug screen with a coat of paint.

## 1. The gap

Before this, `BiomonitorBody` drew full ailment names and remedies unconditionally — `Ailment
.displayName()` and `.remedy()`, straight to the screen, no matter what the player was carrying.
That is the exact "debuff bar wearing a costume" pathogens.md §0 opens by refusing, just moved from
the disease itself to the instrument that is supposed to be diagnosing it. A player with zero
medical equipment could read "Hypoxia — raise ppO2" the instant they felt it, which is not what an
uninstrumented human body actually tells you (it tells you "head swims, vision dims" — a symptom,
not a diagnosis) and it is not what the plan's own tier table describes for tier 0.

## 2. The tier ladder, and what actually gates each rung

| Tier | Requires | Shows |
|---|---|---|
| **NONE** | nothing | A raw physical symptom per active ailment — vague, borrowed-feeling, no name. |
| **BASIC** | basic biomonitor chip | Full name + remedy for every *identified* ailment — real hazards (hypoxia, decompression, thermal, ...) are named outright, because a biomonitor reading blood gas and pressure directly needs no laboratory to say what those numbers mean. |
| **ANALYZER** | + pathogen analyzer chip | `Ailment.UNKNOWN_INFECTION` — the one ailment that is not a directly-measurable physical quantity — additionally gets a working designator ("Isolate B-2") instead of staying anonymous. |

**Tier 3 ("research complete") does not exist as a reachable state yet**, and that is not an
oversight: v0.38's microscope is what "complete" would mean, and there is nothing today for a
strain to be completed *against*. Building a fake completion (a chip that always says "researched")
would be exactly the kind of promise this tier is supposed to keep honest. `Infection` has no
`isResearched()` today; when the laboratory exists, that is where this tier's real hook lands.

### 2.1 Why hazards and infections split at BASIC, not together

The plan's own examples for tier 1 — *"immune response — abdomen", "respiratory distress"* — read
as generic system/region categorisation, which suggested at first that *everything* stays nameless
until some later tier. That reading does not survive contact with the rest of the mod: a player
meets hypoxia, decompression and thermal stress from the very first minutes, long before any chip
exists, and rule 7 already requires each of those to have a real instrument and a real remedy the
moment they can happen — the suit panel, the pulse-oximeter, the thermal readouts all already name
their own hazard outright. Making the *biomonitor specifically* refuse to name a hazard every other
instrument in the mod already names would not create mystery, it would create an instrument that
lies by omission next to ones that don't.

**What tier 1's examples are actually describing is the still-unidentified case** — `immune
response — abdomen` is exactly what `UNKNOWN_INFECTION` should read as (system + region, no name)
before an analyzer chip exists to say more. So the split is not "hazards vs. tier": it is
*identified vs. unidentified*, and today `UNKNOWN_INFECTION` is the only ailment that is ever
unidentified by construction — every other ailment already names a real, directly-measurable cause.
A basic chip resolves all of the latter at once and leaves the former exactly as generic as the
plan's own examples describe, which is also the mechanic pathogens.md §1 depends on: a strain's
*borrowed* symptoms (say, a strain that expresses as hypothermia) get named and given hypothermia's
own remedy at tier 1 even though that remedy will not touch the real cause — the misdirection is
the point, and it only works if borrowed symptoms are treated exactly like the real thing.

## 3. What tier NONE actually shows

Not blank, and not "you are ill" — the plan's own words are concrete: *"Nausea. Vision dimming.
Bleeding."* Each `Ailment` gained a second string, `rawSymptom()`, alongside `displayName()` and
`remedy()` — the vague, pre-diagnosis physical sensation a person would notice with no instrument
at all: hypoxia is "Head swims, vision dims", not "Hypoxia". These are new content (14 short
phrases, one per existing ailment), grounded the same way `remedy()` already is — a real physical
symptom of the real physiological cause, just described from the *inside* rather than diagnosed
from the *outside*.

## 4. The designator, and why it can be synced when the rest of `Infection` cannot

`ModAttachments.INFECTION` is deliberately unsynced (its own doc comment: *"so the client can't
leak organism identity before research"*). A designator is not identity — `Strain.designator()` is
explicitly a *working* name ("Isolate B-2"), invented by the analyzer rather than looked up, and
knowing it teaches a player nothing about the real organism a research bench would eventually
reveal. So it is safe to sync unconditionally: a new `VISIBLE_DESIGNATOR` attachment (empty string
when nothing is active), written every tick alongside the existing unsynced update in
`Infections.tick()`. **Gating happens at the client, on the draw call, by tier — not on the data.**
Whether the player is carrying an analyzer chip is not a secret (Curios equipment is the player's
own, exactly as visible as their own suit), so there is no reason to invent a second, conditional
sync channel just to hide a label the player could see was equipped anyway.

## 5. The chips themselves

Two new Curios items, both fitted in the existing **`implant`** slot
(`ModCuriosProvider.java`, `createSlot("implant").size(2)` — already built, already sized for
"diagnosis competes with quality-of-life", and carrying zero items until now):

- **Basic biomonitor chip** — late electronics tier, built from a control board (the same
  precision-electronics part `sls_printer`/`vr_simulation_pod` already use) plus a salvaged
  circuit.
- **Pathogen analyzer chip** — one tier up: a control board plus a precision bearing (the sample
  stage a real analyzer would need to hold something steady to read it), reusing the SLS printer's
  own two-part precision-electronics pairing rather than inventing a third.

Both are pure data carriers with no block entity or tick of their own — `BiomonitorBody` reads
whether one is in the player's own `implant` slot at draw time
(`CuriosApi.getCuriosInventory`, the same read `WireReadout`/`SuitLoadout` already use elsewhere in
this codebase) and nothing else in the game reacts to them existing.

## 6. What is simplified, and said so (rule 8)

- **No med bay gate.** The plan says chips are "installed at a med bay and removable there"; today
  they go in and out through the ordinary Curios panel, exactly like the suit, tank, cartridge,
  boots and goggles already do — there is no precedent anywhere in this codebase for a
  block-gated equip restriction, and inventing one (intercepting Curios' own slot-change path to
  reject changes made away from a specific block) is real, separable architecture with no
  dependency from the diagnosis ladder itself. Named rather than silently dropped: a real "chip
  surgery" ceremony is legitimate future work, not a corner cut on this phase.
- **No sampling, no transmission-route logging.** The plan's tier 2 also promises "can be sampled,
  and their transmission route is logged" — both are v0.38 laboratory features (sample collection
  needs sample items; route logging needs somewhere to log to) with no dependency on the biomonitor
  itself being tier-gated correctly, which is what this phase actually fixes.
- **The four quality-of-life chips** (dosimetry, proprioception, telemetry link, stim regulator)
  are not built. Each is its own mechanic (a radiation readout, microgravity handling, a base
  sensor network, stamina drain) competing for the same `implant` slot, not a biomonitor feature —
  building them here would have answered a UI complaint by triplicating unrelated systems.

## 7. Test plan (rule 12, before the code)

1. **No chip shows the raw symptom, never the name.** Whatever the ailment, tier NONE never draws
   `displayName()`/`remedy()`.
2. **A basic chip names every identified ailment**, including one a strain is only borrowing —
   the misdirection depends on this being indistinguishable from the real thing.
3. **A basic chip alone still leaves `UNKNOWN_INFECTION` as system/region only** — the analyzer is
   a distinct unlock, not a formality once you have any chip.
4. **An analyzer chip reveals the designator, and only the designator** — not a name, not a
   remedy, not which strain it actually is.
5. **No active infection means no designator to show**, chip or no chip — an empty string draws
   nothing, not a placeholder.
6. **Removing a chip removes what it revealed**, immediately — the ladder reads live equipment,
   not a flag that latches on once earned.

Mutations to run: tier check inverted (shows *more* with fewer chips); the designator synced
without checking whether an infection is even active; a borrowed symptom accidentally excluded
from tier-1 naming (which would break the misdirection pathogens.md §1 depends on) by special-
casing infections' symptoms instead of only `UNKNOWN_INFECTION` itself.
