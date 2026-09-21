# System Design — Radiation (v0.79, gamma only)

> **Before working from this document:** re-read PLAN.md rules 1, 7, 8, 9, 12, 13, 18, 20 (rule 1:
> sim first; rule 7: instrument ships with hazard; rule 8: name simplifications; rule 9: stateful
> blocks are readable; rule 12: plan the test before writing it; rule 13: same door the player
> uses; rule 18: the error path must be the loudest path — this phase's own hazard runs in
> *every* environment including hard vacuum, which is exactly the early-return trap rule 18 was
> written for; rule 20: iterate a list rather than writing N lines).

Status: **building this session.** PLAN's own line (v0.79): *"shielding is particle-specific —
and naive shielding backfires. Split dose into gamma (flares, RTG) and neutron (fission, v0.9).
Lead/rock stops gamma... Geiger counter splits into gamma/neutron channels."* This document scopes
**gamma only** — see §0 for why, and why that is not a smaller version of the same claim.

## 0. Scope decision, stated up front

PLAN's v0.79 line describes a gamma/neutron **split**. Splitting anything requires both halves to
exist. Today, **nothing in this mod produces a neutron** — neutrons come from fission (v0.9),
which does not exist yet, and lead's own headline behaviour ("activates" under neutron flux) is
specifically a *reactor* mechanic (`LORE.md`'s log #22, sited "near a uraninite deposit" — v0.9's
own ore). Building a neutron *channel* with no neutron *source* would be exactly rule 13's failure
mode reversed: not a sim class with no consumer, but an instrument reading with no producer ever
able to move it off zero — a dial that always reads "safe" is not an instrument, it is a promise
the game cannot keep yet.

So this phase ships **gamma only**, completely: a real dose-rate model, two real gamma sources
(solar flares, and a new RTG generator block — closing the sentence `design/power.md`/PLAN.md's
v0.5 section left open, *"the RTG is blocked on v0.79... shipping one now means... a hazard with
no instrument, which rule 7 forbids outright"*), real shielding, a held instrument, and a real
physiological consequence feeding the **already-built** `Chronic.MARROW_DAMAGE` condition
(`sim/physio/Chronic.java`) — `design/chronic.md` §5 says outright *"No radiation source yet, so
marrow damage has one cause (severe infection) rather than two"* and names its second cause as
radiation by name. This phase is that second cause, not a new mechanic bolted beside it.

Neutron shielding (water, polyethylene) and lead's activation behaviour are v0.9's to build,
alongside the reactor and the uraninite chain that motivates them.

## 1. The real physics

### 1.1 Shielding is legitimately binary here, not a gradient — and that is real, not lazy

Gamma attenuation follows `I = I0 * e^(-mu*x)`. At a representative gamma energy for this model
(662 keV, the Cs-137 reference line every shielding table is built around), the half-value layer
in ordinary rock/concrete is on the order of **6 cm**. A single Minecraft block is a full metre —
roughly **16 half-value-layers**, i.e. an attenuation factor near `2^-16` (about 1.5e-5). **A
single ordinary solid block between a source and a player already reduces gamma dose by
essentially five nines.** A thin hull-plate wall and ten metres of rock are, at this thickness,
computationally indistinguishable — both are "no").

That is *why* this phase's shielding model is a **line-of-sight check**, not a rock-thickness
accumulator: modelling continuous attenuation would spend real complexity computing a curve whose
value is "fully blocked" for every case this mod can actually build. `sim/rad/Shielding` (the one
MC-touching piece of this phase, since it walks real blocks) answers exactly one question — *is
there anything solid between the source and the player* — reusing the same scan shape
`atmosphere/SkyExposure.hasClearSky` already uses for "can this block see the sky", because it is
the identical physical question asked along an arbitrary line instead of straight up.

### 1.2 Dose rate — inverse-square for a point source, none for the sun

A point source's flux falls off as `1/r^2` — real, and already how `design/power.md` treats solar
flux at distance (the belt's 187 W/m² at 2.7 AU). The RTG is a point source at a real distance
from the player; the sun is, for this purpose, infinitely far away, so a flare's dose rate depends
on flare intensity and line-of-sight to open sky, never on distance.

```
gammaFromSource(sourceRefSvPerH, distanceBlocks, lineOfSightClear)
    = lineOfSightClear ? sourceRefSvPerH / distanceBlocks^2 : 0

gammaFromFlare(flareIntensity01, hasClearSky)
    = hasClearSky ? FLARE_PEAK_SV_PER_H * flareIntensity01 : 0
```

### 1.3 Dose accumulation and severity — real clinical thresholds

A body accumulates absorbed dose and repairs slowly; unlike CO (which clears in ~20 minutes,
`sim/tox/GasToxicity.CO_CLEARANCE_PER_S`), marrow/tissue repair from sub-lethal radiation exposure
is a much slower process (days, not minutes) — `RadiationDose.RECOVERY_SV_PER_S` is set two orders
of magnitude slower than CO's own clearance for exactly that reason, cited in §5.

```
dose(t+dt) = max(0, dose(t) + totalRateSvPerH/3600 * dt - RECOVERY_SV_PER_S * dt)
```

Severity bands are real acute radiation syndrome (ARS) thresholds, not tuned numbers: no
measurable symptoms below **0.25 Sv**; mild ARS (nausea, malaise) from **0.25–1 Sv**; severe ARS
(marrow suppression begins) from **1–6 Sv**; likely lethal without treatment above **6 Sv** — the
same four-tier shape `GasToxicity.CoStatus` already uses, with real clinical numbers instead of a
0..1 proxy.

## 2. What is simplified, and said so (rule 8)

- **One reference gamma energy (662 keV).** Real shielding tables are energy-dependent; this mod's
  atmosphere model is already ideal-gas-simplified at room temperature, and a single reference
  energy is the same order of simplification applied to a new system rather than a new one.
- **Binary line-of-sight shielding, not thickness** — §1.1 argues this is the *honest* choice for
  the thicknesses this game can build, not a shortcut past a harder model.
- **RTG output is constant, not decaying.** Pu-238's real half-life is 87.7 years — no playthrough
  reaches a measurable fraction of that, so treating it as constant is accuracy, not laziness.
- **The RTG core is salvaged, not manufactured.** This mod has no isotope-refining chemistry (that
  chain is v0.9's uraninite→yellowcake→UF6 line) and building one to serve a single generator
  would be exactly the mistake `design/heavy-water.md` and this project's own history warn against
  (a machine built to serve one recipe). The core is a rare find in already-mined ore (§6) — real
  wreck-debris framing, not an invented crafting chain.
- **A single reference isotope's dose behaviour, not a specific real one.** Actual Pu-238 RTGs are
  predominantly an alpha/heat hazard at the surface, not a strong gamma emitter — this model's RTG
  is stylized as if built around a gamma-emitting isotope (the family that includes Cs-137/Co-60),
  because this mod's radiation model only tracks external whole-body gamma dose. Named directly
  rather than left for a player who knows the real isotope physics to catch as an inconsistency.

## 3. What is not simplified

The inverse-square law, the real half-value-layer arithmetic that justifies §1.1's binary
shielding, and the ARS severity thresholds are the genuine physics/clinical values. `RadiationDose`
and `Shielding`'s pure half (everything except the actual block walk) are Minecraft-free (rule 1).

## 4. Threading

```
sim/rad/RadiationDose.java   — dose rate (inverse-square/flare), accumulation, ARS severity
atmosphere/Shielding.java    — the one MC-touching piece: sampled line-of-sight block walk
```

`RtgBlockEntity` mirrors `SolarArrayBlockEntity` (design/power.md's own P-tier shape): passive, no
fuel slot, no internal buffer, a constant wattage routed through the same
`WirePower`/`CableNetworks` delivery every generator already uses — the only real difference from
the solar array is swapping an environmental read (`SkyExposure.sunlightAt`) for a declared
constant. It is also this phase's second, always-on gamma source, found via `AtmosphereEvents`'
own nearby-block scan (mirroring `nearestCryoTank`'s shape from v0.65) each time dose is computed.

`AtmosphereEvents.applyRadiation` is added beside `applyDecompression`/`applyBarotrauma` at the
**very top** of `tickPhysiology` — rule 18's own trap: those two already run "in every environment
— vacuum included" by comment, and radiation from a flare specifically threatens an EVA'd,
unsheltered player hardest of all. Adding it after the hard-vacuum early return (`reading == null`
→ `return`, `AtmosphereEvents.java:184-199`) would silently exempt the exact player standing in
the open who most needs it — the ailment set is built by the same code that applies the harm
(rule 11), so the diagnosis and the damage can never disagree.

Accumulated dose lives in `ModAttachments.RADIATION_DOSE` (synced float, mirroring `CO_DOSE`
exactly — same private-wrapper split: `sim/rad/RadiationDose.stepDose` is pure,
`AtmosphereEvents.stepRadiationDose(ServerPlayer, double)` owns the attachment read/write).
Severe-or-worse dose feeds `Chronics.tick`'s existing marrow-strain call
(`Chronics.java:37-39`) as a second `||` term alongside `Infections.isSevere(player)` — one
boolean parameter, two real causes, exactly `design/chronic.md` §5's own unfinished sentence.

`Ailment.RADIATION_SICKNESS` is the fifteenth `Ailment` value (`VitalSigns`'s packed-int ceiling is
16 at 2 bits each — this uses the second-to-last slot, noted so the next ailment added knows the
budget is nearly spent). Datagen mines its `displayName`/`remedy` into `astronima.ailment.*.name`/
`.remedy` automatically (`ModLanguageProvider.java`'s existing loop over `Ailment.values()`) —
only the Russian half needs a hand-written pair, matching how every other `Ailment` already works.

The Geiger counter (`item/GeigerCounterItem.java`) mirrors `GasAnalyzerItem` exactly: a right-click
chat report, plus a live-while-held HUD readout (`client/RadiationHud.java`, built) via a second,
independent `AtmosphereEvents` tick-subscriber (`onRadiationHudSync`, mirroring `onCoherenceHudSync`'s
exact shape) streaming a real `RadiationStatusPayload` — current dose *rate* (what is hurting you
right now) and accumulated body dose (what it has already cost you), the same two-number shape
`sim/tox/GasToxicity` already splits CO into. Severity for the dose row is derived client-side from
the transmitted body dose via `RadiationDose.Severity.classify`, never re-sent as a third value.

## 5. Test plan (rule 12 — written before the tests)

| Variant | Covered |
|---|---|
| No source, no flare, hasClearSky irrelevant | dose rate is exactly zero |
| RTG, clear line of sight, at 1/2/4/8 blocks | rate falls exactly as `1/r^2` |
| RTG, any solid block on the line | rate is exactly zero regardless of distance |
| Flare at peak intensity, clear sky | rate matches `FLARE_PEAK_SV_PER_H` exactly |
| Flare at peak intensity, one block of roof | rate is exactly zero |
| Flare intensity mid-ramp (0 < intensity < 1) | rate scales linearly with intensity |
| Dose accumulation over time with a steady rate | matches the closed-form exponential-ish
  accumulation by hand, not just calling the stepper back |
| Recovery with zero rate | dose falls, never below zero, never reverses sign |
| Severity boundaries at exactly 0.25/1/6 Sv | land in the correct band on both sides |
| Player-scenario (rule 11), through `applyRadiation` itself: a player standing in hard vacuum
  (`reading == null`) next to an unshielded RTG still accumulates dose | proves rule 18's own
  early-return trap did not silently exempt the EVA case |
| Player-scenario: the same player, one rock block placed between them and the RTG | dose stops
  accumulating, through the real tick, not by calling `Shielding` directly |
| Player-scenario: sustained CRITICAL-band dose over enough real ticks | `Chronic.MARROW_DAMAGE`
  scars, through `Chronics.tick`'s own real call site |

**Deliberately left uncovered:** the neutron channel (§0 — it does not exist yet, so there is
nothing to test); real player death from radiation (the harness limits in
`reference-gametest-harness-limits` apply here exactly as they do to every other damage-dealing
hazard in this mod — the dose *rate* and *accumulation* are unit-tested, and that `hurtServer`
is actually called is asserted structurally per rule 14).

## 6. Mutations to prove (rule 12)

- Force `Shielding.lineOfSightClear` to always return `true` — the "a wall fully blocks an RTG"
  gametest scenario (§5) must fail, proving the block is actually checked rather than the dose
  falling off from distance alone.
- Change `RadiationDose.RECOVERY_SV_PER_S` to `0.0` — `recoveryWithZeroRateOnlyEverDecreases`
  must still pass (nothing to recover from a zero rate either way) but
  `doseAccumulationMatchesTheDeclaredFormulaByHand` must fail, since it asserts the recovery term
  is actually subtracted.
- Change the ARS severity boundary constants (e.g. `1.0` to `2.0` for the SEVERE floor) —
  `severityBoundariesLandInTheRealClinicalBands` must fail at the boundary it moved.
- Remove the `applyRadiation` call from `tickPhysiology` before the hard-vacuum early return —
  the EVA-exposure gametest (§5) must fail, proving rule 18's own placement requirement is load-
  bearing and not just a comment.
- Restore each mutation after confirming red.

## 7. The RTG core's reachability (rule 6)

A rare find in `metal_rich_ore` (already the "rare seam" tier, already narratively irregular
native-metal content) — 3% per block, framed as wreck debris fused into the seam when the ship
that put the player here broke apart on impact. Not a recipe: `CraftingTree`'s own `WorldSource`
entry for it, the same shape `pry_bar`'s own "salvaged from the wreck at the crash site" already
uses.

## 8. Phasing

Sim layer (`RadiationDose`) and `/astronima radiation` first — rule 13's honest first consumer.
Then `Shielding`, the RTG block, the Geiger counter, the `AtmosphereEvents`/`Chronics`/`Ailment`
wiring, then every datagen/reachability/lang site, then gametests. Verified by
`./gradlew compileJava compileTestJava test`; `runClient` remains the player's own check per rule
4, recorded in `PLAYTEST.md`.
