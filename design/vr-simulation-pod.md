# System Design — The VR Simulation Pod (v0.55's last line)

Status: **phase 1 built** — the pod block, the void dimension, creative-mode building inside it,
and the "an explosion resets you instead of killing you" safety net are in and tested where this
harness can test them (§6 is explicit about where it cannot). **Deferred, not built:** accelerated
time and the holographic blueprint export — §3 explains why each is a separate, harder phase
rather than a corner cut on this one.

PLAN.md's own line: *"Found in a wreck module: enter to build in a void dimension with free parts
and accelerated time; explosions reset instead of killing. Exports the build as a holographic
blueprint projected in the real world... This is how players learn H2-handling without losing
bases — and it doubles as our own integration-test playground."*

---

## 1. The gap, and why it needed a new dimension

Every hazard this mod teaches — LEL/UEL flammability, CO dose, nickel carbonyl, barotrauma — is
taught by consequence: get it wrong and something real happens to your air, your body, or your
base. That is the point (rule 7: instruments over invisible killers), but it means the *first*
time a player wires up a hydrogen loop or a carbonyl refiner, the practice run and the real run are
the same run. A mistake that would be a useful lesson in a training room is a lost base wall on the
one asteroid the player has.

The plan's own answer is a second place to be wrong in: a pod that sends the player somewhere
their mistakes cannot reach anything they own. That somewhere has to be `Level`-shaped — creative
flight, "explosions don't kill you," and a build that persists between visits are all things a
`Level` already knows how to do and nothing else in this codebase does — so this is a genuinely new
dimension, `astronima:vr_pod`, registered exactly the way `astronima:asteroid` already is
(`ModDimensions`, a `dimension_type` json, a `dimension` json). It is the second dimension this mod
has ever needed.

**Why not simulate it inside the asteroid instead** — a fenced-off room, a `/kill`-immune area?
Two real reasons it would not deliver what the plan promises. First, "free parts" means unlimited
materials, and a creative-mode pocket inside a survival world either leaks (a player carries
free materials back out through their inventory) or needs its own separate, fussier
inventory-swap machinery than a real dimension change, which already clears the player's world
context for free. Second, the asteroid is finite and already fully claimed by real worldgen and
by the player's own base — there is no "somewhere on the same rock" that is credibly separate from
what the player is trying not to risk.

## 2. Why this phase is VFX/magic tier, not real-science

Every other system in this mod earns its numbers from real chemistry or real physics (real molar
masses, a real Stefan-Boltzmann mirror ceiling, real Wen-Yu fluidization). The VR pod has no such
anchor to earn from — "a holographic training simulator on an asteroid" is science-fiction framing
for a game mechanic, not a real technology this project is modelling. Per the established
[[feedback-magic-can-invent-physics]] rule, that makes this pod's *mechanics* (how time behaves
inside it, what a death means inside it, how a blueprint gets out of it) an invented-but-consistent
system rather than something owing a citation — the real-science rigor stays where it has always
been, on the machines the pod exists to let players rehearse.

## 3. What is simplified, and said so (rule 8)

**Accelerated time is not built, and the honest reason is architectural, not laziness.** MC ticks
every loaded dimension once per server tick, in lockstep; there is no per-level tick-rate knob.
The only way to make one dimension's block entities and gas sim experience *more* ticks than real
time actually passed is to call that level's own tick machinery extra times inside a single server
tick — a hack this project's own gas/heat/wire systems were never written expecting, since every
one of them assumes "my `tick()` runs once per real server tick" as an invariant (`Atmosphere`'s
own per-tick diffusion step, `WireTicker`'s per-tick propagation, every `ProcessingBlockEntity`'s
`workRequired` counting). Forcing extra ticks into just the pod's level risks breaking that
invariant in ways that would be silent everywhere else it's assumed — the exact "promised but
unbuilt" trap ([[feedback-promised-but-unbuilt]]) if shipped half-working. It is real, future
work, not a corner cut here: it needs its own design pass once (and if) a safe multi-tick-per-level
mechanism exists.

**The holographic blueprint export is not built**, for a plainer reason: it is a second, separable
feature (capture a structure's blocks, serialize it, project ghost blocks at real-world
coordinates from a client renderer) with no dependency on the pod itself being safe to build in
— the pod is useful as a consequence-free sandbox with zero export capability, exactly as shipped.
Bundling it into this phase would have doubled the surface area of a phase that is already this
mod's first second-dimension feature, for a payoff (taking a build home) that is not what makes
the pod solve the H2-handling problem the plan opens with.

**The void has no starting platform.** The player arrives in creative mode, which means flight,
which means a floor is a convenience rather than a requirement — matching how every other
creative-mode void world (including vanilla's own) already works. Building the first block to
stand on is the same "free parts" promise as building anything else.

**Death is intercepted by dimension, not by damage type.** The plan's own line says "explosions
reset instead of killing," but gating the reset on `DamageSource` matching an explosion would
leave every *other* way to die in the sandbox — falling off a half-built platform while flying is
the one exception (creative flight has no fall damage; still, drowning in a self-placed lava
mistake is not) — still lethal in a room whose entire purpose is "you cannot lose anything here."
The real invariant worth keeping is "this level never actually kills you," not "only explosions are
forgiven," so §5 gates on `level.dimension() == ModDimensions.VR_LEVEL`, unconditionally.

**"Free parts" is granted by ability flags, not by switching the player to creative game mode —
a deliberate deviation from the obvious reading, made to close a real exploit.** Vanilla's own
`/gamemode` never touches inventory contents at all: a player who alt-tabs to creative, opens the
infinite item browser, grabs a stack of anything in the game, and switches back to survival keeps
it. Doing that automatically on pod entry/exit would turn "a safe place to rehearse" into "a free
item duplicator," which is a far worse bug than the one this phase exists to fix. So the pod
instead sets exactly three ability flags directly — `flying`, `mayfly` (still the field
`IPlayerExtension#mayFly()` actually reads, its deprecation notwithstanding — verified against
the decompiled source, rule 2), and `instabuild` — and leaves the player's real `GameType`
untouched. `instabuild` gives free, uncounted placement and instant breaking of whatever the
player already carries at least one of; it does **not** open the creative item browser, which is
gated on game mode rather than on this flag, so nothing can be conjured that was not already in
the player's inventory. A player who wants to rehearse a specific build brings one of each part and
places as many as the layout needs, at zero cost and with nothing to lose — which is the real
promise ("learn H2-handling without losing bases") delivered without a duplication hole.

## 4. What is not simplified

**The safety net is unconditional and always in effect inside the pod**, not a toggle, a timed
grace period, or a per-player setting — the whole promise is "you cannot lose your progress here,"
and a version with an escape hatch is a version where a player learns the hard way that a corner
case still kills them. It is deliberately *not* blanket invulnerability, either: the plan's own
wording is "explosions reset ... instead of killing," which promises that something happens (real
damage, real knockback, the actual feedback a bad setup gives) short of the one outcome — death —
that would cost the player anything. Making the whole level damage-immune would remove exactly the
feedback a rehearsal is for.

**Return state is exact.** The player's real dimension, exact position, exact yaw/pitch, and
whatever flight/instabuild abilities they already had before the pod touched them are all saved on
entry and restored on exit — not "sent to your bed" or "sent to world spawn," which would make the
pod a one-way trip for anyone who wasn't standing at spawn when they used it, and not "always
reset to walking," which would strip a legitimately-flying operator of their own ability on the way
out.

## 5. Threading

- `registry/ModDimensions.java`: `VR_LEVEL`, a second `ResourceKey<Level>` beside the existing
  `ASTEROID_LEVEL` — no new chunk-generator class needed, since a real void is exactly what
  vanilla's own `minecraft:flat` generator with an empty layer list already produces, paired with
  vanilla's own `minecraft:the_void` biome (both reused, not reinvented).
- `data/astronima/dimension_type/vr_pod.json`, `data/astronima/dimension/vr_pod.json`: full
  ambient light (a training sim has no reason to be dark), no skylight/weather, monster spawning
  hard-disabled — the sandbox does not get a hazard the plan never named.
- `vrpod/VrPodReturn.java`: a plain, Minecraft-light record (dimension id string, x/y/z, yaw,
  pitch, previous `GameType`) plus its own codec — the one piece of this phase worth a real unit
  test, since everything else here is Minecraft-API glue that the harness itself cannot exercise
  (§6).
- `registry/ModAttachments.java`: `VR_POD_RETURN`, an unsynced per-player attachment holding a
  nullable `VrPodReturn` — server-only, the same shape as every other "state nobody but the server
  needs to act on" attachment already in that file.
- `block/VrSimulationPodBlock.java`: a plain `Block` (no block entity — there is no per-instance
  state to remember, the same reasoning `TelescopeBlock`'s own doc gives for its interaction
  design). Right-click is symmetric, judged purely by which level the player is standing in: if it
  is `VR_LEVEL`, restore `VR_POD_RETURN` (position and abilities) and clear it; otherwise save the
  return state, teleport to the void's fixed spawn point, and grant `flying`/`mayfly`/`instabuild`
  (§3). The same block type serves as both the way in and the way out — a player who wants back out
  places one from their own carried stock once inside, the same "free parts" mechanic as anything
  else they build there. Entry also checks the player's inventory for an existing pod item and
  grants exactly one, once, the first time it finds none — a player who found a single pod and
  never carried a spare would otherwise have no way to place an exit, since `instabuild` (unlike
  creative) still requires actually owning at least one of an item to place it at all. The check
  runs on entry, not every visit, so it can never hand out a second free one to a player who
  already owns the one it gave them (or one they crafted themselves) — a real, crafted item stays a
  real, crafted item.
- `vrpod/VrPodSafety.java`: `@EventBusSubscriber`, one `@SubscribeEvent` handler on
  `LivingDeathEvent` gated on `event.getEntity().level().dimension() == ModDimensions.VR_LEVEL` —
  cancels the event, heals and extinguishes the entity, and teleports it back to the void spawn
  point.
- The ordinary new-block checklist (`reference-adding-a-processing-machine.md`'s own list, minus
  the parts that only apply to a `ProcessingBlockEntity`): registry, creative tab, model/loot/tag
  datagen, `CraftingTree` recipe + usage note, `NoDeadEndsTest` (terminal — a placed device, used
  by interaction, not consumed further), texture, EN + RU lang.
- `command/AstronimaCommand.java`: `/astronima vrpod enter` / `/astronima vrpod exit` — the debug
  command every mechanic in this mod ships with, and here it doubles as the only way this session
  can exercise the teleport end to end without a real client (§6).

## 6. Test plan, and its real limit (rule 12)

1. **The death-interception guard only fires inside the pod** — a structural, source-level test
   (the same shape as `ControlWiringTest`/`ReadoutWiringTest`) asserting `VrPodSafety`'s handler
   body actually checks `ModDimensions.VR_LEVEL` before doing anything, so this can never silently
   start forgiving death in the real game.

**`VrPodReturn` itself is not independently unit-tested, and that is not an oversight.** It carries
no logic of its own — no computed field, no derived value, nothing a bug could hide inside — so a
"does the record hold what it was given" test would exercise nothing beyond what the compiler
already guarantees. The one thing worth guarding, whether its Mojang `Codec` in `ModAttachments`
pairs every field with the right getter, cannot be checked by a plain JUnit test in this project at
all: `com.mojang.serialization` is not on that classpath (confirmed empty — no existing test in
`src/test/java` imports it), the same gap `ModAttachments.RESEARCH_CODEC`'s own doc comment already
named ("the plain JUnit runner cannot load this class... rule 14 moves the assertion rather than
dropping it"). What actually guards against a transposed field here is the codec's own shape: each
line pairs a named `fieldOf("x")` with an explicit `forGetter(VrPodReturn::x)`, so a mis-wire would
have to be a getter reference that visibly does not match the string beside it — a copy-paste bug
visible on inspection, not a silent behavioural one a round-trip test would be needed to catch.

**What this harness genuinely cannot test, and why (matching
[[reference-gametest-harness-limits]] exactly):** a gametest player cannot take real damage
(`hurtServer` needs a real `ServerPlayer`; the harness's own player-construction helpers are
either not a `ServerPlayer` at all or throw on the Curios sync payload), and this project has no
precedent for a gametest that moves a player across two different registered dimensions and
asserts on the result — every existing gametest runs entirely inside its own single test level. So
the two things that matter most about this phase — "does right-clicking the pod actually move you
to the void and back," and "does dying in there actually not kill you" — are verified by the debug
command and a manual playtest (`PLAYTEST.md`), not by an automated end-to-end test. This is the
documented shape of the gap, not a silent one: rule 14's own remedy ("record the gap at both ends")
applied to a case the project has not hit before.

## 7. Mutation record

`VrPodSafety`'s dimension check: mutated `==` to `!=` — every existing test still passed, because
nothing exercised the handler at all (it cannot be gametested per §6). This is the honest reason
the structural guard test in item 2 above exists: it is what actually catches that mutation, by
reading the source rather than running the event.
