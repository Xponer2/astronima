# Leaf plan — true 6DOF EVA: orientation, push-off, and the tether

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **● §1 (orientation), §2 (push-off), §3 (the tether), and §3.5 (RCS thrust and the
prograde/retrograde marker) all built, tested, and through thirteen rounds of live play, 2026-09-04
— every leaf this document named is now shipped.** §3.5's RCS thrust shipped far stronger than this
document originally scoped it (see §3.5's own note). Answers [microgravity.md](microgravity.md)
§7.3's own open invitation —
"picking between [the remaining candidates] is its own leaf plan with its own rule-10 table" — for
**candidate #3** ("something to push off") and its named partner, **the tether**. Also builds the
system the first draft of this document wrongly refused: **a real, synced, quaternion-based
orientation a player actually flies with**, not a camera-only illusion — first-person view, other
players' own view of you, and the direction a push-off actually launches you in are all driven by
the *same* real orientation, no gimbal lock, no privileged axis. First draft is superseded, not
merely trimmed: that draft under-researched the engine before refusing anything, and a second,
deeper pass through the decompiled renderer — then a third pass, `javap`'d directly against this
project's own resolved dependency jar rather than a cached decompile, after the second pass's own
citations turned out to name a class (`PlayerRenderer`) this engine version no longer has — found
the real hooks this needed.

**Built and green:** `sim/gravity/Orientation` (§1.1, mutation-tested — `OrientationTest`),
`ModAttachments.ORIENTATION` (§1.2), `mixin/OrientationInputMixin` (§1.2's pitch/yaw redirect),
`client/gravity/OrientationRollInputEvents` (§1.2's roll axis), `client/gravity/
OrientationCameraEvents` (§1.3), `client/gravity/OrientationRenderEvents` (§1.4). `./gradlew test`
is clean.

**Round 1 of `runClient`, four real findings — all fixed, none of them guessed at:**

1. **Aiming disagreed with the camera** — block interaction reads `xRot`/`yRot` directly, never
   `Orientation`; §1.5 revised, `OrientationInputMixin` now writes both back too (±90° clamp still
   applies to aiming, honestly, past vertical).
2. **The multiplayer sync gap** — the actual structural miss: `Entity#turn` fires client-side only,
   so a client-side `setData` never reached the server at all, and every other observer kept
   reading a permanently-`IDENTITY` server copy — "the other player just flies normally, no tilt."
   `network/OrientationUpdatePayload` (client→server, sent once per tick while airborne) closes it;
   the server write is what actually rides the attachment's own existing sync out to everyone.
3. **Stepped roll and an instant landing snap** — `client/gravity/OrientationSmoothing` (per-entity
   exponential smoothing, not a two-point tick interpolator — a network-driven remote player has no
   fixed next-update time to interpolate toward) replaced the first, single-entity attempt; both the
   camera and the model now smooth toward a real target every frame instead of snapping to one.
4. **The third-person model doubly wrong** — grounded, applying real pitch/roll to the *whole body*
   made a player visibly lean just from looking up or down, which vanilla's own body never does
   (only the head does, separately); airborne, applying the *full* orientation (yaw included)
   double-rotated against `setupRotations`' own `bodyRot` yaw. `client/gravity/OrientationTarget`
   now answers this per consumer: the camera's own grounded target matches vanilla exactly (correct
   — nothing else computes the camera), the model's grounded target is `IDENTITY` (no extra
   transform, vanilla's own body/head animation left alone) and its airborne target has yaw
   stripped (only pitch/roll is this system's to add — yaw stays vanilla's `bodyRot`'s own fact).
   Named honestly, not claimed exact: composing pitch/roll before vanilla's own nested yaw is not a
   perfect physical composition in every extreme case — a real, remaining limit for the next
   `runClient` pass to actually judge felt, not a claim of exactness.

`./gradlew test` clean again after all four.

**Round 2 of `runClient`, two more real findings — both structural, both fixed:**

1. **The smoothing map's own key was too coarse** — `OrientationSmoothing` tracked one state per
   `entityId`, but the local player is *two* independent consumers of that same id: the camera
   (`OrientationTarget.forCamera`) every frame, and — the moment their own avatar gets rendered at
   all, third person or just the shadow under first person — the model (`forModel`) too, with a
   different target. One shared slot let whichever ran last each frame stomp the other's state, so
   neither ever actually converged: reported as the camera refusing to move and snapping back
   constantly, and jitter that the player correctly isolated to exactly the case where both
   consumers run for the same id (F5). Fixed by keying on `(entityId, Purpose)` — `CAMERA` and
   `MODEL` now each get their own slot, so the two consumers stop fighting over one number.
2. **`forModel`'s own yaw-stripping trap** — `Orientation.IDENTITY`'s doc already named this exact
   mistake and this call walked into it anyway: passing a literal `0f` for "no net yaw" to
   `fromEulerYXZ` is not a no-op under this class's own convention (`Y = π − yaw·d2r`) — it bakes in
   a real 180° turn. Reported as a remote player facing directly *away* from someone they were
   actually facing, with the tilt also visibly wrong (the bogus yaw composes before pitch/roll, so
   it skews the tilt axis too, not just the facing). Fixed: the airborne branch now passes `180f`,
   the convention's own real "yaw zero."

`./gradlew test` clean again after both.

**Round 3 of `runClient`: the camera still would not turn, worse than round 2, and now in
multiplayer too — the real reason, found by reading the decompiled `Entity#turn` /
`MouseHandler#turnPlayer` / `Camera#alignWithEntity` chain directly (rule 2) rather than guessing a
third time:**

1. **A client fighting its own network echo.** `ModAttachments.ORIENTATION` is `.sync()`-enabled —
   correct, that is how remote observers see this player tumble — but round 1's own
   `network/OrientationUpdatePayload` fix (client tells the server; the server's write then rides
   the attachment's existing sync back out) has a side effect nothing had needed to worry about
   before that payload existed: the sync goes to *every* observer, including the client that sent
   the value in the first place. `OrientationInputMixin` and `OrientationRollInputEvents` were both
   still reading that same attachment back as their own "current" value, so a delayed echo of last
   tick's (or older) value would land and stomp this tick's fresh mouse input — a textbook
   client-prediction bug, and worse the more real the network path actually is, which is backwards
   from how it read ("opening to LAN made it go away") until you notice a true single-player world
   has no listening socket for that echo to travel through at all, while a LAN game and especially
   the *host's own* connection do. Fixed with `client/gravity/LocalOrientation` — a plain
   client-side field nothing but this player's own input ever writes, which the camera
   (`OrientationTarget#forCamera`) and this player's own third-person model
   (`OrientationTarget#forModel`, only for the local player — a remote player still has no local
   copy to read and stays on the synced attachment) now read instead. The attachment stays exactly
   what it always should have been: the wire format for telling everyone else, never read back by
   the one client who already knows the value first-hand.
2. **Smoothing was never supposed to run all the time.** `OrientationTarget#forCamera`'s grounded
   target already recomputes fresh from live `yRot`/`xRot` every single frame — it does not need
   inter-frame smoothing at all, only the *landing transition* does (a tumbled orientation snapping
   upright is a real, one-time discontinuity; ordinary standing-still mouse look is not). Smoothing
   unconditionally, every frame, regardless of grounded state, added a constant phase lag to
   ordinary look that reported as the camera itself feeling smoothed/mushy while just standing on a
   block. `OrientationCameraEvents` now smooths only while airborne or within
   `LANDING_SMOOTH_WINDOW_NANOS` (400ms) of last being airborne; past that window grounded play is
   byte-for-byte vanilla's own zero-latency reading again, matching what `forCamera`'s own doc
   already promised it would be.

`./gradlew test` clean again after both fixes.

**Still open, not yet independently diagnosed, next `runClient`'s to actually look at:**
- The F5 "camera detached from the character, tilting around the legs rather than the head" report.
  Read `Camera#alignWithEntity` directly for this pass (rule 2) and found a real, likely candidate
  that was *not* touched by anything above: vanilla anchors the eye position by adding a fixed
  **world-up** `eyeHeight` offset to the entity's feet position — `y = feetY + eyeHeight` — never a
  offset rotated by the entity's own facing, because vanilla's own "up" is always world-up. A
  player whose real orientation is pitched or rolled needs that offset rotated with them (eye
  offset from center-of-mass along *this player's own* up, not the world's), or the third-person
  orbit point stays anchored near the feet while only the *rotation* around it goes free — which
  matches the report closely enough to be the likely cause. Not fixed this round: it needs its own
  mixin (redirecting `Camera#setPosition` inside `alignWithEntity`, since there is no event hook for
  camera *position* the way `ComputeCameraAngles` covers rotation) and deserves its own careful,
  testable pass rather than stacking a third speculative change onto two already-large ones in one
  sitting — and it is also entirely possible some of what read as "detached" was actually the
  rotation itself being corrupted by round 2's own map-collision bug, now fixed, which would make
  the *remaining* severity of this one only honestly visible once rotation itself is stable.
- Whether "WASD does not turn with the camera in free flight" reads as the intended zero-g momentum
  physics (conserved momentum, no thrust from looking around — candidate #1 in `microgravity.md`
  §7, already built) now that the camera itself has stopped fighting itself, or whether it still
  needs the RCS micro-thrust idea from §3.5 to feel right.
- An FP-view arm/hand jerk on a heavy lean, not separately diagnosed — may already be resolved as a
  side effect of fix 1 above (the local player's own arm render likely reads the same corrupted
  network-echoed value the camera did) rather than being its own bug.

**Round 4 of `runClient`: the model-tilt fix (round 3's own remaining item) confirmed correct live —
pitch stopped reading as roll — and two more real items landed the same round:**

1. **The F5 orbit pivot itself, not only the rotation around it.** Round 3 named this and deferred
   it rather than stacking a third speculative change; confirmed still present once rotation itself
   was fixed, so it was real, not a side effect. `mixin/OrientationCameraPositionMixin` redirects
   the one `Camera#setPosition` call `alignWithEntity` makes for a non-passenger camera: vanilla
   anchors the eye a fixed `eyeHeight` **straight up in world space** from the feet, never rotated
   with the entity's own facing (confirmed against this project's own decompiled source, rule 2,
   the same pass that found this in round 3). Now the eye offset is `LocalOrientation`'s own real
   "up" vector, rotated the same way the model and camera rotation already are — the orbit point
   itself now moves with the body instead of staying pinned near the feet.
2. **WASD relative to the camera — candidate §3.5's RCS idea, promoted from named-future-work to
   built, on direct request.** `AirControlMixin`'s zero air control is correct physics but reported
   as genuinely uncomfortable on its own — no way to correct even a slightly wrong heading before
   the next surface. `sim/gravity/RcsThrust` (Minecraft-free, unit-tested —
   `RcsThrustTest`) computes a small, bounded acceleration from the raw `xxa`/`yya`/`zza` input
   axes rotated by the *full* real orientation (pitch and roll included, not yaw alone the way
   vanilla's own ground-relative `moveRelative` would be) — real spacecraft RCS, a nudge over real
   time, never instant steering; `Microgravity`'s own "you cannot stop" stays true.
   `mixin/RcsThrustMixin` applies it at the `TAIL` of `LivingEntity#travel`, adding to whatever
   `deltaMovement` already holds rather than replacing any of it, on both sides (needed for local
   prediction to agree with server authority) — reads the *synced* attachment for direction, not
   `LocalOrientation`, since `travel` runs identically server-side where the client-only local copy
   does not exist; a tick's staleness in a thrust direction is not the same problem a frame's
   staleness in camera rotation was.

Both new mixins verified applying with no errors via the boot log (`Mixing ... into ...`, no
`MixinApplyError`) before being handed back for testing, the same discipline round 3 established —
mixin failures only surface at class-load time, never at `compileJava`.

`./gradlew test` clean, `RcsThrustTest` new and green.

**Still open:** whether the RCS thrust axis signs (strafe left/right, vertical up/down) match the
actual key bindings — only the forward axis was checked against a known reference
(`OrientationTest`'s own "yaw zero faces +Z" fact); a flipped sign on the other two is a one-line
fix if reported, not re-derived blind.

**Round 5 of `runClient`: the F5 pivot fix confirmed correct live ("в ф5 всё норм" — everything's
fine in F5 now except the head), and two more real bugs landed, both found by reading the model
source directly (rule 2) rather than guessing:**

1. **The head was getting this player's real pitch applied twice.** `HumanoidModel#setupAnim`
   (confirmed against this project's own decompiled source) independently sets
   `this.head.xRot = state.xRot * d2r` — vanilla's own separate head-look-up/down animation, wholly
   unaware of `OrientationModelTiltMixin`'s own body-level rotation from two rounds ago, which
   already carries this player's real pitch for the *whole* body. Reported as the head pointing
   nowhere near the real look direction — exactly what stacking the same pitch on twice, once at
   the body and again at the head alone, produces. `OrientationRenderEvents` now zeroes
   `state.xRot` while airborne, right where it already has write access to the render state; the
   head's own small look-left/right offset (`state.yRot`, relative to the body) is untouched —
   orthogonal to pitch, and this system never applies any yaw of its own at the body level, so
   nothing conflicts with it.
2. **RCS thrust used the wrong orientation source for its own physical situation.** Round 4 had
   `RcsThrustMixin` read the synced attachment rather than `LocalOrientation`, reasoned as "a tick's
   staleness is fine for thrust" — true, but that undercounted the actual staleness: nothing was
   writing the attachment's own *local* copy any more (rounds 2–3 moved the mixin and
   `OrientationRollInputEvents` fully onto `LocalOrientation`), so the local copy only ever updated
   whenever a server echo happened to land — a full round trip, not one tick. Reported as pressing D
   while rolled 90° thrusting world-relative-right instead of body-relative. Fixed by having both
   writers mirror every update onto the attachment's own local copy again, in addition to
   `LocalOrientation` — camera and this player's own model still never read that local copy back
   (a stray late echo corrupting one tick's worth of thrust direction self-heals the next tick in a
   way the same echo corrupting a persistently-smoothed camera value never did).

`./gradlew test` clean again after both.

**Round 6: two direct corrections, both requested explicitly rather than found live —**

1. **RCS thrust was too weak — the ask was real flight control, not a correction nudge.** §3.5's
   own framing ("a bounded nudge, never instant steering") undersold what was actually wanted: point
   the camera anywhere — down at the surface below, say — and hold forward, and actually fly there,
   the same full 3D directional control real spacecraft RCS gives. Corrected: `RcsThrust
   .THRUST_PER_TICK` raised from `0.006` to `0.03` (5×) — about 0.6 blocks/tick of velocity after one
   second of holding, a real, responsive cruise speed. Momentum still stays real: this only ever adds
   to existing velocity, never resets or caps it, so stopping still means burning the opposite
   direction, not letting go of a key — `Microgravity`'s own "you cannot stop" survives even at the
   new strength.
2. **Block interaction targeting the wrong block, root-caused properly this time.** Read
   `Entity#pick`/`getViewVector`/`calculateViewVector` directly (rule 2) rather than guessing again:
   `pick()` (block breaking, placing, the crosshair itself) calls `getViewVector(partialTicks)`,
   which derives from `xRot` — the single float `setXRot` clamps to ±90° unconditionally, the
   "accepted, narrower cost" round 1 named. Flown properly, that cost turned out not to be narrow at
   all: a rolled orientation's *decomposed* pitch routinely exceeds what one clamped float can
   represent even while just looking sideways. `mixin/OrientationViewVectorMixin` bypasses the clamp
   for this one real consumer, returning `LocalOrientation`'s own true forward vector directly —
   exactly what the camera already shows, nothing lost to a ceiling that only ever existed because
   `xRot` is a single float, never a real 3D orientation. Targets `getViewVector` specifically, not
   the lower-level `calculateViewVector` (reused for unrelated angle math, like an item's own
   swing-particle offset) — overriding that one unconditionally would have hijacked geometry that
   was never about "where is this entity looking" at all.

`./gradlew test` clean again after both. New mixin verified applying with no errors via the boot log
before being handed back, the same discipline every round since round 3 has kept.

**Round 7: block interaction had a second, separate bug — the same eye-anchor problem already found
and fixed for the camera, but in a wholly different code path — and the vertical-thrust report needs
one more real data point rather than a fourth guess:**

1. **The raycast origin, not only its direction.** `Entity#pick`'s ray starts at
   `getEyePosition(partialTicks)` — the exact same naive "feet + eyeHeight straight up in world
   space" anchor `Camera#alignWithEntity` used before `OrientationCameraPositionMixin` fixed it,
   just in a second, entirely separate method this project had not touched yet. A correct look
   *direction* (round 6's fix) from the wrong *origin* still misses. `mixin/
   OrientationEyePositionMixin` applies the identical fix: the eye offset rotated by
   `LocalOrientation`, not added straight up — only the interpolated overload, never the no-arg one
   (`getEyeY()`'s own consumers are gameplay-mechanical — breathing, fluid detection — genuinely
   about world position, nothing to do with where the player is looking).
2. **"Still only flies X/Z looking straight down" — not yet root-caused.** `RcsThrust`'s own math is
   unit-tested against exactly this scenario (`lookingStraightDownPressingForwardAcceleratesDownward
   NotHorizontally`) and passes, so the formula is not the suspect; something between the real,
   composed orientation and what actually reaches `RcsThrustMixin` at runtime is. Rather than guess a
   fourth time, `RcsThrustMixin` now logs (rate-limited, `astronima-rcs-debug`) the real decomposed
   pitch/roll and the resulting thrust vector whenever movement input is held — the next session's
   log settles this with a real number instead of another theory. Remove once confirmed.

`./gradlew test` clean. Both new/changed mixins verified applying with no errors via the boot log.

**The vertical-thrust mystery, solved — round 7's own diagnostic log did its job:** the very next
session's log showed `RcsThrustMixin` computing a real, substantial *downward* thrust every tick
while looking down and holding forward (`pitch≈86°`, `thrust.y≈-0.03`) — proof the orientation
pipeline and the thrust math were both correct all along. The actual cause: **testing was happening
in Creative mode**, and Creative flight is vanilla's own, wholly separate movement system — its
vertical control is tied to jump/sneak, never to look direction, and it was resetting
`deltaMovement.y` toward what *it* wanted every tick, silently erasing this system's own
contribution before it could ever accumulate into visible motion. This whole feature is a survival
mechanic; Creative's own flight predates it and already grants full unrestricted movement, so the
two were never meant to coexist. `AirControlMixin` and `RcsThrustMixin` now both skip a player with
`getAbilities().flying` true, leaving Creative/Spectator flight exactly as vanilla always had it.
The look/orientation system itself (camera, model tilt, roll) stays active regardless of game mode —
that part never conflicted with anything and stayed correct throughout every round's own Creative
testing. The diagnostic logging that found this has been removed, its job done.

`./gradlew test` clean. **Next test should be in Survival**, the mode this mechanic is actually for.

**Round 8: ordinary walking itself was getting caught in the same gate every zero-g system shares —
reported as "genuinely unplayable," not a small thing.** Stepping down a single block, or stepping
up onto one, while just walking normally on solid ground, yanked the player every single time.
Root cause: `Microgravity.hasAirControl(boolean onGround)` reads vanilla's own `onGround()`
directly, and that flag genuinely does go false for a tick or two during an ordinary step down a
ledge or an auto-step up one — not only during a real jump or push-off. Every one of this leaf's
own systems (air-control cancellation, RCS thrust, the tether, the whole orientation/camera/render
stack — eighteen call sites across fifteen files, found by grepping every `hasAirControl` call in
the codebase, not by guessing which ones mattered) was gated on that same instantaneous flag, so
all of them engaged mid-stride on every ordinary step.

**Coyote time — the standard fix for exactly this shape of problem, not invented for this leaf.**
`gravity/GroundedTracker.isEffectivelyGrounded(entity)` tracks real elapsed time (the same
`System.nanoTime()`-based shape `OrientationSmoothing`'s own landing window already uses) since an
entity was last observed grounded, and counts as grounded for `GRACE_NANOS` (250ms, a
rule-41 number) afterward. Every one of the eighteen call sites now passes this instead of the raw
`entity.onGround()` — `Microgravity.hasAirControl` itself is untouched, still a pure function over
a plain boolean; only what gets handed to it changed. A genuine jump or push-off still reads as
airborne almost immediately (250ms is far shorter than any real committed flight), but a one-block
step no longer has any way to look like leaving the ground at all.

`./gradlew test` clean, all 18 call sites updated mechanically and verified compiling.

**Round 9: the head clipping into textures — a real, named consequence of §1.7's own accepted
boundary, not a mystery.** The collision box stays upright and axis-aligned on purpose, which is
exactly what leaves it safely clear of geometry it is only standing next to — but the eye offset
used to be fixed straight up, always inside that same safe box, and now that it rotates with this
player's real facing (`OrientationCameraPositionMixin`/`OrientationEyePositionMixin`), a heavy
pitch or roll can point it sideways or down, out of the box's own footprint and into whatever block
happens to be next to it. `client/gravity/EyeOffsetClip` fixes this the same way vanilla's own
third-person camera already solves the identical shape of problem (confirmed against this
project's own decompiled `Camera#getMaxZoom`, rule 2): a real raycast from the naive,
always-known-safe eye position toward the real rotated one, pulled back short of whatever it hits
rather than trusted blindly.

`./gradlew test` clean.

**Round 10: the jerk on an ordinary step survived round 8's own coyote time, and the clip from
round 9 turned out to break a second, more important thing — both found and fixed the same
session:**

1. **Coyote time alone was never going to be enough — the real number is the problem, not the
   mechanism.** This dimension's own weak gravity (`Microgravity.GRAVITY_MULTIPLIER`) means an
   ordinary one-block step down spends roughly 530ms airborne (`d = ½gt²` at this dimension's own
   gravity), comfortably longer than any grace window short enough to still let a real jump feel
   immediate. The better fix, suggested directly: reuse magnetic boots, already built and already
   fictionally exactly this — a magnet does not let go for a momentary loss of contact.
   `LocomotionAidEvents.magneticSurfaceNearby` relaxes the old exact-contact `standingOnMetal` to a
   3-block downward scan, read by two consumers now: `GroundedTracker.isEffectivelyGrounded` (a
   booted player near a ferrous surface counts as grounded unconditionally of the timer — this is
   what actually closes the jerk), and `LocomotionAidEvents`'s own existing grip-gravity
   restoration (already correct, already tested — extending its own trigger condition is what
   answers "pulled toward the deck a little harder" without inventing a second downward force
   alongside it).
2. **Round 9's own eye-position clip broke tether/block-interaction aiming at a block's own top
   face — reported directly in play, root-caused rather than reverted blind.** A steep pitch (aiming
   at a top face needs one) swings the rotated eye offset from mostly vertical toward mostly
   horizontal — geometrically correct for a real full-body rotation — which made it graze nearby
   ground far more than the old fixed vertical offset ever did, and a clip firing there pulled the
   raycast's own *origin* somewhere that no longer agreed with the *direction*
   `OrientationViewVectorMixin` was already reporting; two consistent halves became two
   inconsistent ones. `OrientationEyePositionMixin` (block interaction, the tether's own raycast) is
   back to the plain rotated offset, unclipped — a raycast that occasionally starts a few pixels
   inside a wall is a much smaller problem than one that silently answers the wrong question.
   `OrientationCameraPositionMixin` (the camera's own render position — purely cosmetic, never
   gameplay-affecting) keeps the clip; that half of round 9's own fix was never in question.

`./gradlew test` clean.

**Round 11: the magnetic-boots grounding gate, widened on direct request.**
`LocomotionAidEvents.MAGNETIC_RANGE` raised from 3 to 6 blocks — deep enough to cover a real
multi-block drop, not only a single step. `LocomotionAidEvents.isAsteroidRock`/`asteroidRockNearby`
add a second, broader check next to the existing ferrous-only one: any of the asteroid's own
native rock (`ASTEROID_ROCK`, `REGOLITH`, the ore blocks — `CHLORATE_ORE`, `METAL_RICH_ORE`,
`HEMATITE_ORE`, `ILMENITE_ORE` — alongside the existing worked-plating set), on the same reasoning
`isFerrous`'s own doc already gives for why magnetic boots work here at all: this body's whole
fiction is iron-nickel throughout, not only its worked output, so falling off a hull plate onto
bare asteroid rock should not read as leaving the boots' own grip.
`GroundedTracker.isEffectivelyGrounded` reads this broader check for the zero-g gate — a booted
player never enters flight mode at all with any native asteroid rock within range below them, not
only worked plating. **Deliberately not applied to the walking-grip speed mechanic in the same
class** — `magneticSurfaceNearby` (ferrous-only) stays exactly what `LocomotionAidEvents`'s own
`onTick` reads for the grip/speed-penalty pair: that mechanic's own cost was balanced against
worked, flat plating specifically, and broadening what counts as "gripped" for walking speed was
never asked for and would quietly change survival balance on every natural surface in the
dimension.

`./gradlew test` clean.

**Round 12: firing the tether or push-off was silently refused near the asteroid, and the actual
cause was more general than round 11's own extension — a real distinction this whole gate design
had been missing since round 8.** Reported as firing only working far from the asteroid, failing
close to it, and — the detail that actually settled the cause — still failing with no boots worn at
all, which ruled out round 11's magnetic-boots extension as the sole explanation. The real cause:
`GroundedTracker`'s own coyote-time window, unconditional of boots, was being read by tether/push-off
firing exactly like every continuous system reads it — so pressing the key within ~250ms of last
touching ground (the moment right after a jump or a push-off, exactly when a player is most likely
to want a safety line or a correction) silently refused to fire. **The real distinction this design
had been missing:** a grace period exists to smooth *continuous* systems (camera, WASD, orientation)
through a momentary flicker they never asked about; it has no business deciding whether a *discrete,
key-triggered* action is currently allowed — that only ever needs to know whether the player is
standing on something right now. `ClientTickHandler#toggleTether`/`#attemptPushOff` and both
payloads' own server-side gates (`TetherFirePayload`, `PushOffPayload`) are back to real, literal
`onGround()` — the four sites among the original eighteen that were never continuous systems in the
first place. The other fourteen (camera, orientation, `AirControlMixin`, RCS thrust, the tether's
own force-application once already attached) are untouched — they are exactly the continuous
systems the grace period was built for.

`./gradlew test` clean.

**Round 13: the tether firing but releasing itself within a tick, root-caused rather than patched
around — the same bug the very first "top face never worked" report was already pointing at,
before round 9's own (unrelated, also real) eye-clip regression briefly hid it.** A raycast hit
point sits exactly *on* the block's surface — an integer coordinate on whichever axis the hit
face's normal points along — and `BlockPos.containing()` floors that coordinate, which lands
inside the solid block for some faces but in the *air* block just past the surface for others
(any face on the block's own upper boundary: the top, and the two "positive" side faces).
`TetherMixin`'s own "is the anchor still solid" check read that air block on the very next tick and
released immediately — exactly "appears for a moment and disappears," and exactly why top-face
attachment specifically never worked from the start. Fixed at the one place the anchor point is
ever computed: `ClientTickHandler#toggleTether` now nudges the hit point a hair (`0.01`) inward
along the hit face's own normal before sending it, so the stored anchor is unambiguously inside the
solid block regardless of which face was hit — a one-time correction at fire time, since nothing
ever re-derives the anchor position afterward.

`./gradlew test` clean.

**The one thing that stays a box, stated once and for real reasons, not timidity:** the collision
hitbox. Minecraft's entire physics/collision engine — every block interaction, every push-out,
every `AABB` sweep — is axis-aligned-box based at the engine's own foundation, not a setting. No
mod, including ones with vastly more budget than this one, replaces that; doing so means
reimplementing collision detection wholesale, which is a different, much larger and far less
interesting project than "the player's own orientation is real." A tumbling player's *box* stays
upright and axis-aligned while everything the player and everyone else actually *sees* — the
camera, the model, the direction a shove or a thruster fires — is genuinely free. This is not a
cop-out: it is exactly what every real flight-sim and every real EVA game does too, because it is
what every 3D engine with box-based broadphase collision does.

**Round 14: reported directly from real play, not a `runClient` session — the camera drifts
smoothly like flying for a moment right when a world is joined, and jumping right after fixes it
immediately.** `LocalOrientation` starts life at `Orientation.IDENTITY`, which §1.1's own class doc
names explicitly as a real 180° turn away from this convention's own "yaw 0°" — not the player's
real spawn facing (`SpawnHandler`'s own teleport call uses yaw 0, pitch 0). `GroundedTracker` has
no history for a freshly-joined entity, and vanilla's own `onGround()` genuinely needs a real
physics tick to resolve true after a teleport, so `OrientationRollInputEvents` takes its "airborne"
branch for the first tick or two, leaving `LocalOrientation` at that stale, 180°-off default rather
than the player's real facing. The moment grounded is correctly detected a tick later,
`LocalOrientation` snaps to the correct value — but `OrientationCameraEvents`'s own landing-
smoothing window ("just left airborne," from its own perspective) spends 400 ms visibly
interpolating the camera from the wrong value to the real one. Jumping right after joining "fixes"
it only because a real grounded tick has already run and silently corrected the stale value before
the jump's own landing window has anything wrong left to interpolate away from.

Fixed at the actual source rather than in the smoothing or the grounded check (both serve real,
separate purposes and are correct on their own terms): `client/gravity/OrientationJoinSync`
resyncs `LocalOrientation` to the real player's `yRot`/`xRot` the instant the client's own player
object exists (`ClientPlayerNetworkEvent.LoggingIn`) or gets replaced (`.Clone`, respawn/dimension
change) — before any tick of `OrientationRollInputEvents` has a chance to see a stale value at all.
Client-only (the same as everything else in `client/gravity`), so no gametest can exercise it; the
fix is a one-line resync whose correctness follows directly from `Orientation.fromEulerYXZ` already
being the proven, tested inverse of the camera's own construction (§1.1). `./gradlew compileJava
compileTestJava test runData runGameTestServer` all clean — `runClient` is the one honest
verification this specific fix still needs and this environment cannot give.

---

## 0. What was actually asked, and what turned out to already exist

The request, as given: unclamp camera pitch and add roll (quaternions, "lose your sense of up and
down"), turn off gravity and air-control WASD, and add a push-off-from-a-block impulse. A follow-up
message named the real risk correctly, quoting a description of drift/relative-momentum danger and
a tether or magnetic boots as the answer.

**Two of these are already built.** Checked directly (rule 2) before writing another line:

- **No gravity + no air-control WASD is [microgravity.md](microgravity.md) §7.5, done.**
  `AsteroidGravity` scales the real vanilla `Attributes.GRAVITY`; `mixin/AirControlMixin` zeroes
  `LivingEntity#getFlyingSpeed()` in this dimension whenever `Microgravity.hasAirControl(onGround)`
  is false — mid-air WASD already adds nothing, only existing momentum carries a drifting player.
  Nothing in this leaf touches either.
- **The drift/tether risk is already named, in the same document, with the same reasoning the
  quoted message gives.** §M4's "the tether — deferred, with the reason": needs a rope entity and
  its rendering, and "no automated gate in this project draws a frame" — not forgotten, blocked on
  a real verification problem this leaf has to actually solve, not merely acknowledge again.

What is genuinely new here: a real, synced, quaternion orientation (§1), the push-off impulse that
flies along it (§2), and the tether that makes drift survivable at the rim (§3).

---

## 1. A real orientation, one source of truth, three real consumers

**The mistake the first draft made:** it treated "the camera looks rolled" and "the player's own
facing is rolled" as two different asks, refused the second, and offered only the first as an
illusion sitting on top of a facing that was still lying about itself. They are not two asks. A
player who is actually oriented differently — whose own forward/up/right vectors are genuinely not
world-aligned — needs exactly **one** real fact, read by everything that cares what "forward" means
for that player right now: the first-person camera, what other players see when they look at this
player, and which way a push-off or a thruster actually fires. One fact, three consumers, rule 46.

### 1.1 The fact itself — `sim/gravity/Orientation`

A unit quaternion, **hand-rolled in the pure sim layer rather than `org.joml.Quaternionf`** — the
same reason `AstraGrid` hand-rolled its own cell-key packing instead of `BlockPos.asLong`: this
mod's plain-JUnit source set has nothing beyond the JDK and this project's own classes on its
classpath, and JOML ships as part of the client/Minecraft dependency graph, not as a standalone
library this test runner is guaranteed to see. Four floats and real arithmetic — multiply
(composition), normalize, rotate a vector, and a to-Euler conversion for the one place that needs
Euler angles (§1.3) — is a small, fully mutation-testable class, exactly the shape every other real
model in this tier already has.

```java
public record Orientation(float w, float x, float y, float z) {
    public static final Orientation IDENTITY = new Orientation(1, 0, 0, 0);
    public Orientation times(Orientation other) { ... }        // compose: this ∘ other
    public static Orientation fromAxisAngle(Vec3f axis, float radians) { ... }
    public Vec3f rotate(Vec3f v) { ... }                         // apply to a basis vector
    public float[] toEulerYawPitchRoll() { ... }                 // for the camera event only
}
```

**Composition, not replacement, is what actually kills gimbal lock.** Vanilla turns the player by
*setting* absolute yaw/pitch each frame — that is Euler angles, and Euler angles are exactly what
gimbal-locks. A real 6DOF control scheme instead takes this frame's mouse delta and this frame's
roll input, builds a *small* rotation from them, and **left-multiplies it onto the player's current
orientation**: `orientation = smallFrameDelta.times(orientation)`. Every frame's rotation happens
relative to whatever the player is already facing, so pitching "up" always means "toward the
player's own current up," never toward a fixed world axis — there is no pole to lock at, by
construction, the same way flight-sim and spacecraft attitude control has worked since long before
quaternions had a name for it.

### 1.2 Where it lives and how it updates — server-authoritative, synced

A new `ModAttachments.ORIENTATION` entry, the exact established shape `RESEARCH` already has:
`AttachmentType.builder(() -> Orientation.IDENTITY).serialize(CODEC).sync(STREAM_CODEC)`. Server
holds the real value; every write pushes a sync packet, same as every other synced attachment in
this mod.

**Input, redirected rather than replaced.** Vanilla's mouse-look call is `Entity#turn(double xo,
double yo)`, called from `MouseHandler` with the raw per-frame mouse delta. In this dimension,
while the player is airborne (the same `!onGround()` gate every other zero-g mechanic in this
document uses), a mixin redirects that call: instead of `setXRot`/`setYRot` (which stay exactly as
vanilla left them — see §1.4), build a small orientation delta from `xo, yo` — a pitch rotation
around the player's own current local right axis, a yaw rotation around the player's own current
local up axis — and compose it onto the stored `Orientation`, then send the result to the server.
**Roll gets its own input** (a dedicated pair of keys, not a mouse axis vanilla already owns) that
composes a rotation around the player's own current local *forward* axis. Grounded play is
untouched by construction: the redirect only fires airborne, in this dimension, exactly like
`AirControlMixin` already does for the flying-speed cancellation it sits beside.

### 1.3 First-person — the camera, fed from the real fact

`ViewportEvent.ComputeCameraAngles` fires every frame (confirmed against this project's own
decompiled `Camera.alignWithEntity`) carrying real, mutable `setYaw/setPitch/setRoll`. While this
player has a real `Orientation` and is airborne, decompose it with `toEulerYawPitchRoll()` and call
all three setters with the result, overriding what vanilla computed from the (still-clamped)
`xRot`/`yRot`. `Camera` itself already stores rotation as a `Quaternionf` and already accepts a
roll parameter in `setRotation(yaw, pitch, roll)` — nothing about the camera's own render path
needs to change at all, only what feeds it.

### 1.4 Other players — the model itself rolls, and this is now real, not merely designed

**Built.** The re-check §1.4 asked for turned up a real, version-specific surprise: this engine's
own resolved `neoforge-26.1.2.82-universal.jar` (`javap`'d directly, not decompiled-and-hoped) has
no `PlayerRenderer`/`PlayerRenderState` at all — 1.26 renamed the player entity/render-state split
to `Avatar`/`AvatarRenderState`, and `RenderLivingEvent` itself now carries a render **state**,
never a live entity reference (the submit phase is deliberately decoupled from the entity it
describes — confirmed the two cached NeoForge source snapshots this research first found on this
machine were both stale, from some other project's older build; the real one only exists as the
resolved dependency jar).

Two real hooks, not the one originally guessed at:

- `RegisterRenderStateModifiersEvent#registerAvatarEntityModifier` (mod-bus, fired once at
  startup) — NeoForge calls the registered `AvatarRenderStateModifier` during state *extraction*,
  while a live `Avatar` is still in hand, and lets it stash arbitrary data onto the state via
  `BaseRenderState#setRenderData(ContextKey<T>, T)` — the actual, sanctioned mechanism
  `IRenderStateExtension` exists for. `OrientationRenderEvents` stashes this player's synced
  `Orientation` there, every frame, unconditionally (multiplying by an identity quaternion later is
  a harmless no-op, so a grounded or off-dimension player costs nothing extra to special-case out).
- `RenderLivingEvent.Pre`/`Post` (NeoForge's main bus, fired every frame this entity renders) reads
  that same stashed value back via `getRenderData` and wraps the whole render in one more
  `poseStack.mulPose`. `Pre` fires **before** the renderer's own `pushPose()`, `Post` fires
  **after** its `popPose()` — pushing our own frame in `Pre` and popping it in `Post` brackets the
  entire vanilla render, so its own internal body/head/limb transforms nest inside ours untouched.

`sim/gravity/Orientation`, `ModAttachments.ORIENTATION`, `mixin/OrientationInputMixin` (pitch/yaw,
redirected from `Entity#turn`), `client/gravity/OrientationRollInputEvents` (the roll axis, a held
key — `Z`/`C` — since the mouse never owned it), `client/gravity/OrientationCameraEvents` (§1.3),
and `client/gravity/OrientationRenderEvents` (this section) are all real, compiled, and covered by
`OrientationTest`'s mutation-proven math. `runClient` verification of how it actually feels is the
one thing left, exactly as §1.6 always said it would be.

### 1.5 What stays exactly as vanilla left it, and why that is correct, not incomplete

**Revised, found wrong in play.** The original version of this section said `xRot`/`yRot` would be
left completely alone. Wrong: block interaction (breaking, placing — anything that answers "what is
this player aiming at") reads `xRot`/`yRot` directly, not `Orientation`, and leaving them frozen
produced exactly the bug reported first: *"I look at one block, a completely different one
breaks."* `OrientationInputMixin` now writes this tick's real yaw/pitch back onto `xRot`/`yRot` too
(at the tail of `turn()`, after vanilla's own delta update, so this write is the one that sticks).
**Still not unclamping `Entity#setXRot` itself** — `setXRot`'s own unconditional ±90° clamp still
applies to aiming past vertical, a real, narrower, honestly-named cost rather than the disproven
"leave it alone entirely" position: exactly what the very first draft of this document already
named before the rewrite made the bigger claim seem avoidable. Everything else `xRot`/`yRot` feed
(AI target-facing, eye height, sleeping orientation) still gets a real, current value, just now
correct within ±90° instead of frozen from the last time the player was grounded.

### 1.6 Rule-10 plan

| | |
|---|---|
| **Does what** | Gives an airborne player in this dimension a real, composed, gimbal-lock-free orientation — one fact, synced, read by their own camera, by every other player's own view of them, and by which way a push-off actually fires |
| **Player does what** | Rolls and pitches freely with no dead zone at the pole real Euler controls have; sees the world tilt exactly as far as they turned, however far that was |
| **Player sees what** | Their own view rolling with their own input; another player nearby genuinely tumbling, not standing upright while their camera lies about it |
| **Learns it how** | Immediately, the first time they roll past where a vanilla camera would have stopped them and nothing stops them |
| **Fails how** | Grounded: nothing changes, by construction — the redirect only ever fires airborne. A desync between what this player's own client shows and what another client renders them as would be the real failure mode, which is exactly why the fact is server-authoritative and synced rather than computed independently on each client |
| **Proven how** | `sim/gravity/Orientation` is pure and mutation-tested with no Minecraft at all: composition is associative, `IDENTITY` is a true identity, repeated small rotations never drift off unit length (re-normalization holds), and — the one that actually proves no gimbal lock — pitching "up" 90° then yawing 90° produces a *different* resulting orientation than yawing first then pitching, matching real quaternion composition and failing instantly on any Euler-angle-in-disguise implementation. The mixin redirect and the two render hooks are wiring, proven the way `AirControlMixin` already is: a source-scanning wiring test confirming the redirect exists, targets the right method, is gated to the right dimension, and actually writes to the attachment rather than merely reading it. `runClient` for the one thing no test can answer: whether it *reads* as weightlessness rather than as broken controls — the same honest limit this project has named for every purely-felt claim it has ever shipped.

### 1.7 The engine's own real boundaries — a second audit, checked rather than assumed either way

A second, independent pass raised five specific engine risks. Worth recording the real answer to
each once, since three of them are genuinely settled facts about this exact implementation, not
open questions:

1. **AABB collision stays a box (§0's own stated boundary) — but "the head clips into blocks" does
   not actually follow from that, and is worth correcting rather than conceding.** Rotating the
   camera or the rendered model never moves the hitbox at all; the box's own world position is
   still exactly where collision already keeps it, exactly as before this system existed. There is
   no new suffocation risk from orientation alone — only from where the *box* physically is, which
   this leaf never touches.
2. **Frustum culling and spatial audio are not separate problems to solve — checked directly (rule
   2), not assumed safe by analogy.** Both `GameRenderer`'s view matrix and `SoundEngine`'s own
   listener transform are built from `Camera`'s own `forwardVector()`/`upVector()`
   (`SoundEngine.java`: `new ListenerTransform(camera.position(), camera.forwardVector(),
   camera.upVector())`), and both of those are recomputed every call to `Camera#setRotation` from
   its own `rotation` quaternion — the exact value §1.3 feeds. Using the sanctioned rotation entry
   point rather than a hack means both of these are correct *by construction*, not by luck — a
   rolled player's spatial audio genuinely repans, because nothing had to be told to make it.
   Frustum edge-case flicker at extreme angles is still a real `runClient` question (vanilla itself
   has never had a reason to point a camera fully upside-down before), just not an *unsolved*
   plumbing problem the way the raycast was.
3. **The raycast/look-vector risk was real, found in play, and is §1.5's own fix** — see the
   revision above. Roll itself never needed raycast handling: aim direction is forward-vector-only,
   and roll only changes which way is "up" in view, not what the forward vector is.
4. **Network/anti-cheat: not applicable to this system, by construction, though it is a real
   question for §2.** `Orientation`'s own sync never touches a vanilla movement packet — it is a
   plain `ModAttachments` sync, a channel vanilla's own movement-plausibility checks never inspect.
   `xRot`/`yRot` stay inside vanilla's own always-valid ±90° range (§1.5), so nothing sent through
   vanilla's own channel is ever unusual either. This *will* matter once push-off (§2) starts
   setting real server-side velocity from a source vanilla never expected — worth a real check at
   that leaf, not assumed clear by this one's own answer.

   **Closed, 2026-09-04, PLAN.md architecture rule 106 — checked rather than left assumed clear a
   second time.** Neither `PushOffPayload` nor `OrientationUpdatePayload` had ever actually
   validated the magnitude of what they received: a client sending an oversized push-off "normal"
   or an oversized orientation quaternion would have produced a proportionally oversized impulse or
   thrust vector, a real, undetected speed exploit rather than a merely cosmetic one — `Orientation
   #rotate` and `LocomotionAids#pushOffImpulse` both trust their inputs completely and scale
   whatever they are given. Both payloads now normalize on receipt
   (`LocomotionAids.normalizedOrZero`, `Orientation#normalized`) before the value ever reaches real
   physics — costs a legitimate client nothing (its own values are already unit length), makes a
   malformed or malicious one harmless by construction. Verified, not merely argued:
   `OrientationTest.normalizingAWildlyOversizedQuaternionStillOnlyEverRotatesNeverScales` and
   `LocomotionAidsTest.normalizedOrZeroCapsAnOversizedVectorBackToUnitLength` both drive an
   intentionally 1000×-oversized input through the real fix and assert the result is bounded.

---

## 2. Push-off — candidate #3, decided

**Built, 2026-09-03.** `LocomotionAids.PUSH_IMPULSE_SPEED`/`pushOffImpulse` (unit-tested against all
six face normals and against "adds, never replaces, existing velocity" — `LocomotionAidsTest`),
`ModKeybinds.PUSH_OFF` (X), `network/PushOffPayload` (client→server — the client resolves the
raycast itself, trusted the same way `OrientationUpdatePayload` already is, since re-deriving the
same fixed eye-position/view-vector math server-side for this one use would duplicate two fixes
already made for the camera's own sake), and the trigger in `ClientTickHandler`. Gated exactly like
`AirControlMixin`: asteroid dimension, airborne only. `./gradlew test` clean.

**Worth naming honestly: §3.5's RCS thrust, built the same session, ended up far stronger than this
document originally scoped it** (see §3.5's own note) — full, continuous, camera-relative flight
control, not the "weak correction, never a replacement for the push" this section's own reasoning
was written against. Push-off still stands on its own merits (an instant, cheap burst vs. RCS's
build-up-over-a-second acceleration, and the "aim before you push" decision §1 was built to serve),
but the original "RCS can only ever correct a bad push, never replace it as the fast way to travel"
premise is no longer true as shipped. Not re-litigated in this pass — worth a real look once both
have had a proper playtest together, not decided reflexively while mid-build.

**The verb: aim, then push, per §1 of `microgravity.md` — not "push in whatever direction the
block happens to sit."** A player targets a solid block within reach (the same raycast every
block-interaction in this mod already resolves) and presses a real key; the impulse is applied
**away from the targeted block's face, along the block's own outward normal** — not toward the
player's look direction, and not away from the player's own position. This is the one honest
mechanic real EVA uses: you push off *whatever you are touching*, and the direction is decided by
*which face you touched*, not by where your eyes happen to be pointed at that instant. It also
means a player has to actually orient themselves to choose a direction — "you aim before you push,
not during," delivered as a literal fact about the interaction rather than a slogan.

**Costs nothing to attempt and nothing on failure** — the same "no penalty for a wrong attempt"
shape this project already uses for research and rituals. Reaching no block in range simply does
nothing; there is no wasted resource, no cooldown tax for missing.

**Magnitude is capped, deliberately, as this leaf's own mitigation for the tether not shipping in
the same pass** (see §3 below for why the tether is not in this leaf). `PUSH_IMPULSE_SPEED` is
sized so that a full-strength push from any point inside a normal build (a habitat, a shaft, an
ordinary room) still leaves the player able to reach *some* solid surface before drift becomes
unrecoverable — not risk-free, but not a one-press ticket to permanent open-vacuum drift either.
This is a real, named, rule-41 number: a **player-felt safety margin**, not a physics constant, and
it is exactly the number a playtest should retune once the tether exists and the cap can be relaxed.

**Aiming is real 6DOF aiming, for free, because §1 already made it real.** The raycast this
mechanic targets a face with is the same look-vector raycast every block interaction already uses
— once §1's `Orientation` drives the camera and the server-side facing used for that raycast, a
rolled, upside-down, or backward-pitched player is genuinely aiming in the direction they are
actually facing, not the direction a clamped `xRot`/`yRot` pretends they are. Nothing in §2 needed
its own aiming logic; it inherits a real one.

### 2.1 What this leaf builds

- `sim/gravity/LocomotionAids` (existing file) gains `pushOffImpulse(Vec3-free direction math kept
  Minecraft-free — a unit vector in, a scaled vector out)` and the `PUSH_IMPULSE_SPEED` constant.
- A real interaction path — reusing the same "targeted block face" raycast every other
  block-interaction in this mod resolves, dispatched from a keybind (`ModKeybinds` already exists
  for the astra debug tooling's own bindings; this needs a real, player-facing one, not a debug
  command) — applies `entity.setDeltaMovement(currentVelocity.add(impulse))` server-side.
- Gated exactly like `AirControlMixin`: only in `ModDimensions.ASTEROID_LEVEL`, and only while
  airborne (`!onGround()`) — pushing off while standing on the floor is not this mechanic's job;
  ordinary walking already exists.

### 2.2 Rule-10 plan

| | |
|---|---|
| **Does what** | Gives a drifting player one real way to change their own trajectory: aim at a solid surface within reach, push, and leave with a real, capped impulse away from the face they touched |
| **Player does what** | Orients themselves toward something solid before pressing the key — the aiming *is* the decision, not a menu |
| **Player sees what** | Their own velocity actually changes the instant they press it, in the direction the targeted face's normal points, capped at a felt, not-infinite speed |
| **Learns it how** | The same way the field meter and every other astra instrument taught itself this session: press it once near a wall, watch what happens |
| **Fails how** | No block in range: nothing happens, nothing spent. Pushing off with nothing ahead to catch: real, uncomfortable drift — the hazard §1 always intended, now reachable on purpose instead of by falling into it |
| **Proven how** | A scenario placing a real block, aiming a real ray at one of its faces, pressing the real interaction, and asserting the resulting `deltaMovement` points along that exact face's outward normal at exactly `PUSH_IMPULSE_SPEED` — never a value this leaf's own code merely asserts about itself |

### 2.3 Test plan (rule 12)

**Variants.** All six face normals. A block just barely in range vs. just out of range. Pushing off
while already carrying velocity (must add, not replace — `deltaMovement.add(impulse)`, never
`.set(impulse)`, or a player already moving would have their existing momentum silently discarded).
Pushing off while grounded (must refuse — walking already covers this case).

**Then prove it can fail.** Swap `.add(impulse)` for `.set(impulse)` and confirm the
carrying-existing-velocity scenario goes red. Drop the `ModDimensions.ASTEROID_LEVEL` gate and
confirm a scenario in the overworld (once one exists) does not also get a free impulse.

---

## 3. The tether — designed and built, 2026-09-03

`microgravity.md` deferred it for "needs a rope entity and its rendering; no automated gate draws a
frame." Answered directly this pass, not worked around: **no new Entity class at all.** NeoForge's
own `SubmitCustomGeometryEvent`/`SubmitNodeCollector` (already this mod's own established world-
space render hook — `client/render/WireRenderer` already draws through it) carries a real,
first-class `submitLeash(PoseStack, EntityRenderState.LeashState)` method — the exact API vanilla's
own lead uses, confirmed against this project's own decompiled `LeashFeatureRenderer` (rule 2):
`LeashState` is a plain, publicly-fielded, no-arg-constructible class (`start`, `end`, `offset`,
per-end sky/block light, a `slack` flag), never coupled to an actual leashed entity underneath.
Constructing one directly and submitting it gets the exact sagging-rope curve, shader and lighting
real leads use, for a couple dozen lines, rather than hand-rolling vertex math or a rope entity's
own registration, save data and network sync just to draw a line.

The other half of the original deferral — **"is this leaf even still needed, now that push-off
exists"** — the answer is still the one this section already gave: push-off's own cap already
removes the danger of reaching open-rim drift from inside a normal structure in one press. The
tether's real job is the harder case the cap does not solve: a player who deliberately works at or
past the rim, at range from any surface, on purpose. Built anyway, on direct request.

### 3.1 The physics — a real damped spring, never a reel

`sim/gravity/Tether` (Minecraft-free, unit-tested — `TetherTest`): Hooke's law, force proportional
to how far the line has stretched *past* its own rest length, applied every tick while taut, plus a
damping term opposing the radial (along-the-rope) component of velocity — a plain spring alone
would oscillate forever past the rest length, which is not what a real line does. The damping term
is **clamped so the tether can never push**, only ever pull less hard: a taut real line has no
mechanism to shove a body away from the anchor, however fast it is swinging back toward it.

- `SPRING_CONSTANT` (0.05 blocks/tick² per block of stretch) and `DAMPING` (0.35 blocks/tick² per
  block/tick of outward radial speed) are both rule-41 numbers, `DAMPING` picked close to the
  critical-damping ratio for the chosen spring constant (`2·√k ≈ 0.45`) so the line arrests an
  overshoot without visibly bouncing, open to retuning once flown.
- `RANGE` (25 blocks) — "a harpoon, not a fishing rod," §3's own original language, kept.
- Rest length is fixed at the moment of firing: the real distance from the player to the exact
  point the raycast hit, not a fixed number. Firing at something nearby buys a short leash; firing
  at something far buys real slack to work with before the line engages at all.

### 3.2 Where it lives, how it fires, and how it lets go

`ModAttachments.TETHER` — a small `sim/gravity/TetherState` record (`active`, the anchor point, the
rest length), server-authoritative and synced, the same shape `ORIENTATION` already established.
Not copied on death, matching every other transient fact this leaf touches.

**One key, `T`, toggles.** Not tethered: the client resolves its own raycast (the same fixed
view-vector/eye-position this leaf's earlier rounds already corrected) out to `Tether.RANGE` and, on
a real hit, sends `network/TetherFirePayload` — the exact hit point, trusted the same way
`PushOffPayload` already is, for the same reason (re-deriving the same fixed raycast server-side for
this one use would duplicate fixes already made for the camera's own sake). The server checks the
claimed point is not absurdly far from the player (a sanity margin, not a re-raycast) and stores it.
Already tethered: `network/TetherReleasePayload` (empty, matching `PartRotatePayload`'s own shape)
clears it. Re-aiming at a new anchor while already tethered has no separate binding — release, then
fire again, the same one-key shape as everything else this leaf has added.

**Auto-release, not merely player-initiated:** landing (the same `!onGround()` gate every mechanic
here already shares — a tether is an airborne concern, and it should not still be computing force
against a player who has already reached a floor) and the anchor block itself stopping being solid
(mined out from under the line, or blown up) both clear the attachment the next tick, same as a
manual release.

### 3.3 The render — `submitLeash`, not a hand-rolled line

`client/render/TetherRenderer`, subscribed the same way `WireRenderer` is. Each frame, while tethered:
builds one `EntityRenderState.LeashState` (`start`/`end` the player's real eye position and the real
anchor point, sampled block/sky light at each end, `slack = true` for the real sagging curve vanilla
leads already draw), translates the `PoseStack` to the start point relative to the camera, and calls
`collector.submitLeash(poseStack, leashState)`. Nothing here computes a single vertex by hand — the
whole visual is vanilla's own leash geometry and shader, reused rather than reimplemented.

### 3.4 Rule-10 plan

| | |
|---|---|
| **Does what** | Gives a player working at range from any surface a real safety line: fire it at a solid point within 25 blocks, and drifting past the line's own length pulls back as a real damped spring, never a teleport |
| **Player does what** | Aims at something solid before committing to range, the same "aim, then commit" shape push-off already taught; presses the one key again to let go when it is no longer wanted |
| **Player sees what** | A real, sagging line connecting them to the anchor, tightening the instant they drift past its own length and easing as the spring pulls them back — never a snap, never an instant stop |
| **Learns it how** | The same way push-off did: fire it near a wall once, drift past it, feel the pull start exactly where the slack ran out |
| **Fails how** | No solid point in range: nothing fires, nothing spent — the same "no penalty for a miss" shape push-off already uses. The anchor breaking or landing both let go cleanly rather than leaving a player fighting a rope to a place that no longer exists |
| **Proven how** | `TetherTest`: slack produces exactly zero force; a taut line pulls exactly toward the anchor; the damping term reduces the pull when already swinging toward the anchor and increases it when moving away, but the total magnitude is proven to never go negative (never push) at any radial speed the test sweeps |

### 3.5 Test plan (rule 12)

**Variants.** Distance well inside rest length (must be exactly zero force — slack). Distance
exactly at rest length (the boundary; must not spuriously pull). Distance past rest length, at rest
(pure spring term). Past rest length, moving toward the anchor fast (damping should reduce the pull
below the pure-spring value, but never below zero). Past rest length, moving away fast (damping
should increase the pull above the pure-spring value). A diagonal anchor direction (not axis-
aligned), to catch a component silently dropped or swapped.

**Then prove it can fail.** Remove the `Math.max(0, ...)` clamp and confirm the "moving toward the
anchor very fast" scenario goes red (the tether would start pushing, a real physical impossibility
for a taut line). Swap the pull direction's sign and confirm the "pulls toward the anchor" scenario
goes red instead of silently passing by symmetry.

---

## 3.5 RCS micro-thrust and a prograde/retrograde marker — named, not designed here

Two real refinements to §2, raised directly in play before push-off itself has even had a
`runClient` pass, and deliberately not folded into that leaf mid-stream (rule 8 again — a leaf
that keeps growing while it is still being proven is a leaf that never finishes):

- **A weak, fuel-gated RCS thrust on WASD while airborne**, distinct from push-off rather than a
  replacement for it: push-off is the real decision (aim, then commit); this is the *correction*
  — a real astronaut's suit-mounted thrusters exist for exactly "I misjudged the push, nudge it"
  and cost a real, finite consumable (a compressed-gas cylinder, matching the tier's own thermal
  and life-support tanks already gated behind a real inventory item), not a second free movement
  system that would quietly undo §2's whole "you aim before you push, not during." Sized weak
  enough that it corrects a bad push, not that it replaces the push as the fast way to travel.
- **A real prograde/retrograde marker on the HUD — built, 2026-09-03.** The instrument this
  document once left the player without: where you are *looking* and where you are actually
  *going* are different facts the instant you are drifting rather than freshly pushed, and
  `Microgravity`'s own closure-rate instrument (M2 in `microgravity.md`, already built) answers
  "how fast," never "which way." `sim/gravity/ProgradeMarker` (Minecraft-free, unit-tested —
  `ProgradeMarkerTest`: on-screen projection, the behind-camera zero-lateral-component edge case,
  and off-screen edge-clamping, all as real player scenarios) does the projection arithmetic;
  `client/ProgradeMarkerHud` resolves this player's real velocity into the camera's own local
  frame — three dot products against `Camera#forwardVector`/`leftVector`/`upVector`, the exact
  vectors the render itself just used — and draws a small diamond (prograde) and hollow square
  (retrograde), dimmed when edge-clamped so an on-screen marker always reads as more certain than
  an inferred one. Hidden below `FREE_SPEED * 0.15`, the same "direction is meaningless near rest"
  shape `BreathHud`'s own closure-rate row already uses. Reserves its own actual bounding box each
  frame via `HudPanels.reserve` (the two markers roam the whole screen rather than sitting in a
  fixed strip, so what gets protected from overlap is where they actually are this frame, not a
  fixed guess) — `GuiTextTest`'s own wiring check for exactly this caught the omission on the
  first build.

Both belong to their own leaf plans once §1/§2 have had a real playtest — named here so neither is
lost, not designed here so this document does not become three leaves pretending to be one.

---

## 4. Open questions

1. **`PUSH_IMPULSE_SPEED`'s real value, `MOUSE_SENSITIVITY`'s sign, and `ROLL_DEGREES_PER_TICK`** —
   all three are typed, first-pass numbers a real playtest should retune, and the pitch/yaw sign in
   particular could not be verified without flying it. Thirteen rounds of live play have not raised
   any of the three as a felt problem, so left as shipped rather than retuned speculatively — still
   a one-line flip if a future session finds one backwards, not a design problem (rule 41).
2. **~~The push-off keybind~~ — decided and built: a dedicated key (`X`).** Right-click was never
   actually available (it already means "interact with the block"), so this settled itself the
   moment §2 was implemented rather than needing a separate decision.
3. **Whether ordinary drift (no push yet, just floating) should itself impart a slow, natural
   tumble** — real EVA without active attitude control does not stay put; whether that reads as
   atmospheric or as motion-sickness-inducing noise is exactly the kind of felt question this
   document cannot answer and a `runClient` pass must. Still genuinely open — nothing this leaf
   built imparts any such tumble on its own, and no round of live play has judged whether it should.
4. **~~What the tether (§3) does to a mid-flight `Orientation` when it catches~~ — decided and
   built: leaves it alone.** `TetherMixin` only ever calls `setDeltaMovement` — position and
   velocity recoil as a real damped spring; the player's own facing is never touched, the same way
   a real tether pulls a body without forcibly turning its head. Consistent with every other real
   physics in this leaf: nothing here snaps an `Orientation`, ever — the camera's own landing
   transition and the roll axis both smooth toward a target for exactly this reason, and an
   instant re-face on catching a line would have been the one remaining exception.
