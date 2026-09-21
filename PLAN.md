# Astronima — Master Implementation Plan (v2)

Companion to [DESIGN.md](DESIGN.md). DESIGN says *what the game is*; this document says
*how to build all of it, in what order, and why each mechanic is real science*. The
progression is structured like a hardcore tech-gated modpack, but every gate is a law
of physics, not an arbitrary machine tier.

**The prime rule stands: phases are sized so every one ends in a playable, tested
build.** Grand ideas that can't meet that bar live in the [Beyond](#beyond) appendix
until they can.

---

## 0. Current State (v0.1.x — done)

Sim core (gases/rooms/breathing/flow, 25+ unit & scenario tests) · room detection with
TTL revalidation and stable ids · asteroid dimension + crash-site spawn · candle,
scrubber, analyzer (+HUD via networking), oxygen tanks, bulkhead door · survival
bootstrap (tholin fuel, iron rods, no-wood stations, softlock-free drops) ·
**CraftingTree**: one model emits recipes, proves reachability, and feeds JEI info
pages · datagen owns all JSON · GameTest + JUnit gates.

### Architecture rules (every phase)

> **Seven of these are now gates rather than intentions.** `ArchitectureRulesTest` decides
> rules **1, 3, 5, 9, 12, 13 and 21** by reading the repository on every `./gradlew build`, so
> breaking one fails a normal build instead of surviving until somebody notices. Rule 10 says
> *"rules recalled from memory are the ones that get quietly dropped"* — this is the end of
> that sentence.
>
> **The rest are deliberately not mechanised, and the list is in that file's javadoc.** Rules
> 2, 10, 11, 14, 16, 17, 18 and 19 are about judgement: what an assertion *means*, whether a
> branch was reasoned about, whether an identity is stable. A test pretending to check those
> would be worse than none, because it would be a green light on the thing it cannot see. They
> stay guarded by the named, mutation-verified scenarios listed under each.
>
> **What it found the day it was written:** four legacy hand-written JSONs that turned out to be
> legitimate (the test was too broad, not the tree), ten design documents predating rule 12
> whose debt is now listed openly rather than invisibly, and **one real gap** — the oxygen
> candle had no readout at all, so a candle nine-tenths gone looked exactly like one just
> struck. After the oxygen tier that is a hundred moles and fifteen blocks of digging you
> cannot see.


1. **Sim first** — physics implemented and tested in MC-free `sim/` before wiring.
2. **Verify APIs against decompiled sources**, never memory.
3. **Datagen owns JSON.**
4. **Phase exit gate:** unit tests green, ≥1 new gametest, runData clean, client smoke
   test, coherent commits. **The client launch is not optional and was skipped once, to
   its cost.** Unit tests, gametests and datagen all run server-side or headless, so
   none of them executes a single line of client registration — the Jade plugin
   crashed on `registerClient` while every other gate stayed green. Worse, the
   follow-up fault (a missing config translation) did not crash at all: Jade raised an
   AssertionError that made Minecraft silently drop every resource pack, which is
   nearly untraceable from the symptom. Anything touching `client/`, a renderer, a
   model layer, or a client-side compat plugin gets `runClient` before it is called
   done.
5. **Versioned saves** with fixture tests from v0.2 on.
6. **CraftingTree reachability** — nothing ships unobtainable; JEI info generated
   from the same model.
7. **Player-comprehension rule:** every new danger must be *instrumentable* before it
   can kill. The instrument (or vision mode/HUD element) ships in the same phase as
   the hazard, or the hazard doesn't ship.
8. **NEW — Design before code.** Every system gets `design/<system>.md` first: the real
   mechanism being modelled, the player-facing interaction, why that interaction is
   right, and what would make it lazy. **One mechanic per kind of work — never one
   mechanic reskinned with different constants.** If two things should feel different,
   they need different verbs. See `design/suit.md` for the reference, including its
   honest list of shortcuts still to remove.

9. **NEW — Every stateful block is readable.** A block that holds state the player can
   act on must expose it, and there is an order of preference:
   1. **A field indicator on the block itself** — live gauges rendered in world, readable
      across a room without pointing at anything or opening anything. This is the default
      and it is what real plant does: process equipment carries local indicators so an
      operator can walk a line and read it.
   2. **A menu**, when the block has something to *set* rather than only something to
      say. Menus are for input; indicators are for output.
   3. **Jade**, as a fallback for detail that would clutter the world — never as the only
      way to learn something that matters.

   A block whose only readout is a chat message or a debug command is not finished. If
   the state changes, the block changes.

10. **NEW — Recheck the rules, then decompose before you build.**

    **Recheck first.** Before starting any piece of work, re-read these rules and the
    relevant `design/*.md`. Not from memory — open them. Rules recalled from memory are
    the ones that get quietly dropped.

    **Then decompose.** No part gets built as one lump. Divide it into sub-parts; if a
    sub-part is still big, divide again. **Every leaf gets its own written plan** before
    any code is written, and each plan must answer:

    | | |
    |---|---|
    | **Does what** | the mechanism, and the real science behind it |
    | **Player does what** | the actual sequence of actions, start to finish |
    | **Player sees what** | the instrument — per rule 9, on the block |
    | **Learns it how** | JEI, advancement, or in-world consequence |
    | **Fails how** | what a wrong build looks like, and how the game says so |
    | **Proven how** | the test that would fail if this were broken |

    A plan missing any row is not a plan. A sub-part whose "player sees what" is "a chat
    message" or "a debug command" is not designed yet.

    **Why this exists:** the plumbing set shipped with correct Hagen–Poiseuille flow,
    331 passing tests, and no way for a player to learn it, see it, or tell why it was
    not working. The physics was planned in detail and the experience was not planned at
    all. One top-level plan hid that; per-sub-part plans would not have.

11. **NEW — Test the player, not the number.** Every test is a scenario: what would
    someone build, why, and what should they see? Assert on the observable outcome —
    pressure, block state, what the tooltip says — never on a value the code has just
    computed.

    **The check:** *if this assertion would still pass with the feature disconnected
    from everything else, it is testing the wrong thing.*

    **Why this exists:** the gas valve shipped entirely decorative. Closing one changed
    nothing, because the pump resolved its volumes and pumped directly without ever
    reading the network's edges. A gametest asserting "a shut valve produces
    zero-conductance edges" passed the whole time — the number was correct and nothing
    consumed it. It took a player building six pumps behind six valves and noticing the
    fill rate was identical. One test that closed a valve and asserted the tank stopped
    filling would have caught it immediately.

12. **NEW — Verify everything, and plan the test before writing it.**

    Nothing is done until a test proves it. And the test is not written straight away:
    it gets a **written plan** first, enumerating the whole space rather than the path
    that happened to be in mind.

    | Enumerate | Meaning |
    |---|---|
    | **Variants** | every state it can be in — zero, one, many, full, empty, broken, mid-change |
    | **Player behaviours** | what someone would really do, including the wrong and lazy ways |
    | **World events** | what happens without the player — block broken, chunk reload, save/load, tick order, another machine acting the same moment |
    | **Expected outcome** | what an observer would see, per row |

    Then write tests from the table, cover the cheap rows and the dangerous rows, and
    **state which rows are deliberately left uncovered.**

    **Then prove the test can fail.** Mutate the code and watch it go red. A test never
    seen failing is a test nobody has verified — this project has shipped a gametest
    that was never registered, a valve assertion reading a number nothing consumed, and
    Jade providers wired to no block, all of them green.

    **Why:** a test written from the change checks the author's path. The six-pump
    layout that exposed the dead valve was a configuration nobody had listed. Writing
    the space down first is what turns "I tested my fix" into "I covered the variants".

13. **NEW — Enter through the same door the player does.**

    Rule 11 says test the player rather than the number. This is the failure mode that
    survives it anyway: a test that asserts the right thing, on the right value, through a
    path the game never takes. It passes, the feature is broken, and nothing is red.

    Three obligations, each from a real one:

    - **Same entry point.** Call what the game calls. A test that invokes the physics
      directly proves the physics; it says nothing about whether anything ever invokes it.
    - **Same rate.** Drive machinery at the cadence the server uses. A driver that steps a
      machine every tick when the game steps it every twentieth is running a different game.
    - **Same consumer.** A value that is computed and tested is not a feature until
      something *draws or uses* it. Assert the consumer exists.

    **The check:** *revert the fix and run the test. If it stays green, the test is
    measuring something other than the bug.* This is cheap, it is the mutation check from
    rule 12 aimed at the wiring rather than the maths, and every item below was found by it.

    **Why this exists — four in one week, all green the whole time:**

    | What broke | What the test did instead |
    |---|---|
    | Every field indicator in the mod was invisible (drawn on `debugQuads`, a render type vanilla submits nothing on) | asserted the *readings* the gauges would show |
    | The valve had no indicator at all | `PlumbingReadings.valve` was written and unit-tested; nothing ever called it |
    | The airlock could not finish a cycle in under a minute and tripped its own backstop | the driver pumped every tick instead of every twentieth, finishing twenty times too fast |
    | Effort cost no air outside a suit, while the first log in the game teaches rationing it | the test handed `Breathing` an exertion factor directly, never asking whether the game passes one |

    Two corollaries worth stating, because both also happened:

    - **A feature is done when its consumer exists, not when its logic does.** v0.31 was
      marked ✅ with "resting vs working metabolic rate" in its scope, while room air used a
      fixed rate for months. Ticking a phase off requires walking its own scope list.
    - **Symmetry in measurements.** Compare like with like: a test whose "before" was the
      literal `240` and whose "after" was a `max` over two probes was flaky one run in three
      and would have passed even if the thing it tested had not happened at all.

14. **When a scenario cannot be staged, move the assertion — never drop it.** Some things
    a player does cannot be reproduced in the game-test harness. Discovering that is not
    permission to delete the check; it is a requirement to write down *what could not be
    staged, why, and where the assertion went instead*, at both ends: a comment where the
    scenario stops short and a javadoc on the test that took it over.

    **The known harness limits, so they are not rediscovered a third time:**

    | Cannot be staged | Why | Where the assertion lives instead |
    |---|---|---|
    | A test player wearing a suit, tank or cartridge | Equipment slots are granted when a player *joins a world*. Neither `makeMockPlayer` (an anonymous `Player` never placed in the level) nor `FakePlayerFactory` ever joins, so every harness player reports an empty suit however it is fitted — and `SuitLoadout.fit` silently does nothing | The decision takes the suit's answer as a parameter (`Barotrauma.damage(boolean sealedSuit, …)`) and is unit-tested both ways; the lookup itself is covered by the suit scenarios |
    | Damage landing on a test player | `hurtServer` needs a `ServerPlayer`, and `makeMockServerPlayerInLevel` is deprecated for removal and throws *"Payload curios:sync_data may not be sent to the client"* | The damage *amount* is asserted in unit tests; that the tick calls the harm at all is asserted by `PhysiologyWiringTest` |

    **The trap this rule closes:** the tempting move on hitting one of these is to quietly
    weaken the test until it passes. That is how the suited half of a decompression test
    becomes a comment. Splitting the seam so the branch is provable *somewhere* costs one
    parameter; leaving it unproven costs a mechanic that kills players in EVA gear.

    **Its own guard:** `PhysiologyWiringTest` — every `apply*` in the physiology tick must
    have a caller, and every model in `sim/physio` must have a consumer outside its package.
    Mutation-verified by deleting the `applyBarotrauma(…)` line: red, as it should be.

15. **NEW — Check the geometry, not the screenshot.** No automated gate draws a frame, so
    rule 4 makes `runClient` mandatory — but a person looking at a block cannot reliably
    see what is wrong with it either. Anything whose failure is *visual and geometric*
    gets checked as **data**, arithmetically, before it gets looked at.

    **What this found in one pass, from a single report ("баллон: сквозные лица"):**

    | Model | Defect | Why nobody could see it |
    |---|---|---|
    | `gas_tank` | **432** half-pixel surfaces with no quad on them | three crossed boxes make an octagon; each was given "the faces that show", and where one box stops the next one's wing tip is bare. The holes are 1–2 px, at corners, and read as a slightly odd highlight until you stand in the right spot |
    | `gas_pump` | inset outlet panel on an occluding block | the hole only appears once a neighbour is placed *behind* it, so it never shows while you are building the pump |
    | `gas_port` | recessed grille, same cause | likewise — and the port is usually placed *into* a wall, which is exactly the case that breaks |

    Only the first was ever reported. The other two had been shipped, unnoticed, the whole
    time; a twelve-line volume check found all three in under a second.

    **The two rules for block models specifically:** a model must be **closed** (every
    exposed surface carries a quad) and **honest about occlusion** (a block that does not
    paint a whole side must not cull its neighbour's). `BlockModelIntegrityTest` enforces
    both at half-pixel resolution, and is mutation-verified against each.

    **Generalise it, don't just apply it:** the same reasoning applies to any generated
    data whose wrongness is invisible in aggregate — a loot table with an unreachable
    branch, a recipe tree with an orphan node, a texture with no dark outline. If the
    failure mode is "looks fine until you are standing in exactly the wrong place", write
    the arithmetic.

16. **NEW — An identifier names one thing, and the code must enforce it.** Two sealed
    rooms ended up sharing a single id — and therefore a single `RoomState`, a single air
    supply, and a single set of gauges. Everything the player reported downstream (air
    draining from a sealed habitat, 0.1 kPa appearing in an evacuated chamber, a
    repressurise stopping at a quarter of an atmosphere, oxygen not adding up) was that one
    fault wearing different clothes.

    The rule that produced it was reasonable in isolation — *a room that keeps most of its
    cells keeps its id*, which is what stops a placed torch renaming the room. What was
    missing is the other half: **taking an id means taking the thing.** Anything left
    behind must be released, or it inherits the same id by the same reasonable rule.

    **The check:** for any identity rule, ask *what happens to the part that is left over.*
    If it can still answer to the old name, two things now share one name.

    **And test the uneven case.** A symmetric split does not reproduce this — neither half
    is a majority — so an even-sided test passes against broken code. The bug lives
    specifically where one side keeps the majority and the other side is still a majority
    of what remains.

17. **NEW — The player wires it up; we validate it.** For any machine that needs several
    other blocks to work together — an airlock and its doors, pump and tank; later a
    reactor and its loops — **the player binds each device to its role themselves.** The
    code does not go looking for them.

    **Why, and it is not about difficulty.** Auto-resolution is the game guessing at
    intent, and every guess has a shape of build it refuses. Ours refused a chamber with
    both doors on one wall, an airlock sharing a pump with anything else, and a tank one
    block further than the search reached — and it reported all of them as *"needs two
    doors"* or *"no pump"*, which describes our search rather than their build. The player
    is an engineer: they know which door is the outer one. Asking is more honest than
    guessing, and it cannot be wrong about intent.

    **What we still own — all of it except the intent:**

    | Ours | Theirs |
    |---|---|
    | Is that door actually on the chamber boundary? | Which door is the outer one |
    | Can this pump reach that tank? | Which pump, which tank |
    | Does the sequence stay safe with these devices? | The layout |
    | Naming the fault **on the device they named** | — |

    A bound device that cannot do its job is a far better error than a device we never
    found: *"OUTER DOOR — not on the chamber"* points at something the player put there
    on purpose, so they know exactly what to move.

    **Auto-detect survives as a convenience, never as the mechanism.** A *scan* button may
    **propose** bindings; the player accepts or overrides them. Proposals are allowed to be
    wrong. Silent resolution is not.

    **And it is the teaching, not an obstacle.** Commissioning a panel — landing each
    device on its terminal and proving it — is what the job actually is. Our part is the
    guide: the schematic shows unbound terminals plainly, and every fault names a device.

18. **NEW — The error path must be the loudest path.**

    Diagnosis code has a way of bailing out early on the very condition it exists to
    describe. The commissioning validator returned as soon as the chamber failed to read,
    marking every terminal clean on the way out. It looked like a harmless short-circuit.

    It was exactly backwards. **A door broken mid-cycle opens the chamber** — so at the one
    moment the panel most needed to name a device, it went quiet and reported nothing wrong
    with any of them. The worse the situation got, the less the machine said.

    **The check:** *for each early return in a diagnostic path, ask what state the machine
    is in when that branch is taken.* If it is a broken state, the branch is deleting the
    diagnosis it was written to produce. Compute everything that can still be computed and
    skip only what genuinely cannot — here, the single question that needs a chamber.

    **Its guard:** `scenario_airlock_broken_door_mid_cycle`, mutation-verified by restoring
    the early return.

19. **NEW — An answer the player acts on must not be derived from something that moves.**

    Two faults in one week, and they look unrelated until you line them up:

    | The answer | Derived from | What the player saw |
    |---|---|---|
    | "this is one of my two doors" | the set of **solid** blocks bounding the room | opening a door made it stop existing — *"it says I haven't got two doors"* |
    | "this door is the inner one" | iteration order of a `HashSet` | pressing SCAN twice on the same chamber could swap inner and outer |

    Both derive a *stable* fact — identity, and a proposal — from something that is not
    stable: a physical state that the player is expected to change, and a hash order that is
    not an order at all. The first is the reported bug this whole tier was written for; the
    second was introduced *by the fix* and found by a test that flaked one run in three.

    **The check:** *name the fact, then ask what it is computed from, then ask whether that
    input can change without the fact changing.* A door being open must not change which
    door it is. Pressing a button twice must not change the answer.

    **Its guards:** `scenario_airlock_names_the_device_you_bound` opens a bound door and
    asserts both terminals stay clean; `scenario_airlock_resolves` asserts the doors come
    back in a defined order.

    **And a third lesson, from writing that second guard.** The first version scanned the
    same chamber five times and compared. It passed against the broken code, because **a
    hash set iterates identically every time within one JVM** — the wobble is between
    sessions, so no amount of repeating inside a run can see it. Repetition tests
    *determinism*, which was never in doubt; what was wrong was that the order was
    *arbitrary*. Assert the property (it is sorted), not the repetition.

20. **NEW — When adding a thing means touching N places, iterate a list; do not write N
    lines.**

    Three times now, adding one thing has meant editing half a dozen files and the one that
    got missed was always the one no gate looked at:

    | Missed | Symptom |
    |---|---|
    | The cold forge's screen | the server opened a menu the client could not draw, so the block did nothing |
    | A gametest's `test_instance` JSON | the function registered and never ran; every gate stayed green |
    | The winnowing table's lamp | a machine whose entire lesson is *where you put it* was unreadable from across the room |

    Each was fixed on its own at the time. The pattern is the point: **a hand-written list
    of registrations is a checklist, and checklists get missed.** Where several things must
    all be registered the same way, publish the set once (`ModMenus.processing()`,
    `ModBlockEntities.workedMachines()`) and have the registration iterate it — then a test
    can assert the *set* is complete, which is a thing a test can actually know.

    **The check, and it has two halves — both needed:** does the list hold everything it
    should, **and** does the registration still go through the list? Guarding only the first
    passes happily after someone replaces the loop with hand-written lines and then adds one
    more thing, which is the exact failure it was written for.

    **Its guards:** `MachineLampCoverageTest`, and now `JeiCoverageTest` — mutation-verified
    both ways.

    **UPDATE — it happened again, in the manual.** Registering a machine in JEI took three
    hand-written edits in three separate methods (a category, a catalyst, its recipes), and the
    **solar retort and the winnowing table were shipped with none of the three**. They build,
    they run, they have screens and recipes; they simply were not in the book, and the only way
    to find out was to open the game and notice an absence.

    Fixed the way this rule prescribes: `compat/jei/MachinePages.all()` publishes the set, all
    three registration methods walk it, and `JeiCoverageTest` checks it against
    `ProcessingMenu.Kind` — the same enum that decides a machine *has* a screen, so one cannot
    be given a screen without also being given a page.

    **And a broader guard came out of it, because the user asked for the general form rather
    than the patch:** the same test now walks **every item datagen wrote a model for** and asks
    what JEI would show — a recipe, a use, a source note, a usage note, or a machine page. An
    item with none of those opens an empty screen, which to a player is indistinguishable from
    the item being a mistake. Any new item that ships undocumented now fails an ordinary
    `./gradlew build`.

    **Its own first draft was vacuous, and mutation caught it.** The machine check searched the
    whole of `MachinePages.java`, so deleting a machine from the list left its `RecipeType`
    constant declared above and the test passed against exactly the bug it was written for. It
    now matches inside the body of `all()`.

21. **NEW — A gametest that builds outside its own area is testing someone else's world.**

    A scenario laid six machines in a line five blocks apart — twenty-six blocks of it — and
    two of them reported *"the machine ate a player's items"*, consistently, run after run.
    They had not. The blocks past the end of that test's area had been overwritten by the
    **next test's setup**, so by the time they were broken they were somebody's hull plate.

    It cost an hour and produced three wrong diagnoses on the way (a timing race, the wrong
    entity query, an item-specific fault), each of which looked plausible because the failure
    was reproducible and position-dependent.

    **The check:** *before blaming the code, print the block you are about to break.* A
    gametest area is small — the existing scenarios fit inside roughly 8×8 — and nothing warns
    you when you leave it. Blocks outside it are still placed, still tick, and are still
    clobbered by a neighbour.

    **And the general form, which is the reason this is a rule rather than a note:** a test
    that reaches outside its own sandbox does not fail loudly, it fails *interestingly* — and
    an interesting failure is one you will spend the afternoon explaining rather than
    dismissing. Keep the footprint small enough that the harness owns every block you touch.

    **UPDATE — there is a structural fix, and it is one field.** `TestData` carries a
    `padding` (0–128, defaulting to **0**), which is the empty margin the harness leaves
    between one test's area and the next. At the default every scenario is packed flush
    against its neighbours, which is what made this whole class of bug possible. Every
    `test_instance` in this mod now sets `"padding": 8`.

    It was found by hitting the same wall a second time: four new scenarios went green, then
    two went red after nothing but a *rename* — the rename changed the test ids, the ids
    changed the placement order, and the placement order changed who was standing next to
    whom. It also cleared a long-standing flake in
    `scenario_opening_a_door_on_vacuum`, whose own javadoc records it "failing about one run
    in three for a reason that was not the door". That reason was the neighbour.

    **So the rule now has two halves:** keep the footprint small *and* set the padding. The
    first is discipline and will lapse; the second holds on its own.

22. **NEW — A tool that acts on a block must refuse the blocks its action would break.** The
    wrench turns any block that carries an orientation property, which was the whole point of it —
    one method turns the pump, the port, the valve and every vanilla directional block for free.
    But a bulkhead door carries `HORIZONTAL_FACING` exactly like a pump, and the wrench turned it
    too: one half of a two-block door, so the halves desynced and the door read *physically open*
    while its `OPEN` stayed false — a chamber standing open that the controller believed sealed.

    Reported as *"повернул дверь ключом, физически открыта но пишет закрыта"*. It is rule 19 wearing
    a tool (an answer the player acts on — "is this door shut" — derived from a facing that moved)
    and rule 16's shape too (two things, the two halves, that must stay one).

    **The check:** *for a tool that transforms a block by a general property, list what that
    transform assumes stays true, then ask which blocks break the assumption.* The wrench's turn
    assumes a single block whose orientation is nobody else's business. A door is neither: it is two
    blocks, and a sealing door's facing is load-bearing for the airlock. So the wrench refuses
    doors — and the refusal is a named predicate (`WrenchItem.rotates`), not an inline check, so the
    next multi-block or safety-critical directional block has one place to be added.

    **Its guard:** `scenario_a_wrench_will_not_rotate_a_sealing_door` — asserts the predicate (pump
    yes, door no) and, end to end, that a sneaking wrench click leaves both door halves facing the
    same, unchanged way. Mutation-verified by deleting the door refusal: red.

23. **NEW — A control the player must operate has to read as operable.** Rule 15 is about a
    readout the player cannot see; this is its mirror — **a control the player cannot see is a
    control.** The airlock terminals are buttons: click one and the wrench arms for the next
    world-click. But they were drawn as a P&ID — a door, a pump, a vessel — with no plinth, no
    hover, no tooltip, nothing that says *press me*. The whole commissioning loop was gated
    behind a click nobody could tell was a click.

    Reported as *"ключ просто поворачивает все, я не знаю как нажимать"*. The player did the one
    thing a wrench in hand always offers — right-click the device in the world — and got the
    wrench's other job, rotation. The instruction *did* say "click a terminal"; what it could not
    convey in text is that the terminal is a **button in the open panel**, because the terminal
    gave no sign it was one.

    | Symptom | Cause |
    |---|---|
    | Player never clicked a terminal | drawn as a diagram symbol, not a button — no affordance, no hover, no tooltip |
    | Player wrenched devices in the world instead | that is the only wrench action a bare terminal-less UI leaves discoverable |
    | "Hold a wrench" arrived too late | it was an action-bar line shown *after* an empty-handed click, never a hint shown *before* one |

    **The check:** *for anything the player must click, drag or press, name the visible signal
    that says so.* A raised edge, a hover change, a cursor, a tooltip — at least one. "It is
    obvious from context" is what this rule exists to refuse; a symbol that is also a control has
    to look like both.

    **Its guard is `runClient` (rule 4), and honestly so** — no automated gate draws a frame, and
    a source-text test asserting "the screen looks clickable" would be a green light on the one
    thing it cannot see (`ArchitectureRulesTest` declines exactly these). What *is* mechanised is
    the structural half: plinth, hover, tooltip and hit-test all read one `TERMINAL_BOXES` region
    (rule 20), so a terminal cannot be made clickable without also being drawn and tooltipped —
    and `MenuScreenCoverageTest` still proves the menu has a screen at all. The eyes-on steps are
    listed in PLAYTEST.md §AB.4 / §D; the design record is `design/commissioning.md` §7.

24. **NEW — Do not hang a rule about the *world* on an event about a *player*.**

    Wire-layer parts hang on the block behind them, so a part whose block stops existing has to come
    off it. The obvious hook was `BreakBlockEvent`, which is where the wire beside it already
    listens. It is fired **when a player breaks a block, and by nothing else.** An explosion, a
    piston, a `/setblock`, a falling block, another mod's machine: every one of them removes a
    block silently, and every one would have left a gate hanging in mid-air — still computing,
    still drawn, and impossible to take down because the thing you would break to get it is gone.

    Caught by `scenario_breaking_the_support_drops_the_part` on its first run, because the harness
    removes a block the way *most* blocks really go rather than the way a player does.

    **The check:** *name the world-state the rule depends on, then list every way that state can
    change, then ask whether the hook sees all of them.* If the hook's name contains an actor —
    Player, Entity, Use, Break, Attack — it almost certainly sees one of them.

    **And the fix is usually a poll, not more hooks.** Chasing every event that could remove a
    block is a list that is never finished; asking *"is my support still there"* on a cadence
    already being spent is one lookup and cannot be incomplete. `PartTicker` does it every five
    ticks, which is under the time the block's own break particles take to clear.

    **Its guards:** `scenario_breaking_the_support_drops_the_part` and
    `scenario_a_wall_removed_any_way_drops_its_wiring`, both mutation-verified by making the
    support check a no-op: red.

    **UPDATE — the second half is paid.** Traces were left on the player-only event when parts
    moved off it, and that half-fix survived exactly as long as it took to write it down: wire
    outlived an explosion by hanging in mid-air, conducting, with nothing left to break. Both now
    check their own support in `WireTicker`, which is one mechanism rather than two — and rule 20's
    reason applies as much as rule 24's, because two mechanisms for one rule are two chances to
    disagree about whether a wall is still there.

25. **NEW — A screen may draw, but it must not decide.**

    Rule 4 makes `runClient` mandatory because no automated gate renders a frame. That is true, and
    it quietly became an excuse: **logic written inside a client class inherits the exemption meant
    for pixels.** The plate editor shipped broken twice, and neither fault was visual.

    | What shipped | The whole of the fault |
    |---|---|
    | Every connection refused with *"a plate cannot loop"* — on a **blank plate** | the field naming the pin being dragged from was cleared one line before the legality check read it. The message described the editor's own state and called it the circuit's |
    | No gate could be dragged | the gate box registered itself as a clickable control purely to get a tooltip, and the dispatcher runs the first matching control and stops. The press never reached the code that picks a gate up |

    Both are one line. Both are state machines, not pictures. Both were unreachable from any test,
    because there was no object to call — and the reported symptoms (*"не могу ничего двигать…
    пишет a plate cannot loop хотя даже ничего не подключил"*) name basic functions, which is what
    "nothing tested it" looks like from outside.

    **The check:** *for each thing a screen does, ask whether it is choosing or painting.* Hover
    colour, layout, a bevel — painting, and `runClient` owns it. Which pin accepts a wire, what a
    click removes, whether an edit is refused — choosing, and it belongs in a class with no
    Minecraft in it.

    **The split is not extra work, it is the same work somewhere reachable.** `BoardEditor` is the
    editor's entire interaction as a state machine over `Circuit`; the screen kept geometry and
    paint. Thirteen scenarios now press pins and drag gates, and both shipped faults go red under
    mutation.

    **A tooltip is not a button.** Stated separately because it is the specific trap: conflating
    "explains itself" with "acts when clicked" is what swallowed the drag, and one list for both is
    how it happens.

    **UPDATE — and the same rule caught a third one, in an event handler rather than a screen.**
    Right-clicking a wire-layer switch reported `open` every single time and never drove anything.
    `Minecraft.startUseItem` walks **both hands** and stops only on an `InteractionResult.Success`;
    the handler cancelled with the default `PASS`, so the client tried the off hand, sent a second
    packet, and every switch toggled twice per press and landed back where it started. Two guards,
    because either alone leaves a hole: the interaction is now **consumed**, and an operation on a
    part is refused if that part was already operated **this tick** — a human cannot press a thing
    twice in a twentieth of a second, and there are more ways to be called twice than there are
    ways to notice.

    **And the test for it was wrong first, which is the part worth keeping.** It called the
    operation twice with the same object; a stale snapshot toggles back to where it already is and
    looks harmless. The real second event **re-reads the part from the world**, and only then does
    the press undo itself. A mutation that stays green is a test measuring something else
    (rule 13) — this one did, and said so.

26. **NEW — Saving is not sending. An instrument is drawn on the client, so what it reads has
    to get there.**

    Reported as *"the solar panel does not work at all, it just says no sun"*. It did work. It made
    power the whole time. **Its gauge was reading a field that never left the server.**

    A `BlockEntity` field is server-side state. `setChanged()` marks it for the **save file**; the
    client's copy of that block entity is a different object and is told nothing. Vanilla's default
    `getUpdatePacket()` returns `null` and `getUpdateTag()` returns an empty tag — verified in the
    decompiled source, because this is exactly the kind of thing memory gets wrong.

    **Every machine in the mod had it.** Not one of the nine block entities behind an indicator
    synced anything; the only one that did was the airlock controller, and it did it by hand. So
    every block-face lamp and every crosshair readout in the game was drawing a **default value**
    dressed up as a measurement. The solar array was simply the one where that default has a name a
    player reads as a fault: `no sun`.

    **Rule 9's guard passed the whole time, and that is the lesson.** It asks *does this block
    entity appear in `BlockReadings`* — a source-level question with a source-level answer. It
    cannot see whether the number arrives. **A readout is only real at the end of a wire**, and
    every link in that wire needs a gate on it.

    **And so did the scenarios**, which is rule 13 with a new face: two of them asserted on a lamp
    by calling `BlockReadings.of(theServerObject)`. That is not the door the player uses. A test
    that reads the server's own field will pass for ever while the client is shown nothing — so the
    scenarios now rebuild the block entity **from the bytes the server actually sends** and read the
    lamp off that.

    **The check:** *for every number a player can see, name the packet that carries it.* If the
    answer is "it is a field on the block entity", the instrument is decoration. Blockstate
    properties sync themselves; menu `ContainerData` syncs itself; a bare field does not, and that
    asymmetry is why the machines with screens looked fine and the one without looked broken.

    **One mechanism, not nine.** `ReadableBlockEntity` is the whole fix: it publishes the reading
    when the reading changes and puts it in the update tag. A tenth machine gets it by extending the
    class, and an architecture guard fails the build if a readable block entity does not.

27. **NEW — Nothing is drawn on top of anything else, and a page is checked, not looked at.**

    Reported as *"objects in machine interfaces and JEI clip into each other, literally
    everywhere"*. The code agreed immediately.

    Every page positioned itself with **literals at the call site** — a slot at `(147, y)`, a
    title at `(26, 7)`, notes starting wherever the chart happened to end. Nothing anywhere knew
    what those numbers added up to, so the only way to discover that two things shared a
    rectangle was to look at one. `ProcessingMenu` already carries a comment about readouts
    having been drawn straight through the "Inventory" label, which is that discovery being made
    the expensive way, once, for one screen.

    **The first run of the new guard found four faults on one page**, and only the first was the
    one that had been reported:

    | What | Why nobody had seen it |
    |---|---|
    | Products stepped 20 px each with **no bound on a 144 px page** | no machine has four products *yet* |
    | The title was drawn at full length **into the product column** | no machine has a long enough name *yet* |
    | The notes block was **full page width**, so it ran under the products | needs five products before it shows |
    | With eight products the second column **landed on the title** | needs the column to wrap first |

    Three of the four were invisible on today's content and certain on tomorrow's. That is the
    signature of this whole class: a layout bug is not a rendering bug, it is **arithmetic nobody
    checked**, and it waits for the recipe that trips it.

    **The check:** *a page declares its boxes; the drawing code asks where they are.* `Layout`
    takes reservations and records overlaps and overruns; a test walks every page, with more
    products than anybody has built, and reads the list. No frame is rendered, which is the
    point — `runClient` cannot run here (rule 4), so geometry has to be arithmetic a unit test
    can reach (rule 25).

    **And it must be checked past the end of the content.** A guard that only covers what exists
    today fires after the damage. The page test runs one to eight products because the fluidized
    bed already has three.

28. **NEW — A readout belongs to the machine it is drawn on.**

    A screen may only display numbers the machine behind it actually sends. Two bugs shipped
    from breaking this and **neither was visible in game.** The carbonyl refiner spent its whole
    life showing the magnetic separator's readout — field strength and a recovery grade, three
    figures that say nothing about a refiner — because both fell through the same `else`. And the
    moment that was fixed, the refiner's new picture read `menu.temperatureK()`, a slot the menu
    fills *only* for the solar retort. It drew a vessel sitting at 0 K, which on screen is
    indistinguishable from a machine that is merely cold.

    That is the signature of this class: **a wrong number that arrives, parses and renders looks
    exactly like a right one.** No amount of playing finds it, because nothing on the panel says
    which machine a figure came from.

    **The check:** `ReadoutWiringTest` reads `ProcessingMenu`'s own switch for who fills each
    data slot, reads `ProcessingScreen` for who asks, and fails the pair where the asker is not
    among the fillers. When the fluidized bed needed a grain size it got `DATA_FEED_MICRONS` of
    its own rather than borrowing `DATA_RECOVERY` — a grain size is not a recovery (rule 16).

29. **NEW — A scan that names its subjects must be checked for what it did not name.**

    Every source-scanning guard here shares one failure mode: it passes for anything nobody
    remembered to put on its list, and it reads as coverage while providing none. That has now
    bitten twice in one sitting — a machine given a picture and no overlap test, and a readout
    method absent from the wiring table. So every naming guard ships with a second test that
    walks the tree and asserts the list is complete.

    Two traps found the same day, both of which had been quietly making guards meaningless:

    * **A scan must follow the code, not the method name.** `ReadoutWiringTest` read only the
      top-level `drawXReadouts` method. Once every machine grew a `drawXPicture` helper, nearly
      every `menu.something()` call moved out of its view, and the fluidized bed asked for a feed
      size the menu did not send with the suite green. It now walks the helpers transitively.
    * **Gradle does not know a test read a source file.** Tests that audit `src/**` were served
      `FROM-CACHE` while the audited files had changed underneath them. `build.gradle` now
      declares both source trees as inputs of the `test` task. *A guard answerable from a stale
      cache is not a guard.*

    And one about the method rather than the code: **a mutation harness must print its baseline
    before it reports anything.** Two rounds of mutation testing here produced confident results
    that were pure artefact — `./gradlew` under `cmd.exe` exits 1 without running anything, so
    one round declared all four mutations missed and the next declared all four caught. Neither
    had run a test. If the baseline is not green, the run says nothing at all.


30. **NEW — A guide that names things is checked against the things.**

    Three documents in a row disagreed with the game, silently, and each would have cost a player
    an evening:

    * The codex's **ladder** page put the habitat before ore — the exact inversion `TierTest`
      threw out of the roster on its first run. A player following it would have gone looking for
      hull plate before building a crusher, found they could not make any, and concluded the mod
      was broken.
    * The **suit** page would have listed six subsystems out of seven the moment the sealed gloves
      shipped, so the fault a player was staring at would have appeared not to exist.
    * The **JEI note** for a machine can point at a codex page that is not there, which is already
      guarded — and that guard is what suggested the other two.

    A guide is prose, and prose is not checked. **So the parts of it that are load-bearing —
    the set of things it names, and the order it names them in — get read back and compared to
    the code.** Never the wording: a test that pinned phrasing would be edited every time anybody
    improved a sentence, and would be deleted within a month.

    **The check must be the claim you actually care about.** The first suit guard asked whether a
    subsystem was *mentioned anywhere on the page*, and deleting its row from the table walked
    straight through — the part was still named further down in a list of procedures. "Mentioned
    somewhere" is not the claim; "has a row saying what breaks and what fixes it" is.

    **And the direction matters.** The first ladder guard rejected the habitat rung for saying
    "gates you: hull plate", which is the guide doing its job. Referring *backwards* is the
    point; referring *forwards* — telling somebody to fetch a thing they cannot make yet — is the
    bug.

    **Guards:** `LadderPageTest`, `SuitPageTest`, `JeiCoverageTest.everyCodexPointerNamesAPageThatExists`.

31. **NEW — No text is drawn without a width, and the check scans rather than lists.**

    Reported as *"in every machine interface the text either runs into itself or gets cut off,
    and in the codex most long lines clip at the edge instead of wrapping"*. All of it was true,
    and the cause was one thing: **`MachineFrame.label` and `value` took an x, a y and a colour
    and nothing else.** Every machine panel in the mod drew unbounded strings through a function
    that looked like it was in charge of layout. It is fine in English and cut off in Russian,
    which is the failure mode of every unbounded string ever written.

    `WrappedText`'s own javadoc had already recorded the shape of this — *"the same bug has now
    been fixed three times in three places, each time by hand, each time only where it had been
    noticed"* — and it was then fixed three more times the same way. **Fixing the places somebody
    noticed is what produced the bug report.**

    So: text may only be drawn through a helper that takes a width, and the helpers must take one.
    `value` cuts with an ellipsis, `wrapped` wraps, `overlay` is the same with a drop shadow for
    things floating over the world. A silent truncation is forbidden — a shortened string reads as
    a shorter string, and a player comparing two panels cannot tell it is lying by omission.

    **And the guard discovers its own subjects.** There were nine hand-written overlap tests, one
    per picture, plus a tenth whose job was noticing when somebody forgot to write the eleventh —
    a list maintaining a list. Both scans now walk the tree: one refuses a raw text draw anywhere
    in `client/`, the other loads every declared layout and checks it. A panel written next month
    is covered the day it is written.

    **A discovering test must prove it discovered something.** A scan that stops matching goes
    quietly green over an unchecked mod, which is worse than never having existed.

    **Guards:** `GuiTextTest`, `GuiLayoutTest` (including `theScanActuallyFindsTheLayoutsThatExist`).

    **The geometry half, added the same day.** The machine panel's numbers lived in
    `ProcessingMenu`, which extends a Minecraft class — so nothing could load them in a test, and
    the only checkable part of a machine screen was the picture in the middle of it. They moved to
    a Minecraft-free `MachinePanel`, which now *declares* every rectangle a machine screen puts
    down: slots, control, readouts, the inventory label and the player's own grid. The inventory is
    reserved deliberately, because the reported bug was a control landing **on** it, and a layout
    that stopped at the machine's own furniture would have been perfectly happy with that.

    **And the derivation is checked against the drawing.** The inventory's position comes from
    `PanelLayout.MACHINE_ROWS`, a hand-written table of how many rows each machine draws — and
    nothing had ever compared it to the drawing code. A machine calling `layout.row()` three times
    while its entry said two would push its last line through the "Inventory" label with every
    test green. The scan now counts the calls, following the `drawXPicture` helpers, and refuses a
    mismatch.

    **Guard:** `GuiLayoutTest.everyMachineDrawsTheNumberOfRowsItDeclares`.

32. **NEW — A control a player is right to ignore is worse than no control.**

    Reported twice, and the second time bluntly: *"I still don't get the point of the sliders —
    you can literally leave them on one value and everything is fine."* Walking the seven machines
    proved it. Six of the seven dials have one right answer that never changes; only the retort's
    moves, because the sun moves it. A control that is correct to ignore takes panel space, takes
    a player's attention once, and teaches them that panels are decoration.

    **A setting whose right value never changes is not a decision, it is a setup step.** So it
    stops being a handle in a window and becomes a *calibration*: set on the machine with a tool,
    taking time, and drifting as the machine is used. Liner wear opens a jaw crusher's gap, and
    real plants measure it on a schedule by crushing a lead ball between the jaws. That is the
    verb — manual work early, automation later — and the drift is legible so ignoring it is a
    choice rather than a hidden punishment.

    **Design first, and it earned its document.** `design/calibration.md` decided what drifts, in
    which direction and why, before any code — including the decision that exactly one machine
    keeps a live dial, since one live dial in seven is a mechanic and seven is a habit.

    **Guard:** `CalibrationTest`, including a test that exactly one machine is exempt.

33. **NEW — A guard that greps text is satisfied by prose.**

    Rule 13's guard — *does anything in the game actually consult this model?* — is the one this
    project leans on hardest, and it was answering a different question. It searched the
    concatenated source for the model's **name as a substring**, so:

    * a brand-new, entirely unwired `Calibration` passed because `RegulatorCalibration` exists in
      a screen — a different class, in a different package, doing a different job;
    * and after that was fixed with word boundaries it *still* passed, because the language
      provider contains the English words `"Calibration held"` for a suit-repair hint.

    A guard a UI string can satisfy is not checking what it claims. It now strips comments and
    string literals before searching, and matches whole identifiers. **Any check that greps source
    has to grep code, not prose** — and the failure is silent in the worst direction: it says yes.

34. **NEW — A readout that suppresses another readout is not a layout.**

    Reported as *"when you are in the goggles and look at wires, or if there are wires near a
    machine, the panel with the data closes"*. It did, by design: the wire readout drew, returned
    *I drew*, and the block readout stood down. Two panels answering different questions —
    **what is this machine doing** and **what is this wire carrying** — and the answer to the second
    was eating the first.

    Suppression is the absence of a layout decision. So panels now **bid for places**: each
    declares what every anchor is worth to it (lower is better) and how much it matters, and
    `HudLayout` seats them. The important one takes the contested spot and the other slides to its
    second choice; neither disappears. Nothing hardcodes a position again — adding a readout means
    declaring its costs.

    **Cost and priority are different and both are needed.** Priority alone is "the important one
    wins and the other vanishes", which is what was already happening. Cost alone is "everybody
    takes their favourite" and they collide.

    **What could not fit is paged, not dropped.** A readout that is missing without saying so is
    worse than one a keypress away.

    **Guard:** `HudLayoutTest`, eleven scenarios, seven mutations.

35. **NEW — A mutation that changes nothing observable is dead code, not a missing test.**

    Five of eight mutations against the first HUD solver survived, and chasing them found the
    reason: the solver had a *displacement* step — move a less important panel out of a contested
    place — that **could never run**, because panels are seated in priority order, so the place a
    more important panel wants is never already held by a lesser one.

    Worse, two mutations then masked each other. Deleting the displacement changed nothing, and
    reversing the priority sort *also* changed nothing, because the displacement covered for it.
    Neither line could be tested while the other existed.

    **Dead code that makes another line untestable is worse than dead code.** The branch was
    deleted and the priority sort became load-bearing and catchable in the same edit.

    The other three survivors were genuinely weak tests, and each named a case nobody had written:
    two *different* anchors whose rectangles overlap after clamping, a tie between equally
    important panels, and a panel whose anchor resolves off screen while the panel itself fits.

36. **NEW — A layout that can only see its own panels is confidently wrong.**

    The placement module knew where *its* readouts were and nothing else, so it would happily seat
    one on top of the oxygen gauge, the suit board, the analyzer panel — or another mod's overlay.
    Reported directly: *"don't forget the real Jade panel — if the mod is installed the space is
    taken, if not it is free; also the analyzer, the oxygen tank HUD, and so on."*

    So there are two ways to take part and no third: **bid for a place, or hold the one you take.**
    Fixed furniture reserves the rectangle it drew on, every frame, so a gauge that stops drawing
    stops holding.

    **Ask the other mod, do not assume it.** Jade publishes whether it is drawing right now and
    where the player put it, so the space is taken *while it is showing* and free the moment it is
    not. Reserving on "is the mod installed" would give the space away on every frame it is silent.
    Its size is not published, so a generous band at the right place is the honest approximation —
    over-reserving costs one panel a better seat, under-reserving draws through somebody else's UI.

    **And the coordinate space is part of the reservation.** The analyzer draws under a scale
    transform, so its own numbers are in scaled pixels and have to be multiplied back out. A
    reservation in the wrong space is worse than none, because it is confidently wrong.

    **Guard:** `GuiTextTest.everyOverlayEitherAsksForAPlaceOrHoldsTheOneItTakes` — walks the
    package, because the first pass of this work wired two of the four fixed gauges and nothing
    noticed the other two.

37. **NEW — If a test can compare the wrong thing, it eventually will. Remove the wrong thing.**

    Three separate tests of the HUD module passed for the wrong reason in the same way, and each
    time it took a mutation to notice. They asserted that a panel had *moved* by comparing two of
    its seats — and two seats of a panel that has not moved still differ, because a panel carries
    a lift while it is arriving and does not once it has settled. The assertion held for a panel
    that never went anywhere.

    Fixing them one at a time was the wrong response and I did it twice before seeing it. The fix
    is to **take the comparison away**: a seat now carries the *place* it is in, and every test
    asserts on that. A place either changed or it did not, and no amount of animation makes two
    equal places look different.

    The general form: when a test keeps being subtly wrong in one particular way, the API is
    offering something that is easy to compare and wrong to compare. Give it the right thing to
    compare instead of writing the comparison more carefully.

38. **NEW — Constants a test cannot reach are constants nobody is testing.**

    The two readouts' place-costs were private fields in client classes, which cannot load in a
    unit test — so a test asking *"do both readouts still fit on a busy screen?"* invented its own
    two-place stand-ins and answered a question about those. It passed while the real readouts had
    almost nowhere to go, and adding four new anchors to the real maps changed nothing it could
    see.

    Tuning numbers belong where the thing that checks them can read them (rule 25 again, from the
    other direction): the model was already Minecraft-free, and the *configuration of the model*
    had been left behind on the wrong side of the line.

39. **NEW — A control is wired at both ends, or it is a lie the player will believe.**

    The carbonyl refiner's dial did nothing for its entire life. It was drawn; it could be dragged;
    the packet was built, sent and delivered — and `MachineSettingPayload`'s switch had no arm for
    a refiner, so the vessel stayed at whatever temperature it started at forever. The other half
    was broken too: `settingOf` had no arm either, so the handle sat pinned at the left end
    whatever the vessel was doing.

    Nothing failed. Nothing logged. **A player dragging it saw the readout not move and concluded,
    reasonably, that they had misunderstood the machine.**

    This is the input-side twin of rule 28. The shape is identical and worth stating once for
    both: **a `switch` on a type with a `default` arm is a silent hole**, and the only way to find
    the missing case is to ask, from outside, which cases there should have been. Every machine
    that can be dragged must be received by something, and must report where its own handle is.

    **Guard:** `ControlWiringTest`, including a check that the list of machines it uses is every
    machine the game has.

40. **NEW — A tool reaches a block through the phase the game actually uses, or it never reaches
    it at all.**

    Calibration shipped with the crusher and could not be performed. The wrench's `useOn` was
    correct, tested by nothing, and never once called: every machine block opens its panel on
    right-click and **consumes the interaction doing it**, so the item hook downstream of that is
    dead code the moment the block has a menu.

    The player's experience of this is the worst kind: the panel opens, which looks like something
    happening, so nobody suspects the tool did nothing. A whole mechanic — the wrench, the notches,
    the settling, the drift it was there to reverse — was unreachable, and the entire test suite
    was green.

    Two lessons, and the second is the one that generalises:

    * A tool whose business is with the *block* rather than with its *menu* belongs in
      `onItemUseFirst`, which runs before the block gets the click.
    * **`GameTestHelper.useBlock` does not perform that phase.** It calls the block and then the
      item and skips what is between them, so a scenario written on it cannot see this bug and
      cannot see it being fixed. The interaction order has to be reproduced in the scenario, which
      also makes the ordering itself a thing the test asserts.

    **Guard:** `scenario_wrench_sets_a_machine_with_no_dial`, driving the click through
    `rightClick`, which performs the phases in the order the game does.

41. **NEW — State a tuning number as the thing a player experiences, not as a slope.**

    The drift rates were per-work figures like `0.00055`. Nobody could tell from one whether a
    crusher wanted a wrench twice an hour or twice a week, so nobody noticed they were wrong by two
    orders of magnitude: a cranked machine does four work a tick, and a crusher went its whole
    range out of true in under a minute of grinding. The unit tests all passed, because every one
    of them checked the number against itself.

    The rate is now **work-to-service** — how much work the machine gets through before the panel
    says it is worth the walk — and the slope is derived. That is a claim somebody can read, argue
    with and test, and the test states it in minutes of a player standing there cranking.

    The wider rule: a constant that can only be checked against itself is not tuned, it is
    asserted. Express it in units the player feels, and bound it with a band rather than an equals.

    **Guard:** `CalibrationTest.everyMachineAsksForAWrenchOnASchedulePeopleWouldAccept`, which
    reads the work rate out of `ProcessingBlockEntity` rather than copying it.

42. **NEW — Two systems that meet through an item's stamp must agree on granularity.**

    The crusher stamps its product with the gap it was ground at. Drift made every batch a hair
    different, so the product would not stack with the batch before it, so the machine jammed its
    own output slot after one batch. Both halves were correct on their own; neither logged
    anything; the symptom was "my crusher stops for no reason".

    A continuous value crossing into an item component has to be **banded**, and the band has to be
    wider than the drift the rest of the game tolerates. Here the physics supplies the answer for
    free — screen decks grade material into size fractions and nobody stamps a sack with an exact
    micron — which is usually the sign that the banding is the honest model rather than a patch.

    **Guard:** `CalibrationTest.aSizeBandIsWiderThanTheDriftAMachineIsAllowedToKeep`, which holds
    `Comminution.GRADES` against `Calibration.WORTH_RESETTING`.

43. **NEW — Landed means *ending*, not touching.**

    A machine's terminal strip is a row of studs. A power run approaching along that row crosses
    the enable stud on its way to the power stud — and "a trace occupying the pixel is wired to the
    terminal" made that a connection. **Every machine in the game read its own power cable as
    somebody having wired up its enable.** The feature had been dead since the day it shipped, and
    it was invisible because both halves were doing exactly what they said they did.

    A wire that runs *past* a screw terminal is not connected to it. `WireTrace.endsAt` is that
    distinction: the terminal's pixel must be an end of the run, not a through-point. Tapping a bus
    still works and works the way real wiring does — the drop ends at the stud while the bus goes
    by.

    The general shape, and the reason this is a rule rather than a fix: **a model that cannot tell
    two physically different things apart will be asked to, and will answer confidently.** It had
    been asked for months.

    **Guard:** `scenario_a_run_past_a_stud_is_not_wired_to_it`, which asserts both halves — a run
    driven through the stud is not wired to it, and a stub that stops on it is. The first half
    alone passes for a rule that connects nothing at all.

44. **NEW — Adding a second X makes every question of the form "any X?" unsound.**

    The enable was read as *"is any signal input of this block live"*, which was a sound question
    while a machine had exactly one kind of input. Adding the servo stud made it unsound in one
    commit: a live servo would have answered a question about the enable, and a machine would have
    ignored its own off switch.

    Nothing about the enable changed, nothing about it was wrong, and no test of it could fail. The
    breakage arrives with the *second* thing, in code that does not mention the first.

    So: when a feature adds a second member to a set something else asks unqualified questions
    about, the qualifying is part of that feature. Search for the unqualified question before
    writing the new member, not after something behaves oddly.

    **Guard:** `scenario_a_servo_wire_is_not_an_enable`, comparing a machine told to stop against
    an identical one that was not.

45. **NEW — A guard for a first-match rule has to put the wrong match first.**

    `WirePower.runFrom` asks each of a machine's power studs in turn and takes the first answer. The
    landing bug (rule 43) lived there too: a stray run crossing a stud answered before the properly
    wired cable, so the machine resolved its supply onto a circuit with no batteries on it and
    silently got nothing.

    The first scenario written for it passed with the bug present. It laid the stray wire on the
    machine's south face and the real supply on the north — and north is asked first, so the wrong
    answer never got a turn. The test was green, the bug was there, and the mutation round is the
    only reason anybody found out.

    **Whenever the code under test stops at the first match, the arrangement is the test.** Put the
    wrong candidate where it will be reached first, or the guard is checking that the right answer
    is right.

    **Guard:** `scenario_a_wire_across_a_power_stud_does_not_cut_it`, which wires the supply along
    a face asked *after* the one it lays the stray across, and says so where somebody changing the
    rig will read it.

46. **NEW — A port of a model is a second copy of it, and reading its constants is not enough.**

    The codex diagrams are generated rather than painted, and the generator reads every constant it
    draws straight out of the Java — which was taken as meaning a diagram could not go stale. It
    could. The *formulas* were ported into the generator as Python: Bond's law, the liberation
    curve, the fluidization correlations. Change the shape of one in Java and the picture went on
    drawing the old shape with every constant in it perfectly up to date.

    That is worse than an obviously stale number, because nothing about it looks wrong. Two
    mutations proved it — square root to cube root, and the liberation curve to a different
    function — and both were missed by a freshness check that only knew about constants.

    **A port has to state itself in numbers and be held against the original.** The generator now
    prints what its ports believe (`--dump-curves`) and a test compares those samples with the real
    classes, so a change of shape fails the build rather than quietly re-teaching the old physics.

    **Guard:** `CodexPortTest`, which catches all four shape mutations the freshness check missed.

47. **NEW — Reaching for the vanilla answer is a decision, and it has to be argued for.**

    This mod is not a set of additions to Minecraft. It is a reimagining that happens to run on
    it — a new game wearing Minecraft's skin — and that distinction decides what *done* means. A
    feature that works exactly the way every other mod's version of that feature works is not
    done. It is ported.

    **The wire layer is the proof this is achievable rather than a slogan.** Every other mod's
    answer to power transmission is a cable block: one block, one connection, lay it in a line.
    This mod routes 1×1-pixel traces inside a block face with a live pathfinding preview
    (`design/electrical.md` §4.2). Same problem, an answer nobody else gives — and it exists
    because the obvious answer was refused at design time, not because someone got clever after
    shipping the obvious one.

    **The question every system answers in writing, before it is built:** *what would the vanilla
    or standard-mod answer be here, and why is ours different?* If the honest answer is "it
    isn't", that is a finding to act on, not a default to accept. Sometimes the standard answer
    is genuinely right — an inventory slot is a solved problem — and then the reasoning is
    recorded and the matter is closed. What may not happen is arriving at the standard answer by
    never having considered another one.

    **Where this currently fails, stated plainly, because the rule is worthless without it.** The
    mod's *simulation* is deeply its own: atmosphere, physiology, ore liberation, black-body
    optics, the wire layer, the whole instrument tradition. Its *interaction surface* is not. A
    machine is still a block you right-click for a window with input slots, an output slot and a
    progress bar — the same object every tech mod has shipped since 2011. Crafting is still a
    grid. A tool is still a held item that swings. Those are the places the reimagining has not
    reached, and the design documents for them are where it has to happen, not the code.

    **Not mechanised, and cannot be:** no test decides whether an idea is original. It joins
    rules 2, 10, 11, 14, 16, 17, 18 and 19 as a judgement rule. What guards it is the design-first
    discipline — every system gets its document before its code — plus the requirement that the
    question above is answered *in* that document rather than left implicit.

48. **NEW — A data-driven engine model is a fact to read, not a physical relationship to assume.**

    The Moon shipped shaded from a real projection of the Sun's own direction into the Moon's
    local basis — correct code, built on a wrong premise. `asteroid_day.json`'s own
    `minecraft:visual/moon_angle` track is `sun_angle`'s track with a constant +180° added to
    both keyframes: `MOON_ANGLE` sits in exact opposition to `SUN_ANGLE` at every tick of every
    day, because this engine has no independently-orbiting moon at all — real phases are faked
    entirely through the separate `MOON_PHASE` attribute. A terminator built from the sun/moon
    angle relationship was therefore mathematically guaranteed to compute full-moon geometry
    always, which is exactly what came back: "тупо белая, неважно какое время суток" (just white,
    no matter the time of day) — a correctness bug wearing a shading complaint's clothes.

    **Rule 2 says verify APIs against decompiled sources; this is the same discipline applied one
    layer up.** A `.java` decompile answers "what can this class do"; it cannot answer "what
    relationship does *our own* data actually establish between two of that class's values" —
    that only lives in the datapack JSON (or, more generally, whatever data drives the system),
    and has to be read the same way source is: opened, not recalled, before any physics is built
    on top of an assumption about it.

    **The first fix traded one wrong assumption for a second one, and the debug command it shipped
    with is exactly what caught that.** `MoonPhaseLighting` was rebuilt to read the real
    `MOON_PHASE` attribute instead of the constant sun/moon relationship — the obviously "more
    correct" data source, and still wrong: the user re-ran `/astronima sky` across several
    `/time set` jumps spanning far more than one 8-phase cycle, and `moon_phase` never once left
    `full_moon`. Reading `net.minecraft.world.timeline.Timeline` (rule 2, one layer deeper again)
    showed why — a `Timeline` only ever writes the attributes explicitly listed in its own
    `tracks` map, and `asteroid_day.json` carries no `minecraft:visual/moon_phase` track at all,
    so nothing anywhere ever assigns it and it sits at its registered default forever. The actual
    fix stopped trusting any engine attribute for this and computes the phase directly from
    elapsed game ticks (`MoonPhaseLighting.currentPhaseIndex`), paced against the same real-time
    clock the asteroid's own axial rotation already uses, for the same reason: the Moon's own
    phase, like the body's spin, is a physical process `/time set`'s illumination-angle clock has
    no business moving.

    **The second fix was correct data, paced against the wrong clock — a usability bug, not a
    data bug, and it looked identical to the first two from the tester's chair.**
    `currentPhaseIndex` computed the phase from `Level#getGameTime()`, deliberately chosen because
    that clock does not move with `/time set` — the same reasoning already applied to the
    asteroid's own axial rotation, defensible in the abstract. Reported back a second time as
    "тупо белая... даже когда время проматываю": scrubbing time with `/time set` never touches
    `gameTime` at all, so every test looked exactly like the two real bugs before it. The actual
    fix paces against `SUN_ANGLE` instead (`phaseIndexForSunAngle`) — the one value every round of
    this saga has already shown responds correctly and immediately to `/time set`, trading real
    astronomical proportion (phase now cycles once per day, not over several) for a mechanic that
    can be verified the way it is actually verified. `astronima_moon.fsh` itself needed no change
    across any of the four rounds this bug took to land.

    **`/astronima sky` paid for itself twice in one afternoon, and a third bug taught the limit of
    what a debug command alone can catch.** First catching the moon_angle/sun_angle lockstep, then
    catching that the "real" attribute it pointed to next was itself silently unwired — both
    findings came from the user reading the command's own printed log, not a screenshot
    round-trip. The third bug was not a data problem a command could surface by printing more
    numbers; it was a design choice (pace against a /time-set-independent clock) that was
    individually reasonable and collectively wrong for how the feature actually gets tested — the
    lesson rule 48 adds this round: when a mechanic's own correctness is judged by how it responds
    to a specific tool, that tool's own behaviour is part of the spec, not an implementation
    detail to reason about from first principles alone.

    **Guard:** `MoonPhaseLightingTest`, ten properties: five held against the real geometry a
    lunar phase must have (full lights the viewer-facing side, new lights the far side, the two
    quarters light opposite halves, every direction is unit length, a full cycle returns to its
    start), one literal check that `PHASE_COUNT` still matches the real `MoonPhase` enum's own
    count, and four against `phaseIndexForSunAngle` specifically — it must actually vary across
    the sun-angle range (the exact property both earlier phase sources lacked, one for data
    reasons and one for usability reasons), stay in range including for out-of-[0,360) input,
    wrap cleanly at 360°, and be deterministic for a given angle.

49. **NEW — A fallback that quantises an identifier destroys the distinctness the identifier was
    for.** `PassingBodySchedule.cycleForEventStart` maps an event's start tick back to its cycle
    number so the renderer can ask that cycle for its own path. For a real scheduled event the
    lookup matches exactly; for a debug-forced one (`/astronima sky passing now` records the raw
    tick it ran on) nothing matches, and the fallback returned
    `floorDiv(eventStart, PERIOD_TICKS)`. That is a 50000-tick bucket — comfortably longer than an
    entire testing session — so **every forced trigger a player fired resolved to the same cycle
    number and therefore the identical path**, reported back exactly as it looked: "несколько раз
    ввёл команду... спавнился всегда на одном и том-же месте". The fallback was not wrong about
    types or ranges; it was wrong because rounding is lossy and the lost bits were the only thing
    distinguishing one call from the next.

    **The rule:** when a reverse lookup needs a fallback for inputs no forward call produced, the
    fallback must preserve the input's own distinctness — pass the raw value through, do not
    bucket, round, or clamp it. Ask what two nearby inputs do, not just what one input does. The
    same fallback exists in `CometSchedule` and `SupernovaSchedule` and was written correctly there
    only because this bug had already been paid for once.

    **Guard:** `cycleForEventStartGivesEveryForcedTriggerItsOwnDistinctPath`, present in all three
    schedule test classes: three forced starts a few hundred ticks apart — a realistic run of
    repeated debug commands — must resolve to three different cycles. A single-input round-trip
    test passed happily throughout the bug's life and is exactly what let it ship.

50. **NEW — Whatever a shader draws has to finish inside the geometry carrying it.** A fragment
    shader's quad ends in a hard `discard`; nothing downstream can soften that edge. The comet's
    tail decayed over a length of up to `6.0` in a local space where the visible disc ends at
    `1.0`, so the tail was still at half brightness exactly where it got cut — "хвост отрезается
    маской". The occultation's first design had the same shape of fault from the other direction:
    a masking circle and the Sun's own noise-bulging rim were two independently-built boundaries
    that could never agree pixel-for-pixel, so one always sliced the other.

    **The rule:** an effect's own extent is a number, and it must be checked against the extent of
    the thing drawing it, in the same units, before it looks wrong on screen. Prefer one boundary
    over two that have to agree — the occultation was fixed by moving the shadow *into* the Sun's
    own shader rather than keeping a second quad in registration with it. Where a decay curve is
    unavoidable, add an explicit fade that reaches zero before the geometry does, so the hard edge
    is never the thing that ends the effect.

    **Guard:** structural, and named as such rather than pretended — `design/sky.md` §6 already
    records that GLSL output is the one artefact with no automated verification in this project
    (no GPU on the test classpath). The guard is the second, independent `smoothstep` fade that now
    multiplies the comet's whole glow to nothing across the outer 45% of its disc: a future tuning
    change to the decay constant cannot reintroduce the clip, because the fade does not depend on
    that constant.

51. **NEW — A probe that reuses the derivation under test will confirm it, wrongly.** Sent a
    screenshot report that the comet's tail pointed the wrong way, the first probe written to check
    it replicated the renderer's quad construction and then mapped a fragment back to world space
    **using the same "localPos.x is up, localPos.y is -right" derivation the renderer uses**. It
    reported OK on every case — necessarily, since an error in that derivation appears on both
    sides of the comparison and cancels. Rewriting the inverse mapping as plain bilinear
    interpolation across the real vertex/UV table (independent of any derivation) gave the real
    answer: the geometry was genuinely correct and the reported fault was correct physics reading
    as wrong to the eye.

    **The rule:** verification has to reach the claim by a different route than the implementation
    did. A check that shares the implementation's own assumption tests nothing but arithmetic —
    the same failure rule 11 names for tests that assert a number the code just computed, in
    geometric form. When the assumption itself is what is in doubt, go back to the raw data the
    engine actually consumes (here, the four vertices and their four UVs) and rebuild from that.

    **Guard:** methodological, and it earned its place immediately — this is what let the tail
    question be answered with evidence in one pass instead of a guess-and-screenshot loop.

52. **NEW — A "named simplification" that removes the one thing a feature exists to show is not a
    simplification.** The comet shipped stationary, with a comment calling that a deliberate,
    honestly-named cut because the grow/fade arc was "this row's actual point". Both halves of that
    were wrong. A comet's proper motion is real content, not polish; and with nothing moving there
    was no visible direction of travel at all, so the tail geometry §3 exists to demonstrate had
    nothing on screen to demonstrate it against. Reported back as the obvious consequence: "комета
    постоянно на месте стоит не двигается".

    **The rule:** rule 8's "name the shortcut rather than hide it" is necessary, not sufficient.
    Before naming a cut, check it against the feature's own stated reason for existing — if the
    removed part is what makes that reason visible, the honest options are to build it or to not
    ship the feature yet, and labelling it does not make it acceptable.

    **Guard:** `theCometIsActuallyMovingAtEveryPointOfItsApparition` — walks the whole apparition
    in steps and fails if *any* stretch is stationary, not merely if the endpoints differ.
    Mutation-verified: pinning `directionAtProgress` to a constant, the exact shape of the shipped
    bug, turns it and one other red.

53. **NEW — A resource opened once per object is a resource opened N times a frame, and a render
    pass is a resource.** `AsteroidSkyRenderer#onAfterSky` opened a brand-new `RenderPass` (and
    allocated a brand-new `GpuBuffer`) for the galactic band, each of six star colour buckets,
    every named nebula marker, the sun's two layers, the moon's two layers, and up to three live
    events — fifteen to twenty separate render passes every single frame for the sky alone.
    Reported plainly: "небо сильно нагружает видеокарту" (the sky heavily loads the GPU). None of
    those passes ever cleared anything — every one only accumulated draws onto what was already
    there — which is exactly what made merging them safe: the real `RenderPass` API (verified
    against the decompiled source, rule 2, not assumed) supports repeated `setPipeline`/
    `setVertexBuffer`/`draw` calls before a single `close()`, the same way vanilla batches a whole
    frame's terrain through one pass.

    **The rule:** before opening a GPU resource (a render pass, a buffer, a command encoder)
    inside a loop or once per drawn object, check whether the *sequence* of draws could share one
    instead — most can, since draw order rather than pass boundaries is usually what determines
    what ends up on screen. A resource genuinely needs its own pass only when it clears something,
    changes render targets, or requires different synchronisation from its neighbours.

    **Guard:** structural, and named as such — this mod's own `runGameTestServer` has no GPU on its
    classpath and cannot see frame cost at all (design/sky.md §6's own long-standing gap). Verified
    by full compile/test/gametest (no behavioural regression: identical draw order, identical
    per-object data, same result byte-for-byte) plus manual inspection that every batched pipeline
    shares the identical `POSITION_TEX`/`TRIANGLE_FAN` vertex layout (checked in
    `AstronimaSkyPipelines`, not assumed), which is what makes sharing one combined vertex buffer
    across all of them safe.

54. **NEW — A per-item lookup inside a loop over all items is quadratic, and "it's just a filter"
    is not a defence.** `WireChunk#allOn(cell, face)` filters the chunk's entire trace list down to
    one surface's bundle — an entirely reasonable O(n) operation, called correctly everywhere else
    in the mod as a single, targeted lookup. `WireRenderer#onSubmitGeometry` called it once *per
    trace* while walking *every* trace in a chunk, to find each trace's own bundle: T traces each
    scanning up to T others is O(T²) in the chunk's own trace count, paid every single frame.
    Reported exactly on shape: "когда много проводов начинает нереально сильно лагать" (once
    there's a lot of wire, it starts lagging unbelievably badly) — a light base never noticed, a
    heavily wired one hit a wall, which is the textbook signature of a quadratic algorithm rather
    than a constant-factor cost.

    **The rule:** a call that is O(n) in isolation becomes O(n²) the moment it is made once per
    element of the same collection it scans. When a loop is about to ask the same kind of question
    of every item in a collection, group the collection by the answer *once*, in one pass, and let
    each item look its own answer up — the exact shape `WireChunk#groupedBySurface` now provides
    alongside `allOn`, not in place of it, since single targeted lookups elsewhere in the mod are
    still the right tool for a single targeted question.

    **Guard:** `scenario_grouped_by_surface_agrees_with_all_on` (`WireScenarios`) — three real
    colours laid on one real surface, `groupedBySurface`'s own bundle for that surface checked
    against `allOn`'s directly. A plain unit test could not hold this: this mod's unit test source
    set is deliberately Minecraft-free (verified while writing this guard, not assumed — `WireChunk`
    itself takes real `BlockPos`/`Direction`/`DyeColor`, none of which exist on that classpath), so
    the agreement has to be proven on real, Minecraft-backed chunk data through a gametest instead.

55. **NEW — Consolidating N render passes into one does not mean every command that used to run
    inside a pass may still run inside the merged one.** Rule 53's own sky-render-pass merge wrote
    each object's `DynamicTransforms` uniform right before drawing it, exactly where every object's
    own now-removed private pass used to write it. That crashed the game outright on the first real
    `runClient`: `DynamicUniforms#writeTransform` calls `CommandEncoder#mapBuffer`, and the real
    engine refuses to map a buffer while a render pass is open at all
    (`IllegalStateException: Close the existing render pass before performing additional
    commands`) — a constraint that was true before the merge too, just invisible, because each
    object's own pass had already closed by the time the *next* object's `writeTransform` ran.
    Merging the passes made every uniform write after the first one happen *while a pass is open*
    for the first time, and nothing about the merge itself made that obviously true from reading
    the code.

    **The rule:** when N independent units of work (each previously: open a resource, do a thing,
    close it) are merged into one shared open/close, re-examine every "do a thing" step
    individually — a step that was implicitly resource-safe only because it ran between two closes
    may not be safe once several of them now run consecutively *inside* one open resource. Do not
    assume a merge is behaviour-preserving just because the draw calls and their order are
    unchanged; the *timing* of anything with its own preconditions (buffer mapping being the
    concrete case here) changed too.

    **Guard:** none, and that absence is itself the point worth recording. `runGameTestServer` has
    no GPU on its classpath and could not have caught this at any point — design/sky.md §6's own
    long-standing named gap, confirmed again the hard way. The fix (write every uniform this frame
    needs *before* opening the shared pass, hand the pass only the already-written slices) is
    verified by the fact that this specific exception can no longer fire — no code path after the
    fix calls `writeTransform` while a pass is open — but that claim rests on `runClient` actually
    reaching the sky again without crashing, not on anything this mod's automated suite can check.

56. **NEW — An item that repairs a subsystem once and equips it forever after must not use the
    same refusal for both.** `LiohCartridgeItem` does two jobs with one right-click: the first
    cartridge seats the scrubber bay (a one-time repair, via `SuitRepairItem#openBench`, correctly
    refusing once the bay already works so the part is not wasted); every cartridge after that has
    to fit into the worn Curios slot to actually scrub anything, because `SuitLifeSupport` checks
    the *worn* cartridge separately from the bay's repair bit. `openBench`'s refusal does not know
    the difference — once the bay worked, right-clicking the second cartridge silently returned
    `PASS`, with `announce=false` so not even a chat line said why. The kit hands out two cartridges
    on purpose (SpawnHandler's own comment: "a spare, since cartridges are fitted one at a time");
    the second one was dead on arrival, the bay it repaired could never keep scrubbing, and a
    sealed suit went hypercapnic in under a minute regardless of how much tank air was left —
    reported from play as two symptoms that turned out to be one bug: *«починка костюма сломана —
    один и тот же предмет нужен дважды, но когда один уже поставлен, следующий нельзя»*, and
    separately *«копать невозможно без воздуха»* after v0.33.8 had supposedly already fixed exactly
    that.

    **The rule:** when one item is deliberately dual-purpose — a one-time unlock and a recurring
    consumable — the recurring path must be checked *after* the one-time path declines, not folded
    into the same guard. A guard written for "don't waste a single-use part" will also swallow
    "this item's other, ongoing job" if both jobs share one method, and the failure is silent by
    construction: `PASS` means "not my event" everywhere else in the mod, so the second job's
    failure looks identical to the item having no purpose at all.

    **Guard, in two halves, because the harness cannot prove the whole thing.** The *decision* —
    given a worn suit, is the bay working, and is the fitted cartridge already fresh — is pulled
    out into `sim/suit/CartridgeRefit` (Minecraft-free, rule 1) and `CartridgeRefitTest` pins every
    branch: no suit worn, bay still broken, worn cartridge already fresh, worn cartridge spent or
    absent. That is the part that was actually wrong and it is now provably right.

    The *wiring* — that `LiohCartridgeItem` reads real Curios state into those booleans and really
    swaps the item — is a **named gap, not silently skipped**: `GameTestHelper.makeMockPlayer`
    never joins the level, so Curios never grants it slots and `SuitLoadout.suit/cartridge` read
    empty regardless of what the test sets up (confirmed the hard way already, on the tank side of
    this exact API — see the harness-limits note this rule inherits). No gametest player can wear
    this suit, so no gametest can drive this path. Verified by review against `SuitLoadout.fit`'s
    one other, already-shipped caller (`SuitLifeSupport`'s spent-tank swap, which reads back
    correctly in real play) and by `runClient` — not by the automated suite, and that limit is
    recorded here rather than papered over with a test that would silently pass no matter what the
    wiring did.

57. **NEW — Data can promise a shared repair part without the registry ever delivering one, and
    nothing was checking.** `SuitSubsystem.SEALED_GLOVES` has always named its own repair part
    `"insulation weave"` — the exact same string `THERMAL_LAYER` uses — which reads as a
    deliberate claim that one item mends both. It never did: `ModItems.INSULATION_WEAVE` was
    registered `repairPart("insulation_weave", SuitSubsystem.THERMAL_LAYER)`, one subsystem only,
    and no other item ever named `SEALED_GLOVES` at all. `GloveLeakHunt` — the repair minigame
    itself — was fully built and wired into `RepairTasks.forSubsystem`, and unreachable anyway,
    because `SuitRepairItem#openBench` is the only door into any repair bench and nothing held it
    open for gloves. Reported from play as the same shape rule 56 was, and initially mistaken for
    the same bug before the transcript made the difference clear: *«для систем костюма — две
    разные системы, но используется один и тот же предмет для починки; он чинит только одну
    систему, а когда пытаешься вторую, оно пишет что такой предмет уже стоит»* — not one item
    silently losing its second job (rule 56), but one item's *data* promising a second job its
    *registration* never gave it.

    **The rule:** when a fact is written in two places — here, the repair-part name in
    `SuitSubsystem`'s constructor, and the subsystem argument in `ModItems.repairPart(...)` — a
    reader has no way to tell a deliberate pairing from a copy-pasted string (rule 46 territory,
    arrived at from the data side instead of the code side). Prefer the registry as the single
    source of truth and derive the flavour text from it, and where that is not practical, add a
    guard that reads the registry and checks the data's claim against it — never trust that two
    independently-written facts agree just because nothing has contradicted them yet.

    **The fix:** `SuitRepairItem` now takes a `SuitSubsystem...`, and `ModItems.INSULATION_WEAVE`
    is registered for both `THERMAL_LAYER` and `SEALED_GLOVES` for real. `SuitCondition.firstFault`
    (Minecraft-free, unit-tested in `SuitConditionTest`) picks whichever of an item's subsystems is
    still broken, in declaration order, so the one physical patch opens the bench for whichever
    fault it is actually needed for.

    **Guard:** `every_suit_subsystem_has_a_repair_part` (`ModTestFunctions`) walks the *real* item
    registry for every `SuitRepairItem` and asserts each of `SuitSubsystem.values()` is handled by
    at least one — the same shape as `PartCoverageTest`/`TextureCoverageTest`, and deliberately not
    a hand-kept list of "which items cover which subsystems", since a hand-kept list has exactly
    the blind spot that let this ship. This is a `ModTestFunctions` gametest rather than a plain
    unit test because `SuitRepairItem` and the registry it walks are not on the Minecraft-free
    classpath (rule 1) — but unlike rule 56's guard, this one needs no worn equipment and no mock
    player, only the registry itself, so the harness limitation that blocked rule 56's wiring half
    does not apply here.

58. **NEW — A fix scoped to "every part" that only one kind of part actually needed silently broke
    every other kind.** An earlier pass fixed a real bug: a gate reading its own upstream neighbour
    recursively (`WireSignal.liveAtPad` → `PartLogic.isDriving` → `PartLogic.evaluate` → …) cannot
    resolve a feedback loop — an RS latch's two cross-wired NOR gates recurse into each other until
    `WireSignal.MAX_DEPTH` and both report `false`, which is a wrong answer, not just a slow one.
    The fix was right: `PartLogic.isDriving` now reads `WirePart#outputs`, a cached bit that
    `WireTicker` recomputes for every part every five ticks (`REFRESH_TICKS`), which is exactly
    what lets `Circuit#evaluateStateful` converge a loop instead of recursing into it.

    **But the fix was applied to every part, and a switch or a button has no inputs at all** —
    nothing it reads could ever be a loop, so it never needed a cached answer in the first place.
    `PartInteraction#operate`'s `SWITCH`/`BUTTON` cases set `held` on click and left `outputs`
    exactly where it was, because until this fix `PartLogic.isDriving` read `held` transitively
    through a live recursive call and the switch's own cached bit was never consulted by anyone.
    Once every read went through the cache, a clicked switch was correct about itself and wrong to
    everyone downstream for up to five ticks — twenty-five real-world ticks short of a quarter
    second, but the gametest suite checks on the tick it acts, and nine scenarios (switches,
    buttons, AND gates, servo studs, wire runs, a plate, logic buried in a wall) all failed with
    some form of *"closed nothing"* / *"never saw the pulse"* / *"did not drive"* — the exact
    symptom of reading a bit nobody had written yet.

    **Found, not guessed:** the previous session's own chat transcript (shared by the player)
    named the `isDriving` rewrite and its reasoning directly, which turned a five-hour blind
    bisection (reverting an unrelated feature twice, a clean rebuild, a batch-timing theory that
    also turned out wrong) into a five-minute fix once read. The lesson is really rule 2's: when a
    change's own record exists, read it before re-deriving its reasoning from the symptom alone.

    **The rule:** a fix for a general problem, applied uniformly to every case, is only free when
    every case actually has the problem. Before switching a shared read path from live to cached
    (or the reverse) for correctness reasons, ask which callers the reasoning actually applies to —
    here, "reads another part's pads" — and leave the callers it does not apply to on the answer
    that was already correct for them, rather than folding every case through one path because it
    is simpler to write.

    **The fix:** `PartInteraction.sourceUpdate(WirePart)` — a pure source (switch, button) writes
    its own `outputs` bit at the moment `held` changes, using the same `PartType#evaluate` a gate
    uses, just called immediately instead of waited for. `PartInteraction#operate`'s `SWITCH`/
    `BUTTON` cases call it; so do `WireScenarios`' `close`/`open` test helpers, now routed through
    the same method instead of hand-rolling `withHeld` and stopping (rule 46 — one law for what a
    click does, not two copies that drift). Gates, plates and anything that reads a pad are
    untouched: they still, correctly, wait for `WireTicker`.

    **Guard:** the fix's own proof is the nine gametest scenarios this rule opened with, all
    already written, all now green — `scenario_a_switch_is_operated_by_clicking_it`,
    `scenario_a_button_drives_and_springs_back`, `scenario_and_gate_needs_both`,
    `scenario_wire_carries_a_signal`, `scenario_two_parts_share_one_face`,
    `scenario_logic_buried_in_a_wall_still_works`, `scenario_a_plate_computes_what_it_was_given`,
    `scenario_a_servo_holds_a_calibration`, `scenario_a_servo_wire_is_not_an_enable`. No new
    scenario was needed; the existing suite was already the right shape and simply had nobody
    running it since the `isDriving` rewrite landed.

59. **NEW — A record shaped for the common case silently truncates the case it wasn't shaped for.**
    Nested subcircuits shipped this session (rule 58's own commit) with `Circuit.Node` still holding
    exactly two `Source` inputs and every reference to a node still meaning "its one output" — the
    shape a gate needs, and only a gate. A nested `MACRO_PLATE` has five real pins each side
    (`PartType.MACRO_PLATE.pads()`); a nested `PLATE` has four. Every board in the game showed
    **two inputs and one output on every nested chip regardless**, and `flattened()`'s own comment
    already admitted it: *"wiring more than two of a nested plate's own inputs — or reading more
    than its first output — needs the board editor to grow per-cell pin counts, which is real
    future work, not this fix."* Reported the moment somebody actually nested a real plate:
    *"платы которые я вставляю в продвинутую плату имеют всего два соединения на вход и один на
    выход хоть по факту 4 и там и там."*

    **The rule:** when a shared record is widened for one new case (a node that isn't a gate), audit
    every field for whether it was sized to the *old* case's limits rather than to the concept it
    actually names. `Source(node, pin)` named "a node's output" as if every node had exactly one,
    because until nesting existed every node did — the field wasn't wrong, it was scoped to a world
    that had just stopped being the whole world.

    **The fix:** `Source` gained a third field, `output` — which output of a referenced node this
    reads, always `0` for a gate. `Node` stores its inputs as a list rather than fixed `a`/`b`, and
    a subcircuit node carries its own real pin count (`pins`) — provenance the model cannot derive
    any other way, since a nested `Circuit` always declares the same fixed five slots internally
    regardless of which physical part it came from. Every place that walked "a node's two inputs"
    (`normalised`, `removed`, `hasLoops`, `alreadyOrdered`, `flattened`) now walks all of them; the
    board editor grows a nested chip's box to fit however many pins it actually has
    (`CircuitEditorScreen.nodeBoxHeight`) instead of squeezing it into a gate's.

    **Guard:** `CircuitTest.aFivePinNestedPlateWiresAllItsRealInputsAndOutputsIndependently` wires a
    nested plate's third, fourth and fifth inputs and reads both of two real outputs, against the
    model directly; `scenario_a_five_pin_nested_plate_wires_through_a_real_macro_plate` proves the
    same thing through a real mounted `MACRO_PLATE` and real switches (rule 13 — a unit test cannot
    see whether the part on the wall actually reaches the fix).

60. **NEW — Changing a saved record's wire format is changing every save that already exists, and a
    validating constructor that throws turns one bad item into a crashed world load.** Rule 59's own
    fix renamed `CircuitPlate.NODE_CODEC`'s wire shape from fixed `a`/`b` fields to an `inputs` list,
    and only wrote and read the new field. Nothing in that change was wrong about the *new* shape —
    it was wrong to assume nothing on disk still had the old one. The very next launch, a real
    player's own world failed to load at all: `Circuit.check` threw `IllegalArgumentException: no
    such node: 1` from inside `RecordCodecBuilder`'s decode, uncaught, straight up through
    `Inventory.load` → `Entity.load` → player spawn — a list codec had silently dropped the one node
    whose decode failed under the mismatched schema, and an *unrelated* output still referenced the
    index that node used to be at.

    **The rule:** a codec's wire format is a promise to every save that already exists, not just to
    the code being written today. Renaming or restructuring a *persisted* field (not a network-only
    one — `STREAM_CODEC` never touches disk and does not carry this obligation) needs the old shape
    kept as a read-only fallback, forever, or an explicit migration step. And a validating
    constructor that throws (`Circuit`'s own `check`, correctly strict for genuine in-game edits) is
    a live grenade at a deserialisation boundary — the boundary's job is to catch it and degrade,
    never the model's job to stop validating.

    **The fix:** `NODE_CODEC` reads `a`/`b` as optional fallbacks (`forGetter` always answers
    `Source.off()`, so a plate saved after this fix never writes them — `inputs` is the one field
    going forward) and falls back to `List.of(a, b)` when `inputs` is absent. `CircuitPlate.CODEC`
    now builds its `Circuit` through `safeCircuit`, which catches whatever `Circuit`'s constructor
    throws and returns `Circuit.empty()` — the exact rule `STREAM_CODEC` already followed for network
    data, extended to NBT once it turned out NBT needed it too.

    **Guard:** `scenario_a_pre_pin_count_saved_plate_still_loads` hand-builds the exact old NBT shape
    (an `a`/`b` node, no `inputs`, no `pins`) and asserts it decodes into a working two-input AND
    gate — the one save shape nothing in this codebase can produce any more, and the one this bug
    proved still has to load.

61. **NEW — An authoring limit checked in a value's own constructor also limits every derived value
    built from it, whether that was the intent or not.** `Circuit.MAX_NODES` (eight) exists to bound
    one board's authoring capacity — the editor already refuses a ninth gate before it is ever added
    — but the check itself lived in the record's compact constructor, so it silently bounded
    *anything* that ever constructed a `Circuit`, including `flattened()`. Flattening a nested plate
    is not authoring: it is expansion, and expansion past eight is nesting's entire point — eight
    chips of eight gates each computing as sixty-four. The moment a player actually nested plates
    whose combined gate count passed eight (unreachable before rule 59, since nesting was dead code),
    `WireTicker.refresh` → `flattened()` → this constructor crashed the server on every single tick,
    taking the whole world down with it — not a refused edit, a running server dying repeatedly the
    instant it next ticked that plate.

    **The rule:** when a limit belongs to one specific *operation* (here, adding a gate by hand),
    check it at that operation, not in a shared constructor every code path funnels through. A
    constructor-level check is not "more defensive," it is a promise that *every* value of that type
    obeys the limit — and the promise is false the moment one legitimate code path needs to build a
    value the limit was never meant to describe.

    **The fix:** the `MAX_NODES` check moved out of `Circuit`'s compact constructor and into
    `withNode(Node)` — the one method that ever grows an authored board by a single gate, which is
    also the only path `added`/`addedSubcircuit` (and therefore the editor) ever go through.
    `flattened()` builds its expanded node list directly and is no longer subject to a limit that
    was never about it.

    **Guard:** `CircuitTest.flatteningManyNestedGatesPastMaxNodesDoesNotThrow` nests three five-gate
    majority circuits (fifteen flat gates, well past eight) and asserts `flattened().evaluate(...)`
    runs and answers correctly rather than throwing — the exact shape of plate that crashed the
    server, built directly against the model rather than through a real mounted part, since the
    failure was in `flattened()` itself and needed no world to reproduce.

62. **NEW — Fixed twice in one evening: raising a cap and closing it are different repairs, and the
    second one is the one that actually ends the class of bug.** Found while explaining rule 61 to
    the player, before it ever reached them as a crash: `Circuit.evaluateStateful` packed one bit of
    gate memory per gate into a single `int` — thirty-two bits — and a flattened, nested circuit
    (rule 59's whole feature) can exceed thirty-two gates exactly as readily as it can exceed eight.
    Past bit thirty-one, `1 << i` in Java wraps rather than throws: a latch at gate thirty-two would
    have silently read and written gate zero's bit instead. No crash, no error — a circuit that runs
    and remembers the wrong thing, which is a strictly worse failure than rule 61's, because nothing
    would ever point at it.

    **The rule:** when a bug is "a fixed-width number used to count something nesting can make
    unbounded," raising the width (int → long) moves the wall further out without removing it — the
    same shape of mistake nesting itself already proved doesn't stay comfortably out of reach.
    Closing it for real means the representation itself stops being fixed-width.

    **The fix:** gate state became `List<Long>` — one word per sixty-four gates — threaded through
    `Circuit.evaluateStateful` (now returning a `Settled(int outputs, List<Long> gateState)` record
    rather than a two-element `int[]`), `WirePart.gateState`, and both of `WirePart`'s codecs. The
    persisted NBT field used to be a bare number; reading it as a list outright would have repeated
    rule 60's own mistake on the very next save, so it decodes through `Codec.either(list, long)` —
    a list first, a lone number as the fallback that becomes that list's one low word.

    **Guard:** `CircuitTest.gateStateSurvivesPastSixtyFourGates` builds a sixty-six-gate circuit (an
    RS latch at indices 64/65, spanning the state list's second word) and proves it latches exactly
    as the low-index version already did; `scenario_a_pre_wide_gate_state_saved_part_still_loads`
    encodes a real `WirePart`, overwrites `gate_state` with a bare number the way an old save has
    it, and asserts it still loads as that number's one-word list.

63. **NEW — A nested latch's own cross-coupling did not survive being flattened, and the failure
    mode was a fresh, quiet {@code Source.off()}, not a crash.** Reported directly, first as
    confusion rather than a bug report: *"постоянно горят все кроме последнего... сами D-Latch
    работает проверил"* — a standalone D-Latch worked; four of the same D-Latch nested inside a
    Register4Bit stayed lit no matter what was clocked. `flattened()` built its node-remapping
    table (`nodeMap`) in a single forward pass, reserving and resolving each node's flat identity
    at the same time. A latch's own cross-coupled pair has one gate reading the *other*, and one of
    the two is always at a lower index — a forward reference, and the entire reason the pair is a
    latch at all (rule 58's own shape). By the time the single pass reached the lower-indexed gate,
    it had not yet reserved a flat slot for the higher one, and the existing defensive fallback
    (out-of-range reads as `Source.off()`, correct for a genuinely unreachable pin) fired on a
    reference that was not out of range at all — it just had not been allocated yet. The gate could
    still go high (nothing stopped that half of the read), but could never depend on the other gate
    again, so it could never be clocked back down: exactly *"постоянно горят"*.

    **Why nothing caught this earlier:** a single, un-nested stateful circuit never calls
    `flattened()`'s node-remapping at all — `evaluate`/`evaluateStateful` read a flat `state[]`
    array directly by index, which never cared about forward references (that is what makes
    Gauss-Seidel work in the first place). The remapping path only exists for *nested* circuits,
    and nesting a circuit that both has a feedback loop *and* sits low enough in board order to
    produce a forward reference was not reachable until rule 59 made nesting real and rule 61
    stopped it from crashing — this player's Register4Bit was likely the first circuit in the
    project's history to actually combine both.

    **The rule:** a remapping table built by a single forward pass is only as complete as an
    acyclic dependency order — the moment a legitimate forward reference exists (any feedback loop,
    at any nesting depth), reserve identities in one pass before resolving any source in a second,
    exactly as `normalised()` already has to separate "assign order" from "read order" for the same
    structural reason.

    **The fix:** `flattened()` is now three passes. *Reserve* walks this level's nodes once,
    recursively flattening every subcircuit and giving each node a contiguous flat block, touching
    no source. *Settle* builds this level's own node-to-flat-source map; a subcircuit's outward
    outputs can depend on this level's own wiring into it, which can itself reference another node
    at this level defined later (two nested chips wired into a loop through each other — precisely
    what a register's output feeding back through an adder into its own input will be) — settled by
    repeating until nothing changes, the same shape `evaluateStateful` already uses for a loop.
    *Emit* writes every real gate, at every depth, with sources resolved against the now-settled,
    order-independent map.

    **Guard:** `CircuitTest.aNestedLatchsCrossCouplingSurvivesFlattening` nests four independent
    copies of a real five-gate NAND D-Latch (traced by hand to confirm `Q` reads high before ever
    being clocked — a real, expected property of this exact gate order, not the bug) into one
    register-shaped plate and asserts clocking with `D=0` brings every instance back down to `0` —
    the fix's actual claim, since a dropped cross-coupling reads identically to a correct one on the
    very first evaluation and only shows itself on the transition a real player would try next.

    **Addendum — the outer-level case this fix was written for, confirmed with a real one.** The
    same player's very next build (an Adder4Bit and a Register4Bit cross-wired into a counter — a
    genuine cycle between two *sibling* nested chips, not a loop inside one) showed the same
    symptom again. Investigating it found two separate things, and it matters which was which:

    1. Nothing wrong with `flattened()`. `CircuitTest.anEdgeTriggeredCounterCountsWhereALevelTriggeredOneChases`
       builds the same adder-register cycle for real and it settles and counts correctly
       (`15, 0, 1, 2, 3, ...`), confirming the fixed-point "settle" pass this rule added handles a
       cycle *between* nested chips exactly as intended, not just one *inside* a single chip.
    2. A real circuit-design hazard, not a bug: the player's actual register used plain
       level-triggered D-Latches, and a level-triggered latch is *transparent* while its clock is
       held — wiring its output through a combinational adder and back into its own input asks the
       loop to satisfy `Q = Q + 1`, which has no solution. `evaluateStateful` just runs out its
       iteration budget and lands wherever it stops, reading as noise — correctly, because a real
       cross-coupled latch in the same combinational loop has the identical hazard. This is the
       actual reason every real counter register is **edge-triggered** (a master-slave flip-flop:
       two latches on opposite clock phases, so the loop is broken during the phase that would
       otherwise chase itself), never a bare transparent latch — confirmed by building one and
       proving it counts cleanly where the transparent version chases.

    **A second, smaller trap found investigating this, worth its own line:** building the test
    itself hit rule 19's own hazard from the *outside* for the first time — chaining
    `.linked(0, ...)` / `.linked(1, ...)` calls to wire two nodes that read *each other* renumbers
    partway through, because at the moment of the *first* link only one direction of the
    dependency exists yet (not a cycle), so `normalised()` legitimately topologically sorts and can
    swap which raw index names which node. The real editor is immune (it re-resolves a node's
    identity from the board on every click); a hand-written test using raw indices across a chain
    is not. Built with the raw constructor instead, matching every other cyclic-circuit test in
    this file.

64. **NEW — "Not a multiple of 16" is not the same claim as "coprime with 16," and a shipped
    constant satisfied the weaker one while failing the one that mattered.**
    `WireTicker.INTERNAL_CYCLES_PER_REFRESH` was 100, chosen — per its own javadoc — specifically
    so a 4-bit demo counter driven by a real `CLOCK` would not land back on its starting nibble
    every refresh and look frozen. `gcd(100, 16) = 4`, not 1, so the counter did not freeze — it
    advanced by a fixed `100 mod 16 = 4` every refresh and cycled through exactly **four** of its
    sixteen values forever (confirmed by running the fix's own guard test against the old constant:
    it saw `{0, 3, 7, 11, 15}`, five values including the un-refreshed power-on read, then stopped
    expanding). Reported back after the exact combination `design/computer.md` Phase 2 was written
    to prove — `Register4Bit_Edge`, the correct edge-triggered register, driven by a real `CLOCK` —
    ruling out rule 63's own level-triggered hazard on the first guess and forcing a second, closer
    look rather than repeating a diagnosis that had already been ruled out by the player's own
    answer: *"register4bit_edge использовал вместе с clock на cpu4bit постоянно одни и те же две
    цифры показывало, а с кнопкой всё нормально"*.

    **Why nothing caught this earlier:** the existing gametest for this exact combination,
    `aClockedCounterCountsWithoutAnyPlayerAtAll`, asserted `after == (before +
    INTERNAL_CYCLES_PER_REFRESH) % 16` — which is the step formula computed from the same constant
    the bug lived in, so it could only ever confirm the code did what the code says, never that what
    the code says is enough to count. A test built from the implementation instead of from what a
    player actually watches for (rule 11) will pass right through a bug like this one every time —
    the number the code computed was internally consistent and completely wrong.

    **The rule:** a periodic driver stepping a fixed-width counter must have a step **coprime with
    the counter's width**, not merely "not equal to a multiple of it." For any counter whose width
    is a power of two — every binary counter this mod's own gate tier can build — the reliable way
    to guarantee that is to make the step **odd**; an even step can never be coprime with any power
    of two, no matter how large or how far from an obvious multiple it looks.

    **The fix:** `INTERNAL_CYCLES_PER_REFRESH` changed from 100 to 101 (prime, and therefore coprime
    with every counter width a player could build, not only 16-wide ones).

    **Guard:** `aClockDrivenCounterEventuallyVisitsEveryValue` wires the same real, edge-triggered
    counter to a real `CLOCK` and asserts — over up to twenty real refreshes, not one — that every
    one of its sixteen values eventually turns up, not merely that consecutive readings differ by a
    number computed from the same constant under test. Verified against the regression directly:
    reverting the constant to 100 turns this test red with the actual `{0, 3, 7, 11, 15}` it
    produced live, and the pre-existing `aClockedCounterCountsWithoutAnyPlayerAtAll` — which checks
    the step formula, not full coverage — stayed green through the whole bug, which is exactly why
    a second, player-scenario-shaped test was the actual fix and not merely a formality.

65. **NEW — `LDA` does not touch the flags, and the reference machine's own worked example
    assumed it did.** `design/processor.md` §3 deliberately scopes flag-setting to the arithmetic
    and logic opcodes (`ADD`/`SUB`/`AND`/`OR`/`XOR`/`NOT`/`INC`/`DEC`/`SHL`/`SHR`) — a load is not
    an ALU operation on real 8-bit chips either, and `Machine.run`'s own `switch` already reflected
    this correctly. The Phase 7 reference program's counting loop wrote `LDA 241 / JZ draw`,
    silently assuming the load itself would set `Z` from the freshly-read byte. It does not: `Z`
    stayed exactly whatever the loop's own `OR one` last left it — non-zero from the very first
    iteration onward — so `JZ` never took the branch, `count` decremented straight through zero
    every refresh (`3, 2, 1, 0, -1 (255), ...`), and the gametest failed with a machine still
    `RUNNING` deep in the loop, `mem[241]` sitting at values like `245` or `252` that only make
    sense as `3` underflowed by an unbounded number of extra `SUB one`s.

    **Why nothing caught this earlier:** this is the identical mistake `MachineTest`'s original
    branch tests made (documented in this same session, fixed before this rule was written) — but
    fixing the unit tests did not fix the hand-written assembly program that has no compile-time
    connection to them. A Minecraft-free `Machine`/`Assembler` test suite proves the engine
    executes the ISA it was given correctly; it cannot catch a program that assembles cleanly and
    runs forever because the *program itself* asked the wrong question. Isolating the exact
    program in a scratch Minecraft-free JUnit test (`Machine.loaded(bytes).run(1, 3)` stepped one
    instruction at a time) and diffing its trace against the live gametest's per-tick trace is what
    surfaced this — the standalone run showed `JZ` firing correctly at `mem241 == 0`, which meant
    the bug had to be in the source text, not the engine.

    **The rule:** a conditional branch must be preceded by an instruction that actually sets the
    flag it tests. `LDA`/`LDA #` never do. The idiom for "branch if this byte is zero" is `LDA addr`
    then `SUB #0` (subtracts nothing, but sets `Z` from the loaded value) then the branch — the
    standard "compare with zero" trick every flags-are-ALU-only ISA needs, and worth a one-line
    callout in `design/processor.md` §3 next to the flag-ownership table so the next program (a
    player's, not just this mod's own) doesn't repeat it.

    **The fix:** the loop in `theReferenceMachineDrawsABarFromItsSwitches`'s program became
    `LDA 241 / SUB #0 / JZ draw / ...`.

    **Guard:** the gametest itself, once fixed, is the guard — it wires four switches to a real
    `PROCESSOR`, runs the assembled worked example for two real refreshes, and asserts the
    framebuffer shows exactly the three-pixel bar `input=3` should produce. Verified by reverting
    the `SUB #0` line and confirming the test fails again with the machine still `RUNNING` mid-loop.

66. **NEW — `ToolMaterial(..., durability = 0, ...)` does not mean "never wears out"; it means
    "breaks on the first block."** `item/PryBarToolMaterial.SALVAGE` was given `durability = 0`
    specifically to make the starting tool unbreakable — its own doc comment on `ModItems.PRY_BAR`
    says so in as many words: *"It never wears out... the last thing standing between a stripped
    player and being unable to mine at all."* Reported back from real play: *"pry bar там на
    несколько блоков 2-3 и всё он сломался"* — breaks after two or three blocks.

    Vanilla's own wiring explains why: `ToolMaterial.applyCommonProperties` calls
    `Item.Properties#durability(this.durability)`, which sets `DataComponents.MAX_DAMAGE` to that
    number and `DataComponents.DAMAGE` to `0` — there is no special case for `0` meaning
    "infinite." `ItemStack.isDamageableItem()` is `has(MAX_DAMAGE) && !has(UNBREAKABLE) &&
    has(DAMAGE)`, so a max damage of `0` makes the item damageable and already sitting at its own
    breaking point: the very first `hurtAndBreak` call (one per block mined) pushes damage to `1`,
    which is `>= 0`. "Zero wear" and "zero durability" are opposite ideas that happen to share a
    number, and the tool-material record has no third state for the one this mod actually wanted.

    **Why nothing caught this earlier:** nothing exercises item durability in a gametest (rule 14 —
    the harness player cannot hold/use equipment the way a real one does), and no unit test reads
    vanilla's own `DataComponents`/`ItemStack` wiring, since that lives entirely outside `sim/`. The
    only way this was ever going to be caught was a real player mining with the real starting kit —
    which is exactly what happened.

    **The rule:** genuine unbreakability needs the `DataComponents.UNBREAKABLE` marker component
    (`Unit.INSTANCE`) added explicitly after the material-derived properties, not a "small" or
    "zero" number handed to `ToolMaterial`'s own `durability` field — that field only ever sets a
    breakable item's ceiling, never removes the ceiling.

    **The fix:** `ModItems.PRY_BAR` now chains
    `.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)` onto the `pickaxe(...)` properties, so
    `isDamageableItem()` is false regardless of the `durability = 0` still sitting in
    `PryBarToolMaterial.SALVAGE` (harmless now — nothing reads it once `UNBREAKABLE` is set).

    **Guard:** none yet — durability/component state on an `Item.Properties` is not something a
    Minecraft-free test can see and gametest players can't hold equipment (rule 14's own limit).
    Left as a known gap rather than a fabricated guard; the honest fix here is the real-play report
    that found it, same shape as rule 13's own "the debug command is the honest first consumer."

67. **NEW — a correctly-sealed door with the wrong `FACING` looks open, and the room sim has no
    opinion about that at all.** `SpawnHandler.placeDoor` placed both vestibule bulkheads via
    `defaultBlockState()` without ever setting `HORIZONTAL_FACING` — so both doors rendered at
    `DoorBlock`'s own class default, `NORTH`, regardless of the vestibule's actual east-west
    corridor. Reported from real play: *"они спавнятся открытыми но написано на них Sealed"* —
    they spawn looking open, but the HUD says Sealed. Both halves of that sentence were true at
    once: `AirBlockKinds.classify` reads only `DoorBlock.OPEN` for a `BulkheadDoorBlock` (rule 4
    of that class's own doc — the whole point of a machined pressure door is that it seals by
    state, not by collision shape), so the sim correctly reported the shut door as sealed while
    the door swung sideways across the frame instead of across the opening, looking exactly like
    it had been left open.

    **Why nothing caught this earlier:** every existing bulkhead gametest (`aClosedBulkheadMust...`
    and siblings) places its test door with the same bare `defaultBlockState()` call and never
    once checks — or needs to check — its `FACING`, because a gametest habitat is built with the
    door already aligned to whichever wall the test author chose, and the sim's own sealing logic
    genuinely does not care what direction a shut door faces. The bug was invisible to every check
    that exists precisely because it is a purely cosmetic property that the *player's eyes* are the
    only sensor for — the same category rule 14 already names for anything equipment- or
    render-only, just on a block this time instead of an item.

    **The rule:** placing a directional block programmatically (not through a player's own
    `BlockItem.useOn`, which derives `FACING` from where they were standing) must set every
    orientation property explicitly. `defaultBlockState()` is a real, working state — never
    malformed — which is exactly what makes an unset `FACING` easy to miss: nothing errors,
    nothing even looks wrong in a screenshot of a *straight* corridor, only in one that turns.

    **The fix:** `placeDoor` now builds one explicit shut state — `HORIZONTAL_FACING = EAST` (the
    vestibule's own corridor axis) and `OPEN = false` stated outright rather than assumed from the
    default — and derives both halves from that single state.

    **Guard:** none yet, for the same reason as rule 66 — block orientation is a render-only fact
    a gametest player cannot observe (rule 14). Known gap, not a fabricated test.

68. **NEW — a slim block is a leak unless something says otherwise, and "sealed" in a doc
    comment is not something.** Building the ammonia heat pipe (v0.6), its own gametest kept
    losing heat from *both* rooms far faster than `HeatPipeTransfer` or `HeatBalance` could
    account for — hand-verified correct via a debug trace (`watts=605`, exactly the design's own
    number) while the rooms themselves still drifted by tens of times that. Root cause:
    `AmmoniaHeatPipeBlock` copied `GasValveBlock`'s slim `VoxelShape` (rule 0.5's "visible and
    slim" — plumbing looks like a pipe, not a cube), and `AirBlockKinds.classify`'s generic rule
    (`isCollisionShapeFullBlock` → `SEALED`, otherwise `LEAKY` unless empty) has never heard of
    the pipe's own doc comment calling it *"a sealed, passive conductor."* Every tick,
    `Atmosphere.tick`'s `exchangeThroughLeaks` treated the pipe as a real hole and equalized gas
    — and with it, heat — between the two rooms at `LEAK_CONDUCTANCE`, a rate that has nothing to
    do with the wattage the pipe was actually built to move and dwarfed it.

    **Why nothing caught this earlier:** `GasValveBlock` has the identical slim shape and is
    correctly `LEAKY` — a valve is *supposed* to be a controllable hole in the network, so the
    generic rule has always been right for the one slim block that existed before this one.
    Nothing in the codebase had yet needed a slim block that must NOT leak, so the rule had never
    been wrong before. Two other real bugs (a two-thick-wall geometry gap and a real-tick
    contamination path shared by every gametest sharing one dimension — see the "before this
    rewrite" note left in `PlayerScenarios.ammoniaHeatPipeMovesRealHeatBetweenTwoRooms`) were
    fixed along the way to isolate this one; both were real, neither was the actual cause.

    **The rule:** a block's sealing behaviour is a design decision, not a shape inference. Rule 4
    already special-cases `BulkheadDoorBlock` for exactly this reason (seals by state, not
    collision) — any block whose own doc claims "sealed" needs the same explicit branch in
    `AirBlockKinds.classify`, checked before the generic shape rule, regardless of how slim its
    `VoxelShape` is.

    **The fix:** an explicit `state.is(ModBlocks.AMMONIA_HEAT_PIPE.get())` branch returning
    `SEALED`, ahead of the generic collision-shape check.

    **Guard:** `PlayerScenarios.ammoniaHeatPipeDoesNotLeakGasBetweenRooms` — two rooms filled
    with different gases (oxygen one side, nitrogen the other), bridged only by the pipe;
    confirmed to fail loudly without the fix (0.79 mol of nitrogen crossing in a single tick) and
    pass with it.

69. **NEW — a `runAfterDelay` nested inside another `runAfterDelay` fires one tick late when its
    own target equals the tick already being processed.** Chasing rule 68 turned up a *second*,
    unrelated bug in the ammonia heat pipe's own gametest: even sealed correctly, the test still
    failed intermittently — small, always negative, always missing the pipe's own contribution
    entirely, as if the pipe never fired at all while passive loss kept applying. It was flaky
    (roughly one run in five), which was the tell that something about *timing*, not physics, was
    wrong.

    Root cause, confirmed against the decompiled `GameTestInfo.tickInternal()`: scheduled
    callbacks live in an `Object2LongOpenHashMap`, checked once per tick via
    `entry.getLongValue() <= this.tickCount` over a live iterator obtained at the *start* of that
    check. A callback that calls `helper.runAfterDelay(N, ...)` **from inside another
    `runAfterDelay` callback already executing this same tick** inserts a new entry into that same
    map *while* the current tick's iterator is live — the insertion is invisible to that
    iterator, so the earliest the new entry can be found is the *next* tick's fresh pass. For
    `N >= 2` this costs nothing, because the target tick is comfortably in the future regardless.
    For `N == 0` (the caller computed "run this exact tick") the target equals the tick already
    being processed, and the callback silently fires one tick later than asked — with
    `AmmoniaHeatPipeBlockEntity.serverTick`'s own `gameTime % TICK_INTERVAL == 0` gate now false
    for the entire rest of a synchronous multi-cycle loop that never advances real time again, so
    it never fires even once.

    **Why nothing caught this earlier:** every other nested `runAfterDelay` call in this codebase
    happens to use a fixed, non-zero delay (rule 66/67's own tests, the water-plumbing scenarios),
    so the one-tick-late case never arose before a test computed its own delay from a live
    `%TICK_INTERVAL` reading, which can legitimately be exactly zero.

    **The rule:** a `runAfterDelay` called from inside another `runAfterDelay`'s own callback must
    never target the tick currently being processed — clamp a computed zero delay up to a real
    positive one (here, a full `TICK_INTERVAL` rather than none), rather than trust `0` to mean
    "now."

    **The fix:** `if (toBoundary == 0) toBoundary = Atmosphere.TICK_INTERVAL;` before the nested
    `runAfterDelay` call in `ammoniaHeatPipeMovesRealHeatBetweenTwoRooms`.

    **Guard:** the same gametest, widened from 3 to 25 synchronous transfer cycles so the real,
    reliably-signed per-cycle signal (order 0.0007 K for the cold room) cannot be mistaken for
    noise even at the margins — and confirmed stable across eight consecutive full suite runs
    after the fix, against one real failure in five beforehand.

70. **NEW — a guard is only as fresh as the inputs the build declares, and a guard served from
    cache is green about nothing.** Written a design-document guard, ran it against a document
    with the exact fault it was written to catch, and the build reported **UP-TO-DATE** and
    passed. The guard was correct; it never ran. `test`'s up-to-date check declared
    `src/main/java`, `src/test/java`, `src/main/resources` and `src/generated/resources` as inputs
    — and nothing else — so Gradle could not know that `design/` or `tools/` had changed.

    **This is the same lesson twice, and the second half was missed both times.** build.gradle
    already carries the comment from the first occurrence (*"A guard that can be answered from a
    stale cache is not a guard"*) — and the trees it names are the trees that were failing **at
    that moment**, not the trees the guards actually read. `CodexDiagramFreshnessTest` and
    `CodexPortTest` both shell out to `tools/textures.py`; an edit to the generator alone would
    have been served from cache in exactly the same way, and that hole had been open the whole
    time.

    **The rule:** when a guard reads a file, the tree that file lives in is a declared input of
    the task that runs the guard. A guard whose subject is outside the declared inputs is
    switched off without saying so — which is worse than not having it, because the green tick
    reports on it.

    **The check, and it is one line:** break the thing the guard exists to catch, run the guard,
    and confirm it goes **red rather than UP-TO-DATE**. Rule 12's "prove it can fail" already
    demands the mutation; this adds *where to look* when the mutation does not fail — the first
    suspect is that the test never executed.

    **The fix:** `inputs.dir("design")` and `inputs.dir("tools")` in build.gradle's `test` block.

    **Guard:** `DesignIndexTest`, both halves, mutation-verified — a design document stripped of
    its `Status:` line turns both red, and the same mutation was green before the inputs were
    declared.

71. **NEW — a model's own doc comment claimed a physics fact vanilla's real movement code did
    not honour, and nothing checked the two against each other.** `KineticImpactEvents`' class
    doc says plainly: *"there is no air, so there is no terminal velocity — a shaft keeps
    accelerating you for as long as it is deep."* `Microgravity.speedAfterFalling` is written to
    match: a pure `sqrt(2·g·blocks)` kinematic curve with no drag term, growing without bound.

    **The real game disagreed with its own documentation.** `LivingEntity.travelInAir`
    multiplies vertical speed by a hardcoded `0.98` every tick, unconditionally — an air-drag
    constant with no attribute behind it, present in vanilla whether or not this mod's asteroid
    has an atmosphere. At equilibrium that converges falling speed to `g_eff / 0.02`, which at
    this phase's surface gravity is about **0.88 blocks/tick** — comfortably under
    `Microgravity.FATAL_SPEED` (1.5). No shaft, however deep, could ever kill a faller in real
    play: `impactDamage(0.88)` is about one half-heart, not the near-full bar the deep-shaft
    hazard was built to deliver.

    **Found by a user's question, not by a test.** Asked whether Minecraft's gravity attribute
    governs horizontal deceleration when moving. It does not — that is a separate, unrelated
    `0.91`-per-tick constant in the same method — but chasing the question into
    `LivingEntity.travelInAir`'s real source turned up the vertical `0.98` sitting right next to
    it, silently capping the one hazard this phase's own lore calls out by name.

    **Why nothing caught it sooner.** `MicrogravityTest`'s `aDeepShaftIsLethalEvenThoughAShort
    DropIsFree` asserts the *formula* predicts lethal damage from a hundred-block fall — true,
    and irrelevant, because nothing in the suite ever drops a real entity down a real shaft and
    reads what `KineticImpactEvents` actually measures from position deltas. The pure model and
    the real engine were never checked against each other; each was internally consistent and
    both were wrong together.

    **The rule:** when a class doc states a physics fact about how the game behaves — not how
    the model computes, but how movement actually resolves — that fact is either true of
    vanilla's real code, checked against decompiled sources (rule 2), or vanilla's real code is
    changed to make it true. A comment describing hoped-for physics next to a formula that
    assumes it is not documentation, it is a wish.

    **The fix:** `VacuumFallMixin` — a `@ModifyConstant` targeting `travelInAir`'s `0.98F`,
    replaced with `1.0F` (no vertical drag) only in `ModDimensions.ASTEROID_LEVEL`. The
    unrelated horizontal `0.91` is untouched, so movement still feels like Minecraft. Applied to
    every `LivingEntity`, not only players — the same reach `AsteroidGravity` already has, for
    the same reason.

    **The check:** confirmed by reading `runData`'s own mixin-application log
    (`Mixing VacuumFallMixin ... into net.minecraft.world.entity.LivingEntity`, no errors) rather
    than assumed from a clean compile — `javac` cannot validate that a `@ModifyConstant`'s target
    constant actually exists in the target method; only the Mixin transformer, at class-load
    time, can.

    **Guard:** `MicrogravityWiringTest.vacuumHasNoTerminalVelocity`, mutation-verified — the
    same class-doc-as-harness-limitation pattern `PLAN.md` rule 14 already established, since no
    gametest player can be hurt and no gametest runs in the real asteroid dimension. Checks the
    mixin is registered, targets the right method and constant, and is gated on the right
    dimension. Two mutations proved it can fail: unregistering the mixin from
    `astronima.mixins.json`, and dropping the dimension gate so it would strip air resistance
    from every dimension in the game.

72. **NEW — a full-block machine that asks `Atmosphere.roomAt` about its own position is asking
    about a solid cell, and a solid cell is never part of a scanned room.** Built exactly this
    way: `ParaffinThermalMassBlockEntity.serverTick` called `atmosphere.roomAt(pos)` with `pos`
    the block's own `worldPosition` — compiled clean, and every unit test on the pure
    `PhaseChangeMaterial` physics passed, because those tests only ever exercise the formula
    directly and never the one line connecting it to a real room.

    **What actually happened in the world:** `roomAt` returned null on every single tick, so the
    method's own early-return fired every time and the block did precisely nothing, forever. A
    room with the block sitting in it, ticking, cooled by the exact same amount — to the tenth of
    a decimal place — as the same room with the block never ticked at all.

    **Why nothing caught it sooner.** Nothing except a real gametest ever asks a real `Atmosphere`
    a real question through the block's own code path; `PhaseChangeMaterialTest` only ever calls
    `PhaseChangeMaterial.step` directly with numbers it chose itself, so a wrong lookup one layer
    up is invisible to it by construction — the same shape rule 71 already names.

    **The rule:** a block entity that is itself a full, solid cube must ask for its room through
    `Atmosphere.roomTouching(pos)` — documented on `Atmosphere` itself as "how full-block machines
    find their air," checking whichever of the six neighbouring faces actually borders one — never
    `roomAt(pos)` on its own position. `roomAt` is for a position that is itself open air (a pipe
    or valve's own two-sided lookup already relative to itself), or a neighbour explicitly chosen
    by the caller, never a full block's own coordinates.

    **The fix:** swapped `roomAt(pos)` for `roomTouching(pos)` in both
    `ParaffinThermalMassBlockEntity.serverTick` and the `/astronima phasechange status` debug
    command that reads the same block, which carried the identical mistake.

    **Guard:** `scenario_paraffin_thermal_mass_holds_the_room_at_its_melt_point` — the same hot,
    sealed room cooled twice, once with the block's own `serverTick` never called and once with it
    called every cycle; the fix is what makes the second run cool measurably less than the first
    and `meltFraction` actually move. Run against the pre-fix code, it failed with exactly the
    "identical to the tenth of a decimal place" signature described above — a real player-scenario
    gametest, not an assertion on a number the code itself computed (rule 11), and the only kind of
    test that could have caught this particular bug at all.

73. **NEW — a "read the sky from one representative position" design is only as good as
    the position, and a fixed one is wrong everywhere except near itself.** Drafted for
    albedo paint's own solar-gain term: one `SkyExposure.sunlightAt` reading per room,
    at a single hardcoded world position, standing in for "is the sun up right now" so
    every room does not need its own per-face light query. The position was `(0, 150,
    0)` — comfortably above the asteroid body, genuinely open, and **only actually
    loaded for a room built near world origin.**

    **What would have happened in the world.** `SkyExposure.hasClearSky` treats an
    *unloaded* chunk exactly like a covered one — there is no third answer. A room
    built anywhere else on the body (which is to say, almost every room a player ever
    builds) would have had its solar term silently, permanently zeroed: painted and
    bare hull would settle at identical temperatures forever, and nothing about that
    would look wrong from inside the room, the same "quietly does nothing" shape rule
    72 already names.

    **Why nothing caught it before it was wired in.** It was never wired in — caught by
    re-reading `design/albedo-paint.md`'s own §2 reasoning ("one representative sun
    reading per room") against the actual value chosen for it, before writing the
    gametest that would exercise it. A gametest built near world origin (the natural
    place to put one) could easily have passed against this exact bug by accident,
    the same way `scenario_paraffin_thermal_mass...` almost did in rule 72's own story.

    **The rule:** a "read once, apply everywhere" simplification for something
    position-dependent (sky access, light, occlusion) needs its one reading taken from
    a position that is valid for *every* subject it will be applied to — not a position
    valid for one example instance of the subject. For a room, that is the room's own
    (x, z): chunks load as full vertical columns, so a height safely above the body at
    a room's own (x, z) is guaranteed loaded whenever the room itself is being
    simulated, and is never blocked by the room's own roof the way asking directly
    above the room's own interior air would be.

    **The fix:** `Atmosphere.solarReferenceFor(BlockPos)` derives the reference
    position from one of the room's own cells (`room.cells.iterator().nextLong()`)
    rather than a constant, at a height of `AsteroidBody.CENTRE_Y +
    AsteroidBody.POLAR_RADIUS + 50`.

    **Guard:** design/albedo-paint.md §6 records the near-miss directly; no test
    reproduces it, because the shape of the bug (a value that is wrong everywhere
    except near one arbitrary point) is exactly the shape no single-room gametest
    reliably distinguishes from the fix, per rule 11's own standard for what a test is
    allowed to claim it proved. Named here so the next "one reading stands in for
    everywhere" shortcut gets checked against this question before being wired in.

74. **NEW — the fix for rule 73 was itself still wrong, in the same family of mistake:
    a value that is only real inside one specific dimension's own coordinate system,
    used as though it meant something in every dimension.** Rule 73's own fix read the
    reference height off `AsteroidBody.CENTRE_Y + AsteroidBody.POLAR_RADIUS` — a real
    number, but real specifically *of the asteroid body*, not of "wherever a sealed
    room happens to exist." `Atmosphere` runs its heat model wherever a room is sealed,
    and this mod's own sky code elsewhere already names a vanilla-overworld placement
    as a real case (`SkyExposure`'s own doc: "including a vanilla overworld the retort
    or array is somehow placed in"). The gametest suite turned out to be exactly that
    case: it does not run in `ModDimensions.ASTEROID_LEVEL`.

    **What actually happened.** `scenario_burying_a_habitat_keeps_it_warm` — an
    existing, foundational, unrelated test with no idea albedo paint exists — started
    failing: its "exposed" comparison room began gaining real solar watts (the
    reference height, computed from asteroid coordinates that mean nothing in the
    gametest's own dimension, happened to land somewhere the light engine read as open
    sky there too) while its "buried" room could not, inverting the test's own
    core claim that burying loses less than exposing.

    **Why this one *was* caught, unlike rule 73's own near-miss.** Rule 73's bug was
    silent everywhere except one arbitrary point - nothing exercises "does solar gain
    apply at all" as its own claim outside albedo paint's own new tests. This bug was
    loud precisely because it landed on top of an *existing, already-load-bearing*
    physical claim (design/thermal.md's "burying keeps a habitat warm") that a
    pre-existing test already asserted — the collision is what made it visible, not
    any test built for albedo paint itself.

    **The rule:** a "safely clear of anything built" reference height must be derived
    from the room's own position (rule 73 already establishes this for the horizontal
    (x, z)) — never from a specific body's own absolute coordinates, however real those
    coordinates are of that one body. A margin large enough to clear the tallest real
    structure the mechanic's own subject could ever be (here, `AsteroidBody`'s full
    160-block span, so a room dug at the body's own deepest point still clears its
    highest) survives a change of dimension for free; an absolute height keyed to one
    body's own geometry does not survive existing anywhere else at all.

    **The fix:** `Atmosphere.solarReferenceFor` now reads
    `anyRoomCell.getY() + SOLAR_REFERENCE_MARGIN` (200, chosen to exceed the asteroid's
    own full 160-block span with room to spare), clamped to `level.getMaxY() - 1`, in
    place of `AsteroidBody`'s own constants. `coolOneHabitat`'s own "pure loss"
    comparison needed its own fix too, and not the first one reached for: forcing real
    midnight looked right until MC 1.26's own day/night API turned out to have been
    replaced wholesale by a `world.clock` package this mod does not otherwise touch,
    and `SkyEventOverride`'s occultation control — tried next — only ever applies
    inside `ModDimensions.ASTEROID_LEVEL`, never a gametest's own dimension. What
    actually worked and needed neither: a real, solid roof placed high above the test
    habitat, wide enough to cover every cell the room's own iterator could pick and
    positioned inside the reference height's own 64-block "is anything in the way"
    scan — physically blocking the one query this mechanic makes, regardless of which
    dimension, clock API, or override system happens to be in play.

    **Guard:** `scenario_burying_a_habitat_keeps_it_warm` and
    `scenario_insulating_a_habitat_keeps_it_warm` themselves, already existing and now
    passing again with the fix; design/albedo-paint.md §6 records the full sequence
    (both mistakes, in order) for the next person tempted to reach for a body's own
    constants as a stand-in for "somewhere safely far away."

---

75. **NEW — `EntityType.Builder#noSave()` does not mean "not saved," it means
    "not serializable," and a passenger cannot ride an entity that cannot serialize.**

    **What actually happened.** `TelescopeMountEntity` (design/astra-telescope.md §2.1
    — the seat a player rides to look through a telescope) needs to be ephemeral: spawned
    on first use, discarded the instant it empties, never written into a save file. The
    obvious-looking way to say that is `EntityType.Builder.noSave()` on registration.
    Every telescope gametest (`scenario_telescope_seats_a_player_who_right_clicks_it` and
    its two siblings) failed at the very first assertion: right-clicking an unoccupied
    telescope spawned no mount at all, and `player.getVehicle()` stayed null.

    **Why this one was hard to see coming.** Reading `Entity#startRiding` directly
    (rule 2) turned up the actual gate: `if (!this.level().isClientSide() &&
    !entityToRide.type.canSerialize()) return false;` — and `EntityType.Builder.noSave()`
    sets exactly the flag `canSerialize()` reads. The method name promises "this entity
    will not be saved," which is true, but the *mechanism* it uses — marking the whole
    type as non-serializable — is also the one thing vanilla's own riding code checks
    before allowing *any* passenger relationship on the server, for reasons that have
    nothing to do with disk writes. A type-level flag meant to answer "should the world
    file contain this" silently also answers "can anything ride this," and those are not
    the same question.

    **The rule:** ephemeral-but-rideable is a real, valid shape, and it already has the
    right tool: `Entity#shouldBeSaved()`, a per-instance override with no such side
    effect (confirmed in `Entity.java`: the default already excludes passengers from
    being saved directly for an unrelated reason, so overriding it further to always
    return `false` composes cleanly). `EntityType.Builder.noSave()` should be reached for
    only when nothing is ever meant to ride the entity either — read what a builder flag
    actually gates before trusting its name, the same discipline rule 2 already asks for
    applied to a builder method instead of a whole class.

    **The fix:** removed `.noSave()` from `ModEntityTypes.TELESCOPE_MOUNT`; kept
    `TelescopeMountEntity.shouldBeSaved()` returning `false`, which was already correct on
    its own and had been redundant with `.noSave()`, not dependent on it.

    **Guard:** `scenario_telescope_seats_a_player_who_right_clicks_it`,
    `scenario_telescope_refuses_a_second_rider`, and
    `scenario_breaking_an_occupied_telescope_ejects_the_rider` — all three went from a
    hard, immediate failure (no mount ever appeared) to green with the one-line fix above,
    which is as clean a "prove it can fail" as rule 12 asks for: the mutation is already
    on record as the bug itself.

---

76. **NEW — a registered entity type with no registered renderer is not a smaller bug than
    a wrong renderer, it is a crash the moment any client is ever near one.**

    **What actually happened.** `TelescopeMountEntity` (rule 75) compiled clean, passed
    every unit test, passed `runGameTestServer` — that harness has no render thread, so
    it cannot see this class of bug at all — and then crashed the user's real client on
    the very first right-click: `NullPointerException` in
    `EntityRenderDispatcher.shouldRender`, `"renderer" is null`. Registering an
    `EntityType` and never calling `registerEntityRenderer` for it left the dispatcher
    with nothing to hand back the moment the entity was tracked by a real player.

    **Why every automated gate stayed green.** This is rule 4's own honesty about
    `runClient` made concrete rather than theoretical: compiling only checks that Java
    types line up, unit tests never touch the client renderer registry at all, and the
    gametest server — despite running a real dedicated-server-shaped environment — never
    opens a window and never asks "does anything know how to draw this." A crash that
    only exists on the render thread is invisible to every gate that does not have one.

    **The rule:** the moment an `EntityType` is registered, ask what renders it, in the
    same breath — not "does it need a model," which invites deferring the answer, but
    "what draws it, even if the honest answer is nothing." Vanilla's own `NoopRenderer`
    is the correct, free answer for an entity with no visual (a camera anchor, a marker),
    and reaching for it is not a stopgap, it is the actual right renderer for that shape
    of entity.

    **The fix:** `ModCurioRenderers.onRegisterRenderers` (already the mod's one existing
    `EntityRenderersEvent.RegisterRenderers` listener — a new entity type is one more line
    there, not a new file) now registers
    `net.minecraft.client.renderer.entity.NoopRenderer::new` for
    `ModEntityTypes.TELESCOPE_MOUNT`.

    **Guard:** `EntityRendererCoverageTest` — scans `ModEntityTypes.java` for every
    `ENTITY_TYPES.register(...)` field and the whole `client/` package for a matching
    `registerEntityRenderer(ModEntityTypes.<field>` call, the same shape of source scan
    `GuiTextTest` already uses for its own coverage rule (rule 20's "iterate a list"
    applied to a registry instead of a hand-kept name list). Mutation-proved: deleting the
    one registration line sent it red immediately, restoring it went green.

---

77. **NEW — a plain field on an `Entity` is only ever its default value on the client;
    anything the client has to read honestly needs `SynchedEntityData`, not a bare field.**

    **What actually happened.** `TelescopeMountEntity.telescopePos` (rule 75/76's own
    entity) was a plain `private BlockPos` field, set once server-side in `spawnAt` and
    otherwise only ever touched by `readAdditionalSaveData`/`addAdditionalSaveData` — the
    disk-save round trip, not the network-sync one. That was harmless while every reader
    of `telescopePos` ran server-side. It stopped being harmless the moment two new,
    client-side readers were added in the same pass that made the tube actually turn
    (design/astra-telescope.md §6.4/§8a): `getPassengerRidingPosition` (recomputing the
    rider's live seat from the mount's own pivot every tick) and
    `TelescopeBlockEntityRenderer`'s own `findAt` lookup (finding which mount, if any, is
    aiming a given telescope, to draw its tube at the right angle). Neither runs only on
    the server — `getPassengerRidingPosition` is called from `rideTick`, which every
    client runs locally for its own rendering, and a `BlockEntityRenderer` runs nowhere
    but the client. Both read `telescopePos` and got `BlockPos.ZERO` every time, because a
    plain field is never anything else on an entity instance the client only ever
    constructed fresh from a spawn packet. The result: every seated player's camera warped
    to world-origin-plus-a-small-offset the instant this shipped — reported directly as
    "камера где-то в блоках под землёй."

    **Why this one was hard to see coming.** The field had already been correct, by
    accident, for two whole phases. Nothing about *storing* `telescopePos` changed;
    only *who reads it* did, and the reader that broke it was added for an entirely
    different reason (making the tube visually rotate) than the one that first wrote the
    field (remembering where the mount's block is, to eject a rider if it gets broken —
    server-only concerns, both of the original two readers). A field that is correct for
    every caller that exists when it is written can still be wrong for a caller added
    later, if that caller runs somewhere the field's own write does not reach — the same
    shape of mistake rule 76 names for renderers, now for arbitrary entity state instead
    of just "which renderer draws this."

    **The rule:** before adding *any* client-side reader of an entity field — not just at
    the field's own creation — ask whether the field is actually synced, the same way rule
    76 asks "what renders this" the moment an entity type is registered rather than only
    when a mismatch is noticed. `SynchedEntityData` (`entityData.define`/`.get`/`.set`) is
    the one correct channel for "the client needs to know this, and it can change"; a
    plain field is only ever right for state no client-side code will ever touch.

    **The fix:** `telescopePos` is now `EntityDataAccessor<BlockPos> DATA_TELESCOPE_POS`,
    defined in `defineSynchedData`, read via `entityData.get`/set via `entityData.set` —
    `readAdditionalSaveData`/`addAdditionalSaveData` still persist the same value to disk,
    now on top of the synced accessor instead of a bare field.

    **Guard:** `TelescopeMountEntityTest.telescopePosIsNotAPlainInstanceFieldOnTheMountEntity`
    — a source scan (this test module has no Minecraft classes on its runtime classpath at
    all, so `TelescopeMountEntity` cannot even be loaded here to reflect on, the same
    constraint `EntityRendererCoverageTest` already works around the same way) for a field
    declared with `BlockPos` as its literal, non-static type — the exact shape of the
    regression, and not the shape `EntityDataAccessor<BlockPos>` declarations take.
    Mutation-proved: adding back a plain `private BlockPos` field sent it red immediately,
    removing it went green.

---

78. **NEW — the camera reads the *rider's* rotation, not the vehicle's; restoring a
    vehicle's own state is not the same as restoring what the rider is actually shown.**

    **What actually happened.** `TelescopeMountEntity.spawnAt` correctly restored a
    telescope's saved-or-rest aim onto the *mount* every time (rule 75's own entity,
    design/astra-telescope.md §9 open question 4) — `TelescopeMountEntityTest`'s sibling
    scenario proved exactly that, and kept passing the whole time this bug was live.
    `beginTracking`, called the instant a player actually sits down, only ever read the
    *rider's own* pre-existing rotation to set the sensitivity-delta baseline
    (`lastRawYaw`/`lastRawPitch`) — it never wrote the mount's rotation onto the rider.
    Reported directly: "позиция в которой оставлен был телескоп не сохраняется, туда
    засовывается реальная позиция камеры игрока когда ты в неё заходишь" — because
    `Camera.alignWithEntity` reads the *passenger's* rotation (§2.1's own confirmed
    mechanism), the mount could hold the perfectly correct saved aim and the player would
    still see whatever they were looking at while walking up to it, right up until their
    first subsequent mouse move — at which point `onPassengerTurned` computed a delta
    against the mount's correct rotation anyway, so the view would abruptly jump-snap to
    where it should have started.

    **Why the existing test stayed green.** `telescopeRemembersItsLastAimAfterTheRiderLeaves`
    asserted the *mount's* rotation matched the saved aim after reseating, and it did —
    that half of the mechanism was never broken. It never asserted anything about the
    *player's* own rotation, which is the half the camera actually reads. A test that
    checks the value a bug does not touch proves nothing about the value it does.

    **The rule:** whenever a vehicle's own rotation (or any state) is meant to be *shown*
    to a rider rather than merely *held* by the vehicle, restoring it onto the vehicle is
    only half the fix — it must also be pushed onto the rider at the moment they attach,
    the same way `onPassengerTurned` already pushes every *subsequent* clamped value onto
    both. A test proving this has to read the passenger's own state, not the vehicle's —
    "the mount remembers" and "the rider is shown what the mount remembers" are different
    claims, and only the second one is what a person playing can ever observe.

    **The fix:** `beginTracking` now calls `passenger.setYRot(this.getYRot())` /
    `setXRot(this.getXRot())` before recording the sensitivity baseline, so the rider is
    snapped to the mount's current (saved-or-rest) rotation the instant they sit down,
    and the first subsequent turn measures its delta from that same, now-correct value
    instead of from a rotation the rider was never actually shown.

    **Guard:** `telescopeRemembersItsLastAimAfterTheRiderLeaves` — extended to perturb the
    *player's* own rotation to an unrelated value between dismounting and reseating (so a
    coincidental match with the saved aim cannot hide a missing snap), then assert
    `player.getYRot()`/`getXRot()` equal the saved aim after reseating, not only the
    mount's. Mutation-proved: reverting `beginTracking` to read the passenger's own prior
    rotation instead of the mount's sent this exact assertion red, restoring it went green.

---

79. **NEW — riding a vehicle never changes what the camera looks through; that is a
    completely separate mechanism (`Camera#entity`/`Minecraft#setCameraEntity`), and
    every fix aimed at the passenger's own rotation was correcting a value the camera
    was never reading in the first place.**

    **What actually happened.** Two full rounds (rules 77 and 78) fixed real,
    confirmed-by-mutation-test bugs in how `TelescopeMountEntity`'s rotation reached the
    rider — and neither one changed what the person playing actually saw. Reported
    directly, after both were shipped: "камера все ещё не прикреплена к телескопу а все
    ещё на персонаже... я точно знаю что в новой версии майнкрафта можно отделить камеру
    от персонажа." Reading `Camera.java` directly (rule 2) rather than continuing to
    theorize about passenger rotation settled it: `Camera` holds its own `entity` field,
    initialized once to `Minecraft.player` the first time `Camera#update` runs, and
    nothing about becoming a passenger of another entity ever touches that field again.
    Every vehicle in the base game relies on exactly this — a boat's rider can look
    anywhere they like while the boat carries them, because "riding" and "what the camera
    reads" have never been the same mechanism. Position looked fixed because
    `Camera.position` is separately computed from `this.entity`'s own coordinates
    (`entity.getX/Y/Z`), and vanilla's own passenger-position sync does move a rider's
    coordinates onto the vehicle's seat — so position genuinely worked from rule 77
    onward. Rotation could not have worked the same way, because `Camera.alignWithEntity`
    reads `entity.getViewYRot`/`getViewXRot` — the camera entity's own rotation — and the
    camera entity was, and had always still been, the player, never the mount.

    **Why two prior rounds of fixing looked plausible and did nothing.** Rules 77 and 78
    each closed a real gap in the passenger-mirroring chain (`onPassengerTurned` writing
    the mount's clamped rotation back onto the rider), each proven by a gametest that
    reads exactly the value it claims to fix. Both were true fixes to that mechanism. The
    mechanism itself was simply never what the camera consults, on the strength of an
    earlier, insufficiently skeptical reading of `Camera.alignWithEntity` (design/
    astra-telescope.md §2.1's original "confirmed" note) that saw `entity.getViewYRot`
    being read and stopped there, without asking which entity `Camera` actually holds a
    reference to. `runGameTestServer` cannot catch this class of bug at all (no render
    thread — the same honest limit rule 76 already names) and a mock player's rotation
    matching what a fix intends to write is not the same claim as "the screen shows it."

    **The rule:** when a fix targets what the player sees specifically (a camera angle,
    a viewpoint, a rendered perspective) rather than server-authoritative game state, the
    client rendering entry point itself — here, `Camera`'s own `entity` field and
    `Minecraft#setCameraEntity` — has to be identified and read directly before trusting
    that correcting an upstream value (the rider's own rotation) will reach the screen.
    "The value the camera's formula reads is now correct" and "the camera reads that
    value" are two separate claims, and only reading the camera code itself settles the
    second one.

    **The fix:** `TelescopeCamera` (new, `client/`) listens for `EntityMountEvent` and
    calls `Minecraft#setCameraEntity(mount)` the instant the local player starts riding a
    `TelescopeMountEntity`, and `setCameraEntity(player)` back on dismount — the same
    supported mechanism spectator mode already uses to look through a different entity
    while `Minecraft.player` keeps controlling the real avatar throughout. Two follow-on
    corrections the mount needed once it became a real camera entity rather than a
    passive seat: `ModEntityTypes.TELESCOPE_MOUNT` now declares `.eyeHeight(...)` (a
    camera entity's `Camera.position` is computed from its own eye height, which a
    zero-sized entity had never needed before), and both `spawnAt` and
    `onPassengerTurned` now call `setOldPosAndRot`/`setOldRot` after changing the mount's
    rotation — `Camera#alignWithEntity` interpolates every frame between the "old" and
    current rotation, and nothing else ever advanced this entity's own old rotation,
    which would otherwise show as the view perpetually lagging a full turn behind the
    mouse once it was actually being read.

    **Guard:** none automated — the same honest limit rule 76 already states applies
    here even more directly, since this bug is entirely about which pixels a real screen
    shows, and no gate this project runs opens a window. Named rather than left silently
    unguarded; the next telescope-camera change needs a real `runClient` look before
    being called fixed, not another round of server-side-verified theory.

    **Superseded by rule 81.** `setCameraEntity` itself was the right call; triggering it
    from `EntityMountEvent` while still riding was not — see rule 81 for the actual
    working shape, and for the honest admission that this rule's own fix was never
    confirmed working by the one check that could have confirmed it.

---

80. **NEW — `BlockEntity#setChanged()` alone never tells an already-connected client
    anything changed; only `Level#sendBlockUpdated` ever queues a block entity's
    `getUpdatePacket()` for broadcast, and the default `getUpdatePacket()`/`getUpdateTag()`
    have nothing to send even if it did.**

    **What actually happened.** `TelescopeBlockEntity.saveAim` correctly updated its own
    fields and called `setChanged()` — exactly the same call every other stateful block
    entity in this project makes. Reported directly: turning a telescope and leaving it,
    then walking around to look at it from outside, showed it always resting at its
    neutral angle, no matter how many times it had actually been re-aimed. Reading
    `Level#blockEntityChanged` directly (rule 2) rather than assuming `setChanged()` was
    the whole story settled it: the base implementation only calls
    `chunk.markUnsaved()` — a *disk* concern, unrelated to any client. Reading further,
    `ChunkHolder#broadcastBlockEntity` (the only place `BlockEntity#getUpdatePacket()` is
    ever called) is only reached from `ChunkHolder#blockChanged`, which is only ever
    invoked from `ServerLevel#sendBlockUpdated` — a completely different, unrelated call
    this class never made. And even a correctly-triggered broadcast would have sent
    nothing: `BlockEntity`'s own default `getUpdatePacket()` returns `null` and
    `getUpdateTag()` returns an empty tag, neither ever overridden here.

    **Why every other stateful block entity in this project never needed this.** None of
    them stored client-visible state as block-entity NBT at all — every existing readout
    (the valve wheel's setting, the display's on/off state) lives on the *blockstate*
    itself, which syncs automatically and for free via the ordinary block-update packet
    the instant `setBlockState` changes it. `TelescopeBlockEntity`'s saved aim was the
    first piece of state in this codebase that genuinely needed to be a float pair too
    wide-ranged for a blockstate property, and the first thing to fall into this exact
    gap — an unsynced value staying correct forever for the client present when the chunk
    first loaded and never again, the identical shape rule 77 already found for
    `TelescopeMountEntity.telescopePos`, one layer up the object model.

    **The rule:** a block entity field that only ever needs to reach the *server* (disk
    persistence, server-side logic) needs nothing beyond `saveAdditional`/
    `loadAdditional`. The moment any client-side code — a renderer, a tooltip, anything
    running on the client — reads a block entity's own field rather than its blockstate,
    that field needs `getUpdateTag`/`getUpdatePacket` overridden (delegating to
    `saveCustomOnly`/`loadCustomOnly` costs nothing extra and keeps one serialization,
    not two, per rule 1), *and* every place that actually changes the value needs to call
    `Level#sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS)` itself — `setChanged()`
    is not a substitute for either half.

    **The fix:** `TelescopeBlockEntity` now overrides `getUpdateTag` (delegating to
    `saveCustomOnly`) and `getUpdatePacket` (`ClientboundBlockEntityDataPacket.create(this)`,
    the standard idiom vanilla's own `BrushableBlockEntity` uses); `saveAim` now calls
    `level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS)` alongside
    `setChanged()`.

    **Guard:** `telescopeSavedAimUpdateTagCarriesTheNewAim` — the one half of this bug a
    gametest can actually reach (no real client connection exists in that harness, the
    same honest limit rule 76 already names): proves `getUpdateTag()` — the exact tag a
    real client's update packet is built from — carries the newly saved aim rather than
    the empty tag `BlockEntity`'s own default would silently keep returning if the
    override were ever missing or reverted. Mutation-proved: reverting `getUpdateTag` to
    `new CompoundTag()` sent it red immediately, restoring it went green. Whether the
    packet this now correctly builds actually reaches a real screen is, like rule 79,
    something only `runClient` can confirm.

---

81. **NEW — after rule 79's fix still did not move the camera on a real client, the
    working answer was to stop riding the mount at all, not to debug riding further.**

    **What actually happened.** Rule 79 diagnosed the actual mechanism correctly
    (`Camera#entity`, `Minecraft#setCameraEntity`) and wired it to fire from
    `EntityMountEvent` while the player still rode `TelescopeMountEntity` as a real
    passenger. Reported directly, after that shipped: "камера не двигается в телескопе
    только голова персонажа" — the camera stayed on the player; only the rider's own
    body/head visibly turned (still correctly mirrored by the now-doomed
    `onPassengerTurned`). Direct instruction followed immediately: "тебе надо позицию
    камеры просто менять а не как на лошади ездить."

    **The honest gap this rule admits.** `EntityMountEvent` was traced all the way
    through `ClientboundSetPassengersPacket#handle` → `Entity#startRiding(vehicle, true,
    false)` → `EventHooks.canMountEntity` (posts the event unconditionally, `force` only
    ever affects `canRide`/`canAddPassenger`), and every step read as though the event
    should have fired identically on the client receiving a server-driven mount. It is
    not confirmed *why* `setCameraEntity` never visibly took hold in practice — only that
    it did not, on the one environment (`runClient`) that could ever have proven rule 79
    right. Naming the gap honestly here rather than inventing a tidier root cause this
    investigation never actually nailed down: rule 76's own limit ("no gate here opens a
    window") turned out to cut deeper than "gametests cannot see this" — a human's
    `runClient` report was the *only* signal available at all for two consecutive wrong
    turns, and the second turn is the one where the fix stopped being "correct the
    mechanism" and became "stop trusting a mechanism riding was never needed for."

    **The rule:** riding (`Entity#startRiding`, a real passenger relationship) is a
    bookkeeping and physics mechanism — one entity's position/rotation participating in
    another's, for gameplay reasons vanilla vehicles actually need (a boat carrying a
    rider across water). It is not a camera-control primitive, and reaching for it to
    move a camera adds an entire second system's worth of failure surface
    (`getPassengerRidingPosition`, `onPassengerTurned`, passenger-list sync packets,
    `EntityMountEvent` timing) on top of the one call that actually matters
    (`Minecraft#setCameraEntity`). When the actual goal is "point the camera somewhere
    else," reach directly for that mechanism and nothing riding-shaped around it — proven
    now by the simpler design working where three rounds of riding-based fixes did not,
    even without a confirmed autopsy of the riding path's own failure.

    **The fix:** `TelescopeMountEntity` is no longer ridden at all. The observer's own
    entity never moves, is never a passenger, and its rotation is left alone entirely.
    `TelescopeMountEntity` gained `advanceAim`/`setClampedAim` (the same clamp logic
    `onPassengerTurned` used to apply, now callable directly by either side) and
    `beginObserving`/`isObservedBy`/`stopObserving` (a plain server-side observer UUID
    replacing the passenger relationship for single-occupancy and session-ownership).
    `TelescopeBlock.useWithoutItem` no longer touches `startRiding`/`stopRiding` at all.
    `client.TelescopeCamera` (rewritten) listens for the *same* right-click via
    `PlayerInteractEvent.RightClickBlock` (which already fires client-side, avoiding any
    need to reference a client-only class from the common `TelescopeBlock`), calls
    `setCameraEntity` directly against that click rather than a mount/dismount event, and
    every client tick reads the *player's own* raw rotation delta since the last tick
    (nothing rides anything any more to reach `Entity#turn`'s vehicle hook), feeds it to
    `mount.advanceAim` for immediate local response, resets the player's own rotation back
    to a fixed per-session baseline (so their body does not visibly spin for a view nobody
    is looking through any more), and reports the resulting aim to the server via the new
    `TelescopeAimUpdatePayload` — re-clamped there via `setClampedAim` before the server's
    own copy of the mount ever trusts it, the same boundary already kept for occlusion and
    the target lookup. `TelescopeCaptureAttemptPayload` and `TelescopeBlockEntity.saveAim`
    both now read the mount's own rotation directly instead of `player.getVehicle()`/
    `player.getLookAngle()`.

    **Guard:** the five telescope gametest scenarios were rewritten against the new,
    non-riding API (`findAt`/`isObservedBy`/`advanceAim` in place of
    `getVehicle`/`isPassenger`/`onPassengerTurned`) and all pass; they prove the
    server-authoritative half (session ownership, aim persistence, eviction on block
    break) exactly as before. What they cannot prove, and what rule 76 and rule 79 both
    already name: whether a real screen actually shows the mount's view. That is still,
    only, a `runClient` question.

---

82. **NEW — a clearance or collision sweep has to check every part in the frame that part
    actually lives in; sweeping a rotating part in world space invents collisions that
    cannot happen and hides the ones that can.**

    **What actually happened.** Caught during planning rather than in play, which is the
    only reason it gets a short entry: while working out where the telescope's camera eye
    sits (design/astra-telescope.md §2.3.2), the obvious clearance sweep — eye position
    versus every model part's AABB, all in world space, over the full yaw × pitch range —
    reported a tightest clearance of 0.096 blocks against a yoke arm, and named a
    specific (yaw 63°, pitch −45.5°) as the danger case. That number is meaningless. The
    yoke arms rotate *with* azimuth, exactly as the eye does, so their relative geometry
    is azimuth-invariant and the arms can never approach the eye as yaw changes. Only the
    plinth, cap, post and collar are genuinely static. Redone correctly — static parts
    swept in world space, rotating parts swept in the azimuth frame — the real tightest is
    0.166 blocks against the collar, at a completely different pose (yaw 135°, zenith).

    **Why it matters more than a wrong number.** The false result was *pessimistic*, so it
    would not have broken anything by itself. The danger is the shape: the same sweep run
    against a part that rotates the *other* way, or at a different rate, would have been
    optimistic instead — reporting clearance where there is overlap — and it was about to
    be written into a guard test as the thing that proves the camera never ends up inside
    the model. A test that sweeps the wrong frame is worse than no test: it passes.

    **The rule:** before sweeping geometry for clearance or collision, list every part and
    state which transform it is under — static, azimuth-only, azimuth-and-elevation — and
    sweep each group in its own frame, varying only the axes it is actually free in. A
    single flat world-space loop over "all parts × all angles" is only correct when nothing
    in the set moves.

    **Guard:** the clearance test in design/astra-telescope.md §2.3.4 item 4 is written
    this way by construction, and its javadoc carries the false 0.096 figure and the pose
    that produced it, so the next person to "simplify" it into one flat loop has the
    counter-example in front of them.

---

83. **NEW — a "does the camera clip solid geometry" check has to exclude the block the
    instrument itself stands on, or the instrument's own collision shape reads as the
    obstruction blocking it.**

    **What actually happened.** design/astra-telescope.md §2.3.3 step 6 added a real entry
    gate: refuse to start an observation session if the eyepiece's own eye position, at the
    aim a session would actually restore to, lands inside a solid block's collision shape.
    Implemented and unit-tested (rule 12's own clearance sweep, rule 82), then run against
    the real interaction path — every one of the five telescope gametests failed
    immediately, at the very first right-click. Cause: `TelescopeBlock`'s own `SHAPE` (the
    plinth-and-post collision box every telescope already has) is not empty, and at rest —
    near the zenith dead zone, where the eye's own offset from the pivot is smallest — the
    eye had not yet moved far enough away from the instrument's own base to land in a
    *different* block position at all. The gate was refusing every telescope entry, always,
    by tripping over the telescope's own body.

    **Why this one was easy to miss on paper.** The clearance sweep (rule 82) proves the
    eye stays clear of the telescope's *own moving parts* (yoke, tube) at every reachable
    pose — a real, correct, and load-bearing check. It says nothing about the *static*
    plinth-and-post collision box the block itself always presents to
    `getCollisionShape`, because that check was never expressed as arithmetic to test in
    the first place — it only existed as a live `level.getBlockState(...)` call, which no
    unit test reaches. The exact class of gap rules 76/79/81 already name for anything that
    only a real world (or in this case, a real gametest) can exercise.

    **The rule:** a "does point X collide with solid geometry" check performed *from* or
    *near* a block that itself has a real collision shape has to explicitly exclude that
    block's own position, or every such check trivially fails the instant the query point
    is still within the source block's own bounds — which, for anything measured from a
    pivot on the block itself (an eye offset, a seat position, a spawn point), is exactly
    the common case, not an edge case.

    **The fix:** `TelescopeBlock.eyeWouldBeInsideSolidBlock` returns `false` immediately
    when the computed eye position's block coordinate equals the telescope's own position
    — proximity to the instrument's own base is expected, not an obstruction.

    **Guard:** all five telescope gametest scenarios, which exercise the real
    `useWithoutItem` path end to end — the exact gate this bug could never have passed
    through undetected, and did not.

---

84. **NEW — before wiring a camera-relevant hook to a specific render-pipeline method,
    read that method's actual caller chain; two hooks that both fire "once per frame" can
    still fire in the wrong order relative to each other.**

    **What actually happened.** design/astra-telescope.md §2.3.3 deliberately split
    camera work across two hooks: `RenderFrameEvent.Pre` to harvest input (reasoned to
    fire "once per frame, after the player has already turned"), and
    `ViewportEvent.ComputeCameraAngles` to place the camera (fires from inside
    `Camera#alignWithEntity`). Both claims about *when* `RenderFrameEvent.Pre` fires were
    true in isolation. What was never checked was where `Camera.update()` — the method
    that actually calls `alignWithEntity` and posts `ComputeCameraAngles` — sits relative
    to `ClientHooks.fireRenderFramePre`. Reading `Minecraft.renderFrame` directly settled
    it: `this.gameRenderer.update(...)` (which calls `Camera.update()`) runs *before*
    `ClientHooks.fireRenderFramePre(...)`, not after. Every frame, input harvested in
    `RenderFrameEvent.Pre` updated the mount for a camera alignment that had *already
    happened* using the *previous* frame's rotation — a one-frame-stale read, every frame,
    forever. Reported directly: "мир типо смещается на пару пикселей и миллисекундно
    сразу на место возвращается" — the world (never the rider's own already-smooth view)
    visibly stepping and correcting.

    **Why "fires once per frame" was not enough to check.** Two hooks can both be
    accurately described as frame-rate, single-fire events and still disagree about
    order — "once per frame" answers *how often*, not *when relative to what else*. The
    actual ordering guarantee this design needed — "after `MouseHandler` turns the
    player, before `Camera` consumes the result" — was true of `ComputeCameraAngles`
    alone. Splitting the work into a second, earlier-sounding hook introduced a seam that
    did not need to exist.

    **The rule:** when a plan names two separate hooks for two halves of the same
    per-frame operation, trace the actual call graph connecting them — not just each
    hook's own firing frequency — before trusting that the split preserves the intended
    order. If one hook alone is proven to run at exactly the right moment (already true
    of `ComputeCameraAngles` here), prefer doing the whole operation there over splitting
    it across a second hook whose relative position was assumed rather than read.

    **The fix:** `TelescopeCamera` no longer subscribes to `RenderFrameEvent.Pre` at all.
    Input harvesting and camera placement are both done inside
    `onComputeCameraAngles` — the one hook already proven (by reading
    `Minecraft.renderFrame`/`GameRenderer.update`/`Camera.alignWithEntity` directly, rule
    2) to run immediately after `MouseHandler` turns the player and immediately before
    `Camera` consumes the pushed values.

    **Guard:** none automated — the same limit rule 76/79/81 already state: this class of
    bug is entirely about per-frame render-thread ordering, which no gate this project
    runs can observe. Found only because a human watched a real client and described the
    *shape* of the artifact (a shift that corrects, not a lag) precisely enough to point
    at a one-frame ordering bug rather than a smoothness tuning problem.

---

85. **NEW — `Entity#getInterpolation()` returns `null` by default; any entity whose
    rotation or position changes as fast as this mount's does needs a real
    `InterpolationHandler`, or every other client sees it snap instead of move.**

    **What actually happened.** `TelescopeMountEntity`'s rotation changes essentially
    every server tick while a session is active (`TelescopeAimUpdatePayload` arrives and
    applies via `setClampedAim` at tick rate). For the observing player this is
    irrelevant — their own view is driven entirely by `client.TelescopeCamera`'s direct,
    per-frame field writes, never through the network-sync path at all. For *every other*
    client, though, this entity's incoming position/rotation updates are ordinary network
    sync, handled by `Entity#moveOrInterpolateTo` — which checks `getInterpolation()`,
    finds vanilla's own default `null`, and falls through to setting the raw fields
    directly with no smoothing whatsoever. Reported directly: "в мультиплеёре сама
    моделька телескопа двигается типо не гладко а как будто бы фпс ей мало" — exactly
    what a value that snaps to a new state once per tick, with nothing smoothing between
    those snaps, looks like from the outside.

    **Why this one was easy to miss from the observer's own seat.** Every previous round
    of camera work was tested and reasoned about from the observing player's own
    viewpoint, where this bug is entirely invisible — that client never routes this
    entity's rotation through the interpolated path at all. The bug only exists for a
    *second* client watching the *first* client's session, a perspective every prior
    round's own reasoning (and every gametest, which has no second real client to watch
    from) had no way to occupy.

    **The rule:** an entity whose position or rotation is meant to be read by clients
    other than the one driving it needs an explicit `getInterpolation()` override before
    it ships, the same way rule 76 already asks "what renders this" the moment an entity
    type is registered — "does this need to interpolate for someone who is not its own
    controller" is the equivalent question for anything that moves as fast as a camera
    does.

    **The fix:** `TelescopeMountEntity` now holds a `InterpolationHandler` (vanilla's own,
    unmodified) and overrides `getInterpolation()` to return it, calling
    `interpolation.interpolate()` once per tick. This only ever affects the
    network-sync path (`moveOrInterpolateTo`); the observing client's own direct
    `setYRot`/`setPos` calls in `ComputeCameraAngles` still run after tick-phase
    interpolation in the same frame and simply overwrite whatever it produced, so the
    fix is free for the observer and real for everyone else.

    **Guard:** none automated — this is a rendering-smoothness property for a *second*
    client, which no single-client gametest or unit test can observe (the same honest
    limit rules 76/79/81/84 already name). Confirmed only by a human running two clients
    at once and watching one from the other.

86. **NEW — a source-scraping registration guard written against `DeferredItem<T> NAME =`
    silently has no opinion on `Map<Enum, DeferredItem<T>> NAME = registerX()` — an entire
    item *family* can pass every gate and still be invisible in the game.**

    **What actually happened.** `FILTER_TOKENS` (design/astra-research-m4b.md), eight
    real, craftable, JEI-covered, tier-placed items, shipped with zero entries in
    `ModCreativeTabs` — found by the user in play, not by any of `compileJava`, `test`,
    `runData`, or `runGameTestServer`, all of which were green. `CreativeTabCoverageTest`
    exists specifically to catch this failure mode (its own javadoc: four tools shipped
    the same way once already) and still missed it, because its regex,
    `DeferredItem<[^>]+>\s+NAME\s*=`, only ever matches a *plain* field declaration. The
    enum-keyed map shape this codebase already uses for a same-family roster (`PARTS`,
    now `FILTER_TOKENS`) declares as `Map<PartType, DeferredItem<LogicPartItem>> PARTS =
    ...` — a `Map<`, not a `DeferredItem<`, at the start of the type — so the regex never
    even considered it a candidate. `PARTS` happened to already have real coverage; the
    test would have said nothing if it had not.

    **Why this one was easy to miss on paper.** Every other completeness gate this
    session hit for the same item family — `JeiCoverageTest`, `TierTest`,
    `NoDeadEndsTest`, `TextureCoverageTest`, `LanguageTest` — reads its "what exists"
    list from generated output (`src/generated/resources`) or from `CraftingTree`, both
    of which enumerate a family's individual members regardless of how `ModItems.java`
    declares the roster field. `CreativeTabCoverageTest` is the one gate that reads
    `ModItems.java`'s own source text directly, which is exactly where the two
    registration shapes actually look different — a distinction that is invisible from
    every other gate's vantage point.

    **The rule:** a guard test that regex-scrapes a registry file for "does every
    registered X get used somewhere" has to explicitly enumerate *every shape X can be
    declared in*, not just the first one anyone happened to write it against. Adding a
    second declaration shape to a registry (a plain field, then later an enum-keyed map)
    is exactly the kind of change that needs its own look at every source-scraping test
    already covering that registry, the same "did I actually check" discipline rule 2
    already asks of API assumptions, applied to a project's own test suite instead of an
    external library.

    **The fix:** `CreativeTabCoverageTest` gained a second test,
    `everyRegisteredItemFamilyIsWalkedInACreativeTab`, matching
    `Map<[^,]+,\s*DeferredItem<[^>]+>>\s+NAME\s*=` separately and requiring
    `NAME.values()` to appear somewhere in `ModCreativeTabs` — the only coverage shape
    that makes sense for a map, since the tab has no way to name one entry by its enum
    key the way it names a plain field by its constant name. `ModCreativeTabs` itself
    gained the one missing line, `ModItems.FILTER_TOKENS.values().forEach(...)`.

    **Guard:** `CreativeTabCoverageTest.everyRegisteredItemFamilyIsWalkedInACreativeTab`,
    proven against both `PARTS` and `FILTER_TOKENS` existing today; fails on a future
    third family the same way the original test already fails on a future missing plain
    item.

87. **NEW — a design document's own headline mechanic can go entirely unimplemented
    while every gate stays green, because the gates test what was built, not what was
    promised. Twice now.**

    **What actually happened, both times.** (1) `design/astra-research.md` §3.1 designed a
    three-state object lifecycle (Unresolved → Observed → Identified);
    `ResearchState.identifiedObjects` shipped as a real, saved, synced field that
    **nothing ever wrote to through play** — `ClaimResolvePayload` read raw captures
    instead, and the middle-to-last step had no verb at all. Found by a player asking why
    research felt like nothing ("я не понимаю как работает ресёрч"), fixed by M4b, and
    §4a.0 records it. (2) `design/microgravity.md` §1 opens by explicitly *refusing* the
    lazy version of that phase — "a gravity multiplier. Jump higher, fall slower, done...
    rule 8's definition of a mechanic reskinned" — and states the real content in its
    first table row: *"Nothing to push against once you leave the ground → a jump is a
    **commitment**. You aim before you push, not during."* What shipped is the gravity
    multiplier that section refuses: `AsteroidGravity` scales `Attributes.GRAVITY` and
    nothing anywhere touches mid-air horizontal control, so vanilla air steering survives
    intact. Found in play — "если гравитация = 0 игрок просто может ходить по воздуху".

    **Why every gate missed it both times.** Nothing was *wrong*. In (1) the field, its
    codec, its sync and its tests were all correct — there was simply no writer. In (2)
    the attribute, its position-dependent value and its tests are all correct — there is
    simply no traction model. Rule 13 ("a sim model lands with its consumer") passes in
    both cases, because a consumer does exist; the gap is finer than "is this class used
    at all". Every test that exists asserts something true about the half that was built,
    and no test can assert the existence of a half nobody wrote, because a test for a
    thing that does not exist is a test nobody writes either.

    **The rule:** when a phase closes, re-read its own design document's rule-10 table and
    its refusals, and check each row against what the code actually does — not against
    what the tests assert, since the tests were written from the same half-built picture.
    The specific smell both instances share: **a design section that refuses a lazy
    version, followed by an implementation that is the lazy version.** That refusal
    paragraph is the highest-value thing to re-read before calling a phase done, precisely
    because writing it feels like having solved the problem.

    **The fix:** (1) shipped as M4b. (2) was closed by rule 97, below — picking between
    §7.3's candidate directions turned out to need its own leaf-plan pass, not a
    permanently open question.

    **Guard:** none automated for the general pattern, honestly — the same limit rule 85
    already names. "Does the code do what the prose promised" is not mechanizable, and a
    fabricated guard here would be exactly the artefact rule 12's `PREDATE_RULE_12` list
    refuses. The one mechanizable half is applied instead: **a document whose headline
    mechanic is known to be unbuilt must say so in its own `Status:` line**, where the
    generated `design/README.md` index puts it in front of anyone scanning for what is
    real. `microgravity.md`'s own instance of this is now closed (rule 97); a future
    instance would still need this same manual re-read to catch.

88. **NEW — "can this suit hold pressure" and "is the visor closed right now" are different
    questions, and `AtmosphereEvents` asked the wrong one for both barotrauma mitigation
    and the suit HUD's seal lamp.**

    **What actually happened.** `SuitLoadout.isSealed(wearer)` is a pure capability check:
    repaired helmet seal, repaired tank mount, a tank fitted with gas left in it — nothing
    about the ambient air the wearer is standing in. `AtmosphereEvents.barotraumaDamage`
    resolved its `sealed` argument to `Barotrauma.damage(...)` straight from that check, and
    `publishSuitTelemetry` OR'd it into the HUD's `SEALED_BIT`. But the mod already has a
    real, separate "is the visor closed right now" state machine — `SuitLifeSupport.tick`
    auto-seals only while ambient O2 partial pressure is below 16 kPa, and vents the helmet
    to ambient the instant it isn't. A player standing in a normal breathable room, wearing
    a fully repaired, fully tanked suit with the visor open (correctly, per `tick`), answered
    `isSealed() == true` purely from capability. A sudden decompression at that exact moment
    — a ruptured hull, a door left open — would have been treated as suit-mitigated and done
    little or no damage, when the wearer's visor was open the whole time and should have
    taken the full hit. Found by re-reading `SuitLifeSupport.tick`'s own seal gate
    (`wantsSeal && canHoldPressure`) against what the two call sites actually passed, not by
    a symptom in play.

    **Why it looked fine.** `isSealed()`'s own javadoc reads exactly like the thing a
    barotrauma check should ask ("true when the wearer is inside a suit that can actually
    hold pressure"), and it has a third caller — `AirlockControllerBlock` — where capability
    really is the right question (deciding whether it is safe to let a cycle finish venting
    a room the wearer has not sealed against *yet*). Two of its three call sites needed the
    instantaneous fact instead, and nothing distinguished "capable" from "currently sealed"
    by name anywhere in the codebase before this.

    **The rule:** a suit (or any equipment) that can be *capable* of a protection and
    *actively using* that protection at different times needs two differently-named
    predicates, not one overloaded to mean whichever the first caller needed. Before wiring
    a new caller to an existing `isX()`-shaped check, ask whether this caller wants the
    static capability or this tick's actual state — they read as the same question in
    English and are not the same question in the sim.

    **The fix:** `SuitCondition.isCurrentlySealed(ambientPpO2Kpa, suitCanHoldPressure)` — a
    pure function, colocated with `canHoldPressure` — is now the single source of the
    instantaneous fact; `SuitLifeSupport.tick` was refactored to call it instead of
    recomputing the same threshold locally. `AtmosphereEvents.barotraumaDamage` gained an
    `ambientPpO2Kpa` parameter and now resolves `sealed` through it; `publishSuitTelemetry`
    drops the old `HELMET_CO2 > 0f || isSealed(player)` proxy entirely in favor of the same
    call. `SuitLoadout.isSealed`'s javadoc now says plainly that it is capability, not
    current state, and points at the real one. First written on `SuitLifeSupport` itself,
    then moved to `sim.suit.SuitCondition` (rule 1: `SuitLifeSupport` imports
    `ServerPlayer`/`AttachmentType` and cannot classload under the plain unit-test runner).

    **Guard:** `SuitConditionTest` — a capable suit in breathable air (21 kPa O2) must read
    unsealed; a capable suit in thin air (10 kPa) must read sealed; an incapable suit never
    seals even in hard vacuum; exactly at the 16 kPa threshold reads unsealed, matching the
    `<` used everywhere else the threshold is checked.

89. **NEW — a machine's real container size is a third fact `ProcessingMenu`'s own two
    call sites have to agree with, and nothing checked that before now. It had already
    drifted twice.**

    **What actually happened.** `ProcessingMenu.slotCount(kind)` and its constructor's own
    slot-adding logic already had to agree with each other (rule 20's own "3-slot trap"
    comment, sitting right there in the code, describing exactly this failure mode for the
    winnower and explicitly declining to fix it). What nothing checked is whether *either* of
    them agreed with the one fact that actually matters: the block entity's own declared
    container size, `super(ModBlockEntities.X.get(), pos, state, N)`. Two machines had already
    drifted from it. `WinnowingTableBlockEntity` (`super(..., 3)`) splits its feed into
    heavies and lights — `finishBatch` pushes both — but `ProcessingMenu.threeSlots` never
    named `WINNOWER`, so its constructor added only two GUI slots (feed, heavies) and the
    lights product accumulated in a container slot the player could never see or empty.
    `CarbonylRefinerBlockEntity` (`super(..., 3)`) does the identical thing with pure nickel
    and "the iron gets a slot of its own" (its own doc comment) — same omission, found by the
    same new test in the same pass. Both machines would eventually report themselves blocked
    with an apparently empty output slot in front of the player, because the slot that was
    actually full was never drawn.

    **Why it looked fine.** `slotCount` and the constructor read from the same two
    boolean-returning functions (`oneSlot`, `threeSlots`), so they could never disagree with
    *each other* — rule 20's fix was real, just aimed at the wrong pair. Nothing in either
    function, or in any existing test, ever looked at what the block entity itself declared.
    `ControlWiringTest` checks that every `Kind` has a dial wired at both ends and a control
    the player can operate; it has no opinion on how many item slots a machine needs, because
    that was never the question rule 20 was answering.

    **The rule:** when N places must already agree with each other about a derived fact, ask
    whether there is an (N+1)th place — usually the thing being modeled, rather than another
    model of it — that they all have to agree with too, and check that explicitly. A menu
    class's slot count is not really about the menu; it is a claim about the block entity's
    container, and the block entity is the one place that fact cannot be wrong.

    **The fix:** `ProcessingMenu.threeSlots` now also names `WINNOWER` and `REFINER`. Both
    fall through to the existing generic three-slot branch unchanged (same `SLOT_ROW_Y - 10`
    / `SLOT_ROW_Y + 18` layout separator and fluidized bed already use — the numeric slot
    indices already lined up, since every one of these block entities numbers input/first
    product/second product as 0/1/2). `quickMoveStack`'s own independently-hardcoded
    `machineSlots` ternary — the thing rule 20's comment said was deliberately *not*
    `slotCount(kind)` — is deleted in favor of calling `slotCount(kind)` directly, since the
    two are supposed to be the same number and a second copy of that number is exactly how
    they stop agreeing next time.

    **Guard:** `ProcessingMenuTest.everyMachinesGuiSlotCountMatchesItsRealContainerSize` —
    scrapes every machine's real `super(..., N)` container size and every machine's GUI slot
    count from `ProcessingMenu`'s own `oneSlot`/`threeSlots` bodies (source-text scraping,
    not direct invocation: `ProcessingMenu` extends `AbstractContainerMenu` and cannot be
    loaded under the plain unit-test runner at all, matching `ControlWiringTest`'s own
    constraint), and fails naming every machine where they disagree — proven against this
    exact bug by finding a second, previously-unknown instance of it on the first run.

90. **NEW — a `switch` *expression* is exhaustive by construction; a `switch` *statement*
    is not, and every enum-drift bug this project has found by hand (rules 20, 86, 89) lives
    in that gap. Error Prone closes it at compile time for free.**

    **What actually happened.** Nothing was broken — this is a tooling adoption, not a bug
    fix, done at the user's explicit request to actually evaluate rather than reflexively
    defend hand-rolled code against a library that might do the job better. Two of Error
    Prone's built-in checks, `MissingCasesInEnumSwitch` and `UnnecessaryDefaultInEnumSwitch`,
    target exactly the shape of mistake this project keeps finding after the fact: a `switch`
    *statement* (not an expression — the compiler already refuses a non-exhaustive
    expression) over an enum, either missing a case with no `default` to catch the gap, or
    keeping a `default` that is actively harmful because it silently swallows every future
    case nobody remembers to add. Wiring it into `compileJava` at `ERROR` severity found
    exactly one live hit on the first run: `GateSymbol.capEnds`'s `switch (gate)` already
    covered every `Gate` value and kept a dead `default -> { }` anyway — removed, so a
    seventh gate type added later fails the build instead of silently drawing nothing for it,
    which is precisely how `GateSymbol` would have failed. Mutation-proven: reintroducing the
    same `default -> { }` line reproduces the exact compile error, confirmed, then reverted.

    **Why this and not the alternative caught this session.** A cheap `EnumMap` +
    `EnumSet.allOf()` JUnit assertion (checking a specific known family's key set never
    drops behind the enum) also came up as a candidate and is a real, valid pattern — but it
    only guards the one collection it is written against, the same "written against the
    first shape anyone thought of" limit rule 86 already named. Error Prone's two checks
    apply to *every* enum switch statement in the codebase, present and future, for a
    one-time build.gradle change, which is why it is worth doing globally rather than only
    where a bug has already been found once.

    **The rule:** when a bug is "a fact that lives in a family of similar constructs (every
    enum switch, every registration site) and any one of them could silently omit it," prefer
    a static-analysis rule enforced at compile time over a per-family runtime test — it
    covers constructs nobody has written yet. Keep the adopted rule set narrow and named
    (`disableAllChecks = true` then two explicit `check(...)` calls) rather than accepting
    Error Prone's full default bundle, which is a much larger adoption decision with a much
    larger false-positive surface this project has not evaluated.

    **The fix:** `net.ltgt.errorprone` plugin (4.1.0) plus `error_prone_core:2.50.0` — an
    older core (2.31.0) crashes outright on this project's JDK 25 toolchain
    (`NoSuchFieldError: TypeTag.UNKNOWN`, a javac-internals mismatch, not a project bug); 2.50.0
    runs clean. Applied to `compileJava` (and transitively `compileTestJava`) at `ERROR`
    severity for exactly these two checks.

    **Guard:** the compiler itself, from here on — plus the mutation test performed by hand
    above, since a build.gradle change has no JUnit test of its own to fail.

91. **NEW — a design document's own repeated promise can go unbuilt in the exact same
    document rule 87 already flagged, and a differently-shaped hole can hide even after the
    first one is found.**

    **What actually happened.** `design/microgravity.md`'s M1 "Does what" row and
    `Microgravity`'s own class doc state impact damage's whole content twice, in nearly the
    same words: "there is a speed below which a suited body simply absorbs it" / "a suited
    body absorbs a bounded amount of it." Neither ever shipped. `Microgravity.impactDamage
    (double)` took no suit argument, and `KineticImpactEvents` called it with nothing but the
    closure speed carried into the collision — a fully repaired, sealed, tanked suit and bare
    clothing took identical damage from an identical arrival. The document's own §4 test-plan
    table even enumerates "suited and not" as a variant, and no code path anywhere could tell
    the two apart. Found by audit, not in play.

    **Why it looked fine.** `MicrogravityTest` is thorough about the v² shape, the free
    threshold and the fatal anchor, and every one of those assertions is true. None says
    anything about suit state, because nobody wrote a fact for an argument that did not exist
    — rule 87's own point, that a test cannot assert the existence of a thing nobody wrote.
    §7 of the same document had already found and flagged one unbuilt promise (mid-air
    steering); this is a second, narrower one that survived the same audit, because it hides
    inside a class doc's own sentence rather than a headline design section.

    **The rule:** when a design document states the same promise twice — once in a class doc,
    once in its own decomposition table — check both wordings against the actual function
    signature before calling the phase closed. A repeated sentence is not evidence the thing
    exists; it is evidence someone meant to build it and it's easy to forget which promises
    were ever cashed in.

    **The fix:** `Microgravity.impactDamage(double speed, boolean suitedProtection)` — a
    fixed speed offset (`SUIT_ABSORPTION_SPEED`, half of `FREE_SPEED`) added to the free
    threshold only while sealed, leaving the curve's shape and `FATAL_SPEED` anchor untouched
    so protection is bounded rather than scaling with the hit. `KineticImpactEvents` resolves
    the suit's sealed state through the same instantaneous fact rule 88 built
    (`SuitCondition.isCurrentlySealed`), not a third parallel computation. The one-argument
    overload is preserved, unchanged, for every caller with no suit to ask about.

    **Guard:** `MicrogravitySuitProtectionTest` — an unsealed arrival matches the old curve
    exactly at five representative speeds; a sealed suit absorbs a speed that would already
    hurt an unsealed body; a sealed suit never costs more than an unsealed one at any speed;
    and at five times `FATAL_SPEED` a sealed suit still reads as severe, proving the bound has
    a bound.

92. **NEW — a field's own doc comment can claim single-sourcing while the field is still a
    second hard-coded copy of the number it claims to share.**

    **What actually happened.** `HabitatStandard.BREATHABLE_PPO2_KPA` and
    `SuitCondition.SEAL_BELOW_PPO2_KPA` were both independently typed `16.0` — and
    `HabitatStandard`'s own class doc already asserted they shouldn't be: "they are the same
    physiology the rest of the mod uses — this is not a second opinion about what is
    breathable, it is the same one." The claim was true in intent and false in code, and a
    third independent copy of the same `16` lived inside `O2Status`'s own classification band
    (found by this agent, fixed directly afterward — see below). Retuning the suit's auto-seal
    point would have silently left the habitat advancement judging different air than the
    suit it was supposed to agree with.

    **Why it looked fine.** `HabitatStandardTest` already checked the constant against
    `O2Status.classify` and passed, because the two literals happened to still agree. A
    passing test comparing two independently-typed numbers proves they match today, not that
    they cannot drift apart tomorrow.

    **The rule:** a doc comment asserting "this is not a second opinion, it is the same one"
    is a promise, not a fact, until the field it's attached to is actually sourced from the
    other one. An assertion of non-duplication sitting next to an actual duplicate is exactly
    the shape rule 20's "a literal repeated in two places is how they stop agreeing" already
    warns about.

    **The fix:** `HabitatStandard.BREATHABLE_PPO2_KPA` now reads
    `= SuitCondition.SEAL_BELOW_PPO2_KPA` directly instead of typing `16.0` a second time.
    `O2Status.classify`'s own independent `16` — a third copy, found by this agent as
    out-of-scope for its file list — was fixed in the same pass: it now reads `<
    SuitCondition.SEAL_BELOW_PPO2_KPA` too, with its class doc updated to explain why the
    number is shared rather than coincidental.

    **Guard:** `HabitatSuitSealAgreementTest` — a literal-equality check that the two
    constants cannot disagree because there is only one field now, plus a behavioral check
    that a room just below the suit's own seal threshold is exactly the room the habitat
    standard calls unbreathable, and that a capable suit in that same air actually seals.
    `BreathingTest.mildHypoxiaFloorAgreesWithTheSuitsOwnSealThreshold` extends the same check
    to `O2Status`.

93. **NEW — an enum's own fault text can promise slot-rejection when the actual, correct
    design has always been silent failure — and the design document already had it right.**

    **What actually happened.** `SuitSubsystem.TANK_MOUNT`'s fault description read "Broken:
    no oxygen tank can be fitted" — phrased, uniquely among the six subsystems, as a claim
    about what the item slot does rather than what breaks functionally. Nothing ever enforced
    it: `ModItems.OXYGEN_TANK` is a plain `Item` with no Curios `canEquip` override anywhere,
    so a tank has always gone into a broken-mount suit's slot as easily as a repaired one's.
    `design/suit.md` §5.1's own table already names the real consequence — "No tank can feed
    you" — and `SuitLifeSupport` already delivers it: `canHoldPressure()` requires both
    `HELMET_SEAL` and `TANK_MOUNT`, so a broken mount means the suit never seals and a fitted
    tank is simply never drawn from.

    **Why it looked fine.** Every sibling subsystem's fault text describes a felt consequence,
    and `TANK_MOUNT`'s actual downstream behavior was already correct via the same
    `canHoldPressure` AND — so nothing in play ever contradicted the wrong sentence. Only
    comparing the doc string's literal claim against the actual insertion path caught it.

    **The rule:** when one enum constant's description is shaped differently from its
    siblings, check which one is describing reality. A pattern that is uniform except for one
    entry is worth the five minutes it takes to ask why.

    **The fix:** reworded to "Broken: no tank can feed the suit, so it never seals," matching
    both the sibling style and `design/suit.md`'s own already-correct table. No behavior
    changed — actual slot-rejection was considered and rejected as new, unrequested friction
    inconsistent with every other subsystem and with `SuitLoadout`'s stated philosophy that a
    slot's job is visibility, not gatekeeping.

    **Guard:** `TankMountFeedTest` — a broken tank mount never seals even with a full tank
    fitted in hard vacuum, the mount isn't special-cased out of `canHoldPressure`'s AND, and
    the fault text itself is asserted not to claim a slot-rejection nothing enforces.

94. **NEW — a literal or formula computed twice agrees only until one copy changes —
    `GasPumpBlockEntity` restated `Valve`'s bore⁴ law by hand.**

    **What actually happened.** `Valve.flowFraction` is the one place the r⁴ throttle law
    lives — `squared * squared`, documented specifically so every gauge and the physics
    agree. `GasPumpBlockEntity.pumpOnce` computed the identical fourth power inline as
    `restriction * restriction * restriction * restriction` instead of calling it. The two
    produced the same number on every build to date, so no scenario test could have told the
    difference — the bug was dormant, not live, and would only have surfaced the day
    `Valve`'s formula changed shape and only one of the two copies moved.

    **Why it looked fine.** Nothing disagreed. `RunDiagnosis.label` already calls
    `Valve.flowFraction` correctly for its own throttle percentage, so the pattern of "ask
    Valve, don't recompute" was already established elsewhere in the same package — the pump
    was simply the one call site that didn't follow it, and a passing test suite has no way
    to see a coincidence.

    **The rule:** a formula that must stay in step with another has exactly one
    implementation, called from everywhere it's needed — never a second expression that
    happens to evaluate the same today. Grep for the shape of the computation, not just the
    named function, when auditing for this: a formula hidden as arithmetic reads as "just
    some multiplication," not as a duplicate.

    **The fix:** `GasPumpBlockEntity` now computes `Valve.flowFraction(restriction)` instead
    of the inline product.

    **Guard:** `GasPumpFormulaTest` (source scan, MC-free — `GasPumpBlockEntity` cannot be
    loaded in the plain test module at all) asserts the source calls `Valve.flowFraction(`
    and no longer contains the hand-rolled product. Mutation-verified: restoring the old line
    turns it red.

95. **NEW — a per-tick cost that scales with (callers) × (work) hides behind a doc that only
    counted the callers — `PipeNetworks`' leader election re-walked a shared run once per
    port, not once per interval.**

    **What actually happened.** `GasPortBlockEntity` elects one port per run to drive that
    run's shared network tick, and every port on the run asked the identical question on the
    identical 20-tick interval by independently calling `PipeNetworks.resolve` — a full flood
    fill of the whole run — purely to compare positions and find out who leads. A run's real
    cost was therefore (ports on it) × (its own pipe length), while the class's own doc
    claimed cost scaled with "openings" alone — true for how many *tickers* existed, but not
    for what each one cost.

    **Why it looked fine.** The doc's claim was checked once, when ticking moved from pipe to
    port, and never re-examined once ports could be added to a shared run in numbers. Nothing
    in the test suite measured walk *frequency*, only correctness of the resolved network —
    so a genuine performance regression could ship invisibly behind a fully green build.

    **The rule:** when N things each independently derive the same answer on the same
    schedule, the fix is to memoize the derivation for that schedule window, not to make the
    derivation cheaper — and a claim "cost scales with X" needs checking against what happens
    when X's *multiplier* grows, not just against X itself.

    **The fix:** `sim/pipe/TickMemo<K,V>` (new, MC-free, generic) memoizes one answer per
    (tick, key), forgotten the instant the tick advances. `PipeNetworks.resolveForLeaderElection`
    uses it, keyed per `ServerLevel` and starting `BlockPos`: the first port to ask in a tick
    does the one real walk and pre-supplies the answer to every other port the walk actually
    found, including the "too small to be a network" miss. `GasPortBlockEntity.serverTick`
    calls it instead of `PipeNetworks.resolve`. Deliberately **not** the persistent,
    event-invalidated topology cache a full fix would be (sketched in `design/plumbing.md`
    §2.7, not built — its invalidation hooks belong in block classes outside this change's
    scope) — it still re-walks every interval, it only stops paying the ports-multiplier on
    top of that.

    **Guard:** `TickMemoTest`, stated as a number rather than a feeling: 6 ports sharing a
    run over 10 intervals must cost 10 walks, not 60. Mutation-verified: disabling the
    cache's `containsKey` short-circuit turns 5 of 6 tests red, including that exact
    assertion (10 → 60).

96. **NEW — two places answering "is this pump connected" agreed only because nobody had
    built the one case where the answer differs — a room ported to itself reads as "1 in, 1
    out" by count alone.**

    **What actually happened.** `GasPumpBlockEntity`'s real routing decision checked that its
    inlet and outlet each resolve to exactly one volume *and that the two volumes are not the
    same one* — necessary, because two ports into the same room with a pump between them puts
    one volume on each face and is not a route at all. The Jade tooltip
    (`compat/jade/MachineStateProvider.appendPump`) was built only from the two face counts
    (`inlet == 1 && outlet == 1` ⇒ "routed"), with no way to see the same-volume case — so a
    self-ported pump, exactly the build `aRoomCannotPumpIntoItself` already gametests for
    gas-conservation, reports as merely *stalled* (implying it would run given room
    downstream) when it structurally never can. Also found: `AstronimaCommand.java` and
    `GasPumpBlockEntity` each independently wrote the same volume-count derivation.

    **Why it looked fine.** The common case — genuinely separate inlet and outlet volumes —
    is indistinguishable from the buggy case by count alone, and the existing gametest
    checked only that gas didn't move, never what the pump's own readout said about *why*.
    Two derivations of one fact will agree on every input except the one that exposes the
    missing term, and nobody had pointed a test at that one input from the display side.

    **The rule:** when a fact is reconstructed from raw components in more than one place,
    extract the actual predicate once and require every caller — including the display layer
    — to call it, rather than each caller re-deriving a plausible-looking approximation from
    the components it happens to have.

    **The fix:** `PipeNetworks.volumesOnSide`/`volumeCount` (single implementation) and
    `sim/pipe/PumpRouting.isUsable(inletVolumes, outletVolumes, sameVolumeOnBothFaces)` (new,
    MC-free — the one real predicate) now back `GasPumpBlockEntity.routed`. The Jade tooltip
    fix landed in the same pass this rule was written up (see below) rather than staying open.

    **Guard:** `PumpRoutingTest` — mutation-verified: dropping the `!sameVolumeOnBothFaces`
    term turns `oneVolumeOnEachFaceIsNotUsableWhenItIsTheSameVolume` red, which is the literal
    shape of the bug that was still live in Jade until this pass.

97. **NEW — rule 87's own headline example, closed: a gravity multiplier is not "a jump is a
    commitment" until something removes the steering nothing else was ever going to remove.**

    **What actually happened.** `design/microgravity.md` §1's first table row states the whole
    phase's real content: "Nothing to push against once you leave the ground → a jump is a
    **commitment**. You aim before you push, not during." What shipped was `AsteroidGravity`
    scaling `Attributes.GRAVITY` and nothing else. Vanilla's own air-control speed — the
    number `LivingEntity.getFrictionInfluencedSpeed` adds to velocity every tick while
    airborne — was never touched, so a player in zero gravity retained full steering: full
    acceleration, full stop, at will, mid-flight. From inside the game this reads as walking
    on an invisible floor, not as low gravity. Reported directly in play, written up as §7
    with three undecided candidate directions, and then **reported again, independently, in
    the player's own words a second time** before any of the three was built.

    **Why it looked fine.** Exactly rule 87's own diagnosis, restated: `Attributes.GRAVITY` is
    real, syncable, and every test asserting fall *rate* is correct. Nothing failed, because
    the missing thing — mid-air control — was never given a home for a test to check. A
    gametest cannot exercise this either: the harness cannot give a test player real movement
    input, so "does the player coast or steer" is a `runClient` question by construction, and
    §7 said so before the fix existed.

    **The rule:** when a design document's own refusal paragraph ("the lazy version is X, and
    X is not this") describes a control an existing attribute cannot express, look for the
    single vanilla method that actually applies player input to velocity, not for a new
    movement system. `Attributes` has an entry for gravity; it has none for "how much does my
    own input matter right now" — that fact lives in code, not in an attribute, and a fix
    that stays honest to rule 2 has to find where.

    **The fix:** `LivingEntity.getFrictionInfluencedSpeed` reads `onGround() ? <ground speed>
    : getFlyingSpeed()` — `getFlyingSpeed()` alone is vanilla's airborne air-control speed,
    and it is only ever called from the branch where `onGround()` is already false.
    `AirControlMixin` injects at its return and replaces it with `0.0F` in the asteroid
    dimension whenever `Microgravity.hasAirControl(onGround())` is false — a new one-boolean
    pure function (`sim/gravity`, MC-free), honest rather than under-engineered, because once
    the chosen candidate needed nothing from grip or surface, the real fact really was that
    simple. `moveRelative(0, input)` then adds the zero vector regardless of input direction,
    so existing momentum — the jump or shove already committed to — passes through
    `travelInAir` completely unchanged. Grounded movement, including the magnetic boots' grip
    and speed cost, is untouched by construction: the mixin's condition is never even
    evaluated on the ground.

    **Guard:** `MicrogravityTest.AirControl` proves the pure function both ways.
    `MicrogravityWiringTest.airControlIsCancelledInMicrogravity` proves the mixin exists, is
    registered, targets `getFlyingSpeed`, is gated on `ModDimensions.ASTEROID_LEVEL`, reads
    the shared fact rather than a second inline condition, and actually cancels the return —
    the same four-part shape already proven for rule 71/`VacuumFallMixin`'s sibling fix.
    Deliberately still `runClient` for the one thing no gate can answer: whether zero air
    control reads as space rather than as broken controls.

98. **NEW — a pump refused a second controller by name; a door answered the identical
    question with silence, and two airlocks could share one door and fight over its latch
    every tick.**

    **What actually happened.** `GasPumpBlockEntity` carries `claim`/`release`/`heldBy` — a
    lease-based ownership check `AirlockCommissioning.checkPump` consults every tick, and the
    reason two controllers plumbed to one pump report the second as "in use" rather than
    fighting each other's gate. `checkDoor` had no equivalent: it checked a bound door was
    real, still existed, and was not shared with the *same* controller's other terminal
    (`SAME_DOOR`) — never whether a *different* controller already held it. The door-lease
    registry backing the interlock records only a door's last-renewed tick, with no holder
    identity — any caller's renew extends the same lease. Two controllers commissioned onto
    one physical bulkhead door would both validate clean, each deciding the door's `LOCKED`
    state from its own unrelated cycle every tick — whichever ticked last on a given server
    tick won, making the interlock's real state a coin flip.

    **Why it looked fine.** The pump's ownership check is loud and gametested, so "two
    controllers can't fight" read as a solved pattern for this machine. Doors reuse the same
    commissioning shape, and `SAME_DOOR` — a different, intra-controller question — looks at
    a glance like it already covers "the same door twice."

    **The rule:** when one machine explicitly protects a shared, exclusively-driven resource
    against a second claimant, every other terminal that can be pointed at the same *class*
    of resource needs the identical protection, not an adjacent check that happens to also
    mention "shared."

    **The fix:** `AirlockCommissioning` gained a door-claim registry (per dimension, same
    lease window as the door-latch registry) with `claimDoor`/`releaseDoor`, mirroring
    `GasPumpBlockEntity` exactly; `checkDoor` reports `IN_USE` when another controller holds
    a live claim, and `AirlockControllerBlockEntity` claims both doors right after claiming
    the pump (failing safe on refusal) and releases them alongside it.

    **Guard:** `scenario_two_controllers_one_door` — a real, fully-commissioned controller
    claims a door; a second controller's own validation against the same door reads `IN_USE`;
    releasing frees it for the second. Removing the cross-controller check turns it red.

99. **NEW — an advancement's own name stated the condition that had to be true; the code
    that awarded it checked only the phase transition.**

    **What actually happened.** The "came home on stored air" advancement's own intent — and
    `design/airlock.md`'s — is that it fires on a repressurization that actually used tank
    gas. The award code fired it on every REPRESSURIZING→SEALED transition, full stop. That
    phase legitimately completes two legal ways — target pressure reached, or the tank runs
    dry — checked from tick 0 of the leg, and a tank already empty when "come home" was
    pressed earned the advancement having moved nothing.

    **Why it looked fine.** The common path — a tank the just-finished pump-down actually
    stocked — genuinely does move gas before completing, so the gap only shows on a tank
    drained by something other than the leg that's finishing.

    **The rule:** a trigger's award condition must be checked against the same fact its own
    description names, not against the phase transition that usually, but not always,
    implies that fact.

    **The fix:** a per-leg flag, reset when REPRESSURIZING is entered, set only when gas is
    actually extracted that leg; the award is gated on it.

    **Guard:** `scenario_airlock_does_not_claim_stored_air_it_never_used` — a real round trip
    earns the advancement; a second trip with the tank forced to zero completes into SEALED
    via the dry route but does not. Dropping the condition turns the second half red.

100. **NEW — a gametest's docstring named the airlock's real pace; its assertions drove a
    pressure ramp the test invented and never touched the controller, the pump, or the
    chamber — and fixing the test found a real, separate, severe bug hiding behind it.**

    **What actually happened.** The gametest proving "a chamber cycled down at the airlock's
    pace does not injure" — the whole argument for building the tier at all — never touched
    `AirlockCycle`, `AirlockControllerBlockEntity`, or `GasPumpBlockEntity`. It looped a
    hand-picked uniform pressure decrement invented to represent "~20 seconds" and asked the
    damage function whether *that* was safe. It proved the function safe against invented
    numbers, never against the real machinery's own single-tick venting dump or the pump's
    real once-per-interval stroke.

    **Why it looked fine.** The test's own docstring claimed fidelity — "driven through the
    same entry point the player tick uses, not by handing the curve two numbers" — true of
    the damage *function* call, not of the *pressure curve* fed into it. Rule 13 fidelity on
    one input and an invented other input read identically from the assertions alone.

    **The rule:** before trusting a passing scenario, check that every quantity it feeds a
    real function was itself produced by real, in-scope machinery — a synthetic input lets a
    real function's correctness prove nothing about the system the scenario claims to
    describe.

    **The fix:** rewrote the test to drive a real, commissioned controller and pump
    tick-by-tick, sampling real chamber pressure each controller tick and calling the real
    damage function with each tick's real delta — the identical call the game makes for a
    real player every tick.

    **Guard, and an urgent open finding:** the rewrite is its own guard, and it immediately
    found what a faithful test was always going to find: **it now fails**, because a real
    pump's first stroke moves enough gas in one interval that the per-tick barotrauma monitor
    reads it as a maximum-severity instantaneous collapse (18 damage, the ceiling) — a real,
    severe, pre-existing bug in the pump/barotrauma interaction, not introduced by this fix
    and not fixable within airlock-only file scope. **Not yet fixed as of this rule being
    written** — flagged for a dedicated follow-up; see `design/airlock.md`'s own note. The
    test was deliberately left red rather than weakened back toward the invented curve that
    used to hide this.

101. **NEW — a rising-edge latch held only in a plain field is a rising edge every reload
    re-detects, because the field — not the wire — is what a reload resets.**

    **What actually happened.** The airlock's redstone-equivalent cycle trigger fires on
    "wire was not live last tick, is now," tracked in an unsaved boolean. A lever or sensor
    wired to CYCLE and left live across a save, chunk unload, or restart reloads the field to
    false while the wire itself stays live; the first post-reload tick reads exactly that
    transition and fires a cycle nobody pressed.

    **Why it looked fine.** The edge logic itself is correct and matches its own doc comment;
    the gap is entirely in what survives the reload this project's own phase/binding
    persistence already thinks hard about. The flag sits right next to fields that already
    are saved, which made it easy to assume it was one of them.

    **The rule:** any field feeding an edge-trigger has to be saved wherever the thing it's
    compared against can itself survive a reload unchanged — a held-high wire is exactly such
    a thing.

    **The fix:** the flag is now written/read in `saveAdditional`/`loadAdditional`, the same
    way the controller's other persisted fields already are.

    **Guard:** verified by inspection against the identical pattern already used for four
    other persisted fields in the same class. A full round-trip regression needs a real wire
    held live across save/load on the mod's own pixel-routed wire system; no reusable test
    helper for that exists outside private, out-of-scope test infrastructure — named here
    rather than faked with a weaker test.

102. **NEW — a claim's figure drew with no visibility gate at all — worse than two design
    docs both believed.**

    **What actually happened.** `AtlasUi.rebuildDynamicLayer` added the `same_elements`
    claim's stroke to the dynamic layer unconditionally, regardless of whether either
    evidence object had ever been captured. `astra-research.md` §6a.1 states the rule this
    violates outright ("nothing is ever a link to a mystery"), and
    `astra-atlas-redesign.md` §7.1 — written specifically to relax that rule from
    "identified" to "captured" — itself describes the code it was about to change as "Today
    the code requires identified," which was also wrong: there was no condition of any kind.

    **Why it went unnoticed.** Both design docs described the code from an earlier read or
    from inference rather than re-reading `rebuildDynamicLayer`'s actual body at the moment
    of writing — rule 2's own lesson, applied to this project's own source rather than an
    external API. A claim visible from the first frame anyone captures either object doesn't
    look broken in a screenshot; it looks identical to a correctly-gated claim whose evidence
    just happens to already be captured.

    **The rule:** when a design document states what the *current* code does as the premise
    for a change, that premise is itself unverified until the actual file is re-read at the
    moment of writing — not carried over from an earlier pass or another document's
    description of it.

    **The fix:** `rebuildDynamicLayer` now wraps the claim's `addChild` in
    `Claims.SAME_ELEMENTS.requiredEvidence().stream().allMatch(research::captured)`, matching
    §7.1's actual intent.

    **Guard:** `AtlasUiRebuildGuardTest.claimFigureRequiresBothEvidenceObjectsCapturedNotIdentified`
    scrapes `rebuildDynamicLayer`'s source for the captured-gate condition and fails if it
    reverts to `::identified` or disappears entirely.

103. **NEW — a fixed swept volume is proportional to source pressure, so a pump's largest
    fractional bite — and largest kPa/s — lands the moment its source is fullest, not once
    it has thinned out. A chamber-sized airlock pump cleared the safe decompression rate by
    nearly double at one atmosphere, and spreading its transfer smoothly across every tick
    only made the problem visible instead of fixing it.**

    **What actually happened.** `GasPumpBlockEntity` used to dump a full
    `INTERVAL_TICKS`-worth of transfer into the chamber on the single tick the interval
    elapsed — the first, necessary fix (rule 95's sibling) spread that same total transfer
    smoothly across every real tick instead. That fix alone did not make the airlock safe:
    `scenario_airlock_is_safer_than_the_door`, rewritten to finally drive the real
    controller and pump (rule 100), still failed — now at the very first tick of PUMPING,
    chamber still near-full pressure, dropping 1.2 kPa in one 0.05 s tick (24 kPa/s, twice
    `Barotrauma.SAFE_FALL_KPA_PER_S`). The cause is the pump's own physics: a positive-
    displacement pump sweeps a fixed *volume*, so the *moles* it moves — and therefore the
    kPa it removes — scale with the source's current pressure. That makes its worst-case
    rate land at the top of the range, exactly backwards from the intuition "it slows down
    as it empties, so the end is the dangerous part." A second, separate discovery in the
    same investigation: `AirlockControllerBlockEntity#mediateGas`'s VENTING case dumped the
    residual chamber gas (the last few kPa, below the pump's own useful threshold) entirely
    on the first VENTING tick — contradicting `VENT_TICKS`'s own doc comment, "a brief hiss,
    not instantaneous, so it reads," which nothing had ever actually delivered.

    **Why it looked fine.** The pump's own lump-per-interval bug was hiding this: a whole
    interval's damage read as one large, obviously-wrong spike (17.9 of a possible ~18), so
    fixing the lumpiness looked like fixing the mechanic, and the resulting 4.2-damage
    reading looked like "much better, nearly there" rather than "still failing, differently."
    Only tracing the exact tick, phase and pressure delta (a temporary debug print, removed
    once the cause was found) separated the two independent causes hiding behind one number.

    **The rule:** a rate law proportional to a quantity that is *decreasing* has its worst
    case at the *start*, not the end — the opposite of where a "does it eventually settle
    down" review naturally looks first. And a residual/cleanup step's own doc comment
    promising gradualness ("a brief hiss, not instantaneous") is a claim to verify against
    the code, not assume true because it sounds like a minor detail.

    **The fix:** `GasTransfer.pump` now governs its own intake — real equipment moving gas
    out of an occupied volume is built with exactly this kind of flow governor, for exactly
    this reason. It caps the moles removed per call so the source's own pressure can never
    fall faster than `SAFETY_MARGIN` (0.9) of `Barotrauma.SAFE_FALL_KPA_PER_S`, reusing the
    same canonical safety constant everywhere else in the mod rather than a second invented
    number — and capping with a real margin, not the exact boundary, since `Barotrauma`'s
    own damage floor (`MINIMUM_DAMAGE`) applies in full the instant a rate is even
    fractionally over the limit; landing exactly on a floating-point-noisy boundary is not
    actually safe. Separately, `AirlockControllerBlockEntity`'s VENTING case now removes
    `1/ticksLeft` of whatever remains each tick — an exact linear ramp to zero by
    `VENT_TICKS`' own last tick — instead of the whole remainder at once, finally delivering
    the doc comment's own promise.

    **Guard:** `GasTransferTest.neverDropsSourcePressureFasterThanBarotraumaCallsSafe` drives
    the pump's own real rated displacement against a real chamber's own volume for a full
    second and asserts the resulting rate stays under the safe limit;
    `aSlowPumpIsNotThrottledByTheGovernorAtAll` proves the governor does not silently throttle
    a pump nowhere near the cap. `scenario_airlock_is_safer_than_the_door` — rewritten in
    rule 100 to drive the real machinery — is the end-to-end guard for the whole chain: it
    now passes, meaning the airlock is provably safer than the door it exists to replace,
    not merely asserted to be.

---

104. **NEW — a grace period built to smooth a *continuous* system through a momentary flicker
    silently disabled a *discrete*, key-triggered action for as long as the window stayed open —
    exactly the moment right after a jump, when that action was most wanted.** A magnetic-boots
    and coyote-time grace window (`gravity/GroundedTracker`) was added so the camera, WASD and
    orientation would not visibly jerk every time `onGround()` flickered false for a tick during
    an ordinary step. Every one of eighteen call sites in `design/eva-mobility.md`'s own tether/
    push-off leaf read that same grace window, including the two that fire a tether or a push-off
    from a key press — so pressing either key within ~250ms of last touching ground (precisely
    the instant after a jump or a previous push-off, when a player is most likely to want either)
    silently refused to do anything at all.

    **Why it looked fine.** The grace window's own job — stop ordinary walking from jerking — was
    genuinely being done correctly. Reported directly in play as "the tether only works far from
    the asteroid" before the actual pattern (a real real-time window, not a location) was pinned
    down; a second report ("even with no boots worn") was what actually separated "the magnetic-
    boots extension is too broad" from "the grace window itself is being read by the wrong kind
    of consumer" — the boots-only theory could not explain a still-booted-free failure.

    **The rule:** a grace period, debounce, or coyote-time window is a fact about *continuous*
    systems tolerating a momentary state flicker they never asked a question about. It has no
    business answering "is this discrete action currently allowed" — that question only ever
    wants the real, literal, instantaneous state, because the one moment the grace window is
    mid-window is systematically the moment right after the event (a jump, a push) that made the
    discrete action worth pressing in the first place.

    **The fix:** the two client-side fire methods and both payloads' server-side apply gates
    (`ClientTickHandler#toggleTether`/`#attemptPushOff`, `TetherFirePayload`, `PushOffPayload`)
    read real `entity.onGround()` directly, never `GroundedTracker`. The other sixteen call sites
    — every one of them a continuous system — were left exactly as they were; only the discrete,
    key-triggered subset needed separating out.

    **Guard:** none automated for the general principle — the same honest limit rule 76/79/83
    already state applies to a felt, real-time interaction no plain-JUnit test can drive. Named
    here so the next leaf that adds any kind of grace period asks "does anything discrete read
    this" before shipping it, rather than finding out the same way this one did.

105. **NEW — a raycast hit point sits exactly *on* a block's own surface, and flooring it into a
    block position (`BlockPos.containing`) lands inside the solid block for some faces and in the
    empty air just past the surface for others.** A tether fired at a block's face stored the raw
    hit point as its anchor; every tick, a mixin asked whether that anchor's own block was still
    solid, floored the stored coordinates to find out, and — for the three faces sitting on a
    block's own *upper* integer boundary (the top, and the two faces in a coordinate's positive
    direction) — got back the neighbouring air block instead, releasing the tether within a single
    tick of it ever attaching.

    **Why it looked fine.** The fix landed one round after `design/eva-mobility.md` round 12's own
    "wrong kind of consumer" fix (rule 104), which *also* made firing succeed near the ground for
    the first time — so the very next symptom ("it fires, then vanishes within a tick") read as a
    brand-new regression from that fix rather than a second, pre-existing bug the first one had
    simply been masking by preventing firing from succeeding at all near a surface. The very first
    live report of this leaf ("attaches to a side, never the top") had already been pointing at
    exactly this axis-dependent asymmetry, several rounds earlier — worth noticing on its own,
    since a symptom that depends on *which face* was hit is close to a diagnosis by itself, not
    merely a repro step.

    **The rule:** never derive a block position from a raw raycast hit point without first moving
    it a hair off the surface, along the hit face's own inward normal, toward the block that was
    actually hit. The nudge only ever needs to happen once, at the moment the point is captured —
    nothing that reads a stored position afterward needs to know the surface was ever involved.

    **The fix:** `sim/gravity/Tether#nudgeIntoBlock` — a small, Minecraft-free function taking the
    hit point and the face's own outward normal, moving the point `ANCHOR_NUDGE` (0.01 blocks)
    inward. `ClientTickHandler#toggleTether` calls it once, before the anchor is ever sent to the
    server; nothing downstream re-derives the anchor position from scratch.

    **Guard:** `TetherTest.nudgingIntoTheBlockResolvesToTheSameSolidBlockForAllSixFaces` hits a
    real block on all six of its faces at the exact boundary coordinate a real raycast reports,
    floors the nudged result the same way `BlockPos.containing` floors a real anchor, and asserts
    every one resolves to the block that was actually hit — including the three "positive" faces
    an un-nudged point would have rounded straight through.

---

106. **NEW — a client-to-server payload that ends up feeding real physics has to validate its own
    input's magnitude, not merely trust that a legitimate client only ever sends a well-formed
    one.** `design/eva-mobility.md` §1.7 named this question the moment push-off started setting
    real server-side velocity from client-supplied data, and deliberately left it open rather than
    assumed answered by an unrelated system's own reasoning — "worth a real check at that leaf, not
    assumed clear by this one's own answer." That check never actually happened until this rule:
    `PushOffPayload` fed a client-supplied "face normal" straight into
    `LocomotionAids#pushOffImpulse`, and `OrientationUpdatePayload` fed a client-supplied quaternion
    straight into the attachment `RcsThrustMixin` rotates a real thrust vector by every tick. Neither
    function caps or validates what it is given — both simply scale it — so a modified client
    sending an oversized vector or quaternion in either payload would have produced a proportionally
    oversized impulse or thrust: a real, undetected speed exploit, not a cosmetic glitch.

    **Why it looked fine.** Every legitimate call site really does only ever send a unit vector or a
    unit quaternion — `Direction#getStepX/Y/Z()` and a real orientation are both unit-length by
    construction — so ordinary play, and even every unit test written for either leaf, never
    exercised an oversized input. The gap only exists between "what the real client sends" and
    "what the wire format actually allows," which nothing short of reading the payload's own
    `apply()` with an adversarial client in mind was ever going to surface.

    **The rule:** the moment a network payload's own value starts multiplying into a real physics
    quantity (velocity, a rotation actually applied to something), the server-side `apply()` has to
    treat that value as untrusted input with a real magnitude, not as a fact — normalize a direction,
    normalize a quaternion, clamp a scalar — regardless of how well-behaved the mod's own client code
    happens to be. "This channel is not one vanilla's own anti-cheat inspects" (true, and already
    named) is a reason to add the check ourselves, not a reason it is unnecessary.

    **The fix:** `LocomotionAids#normalizedOrZero` (a new, Minecraft-free, unit-tested function) and
    `Orientation#normalized` (already existed, was simply never called on network input) are both
    applied inside `PushOffPayload#apply`/`OrientationUpdatePayload#apply`, before either value ever
    reaches real physics. A degenerate near-zero input becomes exactly zero rather than dividing by
    it — the same "no penalty, nothing happens" shape a genuine miss already has.

    **Guard:** `LocomotionAidsTest.normalizedOrZeroCapsAnOversizedVectorBackToUnitLength` (plus its
    unit-preserving and degenerate-input siblings) and
    `OrientationTest.normalizingAWildlyOversizedQuaternionStillOnlyEverRotatesNeverScales` both drive
    an intentionally 1000×-oversized input through the real fix and assert the result is bounded —
    not merely that normalization exists, but that it actually closes the exploit it exists for.

---

107. **NEW — a `forget(entityId)` method that exists is not the same claim as "this cache does not
    leak"; nothing had ever actually called it.** Two per-entity-ID maps added this same leaf
    (`OrientationSmoothing`'s render-frame smoothing state, `GroundedTracker`'s grace-period
    timestamps) grow by one entry the first time any entity asks either system a question, and
    neither ever shrank — `OrientationSmoothing.forget` was written, documented as "a leak this
    cache would otherwise carry forever," and then never wired to anything that actually happens.
    Unbounded on a short single-player session; a real, slow leak on a long-running or busy server
    where entities (players and mobs both — `GroundedTracker` serves every `LivingEntity`, not only
    players) come and go all day.

    **Why it looked fine.** A `forget` method sitting next to its own cache reads, on its own, like
    the leak has already been considered and closed — the doc comment even says so. Nothing short
    of grepping every call site of the method it just wrote would have shown that the one caller
    that was supposed to exist never got written.

    **The rule:** a cache keyed by entity ID is not finished the moment it has a removal method; it
    is finished the moment something real calls that method on every path an entity can stop
    existing on. Write the cleanup and its trigger in the same change, not as two separate steps
    where the second one is easy to consider implied by the first.

    **The fix:** both classes now subscribe to `EntityLeaveLevelEvent` directly (`GroundedTracker`
    common — mobs and players both, both sides; `OrientationSmoothing` client-only, matching where
    its own state lives) and call their own `forget`/equivalent the moment an entity actually
    leaves, rather than trusting some other system to remember to ask them to.

    **Guard:** none automated — the same honest limit rule 76/79/83/104 already state applies to a
    resource-leak-over-real-time claim no plain-JUnit test drives. Named here so the next per-entity
    cache this project adds treats "wire the cleanup to a real event" as part of writing the cache,
    not as a follow-up task easy to let slide.

108. **NEW — a `Screen`/`UIElement` field initializer that touches `Minecraft.getInstance()` runs
    on the server too, the moment anything opens the menu it belongs to.** Every LDLib2 machine
    screen (`MachineBody`, `design/ui-ldlib2-machines.md`) is built from
    `IContainerUIHolder#createUI`, which `ModularUIContainerMenu`'s own constructor calls — and
    that constructor runs on both sides: on the client from the open-screen packet, and on the
    **server**, synchronously, the instant `serverPlayer.openMenu(...)` is called, before any
    packet exists at all. `MachineBody`'s first draft cached `private final Font font =
    Minecraft.getInstance().font;` as a field, initialized in the constructor. On a real
    dedicated server, or under `runGameTestServer`, `Minecraft.getInstance()` is null there —
    every player opening any of the sixteen processing machines would have thrown immediately,
    on the server, the moment they right-clicked one.

    **Why it looked fine.** It compiled, and it worked in single-player every time it was tried:
    the integrated server shares its JVM with the client, so `Minecraft.getInstance()` resolves
    to the real instance even from code that is nominally running "on the server" — the same
    single-player-masks-it shape rule 41's own coyote-time bug had. Nothing about opening the
    menu locally could ever have surfaced this.

    **The rule:** a `UIElement`/menu class built from a `MenuProvider`/`IContainerUIHolder`
    construction path must not touch `Minecraft.getInstance()` (or any other client-only
    singleton) outside its own renderer or an explicit `LDLib2.isClient()` guard — the pattern
    LDLib2's own `ItemSlot` already follows for exactly this reason. A field initializer or
    constructor body is not a safe place for it, because both run on both sides.

    **The fix:** `MachineBody.font` became a lazily-evaluated method
    (`private static Font font() { return Minecraft.getInstance().font; }`), called only from
    inside `drawMachine` and what it calls — which itself is only ever invoked from
    `MachineBodyRenderer.drawBackgroundAdditional`, a rendering path that never runs server-side.

    **Guard:** `PlayerScenarios.feedSlotRefusesWrongItems` (`runGameTestServer`) now constructs a
    real `ModularUIContainerMenu` through `ProcessingUiHolder` server-side and exercises
    `quickMoveStack` against it — the one gametest in the mod that actually opens an
    `IContainerUIHolder`-backed menu the way a dedicated server would, rather than only ever
    through single-player's shared JVM.

109. **NEW — the real container size and the picture's own idea of the slot count are two
    separate facts, and only one of them was updated.** Reported live: *"веяльній стол есть
    визуально два слота а по факту их 3"* (the winnowing table visually has two slots but there
    are really three). `WinnowingTableBlockEntity` and `CarbonylRefinerBlockEntity` both size
    themselves 3 (a feed and two real products — light/dense streams, nickel/iron), and
    `ProcessingMenu.threeSlots(kind)` already listed both, so `ProcessingUi.addMachineSlots`
    correctly placed three real, clickable, extractable `ItemSlot`s for each. But
    `MachineBody.twoProductMachine()` — the *separate* method `drawMachine` asks before painting
    the product wells — named only `SEPARATOR` and `FLUIDBED`. The winnower's and refiner's third
    slot was completely real and worked in every functional sense; it simply had no well painted
    behind it, so nothing on screen suggested it existed at all.

    **Why it looked fine.** Two independent lists, both plausible in isolation:
    `ProcessingMenu.threeSlots` (real container/GUI-slot wiring) and `MachineBody.twoProductMachine`
    (which wells to paint) started life as one list before the LDLib2 port split the machine's
    logic across files, and only one of the two copies was carried forward correctly. Nothing
    checked that they still agreed — the exact shape rule 20 exists to name, and the same failure
    the pre-LDLib2 `ProcessingMenu`'s own comment already once recorded for the winnower's second
    product slot, which this port silently reintroduced.

    **The rule:** whenever "how many real slots a container has" and "how many wells the picture
    draws" are declared in two different places, they are the same fact stated twice, and a
    guard must read both and compare them — a human re-checking by eye is exactly how this
    shipped wrong twice.

    **The fix:** `MachineBody.twoProductMachine()` now also names `WINNOWER` and `REFINER`,
    matching `ProcessingMenu.threeSlots()` exactly.

    **Guard:** none automated yet — the same open gap `ProcessingMenuTest` already covers for
    slot *count* (scraped against real container sizes) without covering slot *painting*. Worth a
    follow-up test that scrapes `twoProductMachine()`/`oneSlotMachine()` against
    `ProcessingMenu.threeSlots()`/`oneSlot()` the same structural way `ReadoutWiringTest` already
    checks readouts against their filler.

110. **NEW — `ModRecipeProvider.itemLookup()` is a fact stated a second time, and nothing in
    the ordinary test suite ever reads the copy that matters.** Three machines built end to end
    this session (the heavy water cell, the titanium cell, the induction furnace) each got a
    working `CraftingTree.Shaped` entry, a full `sim/` test, and every structural guard test
    green — `compileJava`/`compileTestJava`/`test` all passed throughout. The first time anyone
    ran `./gradlew runData` — for an unrelated reason, fixing the mold model below — it crashed
    immediately: `IllegalStateException: CraftingTree id has no item mapping:
    astronima:heavy_water_cell`. `ModRecipeProvider`'s own class doc already warns "an id used in
    the tree without a mapping below fails datagen loudly" — the gap was that nothing made it
    fail the *test suite*, so "loudly" only fired the one time someone happened to run the one
    Gradle task this project's own testing discipline never otherwise touches.

    **The rule:** any fact `CraftingTree` states about an id (that a real recipe uses it) has a
    second place that has to agree (`itemLookup()`'s map) and disagreeing between them is invisible
    to `compileJava`/`test` alike, because neither ever calls `ModRecipeProvider.buildRecipes()`.
    The same shape as rule 109 — two lists, one human keeping them in sync by eye.

    **The fix:** the four missing entries (`heavy_water_cell`, `titanium_cell`, `titanium`,
    `induction_furnace`) were added; `./gradlew runData` then completed clean.

    **Guard:** `RecipeProviderCoverageTest` — scrapes every `Shaped`/`Shapeless`/`Cooking` id
    `CraftingTree` declares and asserts each has an `itemLookup()` entry, without running real
    datagen (rule 1: reads `ModRecipeProvider.java` as text, the same way every other structural
    guard in this suite avoids a bootstrapped registry). It also has to know about
    `itemLookup()`'s two *loop-built* entries — `PartType.values()` and `SpectralLine.values()`,
    each concatenated into a key rather than written as a literal `map.put("id", ...)` — or every
    logic gate, memory chip and telescope filter reports as "missing" when none of them are; both
    enum classes are Minecraft-free, so the test calls `values()` on them directly rather than
    guessing the id list a second time.

111. **NEW — a new block gets its English strings for free from datagen; the Russian file is
    hand-written and gets nothing for free.** The same three machines above (rule 110) shipped
    with `block.astronima.heavy_water_cell`, `item.astronima.titanium` and five more English
    strings auto-generated by `ModLanguageProvider`/JEI, but no matching line was ever added to
    `assets/astronima/lang/ru_ru.json` — caught only by running the *full*, untargeted test suite
    (`LanguageTest.everyEnglishStringHasARussianOne`), not by any of the targeted test runs used
    while building those three machines one at a time.

    **The rule:** a guard test that reads two generated artifacts and diffs them only catches a
    gap on a run that regenerates both — `src/generated/resources/.../en_us.json` needs
    `runData` (or at least the datagen task the ordinary `test` task already depends on) to be
    current, and a *targeted* `--tests` run that never touches unrelated suites like `LanguageTest`
    can go green while a real cross-file gap sits unreported. Run the full suite, not just the
    tests for what changed, before calling a multi-machine session done.

    **The fix:** the eight missing `ru_ru.json` lines were added, matching this file's own
    established register and phrasing for the same kind of note.

    **Guard:** already existed (`LanguageTest.everyEnglishStringHasARussianOne`) — the gap was
    process (running only targeted tests mid-session), not missing coverage.

---

112. **NEW — a point source occupies a real block volume, and a sampled line-of-sight walk
    toward its own centre can land inside that volume before it ever leaves it — making a source
    falsely block its own line of sight to anything close enough.** `atmosphere/Shielding`
    (design/radiation.md §1.1) samples the segment between an observer and a source at fixed
    intervals to ask whether anything solid stands between them, the same shape
    `SkyExposure.hasClearSky` already uses straight up. The RTG's own first gametest
    (`scenario_radiation_sources_inverse_square_and_real_shielding`) found real dose at zero
    blocks in every unit test and exactly zero at two real blocks in the actual game: a sample
    two-fifths and four-fifths of the way from a two-block-distant observer toward the source
    floors into the *source's own block* (its centre is the endpoint, but the block spans a
    whole cube around that centre), and an ordinary opaque block does not propagate skylight
    through itself either.

    **Why the unit tests never saw it.** `RadiationDoseTest` only ever exercises
    `RadiationDose.fromPointSource(ref, distance, lineOfSightClear)` with `lineOfSightClear`
    handed in directly as `true`/`false` — exactly rule 13's own warning about a test that enters
    through a door the player's own path never uses. The boolean itself, walking real blocks
    between two real positions, has no Minecraft-free equivalent to unit-test at all; only a
    gametest placing an actual block and sampling an actual line ever calls the real function.

    **The rule:** when a line-of-sight or raycast walk samples *toward* something that itself
    occupies a block volume (a source, a target, an anchor), explicitly exclude that endpoint's
    own block from the obstruction check — a source's material does not shield the source from
    itself, and the geometry cannot tell the difference between "the wall in front of it" and
    "the block it lives in" without being told.

    **The fix:** `Shielding.lineOfSightClear` computes `BlockPos.containing(to)` once and skips
    any sampled position that floors into it, before asking whether that position propagates
    skylight.

    **Guard:** `scenario_radiation_sources_inverse_square_and_real_shielding` — real inverse-
    square falloff between two unshielded distances, then a genuinely placed wall between source
    and observer reads exactly zero. Mutation-verified by reverting the exclusion: the near-
    distance sample reads zero again, for exactly the reason above.

---

113. **NEW — a registered item with no `CraftingTree.Source` of any kind is invisible to every
    reachability guard in the crafting test suite, not merely unreached by one.**
    `BootstrapReachabilityTest` and `NoDeadEndsTest.produced()` both only ever examine items
    `CraftingTree` already declares a `Source` for; an item that never got a declaration at all
    silently passes both, because neither test enumerates the actual item registry to compare
    against. Found auditing for cross-system softlocks: `astronima:platinum_group_grains`
    (design/platinum-group.md, an already-named gap) was invisible this way, and extending the
    same check against every `ModItems` registration surfaced two more, previously undiscovered:
    `astronima:telescope` and `astronima:display` have no recipe anywhere despite both being
    "built" mechanics — the telescope is the one real instrument the whole astra/Atlas research
    loop depends on, and had no way to be crafted in survival at all.

    **The rule:** a reachability guard that only walks what a data model already declares can
    never catch an item the model simply never mentions. Cross-check the model's own claims
    against the actual registry, parsed as source text (the same pattern
    `CreativeTabCoverageTest` already uses, since `src/test/java` has no Minecraft classpath to
    query the registry directly) — not just against itself.

    **The fix:** `NoDeadEndsTest.everyRegisteredItemHasASourceOrIsDeclaredExempt` parses every
    `DeferredItem` field in `ModItems.java`, resolves each one's *real* registry id, and fails if
    a registered id has no `CraftingTree.Source` and no named exemption. Resolving the real id
    matters on its own: a block-backed item inherits its block's own registered id, which is not
    always the same string as the item field's own name — `STARVING_SENSOR`/`FREEZING_SENSOR` are
    real fields registered under the older ids `oxygen_sensor`/`frost_sensor` from a
    `Watches`-enum refactor that deliberately kept the original ids, and a naive field-name guess
    reported two ids that do not exist as a false gap before this was noticed and fixed in the
    guard itself. `platinum_group_grains` and `celestial_atlas` are exempted with their own
    already-documented reasons; `telescope` and `display` are exempted too, but as a named, open
    gap for a future session rather than a silently invented recipe.

    **Guard:** `NoDeadEndsTest.everyRegisteredItemHasASourceOrIsDeclaredExempt` +
    `theNoSourceExemptListHasNoStaleEntries`. Mutation-verified: temporarily removing the
    `platinum_group_grains` exemption reproduces exactly `[astronima:platinum_group_grains]` as
    the sole failure, confirmed, then restored.

---

114. **NEW — two instruments captured the same real thing, and only one of them told
    `ResearchState` it had happened.** `SpectrographItem.capture()` wrote a `CapturedSpectrum`
    component onto the exposed plate stack and stopped there; `TelescopeCaptureAttemptPayload`,
    the newer of the two, additionally called `player.setData(ModAttachments.RESEARCH.get(),
    before.withCaptured(objectId))`. Every claim in `Claims.ALL` gates its stage-1 requirement on
    `Requirement.Identified`, reachable only through `SpectrumDecodeAttemptPayload`, which itself
    refuses unless `before.captured(objectId)` is already true. A player who used only the
    spectrograph — an instrument the game still hands out and lets you use successfully, sound and
    particles and all — made zero real Atlas progress and was never told why, matching a real
    player report of Atlas progress "resetting" that a prior session's trace could not otherwise
    explain.

    **The rule:** when two different player-facing verbs are meant to produce the same real fact
    (rule 46: one fact lives in one place), a fix or a refactor to one of them does not
    automatically keep the other honest — nothing type-checks "these two code paths agree
    conceptually," and a reachability test that only ever enters through the newer/preferred door
    (rule 13) will not notice the older one quietly stopped working.

    **The fix:** `SpectrographItem.capture()` now performs the identical `ResearchState` update
    `TelescopeCaptureAttemptPayload` does — read, check `alreadyKnown`, `withCaptured`, and (only
    when newly captured) the same "Captured: …" feedback message rule 18 already requires.

    **Guard:** `PlayerScenarios.spectrographExposesAPlateUnderOpenSky` — already existed for the
    plate-exposure half of this instrument's golden path — gained the missing assertion:
    `ResearchState.captured(Claims.objectId(SUN))` must be true after a successful capture. Real
    door (rule 13): calls `SpectrographItem.use()` directly, the same method a right-click
    dispatches to, not a shortcut around it.

---

115. **NEW — a registered block with no loot table entry of any kind drops nothing at all when
    broken, silently, and nothing before this rule ever cross-checked the two registries against
    each other.** Found while wiring the RTG's own loot entry (design/radiation.md): fourteen
    blocks across five different phases — the entire plumbing tier (`gas_pipe`, `gas_port`,
    `gas_pump`, `gas_tank`, `gas_valve`), the airlock controller, the display screen, both painted
    hull plate variants, the paraffin thermal-mass furniture block, three medical-tier machines
    (`decon_station`, `incubator`, `microscope`, `synthesiser`), and all three of v0.65
    Cryogenics's new blocks (`cryo_tank`, `cryo_cooler`, `freeze_dryer`) — had no
    `ModBlockLoot` entry at all. `compileJava`, `compileTestJava`, `test` and even `runData`
    stayed green through every one of them, because nothing in the ordinary test run ever asked
    whether `ModBlocks` and `ModBlockLoot` actually agreed with each other — the exact shape rule
    110 already named for `ModRecipeProvider`'s own `itemLookup()` map, one registry over.

    **Why it looked fine.** `runData` succeeding proves every *declared* loot table is
    well-formed; it says nothing about a block nobody ever declared one for. A block with no
    entry is not a datagen error at all — vanilla silently treats "never mentioned" as "drops
    nothing," which is indistinguishable from a deliberately bare block (`GAS_POCKET_CORE`,
    genuinely built that way — see below) right up until a player breaks one and gets nothing
    back.

    **The one real exemption, and the trap inside fixing it.** `GAS_POCKET_CORE`'s own
    registration in `ModBlocks.java` already declares `.noLootTable()` — vanilla's real "this
    block has no loot table at all" mechanism, where `Block#getLootTable()` returns
    `Optional.empty()`. Calling `add(block, noDrop())` for it anyway does **not** produce an
    empty loot table the way it does for every other bare block (`MOLD` uses exactly that
    successfully) — it throws `IllegalStateException: ... does not have loot table` at `runData`
    time, because `BlockLootSubProvider.add` unconditionally calls
    `block.getLootTable().orElseThrow(...)`. `.noLootTable()` and `noDrop()` answer two different
    questions ("is there a loot table id for this block at all" vs "what does the loot table
    say"), and only one of them is legal to call `add`/`dropSelf` against.

    **The rule:** every block registered in `ModBlocks` needs either a real `ModBlockLoot` entry
    or a documented, current reason it has none — the same discipline `NoDeadEndsTest.TERMINAL`
    already keeps for items that are used by holding rather than by being consumed. A block
    marked `.noLootTable()` in its own `Properties` is the one real "documented reason"; anything
    else is a gap.

    **The fix:** the fourteen real gaps got a plain `dropSelf`; `GAS_POCKET_CORE` was left alone
    and documented rather than "fixed."

    **Guard:** `LootCoverageTest` — scrapes `ModBlocks.java` and `ModBlockLoot.java` as text
    (rule 1's usual reason: a real registry needs a bootstrapped Minecraft this plain unit test
    does not have), asserts every registered block name appears in the loot provider or sits in a
    written `INTENTIONALLY_BARE` set, and separately asserts every exemption still both exists
    and still actually declares `.noLootTable()` — so an exemption that stops being true (the
    block's own properties change, or the block is deleted) fails the same way a stale
    `NoDeadEndsTest.TERMINAL` entry already does. Mutation-verified both ways: removing a real
    `dropSelf` call reds the first test; adding a fake exemption for a block that does not declare
    `.noLootTable()` reds the second.

---

116. **NEW — a "correct operation never accumulates" claim was checked at the wrong
    temperature schedule, and the real one leaks about 9% of an entire batch's nickel and carbon
    monoxide for real, silently, every time.** `CarbonylRefinerBlockEntity.setpointK()` holds one
    single temperature, `Carbonyl.DECOMPOSING_COMPLETE_K`, for a whole charge — forming and
    decomposing both fully saturated from the very first tick, by design, specifically so the
    machine can never sit in the poisonous forming/decomposing gap. `CarbonylTest`'s own existing
    coverage never exercised that: `aCompletedCycleHandsTheCarbonMonoxideBack` forms a charge
    completely first, then only afterward switches to the decomposing temperature — a two-phase
    shape that predates the single-setpoint redesign and cannot see what happens when both
    fractions saturate together. Found auditing for cross-system softlocks, chasing a much bigger
    worry (no recycling path exists anywhere for carbon monoxide, and it feeds `LIFE_CRITICAL`
    `pure_nickel`) that turned out to matter far less once this was fixed.

    **The rule:** sequential first-order kinetics with *equal* rate constants for the forming and
    breaking-down halves peaks the held intermediate at a real, substantial fraction of the whole
    charge (about 1/e of it, confirmed both by a standalone simulation and by the real code) — an
    "it settles quickly, so the accumulation is negligible" claim about a two-stage process has to
    be checked at the actual combined rate the two stages run at together, not assumed from how
    either stage behaves in isolation or in a staged, one-at-a-time test.

    **The fix:** `Carbonyl.step`'s `breaking` fraction no longer multiplies
    `decomposingFraction(temperatureK)` by the same per-tick `rate` throttle `forming` uses.
    Forming stays rate-limited — nickel walking out of a solid charge is genuinely
    diffusion-limited, which is what `rate` models — but decomposition, once the gas is already
    formed and hot enough, has nothing left to diffuse through and empties the same tick rather
    than bleeding out over dozens of them. The gap hazard itself is untouched:
    `decomposingFraction` is still exactly 0 throughout the forming/decomposing gap, so a machine
    actually parked there still fills with poison exactly as before — only the "fully hot,
    working correctly" regime changed.

    **Guard:** `CarbonylTest.aWholeChargeAtTheRealSingleSetpointLosesNegligibleNickel` — walks a
    whole charge at the real single setpoint, using the real machine's own constants
    (`CHARGE_NICKEL_MOL` 8, `STEP_RATE` 0.02, `LEAK_FRACTION` 0.002, mirrored as literals per rule
    1) rather than the two-phase shape that could not see this. Mutation-verified: restoring the
    `* rate` throttle on `breaking` reproduces a 9.107% loss, matching the standalone simulation
    used to find this to five significant figures; reverted and confirmed green again.

---

117. **NEW — three of six pathogen sources shipped with zero antibiotic coverage, for as long
    as the source enum has existed, and nothing ever cross-checked the two lists against each
    other.** `Strain.Source` has six values; `Infections.targetsOf` mapped only three drugs
    against three of them (`WRECK`/`CRYOPHILIC`/`COMMENSAL`) — `DUST`, `RECYCLER` and `SUIT` had
    no `Treatment` anywhere whose `against` set named them. An infection from any of those three
    could only ever be beaten by natural immunity, which tops out at `Immunity.RESTED` (0.85) and
    is *multiplied* by `Chronic.immunityFactor()` once marrow damage has scarred (0.45×) —
    `RECYCLER` (virulence 0.7) and `SUIT` (0.75) already exceed unscarred best-case immunity, and
    a single scar (from *any* severe infection, or from radiation alone) drops the ceiling to
    0.3825, below even the weakest of the three (`DUST`, 0.5). A player who caught a severe
    infection or took a real radiation dose once could then never again clear any of these three
    common, routine sources — an active, continuously symptomatic illness for the rest of the
    save, with no verb anywhere to fix it. Found auditing for cross-system softlocks; this is the
    sharpest one in the whole pass.

    **Why nothing caught it.** No test anywhere checked `Infections.KNOWN`/`targetsOf` against
    the full `Strain.Source` enum — the same shape rule 110/113/115/116 already found for other
    pairs of things assumed to agree because nothing ever asked.

    **The rule:** when a value adds a new case to an enum consumed by a separate, hand-maintained
    mapping elsewhere (a drug's target set, a recipe's ingredient list, a loot table), the enum
    compiling is not evidence the mapping was updated — write the guard that walks the enum and
    checks the mapping covers every case, the day the enum grows a case, not after a player finds
    the gap by living in it.

    **The fix:** `Infections.targetsOf` now also answers `DUST` (grouped with the narrow drug,
    alongside `CRYOPHILIC` — both arrive from outside, ice or dust, the same way) and `RECYCLER`+
    `SUIT` (grouped with the broad drug, alongside `COMMENSAL` — all three grow from the crew's
    own housekeeping rather than arriving). No new drug invented; the existing two just answer
    for one more source each, the same shape they already had. A drug's `help` in
    `Infection.step` is additive against virulence, independent of `immunity` (and therefore of
    `Chronic.immunityFactor`), so this alone is sufficient to close the trap — proven directly,
    not assumed: a marrow-scarred body still loses to `DUST` unaided, and the same body is still
    cured once a real course answers it.

    **Guard:** `InfectionsTest.everySourceHasAtLeastOneRealTreatment` (physio package — the real
    door, `Infections.KNOWN` itself, not a hand-built stand-in) +
    `InfectionTest.aMarrowScarredBodyStillLosesTheFightUnaidedButADrugStillWorks` (sim package —
    the underlying mechanism, checked directly against `Chronic`/`Infection` rather than assumed
    from reading the formula). Mutation-verified: reverting `targetsOf` to its original two-entry
    form reproduces `[DUST, RECYCLER, SUIT]` as the exact uncovered set; restored and confirmed
    green.

---

118. **NEW — a starting-kit item with completely ordinary Minecraft item behaviour and no
    recipe of any kind is a single point of failure for the entire mechanic it gates, not a
    softlock about the mechanic itself.** `astronima:eva_suit` existed only as a
    `CraftingTree.WorldSource` — "Salvaged from the crash — you are already wearing it" — with
    zero recipe. Nothing protects it from ordinary item loss (no soulbound/keep-on-death
    handling anywhere in the codebase — confirmed by grep before writing this): it drops on
    death like any other item, burns in lava, can drift away unrecovered on an untethered EVA,
    despawns if not retrieved in time. A genuinely lost original permanently closed the entire
    EVA half of the game — every ore hunt, every future trip outside — for the rest of the save,
    with no verb anywhere to reopen it. Found auditing for cross-system softlocks, prompted
    directly by the user asking "if it breaks, can I make a new one?" and the honest answer at
    the time being no.

    **The rule:** a `WorldSource`-only item is a deliberate, permanent design choice for some
    things (`astronima:celestial_atlas`, rule 113 — no recipe *on purpose*, named and tracked)
    and an accidental single point of failure for others. The two look identical in
    `CraftingTree` and the only way to tell them apart is to ask, for each one, "what happens to
    the mechanic this item gates if the player's one copy is ever genuinely gone" — a question
    worth asking explicitly for every `WorldSource`-only entry, not just this one.

    **The fix:** a real `Shaped` recipe (`design/suit.md`) — 6 `hull_plate`, 1
    `salvaged_circuit`, 2 `iron_rod`, the same weight class as `incubator` and deliberately not
    the cheapest thing this tier has. A freshly built suit starts exactly as broken as the
    original: `SuitCondition.WRECKED` is the data component's own default and the recipe sets
    nothing, so the repair loop `design/suit.md` is built around stays real rather than being
    sidestepped by building a second suit instead of repairing the first.

    **Guard:** `ExpeditionTest.aSecondEvaSuitIsARealCraftWithARealIngredientCost` — the real
    ingredient cost, pulled from `CraftingTree` itself rather than duplicated by hand, so a
    future edit to the recipe changes this test's required inventory too. Mutation-verified:
    shrinking the pattern's iron_rod count from two to one reproduces exactly the expected
    "should consume both rods it costs" failure; restored and confirmed green.
    `PlayerScenarios.scenario_a_second_eva_suit_can_be_built_from_scratch` — the real door twice
    over: `new ItemStack(ModItems.EVA_SUIT.get())` is exactly what the real recipe assembles
    into (no data-component wiring anywhere for this item), and `EvaSuitItem.repair` is the same
    static verb `SuitRepairHandler` calls for a real player's real repair click. Confirms a
    freshly built suit starts with all seven subsystems broken and responds to the real repair
    verb identically to the original.

---

119. **NEW — a machine panel's overlap test modelled a rectangle that never matched what the
    screen actually draws, for every three- and four-slot machine in the mod, since the day
    per-kind panels were built.** `MachinePanel.plan(kind)` reserved every extra product slot at
    `(SLOT_OUT_X + SLOT + 4, SLOT_ROW_Y)` — one box, offset *horizontally* from the first output
    — for every kind, always. The real drawing code, `ProcessingUi.addMachineSlots`, has never
    drawn it there: it stacks the two product slots *vertically* at the same `SLOT_OUT_X`,
    `row - 10` and `row + 18`, and `IRON_SMELTER`'s real four-slot layout stacks *both* columns
    the same way. `MachinePanelTest.everyMachinesOwnPanelIsClean` called `Layout.reserve` with
    the wrong coordinates and dutifully reported no overlap — of a rectangle nothing on screen
    occupies. The real second product slot's real bottom edge sits at `row + 18 + SLOT = 62`,
    flush against `DIAL_Y = 62` with zero margin, which is exactly the kind of fragile fit a
    fictional test model can never flag. Found auditing the "every machine interface is the same
    one-in-one-out box, and text clips" report: the panels are one-in-one-out by deliberate,
    documented design (rule 46 — one shared kit so every device reads as the same equipment), but
    the *test* protecting the three- and four-slot exceptions to that was checking a shape that
    was never on screen.

    **The rule:** a `Layout`/`Box` overlap model is only as true as the coordinates fed into it —
    modelling a machine's real geometry by re-deriving it *near* the real drawing code, rather
    than reading the real drawing code's own constants, produces a test that can pass forever
    against a screen it has never actually described. When a Minecraft-touching class
    (`ProcessingUi`) and a Minecraft-free one (`MachinePanel`) must agree on the same real pixel
    positions, rule 16's "keep a second guarded copy, not a shared dependency" still applies — but
    the second copy has to be checked *against the number the drawing code uses*, not invented
    independently at the second site.

    **The fix:** `MachineKind` gained `isThreeSlot()`/`isOneSlot()`/`isTwoFeedsTwoProducts()`,
    mirroring `ProcessingMenu`'s own (now-public) `threeSlots`/`oneSlot`/`twoFeedsTwoProducts`
    exactly — a rule-16 second copy on the Minecraft-free enum, since `MachinePanel` cannot depend
    on `ProcessingMenu` without losing its own plain-JUnit testability. `MachinePanel.plan(kind)`
    now branches on these and reserves the *real* stacked boxes, using the same `row - 10`/
    `row + 18` offsets `ProcessingUi` uses, for every kind instead of one universal (and wrong)
    shape. The confirmed-dead no-arg `MachinePanel.plan()` — a leftover from before per-kind
    panels existed, never called outside its own test and one stale comment — was deleted rather
    than fixed, since `MachinePanelTest.everyMachinesOwnPanelIsClean` already calls `plan(kind)`
    for every `MachineKind` and made it redundant.

    **The same audit found two coverage guards whose own stated scope had quietly stopped
    matching the thing they claimed to guard**, the identical shape one level up:
    - `GuiTextTest`'s file walk covered `client/` only, so `compat/jei/ProcessingCategory.java` —
      which draws JEI's machine pages with the exact same `GuiGraphicsExtractor` a screen does,
      and whose text is generated prose that can run long in exactly the way a fixed label cannot
      — sat completely outside the "nothing draws raw text" guard. It happened to already be
      compliant (`MachineFrame.value`/`WrappedText.draw`, never a raw `graphics.text(` call), but
      nothing was checking that; the walk now includes `compat/jei` too.
    - `JeiCoverageTest.everyMachinePageShowsItsFeedAndProducts` asserted coverage via a
      hand-maintained `MACHINE_PAGE_ITEMS` map naming only 9 of the 21 `ProcessingMenu.Kind`
      values, and did so by grepping `ProcessingRecipe.java`'s *source text* for item names —
      never once calling `MachinePages.all()` or a `pages()` supplier for real. A machine whose
      page-building method started returning `List.of()` (a stale early return, a dropped last
      line, a branch no longer reached) would pass every existing JEI test, because the text
      describing the recipe is still sitting right there in the file; it is just never executed.
      This is architecturally unreachable from a plain JUnit test — building a page constructs
      real `ItemStack`s off `ModItems`/`ModBlocks`, which needs the registries only a gametest
      boots (rule 14) — so the assertion moved there rather than staying unwritten.

    **Guard:** `MachinePanelTest.everyMachinesOwnPanelIsClean` (existing, now exercising real
    per-kind geometry for the first time) + new
    `MachinePanelTest.theSlotShapeClassificationsAgreeWithProcessingMenu` (text-scrapes
    `ProcessingMenu`'s three methods and cross-checks every `MachineKind` predicate against them,
    rule 16 style). `GuiTextTest`'s scan now walks `compat/jei` alongside `client`. New gametest
    `astronima:jei_processing_pages_are_real` (`JeiRecipeInvariants`) calls `MachinePages.all()`
    and every `pages()` supplier for real, and fails if a page publishes zero recipes or a recipe
    shows neither an item nor a chart — the exhaustive, self-maintaining version of what
    `MACHINE_PAGE_ITEMS` was hand-listing 9/21 of. First run against the real registry caught its
    own false positive (`solarArray`/`generator`/`fuelCell`/`condenser` legitimately draw
    `ItemStack.EMPTY` — sunlight, room fuel gas, room humidity, not a slotted item — and are shown
    entirely through their chart), corrected before the check was trusted.

---

120. **NEW — every gap this audit's guard tests catch still had to be closed by hand, copy-pasting
    the same three-line fix pattern each time, which is exactly the kind of repetitive mechanical
    work that introduces its own mistakes and burns tokens for no design value.** `LootCoverageTest`
    (rule 115) had already proven it can *detect* a block with no loot table with total precision —
    but detection and remediation were the same step done by a human/LLM re-deriving the fix from
    scratch every time, for a fix that is always the identical templated line.

    **The rule:** a guard test must never fix the thing it is checking. A test that rewrites the
    code under its own assertion can never go red under a mutation again — rule 12's whole
    discipline (plan the test, prove it can fail, then trust it) stops meaning anything the moment
    the test can silently patch away its own failure. So detection and remediation have to live in
    two separate places, and remediation must never run as a side effect of `test`. This generalizes
    rule 8 ("design-first, name the lazy version") to tooling itself: the lazy version here would be
    a "self-healing" test, and it is exactly the version this rule forbids.

    **The fix:** a new `./gradlew fix` task (`build.gradle`) runs `tools/autofix.py`, a script kept
    completely outside the `test` task graph. It holds a `GAP_FIXERS` list — one entry per gap class
    it knows how to close, each a `(name, fixer_fn, log_detail)` tuple — so the list is designed to
    grow rather than stay a single special case. It currently handles one class, mirroring
    `LootCoverageTest`'s own detection logic exactly: a block registered in `ModBlocks.java` with no
    `ModBlockLoot` entry and no `.noLootTable()` declaration gets a templated
    `dropSelf(ModBlocks.X.get());` line appended after the last existing one — safe only because
    rule 115 already established `dropSelf` as the correct default for a *true absence*; the script
    never guesses that a block should drop something other than itself, and a block that needs a
    real (multi-item, chance-based) loot table still needs a human or an LLM to write it by hand.
    Every applied fix is appended to `tools/AUTOFIX_LOG.md`, timestamped, append-only — a real audit
    trail of what has ever been changed automatically, never hand-edited.

    Proven end-to-end on a real gap, not a synthetic one: `PARAFFIN_THERMAL_MASS`'s existing
    `dropSelf(...)` line was removed from `ModBlockLoot.java` to open a genuine hole, confirmed red
    (`LootCoverageTest` failed on exactly that block), then `./gradlew fix` re-added the line —
    landing it after the last `dropSelf(...)` call at the point in the file `autofix.py` reached
    first, `UNLIT_TORCH`'s line, not the block's original position — and logged the change; `./gradlew
    test` was green again immediately after, no other edits made. The relocated line is functionally
    identical (order among `dropSelf` calls carries no meaning) and was deliberately left as-is, real
    proof the tool works rather than a diff to clean up.

    **The workflow this replaces the old copy-paste loop with:** `./gradlew test` catches a gap →
    `./gradlew fix` closes every gap it has a fixer for and explains what it changed → `./gradlew
    test` confirms the gap is actually gone. Two tasks, never one, and `fix` is never invoked
    automatically by anything else in the build.

    **Guard:** the pairing is proven correct by construction rather than by a meta-test — `fix`
    exists as a plain `Exec` task wired to nothing else in `build.gradle`, and `tools/autofix.py`
    imports nothing from the JUnit tree, so there is no code path by which running `test` can invoke
    it. The loot-coverage fixer's own correctness is exercised by the real repair described above,
    the same standard rule 12 asks of a JUnit test: proven able to fail (the block missing again),
    then proven to actually fix it, then confirmed green.

---

121. **NEW — dropping the one `vr_simulation_pod` item while already inside the pod's own void
    permanently stranded a non-op player.** Game-design audit #2, finding B. `VrSimulationPodBlock
    .enter()` hands a spare pod item to a player who has none, so building/breaking the placed
    block can never lose it (`instabuild` makes both non-consuming) — but nothing stopped a plain
    drop (Q) while standing in the void itself. The dimension's own `dimension_type` JSON declares
    a real void (`min_y: -64`), so a dropped stack falls out of world bounds and is gone for good.
    With the item gone, the only exit (`VrSimulationPodBlock.exit()`, reached by right-clicking a
    *placed* pod block) is unreachable, and `VrPodSafety.onLivingDeath` cancels every death inside
    this dimension unconditionally — so the player cannot even die to reset. The one remaining
    door, `/astronima vrpod exit`, requires `LEVEL_GAMEMASTERS`. On a dedicated server where the
    player isn't opped, or a singleplayer world without "Allow Cheats," this was a genuine,
    permanent softlock.

    **The rule:** a safety net built for one hazard (`VrPodSafety`'s death-cancel, built for
    "explosions reset instead of killing") can silently turn a *different*, unrelated hazard
    (voiding your only key out) into a worse one than doing nothing would have — by removing the
    escape valve (death) that would otherwise have let the player recover. Auditing a dimension
    with an unconditional safety mechanism means asking what else that mechanism forecloses, not
    only what it was built to prevent.

    **The fix:** `VrPodSafety` gained `onItemToss` (`ItemTossEvent`), gated on `ModDimensions
    .VR_LEVEL` and `ModItems.VR_SIMULATION_POD` exactly like `onLivingDeath` is gated on the level.
    Cancelling `ItemTossEvent` alone is not enough - its own doc comment says cancelling only stops
    the stack from entering the world, it does **not** undo the stack's removal from the inventory
    that already happened before the event fires (confirmed against `CommonHooks
    .onPlayerTossEvent`'s real call site) - so the handler hands the stack back explicitly via
    `getInventory().add(...)` rather than trusting the cancel alone to be a no-op.

    **Guard:** extended `VrPodSafetyWiringTest` (source-text scraping, the same reason
    `onLivingDeath`'s own guard uses it: no harness player takes real damage or reliably tosses
    items through a real network path, see reference-gametest-harness-limits) with
    `theItemTossGuardChecksTheVrLevelAndActuallyReturnsTheStack`, checking all four things that
    have to be true in order: the level check exists, the item check exists, the cancel exists,
    the give-back exists, and both checks precede the cancel. Mutation-proven: removing the
    give-back line failed the guard with exactly the expected message; restored, confirmed green.

---

122. **NEW — water electrolyzer + fuel cell + dehumidifier was a closed, genuinely profitable
    free-electricity loop.** Game-design audit #2, finding C. `water_electrolyzer` splits a water
    bottle into H2/O2 straight into its room; `fuel_cell` burns stored H2/O2 back into real
    electricity (~250 W, 60% efficient); `dehumidifier` materializes fresh water bottles out of
    ordinary ambient room humidity, no glass-bottle input needed. Chained together, that is water
    in, real electricity out, water back — and `FuelCellBlockEntity`'s own doc comment says this
    exact shape ("running it backwards") was deliberately kept **out of** the fuel cell for this
    reason. It was possible anyway because the standalone electrolyzer (v0.6) reopens it through
    ordinary plumbing between two independently-approved machines.

    **The rule:** every `ProcessingBlockEntity` in this mod idles along on `IDLE_RATE` with zero
    power at all — the deliberate, cross-cutting "any machine can be hand-cranked" simplification
    (machines.md §7, "faster, never better"). That is a harmless shortcut for a rock crusher (a
    person genuinely can crank one slowly by hand) and a real bug for the one reaction in the game
    with no manual-labour equivalent: real electrolysis needs actual, sustained electricity, full
    stop (design/oxygen.md §1 — every real route to splitting water needs it). Giving the
    electrolyzer a consumed catalyst "for symmetry" with `SabatierReactorBlockEntity`/
    `BoschReactorBlockEntity` was considered and rejected: the electrolyzer's own doc comment
    already argues, correctly, that real electrolyzer electrodes are durable equipment, not a
    reagent (design/chemistry-loop.md §2) — a catalyst there would be decoration, not chemistry,
    and would not even address the actual defect (electrolysis running without power at all).

    **The fix:** `ProcessingBlockEntity` gained `canRunWithoutPower()` (default `true`, matching
    every existing machine's behaviour exactly) and `WaterElectrolyzerBlockEntity` overrides it to
    `false` — the only machine in the mod that does. `serverTick()`'s rate calculation now floors
    at `0` instead of `IDLE_RATE` and drops the crank-bonus branch whenever `canRunWithoutPower()`
    is false, so the electrolyzer makes zero progress with zero power, and progresses normally
    (power buys rate, same as everything else) the moment it has any.

    **Guard:** the existing gametest `scenario_water_electrolyzer_splits_water` now wires a
    charged `power_cell` before running (previously it finished a whole batch on `IDLE_RATE` alone
    with nothing powering it — exactly the bug this rule fixes, so the old setup would have
    silently regressed the moment it was corrected). New gametest
    `scenario_unpowered_electrolyzer_makes_no_progress` builds the identical machine with no power
    cell anywhere in the test at all and runs three batches' worth of ticks, asserting zero H2,
    zero O2, and the feed bottle still sitting in its slot untouched. Both real gametests (rule 13
    — no synthetic power-fraction stub), both confirmed running via
    `AutomaticEventSubscriber`/full `runGameTestServer` output.

---

123. **NEW — `TierTest`'s own "any route is enough" grouping let a `WorldSource` bootstrap
    permanently excuse a real crafted route that never stood on its own.** Game-design audit #2,
    finding H. `noRecipeNeedsSomethingFromALaterTier` groups every `CraftingTree.Source` by result
    and passes the whole group the moment any one route has no later-tier ingredient — correct for
    two genuinely independent crafted routes (an ingot from hematite and an ingot from reduced iron
    powder), but a `WorldSource` has zero ingredients by construction and so trivially "passed"
    regardless of what tier it sat at, silently vouching for any other route to the same result
    whether or not that route was actually in tier. `astronima:eva_suit`'s new second recipe
    (rule 121/`vr_simulation_pod`'s sibling fix, actually the eva_suit recipe from earlier this
    audit — SALVAGE-placed, METAL-tier ingredients, added on purpose) had never once been checked
    by this guard because of exactly this loophole.

    **The rule:** a bootstrap find is not a route whose ordering could ever be wrong, and grouping
    it alongside real crafted routes for an "any one passing" check lets it stand in for routes it
    says nothing about. When a coverage guard OR's several things together to decide "reachable
    enough," each thing being OR'd has to actually bear on the question — a placeholder that always
    passes is not evidence, it is a hole shaped like evidence.

    **The fix:** `noRecipeNeedsSomethingFromALaterTier` now filters `WorldSource` entries out before
    grouping — a result with only a `WorldSource` still passes trivially (nothing to check, same as
    before), but a result with both a `WorldSource` and a real crafted route now has that crafted
    route checked on its own merits. `eva_suit`'s METAL-tier second recipe is a deliberate, argued
    design decision (the moderate-cost replacement chosen over the alternatives when the single-
    point-of-failure was first fixed), not a bug to revert — so it moves into a new, explicit
    `TIER_INVERSION_EXEMPT` set with its own reasoning comment, the identical honest-exception shape
    `NO_SOURCE_EXEMPT`/`TERMINAL` already use elsewhere in this codebase, rather than being silently
    let back through.

    **Guard:** new `theTierInversionExemptListHasNoStaleEntries`, the same "an exemption that has
    quietly stopped being true is a lie" discipline `NoDeadEndsTest`'s own exemption lists already
    enforce — if `eva_suit`'s recipe were ever brought into tier, this test fails and asks for the
    exemption's removal rather than staying silently stale. Mutation-proven: temporarily emptying
    `TIER_INVERSION_EXEMPT` failed `noRecipeNeedsSomethingFromALaterTier` with exactly `astronima
    :eva_suit is SALVAGE and every CRAFTED route to it needs something later: astronima:iron_rod
    (METAL)`; restored, confirmed green.

---

124. **NEW — the decon booth's UV lamp never checked `CableNetworks` at all, making it the one
    Power-tier machine in the mod immune to a power outage.** Game-design audit #2, finding G.
    `design/decontamination.md` states the UV method costs "power" (against the rinse's "water,
    consumed"), but `DeconStationBlockEntity.serverTick` ran the lamp phase unconditionally, every
    tick, for free — the only consumer in the entire mod with a stated power cost and no wiring to
    back it.

    **The rule:** a design doc's stated cost is a real commitment, not documentation of an
    intention — the same shape as finding C two rules up (a fuel cell's own doc refusing a
    capability that a *different* machine quietly reopened), except here the refusal was never
    wired up anywhere at all rather than reopened elsewhere. When auditing a machine's real cost
    against what its own design doc claims, check the block entity's tick method directly rather
    than trusting the doc reflects the code.

    **The fix:** `DeconStationBlockEntity` gained `drawLampPower(level, seconds)`, the same
    `CableNetworks.resolveFrom` / `PowerCellBlockEntity.draw` / `PowerRun.sendAlong` path every
    other power consumer in the mod already uses (mirrored from `CryoCoolerBlockEntity`'s own
    `draw`), returning the fraction of `HeatBalance.WORKED_MACHINE_W` actually delivered. The lamp
    phase's exposure time is now that fraction times the real elapsed seconds — power buys rate
    here exactly as everywhere else, never a cliff — and with zero power the lamp is simply never
    "still useful," so the booth falls straight through to the water rinse it already had. Nobody
    is stranded: water alone still finishes the job, only slower and at a real cost.

    The lamp-vs-rinse decision itself (`lampShouldRun`) moved out of the block entity and into
    `Decontamination` (`sim/pathogen`, rule 1) — not a style preference: `DeconStationBlockEntity`
    cannot be loaded on the plain-JUnit classpath at all (no Minecraft classes available in
    `src/test/java`), so a pure static method declared *inside* it still fails to compile-test with
    "class file for ... BlockEntity not found." Moving the decision into an already-Minecraft-free
    sim class made it directly unit-testable, which is where `DecontaminationTest`'s new scenarios
    (§7) actually exercise it.

    **Guard:** `DecontaminationTest`'s new §7 scenarios cover the decision itself directly
    (mutation-proven: flipping the exposure comparison failed two of the three new tests with the
    expected messages; restored, confirmed green — also caught, and removed, a genuinely redundant
    `litSeconds > 0` guard the first draft added, since `afterUltraviolet` already returns the load
    unchanged for non-positive seconds). New `DeconStationPowerWiringTest` (source-text scraping,
    the same reason `VrPodSafetyWiringTest` exists — no gametest harness player is discoverable via
    `getNearestPlayer`, see reference-gametest-harness-limits) proves `serverTick` actually calls
    `drawLampPower` before `Decontamination.lampShouldRun`, mutation-proven by removing the draw
    call, confirming the exact expected failure, and restoring it.

---

125. **NEW — four of six pathogen sources had exactly one working antibiotic, contradicting the
    design's own stated reason for having more than one.** Game-design audit #2, finding F.
    `design/pathogens.md` §3.2: "a strain that shrugged off one antimicrobial is still answerable
    to another, which is the entire reason for having more than one." `Infections.targetsOf()`
    gave CRYOPHILIC and COMMENSAL two routes each but DUST, RECYCLER, SUIT and WRECK exactly one —
    and `Infection.stop()` permanently marks a course resistant for the rest of the bout on a
    single wrong guess or one missed 30-second redose during the 120-second course. For a
    single-drug source that is not a setback, it is the end: nothing else can ever cure that bout.
    Currently dormant (none of the four are wired to a real `infect()`/`expose()` trigger yet), but
    a landmine for whenever transmission work connects them.

    **The rule:** "more than one countermeasure exists" is not the same claim as "every failure
    mode has more than one countermeasure," and a design doc's own stated principle is worth
    checking against the actual per-item data, not just against whether the feature exists at all
    — the same gap shape as rule 115 (a coverage guard whose own scope had quietly stopped
    matching what it claimed to guard), here in game balance data rather than test coverage.

    **The fix:** `LAST_RESORT` now targets every `Strain.Source` — real pharmacology already
    supports this shape (a genuine last-resort antimicrobial is typically broad-spectrum, held
    back for resistance stewardship rather than narrower reach), and all three drugs already share
    the identical `strength` constant, so widening LAST_RESORT's reach costs nothing in potency.
    That alone gave DUST, RECYCLER and SUIT a real second line. WRECK needed a second, separate
    fix: it was already inside the *old* LAST_RESORT set, so widening LAST_RESORT changed nothing
    for it specifically — caught by this rule's own new guard test the first time it ran, not
    reasoned out in advance. WRECK now also joins `NARROW`, alongside CRYOPHILIC and DUST (the
    same "arrives from outside the habitat" grouping those two already share).

    **Guard:** new `InfectionsTest.everySourceIsAnsweredByAtLeastTwoRealTreatments`, sibling to the
    existing `everySourceHasAtLeastOneRealTreatment` (rule 117). Mutation-proven: removing WRECK
    from `NARROW`'s set failed with exactly `[WRECK]`; restored, confirmed green. The test caught
    its own author's first draft being wrong in exactly the way it exists to catch — widening
    LAST_RESORT alone left WRECK still single-drug, and the test said so immediately rather than
    the gap surviving to be found on a later leaf.

---

126. **NEW — suit-subsystem wear never surfaced anywhere before a subsystem actually failed.**
    Game-design audit #2, finding D, closing the open question `design/progression-economy.md`
    §9.1 itself already raised: "whether `SuitCondition`/the biomonitor gives any warning before a
    subsystem's quality actually crosses into worn-out." It did not — the only reader of a suit's
    wear state anywhere in the game was the on-demand repair screen, which nothing prompts a
    player to open before the regulator (the shortest-lived subsystem, cycle 9, ~11,583 s of real
    sealed time) silently crosses into the 2×-drain penalty `hematiteAloneDoesNotFitOneTank
    WithoutARepairedRegulator` already proved is real. A direct rule 7 violation ("a hazard ships
    with an instrument that warns before it kills").

    **The rule:** the same shape as finding G two rules up, in the opposite direction — there a
    design doc's stated cost had no code behind it; here a real, already-modelled hazard
    (`SuitWear.isWornOut`) had no instrument reading it at all. A model that exists and a warning
    that reads it are two different deliverables, and rule 7 is not satisfied until both exist.

    **The fix:** `SuitWear.worstSubsystem(int packed)` (new) names the subsystem closest to
    failing — the one number a proactive instrument needs, not a seven-row breakdown that buries
    it. `HudScale.suitWearColor(float fraction)` (new, alongside `oxygenColor`/`temperatureColor`
    — the exact same "pure display mapping, Minecraft-free so it can be unit-tested" contract that
    file's own doc comment already states) maps remaining life to GOOD/WARN/BAD. `BiomonitorBody`
    gained `drawSuitWear`, wired into the existing `drawConditions` column right where
    `drawAntibioticCourse` (this audit's earlier antibiotic-cover-lapse fix) already lives — reads
    `SuitLoadout.suit`, skips drawing entirely with no suit equipped, matching that method's own
    "nothing running, nothing drawn" shape.

    **Guard:** `SuitWear.worstSubsystem` and `HudScale.suitWearColor` are both plain-JUnit-testable
    by construction (rule 1/rule 46 — the same reason `lampShouldRun` moved into `Decontamination`
    for finding G rather than staying inline in a block entity that cannot be loaded on the test
    classpath at all). New `SuitWearTest.worstSubsystemFindsTheLowestLifeNotJustAnyLowOne` and
    `HudScaleTest.suitWearColourWarnsBeforeTheSubsystemActuallyFails`, both mutation-proven
    (flipping the comparison in `worstSubsystem` and removing the `BAD` branch from
    `suitWearColor` each failed with the expected message; both restored, confirmed green). The
    drawing code itself (`BiomonitorBody`) has no test, consistent with this codebase's own
    established limit — no client `Font` exists in any test tier here, the same reason
    `drawAntibioticCourse` (rule 121) has none either.

---

127. **NEW — a real item can be reachable, used everywhere downstream, and still have zero JEI
    page anywhere naming what makes it.** Reported live, by screenshot: looking up
    `metal_billet` in JEI showed only its info note ("work it on the forge…") and no recipe tab
    at all — confirmed by reading `ColdForgeBlockEntity`: the forge does two real steps
    (`consolidate`: grains/pure_nickel → billet; `strikeBillet`: billet → tool_head), but
    `ProcessingRecipe.forging()`'s two pages showed grains going straight to a tool head,
    skipping the billet entirely — a **known, deliberate** simplification ("The input shown is
    the FEED, not the billet", read straight from the old code's own comment) that turned out to
    cost the intermediate item all JEI presence, not just an oversight.

    **The rule:** rule 119's own shape, generalised past one machine. `CraftingTree.Transformation`
    already declares every real "machine turns item A into item B" fact for the reachability
    graph — it is the one place in the codebase where every such fact already lives, and nothing
    before this cross-checked it against what JEI's `ProcessingRecipe` pages actually show. A
    transformation can be true for reachability (an item is *allowed* to exist because something
    real produces it) while being invisible in JEI (no page anywhere names either end of it) —
    the two questions are checked by two completely different code paths and nothing kept them
    in agreement.

    **The fix:** `ProcessingRecipe.forging()` now returns four pages instead of two — a `pressPage`
    (grains/pure_nickel → billet, vacuum-only, no chart) for each alloy alongside the existing
    `forgePage` (now billet → tool_head, the real second step, chart unchanged) — matching
    `ColdForgeBlockEntity`'s actual two-step mechanic instead of collapsing it into one page.
    **Second, smaller finding from the same general check**: `SolarRetortBlockEntity.hydrationOf`
    accepts raw `asteroid_rock` as a second real DEHYDROXYLATION feed (a lower, real hydration
    fraction than tailings — `ROCK_HYDRATION` 0.48 vs `TAILINGS_HYDRATION` 0.62) that the retort's
    own JEI page never mentioned; not big enough to warrant a fifth page with a second,
    differently-scaled chart, so it is named in a note instead, with the real ratio.

    **Guard:** new gametest `astronima:jei_machine_transformations_are_visible`
    (`JeiRecipeInvariants`) — the exhaustive version of what finding this by screenshot was the
    manual version of. It walks every real `CraftingTree.Transformation`, builds the full set of
    item ids that actually appear (input/extraInputs/outputs) across every real, executed page
    from `MachinePages.all()`, and fails if either end of a transformation is missing from that
    set — unless the pair is named in a small, reasoned `EXCUSED_TRANSFORMATIONS` list (refills,
    a combustion state change, the magic tier's own separate system, a generator's scraped
    byproduct), itself checked for staleness the same way `JeiCoverageTest`'s other excused lists
    are. Passed clean against the real registry on the first run after the fix — including
    confirming `asteroid_rock` did *not* need its own entry, since the crusher's own pages already
    give it real JEI presence elsewhere (this check asks "does this item appear anywhere in JEI",
    not "does it appear on this specific machine's own page" — the retort gap above needed a human
    reading `SolarRetortBlockEntity` to find, not this test, and that distinction is worth knowing
    before trusting this guard to be the last word on any one machine's completeness).

---

128. **NEW — "has no entry" was the documented, on-purpose behaviour for every tool, machine and
    fixture in the mod's own chemistry tooltip, for every one of them at once.** Reported
    directly: *"every item needs its own formula — and not only mod items, vanilla ones this
    mod's own tree produces too."* `Chemistry.java`'s own class doc said outright: *"Everything
    not listed here — tools, machines, suits — has no entry, and `ChemistryTooltip` skips it."*
    True by design when written (three honest shapes: a pure substance, a mineral mixture, or a
    note — nothing pretended a wrench had a formula), and exactly the gap the report named: 154
    of the roughly 190 items `CraftingTree` can actually produce had nothing on them at all, and
    `ChemistryTooltip` additionally filtered out every vanilla-namespaced item outright regardless
    of coverage, so a smelted `minecraft:iron_ingot` could never show real chemistry however
    complete the roster became.

    **The rule:** a "some things don't have X, on purpose" design is only honest for as long as
    the boundary of X is actually correct. `Chemistry`'s three shapes were a genuine, defensible
    boundary for a hand-typed roster — nobody was going to type a formula for a machine by hand —
    but the boundary stopped being necessary the moment a fourth, *derived* shape became possible:
    `CraftingTree` already states, as data, exactly what every assembled item is made of, and
    nothing before this pass had connected that data to the roster reading it.

    **The fix:** `Chemistry.deriveAssemblies()` walks `CraftingTree.sources()` and combines real
    ingredient chemistry, item-count-weighted, for every `Shaped`/`Shapeless`/`Cooking` result
    with no hand-written entry — a fixed-point pass, since a wrench needs a rod that itself needs
    a billet, and the source list is not dependency-ordered. `CraftingTree.Transformation` is
    deliberately excluded: it names a real *machine process* for reachability (a Downs cell's
    sodium, a retort's magnesium oxide) — not "made of the same substance as," and deriving a
    reaction's product from its feedstock's own formula would simply be wrong. The one
    Transformation shape safely copied whole is a refill or a state change (a topped-up tank, a
    snuffed torch), where the physical object genuinely has not changed. `ChemistryTooltip`'s own
    mod-only namespace filter is gone, so a vanilla item this mod's own tree produces gets the
    same tooltip a mod item does.

    **The one real trap inside it.** `minecraft:iron_ingot` is declared `Cooking` from *both*
    `hematite_ore` (Fe₂O₃, real 69.9% Fe by mass) and `iron_powder` (already pure Fe) — smelting
    is a real reduction reaction, not a phase change, so deriving from whichever recipe the walk
    reached first made an ingot smelted from ore read as nearly a third oxygen. The same "a
    reaction product needs its own hand-written formula" rule the Transformation exclusion above
    states, just reached through a `Cooking` recipe instead of a `Transformation` this time —
    fixed by hand-writing plain iron directly rather than deriving it at all.

    **A second, quieter improvement found finishing the pass**: the forge's own alloys
    (`iron_nickel_grains`/`metal_billet`/`tool_head`) had been sitting behind a vague `NOTE_ALLOY`
    ("native metal, ratio not fixed") since the tooltip first shipped, even though the real,
    representative ratio (`ColdWorking.BASE_NICKEL`, the same number the forge's own notes already
    cite) was sitting one file away the whole time. Upgraded to a real binary Fe/Ni entry;
    `mineral_salts` similarly upgraded from a vague mixture note to plain `NaCl`, the real halogen
    residue `ChlorateDecomposition`'s own doc comment already names. `NOTE_ALLOY` deleted as
    unreferenced rather than left as a dead constant.

    **Guard:** new `ChemistryCoverageTest.everyProducibleItemHasAChemistryEntry`, walking
    `CraftingTree.sources()` the same way `NoDeadEndsTest`/`TierTest` already do — 154 missing
    before, 0 after. `ChemistryTest` gained
    `assembledToolsDeriveRealElementsFromTheirRealIngredients`,
    `vanillaItemsThisModProducesAreCoveredToo`, and
    `anAssemblyWithAnyNoteOnlyIngredientBecomesNoteOnlyItself` (an assembly built partly from
    something with no fixed formula — real organics, a deliberately unspecified isotope capsule —
    has to say so honestly rather than silently under-report the half of it it cannot express).
    Mutation-verified: skipping the note-propagation check, removing the hand-written iron_ingot
    entry (reproducing the trap above exactly), and swapping in the wrong `ColdWorking` constant
    each failed the expected test and nothing else; all three reverted and confirmed green. See
    `design/chemistry-tooltip.md`'s own Update section for the full writeup.

129. **NEW — rule 89's own guard test could never have checked the one machine rule 89 exists
    because of.** Adding `HF_DIGESTER` — this mod's second `twoFeedsTwoProducts` machine, next to
    `IRON_SMELTER` — to `ProcessingMenuTest.MACHINES` failed immediately, and not because
    `HfDigesterBlockEntity` was wrong.

    **What actually happened.** `ProcessingMenuTest`'s own `guiSlotCount` helper — a source-text
    replay of `ProcessingMenu.slotCount(kind)`'s logic, written because `ProcessingMenu` extends
    `AbstractContainerMenu` and cannot load under the plain unit-test runner — only ever checked
    `oneSlot`/`threeSlots`. It never learned `twoFeedsTwoProducts` existed, even though
    `slotCount` itself has checked it since rule 89 shipped (`IRON_SMELTER`'s own 4-slot
    container). The helper could not compute anything but 1, 3, or 2 for any kind — a real,
    permanently-blind spot for exactly the shape rule 89 was written to guard.

    **Why it looked fine.** `IRON_SMELTER` itself was simply never added to `MACHINES` — it
    appears in `ControlWiringTest`'s own copy of that roster, but not this test's. A helper that
    is never asked about the one kind it gets wrong looks indistinguishable from a correct one;
    the gap was invisible until a second `twoFeedsTwoProducts` machine existed to ask the
    question by accident.

    **The rule:** a source-text-scraping test helper that mirrors production logic (rather than
    calling it) needs the *same* maintenance obligation as the two things it is already proving
    agree — every branch the real logic gains, the replay has to gain too, or it silently stops
    checking the newest shape a machine can take. A one-time port is not a standing guarantee.

    **The fix:** `guiSlotCount` now checks `twoFeedsTwoProducts` and returns 4, matching
    `ProcessingMenu.slotCount` exactly. `IRON_SMELTER` added to `MACHINES` alongside `HF_DIGESTER`
    so the pre-existing kind is actually checked too, not just the new one — it passed cleanly,
    so this was a blind spot, not a live bug.

    **Guard:** the fixed `everyMachinesGuiSlotCountMatchesItsRealContainerSize` itself, now
    exercised against two real `twoFeedsTwoProducts` kinds instead of zero.

---

130. **NEW — a vanilla `Slot` never consults `Container#canPlaceItem`; only automation does.**
    Building `storage_drive`'s own live-capacity gate (design/data-cells.md §9) — `canPlaceItem`
    overridden to refuse a cell past however much connected `storage_frame` the player has built —
    looked complete: it compiled, the container's own contract was correct, and a hopper feeding
    the drive would have honoured it immediately.

    **What actually happened.** A plain `ChestMenu.sixRows(...)` builds its grid out of bare
    `Slot` instances, and `Slot.mayPlace(ItemStack)` — the method `AbstractContainerMenu`'s own
    click handling actually calls, confirmed by reading its real source (rule 2) rather than
    assuming the `Container` interface's method was in the loop somewhere — hard-returns `true`
    with no reference to `Container#canPlaceItem` at all. That method exists specifically for
    automation (`HopperBlockEntity` calls it directly); a player's own click in a menu never asked
    it anything. The mechanic this session set out to build silently did nothing for the one path
    a player would actually use.

    **Why it looked fine.** `canPlaceItem`'s own unit-level shape (the boolean logic, the slot
    arithmetic) was exactly right, and nothing about writing or reading that method suggests it
    is disconnected from the menu that is supposed to enforce it — the gap is between two vanilla
    classes, invisible from either one's own source alone.

    **The fix:** `menu/StorageDriveMenu.java`, a small `ChestMenu` subclass whose first
    `MAX_CELL_SLOTS` slots are a `CellSlot` overriding `mayPlace` to call
    `container.canPlaceItem(index, stack)` — the one line vanilla's own `Slot` is missing for a
    container that actually wants to say no.

    **Guard:** `scenario_storage_drive_unlocks_slots_with_connected_frame` constructs a real
    `StorageDriveMenu` and asserts `getSlot(index).mayPlace(...)` directly at the exact unlocked/
    locked boundary — the same call `AbstractContainerMenu.clicked()` makes, not a stand-in for it.

    **The rule:** a container that must refuse a specific slot needs a menu built with slots that
    actually ask it — implementing `Container#canPlaceItem` alone is necessary but not sufficient;
    verify with the decompiled `Slot`/`AbstractContainerMenu` source whenever a new container's
    gate is more than "accept anything," rather than trusting the interface contract to be wired
    in by default.

---

131. **NEW — `AbstractContainerMenu#moveItemStackTo` mutates a slot's `ItemStack` directly, never
    through `Slot#remove`.** Building `storage_terminal`'s own read-only display rows (design/
    data-cells.md §12) — a row shows a real item and a real total pulled live from every cell in
    the connected drives, and clicking it is supposed to run a real withdrawal
    (`StorageTerminalMenu.DisplaySlot#remove`, rule 130's own kind of override) rather than just
    move a number around.

    **What actually happened.** The first draft of `StorageTerminalMenu#quickMoveStack` treated a
    shift-click on a display row the same as any other slot: fetch `slot.getItem()`, then call
    `moveItemStackTo(stack, ...)` to shove it into the player's inventory. Reading
    `AbstractContainerMenu#moveItemStackTo`'s real source (rule 2) before shipping this showed it
    does not call `Slot#remove` at all — it calls `.shrink()`/`.setCount()` directly on the
    `ItemStack` object the source slot handed it, and separately `.setCount()`/`.split()` on
    whatever it merges into at the destination. For an ordinary slot backed by a real container
    entry this is fine (the object it shrinks *is* the stored stack). For a *computed* display
    row — a fresh representative `ItemStack` rebuilt from `TerminalView` every tick, not a real
    stored entry — shrinking that object touches nothing real at all: the player would have
    received a genuine stack in their inventory while the source ledger the row was supposedly
    drawn from never lost a single item. A live, real duplication bug, caught by reading the
    exact call path before writing the feature that would have shipped it, not after.

    **Why it looked fine.** `DisplaySlot#remove` itself was completely correct in isolation — a
    real withdrawal, capped to one stack, plan-based, unit-testable. The gap was one level up, in
    which vanilla code path a given player action actually travels through, and that is
    invisible from reading `Slot`'s own contract alone.

    **The fix:** `quickMoveStack` refuses outright (returns `ItemStack.EMPTY`) for any slot index
    inside the terminal's own container (display rows and the one real input slot) — shift-click
    does nothing there. A normal single click still works, because it routes through
    `Slot#tryRemove` → `Slot#remove`, both real, confirmed by the same source read.

    **The rule:** a slot representing anything other than its own container's literal stored
    entry (a computed row, a preview, an aggregate) must never be reachable through
    `moveItemStackTo` — check every path that can call it (`quickMoveStack`, shift-click, and
    drag-distribute's own `mayPlace`-gated collection) before trusting `Slot#remove`/`#mayPlace`
    overrides alone to be the whole story.

---

132. **NEW — a hand-rolled vanilla menu/screen never gets this mod's own LDLib2 chrome; it can
    only ever look like bare vanilla.** `storage_drive` (E2) and `storage_terminal` (E3) both
    shipped as a plain vanilla `ChestMenu` subclass and a plain `AbstractContainerMenu`/
    `AbstractContainerScreen` pair — a deliberate choice at the time (design/data-cells.md's own
    original §9/§12 notes), reasoned as "no existing LDLib2 sync-value consumer exists to verify
    against, and this environment cannot run a real client to check one visually." Both compiled,
    both passed every gametest this project can run without a client, and both shipped.

    **What actually happened.** The player opened both screens and reported them back directly,
    with screenshots: flat, textureless grey slots with no visible background at all, unable to
    tell one slot from another, and the terminal apparently unable to accept an item in its input
    slot at all — *"что єто за говно где нормальные интерфейсы... почему с кодексом у тебя всё
    получилось нормально, а дальше ты постоянно делаеш говнище"* (why does the codex work and
    everything else come out broken). Every other machine screen in this mod — the crusher, the
    incubator, the microscope, the synthesiser, the airlock — draws through this project's own
    `MachineFrame` panel/well/divider language (a square bezel, black glass, scanlines, a phosphor-
    green readout), built specifically because a *flat, gradient-shaded, forgettable* look had
    already been reported once before (`client/hud/MachineFrame`'s own class doc). A plain vanilla
    `ChestMenu`/`AbstractContainerScreen` never calls into any of that at all — it draws whatever
    vanilla or (for a bare `ItemSlot`) LDLib2's own default flat grey `ITEM_SLOT_TEXTURE`
    (`0xffbbbbbb`) draws, which is a textureless rounded rectangle with no well, no bezel, nothing
    that reads as this mod's own equipment. The "cannot verify visually" reasoning that justified
    skipping LDLib2 for these two screens was actually an argument for using the *pattern already
    proven* by every other screen, not against it — reference-ldlib2-machine-screen-pattern's own
    guard test (`feedSlotRefusesWrongItems`) already showed a real `IContainerUIHolder`/
    `ModularUIContainerMenu` can be built and asserted against without a client at all.

    **Why it looked fine.** Every gate this project can run without a live client — compile, unit
    tests, `runData`, `runGameTestServer` — only exercises logic, never pixels. A vanilla menu
    that gates its slots correctly and syncs its container correctly passes every one of those
    gates while looking nothing like the rest of the mod, because none of them render a frame.

    **The fix.** Both blocks rebuilt on the same `IContainerUIHolder`/`ModularUIContainerMenu`/
    `UIElement` + `Body`-and-renderer pattern documented in reference-ldlib2-machine-screen-pattern
    and used by every other machine: `StorageDriveUiHolder`/`StorageTerminalUiHolder` (menu split),
    `StorageDriveBody`/`StorageTerminalBody` (the `MachineFrame.panel`/`slot`/`divider` drawing,
    `@LDLRegisterClient`-registered), `StorageDriveUi`/`StorageTerminalUi` (the real `ItemSlot`s,
    added via `GuiSlots.at` so the hand-drawn well shows through underneath each one). The old
    `StorageDriveMenu`, `StorageTerminalMenu` and `StorageTerminalScreen` are deleted outright
    rather than kept alongside the new path.

    **The rule:** "this environment cannot verify a screen visually" is never a reason to skip
    this mod's own established UI pattern in favour of a hand-rolled one — it is a reason to reuse
    the *one* pattern this project has already proven compiles, gates, and (per direct player
    confirmation on every other machine) actually renders correctly, rather than inventing a new
    one that gates green while looking like nothing this mod would ship. A screen with no live
    player confirmation should look like the mod's other screens by construction, not by luck.

---

133. **NEW — LDLib2's own `ModularUIContainerMenu#quickMoveStack` has the same computed-slot
    duplication risk as vanilla's `moveItemStackTo` (rule 131), just through a different method.**
    Porting `storage_terminal`'s read-only display rows onto LDLib2 (rule 132's own rebuild) meant
    reusing a real `Slot`/`ItemSlot` per row for the free vanilla sync it buys — the plan going in
    was that `mayPlace` returning `false` (rule 130's own technique) would be enough to keep a
    computed row safe, the same as it was for the drive's real cell slots.

    **What actually happened.** Reading `ModularUIContainerMenu#quickMoveStack`'s real source
    (rule 2, from the decompiled LDLib2 sources jar) showed it does not use vanilla's
    `moveItemStackTo` at all — it calls `clickSlot.getItem()` for the live source stack, then
    `performQuickMoveStack`, which moves items via `dest.safeInsert(stackToMove)`; `Slot#safeInsert`
    calls `inputStack.split(transferableItemCount)` internally, which **mutates the source stack in
    place** exactly the way vanilla's `.shrink()` does, just via `ItemStack#split` instead. For a
    computed display row this is the identical bug rule 131 already found once: the player would
    receive a real item while the row's own backing ledger never actually lost anything. `mayPlace`
    alone does not block this path at all — `quickMoveStack`'s own first line checks
    `clickSlot.mayPickup(player)`, not `mayPlace`, before doing anything else.

    **Why it looked fine.** `mayPlace=false` is the exact fix rule 130 already established for
    "refuse placement," and refusing placement reads as the obvious, sufficient answer for a
    read-only row — the gap is that *removal* and *placement* are gated by two entirely separate
    methods (`mayPickup` and `mayPlace`), and only one of LDLib2's own duplication-prone paths
    checks the one this session had already reached for.

    **The fix.** Every display-row `Slot` overrides **both** `mayPlace` (refuse placement) *and*
    `mayPickup` (refuse pickup and, by extension, `quickMoveStack`) to return `false`
    unconditionally. Withdrawal is reached only through a dedicated
    `TerminalWithdrawPayload(pos, itemId)` client→server packet, sent from a `MOUSE_DOWN` listener
    added directly to the row's `ItemSlot`, whose server handler calls
    `StorageTerminalBlockEntity#withdraw` — a real, capped, plan-based withdrawal against the live
    connected cells, never a generic slot-remove path at all.

    **Guard:** `scenario_storage_terminal_browses_withdraws_and_deposits` builds a real
    `ModularUIContainerMenu` over a real `StorageTerminalUiHolder` and asserts, in order: a display
    row refuses `mayPlace`, refuses `mayPickup`, and — the actual regression guard for this rule —
    that `menu.quickMoveStack(player, 0)` returns empty and leaves the row's real total completely
    untouched; the real withdrawal is then exercised directly against `StorageTerminalBlockEntity
    #withdraw`, never through the menu at all.

    **The rule:** a slot standing in for a computed value needs every removal path checked
    individually against the actual framework in use, not assumed transitive from one override —
    `mayPlace` and `mayPickup` gate different things in both vanilla and LDLib2, and a duplication
    risk found once in one menu implementation (rule 131) should be treated as a hypothesis to
    re-verify, not a box already ticked, the moment the same computed-slot pattern moves to a
    different menu framework.

---

134. **NEW — the main hand's own `Item#use` always runs before the off hand's, so an
    unconditional main-hand side effect can pre-empt a two-item interaction entirely.**
    `data_cell`'s own dispense verb (`DataCellItem#use`: right-click in open air drops every
    logged item and clears the ledger) and `cell_compressor`'s own upgrade verb
    (`CellUpgradeItem#use`: reads whichever hand is *not* the one holding the compressor) were
    both built and tested independently, each correct in isolation.

    **What actually happened.** Reported directly by the player: applying a `cell_compressor` to a
    loaded cell "just threw all the items on the ground" instead of upgrading it. The two items
    interact correctly whenever the compressor sits in the main hand and the cell in the off hand —
    `CellUpgradeItem#use` fires first (vanilla always tries `InteractionHand.MAIN_HAND` before
    `OFF_HAND`, moving to the next hand only on `InteractionResult.PASS`), finds the cell, upgrades
    it, and returns `SUCCESS`, so the off hand's own `DataCellItem#use` is never even reached. But
    the natural, unremarkable way to hold "the thing being upgraded" is in the *main* hand — and
    with the cell in the main hand instead, `DataCellItem#use` fires *first*, unconditionally
    (nothing in it checks what the other hand holds), dumps the entire ledger, and returns
    `SUCCESS` — the compressor in the off hand never gets a turn at all. One interaction shape,
    two hand assignments, one of them silently destructive.

    **Why it looked fine.** Every gametest exercising `CellUpgradeItem` calls its `use` method
    directly with an explicit hand argument, which is exactly the assumption that hides this: a
    unit-level test of "the compressor upgrades correctly" never has to ask which hand order a
    real player would actually choose, or that vanilla's own dispatch order makes that choice
    load-bearing.

    **The fix.** `DataCellItem#use`'s dispense-in-open-air behaviour now also requires sneaking
    (`player.isShiftKeyDown()`), matching the sneak-only gate its own `useOn` (vacuuming from a
    container) already had — a plain right-click while holding a loaded cell now falls through to
    the off hand's own item unconditionally, restoring the compressor's normal path regardless of
    which hand holds which item.

    **The rule:** a `use()`/`useOn()` override on an item meant to be held *alongside* another
    interactive item (dual-hand interactions, this mod's own established `SuitRepairItem`/
    `CellUpgradeItem` shape) must never fire an irreversible, unconditional side effect on a bare
    click — gate it behind a deliberate gesture (sneak, per this project's own standing
    convention) specifically because vanilla's fixed main-hand-first dispatch order means such an
    item can silently pre-empt whatever the *other* hand was meant to do, and which hand a player
    picks for which item is never something to assume.

---

135. **NEW — `IContainerUIHolder`'s own `ContainerData` pattern, copied across five machine
    screens, has never actually synced to the client on any of them.** Building the storage
    terminal's own scrollbar (design/data-cells.md §18) needed the client to know two live
    numbers (`scrollRow`, `totalRows`) — the exact shape `IncubatorUiHolder`'s `setPointK()`,
    `AirlockUiHolder`'s status ints, `ProcessingMenu#dataFor`'s progress, and
    `SynthesiserUiHolder`'s selected index already use, all built on plain vanilla
    `ContainerData`/`SimpleContainerData`.

    **What actually happened.** Reading `AbstractContainerMenu`'s real decompiled source (rule 2)
    to confirm the sync path showed `broadcastChanges()` only ever diffs and sends `dataSlots` —
    the list `protected void addDataSlots(ContainerData)` populates. Grepping this entire project
    turned up **zero** calls to `addDataSlots` or `addDataSlot` anywhere, in any of the five
    `IContainerUIHolder`s that build a `ContainerData`. `ModularUIContainerMenu`'s own constructor
    (read in full, twice, this session) never calls it either — nothing in LDLib2 wires a
    holder-supplied `ContainerData` into vanilla's sync at all. Every one of those five screens'
    client-side `ContainerData` is a fresh `SimpleContainerData` that starts at all zeros and is
    **never updated**, meaning every live number they read — the incubator's own setpoint and
    door-window state, the airlock's own gauges, a processing machine's own progress bar, the
    synthesiser's own selected recipe — has been reading a permanently-frozen zero on the actual
    client this whole time, in every one of those five screens, regardless of the real server-side
    value.

    **Why it looked fine.** Every gametest that exercises these holders builds the menu
    **server-side only** (`PlayerScenarios`'s own established pattern, e.g.
    `feedSlotRefusesWrongItems`), where the holder's `ContainerData` reads the real block entity
    directly — the desync only exists on an actual second, disconnected client copy, which no
    gate in this environment can construct at all. Nothing short of a live `runClient` session
    watching an actual progress bar could have caught this, and none of the five screens had had
    that specific number checked in one yet.

    **The fix, applied to the terminal only (this pass's own scope).** `AbstractContainerMenu
    #addDataSlots` is `protected` — unreachable from an unrelated `IContainerUIHolder` class, only
    from a real subclass. `StorageTerminalMenu` (`menu/StorageTerminalMenu.java`) is a one-method
    subclass of `ModularUIContainerMenu` whose constructor calls `addDataSlots(holder.data())`;
    `StorageTerminalUiHolder#createMenu` and `ModMenus.STORAGE_TERMINAL`'s client-side factory
    both construct it instead of the bare shared class every other entry in `ModMenus` uses.

    **Not fixed here — flagged as a follow-up**, since this pass was scoped to the terminal's own
    scrolling, not an audit of every existing machine screen: `IncubatorUiHolder`, `AirlockUiHolder`,
    `ProcessingUiHolder` (via `ProcessingMenu#dataFor`), and `SynthesiserUiHolder` all need the same
    `*Menu extends ModularUIContainerMenu` + `addDataSlots` treatment before any of their own
    `ContainerData` values can be trusted to reach a real client at all. **Closed by rule 136,
    below.**

    **The rule:** a `ContainerData` built by an `IContainerUIHolder` does nothing on its own —
    verify `addDataSlots` is actually called (a real subclass, since the method is `protected`)
    before trusting any value it exposes to reach the client; a pattern copied correctly five
    times is still wrong five times if the one line that makes it real was never in any of them.

---

136. **NEW — closes rule 135's own follow-up: the same `addDataSlots` fix, applied to the four
    holders rule 135 named but did not fix.** Building the storage terminal's scrollbar (design/
    data-cells.md §18-19) found that no `IContainerUIHolder` in this project had ever actually
    wired its `ContainerData` to the client — rule 135 fixed `StorageTerminalUiHolder` alone,
    deliberately scoped to that pass's own feature, and named `IncubatorUiHolder`,
    `AirlockUiHolder`, `ProcessingUiHolder` (via `ProcessingMenu#dataFor`), and
    `SynthesiserUiHolder` as still reading a permanently-frozen zero on any real client: the
    incubator's own thermostat setpoint (and the door-window/dial rendering that reads it), the
    airlock's own status gauges, every processing machine's progress bar and setting dial across
    all sixteen kinds sharing one holder, and the synthesiser's own selected recipe.

    **The fix.** The identical, already-verified pattern rule 135 established for the terminal,
    applied four more times: `IncubatorMenu`, `AirlockMenu`, `SynthesiserMenu`, and
    `ProcessingUiMenu` — four new one-method `ModularUIContainerMenu` subclasses, each
    constructor calling `addDataSlots(holder.data())` — with a new package-visible `data()`
    accessor added to each holder (matching `StorageTerminalUiHolder#data()`) and both
    `createMenu()` (the server-side path) and the matching `ModMenus` entry's client-side factory
    lambda repointed to construct the new subclass instead of the bare `ModularUIContainerMenu`
    every entry with no `ContainerData` at all (`STORAGE_DRIVE`, `MICROSCOPE`) still uses.

    **The one real decision this pass made.** `ProcessingUiHolder`'s own domain half,
    `ProcessingMenu`, already exists as a pure-static class (`Kind`, `feedAccepts`, `dataFor`, a
    private constructor, every other member `static`) — its own name was already taken, so the
    new subclass is `ProcessingUiMenu` (matching `ProcessingUiHolder`'s own naming), a fresh
    top-level file rather than a nested class inside `ProcessingMenu`: nesting an instantiable
    `ModularUIContainerMenu` subclass inside a class whose whole shape is "no instances, only
    static utilities" would mix two unrelated jobs in one file for no reason `StorageTerminalMenu`'s
    own precedent (its own top-level file, next to its own holder) does not already cover.

    **A guard added, not just a fix.** Rule 135 had no test that could have caught a sixth holder
    built the same broken way — only a live client could have, and this environment cannot launch
    one. `ArchitectureRulesTest#rule136_everyHoldersContainerDataActuallyReachesTheClient` now
    reads every `menu/*UiHolder.java`, and for each one that declares a `ContainerData` field,
    confirms its `createMenu()` constructs something other than the bare `ModularUIContainerMenu`
    and that whatever it does construct actually contains a call to `addDataSlots`. A new holder
    built the same way this bug was built now fails the build instead of shipping silently broken.

    **Verified**: `compileJava`, `compileTestJava`, `test`, `runData`, `runGameTestServer` all
    green — every gametest exercising these four machines (incubator, airlock, all sixteen
    processing kinds, synthesiser) still passes building the menu server-side, the same reason
    rule 135 named for why no existing gate had caught the original bug in the first place; the
    only failures anywhere in the run remain the two pre-existing, unrelated
    `kilagraph:convert_number_format`/`string_format` locale mismatches. `runClient` remains the
    one honest gap no gate in this environment can close.

    **The rule:** when a bug is found and fixed at one of several structurally-identical call
    sites and the others are named but deliberately left for later ("flagged as a follow-up, not
    fixed in this pass"), that follow-up is real outstanding work, not a footnote — track it until
    every named site is actually closed, and once it is closed, add the guard the original fix
    could not: a source-level check that a sixth site built the same broken way fails the build,
    not just a memory of five sites fixed by hand.

---

137. **NEW — writing to a menu's carried-cursor stack from outside vanilla's own click protocol
    corrupts the client's own quick-craft state, silently capping a read-only slot's own displayed
    count to the *item's own real max stack size* forever.** The terminal's first withdrawal
    redesign (rule/design §21) made a plain click hand the withdrawn stack to
    `AbstractContainerMenu#setCarried` instead of the inventory, reasoning that a real slot picks
    items up onto the cursor rather than teleporting them. Reported directly, with the exact
    fingerprint that cracked it: two different rows showed two different wrong numbers — a
    `storage_frame` row (real total in the hundreds) stuck at 64, a `minecraft:snowball` row stuck
    at 16 — and a new debug command (`/astronima terminal <pos>`, itself written mid-investigation
    per the standing debug-command rule) proved the *real* server-side slot held the correct,
    growing number both times. 64 and 16 are not a shared engine limit; they are `storage_frame`'s
    and `snowball`'s own real vanilla max stack sizes, which is the signature of exactly one
    vanilla formula: `Slot#getMaxStackSize(ItemStack)` → `Math.min(container.getMaxStackSize(),
    itemStack.getMaxStackSize())`.

    **Where that formula actually runs.** `AbstractContainerScreen#mouseClicked` independently
    notices "the carried stack is no longer empty" the instant `setCarried` runs on the server and
    that update reaches the client — regardless of *how* it got there — and on the very next click
    anywhere, sets `isQuickCrafting = true` and starts tracking `quickCraftSlots`, on the
    assumption that a real `ServerboundContainerClickPacket` put the item there and a normal
    drag-release sequence will finish the gesture. `ItemSlot`'s own renderer (LDLib2) reads that
    vanilla state directly: while `isQuickCrafting` and a slot is in `quickCraftSlots`, it draws a
    *preview* of "how much would land here if you released now" —
    `carried.copyWithCount(min(carried.getMaxStackSize(), slot.getMaxStackSize(carried)))` — in
    place of the slot's own real item. Because this payload's cursor-write never goes through the
    real click protocol, nothing ever sends the release that vanilla expects, so `isQuickCrafting`
    never clears — the preview (capped to the item's own real stack size) simply replaces the real
    number from that point on, permanently, for as long as the screen stays open.

    **Why this looked like a data bug and took so long to isolate.** The number displayed was
    *stable* and grew correctly up to exactly the item's max stack size before freezing — an
    almost-plausible impersonation of "the aggregation model has a real 64-item cap" (it does not;
    `DataLedger`/`TerminalView` were checked and re-checked with no cap found) and, once discounted,
    of "vanilla just cannot render more than 64" (also false — `GuiGraphicsExtractor#itemCount`
    draws `String.valueOf(stack.getCount())` with no cap; verified by reading it directly rather
    than trusting the plausible-sounding claim). Only the *two different, item-specific* cap values
    (64 vs. 16) ruled out a shared engine or model limit and pointed at a per-item vanilla formula
    instead.

    **The fix.** `TerminalWithdrawPayload` no longer touches the cursor at all, for any click —
    every withdrawal goes straight to the inventory (or drops if it has no room), the same safe
    path this system always used before the cursor experiment. A closely related bug surfaced
    while re-deriving the click amounts after reverting: shift-click was, for a moment, requesting
    a full stack only when combined with the right mouse button, so shift+left-click silently fell
    back to requesting 1 — fixed by checking `event.isShiftDown()` independently of which button,
    matching vanilla's own shift-click convention where the button never changes the amount. A
    second, unrelated bug found and fixed in the same pass:
    `StorageTerminalBlockEntity#withdraw` forwarded whatever amount was asked for straight into
    `TerminalView#withdrawalPlan`, which is deliberately all-or-nothing (refuses outright rather
    than a silent short-count) — correct for that pure function's own contract, but wrong for a
    "give me up to a stack" request: asking for a full 64-stack against a row with only 30 logged
    withdrew *nothing*, not the real 30. Fixed by clamping the requested amount to the real
    available total before it ever reaches the planner, so the planner's own strict contract never
    has to change. New gametest
    `scenario_storage_terminal_withdraw_gives_whats_there_even_under_a_stack` guards it directly.

    **The rule:** never write to a menu's carried-cursor state from outside the real click
    protocol (`AbstractContainerMenu#clicked`/a `ServerboundContainerClickPacket`), even though
    `setCarried` is real, public API — the client's own mouse-handling assumes *only* a real click
    sequence ever changes whether the cursor is empty, and violating that assumption corrupts
    unrelated rendering (a read-only slot's own quick-craft preview) in a way that looks exactly
    like a data bug and is very expensive to tell apart from one without a live client and a
    server-side ground-truth debug command to compare against.

    **Honest update, found immediately after shipping this fix:** reverting the cursor write did
    *not* resolve the reported symptom — the very next test, with the cursor never touched at all
    this session, still showed the identical freeze (a `storage_frame` row still stuck at 64, a
    `snowball` row still stuck at 16). The quick-craft theory above is real, well-evidenced from
    the decompiled source, and worth keeping fixed regardless (rule 138's own `canDragTo` closes a
    related, separate risk) — but it was not, in the end, *the* explanation for this specific
    freeze. See rule 138 for what actually shipped once further root-causing did not converge.

---

138. **NEW — an extensive investigation into a stuck display count never found the exact
    mechanism; shipped a real, working fix anyway by not depending on the answer.** Continuing
    from rule 137: with the cursor write already fully removed, the identical per-item freeze
    persisted (confirmed via the same `/astronima terminal <pos>` debug command showing correct,
    growing server-side data throughout). Checked and re-checked, all clean, no cap found: the
    aggregation model (`DataLedger`/`TerminalView`), `StorageTerminalBlockEntity#refreshView`'s own
    write into the real slot, `ItemStack`'s local count storage and every stream codec touching it
    (`OPTIONAL_STREAM_CODEC`, `ClientboundContainerSetSlotPacket`, `ClientboundContainerSetContentPacket`
    — all plain `writeVarInt`/`readVarInt`, no bound), `AbstractContainerMenu`'s own
    `broadcastChanges`/`setItem`/`initializeContents` (server diff and client apply, both a direct
    `Slot#set`, no clamp), and even LDLib2's own `AbstractContainerMenuMixin`/
    `AbstractContainerScreenMixin` (real mixins into vanilla's menu/screen classes, read in full —
    neither touches item counts). Every one of these was verified by reading the real decompiled
    or LDLib2 source directly (rule 2), not assumed from a plausible-sounding claim.

    **The decision.** Rather than keep guessing at an increasingly narrow remaining surface with a
    frustrated player waiting, stop relying on vanilla's or LDLib2's own item-count rendering for
    this one screen entirely. `client/screen/StorageTerminalCountOverlay` is a new `UIElement`
    added to the tree *after* every display `ItemSlot` (this mod's own document-order-is-z-order
    convention), whose own renderer paints a small opaque patch over the exact corner
    `GuiGraphicsExtractor#itemCount` draws vanilla's own badge into (right-aligned at local
    `x+17`, baseline `y+9`, read directly off that method's own decompiled source) and draws this
    system's own real number there instead, through `MachineFrame.overlay` (rule 27 — a
    width-fitting helper, not a raw text draw; `GuiTextTest` enforces this project-wide). The real
    number comes straight from `holder.container().getItem(...)`, the same real, synced `Container`
    the `ItemSlot` itself reads — if that value is ever wrong, so is everything else in the screen,
    but nothing in this investigation ever showed it to be.

    **Also closed, defensively, from rule 137's own investigation**: `AbstractContainerMenu
    #canDragTo(Slot)` returns `true` unconditionally by default — it never checks `Slot#mayPlace`
    the way rule 130 already knows other vanilla insertion paths skip it. A player holding *any*
    item and drag-clicking across the grid could still make vanilla treat a display row as a real
    quick-craft target and paint its own misleading preview, even though the actual drop would
    still be refused (`mayPlace=false`). `StorageTerminalMenu#canDragTo` now delegates to
    `slot.mayPlace(ItemStack.EMPTY)`, correct for every slot in this specific menu's own simple
    shape (the input slot and player inventory both accept anything; every display row already
    refuses everything).

    **The rule:** when a bug resists root-causing after checking every layer a real decompiled
    source can show, and the cost of continuing to guess is real (a shipped feature staying broken,
    a frustrated player), a *correct, verifiable, independent* fix is legitimate even without the
    satisfaction of the exact mechanism — draw the number this system already knows is right,
    rather than keep trusting a rendering pipeline that has been shown, empirically, not to be
    trustworthy for this one value. Keep the investigation's own real findings (the quick-craft
    theory, the `canDragTo` gap) as real, separate fixes; do not let an unresolved root cause erase
    the genuine bugs found while looking for it.

---

139. **NEW — closes rules 137/138's own investigation for real: `SimpleContainer#setItem` is a
    real vanilla inventory, and real inventories truncate a stack to that item's own max stack
    size the instant anything is stored in them.** Found only after shipping rule 138's own
    overlay: it showed the *identical* capped number the overlay was specifically built to
    replace, because it read the value off the exact same container the real `Slot` already had —
    proving, finally, that the client's own container **genuinely held** the truncated number
    rather than merely rendering it wrong. `StorageTerminalUiHolder`'s client-side constructor
    used a bare `new SimpleContainer(...)` as a disconnected placeholder purely so vanilla's own
    slot-sync had somewhere real to write into. `SimpleContainer#setItem` (real vanilla source):
    `this.items.set(slot, itemStack); itemStack.limitSize(this.getMaxStackSize(itemStack));` —
    mutating the incoming stack's own count down to `Container#getMaxStackSize(ItemStack)`'s
    default, `Math.min(container's own limit (64 by default), item's own real max)`. `Slot#set`
    routes *every* incoming sync update through exactly this method
    (`this.container.setItem(this.slot, itemStack)`), so every single display-row update silently
    truncated the moment it landed — `storage_frame` (own max 64) at 64, `snowball` (own max 16)
    at 16, the exact fingerprint rules 137/138 both chased without finding this.

    **Why rules 137 and 138 didn't find it first.** Both investigations checked whether the
    *value being sent* was correct (server write, network codecs, diffing) and whether the
    *rendering of a correct value* could be wrong (quick-craft preview, then bypassing rendering
    entirely with a hand-drawn overlay) — rule 138's own overlay read `container.getItem(index)`
    directly, which should have been the end of the mystery, except it read the *same already-
    truncated container* the real `Slot` reads, so it faithfully displayed the wrong number
    right alongside it. The one thing neither pass checked was whether *storing* a correct value
    into the disconnected client container could itself be lossy — `SimpleContainer` looks like an
    inert bag of `ItemStack`s and reads as one everywhere else this pattern is used in this
    project (every other `*UiHolder`'s own disconnected client copy), which is exactly why nobody
    suspected `setItem` had an opinion about how large a stack it is willing to hold.

    **The fix.** `StorageTerminalUiHolder`'s client container is now an anonymous `SimpleContainer`
    subclass overriding both `getMaxStackSize()` and `getMaxStackSize(ItemStack)` to return
    `Integer.MAX_VALUE` unconditionally — removing only the one behaviour a container built to
    hold *aggregated* totals (not real physical stacks) was never supposed to have, changing
    nothing else `SimpleContainer` already does correctly (the input slot and player inventory
    never held natural amounts anywhere near this limit anyway, so nothing about them changes).

    **The rule:** a "disconnected placeholder container, just for slot-sync to write into" is not
    a neutral, opinion-free bag — if it is a real vanilla `Container` implementation (not a custom
    one built for this purpose), it may enforce real vanilla assumptions (stack-size limits chief
    among them) that are wrong for a display whose whole point is showing totals larger than any
    one real stack. Check what the *storage* itself does before trusting that a synced value which
    left the server correct will still be the value read back off the client — rendering and
    network correctness do not imply storage correctness.

---

140. **NEW — §25's own interaction rework: real vanilla single-click pickup/placement is a SAFE
    path, unlike shift-click, and reading `Container#getItem` as "the previous value" inside a
    custom `setItem` can silently see the wrong object.** Once rule 139 fixed the terminal's
    display counts, the player's own next, most detailed request (verbatim, translated) was that
    the whole screen "must work like a normal chest with sorting" — left-click picks items up onto
    the cursor instead of shoving a stack straight into the inventory, drag-and-drop deposits work,
    hovering a mismatched item while carrying something does nothing, and middle-click (creative
    pick-block) must stop also triggering a withdrawal. The previous design (rule 133) had display
    rows as plain, unclickable slots with `mayPlace=false`/`mayPickup=false`, routing every
    interaction through a hand-written `MOUSE_DOWN` listener and a custom network payload
    (`TerminalWithdrawPayload`) — exactly the kind of bespoke click handling that can never
    reproduce vanilla's own drag/hover/highlight behavior for free, and the reason creative
    middle-click was firing a withdrawal *in addition to* vanilla's own pick-block.

    **What real vanilla single-click actually does (read directly from `AbstractContainerMenu
    #doClick`'s decompiled source, not assumed).** A normal `PICKUP` click reaches `Slot#tryRemove`
    → `Slot#remove(amount)` → `Container#removeItem(slot, amount)` for taking, and `Slot
    #safeInsert(stack)` → `Slot#setByPlayer` → `Container#setItem(slot, stack)` for depositing —
    both go through the container's own real `removeItem`/`setItem`, the same safe surface every
    other block entity in this project already implements correctly. This is a completely
    different code path from `quickMoveStack`/`moveItemStackTo` (shift-click), which mutates
    whatever `Slot#getItem()` returns *directly* via `ItemStack.split()`/`.shrink()`, bypassing
    `removeItem`/`setItem` entirely — rule 133's own duplication risk, which only ever applied to
    that one path. Once display rows are plain `Slot`s (`mayPlace`/`mayPickup` both default
    `true`), single-click pickup and placement are automatically safe and automatically get every
    piece of vanilla's own free behavior: drag onto the cursor, hover highlighting, tooltips, and
    (independently, entirely inside vanilla's own `doClick`) creative middle-click's `ContainerInput
    .CLONE` branch, which reads `Slot#getItem()` and calls `setCarried` without ever touching this
    mod's code at all — the double-withdrawal bug disappears simply by deleting the custom listener
    that used to also fire on the same click. Shift-click is now the *one* path still needing a
    manual override: `StorageTerminalMenu#quickMoveStack` intercepts display-row indices and routes
    them through `StorageTerminalBlockEntity#withdraw` (the same safe operation single-click already
    uses), instead of the generic implementation's direct-mutation shortcut.

    **The aliasing bug this surfaced, found only by a failing gametest.**
    `StorageTerminalBlockEntity#setItem`'s new implementation computed how much was actually being
    deposited as `stack.getCount() - previous.getCount()`, where `previous` was read as
    `items.get(slot)` — assumed to be "the value before this call." It is not: `Slot#safeInsert`'s
    own real source is `ItemStack slotStack = this.getItem(); ...; slotStack.grow(transferableItemCount);
    this.setByPlayer(slotStack);` — it fetches the slot's live item, **mutates that same object in
    place**, and only *then* calls `setItem` with it. Because `getItem(int slot)` was returning the
    live reference straight out of the backing list, `previous` and `stack` were the same
    already-mutated object by the time `setItem` ran, so the delta was always `0` — every deposit
    onto an existing display row silently vanished. A gametest withdrawing 10 of 30 real
    `hull_plate` via `Slot#remove` and depositing it straight back via `Slot#safeInsert` caught
    this immediately (ledger total stayed at 20 instead of returning to 30); no manual playtesting
    would have reliably distinguished "silently dropped a deposit" from "just didn't click hard
    enough."

    **The fix.** `StorageTerminalBlockEntity#getItem(int slot)` now returns `items.get(slot).copy()`
    specifically for display-row indices, breaking the aliasing — `previous` is a real snapshot
    again, independent of whatever vanilla does to the object it got back from a *different* call.

    **The rule:** inside any `Container#setItem` override that tries to diff against "the value
    already in that slot," never read that value with the container's own plain `getItem` if
    anything upstream (vanilla's own `Slot#safeInsert` chief among them) might have already
    fetched and mutated that same live object before handing it back to `setItem`. Either diff
    against a defensive copy taken *before* the mutating call could have happened, or — as done
    here — make `getItem` itself return a copy for the indices this risk applies to. A gametest
    that performs the exact real sequence a player's click produces (take via `Slot#remove`, put
    back via `Slot#safeInsert`, on the *same* slot) is the only reliable way to catch this class of
    bug; a test that calls the block entity's own methods directly, bypassing `Slot`, would never
    have exercised the aliasing at all.

---

141. **NEW — closing §21-24's own overlay mistake for real: vanilla's own item-count drawing
    already accepts a replacement string, so abbreviating a large count never needed a second
    `UIElement` on top of the slot at all.** The last still-open piece of the terminal's own
    interaction rework was the player's original "4+ digit counts should shorten to '1k'" ask —
    left alone since rule 138's `StorageTerminalCountOverlay` (a hand-drawn patch sitting on top
    of the real `ItemSlot` in document order) had already shown exactly how that goes wrong: it
    intercepted the mouse and broke hover highlighting, and was deleted once rule 139 made it
    unnecessary. The instinct after that scar was to assume any custom count text needs its own
    rendering layer. Reading `GuiGraphicsExtractor` (rule 2) all the way through this time showed
    that assumption was wrong: `itemDecorations(Font, ItemStack, int, int, String countText)` is
    a real, existing overload — its private `itemCount` helper already does `String amount =
    countText == null ? String.valueOf(itemStack.getCount()) : countText;` before drawing. Vanilla
    itself, and LDLib2's own `DrawerHelperClient#drawItemStack` on top of it, always call the
    4-arg overload with an implicit `null`; nothing stops a caller further up from supplying a
    real replacement string through the *same* call, at the *same* position, with the *same* drop
    shadow — no second element, no z-order fight, no risk to hover.

    **The fix.** `StorageTerminalUi` now builds its display rows from a small
    `CompactCountItemSlot` (a private `ItemSlot` subclass, LDLib2's own class being public and
    non-final specifically for this) overriding the one `protected` method LDLib2 itself uses to
    draw a slot's contents (`drawItemStack`) to replicate `DrawerHelperClient`'s own two-line body
    exactly, except it now computes `itemStack.getCount() >= 1000 ? CompactCount.format(count) :
    null` for the `countText` argument instead of always passing `null`. `CompactCount.format`
    itself is a small, plain, fully unit-tested static method (`k`/`M`/`B` suffixes, one decimal
    only below `10` of a given magnitude, e.g. `1000→"1k"`, `1500→"1.5k"`, `12_000→"12k"`,
    `1_000_000→"1M"`) — no Minecraft types involved, so it is tested directly rather than only
    through a gametest that can't render anything.

    **The rule:** before adding a second rendering layer to patch a value some other element
    already draws, check whether the real drawing call already exposes a way to override just
    that value — a NeoForge "extractor" class (rule 2's own `GuiGraphicsExtractor`, `Font`, etc.)
    is written to be reused piecemeal, and often already threads an optional override parameter
    through exactly the step that needs replacing. An overlay-on-top is the right tool only when
    no such hook exists; reaching for it first, as rule 138 did under time pressure, cost a hover
    regression that a five-minute read of the real method signature would have avoided.

---


## 0.5 Cross-cutting UI/UX standards (introduced progressively)

The complexity ceiling of this plan is high; the player is equipped like an engineer,
not left to a wiki. Three standards, phased in when their tier needs them:

### 0.5.0 Visual-first rule (applies from now on)
**No mechanic communicates through chat text.** Chat scrolls away, cannot be glanced
at, and buries the one value that matters. Every readout is a drawn instrument: bars,
gauges, strips, icons — colour carries the judgement, numbers are secondary. Chat is
reserved for one-off events (a repair completed, a warning smell) and debug commands.
The analyzer panel (`client/AnalyzerHud` + `client/hud/HudScale`) is the reference
implementation; `HudScale` stays Minecraft-free so display thresholds can be
unit-tested against the physiological ones they claim to represent.

### 0.5.1 The P&ID interface standard (from v0.3)
Complex machines don't get grid GUIs — they get **schematic interfaces**: a 2D
process diagram with live pressure/temperature readouts, animated flow, and fault
highlighting (a corroding section flashes red). Implementation: one reusable widget
kit (`GasGaugeWidget`, `FlowPipeWidget`, `ThermoWidget`) built once in v0.3 and
reused by every machine after. Simple machines (scrubber) may keep interaction-only
UX — schematics are for processes with internal state.

### 0.5.1.5 The lore is the teaching layer, not decoration

[LORE.md](LORE.md) is a curriculum, and reading it that way is what makes it worth having:
every in-game log teaches a mechanic that can kill, *before* it kills — which is rule 7
expressed as fiction rather than as an instrument. Log #14 names 60 dB because
`Acoustics.REST_BLOCKED_ABOVE_DB` is 60.0; log #02 teaches methane and sparks because
`sim/burn` models exactly that.

**Therefore a log may not promise a mechanic the code does not have.** A note that teaches
a rule the simulation does not enforce is worse than no note: the player builds behaviour
around it and eventually learns the game lied. LORE.md §0 holds the log↔mechanic↔status
table, and every new note must appear in it.

Auditing that table against the code in 2026-07 found two logs promising vapour, and both
became work rather than edits to the fiction: exertion costing air (v0.31, now done) and
barotrauma on a sudden pressure differential (below).

### 0.5.2 The M.D.A. Tablet (from v0.4, grows every phase)
Handheld Mission Data Assistant — the in-game hub that keeps players out of wikis:
- **Archive:** scanning ores/anomalies/wreck data unlocks short real-science
  articles (the same text becomes the machine's JEI page — single source, extending
  the CraftingTree documentation pipeline). Reading an article unlocks its blueprint
  where progression gates exist.
- **Stoichiometry solver:** select two known substances → balanced equation, energy
  in/out, byproducts (generated from the reaction registry, so it can never lie).
- **Telemetry (v0.8+, with SCADA):** pinnable readouts from sensors on your network.

### 0.5.3 The VR Simulation Pod (v0.55)
Found in a wreck module: enter to build in a void dimension with free parts and
accelerated time; explosions reset instead of killing. Exports the build as a
**holographic blueprint** projected in the real world (ghost blocks showing what to
place where). This is how players learn H2-handling without losing bases — and it
doubles as our own integration-test playground.

---

# TIER 1 — SURVIVAL & STABILIZATION

## v0.2.0 — Survival Bootstrap ✅ done
Tholin fuel, iron rods, no-wood stations, softlock invariant + reachability test.

## v0.2 — Dangerous Depths (gas hazards) ✅ done
Shipped: `sim/tox` (CO dose + acute severities), `sim/burn` (LEL–UEL, stoichiometric
burn, O2 floor), pressurized pocket cores in worldgen consumed at first room scan,
ignition from candle strikes / torches / flint, pulse-ox HUD, seismic probe, alarm
block, 2 new damage types, 4 gametests.

### Original scope (for reference)
As previously planned (pocket contents under pressure, CO blood-dose model, H2S/SO2/
NH3 toxicity, LEL–UEL flammability and O2-aware explosions, seismic probe, alarm
block) **plus adopted refinements:**
- **Pulse-oximeter HUD element**: persistent small lung icon; fills grey with CO
  dose, flashes on hypoxia — the rule-7 instrument for invisible killers.
- Pockets are *pressurized* (60–180 kPa): breaching pushes gas at the miner.

---

# TIER 1.5 — THE CASTAWAY REWRITE (v0.29 – v0.34)

**Why this tier exists.** Playtesting found the early game hollow: you wake with an
iron pickaxe you have no business owning, smelt ore in a vanilla furnace like any
other Minecraft mod, and nothing about being a shipwrecked engineer on a dead rock
comes through. This tier rebuilds the first several hours around *salvage,
improvisation, and real metallurgy*. It supersedes the "iron rods and tholin" stopgap
from v0.2.0, which stays only until each piece below replaces it.

**The fantasy:** you did not pack for this. You crawl out of a wreck with a cracked
suit and no tools, and every capability you regain is one you rebuilt yourself.

## v0.29 — Fire, Light & Combustion (oxygen-aware) ✅ done
Shipped: carried flames ignite mixtures; flames gutter in vacuum (on placement and
sampled as rooms depressurize); furnaces stall without oxygen and consume it while
running (mixin); chemical light sticks as the vacuum-safe light source.

### Original scope (for reference)
*Field report: "I walked into a room with oxygen and methane holding a torch and
nothing happened", and furnaces burn happily in hard vacuum.*

- **Nothing burns without oxygen.** One rule applied everywhere: open flames, torches,
  furnaces, and any combustion machine require ppO2 above the flame floor (~12 kPa,
  already in `sim/burn/Flammability`).
- **Carried open flame ignites a flammable mixture** — not only placing one. Walking a
  torch into a methane-air room is the classic mine disaster and must behave like it.
- **Torches gutter out in vacuum**, dropping as items with a smoke puff. This is a
  hard gate on lighting, so it ships *with* its answer:
- **Chemical light stick** (chemiluminescence needs no oxygen — real, and how glow
  sticks work): cheap, craftable from tholins + salts, dim but reliable. The
  vacuum-safe early light source. Electric lamps arrive with power (v0.5).
- **Furnaces consume room oxygen while smelting** and stall when starved — the first
  time the player feels combustion competing with their lungs, long before the
  combustion generator makes it a design problem.

## v0.30 — The Suit (the real early game) ✅ done
Shipped: EvaSuitItem with per-subsystem repair state in a data component, repair
parts fitted by hand (hold suit, use part), tooltip fault checklist, spawn wearing a
wrecked suit, and the gating that makes it matter — no tank without seal *and* mount,
double drain on a broken regulator. A seventh subsystem, `SEALED_GLOVES`, shipped since
this was last written — torn gloves put a bare hand on whatever it touches (see
`design/transmission.md`), repaired the same way as the other six. The thermal layer's
own effect is wired for real now too: v0.4's heat model shipped, and a broken layer both
loses the hot-stress check and drops `Hypothermia.step`'s own protection flag, not a
placeholder waiting on a prerequisite. **Both items this entry once listed as remaining
turned out to already be built, just not reflected here** (found while re-auditing this
section): the suit occupies a real Curios slot (`ModCuriosProvider#tag("suit")`, worn/read
through `SuitLoadout`'s own `CuriosApi.getCuriosInventory` calls, not a plain inventory
slot), and `SuitHud.render()` already gates the whole panel on `SuitTelemetry.isWorn`
*and* `SuitTelemetry.displayWorks` — a broken status display genuinely blanks the HUD,
not just the tooltip's own words.

### Original scope (for reference)
*You are not "the player with 20 hearts". You are a person in a damaged pressure
suit, and the suit is the first machine you must understand.*

- **You wake in a broken EVA suit**, already worn, non-removable at first. Its
  subsystems are individually damaged and individually repairable:
  | Subsystem | Broken effect | Repair |
  |---|---|---|
  | Helmet seal (cracked) | leaks: constant slow O2 loss | sealant patch + latch |
  | Air tank mount | tank cannot be fitted at all | machined latch set |
  | Regulator | tank drains at double rate | scavenged valve + calibration |
  | CO2 scrubber cartridge bay | exhaled CO2 accumulates *inside the helmet* | LiOH cartridge |
  | Thermal layer | no protection from cold/heat (v0.4) | insulation weave |
  | Status display | no suit HUD at all — flying blind | salvaged circuit |
- **Latches, patches, and shims** are the repair vocabulary: simple machined parts
  from salvaged metal, made at a workbench, not conjured. Repair is a sequence of
  small wins, each restoring a visible capability — this *is* the early-game loop.
- The suit later becomes the platform for radiation lining, jetpack, and the visor
  (v0.8/v0.81), so its slots are designed once, here.
- **Curios** is confirmed available for our exact MC version — adopt it here for suit
  component slots (see library watchlist).

## v0.31 — Breathing, Rebalanced & Visible ✅ done
*See design/breathing.md. The drain curve is fitted through two anchors, not one;
the reserve is the single authority on hypoxic harm.*

### Original scope (for reference)
*Field report: "add O2 indicator to the interface — and make the vanilla bubbles
always visible; what if I'm using a gas tank?"*

- **Vanilla air bubbles, permanently visible**, repurposed as *lung oxygen reserve*:
  the few minutes of consciousness your body actually has, driven by real ppO2 rather
  than "am I underwater". They deplete fast in bad air and refill in good air.
- **A second row above them = suit/tank supply** — the reserve you are drawing on,
  distinct from what your body holds. This is exactly the "two indicators" ask.
- **Consumption rebalance, all science-anchored**: resting vs working metabolic rate
  (a real 3–5× swing), so sprinting and mining actually cost air. The existing 60×
  time compression stays configurable. ✅ *(finished 2026-07 — it was only half done for a
  long time and the section was marked ✅ anyway: the **helmet** scaled with exertion, but a
  player breathing **room air** got one fixed rate whether asleep or sprinting uphill with
  ore. Found by auditing [LORE.md](LORE.md) against the code — the very first log in the
  game tells the player to ration effort, and effort was free. One authority for the factor
  now, and `scenario_working_costs_more_air` drives the real player→exertion→consumption
  path rather than handing `Breathing` a number, because the first version of that test
  passed with the call site reverted.)*
- Suffocation becomes graded and legible: reserve → hypoxia → greyout → unconsciousness
  → death, each with a visible cue, so death is never a surprise.

## v0.32 — Real Ores & Real Minerals
*No more "iron ore". Asteroids carry specific minerals, and each one demands a
different process — that is where the engineering lives.*

Worldgen minerals (all genuinely present in chondrite/achondrite bodies):

| Mineral | Formula | Yields | Notes |
|---|---|---|---|
| Native Fe-Ni (taenite/kamacite) | Fe,Ni alloy | iron, nickel | metallic grains — the *only* early metal, no smelting needed |
| Troilite | FeS | iron, **sulfur** | roasting releases SO2 — a hazard you must vent |
| Magnetite | Fe3O4 | iron | magnetically separable; needs reduction |
| Ilmenite | FeTiO3 | iron, **titanium** | the Moon-ISRU mineral; hydrogen reduction |
| Olivine/pyroxene | (Mg,Fe)2SiO4 | silicon, magnesium | silicate gangue → glass, later wafers |
| Chlorapatite | Ca5(PO4)3Cl | **phosphorus**, chlorine | fertilizer + halogen chain |
| Serpentine (hydrated) | Mg3Si2O5(OH)4 | **water** | bound water — heat it to get water without ice |
| Carbonaceous matrix | tholins/kerogen | **carbon**, organics | fuel and polymer feedstock |
| Uraninite (rare, deep) | UO2 | uranium | endgame fission |

Design rules: every mineral appears in a plausible *host context* (native metal in
M-type intrusions, serpentine near ancient ice, uraninite in deep fissures), and the
seismic probe / core sampler is how you find them deliberately.

**Found ✅ done: breunnerite** — `Mineral.CARBONATE`, (Mg,Fe)CO3, modeled at a real 4% mass
fraction of the standard chondrite (`OreBody`). Its decomposition path is real and reachable now:
the solar retort's own third, hotter `RetortProcess` arm bakes `baked_silicate` a second time into
`magnesium_oxide`, releasing CO2 exactly as its old doc comment named — see
[design/carbonate-calcination.md](design/carbonate-calcination.md) and `/astronima calcination`.
That flux is what closed v0.33's own fluxing-and-slagging gap, below.

## v0.33 — Ore Processing: Three Real Tiers ✅ done — all three tiers built, including real fluxing and slagging; carbonyl refining and zone refining are deliberately deferred to v0.55/v0.7 below
*"Not Minecraft-like, not just throw it in a furnace."* Processing is a chain of
physical and chemical unit operations, each of which is a real thing.

**Tier 1 — Mechanical (hand tools, no power).** ✅ **complete.** Physical separation only;
works from day one, poor yields, hard labour. Two separation axes, two different verbs — a
magnet that sorts on magnetism and a gas table that sorts on density — and one size-reduction
step feeding both, whose single dial now has a different meaning for each. Tier 2 is where
heat and reagents arrive.
- **Hand jaw crusher** → ore to gravel, with a jaw gap that is the tier's central decision.
  ✅ done. **The stamp mill is deliberately not built**, and that is a rule-8 call rather
  than a deferral: "gravel to powder" is the same verb as "ore to gravel" — comminution —
  and the crusher's dial already spans the whole range from ragged to dust. A second
  grinder would be one mechanic reskinned with different constants, which is the thing
  rule 8 exists to refuse. If a later tier needs a *different* size-reduction verb
  (attrition milling, which works by grain-on-grain abrasion and produces a different size
  distribution, not merely a smaller one), that is when a second machine earns its place.
- **Magnetic wand** (lodestone/salvaged magnet): pulls native Fe-Ni and magnetite from
  crushed rock. *This is how you get your first metal — no heat, no power, just
  physics.*
- **Winnowing / density table** ✅ **done** — separates heavy metal grains from light
  silicate by gas stream rather than by falling, which is the asteroid-specific twist this
  line promised. It is tier 1's *second* separation axis and it recovers what the magnet
  cannot: pentlandite is not magnetic but it is dense. Two things make it more than a
  reskinned separator (rule 8) — it has **no dial of its own**, because how well it
  classifies is decided by how finely the crusher ground the feed (size confounds density,
  which is the real "equal-settling" trap), and it **needs air**, so it stops at the airlock
  door. `Mineral.densityGPerCm3` had been sitting unread since the minerals were written;
  this is what consumes it. **It does not hand over nickel metal** — concentrating a sulfide
  is not reducing it, so what leaves as metal is the native iron-nickel and nothing else, and
  the concentrate is banked for the chemical tier. The first version got that wrong and paid
  out 31 grains where the magnet pays 2; see [design/winnowing.md](design/winnowing.md) §5.1.
- Output: impure metal powder, usable for crude cast parts.

**Tier 2 — Thermal & chemical (heat + basic reagents).**
- **Roaster** ✅ **done** — `TroiliteRoasterBlockEntity`: troilite + O2 → iron oxide + SO2,
  vented real and dangerous into the room.
- **Reduction retort** ✅ **done** — the fluidized bed's own ilmenite reduction
  (`FeTiO3 + H2 → Fe + TiO2 + H2O`) is a real instance of exactly this reaction, feeding the
  water loop as planned; magnetite's own reduction runs through molten-oxide electrolysis
  instead (`ElectrolysisSpecies.IRON`), a different real route to the same metal.
- **Electric induction furnace** ✅ **done** — see
  [design/induction-furnace.md](design/induction-furnace.md). Melts iron powder without
  touching the room's own air, the exact debt `AbstractFurnaceBlockEntityMixin`'s own doc
  comment named and deferred when it first made a vanilla furnace draw real oxygen and exhale
  CO2 while lit.
- **Fluxing and slagging — built.** Adding the right flux changes yield and leaves slag; no flux
  still smelts, real bloomery-style, just cruder. The flux is real and reachable —
  `magnesium_oxide`, off the solar retort's own third `RetortProcess` arm (baked silicate, baked a
  second time, hotter), see [design/carbonate-calcination.md](design/carbonate-calcination.md).
  The machine that reacts it against gangue is the new `IronSmelterBlock` (hematite ore +
  magnesium oxide flux -> iron + real magnesium-silicate slag, `sim/metal/Fluxing.java`), the
  mod's first block entity with two consumed item feed slots at once and the first JEI page with a
  second real item input (`ProcessingRecipe.extraInputs`, additive rather than a signature change
  on the shared `input` field) — see [design/iron-smelter.md](design/iron-smelter.md).

**Tier 3 — Electrochemical & high-purity (power-hungry, endgame-adjacent).**
- **Molten salt electrolysis (FFC-Cambridge)** ✅ **done** — titanium directly from titania,
  see [design/titanium-reduction.md](design/titanium-reduction.md) and v0.55's own entry.
- **Carbonyl refining (Mond process)**: ultrapure nickel/iron using CO — already
  planned for v0.55; the toxic gas you feared becomes your best tool.
- **Zone refining**: semiconductor-grade silicon for wafers (v0.7 cleanroom).

Each tier is gated by *infrastructure*, not by an arbitrary tech tree: tier 2 needs
heat and gas handling, tier 3 needs serious power and chemistry.

## v0.34 — Tools by Necessity ✅ done
*See design/tool-wear.md. Wear-not-shatter on Archard-derived rates, resharpening
against tailings, the pry bar replacing the spawn iron pickaxe, ForgedToolRecipe
carrying forge quality into the tool (it was being discarded outright), the green-compact
improvised rung, and meteoric shovel/axe replacing the last vanilla tool recipes.*

**Tier 1.5 is complete.** Every step of its definition of done now exists.

### Original scope (for reference)
*"I don't think that when I crashed into an asteroid accidentally I have an iron
pickaxe with me."* — correct, and the fix reframes the whole opening.

- **You start with no tools.** The wreck yields a **pry bar** (salvage tool: opens
  panels, breaks weak rock slowly) and that is it.
- **Improvised tools** from crushed native metal cast into crude heads: brittle, few
  uses, but they exist within minutes if you work for them.
- **Machined tools** once you have tier-2 metal: proper, durable, repairable at a
  workbench rather than thrown away.
- **Powered tools** at v0.5: a rock drill that trades battery charge for speed and
  makes big excavation viable.
- Tools **wear rather than shatter**: a worn tool gets slower and is repairable, so
  losing your last pickaxe is never instant death (preserving the softlock invariant).
- Vanilla tool recipes are removed in favour of these; the CraftingTree reachability
  test is extended to prove the whole ladder is climbable from bare hands.

**Tier 1.5 definition of done:** a new player's first two hours are: wake injured →
diagnose suit → patch the leak → find native metal with a magnet → crush and cast a
crude tool → light the dark with chem sticks → cut a sealed room → get the scrubber
running. No step is a vanilla Minecraft habit, and every step is a real technique.

---

# TIER 1.75 — MEDICINE & MICROBIOLOGY (v0.35 – v0.39)

**The idea.** The asteroid is not sterile. Ice lenses and the carbonaceous matrix carry
dormant microorganisms, the wreck carries your own biology, and a sealed habitat is a
warm wet box that selects for whatever survives in it. You will get sick, and at first
you will not know why.

**Why this belongs here.** Every hazard so far is a *number the player can read* once
they hold the right instrument. Disease inverts that: the symptoms arrive first and the
explanation has to be *earned*. That gives the mod its first real knowledge economy —
you research your way from "something is wrong with me" to "this is a filamentous
phage out of the ice and my bare hands were the vector".

## 0.5.4 The Biomonitor — an anatomical UI standard
*Field report: the health readout "is just text at the bottom left; it needs a proper
system — a player diagram showing everything."*

A full screen (opened by keybind, or by holding a medical scanner), not a corner
overlay. The corner HUD stays as the at-a-glance warning strip; this is where you go
to actually understand your condition.

- **Body diagram** at the centre. Regions (head, chest, abdomen, arms, legs) tint by
  the worst condition affecting them, so harm has a *location*, not just a name.
- **Body systems** down one side — respiratory, circulatory, nervous, immune,
  integumentary — each a small gauge. A condition maps to the system it attacks, which
  is what lets an unidentified pathogen still show as "immune response, abdomen"
  before you have any idea what it is.
- **Condition list** down the other, with severity, trend (worsening or improving), and
  the known remedy — blank for anything unidentified.
- **History strip**: the last several minutes, so you can see that the nausea started
  *when you entered the ice caverns*.
- Built on our own widget kit (`client/hud` plus a new `client/screen`), because no
  layout library ships for this Minecraft version yet (see library watchlist). The same
  kit then serves the P&ID machine screens and the M.D.A. tablet.

## v0.35 — Diagnosis as Progression (the chip ladder) ◐ tiers 0-2 built; tier 3 waits on v0.38's laboratory
*The instrument is the tech tree. What the monitor can tell you depends on hardware you
have implanted, and hardware is earned.*

**Built:** the tier ladder itself, both diagnosis chips (`basic_biomonitor_chip`,
`pathogen_analyzer_chip`, fitted in the `implant` Curios slot that was already sized and waiting
for them), and the biomonitor's own tier-gated rendering — no chip shows only a raw, undiagnosed
symptom per ailment; a basic chip names every real, measurable hazard outright; an analyzer chip
adds a working designator for an otherwise-unidentified infection. See
[design/biomonitor-chips.md](design/biomonitor-chips.md), prompted directly by a live playtest
report that the instrument was showing everything to everyone regardless of what they had
equipped. **Deliberately deferred:** a med-bay requirement to install/remove a chip (today it is
the ordinary Curios panel like every other slot), and tier 3 itself, which has nothing to
"complete" against until v0.38's microscope exists.

| Tier | Implant | What the biomonitor shows |
|---|---|---|
| 0 | none | **Symptoms only.** "Nausea. Vision dimming. Bleeding." No cause, no name. |
| 1 | **Basic biomonitor chip** | Body systems and regions: "immune response — abdomen", "respiratory distress". Still no identity. |
| 2 | **Pathogen analyzer chip** | Unknown organisms get a working designator ("Isolate B-2"), can be sampled, and their transmission route is logged. |
| 3 | *research complete* | Full identity, named disease, transmission vector, and the countermeasure that works. |

- **Chips are implants**, installed at a **med bay** and removable there. They occupy
  Curios slots, so the loadout is visible and finite — you cannot carry every chip.
- Other chips exist for quality of life and compete for the same slots: **dosimetry**
  (radiation readout), **proprioception** (microgravity handling), **telemetry link**
  (your base sensors, anywhere), **stim regulator** (slower stamina drain).
- Chips are late-tier electronics, so this arrives *after* semiconductors — which means
  the early game is deliberately played half-blind.

## v0.36 — Pathogens: where they come from, and what they do ✅ done
*Three sources, each scientifically defensible and each behaving differently.*

See [design/pathogens.md](design/pathogens.md) (the model: `Strain`, `Infection`, `Immunity`,
`Treatment`, real incubation/progression/immune-response/resistance) and
[design/transmission.md](design/transmission.md) (the sources and routes below, actually wired
into the world — ice mining and neglected-habitat mould, not a debug command). `Ailment
.UNKNOWN_INFECTION` is the one thing a chip cannot immediately name; see v0.35 for what actually
gates that.

| Source | Science | Behaviour |
|---|---|---|
| **Cryophilic isolates** (ice lenses) | Microbes survive geologic time frozen; panspermia is a serious hypothesis | Dormant until thawed. Mining ice releases them. Slow, chronic, hard to kill. |
| **Mutated commensals** (your own body) | Closed environments plus radiation measurably increase virulence — documented on the ISS | Emerge over time in poorly maintained habitats. Adapt to your countermeasures. |
| **Wreck contaminants** (bioreactor, hydroponics) | Sealed biological payloads fail | Aggressive, fast-acting, tied to specific wreck sites. |

**Symptoms are borrowed, deliberately.** A pathogen expresses through effects the player
already knows — nausea, blindness, weakness, blood loss, pressure irregularity — so an
infection first reads as "the environment is doing something to me". That ambiguity is
the hook, and the biomonitor is what eventually resolves it.

**Real disease behaviour, not a debuff timer:**
- **Incubation** — infection is silent for a while, so the cause is not obviously the
  thing you just did.
- **Progression** — untreated illness worsens through stages; each stage adds symptoms.
- **Immune response** — your body fights back; a rested, well-fed player throws off
  mild infections unaided.
- **Resistance** — treating with the wrong countermeasure, or stopping early, breeds a
  resistant strain. Real, and a genuinely interesting trap.

## v0.37 — Transmission and the protective loadout ◐ contact, airborne and surfaces built; ingestion and puncture sources still unbuilt
*This is where the suit stops being an oxygen bottle and becomes protective equipment.*

See [design/transmission.md](design/transmission.md) — the load/decay/barrier model, all four
routes' barriers, sealed gloves, and surface contamination shipped and tested.
[design/decontamination.md](design/decontamination.md) closed the loop this phase's own §6 named
("a player can get dirty and has no way to get clean"), though its block-side verbs were not
re-verified in the 2026-08-20 consolidation pass. **Still open:** no contaminated water stock (so
ingestion has a model and no in-world source) and no vaccines — both v0.38's job.

| Route | Blocked by |
|---|---|
| Contact (contaminated blocks, handling samples) | **Sealed gloves** — a suit subsystem |
| Airborne (spores in room air) | Sealed helmet plus **filter cartridge**; a positive-pressure clean room |
| Ingestion (contaminated water or food) | Water sterilizer, cooked food |
| Puncture (sharp regolith, tool injuries) | Intact suit outer layer |

Contamination is tracked **on the player and on blocks**: handle a sample without gloves
and you are contaminated, then touching your helmet seal infects you. The
**decontamination airlock** (ultraviolet plus a chemical rinse) is the answer, and
becomes the standard entry to any clean area.

## v0.38 — The medical laboratory
*Taking your own illness apart, exactly as asked.*

- **Sample collection**: draw blood, swab a surface, culture a colony from room air.
  Each sample is an item carrying the pathogen identity as data.
- **Incubator** — grows a sample into enough material to work with. Needs warmth,
  nutrients and *time*, and can be spoiled by careless handling.
- **Microscope** — the research step: resolve morphology and turn "Isolate B-2" into a
  named organism. This is what unlocks tier-3 diagnosis.
- **Assay bench** — tests candidate countermeasures against a cultured sample, so you
  can *know* a treatment works before injecting yourself. Wrong guesses cost material,
  not your life.
- **Synthesizer** — produces what the assay proved: a targeted antimicrobial, an
  antiviral, or a vaccine conferring lasting immunity.
- **Vaccines end a disease line** — expensive, permanent, and the only thing that lets
  you work a contaminated site freely.

## v0.39 — Long-term health
- **Nutrition and rest** feed immune strength, tying into the food and noise systems
  already built.
- **Chronic conditions** from repeated insults: scarred lungs from spore exposure,
  reduced marrow function from radiation. Permanent, but manageable.
- **The medical bay** is where you go to recover properly: diagnosis, treatment, chip
  surgery, convalescence.

**Tier definition of done:** a player can be infected without knowing it, survive for a
while on symptom management alone, later implant an analyzer chip and realise the
illness had a *name*, culture it, prove a treatment on the bench, synthesize it, and
finally vaccinate themselves — and every step of that is legible in one anatomical
screen.

---

## v0.25 — Physiology I: Decompression (the Bends) ✅ done
Shipped: `sim/physio/DecompressionModel` (Henry-law single compartment), synced
tissue-N2 attachment, bends damage/debuffs, pre-breathe station, HUD N2 gauge.

### Original scope (for reference)
*Science:* Henry's law — N2 dissolves into tissue at pressure and bubbles out when
pressure drops fast.
- Sim: per-player dissolved-N2 tissue model (one compartment, real half-time ~40 min
  scaled by metabolism factor); DCS damage + joint-pain debuff when supersaturated.
- Gameplay: rapid transit from ≥90 kPa to low pressure hurts; **pre-breathe station**
  (pure-O2 line, purges N2) before EVA; airlocks get a slow-decompress cycle option.
- The analyzer/HUD shows tissue N2 load (rule 7).
- *This lands right after gas hazards because it reuses the same partial-pressure
  machinery and makes airlock discipline matter before plumbing automates it.*

## v0.28 — Habitat Ecology: Humidity, Mold & Noise ✅ done
Shipped: `sim/Humidity` (Magnus saturation, condensation, mold conditions),
dehumidifier (banks condensate as bottled water), mold with spread/die-back and
spore debuffs, `sim/Acoustics` + per-room machinery dB survey — >60 dB refuses
sleep and stops natural healing; humidity and noise on the analyzer. Acoustic
foam (the counter) arrives with polymers in v0.58 as planned.

### Original scope (for reference)
We already simulate water vapor; this phase makes it matter.
- **Condensation & humidity** per room (vapor pressure vs temperature — Magnus
  approximation); frost/fog visuals (existing plan) become mechanics.
- **Black mold**: humidity >70 % and 5–40 °C for sustained time → mold growth on
  organic-adjacent blocks; spores = asthma debuff + machine shorting; killed by
  drying the room or (later) chlorine-derived biocide. Dehumidifier moves up from
  v0.7 to here as the counter.
- **Acoustics (light version)**: machines carry dB ratings; sleeping/resting in
  >60 dB blocks regen and adds screen-edge jitter. Dampened by distance, sealed
  walls, and (v0.58) acoustic foam. Kept deliberately simple: per-room noise sum,
  no wave propagation.

## v0.3 — Plumbing & Prospecting ◐ gas + airlock done
*See design/plumbing.md. The plumbing set is complete: pipe (conducts), port (opens),
valve (restricts), pump (lifts), tank (stores) — five parts, five different verbs, all
craftable, reachable, documented in JEI and covered by gametests.*

*Done since: **per-state models** (every plumbing block shows its state now — field
indicators + BER handwheel/impeller, `BlockStateVisibilityTest` debt list empty); **the
reclaiming airlock** (design/airlock.md — controller sequences the player's own port → pump
→ tank → doors: pumps the chamber into store, vents the residue, releases the outer door,
refills from store to come home; L2/L3/L5/L4 built, ~10 gametests, advancements, suit-off
warning, `/astronima airlock`); **modelled port and tank** (real recessed bore, real
vessel — machine-io M1); **slot roles** (machine-io M3 — feed/product wells, feed refuses
wrong items and says why).*

*Done since: **the wrench survey** (D3's diagnosis half — every fitting had a gauge and the
**line** had none, so a run that goes nowhere looked exactly like one that works. The wrench
click on a pipe or tank was passing straight through, doing nothing; it now names the one
thing worth fixing on that run, ordered so a shut valve outranks everything past it.
`sim/pipe/RunDiagnosis` holds the ordering MC-free; see design/wrench.md §4.)*

*Done since: **the survey names what it is carrying** (design/wrench.md §4 — D3's
"colour-coded contents" half, in words: `RunDiagnosis.dominantGas` pools the gas across every
volume a run joins and the action-bar label says which one, e.g. "carrying gas, 2 volumes
(O2)").*

*Remaining: **flow arrows on held-wrench** (D3's presentation half that is left — passive,
no-click, world-space direction; investigated directly and named as real but non-trivial work,
not started — see design/wrench.md §4's own account of why), and the **geophone survey** — which
wants the M.D.A. tablet to draw its cross-section on and should wait for it rather than inventing
a display early.*

*Investigated, and deliberately not built: **filters and the membrane separator.** Every
gas-consuming ISRU machine built since (Sabatier, Bosch, carbonyl refiner) reads and writes its
reagent directly against the room's own atmosphere, exactly the way the scrubber already does —
none of them ever needed a bottled or piped intermediate to concentrate first, and the pipe
network's own flow solver has no branching-by-species topology to build one on top of. See
design/plumbing.md §4.1 for the full account; left named rather than built, for a future need that
would actually want a portable concentrated gas rather than whatever is already in the room.*

### Original scope (for reference)
As previously planned (gas network graph, pipes/valves/tanks/pumps, filters,
membrane separator, reclaiming airlock, first schematic GUIs) **plus:**
- **Pipe wrench** overlay: look at pipes to see flow arrows + color-coded contents.
- **Geophone survey**: place geophones, detonate a small charge, get a cross-section
  ore/cavity map in the M.D.A. — deliberate prospecting replaces X-ray mining.
- Cargo crate ✅ **done** — and it turned out not to be a convenience at all. This mod
  removed wood and an asteroid has no trees, so a chest and a barrel are both unreachable:
  the player had **no storage block whatsoever**. What makes it this mod's crate rather than
  a reskin is one property a chest cannot have — it is a full cube, so the room scan reads it
  as airtight and a wall of crates is a wall. A chest in a habitat wall is a hole in the hull.
  See [design/cargo-crate.md](design/cargo-crate.md).

## v0.32.5 — Barotrauma (the thing that makes an airlock necessary) ✅ done
*Promised by [LORE.md](LORE.md) log #18 and not yet in the code: opening a bulkhead across
a large pressure differential currently just equalises. Decompression sickness exists
(`DecompressionModel`) but it is dissolved nitrogen and works over minutes; a sudden
differential injures immediately and for a different reason — gas in the lungs cannot
leave fast enough.*

**Why it matters more than it sounds:** it is the only thing that makes the airlock
*necessary* rather than convenient. While a door onto vacuum costs nothing, the whole
port → pump → tank → controller chain is optional decoration and the tier's payoff never
lands. This is the rule-7 hazard the airlock is the instrument for.

- Injury scaling with ΔP across a boundary the player opens, not with absolute pressure.
- The suit is the mitigation: sealed and pressurised, you take the differential on the suit
  rather than on your lungs.
- Instrumented before it can kill, and that part already exists: the analyzer reads room
  pressure and the airlock panel shows both sides, so the warning is in place before the
  hazard is.

**Built.** `sim/physio/Barotrauma` (rate curve + damage), `ModDamageTypes.BAROTRAUMA`,
`Ailment.BAROTRAUMA` on the biomonitor with its own remedy line, and `applyBarotrauma`
in the physiology tick. Four mutations run, including deleting the tick's call — which
nothing caught until `PhysiologyWiringTest` was written for it. Full account, and the one
half that could not be staged in the harness, in [design/barotrauma.md](design/barotrauma.md) §5.
*Owed to `runClient`:* that a player breaking a wall open beside themselves actually
loses hearts and sees the condition named.

## v0.32.6 — Water from Rock (the solar retort) ✅ done
*Serpentine is 52 % of every chondrite block and carries an eighth of its own mass as
bound water. The game had the source (`OreBody`), had the sink (the dehumidifier condenses
vapour into bottles) and nothing in between — so water was a lottery on finding ice rather
than a process.*

**The solar retort** bakes it out with a concentrating mirror: no power and no oxygen,
which is what keeps it inside tier 1 (`design/machines.md` §5), and which is also how
asteroid water extraction is genuinely proposed. Dehydroxylation has a hard floor at
~400 °C, completes by ~700 °C, and past ~800 °C the grains fuse and seal their remaining
water into the glass — so the control is a **window to find**, not a slider to max out,
and it is wrong at both ends.

**The placement is the physics, not a rule:** the mirror needs open sky and the steam needs
a sealed room, so the retort goes in the roof. With no sky it is not a heater; with nowhere
to vent it stalls against its own back-pressure and says so.

Full account, including four modelling bugs found by the tests during the build, in
[design/water-from-rock.md](design/water-from-rock.md) §5.

## v0.33.5 — Commissioning (the player wires it up) ✅ done
*Rule 17, applied to the machine that needed it first. The airlock stopped searching for its
doors, pump and tank and now asks which ones — because every fault it used to report
(`needs two doors`, `no pump`) described our search rather than the player's build, and
refused layouts that were perfectly correct.*

Shipped: `sim/airlock/DeviceBinding` (MC-free roles, bindings and the vocabulary of faults),
`airlock/AirlockCommissioning` (our half — is that block that kind of block, is it still
there, is that door on the chamber, are the two doors two doors, is that pump somebody
else's), the panel's P&ID nodes as **terminals you fill** with per-terminal offsets so two
identical bulkheads are distinguishable, the **wrench in a binding mode** (click a terminal,
the wrench arms for one click), `SCAN` as a proposal, and the migration that keeps every
airlock built before this working. `AirlockResolver` survives as exactly those last two.

**The bug it was written for was not the one we thought.** `needs two doors` was not a
search radius: `boundaryMatching` collects *solid* blocks, and an open door is not solid, so
pulling a door made it stop existing. Commissioning fixes it by construction — and validation
had to be changed to ask the room scan rather than the boundary, or it would have asked the
same wrong question again. Full account, plus the two §C4 checks that were written and
deliberately removed, in [design/commissioning.md](design/commissioning.md) §5.

Seven mutations run; **one survived** and found a real hole — a single door landed on both
terminals passed every check, which would have made the interlock hold one door as both ends
of the airlock. Covered now, and the mutation goes red.

## v0.33.6 — The door interlock, properly (L1) ✅ done
*The other half of "могу дёргать двери и ничего", and the one commissioning did not touch.
[design/airlock.md](design/airlock.md) stated the safety property and then admitted it was
enforced by force-shutting the door again on the next controller tick — so the invariant was
**repaired** rather than enforced: the door opened, gas moved, and it was pulled back up to a
tick later. Redstone and pistons never went through the repair at all.*

Shipped: a real `LOCKED` state on the bulkhead door that refuses the hand, redstone and
pistons alike; the latch drawn as a texture variant on the same eight door models (a bolt
across the plate, a lamp in the viewport) so it reads in world without any new geometry to
get wrong; the crosshair naming it; and a **lease** (`sim/airlock/LeaseRegister`) so a latch
whose controller was mined, exploded or killed with the server lets go by itself. The
register is deliberately not saved — that is what makes a crash mid-cycle safe without
anything having to run on shutdown.

The 64 blockstate variants are generated and pinned arithmetically: locking must change the
model and must change nothing else. Full account, including the redstone bug found by a
test's own self-check, in [design/door-interlock.md](design/door-interlock.md).

## v0.33.7 — Readouts that are instruments (rule 9 arrears) ✅ done
*Two blocks were still answering a right-click with a line of chat.* The scrubber's
`chargeFraction()` had been written months earlier, documented as "what the gauge would
read", and drawn by nothing — the rule-13 failure again, a value computed and tested with no
consumer. It has a real gauge now (lamp plus crosshair), anchored to the same `sim/Scrubber`
constants the machine consumes so it cannot say "fine" about a cartridge the block considers
spent, and a bare click on it does nothing because a scrubber has nothing to *set*. The
dehumidifier's click became a **withdrawal** — bottles and the sound of glass filling, or the
knock of an empty reservoir — instead of printing a percentage nobody could glance at.

*And the last blind spot with it:* the crusher, separator and forge knew perfectly well why
they had stopped — `WorkState` was written for exactly that report — and said so **only
inside their own menu**. From the doorway a crusher held at 80 % looked identical to one
nobody had fed, which is what made keeping the progress read as a bug rather than as the
kindness it is. They carry the same lamp as everything else now, saying both halves: why it
stopped, and that the work is still there (`No feed - 80% held`).

## v0.33.8 — The Oxygen Economy ✅ wired, and the opening fixed with it
*Reported from play: «кислородная свеча слишком мало, нужно расширять геймплей». Measured, and
it is worse than a number: one candle is 91 min resting or 30 min working, costs four chlorate
crystals **and an iron ingot**, and the loop contains no decision at all — the only system in
the mod with no engineering in it.*

**The fix is a second route, not a bigger number:** the solar retort takes chlorate as a second
charge. Chlorate gives up oxygen at ~500 °C and the retort reaches 1287 K, so it decomposes it
directly — and the iron a candle costs disappears, because that iron is *fuel* to keep a
self-heating canister hot and a solar furnace does not need it.

Not the retort reskinned (rule 8): the window is different and the overshoot punishes
differently — past ~600 °C chlorates disproportionate and the halogen comes off as **chlorine**,
which is real, and which is dangerous a thousandfold below every other gas here. The dial stops
being "find the window" and becomes "find the window or gas yourself".

Everything else pre-power was checked and ruled out with reasons: water/brine/molten-oxide
electrolysis all need v0.5 power, thermochemical splitting needs 1500–2000 K, and potassium
superoxide is made by burning potassium in oxygen you do not have. The oxygen in exhaled CO₂
stays lost until v0.6 — closing that loop needs power, and faking it would be inventing
chemistry to dodge a tier. Full account in [design/oxygen.md](design/oxygen.md).

**And a second report reopened it at the root: «в начале невозможно копать».** Measured, the
complaint was exact and worse than it sounded. A mined block adds a cubic metre and no gas
comes with it — `pV/RT` = **6.57 mol of oxygen per block** at the breathable floor. The crew
module holds 65 blocks of slack; one candle is 15 blocks; the whole starting kit is 76.

That exposed the structural fault: **there was no oxygen source in the mod, only a battery and
several wires.** `OxygenCandleBlockEntity` was the one thing in `src/main` that added O₂ to the
world; the suit bottle *takes 12 mol out of the room you are breathing*, the airlock pump moves
gas between rooms, the retort made water. A strictly decreasing quantity with no loop, and an
entry price to the loop higher than the whole starting supply.

**And the deeper mistake: the mine was pressurised.** Nobody pressurises a mine. The mod
already had suits, airlocks, pumps and vessels — but suited work was not survivable, because a
bottle held eleven minutes and could only be filled out of the air you live in. So the game
quietly forced the one behaviour its own physics punishes hardest.

Shipped as three changes that are one system:

| | |
|---|---|
| **The source** | the retort decomposes chlorate — 4000 g per charge = **56 mol**, and **no iron** |
| **The bank** | a fill port on the gas tank: a bottle charged from a vessel never touches the habitat's air |
| **The way out** | the crew module now spawns with a **two-door vestibule**, so a drift cut behind a shut bulkhead is a separate room and costs the habitat nothing |

Built: `sim/ore/ChlorateDecomposition`, `RetortProcess` (one dial, two windows, two ways to be
wrong), `Gas.CHLORINE` with its toxicity thresholds, the fill port, the vestibule. **Note: the
vestibule is built at first spawn, so existing saves do not get one.**

## v0.33.9 — Getting a poison back out of the air ✅
*Opened by an audit, not a report: [design/contamination.md](design/contamination.md).*

**The mod modelled eleven gases and could remove two.** CO₂ by the scrubber and water by the
dehumidifier — while carbon monoxide, methane, hydrogen sulfide, sulfur dioxide, ammonia,
hydrogen and chlorine each had toxicity thresholds, an ailment naming them and a readout on the
analyzer, with **no remedy whatever**. Rule 7 satisfied in the letter and broken in the spirit:
the player is told precisely what is killing them and given nothing to do. That debt sat under
several phases marked ✅, and it was found by listing what consumes each gas rather than by
playing.

**The answer is not another cartridge.** Filters handle chronic loads; a *release* is dumped —
the real contingency for atmospheric contamination is isolate, depressurise, repressurise from
stores, and every crewed vehicle carries the valve for it. It is also different work from the
pump (rule 8): the pump **stores** gas you want back, the purge valve **discards** gas you must
never breathe. The cost is what makes it a decision — an atmosphere is worth about twenty
chlorate crystals after the oxygen tier.

Two halves shipped: a **purge valve** that dumps the room on its inward side to vacuum, and a
**contamination verdict** on the analyzer that ranks by what a gas is *doing* rather than by how
much of it there is — so chlorine at a trace outranks CO₂ in bulk, and CO₂ is told to run a
scrubber rather than to vent the module. Every link but the valve already existed: isolate with a
bulkhead (v0.33.6), refill from a stored tank (v0.3).

---

## v0.4 — Heat & View Factors ✅ T1–T5 built, wired and gated
*Phase plan, decomposition and the ordering rule 7 forces: [design/thermal.md](design/thermal.md).*

**Shipped in the rule-7 order, and it held.** T1 (the balance) landed alone and unwired for a
phase, because connecting it before its counter existed would have been a freezing mechanic
with no answer. Then T2a/T2b/T3/T5 went in as one slice — geometry, instrument, counter and
insulation together — and only after that did T4 make cold hurt.

| | |
|---|---|
| **T1** the balance | radiative loss against a 2.7 K sky, view factor, shell thermal mass |
| **T2a** the geometry | each boundary face classified by stepping one cell outward: solid behind it conducts, vacuum radiates |
| **T2b** the instrument | trend arrow on the analyzer plus a line naming the lever with the most left in it |
| **T3** the counter | crew (~100 W, ×3 working) and machines **under the handle** (250 W) |
| **T5** insulation | evacuated powder jacket packed with **tailings** — U falls twentyfold |
| **T4** the hazard | a **core temperature** falling over tens of minutes, not a threshold on the wall |

**Insulation is real science and reuses a waste stream.** Powder in a vacuum jacket is how
cryogenic vessels were built before MLI, and it is the one insulator an asteroid can make: no
polymers, just fine rock and the vacuum already outside the door. The feedstock is tailings —
the ore chain's spoil heap.

**Hypothermia is a clock, not a wall.** A human is ~245 kJ/K, so 100 W of net loss costs a
degree in forty minutes. Break-even ambient is +18 °C clothed and resting, **−12 °C clothed and
working** — so effort is a genuine remedy and T3's counter is a personal decision as well as an
architectural one. Three consequences now hang off one `exertionOf`: oxygen, room heat, body
heat.

**T3's open question is answered, on the science: the counter is waste heat, and there is no
heater block.** Crew and worked machinery are what keep a real habitat warm — a resting adult
is ~100 W, hard work three or four times that, and a hand-cranked machine returns the
operator's effort as friction — which is why the ISS's hard problem is shedding heat rather
than making it. It costs nothing new to craft, it reuses the exertion the breathing model
already computes (one metabolic rate, two consequences), and it makes the workshop's location
a decision. A solar collector was rejected: it is the retort's verb again and it would make
the answer to cold "build another machine" instead of "arrange your base".

That arithmetic also **promoted insulation out of polish and into the counter**: exposed on the
surface a habitat loses 22 kW, buried in bare hull 12 kW, buried and insulated 600 W. Bury it,
insulate it, and work in it — all three, or it is below freezing. Equilibrium is where the room
is going, not where it will be by morning: the shell holds heat for hours, so sleeping is safe
and neglect is not.

**Three faults found by building it, all by the tests rather than by reading.** A machine's
heat was posted to its own block position — but a machine is a *solid block* no room owns, so
the crusher ran and the room cooled at exactly the idle rate. Two comparison scenarios built
boxes that overlapped, comparing a 27-cell room against an 18-cell one; the burying test
*passed* like that, for a reason unrelated to burying. And T4's first draft modelled a naked
person, putting break-even at 26 °C — a player would have chilled forever inside their own warm
habitat.

Two further results worth carrying forward. The first pass scaled thermal mass with *volume* when a
hull is a *surface*, giving a habitat a three-hour time constant — caught by the timescale
test, which is the row the whole phase turns on. Fixing it produced the non-obvious one:
loss and capacity both scale with hull area, so **cooling rate barely depends on base size**.
"Build bigger" is never the answer to cold; only cover, insulation or heat is.

As previously planned (conduction, radiator-only cooling, insulation, freeze/embrittle
consequences, day/night surface swings) **plus the adopted refinement:**
- **View factors:** a radiator's efficiency scales with what its face "sees" —
  open dark sky = 100 %, sunlit half of the day = reduced, facing rock/another
  radiator ≈ 0. Implemented as a cached sky/obstruction raycast per face, updated on
  block change. Teaches real spacecraft radiator placement.
- M.D.A. thermal article + IR thermometer are the rule-7 instruments. **Done as the analyzer's
  trend row plus the core-temperature row on the breath HUD** — the instruments the player
  already carries and already reads, rather than two more items.

**Still open in this phase:** day/night surface swings and radiator blocks, both of which want
a heat *source* worth shedding and therefore belong with power (v0.5). Cold embrittlement is
listed under materials.

---

# TIER 2 — THE INDUSTRIAL TRANSITION

## v0.45 — Microgravity & Locomotion ✅ M1–M4, and the tether it once deferred
*Phase plan, the honest arithmetic and the compromise it forced:
[design/microgravity.md](design/microgravity.md). The full 6DOF orientation system, push-off, the
tether, RCS correction thrust, and a real prograde/retrograde HUD marker — candidate #3 and the
tether this section once deferred, both built and through fourteen rounds of live play — are
[design/eva-mobility.md](design/eva-mobility.md), 2026-09-04. The tether's own original blocker
("no automated gate draws a frame") is answered directly there, not worked around: vanilla's own
`SubmitNodeCollector#submitLeash` API draws the real, sagging rope geometry with no new Entity
class and no hand-rolled vertex math.*

*Science:* moving mass is easy, stopping it is not.

**The honest gravity is unplayable, and it is written down rather than rounded away.** The lore
fixes a large carbonaceous asteroid; at 250 km and 2000 kg/m³ that is **1/70th g**, which turns
a Minecraft jump into an 87-block arc with a two-minute hang — a cutscene triggered by pressing
space. Implemented gravity is **0.22×** (5-block jump, 2.4 s hang), recorded in
`Microgravity.GRAVITY_MULTIPLIER` and §2 of the design as a *playability decision, not a physics
claim*. What the compromise preserves is the lesson, which was never jump height: you cannot
steer once you have left the ground, and you cannot stop.

**The depth gradient in the old plan is dropped, with the arithmetic.** The shell theorem is
real — `g(r) = g_surface · r/R` — and on a 250 km body the entire 384-block dimension changes
`r/R` by **0.15 %**. You would dig 25 km to lose a tenth of your weight. Implementing a curve a
player could feel would mean inventing physics the body does not have.

Nothing is lost, because depth already matters for a better reason: **there is no air, so there
is no terminal velocity.** A shaft accelerates you for as long as it is deep, which is exactly
backwards from the intuition low gravity produces. Short falls really are safer here; the
mineshaft is far worse, and no Minecraft instinct warns anyone.

| Fall | Arrival | Cost |
|---|---|---|
| 5 blocks (your own jump) | 8.4 m/s | **free** |
| 13 blocks | 13.5 m/s | free — the same impact energy vanilla forgives |
| 40 blocks | 23.7 m/s | 7.5 half-hearts |
| 70 blocks | 31.4 m/s | **lethal** |

- **Kinetic impact replaces fall damage, in any direction.** Vanilla measures blocks dropped;
  this measures the speed carried into the collision, so being flung sideways into rock costs
  what it should. Vanilla's fall damage is cancelled outright in the dimension — one hazard,
  one authority, because distance and speed disagree most exactly where it matters.
- **Rule 7's instrument is a closure-rate row**, computed on the client because your own speed
  is something it knows first-hand and a tick sooner than any packet.
- **The aids are M4, deliberately after the hazard** — the opposite of the thermal phase's
  ordering, and for a reason: cold happens *to* you, so its counter had to ship with it. Here
  the counter is free from the first second (push gently), so aids are convenience rather than
  the thing that makes it survivable.

**Two aids, two verbs, and neither does the other's job** (rule 8). The problem has two halves:

| | Answers | Verb | Costs |
|---|---|---|---|
| **Magnetic boots** | *"I cannot stay on the deck"* | **stand** | ~half your speed, and only on a metal floor |
| **Grab rails** | *"I pushed off and cannot stop"* | **catch** | iron, and having lined the route *before* you used it |

Boots work here for a reason three tiers upstream: **this mod's metallurgy is iron-nickel**, so
its hull plate is ferrous. Real magnetic boots are shipyard equipment and do *not* work on the
ISS, which is aluminium — so the aid falls out of the ore chain rather than being granted. Grab
rails are how every real spacewalk is actually done; catching one cancels the impact outright
rather than reducing it, because an astronaut with a hand on a handrail is not partly falling.

**The tether was deferred, then built — [design/eva-mobility.md](design/eva-mobility.md) §3,
2026-09-04.** The original blocker (a rope entity and its rendering; no automated gate draws a
frame) turned out to have a real answer rather than a workaround: `SubmitNodeCollector#submitLeash`
— vanilla's own leash-rendering API, confirmed against this project's own decompiled
`LeashFeatureRenderer` (rule 2) to be a plain, publicly-fielded struct never actually coupled to a
real leashed entity underneath — draws the true sagging-rope geometry for a couple dozen lines, no
new Entity class, no hand-rolled vertex math. The gap it fills (arrest on a route you did *not*
prepare) is real Hooke's-law spring physics, not a teleport or a fixed-speed reel — `sim/gravity/
Tether`, unit-tested, provably never pushes (rule 12's mutation check: the "never push" clamp is
proven load-bearing, not decorative).

**Found by building it:** the free-arrival threshold was typed as 0.4 blocks/tick and a jump
here lands at 0.42 — so the phase whose entire reward is movement hurt you for coming down from
your own jump. It is now *derived* from the arrival speed vanilla already forgives
(`SAFE_FALL_DISTANCE` = 3 blocks at 0.08), which is gravity-independent and cannot be got wrong
again.

**Rule 14 note:** none of this can be staged in a gametest — the harness runs in its own
dimension, so the asteroid check is false throughout, and a harness player cannot take damage.
The curve is asserted in `MicrogravityTest`; the wiring in `MicrogravityWiringTest`, which is
mutation-verified against measuring the wrong tick and against leaving vanilla fall damage on.

## v0.5 — Power & Dirty Consequences ✅ P1–P10; the RTG shipped with v0.79's gamma-only radiation model
*Phase plan and the honest arithmetic: [design/power.md](design/power.md).*

**The lazy version of a power tier is Forge Energy** — a number in a box, cables that move the
number, machines that consume it. Two things make electricity on an asteroid genuinely
different, and both were already in this mod's physics:

**Every watt you use becomes heat you must shed.** On Earth that is ignorable; in vacuum there
is no convection, which is why the ISS's hard problem is cooling rather than power. So v0.4
spent itself teaching the player to fight *for* heat — bury it, insulate it, work in it — and
**this tier inverts that fight without changing a single instrument.** Same trend arrow, same
room balance, same insulated walls, and now they are the problem. A well-insulated habitat is
the worst possible place to run a machine.

**And sunlight in the belt is feeble.** 187 W/m² at 2.7 AU against Earth's 1361, times a 20 %
panel: **37 W**. A hand-cranked machine is 250 W, so it takes **seven panels to replace one
person on a handle**. Not a nerf — the belt. It makes the first generator feel like what it is
and *earns* the fuel cell and the RTG instead of announcing them.

**Units are watts and joules, not an invented currency.** "This machine uses 250 W and puts
250 W into the room" is one number and a law; with an invented unit it is two numbers and a
fudge factor, and the fudge factor is where the physics goes to die.

Shipped: the model, a **solar array** (open sky, exactly as the retort needs — one authority,
`atmosphere/SkyExposure`, because it is the same physical question), a **power cell** whose job
is the *night* rather than capacity, machine draw, and the waste heat going into v0.4's existing
balance. Powered machines are **faster, never better** — `machines.md` §7 wrote that contract
before this tier existed, so the grind, the liberation and the cost curve are untouched.

**Cables (P7) reuse the gas network's *shape* and none of its physics.** The walk is
`PipeNetworks`' flood fill, because that is the same graph problem and a second answer to it
would be two subsystems disagreeing about "connected". What differs is what limits a run: a
pipe is limited by pressure and throttled by a valve; **a cable is limited by length**, losing
1 % per block — and what it loses it deposits as **heat, along its own body**, which is this
tier's law applied to a wire. In a game about fighting cold, *where you want the loss* is a
placement decision rather than a penalty.

It also closed a hole the previous slice shipped with: a cell has six faces and the machine
takes one, so five panels was the ceiling — **187 W against a rated 250 W**, full rate
unreachable by geometry rather than by design.

**The combustion generator (P8) is the night source, and it is mostly a stove.** Solar makes
nothing for half the day and a cell holds fifteen minutes; this fills the gap at a price the
rest of the game already made expensive.

| | |
|---|---|
| One mole of methane | 890 kJ, of which **25 %** is electricity |
| The other 75 % | **750 W of heat into the room** at full output |
| It costs | **2 mol O₂** per mole of fuel, and returns **1 mol CO₂** for the scrubber |
| Fuel comes from | **gas pockets breached while mining** — the hazard becomes the supply |

Three quarters of any fuel's energy comes out warm; that is why cogeneration exists, and it puts
this tier's law at its most extreme. A cable gives up 1 % per block, an engine gives up three
quarters of everything — so *where the generator goes* is a decision at ten times the cable's
stakes. In a cold habitat it answers two problems at once; in a warm one it cooks you.

**It breathes the room it stands in**, which is what gives the plumbing tier a second purpose:
pump a pocket into a tank and plumb it to the burner room. Nothing new was invented.

**Not `Flammability` with a wire on it (rule 8):** that asks *will this room explode*, which
needs the mixture between its limits; an engine asks *is there fuel and oxidiser to draw*,
because it mixes its own charge. A room far too rich to ignite runs an engine perfectly.

**The hydrogen fuel cell (P9) is the burner's opposite in every way that matters** — which is
why there are two of them rather than one with a fuel switch (rule 8):

| | Combustion generator | Fuel cell |
|---|---|---|
| Efficiency | 25 % | **60 %** |
| Waste heat at 250 W | **750 W** | **167 W** |
| Exhaust | CO₂ — a finite cartridge eats it | **water** — the dehumidifier bottles it |
| **Oxygen per megajoule** | 9.0 mol | **2.9 mol** |
| Intake | breathes the room | **piped, pure gases from a vessel** |
| Fuel | methane, common and shallow | **hydrogen — 12 % of deep pockets only** |

**The headline is the oxygen, not the efficiency.** After v0.33.8 oxygen is the most expensive
substance in the game, so a source that is three times cheaper *in the currency that hurts* is a
decision rather than a bigger number. And it is high-efficiency for a physical reason rather
than a tier bonus: a fuel cell is not a heat engine, so no Carnot ceiling applies.

It cannot breathe the room — a cell needs pure gases at its electrodes — so its fuel must be
pumped into a tank and the tank bolted on. That is a third purpose for the plumbing tier.

**Running it backwards is deliberately NOT here.** v0.6 owns the electrolyzer, and
`design/oxygen.md` §1 gates water electrolysis behind exactly that; a regenerative cell shipped
now would make oxygen out of water and steal the payoff of the tier built to earn it.

**Fouling and sludge (P10) is not a durability bar**, and the difference is that the rate is set
by two decisions the player already made:

| Cause | Real | The decision behind it |
|---|---|---|
| **Running rich** — too little air for complete combustion | soot; it is why a starved engine cokes up | trying to save oxygen by burning in a thin room |
| **Sour gas** — sulfur in the charge | corrosion and deposits; it is why gas is *sweetened* before use anywhere on Earth | which pocket you tapped, and whether you mixed several into one tank |

Clean gas and plenty of air runs for **fifteen hours**; a hydrogen-sulfide pocket and a starved
burner chokes in **half an hour**. Neither is wrong — the second is getting power out of a pocket
the first would have had to vent — and the output *falls as it fills* rather than working
perfectly until it stops, so it is a maintenance interval the player sets rather than an ambush.

The residue is **sludge**: carbon and sulfur, dug out with a shovel, and the v0.58 petrochemical
feedstock this phase already names. Waste becomes a resource for the third time in one tier — the
gas pocket was a hazard that became fuel, and its leavings are stock. `NoDeadEndsTest` gained a
third category for it: **use pending, with the phase named and checked**, because calling an item
terminal when it is merely waiting is a lie that rots.

**The RTG was blocked here, and not for time — since resolved.** PLAN **v0.79** already listed it
as a source in the gamma/neutron dose split, and at this phase's writing the mod had no
radioisotope of any kind: shipping one then would have meant either a radioactive block with no
radiation model — *a hazard with no instrument, which rule 7 forbids outright* — or dragging the
radiation tier forward to serve one generator. `RtgBlockEntity` now exists, built alongside a real
gamma dose-rate model, shielding and a Geiger counter in v0.79's gamma-only slice
([design/radiation.md](design/radiation.md)) — the tier that can make it dangerous arrived, and the
generator shipped with it rather than ahead of it.
- **Sludge:** combustion and filtration produce solid waste that accumulates in the
  machine; unshoveled machines jam. Sludge is also the v0.58 petrochemical feedstock
  — waste becomes a resource, the mod's recurring theme.

## v0.55 — Metallurgy II: Real ISRU ◐ carbonyl refiner, fluidized bed, SLS printer and titanium reduction built (the vacuum arc furnace this once deferred turned out unnecessary); VR Simulation Pod phase 1 built, accelerated time and the holographic export deliberately deferred
*Phase plan for the refiner: [design/carbonyl.md](design/carbonyl.md).*

**The carbonyl refiner is built, and it does what this phase's line promised: it turns the gas
the player fears into a tool.** Carbon monoxide has had toxicity thresholds, a dose model and an
ailment naming it since v0.2, and no use whatever. The Mond process gives it one — and the
inversion is different in kind from the two this project has already done, because **the gas is
not consumed**. It carries the nickel across and comes back out; it is a carrier, not a fuel, so
you need it once and keep it.

```
50 °C    Ni + 4 CO  →  Ni(CO)₄      the metal walks into the gas
230 °C   Ni(CO)₄    →  Ni + 4 CO    and walks back out, pure
```

**Iron does not follow** — iron pentacarbonyl needs far higher pressure — so the machine is a
*separator*: nickel and iron come out apart.

**Why that matters is not "purity is nice".** `ColdWorking.hardeningRate` has always made nickel
content a real property of a billet — chondritic metal is 7 %, a seam is 17 %, more nickel
hardens faster and spends its ductility faster — and the player has never been able to choose.
Refined nickel presses at the cold forge into a seam-grade billet, so the existing trade becomes
a dial.

**And the dial's middle is the dangerous setting**, which no other machine here can say. Held
warm enough to form and too cool to decompose, the refiner works perfectly and fills with
**nickel carbonyl** — lethal at parts per million and notorious for a *delayed* onset. It lands
on machinery built two phases ago for chlorine: the analyzer reads it, `ContaminationVerdict`
names it, nothing filters it, and the purge valve is the answer. A new poison arrived to find its
instrument, its diagnosis and its remedy waiting.

It draws power, which is why it is a v0.55 machine: the retort reaches 1287 K and cannot *hold*
50 °C, and holding a low temperature takes a heater.

**Still to come in this phase:**
- **Fluidized-bed reactor:** FeTiO3 + H2 → Fe + TiO2 + H2O (ilmenite joins worldgen).
  TiO2 feeds v0.62 paint and (reduced, vacuum arc) titanium. ✅ **built and gated** (server side) —
  see [design/fluidized-bed.md](design/fluidized-bed.md) §9. A gravity fluidized bed cannot work on
  an asteroid (no weight for the drag to balance), so it is a **centrifugal** bed: the drum's spin
  makes its own gravity `a = ω²r`, and *that spin is the one dial* — too slow and the bed blows
  out the exhaust, too fast and it packs to the wall, with the usable window sliding as the crusher
  grind changes (the microgravity that is a hazard everywhere else becomes the machine's control).
  `sim/metal/CentrifugalBed` (Wen–Yu + Haider–Levenspiel, artificial gravity for `g`),
  `sim/metal/IlmeniteReduction` (H₂ *consumed*, unlike the refiner's carrier CO), and
  `sim/metal/FluidizedBedControl` (the dial→rpm map and regime→WorkState) with unit tests +
  mutations. **Now built:** `FluidizedBedBlockEntity`/`Block` (ProcessingMenu `FLUIDBED` kind, spin
  dial reusing `setting`, `WorkState` `PACKED`/`BLOWING_OUT`/`NO_REAGENT`), `Mineral.ILMENITE`
  (+`Tier.THERMOCHEMICAL`), ilmenite ore in worldgen (deep, below y≈40), the ore crusher branch to
  crushed ilmenite (carrying the grind), iron-powder (smelts to an ingot) and titania
  (`USE_PENDING`→v0.62) products, reachability + JEI reduction page + datagen + textures, and
  `scenario_a_fluidized_bed_must_match_the_spin_to_the_grind`. **Owed (runClient):** confirm the
  drum block model, the spin dial + regime readout on the screen, the machine lamp colour, and the
  new ore/item textures read — logged in PLAYTEST §Z.
- **Carbonyl refiner (Mond process):** impure iron/nickel + CO ⇌ metal carbonyls →
  ultrapure metal, releasing the CO again. Uses the *toxic gas the player fears* as
  an industrial tool — CO pockets become valuable.
- **SLS printer** turns iron powder into a printed part — ✅ **built and gametested**, see
  [design/sls.md](design/sls.md). The first machine whose control is a *plane*, not a line
  (rule 8): the player drags one marker across the (power, speed) plane on the printer's own
  screen, a live heatmap of `sim/metal/LaserSintering.regime` sent to the server as one packet
  (`SlsControlPayload`, two axes together) rather than the single-float packet every other
  wrench-free dial uses — because the same volumetric energy density reached fast vs slow gives a
  different part (lack-of-fusion, sound, keyholing, or balling on the speed axis alone).
  `sintered_frame` carries its own printed soundness on the item, the same way a forged tool head
  carries `METAL_QUALITY`; it is `TERMINAL` for now (`design/sls.md`'s own honesty: "tiers 3+"
  names no concrete phase yet to point a `USE_PENDING` at). `scenario_sls_printer_follows_the_plane`
  is the gametest for rule 8's own "row that matters most."
- **Titanium reduction** ✅ **done, and the vacuum-arc-furnace deferral closed outright** — see
  [design/titanium-reduction.md](design/titanium-reduction.md). FFC-Cambridge (titania stays
  solid, molten CaCl2 strips the oxide at ~900 K, no chlorine or magnesium reagent needed),
  chosen over the also-real Kroll process for the same reason molten-oxide electrolysis was
  chosen over Hall-Héroult for aluminium. `TitaniumCellBlockEntity` outputs real metal directly —
  no separate sponge-to-ingot consolidation step is modelled (the same simplification the
  carbonyl refiner already makes for the Mond process), so **there is no vacuum arc furnace left
  to build**: the machine PLAN.md once deferred turned out to be unnecessary once the reduction
  step it was waiting on existed.
- **VR Simulation Pod ◐ phase 1 built** — a real second dimension (`astronima:vr_pod`, a genuine
  vanilla void: `minecraft:flat` with no layers, `minecraft:the_void` biome), a placeable
  `VrSimulationPodBlock` whose right-click is symmetric (enter from anywhere else, exit from
  inside), free placement of anything already carried (`flying`/`mayfly`/`instabuild` granted
  directly rather than a real `GameType.CREATIVE` switch, which would have opened a real item-
  duplication hole), and death inside the pod intercepted and turned into a full-health reset at
  the void spawn rather than the plan's own "explosions reset instead of killing" going unbuilt.
  See [design/vr-simulation-pod.md](design/vr-simulation-pod.md). **Deliberately deferred, not
  built:** accelerated time (no per-dimension tick-rate exists to build it on safely - §3 explains
  why forcing one risks every other system's own "one tick per real tick" assumption) and the
  holographic blueprint export (a separable feature with its own scope, not a dependency of the
  pod being safe to build in).

## v0.58 — Petrochemicals & Polymers ✅ done
- **Cracking tower**: tholins/sludge → ethylene + light gases; **polymerizer** →
  polyethylene (neutron shielding later!), mylar (insulation upgrade), kapton tape
  (emergency hull patches — finally the sealant from DESIGN §4), acoustic foam
  (v0.28 counter), polymer sleeping bag.
- Polymer embrittlement below −20 °C (existing heat rule) now bites your own products.
- Built as designed, with two named simplifications: no solid coke residue from
  cracking, and one shared polyethylene stock stands in for mylar/kapton's own real
  polymer chemistry rather than a machine step each — see `design/petrochemicals.md`
  §6. Acoustic foam is real content without its own dampening physics yet (named in
  `BACKLOG.md`); the sleeping bag is a real respawn point, the mod's first.

## v0.6 — Chemistry I: Closing the ISS Loop ✅ done
As previously planned: electrolyzer, reduction furnace, Sabatier, water plumbing,
sulfur chain. **Adopted additions:**
- **Ammonia heat pipes** — high-conductance heat transfer blocks (NH3 pockets gain
  an industrial use). Built.
- **Phase-change material blocks**: absorb thermal spikes by melting; the cheap way
  to survive machine heat bursts before active cooling. Built —
  `see design/phase-change-blocks.md`. **Not** paraffin from v0.58 as this line
  originally assumed: v0.58's real shipped output has no paraffin item at all (its
  cracking tower converts its whole charge to gas on purpose, and reopening that to
  manufacture a byproduct would overturn an argued decision rather than build on it).
  `paraffin_wax` is instead a new, small, honest addition this phase — smelted off
  `sludge` at ordinary furnace heat, well short of the cracking tower's own
  temperature. See architecture rule 72 for the real bug this one turned up (a
  full-block machine asking `Atmosphere.roomAt` about its own solid position instead
  of `roomTouching`).
- Built: `WATER_ELECTROLYZER` (`2 H2O -> 2 H2 + O2`, real 2:1 ratio) and
  `SABATIER_REACTOR` (`CO2 + 4 H2 -> CH4 + 2 H2O`, nickel catalyst) — a real closed
  loop with the existing `COMBUSTION_GENERATOR` (burns the methane) and
  `DEHUMIDIFIER` (bottles the water vapor back into the electrolyzer's own feed).
  Also built: `BOSCH_REACTOR` (`CO2 + 2 H2 -> C(s) + 2 H2O`, iron catalyst, the real
  alternative reduction furnace — half Sabatier's hydrogen, carbon comes out solid),
  `TROILITE_ROASTER` (`4 FeS + 7 O2 -> 2 Fe2O3 + 4 SO2`, reads a fed `crushed_ore`
  batch's own `OreGrade`, real oxygen spent, real SO2 vented), and
  `SULFURIC_ACID_PLANT` (the Contact Process folded into one net line,
  `2 SO2 + O2 + 2 H2O -> 2 H2SO4`, hematite catalyst — the first machine in the mod
  to read three room reagents at once, closing the sulfur chain into bottled,
  tradeable acid). See `design/chemistry-loop.md`. Water plumbing is built too, and
  turned out to mean automation rather than a second liquid-pipe medium — real fluid
  volumes were considered and rejected (`design/water-plumbing.md` §1): the
  dehumidifier is a real `Container` now, hopper-drainable from below, closing the one
  water-related step in the loop that used to need a player's own click every time.
  `AMMONIA_HEAT_PIPE` is built too — a sealed, passive `AXIS`-property conductor
  bridging two rooms directly, moving real watts at the effective conductivity of a
  real ammonia loop heat pipe (`design/ammonia-heat-pipes.md`); see architecture
  rule 68 for the real bug this one turned up (a slim collision shape defaulting to
  a gas-permeable `LEAKY` classification unless explicitly told otherwise).
  Phase-change material blocks are built too — a real thermal mass
  (`design/phase-change-blocks.md`) — closing out everything this phase owed.

---

# TIER 3 — COMPLEX MANUFACTURING & BIOLOGY

## v0.62 — Fine Materials: Albedo & Heavy Water ✅ done — albedo paint and heavy-water extraction (design/heavy-water.md) both built, tested, and craftable
- **Albedo paint** (TiO2): painted exterior blocks absorb far less solar heat —
  surface bases stop cooking at noon. Visible white hull = progress you can *see*.
  ✅ **Built** — see `design/albedo-paint.md`. A real solar-gain term joins
  `HeatBalance`'s existing radiative-loss model (`sim/thermal/HeatBalance.solarWatts`,
  a real absorptivity at 2.7 AU's own solar flux), and `PAINTED_HULL_PLATE` /
  `PAINTED_INSULATED_HULL_PLATE` join the wall matrix as a property independent of
  insulation. `titania` is the paint's own real feedstock — its second real consumer
  after the polymerizer's catalyst. Two real architecture rules came out of building
  this (73, 74): a "read the sky once, apply everywhere" simplification is only as
  good as the one position it reads from, and a value real to one specific
  dimension's own geometry is not portable to any other.
- **Heavy-water extraction:** slow multi-stage electrolysis/distillation cascade
  concentrating trace D2O from ice-melt water. Deliberately industrial-scale patience
  — the endgame fission/beyond fuel starts accumulating now.

## v0.65 — Cryogenics ✅ cryocooler, dewar storage, BLEVE and aerogel built; jetpack tie-in deliberately deferred (no jetpack exists yet)
*Phase plan: [design/cryogenics.md](design/cryogenics.md).*
- **Stirling cryocooler** (power-hungry — the first machine in the mod for which power is
  mandatory rather than a speed bonus, argued in the design doc) liquefies room-gas N2/O2/H2 into
  a bound dewar. Real Carnot-floor-over-15%-real-efficiency physics (`sim/cryo/Liquefaction`).
- **Dewar storage** (`CryoTankBlockEntity`, extending `GasTankBlockEntity` so it plumbs into the
  existing pipe network for free): real heat-leak boil-off (`sim/cryo/BoilOff`), and the boiled
  heat is genuinely removed from the room it stands in.
- **BLEVE** (`sim/cryo/Bleve`): real Clausius-Clapeyron superheat and industrial flash-fraction
  arithmetic, its own pressure rating independent of `PressureVessel` (`sim/cryo/CryoVessel`,
  rule 46 — a compressed-gas cylinder's numbers would sit above nitrogen's own critical pressure).
  An unvented, neglected dewar really does explode; the existing valve/pipe grammar is the
  counter, not a new one.
- **Silica aerogel**, by freeze-drying (a real, published, industrially-used alternative to
  supercritical CO2 extraction) rather than the autoclave PLAN originally named — see
  design/cryogenics.md §0/§5 for why. The top insulation tier for a dewar, cutting its boil-off
  heat leak six-fold.
- **Deferred, and said so:** N2 liquefaction *would* give the jetpack its propellant economy, but
  the jetpack itself does not exist anywhere in the mod yet (no suit slot, no item) — wiring LN2
  to a mechanic with no consumer would be rule 13's own failure mode. LN2 ships as a real,
  storable, plumbable substance; v0.8 can spend it once the jetpack is built.

## v0.7 — Halogens, Cleanrooms & Semiconductors ✅ Parts A (Downs process), B (zone refining), C1 (HF production), C2 (the contact hazard), C3 (the cleanroom) and C4 (circuit fabrication) all built and gated
*Phase plan, decomposed into three parts and the reasoning for splitting them:
[design/halogens.md](design/halogens.md).*

- **Fractional distillation of brines/dirty ice** → Cl2 (biocide, PVC), Na, and HF
  precursors. HF handling: contact = deep-tissue damage ignoring armor (the mod's
  most feared liquid, as in real labs).
- **Cleanroom** controller: positive pressure + HEPA + bunny suit = dust-free zone
  required for wafer etching → **circuit fabrication** (the electronics gate for
  SCADA, advanced machines). Cleanroom rules run on the existing room system.

**Part A — the Downs process ✅ built.** Real, industrial electrolysis, not a fractional
distillation column: rock salt (`halite_ore`, a new scattered ore near the ice lenses it
evaporated out of) melted and electrolyzed — `2 NaCl (l) -> 2 Na (l) + Cl2 (g)` — in a new
`DownsCellBlock`/`DownsCellBlockEntity` (`ProcessingMenu.Kind.DOWNS_CELL`), mirroring
`TroiliteRoasterBlockEntity`'s own plain two-slot, no-dial, gated-on-a-sealed-room shape exactly.
The highest cell voltage anything in this mod needs (4.07 V theoretical — `design/halogens.md`
§1.2) and correspondingly the highest energy cost per kilogram (~26.3 MJ/kg Na at this mod's
standard 65% real-cell efficiency). `Gas.CHLORINE` already had real toxicity thresholds since the
solar retort's own chlorate byproduct — its javadoc named this exact machine by number in
anticipation — so the Downs cell needed no new hazard model, only its first real source.
`SodiumItem` gives the metal a real, tested interaction rather than a background hazard:
right-click it against water and `2 Na + 2 H2O -> 2 NaOH + H2` actually runs, venting real
hydrogen into the room. New gametest `astronima:jei_machine_transformations_are_visible` (PLAN.md
rule 127) walks every `CraftingTree.Transformation` including this one, so a Downs-cell-shaped bug
(a real machine step with zero JEI presence, the shape rule 127 was written for) would be caught
automatically rather than by the next screenshot.

**Part B — zone refining ✅ built.** PLAN's own v0.33 Tier-3 roadmap already named this: *"Zone
refining: semiconductor-grade silicon for wafers (v0.7 cleanroom)."* A new `ZoneRefinerBlock`/
`ZoneRefinerBlockEntity` (`ProcessingMenu.Kind.ZONE_REFINER`), mirroring `TitaniumCellBlockEntity`'s
own no-dial shape but consuming a whole 10-item batch of `astronima:silicon` at once (the
`SlsPrinterBlockEntity.FEED_PER_BATCH` shape) — the real yield fraction only produces a clean
whole-item count off a batch bigger than one. Real segregation, not a reaction: iron's own real
segregation coefficient in silicon (`k ≈ 8×10⁻⁶`, Trumbore 1960) is so favourable that Pfann's own
single-pass zone-melting formula (`design/halogens.md` §9.3) purifies essentially the entire rod in
one pass — exactly why this machine needs no dial, the same reasoning `design/electrolysis.md` §4
already gives the electrolysis cell. No new ore, no new hazard: `astronima:silicon` finally has a
real consumer, closing the debt `NoDeadEndsTest.USE_PENDING` had carried for it since the
electrolysis cell shipped, and the zone refiner's own `astronima:wafer_silicon` output inherits that
same honest "not yet" pending entry — Part C's circuit fabrication is its real, not-yet-built
consumer.

**Part C — HF, the cleanroom, and circuit fabrication.** Bundles a real chemistry chain, a
brand-new contact-hazard mechanism, a brand-new room quantity, and a machine gated on both —
`design/halogens.md` §0 splits it again, the same discipline that split v0.7 itself into A/B/C:

- **C1 — HF production ✅ built.** Real fluorite digestion — `CaF2 + H2SO4 -> CaSO4 + 2HF`, the
  real "salt cake" process, endothermic at +60.9 kJ/mol CaF2 from real formation enthalpies — in a
  new `HfDigesterBlock`/`HfDigesterBlockEntity` (`ProcessingMenu.Kind.HF_DIGESTER`). The mod's
  second machine with two *mandatory* feed slots at once (`IronSmelterBlockEntity`'s own flux is
  optional; this reaction has no crude-without-flux floor). Gives `astronima:sulfuric_acid` its
  first real consumer and produces `astronima:hydrofluoric_acid` — correctly composed, correctly
  reactive chemistry, and deliberately inert cargo until C2 exists to give it teeth, the same
  "real source now, real hazard later" split `design/radiation.md` §0 used for gamma/neutron.
  Found and fixed in passing: `NoDeadEndsTest.USE_PENDING`'s own `magnesium_oxide -> v0.33` entry
  was stale — the fluxing/slagging smelter it named as "not yet built" is `IronSmelterBlock`,
  which had already shipped.
- **C2 — the contact hazard, not started.** Every hazard built so far is inhalation/exposure
  through `RoomState`'s partial pressure or an accumulated body dose; nothing models contact with
  a held liquid bypassing worn armor. A genuinely new mechanism.
- **C3 — the cleanroom, not started.** A tracked room "cleanliness" quantity with no existing
  analogue, plus a controller (positive pressure + HEPA + a bunny suit) that raises it.
- **C4 — circuit fabrication, not started, depends on C1-C3.** Wafer etching:
  `astronima:wafer_silicon` (Part B) plus C1's own HF, inside a room C3 certifies clean, using
  C2's own hazard model to make skipping the suit a real mistake. Its output is this mod's real
  electronics gate — v0.81/v0.82 name what it unlocks.

## v0.75 — Bioregeneration & Genetics ✅ Parts A (hydroponics/algae), B (macronutrients), C (gene sequencer), D (graphite/carbon fiber) and E (anaerobic digester) all built and gated
Supersedes the old v0.7 "Life" phase, absorbing its content:
- Hydroponics/algae as planned (CO2-coupled growth) **plus macronutrient tracking**
  (protein/carb/fat balance replaces raw hunger as the health-modifier — kept gentle:
  imbalance debuffs, never instant death).
- **Radiation-hardened crops:** splice radiotrophic-fungus traits in a **gene
  sequencer** (puzzle UI) so surface greenhouses survive flare season.
- **Bosch reactor + anaerobic digester:** exhaled CO2 → carbon (graphite → carbon
  fiber); waste → methane + fertilizer. Every loop closes.

## v0.78 — Physiology II: Gravity Debt ◐ Parts A (osteopenia) and B (exercise/LBNP counters) built and gated; Part C (centrifuge habitat) deliberately deferred at survey level (design/gravity-debt.md)
- **Osteopenia:** cumulative time below ~0.5 g slowly lowers max HP (dual to v0.25's
  fast-acting bends; both visible in the M.D.A. medical page).
- **Counters:** exercise equipment (slow, daily), LBNP sleeping bag (halts
  progression), and the real fix — the **centrifuge habitat**: a motorized rotating
  torus multiblock; sleeping in it restores gravity debt. Spin-up costs power;
  spin maintenance is a standing load. Our first true megastructure.

## v0.79 — Radiation II: Spectrum & Shielding ◐ gamma half built and gated; neutron half deliberately deferred to v0.9
*Science:* shielding is particle-specific — and naive shielding backfires. Full design and the
reasoning behind the split scope: [design/radiation.md](design/radiation.md).
- Split dose into **gamma** (flares, RTG) and **neutron** (fission, v0.9).
- **Built:** a real gamma dose-rate model (`sim/rad/RadiationDose.java` — inverse-square from a
  point source, none for the sun, real ARS severity thresholds), line-of-sight shielding
  (`atmosphere/Shielding.java`), a new RTG generator block (`RtgBlockEntity`/`RtgBlock`, closing
  this section's own "blocked on v0.79" note above), a held Geiger counter
  (`item/GeigerCounterItem.java`) with a live HUD readout, and the physiology wiring feeding
  `Chronic.MARROW_DAMAGE` as `design/chronic.md` §5 already named it would.
- **Deliberately not built:** the neutron channel, lead activation, and neutron shielding
  (water/polyethylene) — `design/radiation.md` §0's own reasoning: nothing in this mod produces a
  neutron yet (fission is v0.9), so a neutron *channel* with no neutron *source* would be a dial
  that always reads "safe", not an instrument. Lead/rock stops gamma today; lead's *activation*
  under neutron flux is a reactor mechanic that waits on v0.9's uraninite chain.
- Geiger counter splits into gamma/neutron channels **once the neutron half exists**; today it
  reports gamma only, honestly.

---

# TIER 4 — MASTERY & MACRO-ENGINEERING

## v0.8 — The Hostile Rock II ◐ Part A (solar storm forecasting) built and gated; Parts B (micrometeorites), C (triboelectric charging) and D (structural blowouts) surveyed and deliberately deferred (design/hostile-rock-2.md)
Absorbs the old v0.8, adds adopted mechanics:
- EVA suit as equipment, solar storm forecasting, micrometeorites, dust — as planned.
- **Triboelectric charging:** walking on regolith charges the suit (HUD meter);
  touching machinery without a **grounding tether** discharges — machine board damage
  + player jolt. Cheap system, big habit-forming payoff.
- **Structural blowouts:** pressurized rooms audit their wall thickness vs internal
  pressure (room system already knows both); thin rock walls crack → breach.
  **Titanium struts** (v0.55) reinforce. The existing overpressure rule generalizes.

## v0.81 — The Smart Visor (multispectral AR)
The sensory capstone — pure client rendering over data we already simulate:
- **Thermal mode:** blocks/machines tinted by temperature.
- **Schlieren mode:** gas density made visible — see CO2 pooling, watch a leak jet
  from a bad joint. (Room + leak data already exists; this is the killer feature of
  the whole UX program.)
- **Gamma mode:** radioactive sources fog the view with proximity static.
- Each mode gated on suit tier + circuit fab. Rule 7's final form.

## v0.82 — SCADA & Automation
- Data cables, sensors (pressure/temp/gas/dose), **PID controller block** (actual
  P-I-D tuning UI — the Archive teaches control theory in one page), actuated valves
  and breakers; M.D.A. telemetry dashboards go live.
- **Radio blackouts** during flares sever *wireless* telemetry — hardline your
  reactor interlocks or lose them when it matters most.

## v0.84 — Orbit & Logistics
- **Perihelion cycle** (~100 game days): solar flux, panel output, surface temps and
  flare frequency all swing — the year becomes a planning horizon.
- **Mass driver + mass catcher** pairs move bulk cargo between surface claims
  (multi-base logistics); a catcher without power takes the pod like a meteor strike.
  (These are also the Escape-ending groundwork.)

---

# TIER 5 — ENDGAME

## v0.9 — Fission
- Full chain: uraninite → yellowcake → UF6 → **centrifuge cascade** (the P&ID UI's
  showcase — watching enrichment percentages creep up a 20-stage cascade) → fuel rods
  → reactor multiblock with decay heat, xenon poisoning (simplified), water-jacket
  neutron shielding per v0.79, and meltdown physics that are *slow and diagnosable*,
  never random.
- **Supercritical CO2 Brayton turbine** as the power block — the scrubber's waste gas
  becomes the working fluid of your gigawatt loop (the theme, again).
- SCADA interlocks effectively mandatory (blackout rule makes manual-only reactors a
  gamble the player was warned about).

## v0.95 — Purpose & The Three Endings (absorbs old v0.9)
Advancement-tree story, wreck-site archaeology, and the endings, upgraded:
1. **Rescue** — the comm array, hardened against a full flare season.
2. **Homestead** — measured closed-loop habitat (the sim audits 10 days of zero net
   loss, now including food macros and water).
3. **The Long Burn** — the grand ending, replacing the old escape sled: convert the
   asteroid itself into a vessel. Mass-driver engines as reaction drive, spin
   stabilization (RCS on the equator), slosh baffles in every large tank (accelerating
   with free liquid surfaces induces tumble — real propellant-slosh dynamics, and the
   payoff for every storage decision you made). Reaching a stable transfer orbit to
   the inner system = credits.

## v1.0 — Release hardening
As previously planned (performance budgets, multiplayer audit, real art/sound,
localization incl. uk_ua, config audit, save-migration suite) plus a difficulty
preset system: **Engineer** (full physiology/decompression), **Settler** (hazards on,
physiology gentle), **Tourist** (atmosphere only).

---

<a name="beyond"></a>
# BEYOND 1.0 — "Ascendancy" (expansion, not plan-of-record)

The pasted grand vision's Tiers 6–7 (tokamak & inertial fusion, plasma-window
airlocks, antimatter synchrotrons, Dyson-swarm laser highway, relativistic sail,
seedship generations) is **a worthy expansion pack, not the base game** — it changes
the fantasy from "the rock is trying to kill you" to "you are a Kardashev-I
civilization." Parking it here keeps 1.0 shippable and honest. What survives of it
in-plan already: heavy water accumulation (v0.62), superconducting/cryo groundwork
(v0.65), the Long Burn ending (v0.95) which is the *plausible* version of asteroid
propulsion. If the mod ships 1.0 and the appetite is real, Ascendancy gets its own
design doc with the same phase discipline — fusion first, sail last.

---

## Library watchlist (verified against Modrinth + mavens 2026-07-20)

The recommended ecosystem libraries, checked against reality on MC 26.1 (1.26):

| Library | 1.26 status | Decision |
|---|---|---|
| **Curios** | ✅ `15.0.0+26.1.2` full NeoForge release | **Adopt in v0.8** for EVA suit / tank / visor / dosimeter slots |
| owo-lib | Fabric build only (`0.13.0+26.1`); NeoForge variant stops at 1.21.10 | Re-check at v0.3 start; if the NeoForge port lands, trial it for the P&ID kit — otherwise build our own widget kit as planned |
| **Jade** | ✅ `26.1.8+neoforge` | **Adopt now** — look-at readouts for rooms and machines. Rule 7 (every hazard ships its instrument) currently costs a held analyzer; this makes state ambient |
| **GeckoLib** | ✅ `5.5.2` for 26.1.2 — **earlier "no artifact" was wrong** | Available. Use at v0.55 for machine animation (crusher jaw, separator drum) |
| **Simple Voice Chat** | ✅ `neoforge-2.6.21+26.1.2` | Adopt at v0.4. Sound does not propagate in vacuum — silencing proximity voice unless both parties have radios is physically correct and something no other mod does |
| **YACL** | ✅ `3.9.5+26.1-neoforge` | Adopt at v0.3 — in-game HUD config, replacing the TOML the player currently has to hand-edit |
| **Sound Physics Remastered** | ✅ `26.1.x` | Optional at v0.4; pairs with the existing `sim/Acoustics` reverb model |
| **Lodestone** | ✅ `26.1.2` | Optional at v0.5 for venting/leak VFX |
| Patchouli | ✅ `26.1-94-beta` — **earlier "stops at 1.21.1" was wrong** | Available but *beta*. Modonomicon (✅ `26.1.2`) suits us better: it gates chapters behind progression, which is exactly the research loop of the medicine tier |
| Modonomicon | ✅ `26.1.2` | Preferred guidebook if we adopt one; decide at v0.4 alongside the M.D.A. Archive |
| owo-lib | Fabric build only; NeoForge stops at 1.21.10 | Build our own widget kit as planned |
| Architectury / Balm / Botarium / Factory API | ✅ (Architectury, Balm) | **Reject by design.** Multi-loader abstraction costs indirection for a portability we have decided not to want |
| Registrate | ✅ `26.1-1.5.0`, default branch `26.1/dev`, pushed 2026-07-11 — **earlier "dormant since 1.20" was wrong** | Skip, but for a different reason than recorded: it is alive and fine. Our registration and six datagen providers are already written, `CraftingTree` owns recipes so Registrate could not generate them anyway, and adopting it for new content only would leave two idioms in one codebase. Cost is migration churn, not availability |
| SuperMartijn642 Core / Sophisticated Core | ✅ | Skip — our block entities and NBT are already written; adopting now is churn with no player-facing gain |
| TerraBlender | ✅ | Not applicable — it places biomes in the Overworld; our dimension is custom |
| SmartBrainLib | ✅ `26.1.2` | Hold until there are mobs; then adopt rather than hand-writing Brains |
| EMI / REI | EMI ❌ 1.21.1, REI ✅ | Skip — JEI is integrated and one recipe viewer is enough |
| Create / Mekanism / Farmer's Delight / Caelus / AzureLib / Botarium / Accessories / EMI / Lavender | ❌ no 26.x build (verified 2026-07-20) | Unavailable. No rotational-power integration is possible this version. Several of these are claimed as 26.1.2-ready by third-party lists; they are not |
| **AMI** (Automated Materials Index) | ✅ `1.7.0+neoforge.26.1.2` | Recipe viewer built around data-component items. Not adopted — JEI is integrated and one viewer is enough — but worth knowing it exists if JEI ever lags a version |
| Track API | ✅ `26.1.2-neoforge-1.3` | Not applicable now; revisit only if ore haulage becomes a system rather than a walk |
| Mekanism API | reference only | Mirror its gas-handler *shape* when designing our v0.3 capability; never a dependency |
| ModernUI / Polytone | unchecked | Visor modes (v0.81) use native shaders per plan; revisit only if native proves painful |

Rule: anything adopted must have a native fallback path, and availability gets
re-verified (registry query, not memory) at the start of the phase that would use it.

**The "libraries lag bleeding-edge MC" premise this rule used to open with was wrong**
and has been removed. A 38-library survey on 2026-07-20 found 36 with NeoForge 26.x
builds, and every one of the twelve plausibly relevant to this mod supports 26.1.2
exactly. The 26.x ecosystem is healthy.

That changes what the constraint actually is. **Availability is no longer the filter —
relevance is.** Almost every library in that survey is generic infrastructure this mod
either already has (config, HUD, registration, datagen) or has deliberately declined
(multi-loader abstraction). A dependency that is available and unnecessary is a cost:
another version to track, another failure mode at load, another idiom in the codebase.
The default answer to "this library exists" is still no.

Checked and rejected in that survey, with reasons — recorded so the same links do not
get re-evaluated from scratch:

| Group | Libraries | Why not |
|---|---|---|
| Config UI | fconfig, Resourceful-Config, SuperMartijn642sConfigLib, MidnightLib, Konkrete, Cloth Config | One is enough and **YACL** is chosen |
| HUD / widgets | ModernUI-MC, Iceberg, Prism, searchables, Melody | `client/hud` is written, tested and matches the mod's instrument language |
| Registration | Kiwi, Registrate, SuperMartijn642sCoreLib, Bookshelf | Same migration-churn argument as Registrate; `CraftingTree` owns recipes regardless |
| Multi-loader | Balm, jamlib, octo-lib, MRU, Puzzle, puzzles-lib, Architectury | Indirection for a portability we decided not to want |
| Worldgen | TerraBlender, GlitchCore, Cristel-Lib | Place biomes in vanilla dimensions; ours is custom |
| Look-at | wthit | **Jade** is adopted; one is enough |
| Scripting | kubejs, rhino | Premature — nothing to expose to packs yet |
| Unrelated | BetterCombat, open-parties-and-claims, CraftPresence, Collective, CreativeCore, SophisticatedCore | No overlap with this mod's systems |
| **thermoo** | ✅ `10.1.3` on 26.1.2 | **Read it before rejecting.** It is compatibility glue — by its own README it has no effect alone, existing so temperature mods agree on one attribute. Our thermal model is far more specific (partial pressures, radiative loss in vacuum, suit insulation), and the mods it would harmonise with have no 26.x build. Reference only |
| owo-lib | Fabric/Quilt only on 26.x | Still unavailable for NeoForge — the original watchlist entry was right |
| lithostitched, YUNG's API | ✅ 26.1.2 | **Genuinely worth revisiting at v0.5** when the wreck becomes a real structure rather than a cavity |

**Three entries above were previously recorded wrong** — GeckoLib, Patchouli and
Registrate were all marked unavailable when all three have 26.x builds. That is worth
naming rather than quietly fixing: those errors had already shaped decisions (custom
animation, custom manual, hand-rolled registration).

The failure mode was consistent: a guessed maven path returned 404 and that was
recorded as "the library does not exist". It is not evidence of anything. **Method,
now mandatory before any adopt/skip decision:**

1. Query the Modrinth API for the project's versions and filter on
   `loaders contains neoforge` and `game_versions starts with 26.`
2. If it is not on Modrinth, check the GitHub repo's branches, tags, and `pushed_at` —
   Registrate's default branch is `26.1/dev` and would have been found in one call.
3. Only then record a status, with the version string that proves it.

Third-party "updated for 26.1.2" lists are not a source. One checked in this project
listed Botarium, AzureLib, Accessories, EMI, Lavender and Mekanism as 26.1.2-ready;
none of them have a 26.x build. The same list was right about Registrate, AMI and
Track API, which is exactly why each entry has to be checked individually rather than
the list accepted or dismissed as a whole.

## Cross-cutting registries (updated)

| System | Phase | Note |
|---|---|---|
| Reaction registry | v0.55 | every chemical process declared once: stoichiometry, ΔH, hazards → drives machines, M.D.A. solver, JEI pages (CraftingTree's sibling) |
| Physiology attachment | v0.25 | one per-player model: gas doses, N2 tissue load, gravity debt, macros — single save format, single medical UI |
| Hazard/instrument pairing | all | rule 7 enforcement checklist in every phase's DoD |
| Vision/overlay pipeline | v0.81 | one client render hook serving thermal/schlieren/gamma |

## Performance & risk additions

- Schematic GUIs and visor modes are client-only — budget: no per-frame world scans;
  they render from the same synced payloads the HUD uses (rate-limited).
- The reaction registry prevents the GregTech failure mode (a thousand hand-written
  machine recipes drifting out of balance): balance lives in data, tests audit
  energy/mass conservation across the whole registry.
- Physiology systems are the highest player-frustration risk → difficulty presets
  (v1.0) and gentle-by-default tuning; every debuff must state its cause and cure in
  the M.D.A. medical page (rule 7 applied to your own body).

---

## The magic tier's brief

The original Russian-language "Astra Incognita" GDD used to sit here, below the roadmap, with
nothing marking it as historical — and it contradicted the tier's actual design point for point
(aether as a stored resource, aspects, research points, golems, hallucination-based Warp).

It has moved to [design/astra-incognita-gdd.md](design/astra-incognita-gdd.md), marked superseded,
with a table of what was taken from it and what was refused.

**The design of record is [design/astra-core.md](design/astra-core.md)** (the core, the field, and
what magic actually is — supersedes `astra-incognita.md`'s own frame, 2026-08-21), elaborated by
[design/astra-systems.md](design/astra-systems.md), [design/astra-content.md](design/astra-content.md)
and [design/astra-phenomena.md](design/astra-phenomena.md) (the seven-layer system roster, the
populated content scale, and the spectacle layer — adopted 2026-08-30), plus
[design/astra-incognita.md](design/astra-incognita.md) (mechanisms, materials rule and presentation
program that survive the reframe) and [design/astra-research.md](design/astra-research.md) (the sky
realm of the Atlas — see [design/astra-atlas-scope.md](design/astra-atlas-scope.md) for how it
relates to astra's own content). Real, buildable leaf plans branch from these as they land:
[design/astra-field-live.md](design/astra-field-live.md),
[design/astra-extraction-loop.md](design/astra-extraction-loop.md) (built),
[design/astra-precipitation.md](design/astra-precipitation.md),
[design/astra-ritual-grammar.md](design/astra-ritual-grammar.md).
