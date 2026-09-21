# System Design — the telescope: a real instrument, not a picture on the screen

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md) —
> opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **rewrite (v2) — the interaction, camera and visual layer, again, after v1's own eyepiece
render was rejected on sight.** `sim/optics/TelescopeMount`, `LineOfSight`, `TelescopeSearch`,
`SkyProjection`, `NamedSkyObjects` (`Kind`, `nearest`, `lookedAt`), `SkyRotation`, and the
`sim/magic/Research`/`ResearchState`/`Claims` layer are untouched by this rewrite — none of that
math was ever the problem, in v1 or now. What changes is everything built on top of it:
`block/TelescopeBlock`, `client/TelescopeHud`, the block's 3D model and texture, and
`design/astra-research.md`'s atlas visual language (companion rewrite, see that document's own
revision note).

Parent: [astra-research.md](astra-research.md) owns the claim/unlock layer this document feeds.

---

## 0. What was wrong, twice — named plainly so it does not happen a third time

| Version | Complaint (verbatim, translated) | What was actually wrong |
|---|---|---|
| **v0** (spectrograph) | "why am I clicking something in the sky, nothing tells me anything"; "why do I even need these plates" | Pure math with no render: an invisible cone in front of the head, resolved by exposing a second item after the aim was already done |
| **v1** (this document's own prior version) | "просто навешал мне на екран картинку" — "you just hung a picture on my screen" | **The camera never moved.** `TelescopeHud` read `minecraft.player.getLookAngle()` — the player's own real head — and drew four filled rectangles as a vignette frame on top of the ordinary first-person view. Nothing about the *rendering pipeline* changed; only a 2D overlay was added. A player who has ever used a real optic (or vanilla's own Spyglass) recognises the difference between "the camera is doing something different" and "there is a sticker on my monitor" instantly, and correctly called it out |

The v1 document's own §2 table claimed "a real first-person scope view" as the deliverable and
then the implementation in `TelescopeHud.render` did not build one — it built the vignette v1's own
§0 table had *diagnosed as the wrong fix for the spectrograph*. Restated so it is unambiguous this
time: **a scope view is a real change to what the game's camera is and where it points, not a draw
call layered above an unchanged camera.** Section 2 of this document is written to make that claim
checkable rather than assertable.

## 0.1 Research performed before writing this document (rule 8)

Real prior art, checked rather than recalled, because guessing at this shape twice is exactly how
v1 happened:

- **Minecraft's own precedent for camera *position* transfer is riding.** `Entity#startRiding` and
  the passenger-position system (`Entity.getPassengerRidingPosition` / the vehicle-attachment-point
  system newer versions expose) already move the rendered camera's *position* to wherever the
  ridden entity says a passenger sits — proven, vanilla, no invented render trick. Boats and
  minecarts are the ordinary case.
- **Minecraft's own precedent for camera *rotation* transfer is narrower than riding alone gives
  you.** Riding a boat does **not** lock the rider's look direction to the boat — A/D turns the
  boat, the mouse still freely turns the rider's own head, independent of the vehicle. (Confirmed
  independently: a third-party mod, *Aeronautics Camera Sync*, exists specifically to bolt
  contraption-rotation onto the camera for Create's own seats — meaning even Create's seats do not
  do this by default. If two established mods both leave rotation-following as a gap, it is not
  something `startRiding` grants for free, and this document must not assume it does.) The feature
  that *does* exist for "mouse now turns a specific other entity, not the player's own head" is
  spectator mode's camera-entity swap (`Minecraft.setCameraEntity`) — used when a spectator clicks
  an entity to see through its eyes, at which point the game's own render angles are read from that
  entity, not the player.
- **Vanilla's own precedent for real narrow-FOV magnification is the Spyglass**, and it is exactly
  the fix for v1's second mistake: the Spyglass sets the client's field of view to `1/10` of the
  player's normal FOV *for real*, through the same FOV computation every other zoom level in the
  game goes through, plus a square vignette overlay drawn on top of an otherwise perfectly normal
  render. It does not fake the zoom with an image — the vignette is decoration around a real
  narrow-angle render, not a substitute for one. This is the one existing feature in this exact
  engine that already proves "real camera change, thin frame overlay on top" is buildable, and nats
  the shape of §2 below.
- **Astral Sorcery** discovers constellations by having the player *trace the real shape* on a
  lens/telescope at night, and draws every discovery as a real star-pattern rather than an
  abstracted icon — the sky itself is always the referent, never a stand-in for it. Cited in the
  companion document for the atlas; cited here because it is further confirmation that "the
  instrument shows the real sky, not a rendering of the sky" is the genre's own standard, not an
  invented bar this project is uniquely holding itself to.

No mod in this research reuses aim-limited camera control the way this document needs (a fixed
instrument with a clamped slew range, not a vehicle that moves and not a fully free spectator
camera) — this is confirmed **new** construction in §2, not a known pattern being copied, and is
named as this document's own honest engineering risk (rule 50's discipline applied to a mechanism
instead of a shader).

---

## 1. The concept, one paragraph

A telescope is a placed instrument. Right-clicking it does not toggle an overlay — it **seats the
player at the instrument**, the same class of event as boarding a boat: the player's camera is
physically relocated to the eyepiece and, while seated, the mouse turns *the telescope*, not the
player's own head, inside the mount's real physical slew limits (`TelescopeMount`, unchanged). What
renders is the ordinary game world through a real, narrowed field of view, exactly the way vanilla's
own Spyglass narrows FOV — the same starfield `AsteroidSkyRenderer` always draws, the same real
blocks, the same real weather. If the telescope is under a roof, the player sees the actual ceiling
close up, because that is what is actually in front of the lens; there is no separate "occluded"
render state to invent, because reality already draws it. A thin ring frame (an eyepiece rim, not a
frame that fills half the screen) and a reticle sit on top, in the same relationship the Spyglass's
own vignette has to its real zoomed view. Exiting is the same explicit act as leaving a boat: press
sneak, or right-click the telescope again.

## 2. Sub-part T1 — seating the player: the camera actually moves

| | |
|---|---|
| **Does what** | Right-clicking an unoccupied telescope starts a server-tracked observation session and points the local camera straight at the telescope's own mount entity — no riding involved at all (v3, PLAN.md rule 81) |
| **Player does what** | Right-clicks the telescope. Their own body stays exactly where it was standing — nothing moves or repossesses it. Moves the mouse; the *telescope* turns, clamped to what a tripod can actually reach |
| **Player sees what** | Their own hotbar and crosshair are replaced by the eyepiece frame (§3). Looking straight down or trying to swing through the zenith on a mount that cannot flip meets a hard, felt stop — the same "the mouse keeps moving but the view does not" feedback a real altazimuth mount gives, driven directly by `TelescopeMount.clamp`, unchanged |
| **Learns it how** | The seating itself (character sits, view relocates) is the same non-verbal cue riding a boat already teaches every Minecraft player — no new tutorial vocabulary |
| **Fails how** | Right-clicking a telescope someone else is already seated at refuses (chat-free — the block simply does not respond, matching a boat someone is already in) |
| **Proven how** | The clamp math is already proven (`TelescopeMountTest`, unchanged). What is new here is mechanism, not math: a `runClient`-only scenario (rule 4) that a real render frame cannot substitute for, named rather than skipped, exactly like v1's own §2 admitted for its (wrong) render |

### 2.1 Mechanism — v3, after three rounds of a riding-based v2 that never worked (PLAN.md rules 77-81)

> **§2.3 supersedes this section's execution details.** v3's architecture (no riding, camera pointed
> straight at the mount) stands and is not revisited; *how* it drives input, placement and exit was
> wrong in three ways and is replaced wholesale by §2.3. Read this section for why riding went, and
> §2.3 for what actually runs.

**v2's whole approach is retired.** It made the player a real passenger of `TelescopeMountEntity`
(`Entity#startRiding`) so that vanilla's own passenger-position sync would move the camera, and
clamped the rider's own rotation via `Entity#turn`'s `vehicle.onPassengerTurned` hook. Every piece
of that was individually real and individually confirmed against decompiled sources — and across
three rounds of playtest (rules 77, 78, 79) the camera still never genuinely tracked the telescope
on a real client, ending in direct instruction to stop: *"тебе надо позицию камеры просто менять а
не как на лошади ездить."* Rule 81 names the honest gap: the *exact* reason riding never carried
the camera through to a real screen was never conclusively nailed down, only that it consistently
did not, on the one environment (`runClient`) that could ever confirm it. Riding is a bookkeeping
and physics mechanism vanilla vehicles need for their own reasons; it was never a camera-control
primitive, and reaching for it added an entire second system's worth of failure surface
(`getPassengerRidingPosition`, `onPassengerTurned`, passenger-sync packets, `EntityMountEvent`
timing) on top of the one call that actually matters.

**v3, the mechanism that actually ships now: point the camera directly at the mount, nothing rides
anything.**

1. Right-clicking an unoccupied telescope still spawns a server-tracked `TelescopeMountEntity` at
   the telescope's own eyepiece — but the observing player is never made its passenger.
   `TelescopeMountEntity.beginObserving(player)` records a plain server-only observer UUID instead,
   which `isObservedBy`/`stopObserving` use for single-occupancy and session-ownership exactly the
   way the old passenger relationship used to (§7's registry table is unaffected).
2. `client.TelescopeCamera` (rewritten) listens for the *same* right-click via
   `PlayerInteractEvent.RightClickBlock` — which already fires client-side — and calls
   `Minecraft#setCameraEntity(mount)` directly against that click, once the mount has synced down.
   This is the confirmed, correct mechanism from rule 79's own diagnosis (`Camera`'s own `entity`
   field, set once to the player and changed only by an explicit `setCameraEntity` call — the same
   supported call spectator mode uses to look through a different entity while `Minecraft.player`
   keeps controlling the real avatar throughout); rule 79's mistake was triggering it from a
   mount/dismount event while still riding, not the call itself.
3. Rotation input: since nothing rides the mount, `Entity#turn`'s vehicle hook is unreachable —
   `TelescopeCamera` instead reads the *player's own* raw rotation delta since the last client tick
   (mouse-look still freely turns the player, exactly as it always has) and calls
   `mount.advanceAim(rawDeltaYaw, rawDeltaPitch)`, which applies `TelescopeMount.clamp` (unchanged)
   and commits the result as the mount's own rotation — the one real camera entity, so this is what
   the screen actually shows. The player's own rotation is then reset to a fixed per-session
   baseline (so their body does not visibly spin for a view nobody is looking through any more —
   the direct answer to "я вижу как крутится мой персонаж").
4. The resulting (yaw, pitch) is reported to the server every tick via the new
   `TelescopeAimUpdatePayload`, re-clamped there through `TelescopeMountEntity.setClampedAim` before
   the server's own copy of the mount ever trusts it — the same "do not trust a claimed value
   outright" boundary this design already keeps for occlusion and the target lookup.
   `TelescopeCaptureAttemptPayload` and `TelescopeBlockEntity.saveAim` both read the mount's own
   rotation directly now, rather than `player.getVehicle()`/`player.getLookAngle()`.
5. On exit (a second right-click, still the same door — rule 13), `TelescopeCamera` calls
   `setCameraEntity(player)` back and the session ends server-side via `stopObserving` (saves the
   aim, discards the mount) — an instant, undramatic handback, the same as stepping out of a boat
   used to read, just without ever having been inside one.

**Two follow-on corrections the mount needed once it became a real camera entity (kept from rule
79, still true under v3):** `ModEntityTypes.TELESCOPE_MOUNT` declares `.eyeHeight(...)` (a camera
entity's position is computed from its own eye height, which a zero-sized entity never needed
before), and every rotation change calls `setOldPosAndRot`/`setOldRot` (`Camera#alignWithEntity`
interpolates between the "old" and current position/rotation every frame, and nothing else ever
advances this entity's own old values between aim changes).

**Eye relief (rule 79's own follow-up bug, "вижу текстуру телескопа на весь экран").** The pivot
itself sits inside the eyepiece cell's own solid geometry (§6.4's model boxes are filled cubes, not
a hollow bore) — `TelescopeMountEntity.eyePosition()` pulls the eye back along the azimuth alone
(`EYE_BACK_OFFSET`), never along the tube's full 3D aim direction, which at rest (aiming straight
up) would pull the eye straight down into the azimuth post instead.

### 2.2 Why an entity, still — just not a ridden one

A pure "leave the player where they stand, repoint the renderer, and keep no other state" approach
was considered and rejected for the same reason v1's own root mistake stays worth naming: a camera
that *looks* moved has to actually correspond to something a server tracks, or a second player
standing nearby, a captured target, and a saved aim all have nothing honest to hang off of. v3 keeps
`TelescopeMountEntity` as real, server-authoritative state — a synced position and rotation, an
owning player, a persisted aim — it simply stops asking vanilla's passenger system to carry a camera
concern that was never what it was built for. The entity is real; only the riding relationship was
the mistake.

---

## 2.3 v4 — the full implementation plan: camera code read, geometry worked

v3 got the *architecture* right (a directly-driven camera, no riding) and the *execution* wrong in
three separate, individually-diagnosable ways, all reported at once: *"очень сильно дергается
камера… я могу посмотреть сам на себя… не могу выйти из телескопа."* This section is the plan that
replaces guessing with numbers: every claim below is read out of the decompiled 1.26 sources (rule
2) or computed from the model's own coordinates, and the arithmetic is shown so it can be checked
rather than trusted.

### 2.3.0 The three bugs, each traced to a specific line

**A — the camera judders and fights itself.** Three compounding causes, not one:

1. **Input is harvested at the wrong rate.** `MouseHandler.handleAccumulatedMovement()` → the
   private `turnPlayer(…)` → `player.turn(xo, yo)` is called from `Minecraft.runTick`
   (`Minecraft.java:1330`), in the *render* section, **once per frame** — not once per tick. v3
   reads the accumulated rotation delta in `ClientTickEvent.Post` and resets the player's rotation
   there. At 60 fps that is ~3 frames of the player turning freely, then one snap back. That is
   exactly *"как будто каждый раз пытается кинуть назад на позицию но всё равно движение некое
   есть"* — the free movement and the snap-back are both real, alternating.
2. **The interpolation the camera depends on is deliberately destroyed.** `Camera.alignWithEntity`
   positions the camera as `Mth.lerp(partialTicks, entity.xo, entity.getX())` and rotates it by
   `entity.getViewYRot(partialTicks)` = `Mth.lerp(partialTicks, yRotO, getYRot())`. v3's
   `applyClampedRotation` calls `setOldPosAndRot()` immediately after every change, collapsing both
   lerps to a constant. The camera therefore steps at 20 Hz with no smoothing between ticks.
3. **The server writes the same fields.** `TelescopeAimUpdatePayload` → `setClampedAim` moves the
   server's copy, which is then synced back down and overwrites the client's between frames.

**B — you can see your own body.** Not a bug in this mod at all, and not something to work around
blindly: `LevelRenderer.java:883` carries an explicit NeoForge patch —
`(!(entity instanceof LocalPlayer) || camera.entity() == entity || (entity == minecraft.player && !minecraft.player.isSpectator()))`,
commented *"Neo: render local player entity when it is not the camera entity."* NeoForge renders the
local player **on purpose** the moment the camera looks through something else. It needs an explicit
client-side opt-out, which is precisely the shape the request asks for — *"надо локально скрывать
игрока но не на сервере что-бы другие игроки видели."*

**C — you cannot get out.** `Minecraft.java:3033`: `this.hitResult = this.player.raycastHitResult(partialTicks, cameraEntity)`.
The ray is cast from the **camera entity**, which is the mount at the eyepiece pointing at the sky —
so the crosshair never touches the telescope block, and `TelescopeBlock.useWithoutItem` is
unreachable while a session is running. The exit door cannot be "look at the block and click."

### 2.3.1 The camera contract, quoted rather than assumed

From `net/minecraft/client/Camera.java`, the whole of what a mod can and cannot reach:

| Fact | Line/method | What it forces |
|---|---|---|
| Angles are posted through `ViewportEvent.ComputeCameraAngles` and the returned yaw/pitch/roll are used verbatim | `alignWithEntity` | Rotation **is** fully overridable per frame, by event, no mixin |
| Position is `setPosition(lerp(pt, entity.xo, entity.getX()), lerp(pt, entity.yo, entity.getY()) + lerp(pt, eyeHeightOld, eyeHeight), lerp(pt, entity.zo, entity.getZ()))` | `alignWithEntity` | Position is **not** exposed by any event. The only supported lever is the camera entity's own position fields |
| `ComputeCameraAngles` is posted *before* `setPosition` in the same method | `alignWithEntity` | One handler can set the angles *and* pre-place the entity for the position that follows |
| `eyeHeight += (entity.getEyeHeight() - eyeHeight) * 0.5F` each tick; `eyeHeightOld` kept for lerp; no getter, no setter; `setEntity` does not reset it | `Camera.tick`, `Camera.setEntity` | Eye height cannot be read or forced — only chosen via the entity type and waited out |

**The position lever, stated exactly.** Setting the mount's position *and* its `xo/yo/zo` in the same
frame makes both lerps collapse to that value for every `partialTicks`. `setOldPosAndRot()` does
exactly this. So the rule is not "never call `setOldPosAndRot`" (v3's mistake was calling it at 20 Hz
and expecting smoothness) — it is **call it every frame, from a frame-rate hook**, at which point
there is nothing left to interpolate and the camera is exact.

**Eye height, quantified.** Declaring `.eyeHeight(0.0F)` on `TELESCOPE_MOUNT` makes the camera
position exactly the entity position. The cost is a settle from the player's standing 1.62 down to
0: residual = `1.62 × 0.5ⁿ` → 0.81, 0.405, 0.203, 0.101, 0.051, 0.025 … i.e. under 2 cm by tick 7,
**~0.3 s**, eased and partial-tick smoothed. Keep it and name it: it reads as leaning down into the
eyepiece, and the identical ease runs in reverse on exit. This replaces v3's `TRUNNION_RISE/16`
eye height, which existed only to patch up a position that is now computed exactly.

**`ServerPlayer#setCamera` is not an option** — worth recording, because it looks like the obvious
server-authoritative answer. `ServerPlayer.java:2066` teleports the player to the camera entity, and
`ServerPlayer.java:628-637` re-snaps the player onto it *every tick*. That is spectator machinery: it
would drag the observer's body to the eyepiece, which is the exact opposite of this design's "the
body stays where it stood."

### 2.3.2 The geometry, computed from the model's own coordinates

All lengths in model pixels (1 px = 1/16 block). Block-local origin at the block's min corner.

**Fixed points, read off the two model files:**

| Point | Value | Source |
|---|---|---|
| Azimuth pivot `A` | `(8, 11.1, 8)` | `models/block/telescope.json`, collar top face |
| Trunnion pivot `T` | `(8, 12.8, 8)` | `A + (0, TRUNNION_RISE = 1.7, 0)` |
| Tube back (eyepiece cell rear) | local `y = −1.0` | `TelescopeModels.tube()`, eyepiece cell `y ∈ [−1.0, +1.0]` |
| Tube front (lens) | local `y = +11.42` | objective/lens boxes |
| Azimuth post | `x,z ∈ [6.6, 9.4]`, `y ∈ [2.3, 10.5]` | block model |
| Collar | `x,z ∈ [6.2, 9.8]`, `y ∈ [10.3, 11.1]` | block model |
| Yoke arms | `x ∈ [5.6,6.8] ∪ [9.2,10.4]`, `z ∈ [6.8,9.2]`, `y ∈ [11.1,14.5]` | `TelescopeModels.yoke()` |

**The rotation, verified against the already-proven aim function.** The BER composes
`rotateY(−yaw)` then `rotateX(e)` with `e = pitch + 90°`. Applying that to an arbitrary tube-local
offset `(0, Ly, Lz)`:

```
y₁ = Ly·cos e − Lz·sin e
z₁ = Ly·sin e + Lz·cos e
Δx = −z₁·sin(yaw)      Δy = y₁      Δz = z₁·cos(yaw)
```

Cross-check (rule 12's "prove it, do not assert it"): feed it the tube's own axis `(0, 1, 0)`, so
`y₁ = cos e`, `z₁ = sin e`, and substitute `cos(pitch+90) = −sin(pitch)`, `sin(pitch+90) = cos(pitch)`:

```
Δ = ( −cos(pitch)·sin(yaw),  −sin(pitch),  cos(pitch)·cos(yaw) )
```

`TelescopeMountEntity.directionFromRotation(yaw, pitch)` returns
`(sin(−yaw)·cos(pitch), −sin(pitch), cos(−yaw)·cos(pitch))` — **identical, term for term.** The
offset formula and the aim formula are the same rotation, so the drawn tube and the camera cannot
disagree. This is the cross-check that was owed and never done for the BER.

**Why a straight-through eyepiece cannot work — the number that kills it.** Eye behind the tube
along its own axis is `T − d·(1.0 + relief)`. At the zenith `d = +Y`, so the eye lands at
`(8, 12.8 − 1.0 − relief, 8)`. The azimuth post occupies `x,z ∈ [6.6,9.4]`, `y ∈ [2.3,10.5]`, and
`x = z = 8` is inside that footprint — so the eye is inside the post for any `relief > 1.3`. The
camera near plane is `PROJECTION_Z_NEAR = 0.05` blocks = **0.8 px**, so `relief` must exceed 0.8 just
to avoid clipping the eyepiece's own rear face. The entire viable window is `0.8 < relief < 1.3` px —
a 3 cm margin against a solid block face. Not a tolerance; a coin flip. **This is the measured root
cause of "вижу текстуру телескопа на весь экран,"** and v3's azimuth-only offset was a patch over it,
not a fix.

**The real answer is the real answer: a star diagonal.** Every refractor used anywhere near the
zenith has one, for exactly this reason — a straight-through eyepiece puts the observer's head on the
ground underneath the mount. Adding one is not a workaround invented to dodge a geometry problem; it
is the component real telescopes have *because of* this geometry problem, which is the standard this
project already holds itself to for materials and optics.

Model addition: a diagonal housing at the tube's rear (local `y ≈ −1.0`) with the eyepiece barrel
emitting along tube-local **−Z**, protruding ~2.0 px past the housing.

- At the **zenith** (`e = 0`) local `−Z` → world `−Z`: the eyepiece points horizontally, toward the
  observer standing behind the instrument.
- At the **horizon** (`e = 90°`, `rotateX(90°): (x,y,z) → (x, −z, y)`) local `−Z` → world `+Y`: the
  eyepiece points straight up and you look down into it — precisely how a diagonal is used on a
  horizontal refractor.

**The eye offset:** `L = (0, −1.0, −5.1)` px relative to `T` — the tube's rear face at `−1.0`, and
along `−Z` the housing half-width `1.1` + barrel `2.0` + **2.0 px of eye relief** (2.5× the 0.8 px
near plane).

**Resulting eye positions** (yaw = 0; `Δy = −cos e + 5.1·sin e`, `Δz = −sin e − 5.1·cos e`):

| pitch | `e` | eye (px) | eye y (blocks) |
|---|---|---|---|
| −90 (zenith) | 0° | `(8, 11.80, 2.90)` | 0.738 |
| −85 (dead-zone edge) | 5° | `(8, 12.25, 2.83)` | 0.766 |
| −60 | 30° | `(8, 14.48, 3.08)` | 0.905 |
| −45 | 45° | `(8, 15.70, 3.69)` | 0.981 |
| −30 | 60° | `(8, 16.72, 4.58)` | 1.045 |
| 0 (horizon) | 90° | `(8, 17.90, 7.00)` | 1.119 |

**Clearance audit, and the trap in doing it wrong.** The obvious sweep — eye vs. every part's AABB
in world space — is *incorrect*, and reported a false tightest of 0.096 blocks against a yoke arm.
The yoke arms **rotate with azimuth**, so they are not static AABBs; they must be checked in the
azimuth-rotated frame, where the eye's `x` is always exactly 8 and therefore always outside both
arms' `x` spans (`[5.6,6.8]` and `[9.2,10.4]`). Only the plinth, cap, post and collar are genuinely
static and belong in a world-space sweep. Done that way, over all 360° of yaw × the full −90…0 pitch
range:

- vs. rotating yoke arms (azimuth frame): min **3.34 px**, at pitch −24°
- vs. static plinth/cap/post/collar (world): min **2.65 px**, at yaw 135°, zenith, against the
  collar's corner
- **tightest anywhere: 2.65 px = 0.1655 blocks = 3.31× the near plane**

Compare the straight-through design at the same reliefs: **inside the post**, 0 px, at every zenith.

And this is exactly the behaviour the request describes — *"когда мы повертаем его вверх логично что
он отодвигается немного и по другой оси"*: from zenith to horizon the eye travels **+6.10 px in y and
+4.10 px in z simultaneously**, and once yaw ≠ 0 that `z` component distributes into `x` and `z` as
`(−z₁·sin yaw, z₁·cos yaw)`.

**One consequence to name rather than discover later:** at high elevation the eye reaches 1.119
blocks above the block's base, i.e. inside the block *above* the telescope if one exists. That is
the same open item already reported (*"разрешает зайти в телескоп даже если блоки вокруг и над
ним"*) and §2.3.3 step 6 closes it.

### 2.3.3 Implementation steps, in dependency order

| # | Step | Where | Depends on |
|---|---|---|---|
| 1 | **One pure offset function.** `TelescopeMount.eyeOffsetFromPivot(yawDeg, pitchDeg, localY, localZ) → double[3]`, the §2.3.2 formula, MC-free and unit-tested. Delete `observerOffset` (dead since riding went). | `sim/optics/TelescopeMount` | — |
| 2 | **Star diagonal geometry.** Add the housing + eyepiece barrel to `TelescopeModels.tube()` at local `y ≈ −1.0` along `−Z`; publish `EYE_LOCAL_Y = −1.0`, `EYE_LOCAL_Z = −5.1` as the *same* constants the camera reads (rule 46 — the drawn eyepiece and the eye position are one truth, not two). | `client/model/TelescopeModels`, constants in `TelescopeMount` | 1 |
| 3 | **Frame-rate input.** Move harvesting out of `ClientTickEvent.Post` into `RenderFrameEvent.Pre` (fires once per frame, after `handleAccumulatedMovement`): read the player's rotation delta, scale by `SENSITIVITY_SCALE`, clamp, commit to the client aim, then pin the player's rotation back with **both** current and old values (`setYRot`/`setXRot`/`setOldRot`, since `Entity#turn` also advances `xRotO`/`yRotO`). | `client/TelescopeCamera` | — |
| 4 | **Frame-rate placement.** In `ViewportEvent.ComputeCameraAngles`: `setYaw`/`setPitch` from the client aim, and place the mount at `pivot + eyeOffsetFromPivot(...)` with `setOldPosAndRot()` so the `setPosition` lerp that follows in the same method resolves exactly. Idempotent — safe if the event fires more than once a frame. Declare `.eyeHeight(0.0F)` on `TELESCOPE_MOUNT` and drop v3's `TRUNNION_RISE/16`. | `client/TelescopeCamera`, `registry/ModEntityTypes` | 1, 3 |
| 5 | **Hide the local body, client-side only.** Cancel `RenderPlayerEvent.Pre` when `event.getRenderState().id == minecraft.player.getId()` (`AvatarRenderState.id` is the entity id — an exact match, not a position heuristic) and a session is active. Purely a render cancel: the server and every other client are untouched, which is the requirement as stated. | `client/TelescopeCamera` | — |
| 6 | **A reachable exit, and an honest entry gate.** Sneak-press ends the session (edge-detected on `options.keyShift`, since the crosshair can never reach the block again — bug C); the session also ends if the observer walks beyond ~3 blocks of the telescope. New `TelescopeStopObservingPayload` → `mount.stopObserving()`; the client drops the camera immediately rather than waiting for the round trip. Entry refuses when the eyepiece volume at the restored aim is inside a solid block — closing the "lets you in even with blocks above it" item with the geometry from §2.3.2. | `client/TelescopeCamera`, `network/`, `block/TelescopeBlock` | 1 |
| 7 | **Keep the network at tick rate.** `TelescopeAimUpdatePayload` stays on `ClientTickEvent.Post` (20 Hz), not the new frame hook — the server needs the aim for capture and persistence, not for smoothness. Server still re-clamps via `setClampedAim`. | `client/TelescopeCamera` | 3 |
| 8 | **Stop the server's copy from fighting the client's.** The client's per-frame write in step 4 already wins for the camera (it runs after packet handling), but the mount's *rendered* tube reads the same fields — override the client-side application of incoming position/rotation sync on `TelescopeMountEntity` so the local view is not re-jittered between frames. | `telescope/TelescopeMountEntity` | 4 |

### 2.3.4 Test plan (rule 12), and what honestly cannot be tested

**Unit — pure, and the load-bearing half of this whole section:**
1. `eyeOffsetFromPivot` fed the tube axis `(0, 1, 0)` reproduces `directionFromRotation` exactly, for
   a spread of (yaw, pitch) — the §2.3.2 cross-check, as an executable test rather than arithmetic in
   a document.
2. The six worked rows of the §2.3.2 table, as fixed points — a sign or axis error in the rotation
   fails them immediately.
3. Zenith-to-horizon travel changes **both** `y` and `z` (the request's own requirement), and yaw ≠ 0
   distributes the horizontal component into `x` and `z`.
4. Clearance, **each part checked in the frame it actually lives in** (PLAN.md rule 82 — writing
   this sweep the obvious way, everything in world space, reported a false 0.096-block minimum
   against a yoke arm that rotates with the eye and can never actually reach it): static
   plinth/cap/post/collar swept over all yaw × pitch in world space, rotating yoke arms swept over
   pitch in the azimuth frame. Assert margin > the 0.05-block near plane throughout; the numbers
   above give 3.31× as the tightest. This is the test that would have caught the straight-through
   failure — *"вижу текстуру телескопа на весь экран"* — before a human ever saw it.

**Gametest — the server half, unchanged in shape from the five that already pass:** session
ownership, refusal of a second observer, aim persistence across leaving and returning, discard on
block break, plus new coverage for the sneak-exit payload and the walk-away timeout.

**Not testable here, and not to be claimed as fixed without it (rules 4, 76, 79, 81):** whether the
camera is smooth, whether the body is actually hidden, whether the eye is actually clear of the
model. Four rounds have now confirmed that no gate in this project opens a window. Every step above
is either arithmetic that a unit test can pin down or a line quoted from vanilla — but the verdict
is a `runClient` look, and this document should not record any of §2.3 as *working* until one
happens.

---

## 3. Sub-part T2 — the eyepiece: a real render, thinly framed

| | |
|---|---|
| **Does what** | Narrows the field of view for real (matching the Spyglass's own mechanism) and draws a thin circular eyepiece rim plus a reticle on top of the resulting real frame |
| **Player does what** | Nothing beyond T1's seating — this is what they see the instant they are seated |
| **Player sees what** | The real world, narrow-FOV, exactly as it actually is along the telescope's current aim: open sky and the real starfield if the tube is clear, or the real ceiling/rock/cloud close up if it is not — because that is what is actually there, not a stand-in colour for it |
| **Learns it how** | Recognising "I am looking through something narrow" needs no text — the ring frame alone reads as an eyepiece the same way the Spyglass's square vignette already reads as one, and this project already has that comparison point live in the same game |
| **Fails how** | N/A by construction — see T3, occlusion is not a separate failure state to render, it is the honest picture |
| **Proven how** | The FOV divisor and the ring geometry are `runClient`-only (rule 4), named rather than skipped. What a unit test *can* hold: the reticle-colour and hold-bar-arc functions in §4, which are pure given a closeness value |

### 3.1 What is drawn on top, and why so little

Only three things sit above the real render, all client-local reads of the same pure functions the
server re-derives at capture time (rule 46: one truth, read twice) — never a second copy of state:

1. **A real vignette**, not a thin decorative ring and not v1's four filled rectangles either.
   The first redraw of this (a dotted ring, then a denser/brass-coloured dotted ring) was itself
   called out as not actually a vignette: *"винётка = черное вокруг самой трубы чем ближе к центру
   тем более видно становится"* — black around the tube itself, becoming progressively more
   visible toward the centre. `TelescopeHud.drawVignette` now draws exactly that: a real radial
   darkening (reusing `BreathHud.drawVeil`'s own proven nested-band technique, already shipped
   elsewhere in this codebase for the same "vision narrows toward a centre" shape), full black at
   the screen edge, fading to fully clear at `CLEAR_RADIUS_FRACTION` of the shorter screen
   dimension. No ring primitive is drawn any more — the darkening itself is what reads as looking
   through a tube.
2. **A reticle** at the ring's centre, unchanged in *behaviour* from v1 (grey while blocked, warming
   through amber to green as `TelescopeSearch.closeness` climbs) — this part of v1 was never the
   complaint, only its rectangular home was.
3. **A thin progress arc** traced around the inside of the ring while a hold is in progress, replacing
   v1's separate bar drawn below the viewport — the same `TelescopeSearch.advanceHold`/`LOCK_TICKS`
   data, presented as part of the ring rather than as a floating gauge with no relationship to it.

## 4. Sub-part T3 — occlusion is now the real world, not a red wash

`sim/optics/LineOfSight` and `telescope/TelescopeOcclusion` are unchanged — the raycast and its
pure "did this reach open sky" decision still exist and still gate whether a search/hold is even
possible. What changes is presentation: v1 painted a translucent red wash over the vignette when
blocked. **v2 does not need to paint anything for "blocked," because the real render already shows
the real obstruction** — a player who puts a telescope under a roof sees, close up and unmistakably,
the actual ceiling block, the same way looking down a real cardboard tube at a wall shows you a wall.
The reticle still needs to say "there is nothing here to search" distinctly from "there is sky but
you are off-target," since both can look similar at a glance (a dark night sky vs a dark ceiling) —
that distinction stays exactly where it already lived, in the reticle's own grey-vs-amber-vs-green
state (§3.1.2), not in a second overlay.

| | |
|---|---|
| **Does what** | Gates whether the closeness search (§5) runs at all, using the existing raycast + weather predicate |
| **Player does what** | Nothing extra |
| **Player sees what** | Whatever is actually there. A blocked line of sight is indistinguishable from reality because it *is* reality |
| **Learns it how** | The same way a person using a real telescope indoors learns it: by seeing a wall |
| **Fails how** | N/A — see above |
| **Proven how** | Unchanged from before: `LineOfSightTest`, mutation-verified, already exists and is not touched by this rewrite |

## 5. Sub-part T4 — search feedback and lock-on capture (unchanged math, unchanged verb)

`sim/optics/TelescopeSearch` and the lock-on capture flow are **not** part of what was rejected and
are not being redesigned here. Restated only to keep this document a complete picture of the loop:
panning the scope moves the reticle's warmth (`closeness`), holding on target for `LOCK_TICKS`
completes a capture, drifting off target resets the hold to zero, and a completed hold sends
`TelescopeCaptureAttemptPayload` exactly as it already does — the server re-derives occlusion, angle
and target fresh rather than trusting the client's hold completion (unchanged, and correct).

## 6. Sub-part T5 — the block: a real telescope silhouette, not a plinth and a post

**Rejected outright, not "needs polish":** the current `TelescopeBlock` shape (a wide low box plus
a centred square column) and its texture (`textures/block/telescope.png`, a reused 16×16 stand-in
never drawn for this block) read as a generic pedestal with a pipe on it, and the user's own words
were "модель телескопа говно полное" — this is not a shape or a texture worth iterating on, it is
being replaced by a real silhouette, checked against real telescopes before any Minecraft JSON is
written (rule 8's "design before code" applied to art, not only to mechanism).

### 6.1 What real telescopes on mounts actually look like, checked rather than invented

An altazimuth-mounted refractor — the honest, simple shape a ground-tripod mount (`GROUND_TRIPOD`,
the only limits profile that exists today) should read as — has four legible parts, in every real
example found:

1. **A base** the whole thing stands on — a tripod or a solid pier, low and wide relative to
   everything above it, exactly the "wide plinth" instinct the current block already had half
   right.
2. **A vertical axis** (a pillar, or the tripod's own head) the tube swings *left and right* around
   — thin, clearly a post rather than a wall, in every reference image found; the current block's
   central column is structurally the right idea, just alone and un-articulated.
3. **A fork or yoke** at the top of that axis that the tube pivots *up and down* in — this is the
   part totally missing from the current model, and its absence is why the current shape reads as
   "post with a pipe" rather than "instrument": there is no visible mechanism for the tube to aim
   with.
4. **The tube itself**, long and thin relative to the base, with two ends that do not look the
   same: a wider ring at the objective (front, light-gathering) end, and a narrower fitting — a
   focuser knob or a perpendicular eyepiece nub — at the back end the observer's eye goes to. A real
   telescope silhouette is instantly asymmetric front-to-back; the current model's uniform column is
   the second reason it reads as a pipe rather than an instrument.

### 6.2 The new block, decomposed

| | |
|---|---|
| **Does what** | Gives the telescope a silhouette that reads as an aimable optical instrument from any angle, matching the real camera pivot point T1 actually uses |
| **Player does what** | Places it; sees it before ever right-clicking it |
| **Player sees what** | A low base, a thin vertical post, a fork cradling a long asymmetric tube — and, if the block-entity-renderer half of this ships, **the tube visibly pointed at whatever it is actually currently aimed at**, live, for every telescope on the server, not only the one a player is seated at |
| **Learns it how** | The shape alone says "this is meant to be aimed," the same non-verbal read a real telescope gives a person who has never used one |
| **Fails how** | N/A — a static model has no failure state of its own |
| **Proven how** | Geometry is `runClient`/screenshot-checked (rule 15: check the geometry, not the screenshot, applies to whether the *box coordinates* match a reviewed prototype — see §6.3 — not to whether it "looks nice," which stays a human judgement) |

### 6.3 Iteration order — a 3D prototype before a single Minecraft JSON line

Per this session's own standing instruction: a proportion-matched Three.js prototype (same cuboid
coordinates the eventual `models/block/telescope.json` will use, same 16-unit block scale) is built
and shown before any real model file is written, and the silhouette is approved there, where a
camera can be orbited and a coordinate tweaked in seconds, not by re-exporting a Minecraft resource
pack blind. See the artifact accompanying this document's delivery.

### 6.4 Live orientation — decorative-vs-real, resolved in favour of real

Per this project's own standing rule that a control whose value is already derivable should not
also be a separate hand-authored decoration: the tube's pitch/yaw is `TelescopeMountEntity`'s own
rotation (§2.1), a real simulated value that already exists for every telescope with an active
observer — unaffected by §2.1's v3 rewrite (riding retired, `advanceAim`/`setClampedAim` replacing
`onPassengerTurned`): this section's own claim was always about the *mount's* rotation, which is
still the one thing every version of this mechanism has kept as real, synced, server-authoritative
state. A `BlockEntityRenderer` that reads it and rotates the fork+tube model parts accordingly
(the same "BER rotates a model part per live state" recipe this project already uses elsewhere) is
therefore the correct default, not a stretch goal invented for its own sake — the alternative (a
tube that never visibly moves) would be manufacturing a decorative control that contradicts a real
one sitting right next to it.

**Revised after playtest — an idle telescope's rest angle is real, saved state, not a neutral
default.** This section originally argued an unoccupied tube rests at `GROUND_TRIPOD`'s own zero
"since idle state is not simulated once nobody is seated." Direct request reversed that: *"хочу
что-бы телескоп сохранял позицию в которой его оставили когда вышли."* `TelescopeBlockEntity`
(new — §7's registry table) now remembers the last aim a rider left it at, and a freshly-spawned
`TelescopeMountEntity` starts there instead of at the mount's neutral zero when a saved aim exists.
The BER's own job is unchanged by this — it still just reads whatever `TelescopeMountEntity`'s
current rotation is — but that rotation is no longer guaranteed to be the neutral rest pose the
moment a telescope is first looked at after being idle.

**Built.** `TelescopeBlockEntityRenderer` (`client/render`) now owns the yoke and optical-tube
geometry (`client/model/TelescopeModels`), split out of `models/block/telescope.json` — which
keeps only the plinth/cap/post/collar, the parts that never move. Two nested `poseStack` rotations
per frame: azimuth (`rotationY(-yawDegrees)`) at the collar's own top-centre pivot, then elevation
(`rotationX(pitchDegrees + 90°)`) at the trunnion pivot 1.7 pixels above it — worked by hand and
cross-checked against `TelescopeMountEntity.directionFromRotation`'s own already-proven yaw/pitch
convention (§2.1), not assumed. `extractRenderState` reads whichever source is honest for the
telescope right now: the live rotation of an occupied `TelescopeMountEntity.findAt` if someone is
aiming it, else `TelescopeBlockEntity`'s saved aim, else `TelescopeMountEntity.restRotation()` (the
same rest-angle formula `spawnAt` uses — one shared method, not a second guess, rule 46). Not
verified by a real `runClient` look yet — the trig is checked twice over on paper, not against an
actual screen; exact proportions and whether the two pivots visually line up with the fixed collar
still need the person who can actually see it.

**Found and fixed immediately after shipping — "камера где-то в блоках под землёй."** Both the live
seat tracking above and this BER's own `findAt` lookup read `telescopePos`, and that field had only
ever been a plain, unsynced `BlockPos` — correct by accident for two phases because its only readers
ran server-side. The instant a client-side reader existed (either of these two), the client's own
`TelescopeMountEntity` instance answered with `BlockPos.ZERO` on every read, and every seated
player's camera warped to world-origin-plus-an-offset. PLAN.md rule 77. Fixed by moving it onto
`SynchedEntityData` (`DATA_TELESCOPE_POS`), guarded by
`TelescopeMountEntityTest.telescopePosIsNotAPlainInstanceFieldOnTheMountEntity`.

### 6.5 A lens change has to be visible, or the model is lying about what state it is in

§2c ([astra-research.md](astra-research.md)) adds real, distinct filter lenses. Rule 9's own
standard (a stateful thing exposes its state) applies to this exactly the way it applies to
anything else this project builds: a telescope with an H-α filter installed and one with none (or a
different filter) installed are in genuinely different states, and per this session's own direct
request — *"хочу что-бы на модельке реально было видно что линза поменяна"* — that difference has
to be visible on the block itself, not only discoverable by trying to use it.

The natural place is the objective end: §6's own model already gives the lens a real element (the
`#glass` texture, §6.2) sitting in front of the tube. A filter physically clips onto or replaces
that same element on a real telescope, so the model's own lens element swapping colour/texture per
installed filter — a plain broadband lens reads as clear/neutral glass (the existing `telescope_
glass` texture), an H-α filter reads with a real red cast (matching `WavelengthColor`'s own H-α
colour, the same "the colour is derived from the physics, not chosen" rule this tier already keeps
everywhere else), an [O III] filter a real teal cast — is not a new mechanism, it is the same "swap
which texture a face points at based on state" every other stateful block in this project already
does, applied to one already-existing element instead of the whole model.

## 7. What happens to the block/item registry

| Old (v1) | New (v2) |
|---|---|
| `TelescopeBlock.useWithoutItem` toggling a client-only `TelescopeHud` boolean | `useWithoutItem` requests a seat: spawns/finds the telescope's `TelescopeMountEntity` and calls `player.startRiding` server-side |
| `TelescopeHud` (client singleton: `aimedTelescope`, `holdTicks`, render) | Split: `TelescopeMountEntity` (real entity, server-authoritative rotation) + a thinned `TelescopeHud`/`TelescopeEyepieceOverlay` that only draws the ring/reticle/arc and no longer owns any aim state itself — the aim *is* the entity's rotation, read, not tracked a second time |
| `models/block/telescope.json`, `textures/block/telescope.png` | New model + new texture, §6 |
| `sim/optics/*`, `sim/magic/*`, `TelescopeCaptureAttemptPayload`, `ClaimResolvePayload` | **Unchanged** |

## 8. Test plan (rule 12), by sub-part

**T1 — seating. Built and green:** `gametest/PlayerScenarios` —
`scenario_telescope_seats_a_player_who_right_clicks_it`,
`scenario_telescope_refuses_a_second_rider`,
`scenario_breaking_an_occupied_telescope_ejects_the_rider` — entered through `rightClick`, the same
door-simulating helper every other block scenario in this file uses (rule 13), not a direct call
into `TelescopeBlock`'s own Java. *Variants covered:* an unoccupied telescope; one already occupied
by another player; the block broken while occupied. *Variants not yet covered, named rather than
silently skipped:* the player sneaking while seated (this is `Entity#canRide`'s own vanilla check,
exercised implicitly by "not forced" in `TelescopeBlock`, but no scenario asserts it directly yet);
"walk away" is not a real variant — riding moves with the mount, so leaving is sneak-to-dismount, a
vanilla-generic behaviour this document has not independently verified against decompiled sources
(§9 open question, new). *Then proved it can fail, for real, not hypothetically:* the very first
run of these three scenarios failed outright — not a planted mutation, an actual bug
(`EntityType.Builder.noSave()` silently breaking `Entity#startRiding` on the server; PLAN.md rule
75) — found, diagnosed against decompiled `Entity.java`/`EntityType.java`, and fixed before these
scenarios ever went green, which is a stronger proof than a mutation deliberately introduced and
reverted.

**T1.2 — the clamp still governs the mount entity.** *Variants:* desired direction straight down; a
desired direction sweeping through the zenith. *Expected outcome:* identical to the existing,
unchanged `TelescopeMountTest` — this leaf's own new test only needs to prove the **entity's**
rotation after a tick equals `TelescopeMount.clamp`'s own output for the same inputs, i.e. that the
wiring did not silently reimplement or drop the call. *Then prove it can fail:* have the wiring call
a stand-in that ignores the clamp and confirm the wiring-level test (not `TelescopeMountTest`, which
would still pass) goes red — this is rule 13's exact trap otherwise: the math test staying green
while the real door is broken.

**T2/T3 — real render.** Deliberately uncovered per rule 4 (no automated gate draws a frame); a
`PLAYTEST.md` entry per rule 15's own convention, checked by eye against real occlusion cases (roof,
storm, clear night) once T1 exists to seat a player at all.

**Confirmed working as designed, not a bug, after being flagged in playtest** — "разрешает зайти в
телескоп даже если блоки вокруг и над ним" (seating is allowed even with blocks around and above
it). §4 argues this directly: seating is never gated on a clear sky, because the real render already
shows the truth the instant you look — a telescope boxed in under a roof shows the roof, up close,
which is the honest picture, not a withheld interaction. Restated here because a real player's first
reaction to seeing it was "is this a bug," which means §4's own reasoning needs to actually reach the
player somehow (a tooltip, a codex line) rather than living only in this document — named as a real
gap, not fixed blind.

**T5 — model geometry.** The prototype's own box coordinates (§6.3) are the thing rule 15 asks to
check — once approved in the artifact, a plain assertion that `models/block/telescope.json`'s
`elements` match those coordinates (not a screenshot, arithmetic) is the guard; mutate one box's
`to` value and confirm it goes red.

---

## 8a. Auto-tracking — closing a real gap, without making the search free

Requested directly, with its own explicit caveat: *"возможность авто наведения (только это надо
както обыграть чтобы слишком просто не было)"* — auto-tracking, but not as a free win. The real
astronomy answer to "not too easy" is already sitting in this codebase, unused: `SkyRotation` makes
the sky genuinely drift over game time, and nothing today does anything about it once a player is
locked on. A stationary aim slowly loses tolerance as the target's own `currentDirection` moves out
from under it — holding a lock during a long research session already means periodically nudging the
aim to compensate, whether or not anyone designed that as a feature.

**The real distinction this maps onto:** a plain alt-az mount needs a human correcting for the
sky's own rotation continuously; a clock-driven (or "GoTo") equatorial mount counteracts it
automatically once pointed at a real target — and critically, **neither kind of mount finds the
target for you.** Auto-tracking answers "can I stay," never "where do I look." That is the whole
answer to the caveat: the skill this document already built — searching, closing in, holding
(§5, unchanged) — stays exactly as hard; what a tracking upgrade removes is only the tedium of
babysitting drift afterward, which is genuinely a different, lesser skill in real astronomy too.

### 8a.1 Rule-10 table

| | |
|---|---|
| **Does what** | Once a lock is genuinely achieved (§5's existing hold-to-capture, unchanged), a tracking-equipped mount keeps re-aiming itself at `SkyRotation.currentDirection(target, gameTime)` every tick, countering drift without further player input |
| **Player does what** | Finds and locks a target exactly as before; nothing new to learn for the hard part. Engaging tracking afterward is a deliberate act (a key or a right-click while locked), not automatic |
| **Player sees what** | An untracked mount's reticle warms and cools as the player corrects for drift by hand; a tracked one holds its lock silently, freeing the player to work the decode/atlas side of the loop instead of babysitting aim |
| **Learns it how** | The same "this one holds itself, that one does not" comparison a real amateur astronomer learns the first time they use a driven mount after a plain one |
| **Fails how** | A tracking upgrade with no lock yet achieved does nothing — it has nothing to hold onto; this is not a shortcut around search, only around maintaining a search already won |
| **Proven how** | The tracking tick's own formula (`aim := currentDirection(target, gameTime)`) is a pure function already fully covered by `SkyRotationTest`; what needs a new test is only the *gate* — that tracking never engages before a real lock, and never substitutes for one |

### 8a.2 What is deliberately not decided here

1. **What the upgrade actually is** — a craftable mount part, a claim-gated recipe (matching §2b's
   own lens-tier precedent), or both. Not chosen; needs its own leaf.
2. **Whether tracking degrades or costs anything ongoing** (a real clock drive needs periodic
   correction/maintenance too) — a genuine tuning question, not answered by guessing here.
3. **How re-lock is required after a target sets or the player moves the mount manually** —
   tracking should not survive an unrelated re-aim silently; the exact boundary is a leaf decision.

## 9. Open questions, named rather than guessed at

1. **Closed.** `ViewportEvent.ComputeCameraAngles` exists and fires every frame from
   `Camera.alignWithEntity`, confirmed by reading `net/minecraft/client/Camera.java` directly
   (§2.1's confirmation block). No `MouseHandler` interception is needed at all — the delta-steal
   approach in §2.1 reads the player's own post-turn rotation instead of intercepting the turn.
2. **Closed by [astra-research.md](astra-research.md) §2b.** Answered as real optics (surface
   brightness), not an arbitrary tier: `NamedSkyObjects.requiredLensTier` gates which objects a
   capture can complete, `TelescopeMount`'s own slew geometry is unaffected.
3. **What replaces the debug shortcut for testing capture without seating** — v1's own answer
   (a debug command that force-writes a `CapturedSpectrum`/captured-target into `ResearchState`
   directly, honestly labelled as a shortcut, never the only door) still stands and is unaffected by
   this rewrite.
4. **Closed, then half-reversed by direct request.** `TelescopeMountEntity` the *entity* still does
   not persist: `shouldBeSaved()` returns `false`, and building this surfaced PLAN.md rule 75 —
   `EntityType.Builder.noSave()` looked like the same answer and instead broke
   `Entity#startRiding` outright; the per-instance override was the one that worked without side
   effects. What *does* now persist is the aim it last held, via `TelescopeBlockEntity` (§6.4,
   §7) — the entity stays ephemeral, the fact about it does not.
5. **`Entity#canRide`'s sneak-to-dismount is assumed, not verified against decompiled sources.**
   Vanilla is well known to dismount a rider on the sneak key generically (boats, horses, minecarts
   all do it with no per-vehicle code), and nothing about `TelescopeMountEntity` opts out of that
   path — but unlike every other claim in this document, this one has not been read out of
   `LocalPlayer`/`Minecraft`'s own input handling, only trusted from general knowledge of the
   engine. Named honestly (rule 2) rather than asserted as checked; a real `runClient` sneak-press
   while seated is the cheap way to confirm it before relying on it further.
6. **Closed twice over — first the clipping, then the follow-up it exposed.** Playtest via F5: "я
   сижу прям на нём, а не за ним." The old eyepiece position sat the rider dead-centre on the
   post/collar/yoke column; a fixed `SEAT_BACK_OFFSET`/`SEAT_HEIGHT` behind the block's own static
   `FACING` fixed the clipping but immediately exposed the obvious next question — a fixed offset
   does not follow a tube that can now turn. Direct follow-up: *"когда крутишь трубой персонаж тоже
   сзади за ней крутится."* `TelescopeMountEntity.getPassengerRidingPosition` now overrides
   vanilla's own per-tick passenger-position hook and recomputes the seat live from
   `TelescopeMount.observerOffset(getYRot(), SEAT_BACK_OFFSET)` — the rider swings around behind
   the tube's current azimuth every tick, not a value fixed once at spawn. §6.4's BER is now built
   too, so the seat and the tube it stands behind are both driven by the same live rotation.
7. **Closed — the full vanilla HUD, held item, and vanilla's own crosshair were all still visible
   while scoped.** Playtest: "видно полный худ", "если взять газовый анализатор его тоже видно
   будет". `RenderGuiLayerEvent.Pre` now cancels the vanilla layers named in
   `TelescopeHud.HIDDEN_WHILE_SCOPED`; `RenderHandEvent` now cancels the held-item render. **Not
   closed:** Jade's own tooltip ("ещё и jade видно") — third-party, no attempt made to reach it,
   named rather than silently left.
8. **Closed — `GROUND_TRIPOD` itself sat exactly at the one direction where yaw is undefined.**
   Playtest: "неудобная сенса." Two real, separate causes, both fixed: (a) the raw, un-scaled turn
   rate did not compensate for the eyepiece's own narrowed FOV, sweeping the same angular movement
   across a much larger fraction of a much smaller view — fixed by `TelescopeMountEntity`'s
   `SENSITIVITY_SCALE`, tied to the same `FOV_DIVISOR` the eyepiece narrowing itself uses (rule 46);
   (b) `GROUND_TRIPOD`'s own limits had no zenith dead zone (`Limits(0.0, 90.0)`), so a fresh mount
   started every session sitting exactly at the pole, where yaw is not a well-defined angle at all —
   confirmed directly by a gametest turning yaw there and finding the real direction did not move.
   Fixed to `Limits(5.0, 90.0)`; `TelescopeMountTest.groundTripodItselfHasARealZenithDeadZone` holds
   it. Neither fix is a tuned playtest number yet (rule 41 applies to both `SENSITIVITY_SCALE` and
   the dead-zone width) — they are the right *shape* of fix, confirmed to compile and pass, not yet
   confirmed to *feel* right by the person who reported the problem.
9. **Closed — the mount held the correct saved aim the whole time; the rider was just never shown
   it.** Reported directly: "позиция в которой оставлен был телескоп не сохраняется туда засовывается
   реальная позиция камеры игрока когда ты в неё заходиш." `spawnAt` restored the saved-or-rest
   rotation onto the *mount* correctly (item 4/§6.4), but `beginTracking` — called the instant a
   player sits down — only ever read the *rider's own* pre-existing rotation, never wrote the mount's
   onto them. Since the camera reads the passenger's rotation, not the mount's (§2.1's confirmed
   mechanism), the view stayed wherever the player was already looking until their first subsequent
   mouse move, which then jump-snapped to the correct aim rather than starting there — read from a
   distance as "still on the character, not attached to the telescope." Fixed: `beginTracking` now
   snaps the rider's rotation to the mount's before recording the sensitivity baseline. PLAN.md rule
   78; the existing `telescopeRemembersItsLastAimAfterTheRiderLeaves` gametest had only ever checked
   the mount's own rotation, never the rider's — extended to check both. **Superseded by item 10**:
   this fix was real, but "the camera reads the passenger's rotation" — the premise both this item and
   §2.1's original mechanism rested on — turned out to be wrong.
10. **Closed — item 9 fixed a real bug in a mechanism the camera was never actually reading.**
   Reported directly, after item 9 shipped and changed nothing visible: "камера все ещё не прикреплена
   к телескопу а все ещё на персонаже... я точно знаю что в новой версии майнкрафта можно отделить
   камеру от персонажа." §2.1's correction and PLAN.md rule 79 have the full account:
   `Camera`'s own `entity` field is set once to the player and is never changed by riding anything —
   every vehicle in the base game depends on exactly that. The real fix is `TelescopeCamera` calling
   `Minecraft#setCameraEntity(mount)`, the same mechanism spectator mode already uses. No automated
   guard exists for this class of bug (rule 76's own limit — nothing here opens a window); a real
   `runClient` look is the only check left.
11. **Closed — the eye landed inside the eyepiece cell's own solid geometry.** Reported directly
   after item 10 shipped: "мгновение вижу небо, а потом камера как-будто уезжает назад и вижу текстуру
   телескопа на весь экран." The mount became the real camera entity positioned at the azimuth pivot
   — which is also almost exactly where `TelescopeModels.tube()`'s eyepiece-cell box sits, a *filled*
   cube, not a hollow bore. `TelescopeMountEntity.eyePosition()` now pulls the eye back and up clear
   of it, reusing the same azimuth-only `TelescopeMount.observerOffset` the rider's own body already
   uses to clear the post/collar/yoke column (`EYE_BACK_OFFSET`, smaller than the rider's own
   `SEAT_BACK_OFFSET` since the eye only needs to clear the small eyepiece cell) — deliberately not a
   pullback along the tube's full 3D aim direction, which at rest (aiming straight up) would pull the
   eye straight down into the azimuth post instead.
12. **Closed — a telescope's saved aim never reached a client that was already connected when it was
   re-aimed.** Reported directly: "повертел камерой вышел из телескопа визуально телескоп никак не
   поменял позицию." PLAN.md rule 80 has the full account: `TelescopeBlockEntity.saveAim` called
   `setChanged()`, which only marks a chunk dirty for disk saving — reaching an already-connected
   client needs `Level#sendBlockUpdated` plus a real `getUpdateTag`/`getUpdatePacket` override,
   neither of which existed, because every other stateful block entity in this project had always put
   its client-visible state on the blockstate itself (synced for free) rather than block-entity NBT.
   Now overridden, delegating to the same `saveCustomOnly`/`loadCustomOnly` disk-persistence code
   rather than a second serialization.
13. **Closed — items 9 and 10's own riding-based fixes were correcting a mechanism that never
   carried the camera in the first place, on a real client.** Reported directly after item 10
   shipped: "камера не двигается в телескопе только голова персонажа," then explicit instruction:
   "тебе надо позицию камеры просто менять а не как на лошади ездить." §2.1's v3 rewrite and
   PLAN.md rule 81 have the full account: riding is retired entirely — the observer's own entity is
   never a passenger of anything, `client.TelescopeCamera` points the camera at the mount directly
   (`Minecraft#setCameraEntity`, rule 79's own correctly-diagnosed mechanism, now triggered by the
   click itself rather than a mount/dismount event), and rotation input is read from the player's
   own per-tick rotation delta and applied via the new `advanceAim`/`setClampedAim`, synced to the
   server through a new `TelescopeAimUpdatePayload`. The exact reason the riding-based mechanism
   never worked on a real client, despite reading correctly against decompiled sources, was never
   conclusively identified — named honestly rather than replaced with an invented root cause.
14. **Closed — v3's own execution (input rate, interpolation, exit, own-body visibility) rewritten
   as v4 (§2.3).** Reported directly after v3 shipped, three symptoms at once: "очень сильно
   дергается камера… я могу посмотреть сам на себя… не могу выйти из телескопа." Root-caused against
   decompiled sources rather than guessed at (§2.3.0): input harvested at tick rate while
   `MouseHandler` turns the player once per *frame*; `setOldPosAndRot()` called at tick rate,
   destroying `Camera`'s own per-frame interpolation; a deliberate NeoForge patch rendering the
   local player the instant the camera looks elsewhere; and the crosshair raycast originating from
   the camera entity itself, permanently out of reach of the telescope block once scoped. All four
   fixed in §2.3.3's eight steps — frame-rate harvesting and placement, a client-owned unclamped aim
   accumulator immune to server resync by construction, a local-only render cancel, and sneak/
   walk-away as the real exit doors. PLAN.md rule 82 (a clearance sweep has to check rotating parts
   in their own frame) and rule 83 (a "does the eye clip solid geometry" check has to exclude the
   telescope's own collision shape, caught by all five gametests failing at the first click) were
   both found and fixed during this same pass. Implemented and green on every automated gate this
   project has; confirmed by the real `runClient` look item 15 records — recorded as closed here
   because the *known* bugs from the v3 report are addressed, with the actual smoothness
   confirmation carried by item 15 rather than duplicated here.
15. **Closed — the first real `runClient` look on v4, two more bugs found and fixed.** The
   observer's own view: "камера плавная всё хорошо" — confirmed working. Two things it was never
   possible to catch without a human watching a real client: (a) "мир типо смещается на пару
   пикселей и миллисекундно сразу на место возвращается" — `RenderFrameEvent.Pre` (input) turned
   out to fire *after* `ComputeCameraAngles` (placement) already ran for the same frame, not
   before as §2.3.3 assumed; reading `Minecraft.renderFrame` directly (rule 2) found
   `GameRenderer.update()` — which posts `ComputeCameraAngles` — runs strictly before
   `ClientHooks.fireRenderFramePre`, so input harvested there was always one frame stale. Fixed by
   merging both into the single `ComputeCameraAngles` handler, the one hook actually proven to run
   at the right moment (PLAN.md rule 84). (b) "в мультиплеёре сама моделька телескопа двигается
   типо не гладко а как будто бы фпс ей мало" — a *second* client watching the session sees this
   mount's rotation purely through vanilla's own network-sync path, which
   `Entity#getInterpolation()` returning `null` by default leaves completely unsmoothed. Fixed with
   vanilla's own `InterpolationHandler`, unmodified (PLAN.md rule 85) — free for the observer
   (their own per-frame push always overwrites it the same frame), real for everyone else. Both
   bugs shared the same root limit this document has now named four times over (rules 76, 79, 81,
   84, 85): nothing this project runs before a human plays has a render thread, or a second real
   client, to see either of them with. **Re-tested after both fixes, using the project's own
   two-client setup (`runClient`/`runClient2`, build.gradle): "всё работает и в мультиплеёре всё
   нормально."** §2.3 is confirmed working, not merely implemented — the first sub-part of this
   whole document's own T1 to close on both counts.

## 10. Phase plan

| # | Step | Depends on | Ships |
|---|---|---|---|
| 1 | **Done.** §2.1's NeoForge hook points verified against decompiled sources (rule 2) — `ViewportEvent.ComputeCameraAngles` real, no mixin needed anywhere in the mechanism | none | the risk in §0.1/§9.1 closed before code, not during it |
| 2 | **Built.** `telescope/TelescopeMountEntity` (zero-size, no physics, single passenger, ephemeral); `TelescopeBlock.useWithoutItem` seats/unseats via real riding, refuses an occupied telescope, discards a spawned-but-unridden mount. **Crashed a real client on first use** (PLAN.md rule 76 — a registered `EntityType` with no registered renderer NPEs the instant a player is near one; every automated gate, including `runGameTestServer`, is structurally blind to this since none of them run a render thread) — fixed by registering vanilla's own `NoopRenderer`, guarded by `EntityRendererCoverageTest` | 1 | real position transfer — a seated body is now genuinely riding, not a client-only toggle |
| 3 | **Built.** `onPassengerTurned` clamps the rider's own rotation (no `ComputeCameraAngles` override needed after all, §2.1's "found while implementing"); `ViewportEvent.ComputeFov` narrows the real view; `TelescopeCaptureAttemptPayload` re-clamps server-side before trusting a direction | 2 | the actual fix for "camera never moved" |
| 4 | **Built, revised after playtest.** Reticle/progress-arc overlay (§3) plus a real vignette (`TelescopeHud.drawVignette`) replacing both v1's filled rectangles and this rewrite's own first-pass dotted ring — a ring was named honestly as not-yet-real art (rule 8), and the direct correction *"винётка = черное вокруг самой трубы"* replaced it with the nested-band radial darkening this section now describes | 3 | the actual fix for "picture slapped on the screen" |
| 5 | **Built, then trimmed.** `models/block/telescope.json` now holds only the plinth/cap/post/collar (the parts that never move) — the yoke and optical tube it originally also held moved to step 6's `TelescopeModels`/BER once that was built, so the shape could actually turn. Three procedurally-generated block textures became one (`telescope_brass`, kept for the static parts; `telescope_barrel`/`telescope_glass` retired as dead weight once nothing referenced them, `tools/textures.py`) plus one new entity texture (`telescope_tube.png`) for the moving parts | none (parallel to 1–4) | the actual fix for "модель телескопа говно полное" — pending the user's own `runClient` look, the one check nothing here can substitute for |
| 6 | **Built.** `TelescopeBlockEntityRenderer` driving the tube's live orientation from whichever rotation is honest right now (§6.4) — direct request, *"надо сделать чтобы труба крутилась."* Held back a full pass past step 5 on purpose (stacking an unverified rendering layer on an unverified one is the mistake this document exists to stop repeating) until the static model itself had shipped; the trig composing the two `poseStack` rotations is checked twice on paper against `directionFromRotation`'s own proven convention, not against a real screen — that check is still owed | 2, 5 | the model stops being static once the mechanism it represents is real |
| 7 | **Built — step 2/3's riding replaced entirely (§2.1 v3, PLAN.md rule 81).** `TelescopeMountEntity` is no longer ridden; `client.TelescopeCamera` (rewritten) points `Minecraft`'s camera at it directly on the same right-click, and rotation input is read from the player's own per-tick delta (`advanceAim`) instead of `Entity#turn`'s vehicle hook, synced to the server via the new `TelescopeAimUpdatePayload` (`setClampedAim`). All five telescope gametest scenarios rewritten against the new API and passing | 2, 3 | the actual fix for "camera does not move in the telescope, only the character's head" — still pending the one `runClient` look nothing here can substitute for |
| 8 | **Built — v3's own execution rewritten as v4 (§2.3, §9 item 14).** Input harvesting and camera placement moved to frame rate (`RenderFrameEvent.Pre`/`ViewportEvent.ComputeCameraAngles`); the client owns its own unclamped aim accumulator instead of reading the entity's own (possibly server-stale) rotation; a star diagonal added to `TelescopeModels.tube()` so the eye has somewhere real to sit near the zenith instead of inside the azimuth post; `RenderPlayerEvent.Pre` cancels the local player's own render while observing; sneak and walking away (new `TelescopeStopObservingPayload`) are the real exits, since the crosshair can never reach the block once scoped; a solid-block entry gate closes the "lets you in under blocks" item. PLAN.md rules 82 and 83 found and fixed during this same pass. All unit tests, all five telescope gametests, `runData` green | 7 | the actual fix for judder, seeing your own body, and being unable to leave — still, per §2.3.4's own rule, not to be called *working* until a real `runClient` look happens |

Nothing in T3/T4/T5 (occlusion predicate, search/hold math, capture payload, `ResearchState`
writes) moves — only the seating mechanism, the render, and the block's own shape and texture.
