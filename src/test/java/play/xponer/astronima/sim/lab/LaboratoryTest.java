package play.xponer.astronima.sim.lab;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The bench, tested as a person working at it.
 *
 * <p>Written from {@code design/laboratory.md} §5 before the model was. Every case is an operation
 * somebody performs — stain a slide, leave the alcohol on too long, swab a plate too thickly,
 * measure a circle — rather than an assertion on a number this code produced (rule 11).
 */
class LaboratoryTest {

    private static GramStain.Result properly(Organism organism) {
        return GramStain.run(organism, GramStain.properOrder(), 3.0);
    }

    // ---------------------------------------------------------------- the stain

    @Test
    void aStainDoneProperlyReadsTheWallItIsLookingAt() {
        assertEquals(GramStain.Result.POSITIVE, properly(Isolates.B2));
        assertEquals(GramStain.Result.POSITIVE, properly(Isolates.C9));
        assertEquals(GramStain.Result.NEGATIVE, properly(Isolates.W1));
    }

    /**
     * <strong>The classic error, and the most expensive one in the tier.</strong>
     *
     * <p>Leave the alcohol on and even a thick peptidoglycan wall gives up the crystal violet. The
     * slide reads pink, the player believes they have a Gram-negative, and every decision after
     * that is made from the wrong list.
     */
    @Test
    void leavingTheAlcoholOnTurnsAGramPositiveNegative() {
        assertEquals(GramStain.Result.NEGATIVE,
                GramStain.run(Isolates.B2, GramStain.properOrder(), 30.0),
                "over-decolorization did not spoil the result, so the one skill in this test is"
                        + " not a skill");
        // And the honest half: it does not turn a Gram-negative into anything else. There is only
        // one direction this error goes.
        assertEquals(GramStain.Result.NEGATIVE,
                GramStain.run(Isolates.W1, GramStain.properOrder(), 30.0));
    }

    /** Not enough alcohol is the opposite error: nothing decolorizes, everything reads purple. */
    @Test
    void tooLittleAlcoholLeavesEverythingPurple() {
        assertEquals(GramStain.Result.POSITIVE,
                GramStain.run(Isolates.W1, GramStain.properOrder(), 0.5));
    }

    /** Out of order is a slide you throw away, not a lucky answer. */
    @Test
    void theReagentsOutOfOrderGiveNothingUsable() {
        List<GramStain.Reagent> backwards = List.of(GramStain.Reagent.SAFRANIN,
                GramStain.Reagent.ALCOHOL, GramStain.Reagent.IODINE,
                GramStain.Reagent.CRYSTAL_VIOLET);
        assertEquals(GramStain.Result.SPOILED, GramStain.run(Isolates.B2, backwards, 3.0));
        assertEquals(GramStain.Result.SPOILED, GramStain.run(Isolates.B2,
                List.of(GramStain.Reagent.CRYSTAL_VIOLET, GramStain.Reagent.ALCOHOL), 3.0));
    }

    // ---------------------------------------------------------------- the zone

    /**
     * <strong>A lower MIC gives a bigger zone, always.</strong>
     *
     * <p>The relation the whole method rests on. If it ever inverted, measuring the circle would be
     * measuring nothing, and the ruler would be set dressing.
     */
    @Test
    void aMoreSusceptibleOrganismIsStoppedFurtherOut() {
        double previous = 0;
        int grew = 0;
        for (double mic : new double[] {64, 32, 16, 8, 4, 2, 1, 0.5, 0.25}) {
            Organism made = new Organism("test", Organism.Gram.POSITIVE, Organism.Shape.COCCUS,
                    Organism.Arrangement.SINGLE, true, false,
                    java.util.Map.of(Antibiotic.BROAD, mic));
            double zone = DiscDiffusion.zoneMm(made, Antibiotic.BROAD);
            assertTrue(zone >= previous,
                    "an organism ten times easier to kill gave a smaller zone at MIC " + mic);
            // Not strictly, at the resistant end: an organism the drug never stops has no zone at
            // all, and two of those are equally no zone. Anywhere there IS a clear ring, it grows.
            if (previous > DiscDiffusion.DISC_DIAMETER_MM) {
                assertTrue(zone > previous, "the zone stopped responding to the MIC at " + mic);
                grew++;
            }
            previous = zone;
        }
        assertTrue(grew >= 5, "only " + grew + " of the steps produced a measurable zone at all,"
                + " so this is measuring the clamp rather than the diffusion");
    }

    /** An organism nothing stops has no zone at all: growth right up to the paper. */
    @Test
    void anUntouchableOrganismGrowsUpToTheDisc() {
        Organism immune = new Organism("test", Organism.Gram.NEGATIVE, Organism.Shape.BACILLUS,
                Organism.Arrangement.SINGLE, true, true, java.util.Map.of());
        assertEquals(DiscDiffusion.DISC_DIAMETER_MM,
                DiscDiffusion.zoneMm(immune, Antibiotic.BROAD), 1e-9);
    }

    /**
     * <strong>A plate swabbed too thickly reads resistant to everything.</strong>
     *
     * <p>Self-consistent and completely wrong, which is exactly why a real laboratory owns a
     * turbidity standard. The mistake is in the player's technique rather than their reasoning, and
     * nothing on the plate will tell them.
     */
    @Test
    void aHeavyLawnShrinksEveryZone() {
        for (Antibiotic drug : Antibiotic.all()) {
            double proper = DiscDiffusion.zoneMm(Isolates.B2, drug,
                    DiscDiffusion.STANDARD_INOCULUM);
            double heavy = DiscDiffusion.zoneMm(Isolates.B2, drug, 10.0);
            assertTrue(heavy < proper, drug.name() + " was unaffected by a tenfold lawn");
        }
        assertEquals(Antibiotic.Call.RESISTANT,
                DiscDiffusion.read(Isolates.B2, Antibiotic.NARROW, 100.0),
                "a wildly over-swabbed plate still called something susceptible");
    }

    /** The bands are read against the published line, at it and either side of it. */
    @Test
    void theCallMatchesTheBreakpoint() {
        Antibiotic drug = Antibiotic.BROAD;
        assertEquals(Antibiotic.Call.SUSCEPTIBLE, drug.read(drug.susceptibleAtMm()));
        assertEquals(Antibiotic.Call.SUSCEPTIBLE, drug.read(drug.susceptibleAtMm() + 5));
        assertEquals(Antibiotic.Call.INTERMEDIATE, drug.read(drug.susceptibleAtMm() - 1));
        assertEquals(Antibiotic.Call.RESISTANT, drug.read(drug.resistantBelowMm()));
        assertEquals(Antibiotic.Call.RESISTANT, drug.read(drug.resistantBelowMm() - 5));
    }

    /** And the three isolates actually differ on a plate, or the test is theatre. */
    @Test
    void theAntibiogramTellsTheThreeIsolatesApart() {
        assertEquals(Antibiotic.Call.SUSCEPTIBLE,
                DiscDiffusion.read(Isolates.B2, Antibiotic.NARROW, 1.0),
                "the narrow drug is useless against the one it is for, so identifying is pointless");
        assertEquals(Antibiotic.Call.RESISTANT,
                DiscDiffusion.read(Isolates.C9, Antibiotic.NARROW, 1.0),
                "the narrow drug works on everything, so a wrong identification costs nothing");
        assertEquals(Antibiotic.Call.RESISTANT,
                DiscDiffusion.read(Isolates.W1, Antibiotic.BROAD, 1.0));
        assertEquals(Antibiotic.Call.SUSCEPTIBLE,
                DiscDiffusion.read(Isolates.W1, Antibiotic.LAST_RESORT, 1.0),
                "nothing at all touches the wreck organism, so it is not a puzzle, it is a wall");
    }

    // ---------------------------------------------------------------- the plate

    /**
     * <strong>A plate needs time and it needs warmth, and it can have too much of either.</strong>
     *
     * <p>The cruel part is real: a plate cooked at too high a temperature looks exactly like a plate
     * that was sterile to begin with. Nothing on it distinguishes the two, which is why a
     * laboratory owns a thermometer rather than a dial marked "hot".
     */
    @Test
    void aPlateNeedsTimeAndTheRightWarmth() {
        Culture fresh = Culture.freshly(Isolates.B2.name(), 1.0);
        assertFalse(fresh.hasColonies(), "a plate had colonies before it had been anywhere");

        assertFalse(fresh.incubated(Culture.READY_HOURS * 2, Culture.COLD_K - 10).hasColonies(),
                "it grew in the cold, so the incubator is decoration");
        assertTrue(fresh.incubated(Culture.READY_HOURS, Culture.IDEAL_K).hasColonies());
        assertFalse(fresh.incubated(4, Culture.IDEAL_K).hasColonies(),
                "four hours was enough, so waiting is not part of it");

        Culture cooked = fresh.incubated(Culture.READY_HOURS, Culture.LETHAL_K + 5);
        assertTrue(cooked.isBlank(),
                "the plate survived being cooked, so temperature only has one direction");
        assertEquals(cooked.label(), Culture.BLANK.label(),
                "a cooked plate reads differently from a sterile one, which would tell the player"
                        + " something the plate cannot actually know");
    }

    /** Off blood heat it still grows, only slower — a growth curve, not a switch. */
    @Test
    void warmthChangesHowFastRatherThanWhether() {
        Culture fresh = Culture.freshly(Isolates.B2.name(), 1.0);
        double ideal = fresh.incubated(10, Culture.IDEAL_K).grownHours();
        double cool = fresh.incubated(10, Culture.COLD_K + 1).grownHours();
        assertTrue(cool > 0, "just above the floor it did not grow at all");
        assertTrue(cool < ideal, "it grew as fast in the cold as at blood heat");
    }

    /**
     * <strong>A bad streak gives a lawn you cannot pick a colony from.</strong>
     *
     * <p>Its own state rather than "not ready", because the fix is different: a plate that needs
     * longer needs waiting, and a confluent one has to be streaked again from the beginning.
     */
    @Test
    void aPoorStreakGrowsIntoSomethingUseless() {
        Culture smeared = Culture.freshly(Isolates.B2.name(), 0.1)
                .incubated(Culture.READY_HOURS * 2, Culture.IDEAL_K);
        assertTrue(smeared.isConfluent());
        assertFalse(smeared.hasColonies());
        assertTrue(smeared.label().get(0).contains("confluent"));
    }

    /** The dish is the notebook: what one bench finds out, the next bench receives. */
    @Test
    void thePlateCarriesWhatEachBenchFoundOut() {
        Culture plate = Culture.freshly(Isolates.B2.name(), 1.0)
                .incubated(Culture.READY_HOURS, Culture.IDEAL_K)
                .stained(properly(Isolates.B2))
                .seen(Organism.Shape.COCCUS, Organism.Arrangement.CLUSTERS);
        assertEquals(Isolates.B2, plate.key().identified(Isolates.all()));
        assertTrue(plate.label().stream().anyMatch(line -> line.contains("gram: positive")));

        // And it carries a botched stain just as faithfully, all the way to the next machine.
        Culture botched = Culture.freshly(Isolates.B2.name(), 1.0)
                .incubated(Culture.READY_HOURS, Culture.IDEAL_K)
                .stained(GramStain.run(Isolates.B2, GramStain.properOrder(), 30.0))
                .seen(Organism.Shape.COCCUS, Organism.Arrangement.CLUSTERS);
        assertFalse(botched.key().isSelfConsistent(),
                "the plate quietly corrected a ruined stain on its way between benches");
    }

    // ---------------------------------------------------------------- how it moves

    /**
     * <strong>Colonies come up with the incubation, not with a clock.</strong>
     *
     * <p>So a plate taken out and looked at ten minutes later shows the same thing it showed when
     * it came out. Growth is a property of the plate; the animation is the plate being honest about
     * it. Tie it to wall time and a dish in a drawer keeps growing.
     */
    @Test
    void coloniesComeUpAsThePlateGrowsAndNeverGoBack() {
        int previous = -1;
        for (double hours = 0; hours <= Culture.READY_HOURS * 1.5; hours += 0.5) {
            int showing = PlateMotion.showing(hours, 40);
            assertTrue(showing >= previous, "colonies disappeared between " + (hours - 0.5)
                    + " h and " + hours + " h");
            assertTrue(showing >= 0 && showing <= 40, "showing " + showing + " of 40");
            previous = showing;
        }
        assertEquals(0, PlateMotion.showing(0, 40), "a plate had colonies before it was incubated");
        assertEquals(40, PlateMotion.showing(Culture.READY_HOURS, 40),
                "a fully grown plate is still holding colonies back");
    }

    /** A lag phase then a log phase: slow to start, quickening. Not a straight line. */
    @Test
    void growthIsACurveRatherThanABarFilling() {
        int quarter = PlateMotion.showing(Culture.READY_HOURS * 0.25, 100);
        int half = PlateMotion.showing(Culture.READY_HOURS * 0.5, 100);
        assertTrue(quarter < 25, "a quarter of the way in it already had " + quarter
                + " colonies, so the plate fills like a progress bar");
        assertEquals(50, half, 1, "the curve is not symmetric about the middle");
    }

    /** Everything that eases has to start at nothing, finish at one, and stay there. */
    @Test
    void everyEaseStartsAtNothingAndSettles() {
        assertEquals(0.0, PlateMotion.emergence(0), 1e-9);
        assertEquals(1.0, PlateMotion.emergence(PlateMotion.EMERGE_SECONDS), 1e-9);
        assertEquals(1.0, PlateMotion.emergence(100), 1e-9);
        assertEquals(0.0, PlateMotion.sweep(0), 1e-9);
        assertEquals(1.0, PlateMotion.sweep(PlateMotion.SWEEP_SECONDS), 1e-9);
        assertEquals(1.0, PlateMotion.sweep(100), 1e-9);
        for (double at = 0; at < 3; at += 0.05) {
            double pulse = PlateMotion.pulse(at);
            assertTrue(pulse >= 0 && pulse <= 1, "the pulse left its range at " + at);
        }
        assertEquals(0.0, PlateMotion.pulse(0), 1e-9);
    }

    // ---------------------------------------------------------------- the focus

    /**
     * <strong>Sharp in one place and nowhere else.</strong>
     *
     * <p>At a thousand times with oil the depth of field is under a micron: you hunt for the plane
     * rather than point at it. A knob that was readable over half its travel would not be a
     * microscope, it would be a button with extra steps.
     */
    @Test
    void theFieldIsSharpOnlyWhereTheSpecimenIs() {
        assertEquals(1.0, Focus.sharpness(Focus.PLANE), 1e-9);
        assertTrue(Focus.isReadable(Focus.PLANE));
        assertTrue(Focus.sharpness(0) <= 0, "it resolved something at the very bottom of travel");
        assertTrue(Focus.sharpness(1) <= 0, "it resolved something at the very top of travel");

        int readable = 0;
        for (double knob = 0; knob <= 1; knob += 0.005) {
            if (Focus.isReadable(knob)) {
                readable++;
            }
        }
        assertTrue(readable < 40, readable + " of 200 positions were readable - the sweet spot is"
                + " so wide that focusing is not a skill");
        assertTrue(readable > 4, "only " + readable + " positions worked, which is not a hunt, it"
                + " is a lottery");
    }

    /** Sharpness falls away either side, and never comes back on the way out. */
    @Test
    void itGetsWorseTheFurtherFromThePlaneYouAre() {
        double previous = 1.0;
        for (double off = 0; off <= 0.5; off += 0.01) {
            double sharp = Focus.sharpness(Focus.PLANE + off);
            assertTrue(sharp <= previous + 1e-9, "it sharpened again at " + off + " off the plane");
            assertEquals(sharp, Focus.sharpness(Focus.PLANE - off), 1e-9,
                    "the two sides of the plane are not symmetric");
            previous = sharp;
        }
    }

    /**
     * <strong>Out of focus is wrong, not blank.</strong>
     *
     * <p>A blurred field still shows shapes, and shapes read at the wrong plane are how somebody
     * records chains as clusters. If it went dark instead there would be no mistake to make.
     */
    @Test
    void aBlurredFieldStillShowsSomethingAndItWanders() {
        assertEquals(0.0, Focus.scatter(Focus.PLANE), 1e-9);
        assertTrue(Focus.scatter(0) > 1, "cells sat perfectly still in a field that is out of"
                + " focus, so nothing can ever be misread");
        assertTrue(Focus.contrast(0) > 0, "the field went black instead of blurring, so there is"
                + " no wrong answer available");
        assertTrue(Focus.contrast(Focus.PLANE) > Focus.contrast(0));
    }

    // ---------------------------------------------------------------- the key

    /** Each test removes candidates, and it takes the whole sequence to get to one. */
    @Test
    void theKeyNarrowsOneTestAtATime() {
        // Counted against the roster rather than against literals. This test used to say "3"
        // and "2", and adding two organisms broke it without anything being wrong - the numbers
        // were a restatement of how many isolates happened to exist that week (rule 19).
        IdentificationKey key = new IdentificationKey();
        int everything = Isolates.all().size();
        assertEquals(everything, key.candidates(Isolates.all()).size(),
                "an untouched key should rule nothing out");

        key.stained(properly(Isolates.B2));
        int afterStain = key.candidates(Isolates.all()).size();
        assertTrue(afterStain < everything,
                "the stain eliminated nothing, so the most useful test in bacteriology is"
                        + " decoration here");
        assertTrue(afterStain > 1,
                "the stain alone identified it, which means no other test has anything to do");
        assertNull(key.identified(Isolates.all()));

        key.seen(Organism.Shape.COCCUS, Organism.Arrangement.CLUSTERS);
        assertEquals(Isolates.B2, key.identified(Isolates.all()));
    }

    /**
     * <strong>No organism can be identified by a single observation.</strong>
     *
     * <p>The reason for having five rather than three. With a small enough set, the stain alone
     * answers everything and the microscope, the peroxide drop and the oxidase strip are all
     * ceremony. Two of these isolates differ from another in exactly one trait, so a chain read at
     * the wrong focal plane as a pair is now a wrong answer rather than a near miss.
     *
     * <p><strong>The microscope is deliberately not on this list.</strong> It reports two traits
     * at once — shape <em>and</em> arrangement — so a distinctive morphology genuinely can be
     * decisive, and in a real laboratory "Gram-positive cocci in clusters" is very nearly a name.
     * The first version of this test demanded that looking never be enough and failed, which was
     * the test asserting something untrue rather than the content being thin.
     */
    @Test
    void everyIsolateNeedsMoreThanOneTestToPinDown() {
        for (Organism organism : Isolates.all()) {
            IdentificationKey stainOnly = new IdentificationKey().stained(properly(organism));
            assertNull(stainOnly.identified(Isolates.all()),
                    organism.name() + " is identified by the Gram stain alone, so every other "
                            + "bench in the laboratory is decoration for it");

            IdentificationKey enzymesOnly = new IdentificationKey()
                    .catalase(organism.catalase()).oxidase(organism.oxidase());
            assertNull(enzymesOnly.identified(Isolates.all()),
                    organism.name() + " is identified by the enzyme drops alone, so a player "
                            + "could skip the stain and the microscope entirely");
        }
    }

    /**
     * <strong>And every organism can be pinned down by running all of them.</strong>
     *
     * <p>The other half: a key that cannot separate two isolates however much work you do would
     * make the whole laboratory unwinnable for one of them, quietly.
     */
    @Test
    void runningEveryTestAlwaysLeavesExactlyOneAnswer() {
        for (Organism organism : Isolates.all()) {
            IdentificationKey key = new IdentificationKey()
                    .stained(properly(organism))
                    .seen(organism.shape(), organism.arrangement())
                    .catalase(organism.catalase())
                    .oxidase(organism.oxidase());
            assertEquals(organism, key.identified(Isolates.all()),
                    organism.name() + " cannot be told apart from something else even after every "
                            + "test on the bench - a player would work correctly and still fail");
        }
    }

    /**
     * <strong>Two people who ran the same tests in a different order end up in the same place.</strong>
     *
     * <p>A property rather than a sequence of figures (rule 19): a key whose answer depended on the
     * order would not be a key.
     */
    @Test
    void theOrderTheTestsAreRunInDoesNotMatter() {
        IdentificationKey forwards = new IdentificationKey()
                .stained(properly(Isolates.C9))
                .seen(Organism.Shape.COCCUS, Organism.Arrangement.CHAINS)
                .catalase(false);
        IdentificationKey backwards = new IdentificationKey()
                .catalase(false)
                .seen(Organism.Shape.COCCUS, Organism.Arrangement.CHAINS)
                .stained(properly(Isolates.C9));
        assertEquals(forwards.candidates(Isolates.all()), backwards.candidates(Isolates.all()));
        assertEquals(Isolates.C9, forwards.identified(Isolates.all()));
    }

    /** Not enough information gives several answers, never the likeliest one. */
    @Test
    void theKeyNeverGuesses() {
        IdentificationKey key = new IdentificationKey().stained(properly(Isolates.B2));
        assertTrue(key.candidates(Isolates.all()).size() > 1);
        assertNull(key.identified(Isolates.all()),
                "the key named an organism from a Gram stain alone, so every test after the first"
                        + " one is ceremony");
        assertTrue(key.outstanding().contains("microscopy"));
    }

    /**
     * <strong>How a player catches their own ruined stain.</strong>
     *
     * <p>Gram-negative cocci in clusters is not an organism. The microscope and the slide disagree,
     * and the only explanation is that the alcohol was left on — which is the same alarm bell a
     * real bench worker gets, and the only one the game gives.
     */
    @Test
    void aRuinedStainContradictsTheMicroscope() {
        GramStain.Result ruined = GramStain.run(Isolates.B2, GramStain.properOrder(), 30.0);
        IdentificationKey key = new IdentificationKey()
                .stained(ruined)
                .seen(Organism.Shape.COCCUS, Organism.Arrangement.CLUSTERS);
        assertFalse(key.isSelfConsistent(),
                "the key accepted Gram-negative cocci in clusters, so a botched stain leaves no"
                        + " trace and the player has no way to catch it");
        assertTrue(key.candidates(Isolates.all()).isEmpty(),
                "an impossible combination still matched something");

        // And a properly stained slide of the same organism is consistent.
        assertTrue(new IdentificationKey().stained(properly(Isolates.B2))
                .seen(Organism.Shape.COCCUS, Organism.Arrangement.CLUSTERS).isSelfConsistent());
    }

    /** A spoiled stain teaches nothing at all — it must not silently count as a reading. */
    @Test
    void aSpoiledSlideAddsNoInformation() {
        IdentificationKey key = new IdentificationKey()
                .stained(GramStain.Result.SPOILED);
        assertEquals(Isolates.all().size(), key.candidates(Isolates.all()).size());
        assertTrue(key.outstanding().contains("gram stain"));
    }
}
