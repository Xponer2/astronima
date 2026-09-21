# System Design — Transmission

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them.

Status: **built.** `physio/CarriedContamination`, `physio/ContaminationEvents` and
`physio/Contaminations`; §5's surfaces shipped after the first slice.

*v0.37. The slice that turns the suit from an oxygen bottle into protective equipment.*

## 0. The problem this solves

[pathogens.md](pathogens.md) shipped a disease that can be caught, fought and treated — and it can
only be caught one way: a debug command. There are no sources in the world and nothing carries
anything anywhere. That is a model waiting for its verbs.

The obvious way to add them is a dice roll: stand near the mould, roll, maybe get sick. That is the
version to refuse. A dice roll teaches nothing, cannot be prevented deliberately, and reduces the
whole medical tier to bad luck with an antibiotic at the end of it.

**What is wanted instead: every infection is traceable backwards.** When you get sick you should be
able to say *which surface, which hand, which moment*. That is the difference between a hazard and
a punishment, and it is the standard the electrical tier already meets — a blown fuse names the run
that blew it.

## 1. Contamination is a substance, not a flag

The central decision. Contamination is a **load**: a number from 0 to 1 sitting on a surface, on
your gloves, or on your skin, belonging to a specific strain.

A flag would give three states — clean, dirty, sick — and every interesting question would be
unanswerable. A load gives:

* **Transfer that is partial.** Touch a heavily contaminated block with a clean glove and the glove
  takes a share, not all of it. Now the block is cleaner and your glove is not, which is exactly
  what wiping a surface with your hand does.
* **Accumulation.** Ten light touches are one heavy one. That is what makes routine sloppiness a
  hazard rather than a single dramatic mistake.
* **A dose threshold.** Below some load nothing happens; above it you are infected. So there is a
  margin, and the margin is the thing the player is actually managing.
* **Decay.** Surfaces in vacuum lose their load; surfaces in a warm damp habitat keep it. The
  habitat you built decides how forgiving your mistake is.

### 1.1 The chain, stated once

```
source  →  surface  →  glove  →  face  →  you
```

Four hops, and **each hop has its own barrier**. That is what makes it teachable: nobody has to
memorise a rule, the chain is short enough to reason through, and the instrument shows every link.

The single most important consequence, and the one real laboratories drill hardest: *contaminated
gloves are not the danger. Contaminated gloves that touch your face are.* You can work all day with
a dirty glove and stay well. Scratch your nose once and you will not.

## 2. The four routes, and what actually stops each

| Route | How the load reaches you | Barrier | What breaks it |
|---|---|---|---|
| **Contact** | surface → glove → face | sealed gloves | a torn glove, or touching the seal with a dirty one |
| **Airborne** | room air → lungs | sealed helmet + filter | a cracked helmet seal, a spent cartridge |
| **Ingestion** | drinking a contaminated stock | sterilised water | drinking straight off a melt |
| **Puncture** | a sharp edge carries it under the skin | intact outer layer | a suit already worn through |

Every one of those barriers is a thing the player already has or already repairs. **No route
invents a new inventory slot.** Sealed gloves are the one addition, and they go into a repair loop
that exists rather than beside it.

### 2.1 Airborne punishes the habitat, not the player

Contact and puncture are moments — you did a thing, at a place, at a time. Airborne is a
*condition*: spores in the room air, at some concentration, all the time. It is deliberately the
slowest and least dramatic of the four, because its lesson is about the habitat rather than about a
mistake. A damp room with mould in it is a room that is slowly making you ill, and the fix is a
dehumidifier and a scrubber, not gloves.

## 3. The model (Minecraft-free, rule 1)

* `Contamination` — a load and the strain it belongs to. Transfer, decay, combine.
* `Route` — the four routes; each names the `Barrier` that stops it.
* `Barrier` — sealed gloves, sealed helmet, filter, intact outer layer, sterile stock. A barrier is
  intact or it is not; **partial barriers are not modelled**, because a glove with a hole is a
  glove with a hole and pretending otherwise is false precision.
* `Exposure` — one event: a route, a load, the set of intact barriers. Answers *how much reaches
  the body*, which is what [pathogens.md](pathogens.md) then takes.

### 3.1 Why the barrier is binary and the load is continuous

This looks inconsistent and is deliberate. The **load** is continuous because it is a quantity of
material that genuinely divides and accumulates. The **barrier** is binary because it is a seal,
and a seal either holds or it does not — a "60 % effective glove" is a number nobody can act on.

The place a player exercises judgement is the load: how much have I picked up, how close am I to
the threshold, is it worth walking back to decontaminate. That is one continuous quantity to reason
about with yes/no barriers around it. One dial, not five.

## 4. Test plan (rule 12, written before the code)

Player scenarios, not arithmetic:

1. **A careful worker never gets sick.** Handle a contaminated sample with intact gloves, touch
   nothing else, decontaminate — the body's load never crosses the threshold.
2. **The classic mistake infects.** Handle the same sample, then touch the helmet seal with the
   dirty glove. Now it does.
3. **Ten small mistakes equal one big one.** Ten light touches with no decontamination cross the
   threshold that one heavy touch crosses — accumulation is real, not cosmetic.
4. **A torn glove is not a slower glove, it is no glove.** The same handling with that subsystem
   broken delivers the full load to the skin.
5. **Vacuum cleans and a warm damp room does not.** The same surface, left the same time, is safe
   outside and still dangerous inside.
6. **Airborne needs no mistake at all.** Sit in a mouldy room with a cracked helmet and the load
   climbs with time; seal the helmet and it stops.
7. **The chain is visible before it bites.** Every load the player carries is readable on an
   instrument *before* the threshold, or rule 7 is broken.

Each gets a mutation that must fail it.

## 5. Surfaces (shipped after the first slice)

The chain started at a cultured plate and ended at a person, and the world in between was sterile.
A habitat where the bench you work at cannot get dirty is a habitat where nothing you do has
consequences past the moment.

**Both directions, in one action.** Touching a dirty bench dirties your gloves — obvious. The half
people forget is that it goes the other way: work at a clean bench with a dirty glove and the
bench is the problem now, and it will still be the problem tomorrow when you come back without
gloves. That separation in time is the entire reason surfaces exist, and it is the one thing a
dice roll can never model.

Two decisions worth recording:

* **Bare skin does not wipe itself back.** A glove is smooth and impermeable and genuinely carries
  material around; skin holds what lands on it. The first version made both shed alike, and a hand
  and a bench then traded one load back and forth forever and settled *below* an infectious dose —
  so working bare-handed at a filthy bench came out **safe**. The mutation that found this is in
  the suite.
* **The store forgets.** An entry disappears the moment it weathers clean, and writing a zero
  counts as removing it. A habitat is thousands of blocks and a player brushes against them
  constantly; keeping every position anybody ever touched would grow the save forever with
  information nobody can act on.

The instrument is the diagnostic goggles. Real decon training uses a fluorescent tracer and a lamp
for exactly this reason: nobody believes how far contamination travels until they can see their own
handprints on the door they swore they never touched.

## 6. What this slice does not do

At the time this was written: no decontamination airlock — that needed the ultraviolet and the
chemical rinse to mean something mechanically rather than being a block you stand in.
[decontamination.md](decontamination.md) has since given it a real sim core (its own status line
flags the block-side verbs as unverified since 2026-08-20). Still open: no contaminated water
stock, so ingestion has its model and no source. No vaccines.

What ships is the substance, the four routes with their barriers, the sealed-gloves subsystem and
the instrument that shows the chain. That is the honest unit: with it an infection can be caught
the way a real one is, and prevented the way a real one is.
