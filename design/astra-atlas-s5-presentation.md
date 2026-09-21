# Leaf plan — S5: presentation — the frame, the furniture, the motion, the sound

Status: **partial — S5c started (sound, and the rail's first pulse).** `AtlasUi` plays real,
verified vanilla `SoundEvent`s client-side (`SoundSource.UI`, never a world sound) for the three
things that had none at all: `BOOK_PUT` when the screen opens, `BOOK_PAGE_TURN` on every
object/back navigation, `UI_BUTTON_CLICK` on every claim/rail selection — the exact gap this
document's own §1.5 found by grepping `SoundEvents.` across `client/` and getting nothing. S5c's
own motion-and-sound roster table (below) is not yet built as a real, checked data structure;
this is three real sounds wired at the three most-travelled navigation points, not the full
roster.

**§S5b's own headline idea — READY pulses, nothing else does — is real for the rail specifically**,
landed independently of the four-tab field §S5b's full table describes: the rail's own claim
diamond (`railMarker`) now breathes between dim and full, twice a second, exactly when
`ClaimProgress.READY`, through the same `DynamicTexture` discipline every other animation in this
file already uses — proven with a real mutation (source-scan test, planted and watched red before
being restored). This is *not* S5b's full shape/badge system: no squares-for-claims,
hexagons-for-instruments or corner badges exist yet, because those need nodes for kinds
(instruments, lines) the field does not have at all outside the rail's own text rows — that is
S4's four-tab restructuring, not an independent slice of S5b. S5a, and the rest of S5b remain:
leaf plan, written before code.

**S5d, partial — a first pass on "entry open/close" only, 2026-08-28.** Round-4 feedback ("мало
движения в целом") named that opening or switching a node/claim pane was the one interaction on
this screen with no motion at all — an instant swap, no matter how many times a player clicked
through nodes. `claimInfoPane`, `objectInfoPane`, and `spectrumStrip` now each start their pane
hidden and scaled to `PANE_SWITCH_START_SCALE` (0.97), then animate it to full opacity and scale
over `PANE_SWITCH_DURATION_S` (0.18s) via `StyleAnimation` — the same value-through-the-motion-
class mechanism §S5d's own rule requires, guarded by
`AtlasUiRebuildGuardTest.everyPaneSwitchAnimatesFromHiddenRatherThanSwappingInstantly` (planted
red, restored, per rule 12). **This is not §2.2's own "dim + book frame over the field" shape** —
it is a plain fade-and-grow, reusing the same treatment the initial atlas-open sequence already
gives node markers and the card itself, not the more elaborate dim-backdrop-plus-frame device
Thaumcraft's own entry transition uses. The other four items in S5d's list (stage completion,
tab change, page turn, atlas open's own hold-state device) are untouched by this pass. Whether a
0.18s fade-and-grow actually reads as enough motion, or whether it needs the fuller book-frame
treatment to satisfy "не так как я хотел", is unverified — no `runClient` session this pass
either.

Parent: [astra-atlas.md](astra-atlas.md) §S5. Answers demand 4's remainder — *"он красивеё раз в
1000"* — and this is the system where the honest limit matters most: **beauty is the one demand
no gate in this project can even partially check**, which is why every leaf below separates what
is provable (structure, state mapping, roster discipline) from what is not (whether it reads as
beautiful), and refuses to blur them.

---

## 1. What exists today, read from the source

- `AtlasMotion` is already the right shape and already MC-free: an animation roster as data the
  JUnit runner can hold. S5c extends it; it does not replace it.
- `ClaimProgress` (`UNSTARTED / PARTIAL / READY / HELD`) is the player-relationship fact S5b
  draws — and today it draws as a coloured diamond in a rail row. The four-state semantic is
  built and tested; the visual language for it does not exist yet.
- The liked backdrop is one composited PNG (340 × 210, `build_atlas_panel`: gradient, band, three
  glows, starfield, vignette, frame in one bake). Full-screen makes it soft; §7.1 already decided
  regeneration by the same generator, split into layers — S5a is where that happens.
- `_gilt_frame` exists in `tools/textures.py` and already draws the kind of fixed frame this
  shell needs; `UnlockToast` exists in `client/` and is the payoff presentation S5d consumes.
- No screen in the mod plays an interface sound; the four vanilla names the roster needs are
  verified present in 1.26 (`BOOK_PAGE_TURN`, `BOOK_PUT`, `UI_BUTTON_CLICK`,
  `AMETHYST_BLOCK_CHIME` — checked in the decompiled jar this session).
- The one implementation trap S1b found, restated where S5 hits it: `AnimationTexture` carries
  per-instance playback state and must be created once, never per frame; continuous brightness
  motion is a per-frame *value* from a supplier — a texture, never a rebuild (the
  `AtlasUiRebuildGuardTest` rule, unchanged).

## 2. The refusal, which is round 1's literal history

The lazy version of S5 is **"add more animation"** — round 1 asked for animation, got animation,
and round 3 still called it ugly. Motion is not beauty. Thaumcraft's devices (umbrella §2.2) are
beautiful because each one *says* something: the pulse means *you can act on this now*; the badge
means *there is an unread page here*; the parallax means *this field has depth and you are moving
through it*; the tick means *that requirement became true while you watched*. **Every entry in
S5c's roster names what it tells the player, and a motion that tells nothing gets cut** — rule
32's logic applied to animation, which is also exactly S1b's already-made refusal of animating
the unresolved state.

The second refusal: **Thaumcraft's costume.** No parchment, no hex grids, no aspect glyphs —
unchanged since round 2 and not reopened. What is taken is the information architecture and the
technique list, not the wizardry.

## 3. S5a — the frame and the layered backdrop

The liked picture stays the liked picture: `build_atlas_panel`'s own generator, invoked at the
full-screen size, **split into two layers** so parallax can move them apart — the star layer and
the nebulosity/frame layer at different pan rates (§2.2's two-layer parallax; the frame itself is
drawn *after* the field and never moves). Splitting a composite generator into layers is a real
change to a guarded generator (`GuiArtFreshnessTest`), not a resize — and the guard must keep
passing against the *new* layer manifest, which means the manifest is data the test reads, not a
count in a comment.

| | |
|---|---|
| **Does what** | Puts a fixed frame around the whole screen with the field moving in depth under it, using the backdrop the user already likes, regenerated rather than repainted |
| **Player does what** | Drags the field; the frame stays; the layers separate |
| **Player sees what** | Depth — the difference between a big picture and a place |
| **Learns it how** | The parallax *is* the lesson that the field is a space |
| **Fails how** | A layer split that changes the composite's look is a silent betrayal of "мне нравится фон" — the two-layer composite must be diffable against the old single bake at the same size before it ships (a one-run visual check, named here because it is exactly the kind no automated gate can do) |
| **Proven how** | The layer manifest is data, asserted against the generator; the parallax rates are constants in the MC-free motion class; the *look* is `runClient` and the user's memory of what they liked |

## 4. S5b — node furniture: shape, brightness, badges

**Shape = what kind of thing the node is** (the node's own mechanism), **brightness = the
player's relationship to it** (never the node's category) — the mapping that makes the field
readable before a single label is read:

| Shape | Means | Because |
|---|---|---|
| circle | celestial object | you point at it; it is a thing in the sky |
| square | claim | staged work with costs — Thaumcraft's own "square means work", carried over honestly |
| hexagon | instrument | it is made at a bench |
| small dot | spectral line | a fact of light, not a thing; deliberately lesser |
| shape + broken/pulsing outline | scheduled event | **hidden until its window opens** — Thaumcraft's HIDDEN device, and the honest map for something that does not exist in the sky yet |

Brightness, the four-way state (§2.2's measured starting numbers, per rule 41 — each stated as
the experience it is):

| State | Draw | What it tells the player |
|---|---|---|
| done (identified / held) | full | *yours* |
| available now (this stage's requirements are met) | pulse between dim and full, ~twice a second | *act on me now* — the single most important state on the field |
| reachable but incomplete | flat, dim | *known, not yet earned* |
| not yet reachable | flat, darkest, greyscale | *exists; not your concern yet* |

Corner badges, at half scale — the two §2.2 badges, each a sentence: **work here** (a stage's
requirements can be advanced now) and **unread here** (a page has changed since last opened).
Both are per-node booleans derived in the MC-free layer; neither is decoration.

The state derivation is a **pure, exhaustive function** `(node, ResearchState, Unlocks,
UnreadFlags) → Appearance(shape, brightness, badges)` — which is where `ClaimProgress` finally
becomes a visual language instead of a diamond, and where the object states (uncaptured dark;
captured-but-unidentified dim; identified full; **wanted by an available claim's stage → pulse**)
get one home instead of four spread across the screen class.

| | |
|---|---|
| **Does what** | Makes every node say what it is, where you stand with it, and where work waits — before any text |
| **Player does what** | Scans the field and finds the pulsing node in under a second — that scan is the whole design |
| **Player sees what** | A field that reads at a glance: shapes by kind, brightness by standing, two badges for where to go next |
| **Learns it how** | Shape and brightness before language — the same first lesson the sky itself teaches (four kinds moving four ways) |
| **Fails how** | Two distinct states mapping to one appearance is the silent failure — the exhaustive function test plants that exact mutation |
| **Proven how** | The appearance function is pure and exhaustive, impossible combinations included; the pulse period is a constant in the motion class; whether the field *reads at a glance* is `runClient`, and is the one question this leaf exists to answer |

## 5. S5c — the motion-and-sound roster

`AtlasMotion` gains sound roles alongside its motion entries. The roster is data in the MC-free
layer; each entry carries **what it tells the player** — a field the guard demands non-empty, so
"animation for its own sake" fails a test rather than a code review. The MC adapter maps each
sound *role* to a verified `SoundEvents` name, so a renamed vanilla constant is a compile error
here rather than a silent miss.

| Motion / sound | Tells the player | Source device |
|---|---|---|
| node pulse (S5b) | act on this now | §2.2's own pulse |
| badge appear | something new is here, here | §2.2's badges |
| page turn + `BOOK_PAGE_TURN` | you moved through the book | §1.5/§2.2 |
| book open + `BOOK_PUT` | the atlas is a book, opening over the field | §1.5 |
| tab click + `UI_BUTTON_CLICK` | you changed fields | §1.5 |
| stage complete + `AMETHYST_BLOCK_CHIME` | *that became true, just now, while you watched* | §2.2's `write`, in this mod's own material |
| refutation (unchanged, world-side `VILLAGER_NO`) | that pairing is wrong, and stays marked | already shipped |

Entries deliberately **not** in the roster, with reasons: twinkling chart stars (S4c-3's law);
idle screen sway (tells nothing); lockstep node animation across same-kind objects (S1b's
per-object phase rule — two objects pulsing together read as a UI effect, not a sky).

| | |
|---|---|
| **Does what** | Gives every motion and sound in the atlas one sentence of meaning, and a single home where that sentence can be audited |
| **Player does what** | Everything above, hearing and feeling the screen answer |
| **Player sees what** | — and hears — an interface that acknowledges each act exactly once |
| **Learns it how** | Sound *is* the learning channel for off-screen events (a page turning behind a dialog) |
| **Fails how** | A roster entry with an empty "tells" fails the guard; a sound role mapped to a nonexistent constant fails to compile |
| **Proven how** | The roster is data in a testable class: every entry non-empty tells, durations positive, roles mapped; the volume/pitch envelope per §2.2 is a first-tuning constant, rule 41 |

## 6. S5d — the transitions, and the payoff moment

Five transitions, budgeted in this order of care: **stage completion** first — the strike-through
of the completed stage, the next stage's prose arriving, the chime, and for a grant, the existing
`UnlockToast` — this is the moment the whole tier pays off and it gets the largest share of the
budget; then entry open/close (dim + book frame over the field, the §2.2 shape); tab change; page
turn; atlas open. During a stage's transition, the Complete control is replaced in place by a
**hold** state rather than vanishing (§2.2's own device — the button disappearing at the exact
moment of reward is the round-1 shape of failure).

Every transition is a *value* change through the motion class under the rebuild guard — no
transition may rebuild the element tree, which is the one architectural rule this system cannot
violate even once (three rejections shipped inside that rule's territory; a fourth would not
survive it).

| | |
|---|---|
| **Does what** | Makes each state change legible as an event: what changed, that you caused it, and what it gave |
| **Player does what** | Presses Complete and watches the page rewrite itself — the demand-3 payoff, felt |
| **Player sees what** | The strike, the new prose, the toast; the book over the dimmed field; the field returning exactly where they left it (S4e's) |
| **Learns it how** | The transition *is* the teaching that completion changed something real |
| **Fails how** | A transition that lies about state (the Complete button gone before the server confirmed) is rule 25's violation — the hold state exists because the server decides |
| **Proven how** | Transition state is a small pure machine (idle → transitioning → settled, with the server-confirmed gate between pressing and settling), testable exhaustively; the *feel* of every one of them is `runClient` and nothing else |

## 7. Test plan (rule 12), written before any test

**Variants.** The appearance function over every node kind × every state, including impossible
combinations (a held claim that is also pulsing-available must resolve deterministically to one
appearance, not two). Every roster entry: empty-tells (red), zero/negative duration (red), unmapped
sound role (red). Transition machine: press → server-confirm → settle; press → refuse → settle
back to idle; two presses during one transition; a state change arriving *during* a transition
(the §4.2 live-refresh meeting S5d's hold state — the exact moment the two systems share).
Layer manifest: a layer added to the generator without a manifest entry (red); the parallax
rates changed (asserted as constants, so the change is a *reviewed* one).

**Player behaviours.** Scans the field for the pulse (the S5b acceptance). Completes a stage and
watches the payoff (the S5d acceptance). Leaves the atlas open across many minutes of pulse
cycles (the AnimationTexture/per-frame-supplier leak test). Mutes the game and does everything
again — **the interface must remain fully legible with sound off**; sound is an accent, never a
channel (this row is asserted by inspection, stated here rather than pretended into a gate).

**World events.** F3+T mid-transition. Window unfocused during a pulse (the clock source must be
the render clock, not wall-time — a pulse that sprints after a focus loss is the failure this row
exists for; the clock-source choice is asserted in the motion class's test).

**Mutations that must be seen to fail:**

- Map two distinct states to one appearance: the exhaustive appearance test red — **per
  state-pair**, not one aggregate count.
- Empty one roster entry's "tells" field: the roster guard red.
- Advance animation by rebuilding one element per tick: `AtlasUiRebuildGuardTest` red (this is
  the mutation that guards the whole system's architecture).
- Drive the pulse from `System.currentTimeMillis()`: the clock-source test red.

**Deliberately uncovered — and this is the honest centre of this leaf:** whether the frame reads
as grand, whether the field reads as deep, whether the pulse reads as *invitation*, whether the
payoff moment lands. Every gate above proves structure; **none of them can prove beauty**, and
no green build in this system means anything except "the structure is sound". The close of S5 is
a `runClient` session, screenshots against §2.2's device list, and the user's verdict.

## 8. Refused, and why

- **More animation.** §2 — round 1's literal history.
- **Thaumcraft's costume.** §2 — round 2's settled refusal.
- **Colour as state.** Colour-blindness alone refuses it; brightness+shape+badges carry the same
  information redundantly, which is also §2.2's own scheme (brightness, not hue).
- **Per-node animation instances created per frame.** §1's trap, now written in two documents.
- **Sound as a required channel.** §7's muted-playthrough row.
- **Parchment-textured spread, typewriter reveals, particle sweeps.** Each fails the roster law:
  tell me what it says, and if the answer is nothing, it is cut.

## 9. What no gate here can prove

All of it — the beauty, the 1000× gap round 3 named. The guards here make the system *honest*
(shape says what kind, brightness says where you stand, every motion says why) so that the
`runClient` session judges beauty rather than truth. That division of labour — guards for truth,
eyes for beauty, stated in every leaf — is this plan's whole answer to how three green builds
could be rejected on sight, and why a fourth must not be.
