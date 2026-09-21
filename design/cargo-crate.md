# Plan — The Cargo Crate

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–20 — rather than recalling them.

Status: **built.** See §5.

---

## 0. Why, and why it is not a chest

PLAN v0.3 has carried one line about it for a long time:

> *"Cargo crate (deferred from bootstrap) ships here with the GUI kit."*

The reason it was deferred from the bootstrap, and the reason it can no longer be deferred,
are the same fact: **this mod removed wood.** v0.2.0's "no-wood stations" is in the tier's
definition of done, and an asteroid has no trees. A vanilla chest needs planks, a barrel needs
planks, and neither appears anywhere in `CraftingTree`. So the player currently has **no
storage block at all** — every item they own lives in their inventory or on the floor.

That is the gap. It is not a convenience.

### What makes it this mod's crate rather than a reskinned chest (rule 8)

The honest answer is not an invented extra mechanic. It is a property this world already
cares about and a chest does not have:

**A crate is a full cube, so it seals.** `AirBlockKinds` classifies by collision shape — a
full collision cube is airtight, anything partial leaks. A chest is 14/16 of a block, so a
chest set into a habitat wall is a **hole in the hull**. A crate is not, so storage can be
part of the structure: a wall of crates is a wall.

That is a small rule with a real consequence in a game about sealed rooms, it costs no new
system, and it is the difference between "storage" and "storage you can build with".

**What would make this lazy:** more slots than a chest, or a second tier of crate, or a
"compressed" variant. None of those is a different verb — they are the same verb with a
bigger number, which is exactly what rule 8 refuses. The crate holds what a chest holds and
differs in where it can go.

## 1. Decomposition

```
G1  The container      slots, contents, and never eating an item
G2  The seal           a full cube, so a wall of crates is a wall
G3  The screen         vanilla's chest screen, deliberately
G4  Craft & teach      recipe from hull plate, reachability, JEI
G5  Verification
```

### G1 · The container

| | |
|---|---|
| **Does what** | Holds 27 stacks and keeps them through a save, a reload and being broken |
| **Player does** | Right-clicks it; puts things in; breaks it and picks the crate back up |
| **Player sees** | The chest screen they already know, with the crate's own name on it |
| **Learns it how** | It is a box. There is nothing to learn, and that is correct for the one block in the mod whose job is to be unsurprising |
| **Fails how** | The failure that matters is *eating items*. Breaking a full crate must drop everything, exactly as every machine here already does |
| **Proven how** | Gametest: fill it, break it, count what dropped. And a save round-trip, because contents are real state |

### G2 · The seal

| | |
|---|---|
| **Does what** | Reads as `SEALED` to the room scan, because it is a full collision cube |
| **Player does** | Builds a store room and finds the wall of crates holds pressure |
| **Player sees** | The room stays sealed on the analyzer; no leak to hunt for |
| **Learns it how** | By contrast, if they ever get a chest: the same wall with a chest in it leaks |
| **Fails how** | If the model were inset or the collision shape shrunk for looks, the crate would silently become a hole in the hull — invisible until a habitat would not hold pressure |
| **Proven how** | Gametest: a box whose wall includes a crate reads sealed and holds gas |

**This is the one that needs a test rather than a look.** Rule 15: the failure is geometric
and invisible — a crate with a 15/16 collision box looks identical and vents your habitat.

### G3 · The screen

Vanilla's chest screen, through a plain `ChestMenu`. Deliberately not a new
`ProcessingScreen` variant: the P&ID kit exists for machines with internal process state
(PLAN §0.5.1), and a crate has none. Using the screen every player already knows is the right
answer for the one block here that should be boring — and it adds no new client code, which
is the code rule 4 cannot gate.

## 2. Test plan (rule 12 — written first)

| Enumerate | Rows |
|---|---|
| **Variants** | empty; partly full; every slot full; broken while full; in a wall; free-standing |
| **Player behaviours** | stores things and comes back for them; breaks it without emptying it first; builds it into the hull to save space; stacks them into a wall |
| **World events** | save/reload with contents; the room around it re-scanned after it is placed |
| **Expected** | contents survive a reload; breaking drops every stack; a wall containing a crate holds pressure |

**The row that matters most:** *a crate in a habitat wall does not leak.* It is the only thing
that makes this block different from a box, and its failure is invisible.

**The second:** *breaking a full crate drops everything.* This mod has a standing rule that
nothing eats a player's items, and storage is where that would hurt most.

**Deliberately not covered:** hoppers into and out of it. The crate implements plain
`Container` rather than `WorldlyContainer`, so vanilla's hopper rules apply unchanged and
there is nothing of ours to get wrong — unlike the machines, whose slot roles needed
`WorldlyContainer` and a test after hoppers were found feeding and then stealing from the same
slot.

**Mutations planned:** make the model inset by a pixel → the seal test goes red; skip the
drop-on-break → the drop test goes red.

## 5. Built, and the two things the mutations found

**The seal test was vacuous at first.** It asserted `reading.sealed()`, and a crate with an
inset collision box still reported sealed — because `LEAKY` does not un-seal a room. It
*bounds* the room and opens a gas path to whatever is on the other side. Only `UNBOUNDED`
un-seals. So the assertion was on the wrong thing, and the mutation proved it by surviving.

Restaged as what a player would actually notice: **two habitats sharing a wall, with the
crate set into it.** Charge one, leave the other empty, and the empty one must stay empty. A
crate inset by a single pixel bleeds 4.6 kPa next door within two seconds — *"my store
room's air is going into the corridor"* — and that is a thing you can see and a thing the
test can see. Mutation-verified.

**The drop-on-break override was dead code.** The second mutation removed it and nothing
failed. Checking the source rather than guessing: `BlockEntity.preRemoveSideEffects` drops
the contents of **any** block entity that is a `Container`, and it runs *before* the block's
own removal hook — by which point the block entity has already been detached, so a block-side
override finds nothing and does nothing. The override is gone; the behaviour is still
guarded, because it is what a player would notice.

**The save round-trip is covered too** — `scenario_a_crates_contents_survive_a_reload`,
which checks the *last* slot as well as the first, because an off-by-one in the container
size loses exactly that one and nothing else and stays invisible until somebody fills a
crate to the end. Mutation-verified by writing nothing.

**Followed up, and done.** All five machines carried the same override and none of them ran
either. They are gone, and the guarantee is now real rather than assumed:
`scenario_breaking_a_full_machine_drops_everything` fills every block in the mod that holds
items, breaks them all, and counts what came back. One mutation proves both halves at once —
override `preRemoveSideEffects` to do nothing and the test goes red, which says the test bites
*and* that the block-side hooks were never what made it pass.

That scenario also cost this project PLAN rule 21: laid out five blocks apart it ran outside
its own test area, the next test's setup overwrote the far machines, and the failure read as
"two specific machines eat items" for an hour.

## 6. Deliberate simplifications, named

- **It holds no atmosphere of its own.** A sealed crate in vacuum is just a box in vacuum;
  nothing in the game yet cares whether an item has been exposed, so giving the crate an
  internal atmosphere would be modelling a consequence that does not exist.
