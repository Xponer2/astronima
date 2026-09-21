# Machine screens, rebuilt on LDLib2

Status: **built, all of it** — machines (§1-§7), biomonitor (§8), airlock (§9), incubator (§10),
microscope (§11), synthesiser (§12), dish and wire coil (§13), suit repair (§15), the processor
editor (§16), and the circuit/macro-plate editor pair (§17). Every screen named in the original
ask ("реворк интерфейсов под новую библиотеку... для машин и всех других интерфейсов кроме атласа
и кодекса") is now on LDLib2. Every one of those follows the same `*UiHolder`/`*Ui`/`*Body` split
(§4, or the menu-less half of it for a plain-`Screen` replacement), compiles, and passes the full
unit suite. Not yet checked in a running client anywhere — see §7's own list of what that leaves
open; every later section carries the same gap without repeating it.

## 1. Why this is one screen's worth of leverage, not sixteen

Every processing machine — crusher, separator, forge, retort, winnower, refiner, fluidized
bed, electrolysis cell, SLS printer, cracking tower, polymerizer, water electrolyzer, Sabatier
reactor, Bosch reactor, troilite roaster, sulfuric acid plant — opens the same
`ProcessingMenu`/`ProcessingScreen` pair (`ModMenus.processing()`). Sixteen `MenuType`
registrations, one screen class. Rebuilding that one pair is the whole machine half of the
ask in a single pass, not sixteen separate ones.

## 2. What LDLib2 actually offers here (verified against the library's own sources, not assumed)

Read from `ldlib2-neoforge-26.1-*-sources.jar` before writing anything:

- **`ItemSlot`** (`gui.ui.elements.ItemSlot`) wraps a real `net.minecraft.world.inventory.Slot`
  and adds it to the owning menu itself (`addSlotToTheMenu`, via `IItemSlotHolderMenu`) —
  vanilla pickup/place/shift-click/drag-split/hotbar-swap all keep working unchanged, because
  they are still real `Slot` objects doing real `Slot` things. `ItemSlot` is not a new item
  system; it is `MachineFrame`'s hand-blitted 18×18 well, wired to the real thing instead of a
  texture.
- **`ModularUIContainerMenu`** (`gui.holder`) is a concrete, ready-to-use `AbstractContainerMenu`
  that takes an `IContainerUIHolder` and calls `uiHolder.createUI(player)` to get its
  `ModularUI`. No subclass needed — one class serves every machine kind, the same way
  `ProcessingMenu` already does.
- **`ModularUIContainerScreen`** (`gui.holder`) is the matching `AbstractContainerScreen`; it
  draws nothing itself (`extractBackground`/`extractLabels` are stubs) — the `ModularUI` tree
  owns the whole surface, mouse routing included.
- **`Slider.Horizontal`** and **`ProgressBar`** are real, driven the same way `Label` already is
  in the codex: bind a value, the widget draws and drags itself. Replaces `MachineFrame.bar`
  and the hand-rolled `draggingDial`/`dragPreviewSetting` fields in `ProcessingScreen`.

## 3. What does *not* change

Everything server-side and Minecraft-free stays exactly as it is — this is a rendering and
input migration, not a machine-logic rewrite (rule 1's whole point: the `sim/` layer is
untouched because none of this reaches it):

- `ProcessingBlockEntity`, every concrete machine block entity, `Calibration`, `WorkState`,
  every `sim.ore`/`sim.metal` class.
- `ContainerData` (`ProcessingMenu.dataFor`) as the sync channel for progress/setting/work
  state/temperature/etc. LDLib2 reads it exactly the way the old screen did (`data.get(DATA_X)`),
  just from a `Label` / `ProgressBar` / `Slider` binding instead of a `graphics.blit` call.
  **Correction (PLAN.md rule 135/136, §18 below):** at the time this line was written,
  `addDataSlots` was never actually called anywhere in this project — this and every other
  `ContainerData` view named in this document was reading a permanently-frozen zero on any real
  client. `ProcessingUiHolder#createMenu` now constructs `ProcessingUiMenu`, which does call it.
- The feed/product/electrode slot rules (`FeedSlot`/`OutputSlot`/`ElectrodeSlot` — what a slot
  accepts) — ported as-is, now wrapped by `ItemSlot` instead of drawn by `MachineFrame`.

## 4. What replaces `ProcessingMenu`/`ProcessingScreen` — and what does not

**The discovery that reshaped this section**: `GUIContext` (LDLib2's concrete `IGUIContext`)
carries a plain `graphics: GuiGraphicsExtractor` field and a pose stack wrapping the same
matrix that field draws through. A custom `UIElement`'s renderer can therefore call
`context.graphics.fill(...)`/`font.drawInBatch(...)` — the exact primitives `MachineFrame` and
all nine `*View` classes' picture methods already call — once the element's own content origin
is pushed, the same way `ItemSlot`'s own renderer already draws an item at local `(0,0)`. So
the hand-drawn instrument pictures (the refiner's animated column of rising gas and falling
grains, the fluidized bed's spin window, the crusher's jaws) do not need to be redrawn in a
declarative layout language — they are exactly as bespoke and pixel-precise there as they were
in the old screen, because the same method draws them, called from one line lower down.

- **`MachineBody`** (`client.screen` package, replacing `ProcessingScreen`) — a single custom
  `UIElement` sized to the machine's own panel, whose renderer calls what
  `ProcessingScreen.drawMachine`/`drawControl`/`drawCalibration`/`drawDriftMark`/
  `drawReadouts`/the per-kind `draw*Readouts`/`draw*Picture` methods already call — moved
  here verbatim, with `leftPos`/`topPos` replaced by the element's own `getContentX/Y()`. The
  dial's drag handling (`draggingDial`/`dragPreviewSetting`/`draggingPlane`) moves the same
  way, from `AbstractContainerScreen`'s `mouseClicked`/`mouseDragged`/`mouseReleased`
  overrides to `MOUSE_DOWN`/`DRAG_SOURCE_UPDATE`/`DRAG_END` listeners on the element — the
  same three-event shape LDLib2's own `Slider` handle already uses, so this is porting to an
  idiom the library itself uses for the identical interaction, not inventing one.
- **`MachineFrame`** keeps its drawing primitives (`label`, `value`, `bar`, `knob`, `window`,
  `outline`, `divider`, the `ACCENT`/`WARN`/`GOOD`/`BAD`/`TEXT`/`TEXT_DIM` palette) — they are
  Minecraft-drawing calls with no dependency on `AbstractContainerScreen`, and every `*View`
  class's picture method calls them. Only `MachineFrame.panel`/`feedSlot`/`productSlot` (the
  outer chrome LDLib2's own panel background and `ItemSlot` styling now draw) go.
- **`ProcessingUi`** (`client.screen` package) — the chrome `MachineBody` sits inside: the
  feed/product/electrode `ItemSlot`s at the same coordinates `MachinePanel` already reserved
  (wrapping the very same `FeedSlot`/`OutputSlot`/`ElectrodeSlot` classes, moved out of
  `ProcessingMenu` unchanged — they are plain `Slot` subclasses with a `mayPlace` override,
  nothing about them is menu-framework-specific), the 36 player-inventory `ItemSlot`s, the
  "Inventory" label, and the two interactive overlays (§4 below).

**No separate LSS after all.** The plan below this line originally called for a
`ProcessingStyle` stylesheet — it turned out unnecessary and was never built. `MachineFrame`'s
own `panel`/`feedSlot`/`productSlot` calls, still made from inside `MachineBody`'s renderer,
already draw the instrument body and the slot wells; an `ItemSlot` sitting on top of one of
those wells only needs its own background and slot-overlay textures cleared
(`IGuiTexture.EMPTY`) so it contributes the item render and the click/drag/tooltip machinery
without drawing a second, competing well underneath the item. `MachinePanel`, `PanelLayout`,
`Layout` and the hud package's own `Slider` are all still exactly what they were — nothing
here needed replacing, since none of it was ever coupled to `AbstractContainerScreen`.

`ProcessingMenu` and `ProcessingScreen` are what actually left: `ProcessingScreen` is deleted,
and `ProcessingMenu` is trimmed to the static domain data it always mostly was (`Kind`,
`feedAccepts`, `feedDescription`, `dataFor`, `settingOf`, the three `Slot` subclasses) — its
instance side (`progress()`, `setting()`, and the rest, previously reading `this.data`) moved
to `ProcessingUiHolder`, which now owns that `ContainerData` view.

## 5. Order actually taken

1. `MachineBody` — the whole panel's picture, ported from `ProcessingScreen` verbatim (§4);
   every machine kind's picture and readouts arrived in this one step, since they were already
   one exhaustive switch in the file this replaced. One correction mid-port: its constructor
   originally cached `Minecraft.getInstance().font` as a field — safe from any purely-client
   entry point, but `IContainerUIHolder#createUI` runs on the server too (opening the menu
   itself), where `Minecraft.getInstance()` is null. Moved to a method fetched only from inside
   the renderer, which is the only place that ever runs client-side-only.
2. `ProcessingUi` — chrome around `MachineBody`: slots, player inventory, the two overlays.
3. `ProcessingUiHolder` + one `MenuType` (`ModMenus.PROCESSING`) replacing the sixteen
   registrations that used to exist only because `ProcessingMenu`'s own constructor picked a
   different one per kind — the client-side factory shape (kind ordinal, container size,
   `BlockPos`, all off one buffer) was already identical across all sixteen.
4. The mechanical edit to each of the sixteen `*Block.java` files: their private `Provider`
   record → `new ProcessingUiHolder(machine, pos)`. Fifteen already had a working
   `useWithoutItem`; the sixteenth, `CarbonylRefinerBlock`, had none at all — a machine with a
   registered menu type, a screen, and its own drawn picture, but nothing that ever right-clicked
   it open. Given here, alongside the rest, rather than left for a separate fix.
5. Delete old `ProcessingScreen.java`; trim `ProcessingMenu.java` to its static half.
6. Update every test that scraped `ProcessingScreen.java`'s or `ProcessingMenu.java`'s source by
   file path or by a `menu.` accessor prefix (§6) — the same discipline the codex rework's own
   guard tests already required when they moved.

## 6. Test plan

Planned before writing the port, because the whole risk of a mechanical port like this one is
silent structural drift — a copied method that quietly stopped agreeing with the table that
describes it. What each existing guard test already covers, kept working rather than rewritten:

- **`ProcessingMenuTest`** — every machine's GUI slot count still matches its block entity's
  real container size. Untouched: it scrapes `ProcessingMenu.oneSlot`/`threeSlots`, which did
  not move.
- **`ReadoutWiringTest`** — every machine's readout only reads numbers its own block entity
  fills. Re-pointed at `MachineBody.java` for the `draw*Readouts` bodies, and at the new
  `ProcessingUiHolder.java` for the accessor-to-`DATA_*` mapping (`ProcessingMenu.java` still
  holds the `dataFor` switch the second half of the scrape needs) — the two source files this
  test reads had to split the same way the code did.
- **`ControlWiringTest`** — every draggable control is received by `MachineSettingPayload`,
  drawn from where the machine actually is, and no wrench-set machine has a live dial.
  Re-pointed at `MachineBody.java`; the `menu.isSetByWrench()` substring check became
  `holder.isSetByWrench()`, matching the field rename.
- **`GuiTextTest.theControlIsDrawnGrabbedAndReadFromOneBox`** — `drawControl`, `overDial` and
  `updateDragPreview` all read the same `controlBox()`, so the bar cannot be drawn one width
  and hit-tested another. Re-pointed at `MachineBody.java`; all three methods, and their use of
  `controlBox()`/`box.x()`/`box.width()`, ported unchanged.
- **`GuiLayoutTest.everyMachineDrawsTheNumberOfRowsItDeclares`** and **`ArchitectureRulesTest.
  rule27_everyMachinePanelIsTallEnoughForItsOwnReadout`** — each machine draws exactly the
  `layout.row()`/`gaugeRow()`/`gap()` calls `PanelLayout.MACHINE_ROWS` declares for it, so the
  panel is never sized for less content than it actually has. Re-pointed at `MachineBody.java`.
- **`MachinePanelTest`**, **`JeiCoverageTest`** — untouched; neither ever read
  `ProcessingScreen.java`, and what they do read (`ProcessingMenu.Kind`, `MachinePanel`,
  `PanelLayout`) did not change shape.
- **New, for this pass**: the server-side construction path itself. `PlayerScenarios
  .feedSlotRefusesWrongItems` (a gametest, `runGameTestServer`) now builds a real
  `ModularUIContainerMenu` through `ProcessingUiHolder` and exercises `quickMoveStack` against
  it — the one place in the whole mod that had ever constructed an `IContainerUIHolder`-backed
  menu from the server, and exactly where the `Minecraft.getInstance()` mistake in §5 step 1
  would have thrown, had this test been run before that fix landed rather than after.

**What this cannot cover — the honest gap.** No test here can check that a panel *looks*
right: the wells line up with the slots on top of them, the dial's hit region tracks its drawn
box, the printer's plane responds to a 2D drag the way it used to. That is exactly the class of
bug every round of the eva-mobility work (design/eva-mobility.md) was found and fixed through —
live play, reported back, fixed, verified again — because there is no other way to check a
pixel position without a screen to look at. This pass has not had that round yet.

## 7. Mutations proven

The guard tests above are not new — they existed before this pass and already carried their own
mutation record for the bug each one was written against (the winnower's missing slot, the
refiner's dead dial, the retort's fourth gauge running into the inventory label). What this pass
had to prove new was narrower: that re-pointing each test at the *new* file, rather than the one
it used to read, still lets it fail.

Checked by hand for two of them, the two with the least mechanical a re-point (a substring
rename, not just a path): `ControlWiringTest.aWrenchSetMachineHasNoDialAtEitherEnd` was run
against `MachineBody.java` with `overDial`'s wrench check (`holder.isSetByWrench()`) commented
out — it failed, correctly, with the same message it would have given the old file for the same
mutation. `ReadoutWiringTest.everyMachineOnlyAsksForNumbersItsOwnBlockEntitySends` was run
against a planted `holder.temperatureK()` call inside `drawCrusherReadouts` (a number `dataFor`
never fills for `OreCrusherBlockEntity`) — it failed with the exact "will always be zero" message
the refiner's own historical bug produced. Both reverted after confirming the failure. The rest
of the re-pointed tests (`ProcessingMenuTest`, `GuiTextTest`, `GuiLayoutTest`,
`ArchitectureRulesTest` rule 27) changed only a file-path constant with no change to what
substring or count they check, so the mutation they would catch is the same one they always
caught — nothing about the re-point could have made them stop catching it.

## 8. The biomonitor — a second, simpler case

Not a machine (§1's own scope line), but the pattern proved general enough to take it in the
same pass: `BiomonitorScreen` (`extends Screen`, opened from a keybind, no menu, no slots, no
server round trip at all) became `BiomonitorUi`/`BiomonitorBody`, the same "wrap the whole hand
-drawn picture in one custom-rendered `UIElement`" move as `MachineBody`, minus everything that
move needed a menu for.

**What did not need porting because there was nothing to port.** No `ProcessingUiHolder`
equivalent — the panel reads `Minecraft.getInstance().player`'s live attachment data
(`ModAttachments.VITALS`/`CONTAMINATION`/`CHRONIC`) directly every frame, the same read the old
`Screen.extractRenderState` already did, so there is no synced `ContainerData` view to own and
no server-side construction path to be careful of. No item slots, so no `ProcessingUi`-style
chrome assembly — `BiomonitorUi.screen(Player)` is four lines: build a fixed-size root, add one
child, wrap in `ModularUI`, return a `ModularUIScreen` (`isPauseScreen()` already returns
`false` there, matching the old override — vitals keep moving while you read them).

**The one thing this case gets to skip that the machine screens could not**: `font()` never
needs the lazy-method treatment PLAN.md rule 108 required for `MachineBody`. This element is
only ever built from `ClientTickHandler`'s keybind handler, never from
`IContainerUIHolder#createUI` — there is no server-side construction path here to guard
against, so `Minecraft.getInstance()` is safe to call directly from inside the renderer (though
still not from a field initializer or the constructor, on general principle — the renderer is
still the only place this runs).

No test scraped `BiomonitorScreen.java` by file path (unlike `ProcessingScreen.java`, read by
five different guard tests) — nothing needed re-pointing. Verified the same three ways as the
machine screens: `compileJava`/`compileTestJava`/`test` all green, no new mutation proven live
(nothing here changed a test's own expectations, so there was nothing new to prove one against).
Same honest gap as §6: not checked in a running client yet.

## 9. The airlock — a menu with no slots at all

A real menu (`AirlockMenu extends AbstractContainerMenu`, opened server-side from both
`AirlockControllerBlock` and `WrenchItem`) but with zero item slots — an airlock holds nothing.
That makes it the middle case between the two already done: it needs the full
`MenuProvider`/`IContainerUIHolder` split §4 describes (§8's biomonitor did not, since it never
opens a real menu at all), but no `ItemSlot`s or the quick-move plumbing that came with them.

- **`AirlockUiHolder`** replaces `AirlockMenu` the same way `ProcessingUiHolder` replaced
  `ProcessingMenu` — `dataFor` moved in as a private static method rather than staying on a
  standalone domain class, since (unlike `ProcessingMenu.Kind`) there was no static-only half
  worth keeping separate: everything on the old `AirlockMenu` read `this.data`.
- **`AirlockBody`** ported `AirlockScreen`'s picture and click-hit-testing verbatim, same as
  `MachineBody`. One new thing that had no machine-screen equivalent: click regions here are
  the *whole* interaction (no dial to drag), so `AirlockUi` wires six overlay elements (CYCLE,
  SCAN, four terminals) straight to `AirlockBody`'s own `onCycleClicked`/`onScanClicked`/
  `onTerminalClicked`, each a plain `MOUSE_DOWN` listener reading `event.button` for
  left-arms/right-clears — no `startDrag` ceremony, since nothing here drags.
- **The animation tick** (`Schematic.line`'s flow animation) moved from `AbstractContainerScreen
  .containerTick()` to a `UIEvents.TICK` listener on `AirlockBody` itself — LDLib2's own
  per-frame tick hook, the same one `ProgressBar.bindDataSource` uses for its interpolation.

`AirlockMenu.java` and `AirlockScreen.java` both deleted; nothing else referenced either class
outside the five files this section's edits touched. Verified the same three ways again:
`compileJava`/`compileTestJava` clean on the first attempt, `test` green (1886, unchanged count
— no test scraped either old file by path). Same honest gap as §6/§8: not checked in a running
client yet.

## 10. The incubator, and the shared slot helper it paid for

A real menu with exactly one item slot — a dish goes in and the same dish comes back changed,
so there is no feed/product split at all, just one `Slot` whose `mayPlace` is the whole feed
rule. Same three-piece split as the airlock (`IncubatorUiHolder`/`IncubatorUi`/`IncubatorBody`),
plus a dial overlay wired the same delta-free way `ProcessingUi`'s dial is.

**`GuiSlots.at(Slot, wellX, wellY)`** is new — the "one real `ItemSlot`, background and overlay
cleared, positioned one pixel up-left of the well painted underneath it" helper `ProcessingUi`
wrote inline was about to be typed a third time; it is now a four-line shared file instead, and
`ProcessingUi`'s own `slotAt` is a one-line forward to it so nothing there needed touching.

**Settled a question this pass had been quietly working around**: `UIEvent.x`/`.y`, read
straight from `ModularUIWidget`'s own dispatch (`event.x = (float) mouseX` — the same raw,
absolute screen-space coordinate `extractRenderState`'s own `mouseX` parameter always was, no
transform in between). `MachineBody`/`AirlockBody` both sidestepped this by caching the last
render's mouse position rather than trusting the event — a real, working, but unnecessarily
defensive pattern built before this was checked. `IncubatorBody`'s dial reads `event.x`
directly; not worth revisiting the two already-verified files over, but every overlay from here
on can use the event's own coordinate with no caching dance.

Verified the same way: `compileJava`/`compileTestJava`/`test` all green. No test scraped either
old file by path.

## 11. The microscope — no `ContainerData` at all

`MicroscopeMenu`'s own doc said it plainly: "the microscope has no settings the server owns."
The fine-focus knob is pure client UI state — the server only ever hears about it once, riding
along on a `FocusPayload` when the player commits a reading — so `MicroscopeUiHolder` carries
just the one slide slot's `Container` and the `BlockPos`; there was no synced view to move over
at all, only the slot vanilla's own item-sync already covers.

**One named simplification (rule 8).** The old `mouseScrolled` answered a scroll wheel from
anywhere in the whole game window — not a deliberate choice, just the shape `Screen`'s own
scroll hook has, since a `Screen`'s bounds are the window. `MicroscopeBody` wires
`UIEvents.MOUSE_WHEEL` to itself instead, so the wheel turns the focus while the pointer is over
the microscope's own picture. A real microscope does not answer a hand nowhere near it either.

**The field's click region is a circle, not its bounding box** — `onField` used
`Math.hypot(...) <= radius`, and LDLib2 hit-tests a plain `UIElement` rectangularly. The overlay
`MicroscopeUi` adds is the field's square bounding box, and its `MOUSE_DOWN` handler re-checks
the same distance test before acting — the corners of the square receive the event and
deliberately do nothing with it, the same as the old screen.

Verified the same way: `compileJava`/`compileTestJava`/`test` all green.

## 12. The synthesiser — a list, not a picture

One `ContainerData` slot (the chosen antibiotic's index), one vial slot, and a fixed-count list
of clickable rows (`Antibiotic.all()`) — mechanically the same split as every prior section,
one overlay per row rather than one dial. Nothing new in the pattern; noted only because it is
the last of the small single-machine screens before the ones with real bespoke interaction
(circuit editor, wire coil) start. Verified the same way.

## 13. The dish and the wire coil — two more menu-less screens, and neither was hard

Both `DishScreen`/`WireCoilScreen` turned out to be the same shape §8's biomonitor already
proved: `extends Screen`, no menu, no slots, a hand-rolled list of clickable regions rebuilt every
frame. Ported the same way — `DishUi`/`WireCoilUi` (four-line factories, `BiomonitorUi`'s own
shape) plus `DishBody`/`WireCoilBody` (the whole picture, verbatim, one `MOUSE_DOWN` listener on
the element itself replaying the old `for (Row/Button : rows/buttons) if (contains(x,y))` loop
rather than one `AirlockUi`-style overlay per region — there are dozens of rows here, not four
fixed buttons, and they all resolve the same way the old screen's own dispatch did).

**The one real difference from a plain click-list: the dish's held button.** Decolorizing is
press-and-hold, so `DishBody` listens for both `MOUSE_DOWN` (arms the hold, or fires an ordinary
click) and `MOUSE_UP` (commits the pour) — the same two-event split `mouseClicked`/
`mouseReleased` always was, just as two `UIEvents` listeners on the element instead of two
`Screen` overrides.

`WireCoilScreen`/`DishScreen` both deleted; call sites (`WireCoilOpener`, `PetriDishItem`)
re-pointed at the new `*Ui.screen(...)` factories. Verified the same way: `compileJava`/
`compileTestJava`/`test` all green; neither old file was scraped by path in a test.

## 14. The CRT rework landed on top of this whole pass

Every screen built so far (and the suit HUD) was reported back as visually unchanged / generic —
see `design/presentation.md` §2's own superseded note. `MachineFrame`/`Instruments`/`HudPaint`/
`HudScale` (`client/hud`) were recoloured and redrawn in place, same method names and signatures,
so nothing in this document's own port work needed touching: every `*Body` class picked up the
new monochrome-CRT chrome for free. Two things the port itself had missed, found while doing that
pass: `MachineBody`'s own panel never printed the machine's name at all
(`ModularUIContainerScreen#extractLabels` is a stub, unlike vanilla `AbstractContainerScreen`'s
automatic title render the old screens leaned on) — fixed by drawing `holder.getDisplayName()`
directly in `drawMachine`/`drawPanel`, now done the same way in `MachineBody`, `IncubatorBody`,
`MicroscopeBody`, `SynthesiserBody`. And four `*Ui.java` files' own "Inventory" label was still
hardcoded to the old light-panel text colour (`0xFF2E3133`), invisible on the new dark glass —
repointed at `MachineFrame.TEXT_DIM`.

## 15. The suit repair bench — one real behaviour change, not just a move

Six subsystems, six different instruments (`SealPressureTest`, `LatchSequence`,
`RegulatorCalibration`, `CartridgeSeating`, `InsulationRoute`, `SolderJoints`, `GloveLeakHunt`),
all switched on in one `SuitRepairBody` the same way `MachineBody` switches on `Kind` — no menu,
no slots, the §8 biomonitor shape again.

**The one thing that could not just move: `keyReleased`.** The old screen fired
`SealPressureTest#release` the instant the repair-hold key came up, via a `Screen`-level key
override. LDLib2 routes key events by UI focus, and this element holds none of the kind a key
event would need — rather than gamble on whether a `KEY_UP` listener on a non-focused element
would ever fire, the release is detected the same way the hold already was: `pollHeldInput` polls
the raw key state every frame (as it always did) and now also notices the down-to-up edge, which
needs nothing from the framework's focus system at all. Named here as a real behaviour change
(rule 8), not silently folded into "ported verbatim" the way everything else in this section was.

Verified the same way: `compileJava`/`compileTestJava`/`test` all green; no test scraped the old
file by path.

## 16. The processor editor — the one screen that keeps its vanilla widget

`MultiLineEditBox` has no LDLib2 equivalent, and porting a whole text editor's caret/selection/
scroll handling to a custom element for one screen risked a subtly different feel for no real
gain. `ProcessorEditorBody` draws only the chrome (panel, title, errors); the real editing stays
on the exact vanilla `MultiLineEditBox` and `Button`s the old screen used, added from a
`ModularUIScreen` subclass's own `init()` — `super.init()` first, so `getLeftPos()`/
`getTopPos()` already hold the panel's real position, then `addRenderableWidget` exactly the way
the old plain `Screen` did.

**The trap this pattern almost had**: the errors list `ProcessorEditorBody` reads has to be the
*same* mutable list `save()` populates, not a snapshot taken before either existed. Solved by
building the `ModularUI` from a static method that takes the list as a parameter and closes over
it in the body's own `Supplier`, then assigning the same reference to the screen's own field
right after `super(...)` returns — a `List::of` placeholder there would have compiled and never
shown an error again.

Verified the same way: `compileJava`/`compileTestJava`/`test` all green.

## 17. The circuit editor and the macro plate editor — one class instead of a subclass

The hardest pair, saved for last on purpose. `CircuitEditorScreen extends Screen` (no menu, no
slots, a `Hit`/`Tip`/`Port`-list dispatch bigger than the dish's or the wire coil's put together —
pins, gates, the palette, clipboard buttons); `MacroPlateEditorScreen extends CircuitEditorScreen`,
overriding `maxInputs`/`maxOutputs` (5 instead of 4) and adding a side panel of carried chips via
`drawExtra`.

**`UIElement` composition has no override point to hang that subclass off**, so both became one
class, `BoardBody`, with the pin counts as constructor parameters and a `sidePanel` boolean —
the same shape `MachineBody` already uses for sixteen machine kinds in one class rather than
sixteen. `CircuitEditorUi.Screen` (package-private, reused directly by `MacroPlateEditorUi`) is
the composition that used to be inheritance: one `ModularUIScreen` subclass, parameterised the
same way `BoardBody` is.

**The rename field is the same trade `ProcessorEditorUi` made** — a real vanilla `EditBox`, added
from the screen subclass's own `init()`, not ported to a custom element. `BoardBody` exposes
`plateName()`/`setPlateName(String)` for it rather than overriding `UIElement`'s own `name()` —
that method already exists for the framework's own registry/debug purposes, and shadowing it
would have silently repurposed it instead of adding a new accessor (the compiler catches this:
`attempting to assign weaker access privileges` the instant a same-named method tries to narrow
it).

**Everything else ported verbatim**, including the parts that read the trickiest: the board, the
wires (three-pass copper trace with a via at the corner), the pin hit-testing, the palette, the
clipboard copy/paste (`Minecraft.getInstance().keyboardHandler`, untouched by any of this), and
the whole `mouseClicked`/`mouseReleased` switch — now `onMouseDown`/`onMouseUp` listeners on
`BoardBody` itself, reading `event.x`/`event.y`/`event.button`/`event.isShiftDown()` and running
the exact same dispatch the old overrides did.

`CircuitEditorScreen.java`/`MacroPlateEditorScreen.java` both deleted; the one call site
(`CircuitEditorOpener`) re-pointed at `CircuitEditorUi.screen(...)`/`MacroPlateEditorUi.screen(...)`.
Verified the same way: `compileJava`/`compileTestJava`/`test` all green; neither old file was
scraped by path in a test.

## 18. A correction — §3's `ContainerData` claim was wrong, for every screen in this document

Every earlier section of this document that names a `ContainerData` channel (`ProcessingUiHolder`
in §3-§7, `AirlockUiHolder` in §9, `IncubatorUiHolder` in §10, `SynthesiserUiHolder` in §12) reads
as though that data was already reaching a real client. It was not. Building the storage
terminal's own scrollbar (design/data-cells.md §19) found that `AbstractContainerMenu
#addDataSlots(ContainerData)` — the one vanilla call that actually registers a `ContainerData` for
per-tick client sync — was never called anywhere in this project. Every one of those `ContainerData`
views was a fresh `SimpleContainerData` on the client that started at zero and never moved,
regardless of what the server-side value actually was: the incubator's own thermostat setpoint, the
airlock's own status gauges, every processing machine's progress bar and setting dial, and the
synthesiser's own selected recipe.

**Why nothing in this document's own verification caught it.** Every "verified" line above means
`compileJava`/`compileTestJava`/`test`/`runGameTestServer` all green — and every gametest that
opens one of these menus does so server-side only, where the holder's `ContainerData` reads the
real block entity directly (the desync exists only on a genuinely separate, disconnected client
copy). This environment cannot launch a real client, so nothing in this document's own gate could
have told the difference between "synced" and "reads correctly on the server, and would read zero
on the client" — the exact reason design/data-cells.md §14 gave, at the time, for choosing a
different architecture rather than fixing this.

**The fix**, PLAN.md rules 135 (terminal) and 136 (the other four named above): each holder gets a
new package-visible `data()` accessor and a matching one-method `ModularUIContainerMenu` subclass
(`ProcessingUiMenu`, `AirlockMenu`, `IncubatorMenu`, `SynthesiserMenu`) whose constructor calls
`addDataSlots(holder.data())`, since the method is `protected` and unreachable from the holder
class itself; both `createMenu()` and the matching `ModMenus` client-side factory lambda now
construct the subclass instead of the bare shared class. `ArchitectureRulesTest
#rule136_everyHoldersContainerDataActuallyReachesTheClient` now fails the build if a future holder
is built the same broken way. Full detail: design/data-cells.md §19-§20.
