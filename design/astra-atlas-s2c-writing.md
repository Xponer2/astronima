# Sub-leaf plan — S2c: the writing

Status: **sub-leaf plan, written before code — and most of it is not code at all.** Four sub-leaves,
split by branch. Each is a session's work on its own.

Parent: [astra-atlas-s2-entry.md](astra-atlas-s2-entry.md) §4.3. Grandparent:
[astra-atlas.md](astra-atlas.md) §S2, §7.3.

Hard dependency: **[astra-atlas-s2-entry.md](astra-atlas-s2-entry.md) §4.4 (S2d, the coverage
guard) lands before a single word is written.** The point of writing the guard first is that an
unwritten entry is then a red build rather than a thing discovered in play for the fourth time.

---

## 1. Why the writing is its own plan

[astra-atlas.md](astra-atlas.md) §7.3 chose four branches built from data the mod already has — the
sky, the lines, the claims, the instruments. Counted against the real registries:

| Branch | Entries | Where the roster comes from |
|---|---|---|
| **The Sky** | 5 named objects, + the Sun, + the Moon, + 6 scheduled event kinds | `NamedSkyObjects.ALL`; `SupernovaSchedule`, `CometSchedule`, `PassingBodySchedule`, `OccultationSchedule`, `FlareSchedule`, `ImpactSchedule` |
| **The Lines** | 8 | `SpectralLine`: H-α 656.3, Na D₁ 589.6, Na D₂ 589.0, Ca H 396.8, Ca K 393.4, He I 587.6, Fe I 527.0, [O III] 500.7 |
| **Understanding** | 2 now, 3 designed | `Claims.ALL` + [astra-research.md](astra-research.md) §3.3's third claim |
| **Instruments** | telescope, spectrograph, spectral plate, coherence meter, celestial atlas, filter tokens, the lens tiers S3d-3 adds | `ModItems` |

≈ 25–30 entries. In English and Russian. That is not a subsection of a code plan; it is the largest
single body of work under [astra-atlas.md](astra-atlas.md), and pretending otherwise is how it would
get half-done and shipped as headings with one sentence under each.

## 2. The writing rules, which are not negotiable

These come from the tier's own standing instructions and from what this project has already learned.
They apply to every entry in every sub-leaf.

1. **No undefined jargon.** *"Vacuum", "spectral line", "forbidden line", "surface brightness",
   "continuum", "narrowband"* — if the real term is the right word, the very next clause says what
   it means in ordinary language, **in the entry itself**, not deferred to another page the reader
   would have to already know to open. ([astra-research.md](astra-research.md) §6a.4.)
2. **Real science, and real history.** Helium was found in the Sun in 1868. Nebulium was a new
   element for sixty years and was oxygen in a vacuum nobody could make. These are not flavour text;
   they are what makes the entry worth reading, and the mod's own audience is here for exactly this.
3. **Never restate the model in prose.** Wavelengths, line lists, temperatures, lens tiers,
   requirements, unlocks — all of it is generated (S2's §3.1). Writing a number into prose creates a
   second copy that will drift, which is rule 46, and S2d's guard fails on it for the unlock ids
   specifically.
4. **Never duplicate an existing page.** `codex/spectroscopy/lines.md` already explains dispersion,
   emission and absorption, and the [O III] story, well. The Lines entries **link or lift**, and the
   guard for that is human review, not a scan — say so.
5. **Say what the player does next.** Subnautica's databank shape, which the parent already adopted:
   a title, one clear image, short body, and a reason to act.
6. **The Russian is a translation, not a second draft.** `LanguageTest` already proves the RU lang
   file has no strings copied across untranslated; `CodexTest.everyTranslationBelongsToAPage` and
   `theRussianBookHasNoDeadLinks` already cover the book. Atlas pages inherit both.

## 3. The refusal

The lazy version of this sub-leaf is **a paragraph per entry** — one sentence of what it is, one of
what to do, done in an afternoon, twenty-five files, guard green. It would pass S2d completely.

It is also exactly what round 3 rejected: *"куча информации"* is not "some information". An entry
that a player reads once and never returns to has failed even if every gate is green — and this is
the fourth time this document family has had to write that sentence.

**The test that this stayed honest** is not a guard. It is that each entry answers, in prose, at
least one question the player did not know they had: why a compact elliptical has no hydrogen line
to show; why the same red appears in every nebula photograph ever taken; why you cannot see [O III]
in a lit room; why a bigger lens is not a bigger picture but a *fainter* one made visible.

## 4. The four sub-leaves

### 4.1 S2c-1 — The Sky

The five objects, plus the Sun, the Moon, and the six scheduled events.

| | |
|---|---|
| **Does what** | Gives every thing in the sky a page that says what it really is, what makes it different from its neighbours, and what the player should do about it |
| **Player does what** | Opens an object before capturing it and learns what they are looking for; opens it after identifying it and learns what they found |
| **Player sees what** | S1b's depiction at header size, prose, and a `:::locked` section that only opens once they have identified it — the reward for the decode verb being real information, not a tick |
| **Learns it how** | The page. And the contrast between neighbouring pages: M31's and M32's entries sit beside each other and say different things about the same-looking objects, which is the claim `METAL_ASSAY` will later ask them to make |
| **Fails how** | An entry for an object the player cannot yet reach still opens and still says what instrument would reach it (round 2's fix, and it must survive into the content, not just the click) |
| **Proven how** | S2d covers existence, translation, links and length. **Nothing covers quality** — §6 |

**The six scheduled events are the interesting half of this sub-leaf**, and they are the reason it
is not simply "five object pages". All six live in `sim/sky/` — `SupernovaSchedule`, `CometSchedule`,
`PassingBodySchedule`, `OccultationSchedule`, `FlareSchedule`, `ImpactSchedule`.

**Checked directly, because an earlier draft of this document got it wrong.** All six *are* drawn:
`AsteroidSkyRenderer` collects the supernova, comet and passing body as quads, reads
`OccultationSchedule` for its transit sweep, and folds `FlareSchedule` into the sun's flare
intensity; `ImpactSchedule` drives `ImpactFlashEvents` and a registered particle. So it is **not**
true that they have no consumer — they are all rendered.

What none of them has is a consumer that makes the player *care*, which is the narrower thing
[astra-research.md](astra-research.md) §2's fourth bullet actually said. Nothing records that you
witnessed one. Nothing tells you one is coming, or that you missed it, or that it will not be back.
A supernova can fire in a sky nobody was looking at and leave no trace that it happened. An entry
that says what a comet is, that one is due, and that this is the only one this world will get, is
the cheapest possible way to make six already-built systems matter.

### 4.2 S2c-2 — Understanding (the claims, and one text per stage)

| | |
|---|---|
| **Does what** | Tells each claim's real discovery as history, and writes **one prose block per stage**, so the entry's text changes as the player progresses |
| **Player does what** | Reads why anyone cared that two nebulae share a line; completes a stage; **the page says something new** |
| **Player sees what** | Stage 1's text while on stage 1. Struck-through completed stages above it. The requirement rows. What it will open |
| **Learns it how** | The history is the teaching. "The same elements are everywhere" is not a game objective; it is how we learned the universe has one chemistry, and the entry should make that land |
| **Fails how** | A claim with no stage text for its current stage renders a named gap, loudly — not a blank column |
| **Proven how** | S2d gains one assertion here: **every stage of every claim has its own text block**, EN and RU. Mutation: delete stage 2's text and confirm red |

Per-stage text is the single most Thaumcraft-shaped thing in this whole plan (§2.1 of the umbrella:
`stages[].text` is *required* in Azanor's own schema), and it is also the thing most likely to be
quietly skipped by writing one page and calling every stage done. The guard above exists for that.

**Addenda.** [astra-research.md](astra-research.md) §3.3's third claim — the negative result, the
one the parent calls the design's best moment — is not buildable yet (§3.3.1: it needs a
lab-replication apparatus that does not exist). Its *entry* can still be written, as a `:::locked`
addendum on the [O III] line page and on the claims branch: **the story of nebulium is worth reading
whether or not the mechanic exists**, and writing it now is not a promise of a mechanic — it is the
history, which is true regardless. Do not write an entry for the unbuilt claim itself; that would be
exactly the "design doc describing code that does not exist" failure.

### 4.3 S2c-3 — The Lines

Eight entries, one per `SpectralLine`.

| | |
|---|---|
| **Does what** | Makes each real wavelength a thing the player knows by name, with its own colour, its own history, and its own filter token |
| **Player does what** | Opens a line entry while deciding which filter to grind; reads why this one matters |
| **Player sees what** | The line's **real** colour, derived through `WavelengthColor` — H-α is red because H-α *is* red, and the swatch is computed, never chosen. Which objects in their catalogue show it, and which of those they have identified. The token's recipe |
| **Learns it how** | The decode verb already teaches the player to hunt a peak; this teaches them *which* peak is worth hunting and why anyone ever cared |
| **Fails how** | A line no catalogued object shows renders "nothing you can observe shows this yet" rather than an empty list. `FORBIDDEN_OIII` is the live case — it is on Orion and Helix, but the sodium doublet's two halves are a better example of a pair that needs explaining rather than listing |
| **Proven how** | S2d; plus the colour swatch is generated, so `CodexPortTest`'s existing `_wavelength_rgb` agreement already covers it — no new guard, which is the point of deriving rather than choosing |

**The sodium doublet is a real content problem worth naming here**: `SODIUM_D1` (589.6) and
`SODIUM_D2` (589.0) sit 0.6 nm apart, and [astra-research-m4b.md](astra-research-m4b.md) §3 already
records that this is closer than double the decode verb's ±1.5 nm match tolerance — so the two are
not currently distinguishable in play. **Their entries must not pretend otherwise.** Two entries that
honestly say "these two are so close together that this instrument cannot separate them, and here is
why a real spectroscope can" is better content than two entries that quietly imply a distinction the
game does not make.

### 4.4 S2c-4 — Instruments

| | |
|---|---|
| **Does what** | One entry per instrument: what it does, what it cannot do, its recipe, and what unlocked it |
| **Player does what** | Reads what a narrowband filter is *for* before deciding to grind one |
| **Player sees what** | A real recipe widget (the existing block, reading `CraftingTree`), and — for the lens tiers S3d-3 adds — which objects each tier can actually reach |
| **Learns it how** | The lens entries carry the tier's best real lesson: a bigger aperture is not magnification, it is **light**, and a faint object is not hidden, it is genuinely below what a small lens can gather ([astra-research.md](astra-research.md) §2b) |
| **Fails how** | An instrument with no recipe yet (the Celestial Atlas itself — `JeiCoverageTest.DELIBERATELY_BARE`, no recipe, no loot table, by design) must say **"there is no known way to make one"** and mean it, rather than showing an empty grid that reads as a bug |
| **Proven how** | S2d; plus the recipe block already fails visibly on an unknown item |

## 5. Test plan (rule 12)

The mechanical rows are S2d's and are not restated. What is specific to the writing:

**Variants.** An entry with no locked section; with one; with a locked section that is the entire
body. A stage with text; a stage without (must fail). An entry whose RU is longer than its EN and
crosses the column budget. An entry linking to a page in the other book's section. A line no object
shows. An instrument with no recipe. An event entry for a schedule that has never fired in this
world.

**Player behaviours.** Reads an object entry before capture, then again after identification — the
two must differ, or the `:::locked` section was decorative. Switches language mid-session (F3+T
reloads the book; `CodexLoader` picks the suffix from the language manager, so this genuinely works
and should be checked rather than assumed). Follows every link out of every atlas entry looking for
a dead one (`CodexTest.noGuidePointsAtAPageThatIsNotThere` already walks this; atlas pages join that
walk for free — which is the payoff of §2's decision).

**World events.** A resource pack overriding one page. A claim advancing while its entry is open. A
save from before these pages existed.

**Mutations that must be seen to fail:**

- Delete a stage's text block → S2c-2's per-stage assertion red.
- Delete one `.ru.md` → `CodexTest`'s existing translation guard red (confirm it actually covers
  atlas pages, rather than assuming the existing test's scope reaches them — **check, do not
  assume**; that assumption is exactly the shape of round 2's error).
- Write a wavelength number into prose → rule 46 has no automated catch here, and **the plan says so
  rather than inventing a guard that would be satisfied by prose** (rule 33). It is a review item.

**Deliberately uncovered:** the quality of every sentence. §6.

## 6. What no gate here can prove

Everything that matters about this sub-leaf. A guard proves an entry exists, is translated, is
non-empty, links nowhere broken, and fits its column. Whether it is *"куча информации что и зачем"*
or twenty-five stubs that pass a length check is a judgement only a reader can make.

The honest close for each sub-leaf is the user reading three entries at random and saying whether
they would read a fourth.
