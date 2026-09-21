package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Winnowing, tested as the two runs a player makes and the difference between them.
 *
 * <p>The machine has no dial. Everything it does well or badly comes from how the feed was
 * ground and whether there is air to carry anything, so those are the rows.
 */
class ElutriationTest {

    private static final double HABITAT_KPA = 101.325;
    private static final double GRAMS = 4000;

    /** Ordinary rock, ground as fine as the crusher goes. */
    private static Elutriation.Result fineInAir() {
        return Elutriation.separate(OreBody.chondrite(GRAMS), 1.0, HABITAT_KPA);
    }

    /**
     * <em>"I ground it fine and ran it in the habitat."</em>
     *
     * <p>The reason the machine exists: the dense minerals must end up in the heavy stream
     * and the silicate must not. If this fails there is nothing here.
     */
    @Test
    void aFineFeedInAirConcentratesTheHeavyMinerals() {
        Elutriation.Result split = fineInAir();

        assertTrue(split.grade() > OreBody.chondrite(GRAMS).containedMetalGrams() / GRAMS,
                "the heavy stream is no richer than the rock that went in");
        assertTrue(split.heavies().fractionOf(Mineral.KAMACITE)
                        > split.lights().fractionOf(Mineral.KAMACITE),
                "native metal at 7.9 g/cm3 must stay in the bed, not blow over the lip");
        assertTrue(split.lights().fractionOf(Mineral.SERPENTINE)
                        > split.heavies().fractionOf(Mineral.SERPENTINE),
                "serpentine at 2.6 g/cm3 is the lightest thing here and must be carried off");
    }

    /**
     * <em>"So I fed it straight from the crusher at the setting I use for the magnet."</em>
     *
     * <p>The lesson, and the reason the crusher's dial has a second consequence: drag depends
     * on size as well as density, so a ragged feed settles by size and density cannot express
     * itself. A coarse run must be visibly worse — otherwise the grind is decoration here.
     */
    @Test
    void aCoarseFeedBarelySeparatesAtAll() {
        Elutriation.Result coarse =
                Elutriation.separate(OreBody.chondrite(GRAMS), 0.0, HABITAT_KPA);

        assertTrue(coarse.grade() < fineInAir().grade(),
                "a coarse grind classified as well as a fine one - size does not confound"
                        + " density, and the whole trap is gone");
        assertEquals(0.5, coarse.heavies().totalMass() / GRAMS, 0.02,
                "an unsorted feed in a gas stream is stirred, not classified: it should"
                        + " split about evenly rather than sorting by luck");
    }

    /**
     * <em>"I carried it outside."</em>
     *
     * <p>Drag scales with gas density; in vacuum there is nothing to carry anything. This is
     * the asteroid constraint the machine is built around rather than a rule bolted on.
     */
    @Test
    void thereIsNothingToWinnowWithInVacuum() {
        assertEquals(0.0, Elutriation.sharpness(1.0, 0.0), 1e-12);
        assertEquals(0.0, Elutriation.sharpness(1.0, Elutriation.MINIMUM_PRESSURE_KPA - 0.01),
                1e-12);
        assertTrue(Elutriation.sharpness(1.0, Elutriation.MINIMUM_PRESSURE_KPA) > 0,
                "at the threshold there is enough gas to work with");
    }

    /**
     * Above the threshold the air stops being the thing to think about.
     *
     * <p>Deliberate. A version where 101 kPa beat 80 kPa would be a difference no player
     * could act on, dressed up as a decision — and it would point them at the wrong input,
     * since the grind is the one they control.
     */
    @Test
    void anyBreathableRoomWinnowsAsWellAsAnyOther() {
        assertEquals(Elutriation.sharpness(0.8, 60), Elutriation.sharpness(0.8, HABITAT_KPA),
                1e-12);
    }

    /**
     * Nothing is created or destroyed, at any grind or pressure.
     *
     * <p>The invariant that catches a split written as two independent formulas — the way a
     * separator quietly starts minting ore.
     */
    @Test
    void everyGramGoesToExactlyOneStream() {
        for (double fineness : new double[] {0, 0.3, 0.7, 1.0}) {
            for (double pressure : new double[] {0, 15, 40, HABITAT_KPA}) {
                Elutriation.Result split =
                        Elutriation.separate(OreBody.chondrite(GRAMS), fineness, pressure);
                assertEquals(GRAMS,
                        split.heavies().totalMass() + split.lights().totalMass(), 1e-6,
                        "mass was not conserved at fineness " + fineness
                                + " and " + pressure + " kPa");
            }
        }
    }

    /**
     * <em>"So the table gives me nickel metal?"</em> — no, and it must never look as if it does.
     *
     * <p>Concentrating pentlandite is not the same as reducing it. The nickel is bonded to
     * sulfur and stays that way until the chemical tier exists, which is the rule the whole
     * ore tier is built on and the one the magnet states out loud. The first version of the
     * table converted the entire heavy stream into metal grains, so every gram of sulfide and
     * oxide it concentrated came out as usable metal — a machine that quietly skipped two
     * tiers of chemistry.
     *
     * <p>Asserted here on the model rather than on the item count so the arithmetic is
     * visible: the metal a tier-1 machine may hand over is the native metal in its
     * concentrate, and nothing else, however dense the rest of it is.
     */
    @Test
    void theHeavyStreamHoldsFarMoreMassThanItHoldsTierOneMetal() {
        Elutriation.Result split = fineInAir();
        OreBody heavies = split.heavies();

        double nativeMetal = heavies.massOf(Mineral.KAMACITE)
                * Mineral.KAMACITE.metalMassFraction();

        assertTrue(heavies.totalMass() > nativeMetal * 3,
                "the heavy stream is mostly sulfide and oxide (" + heavies
                        + ") - treating its whole mass as metal would skip the chemical tier");
        assertTrue(heavies.massOf(Mineral.PENTLANDITE) > 0,
                "this feed should be concentrating pentlandite, or the row proves nothing");
        assertTrue(heavies.containedMetalGrams() > nativeMetal,
                "containedMetalGrams counts metal still bonded in sulfide and oxide, so it is"
                        + " the wrong number for a tier-1 yield - that is the trap");
    }

    /**
     * <em>"What is it actually for?"</em> — the nickel the magnet refuses to touch.
     *
     * <p>{@code MagneticSeparation} is explicit that no field will pull nickel out of
     * pentlandite. This is the machine that can, and asserting it against the magnet on the
     * same feed is what makes the pair of them a progression rather than two flavours of one
     * idea.
     */
    @Test
    void itRecoversTheNickelOreTheMagnetCannot() {
        OreBody feed = OreBody.chondrite(GRAMS);

        double byMagnet = MagneticSeparation.separate(feed, 1.0, 1.0, 0.9)
                .concentrate().fractionOf(Mineral.PENTLANDITE);
        double byGas = Elutriation.separate(feed, 1.0, HABITAT_KPA)
                .heavies().fractionOf(Mineral.PENTLANDITE);

        assertTrue(byGas > byMagnet,
                "the gas table must concentrate pentlandite better than the magnet ("
                        + byGas + " vs " + byMagnet + ") or tier 1 still has only one axis");
    }

    /**
     * <em>"Where is the dial?"</em>
     *
     * <p>There is not one, so the panel's sentence has a different job from every other
     * machine's: it names <em>which upstream decision</em> is holding this run back. Getting
     * the order wrong matters — a player whose table is in vacuum told to grind finer will
     * go and grind finer, and it will not help.
     */
    @Test
    void theAdviceNamesTheLimitingDecisionAirFirst() {
        assertEquals(SeparatorAdvice.WinnowVerdict.AIRLESS,
                SeparatorAdvice.winnow(1.0, 0),
                "a perfectly ground feed in vacuum must be told about the vacuum");
        assertEquals(SeparatorAdvice.WinnowVerdict.RAGGED,
                SeparatorAdvice.winnow(0.1, HABITAT_KPA),
                "indoors with a coarse feed, the grind is the thing to fix");
        assertEquals(SeparatorAdvice.WinnowVerdict.SHARP,
                SeparatorAdvice.winnow(1.0, HABITAT_KPA));
        assertEquals(SeparatorAdvice.WinnowVerdict.WORKABLE,
                SeparatorAdvice.winnow(0.5, HABITAT_KPA),
                "a half-decent grind is working and still improvable - saying so is the"
                        + " difference between a nudge and a complaint");
    }

    /** Every verdict is reachable and says something distinct. */
    @Test
    void everyWinnowVerdictIsReachableAndDistinct() {
        var seen = new java.util.HashSet<SeparatorAdvice.WinnowVerdict>();
        var words = new java.util.HashSet<String>();
        for (double[] row : new double[][] {{1, 0}, {0.1, HABITAT_KPA},
                {0.5, HABITAT_KPA}, {1, HABITAT_KPA}}) {
            var verdict = SeparatorAdvice.winnow(row[0], row[1]);
            seen.add(verdict);
            words.add(verdict.advice());
            assertTrue(!verdict.advice().isBlank());
        }
        assertEquals(SeparatorAdvice.WinnowVerdict.values().length, seen.size(),
                "a verdict nothing can produce is dead code");
        assertEquals(seen.size(), words.size(), "two verdicts read the same to the player");
    }

    /** A mineral sitting on the cut is genuinely ambiguous, and must not pretend otherwise. */
    @Test
    void aMineralAtTheCutSplitsBothWays() {
        double marginal = Elutriation.stayFraction(Mineral.TROILITE, 1.0);

        assertTrue(marginal > 0.5 && marginal < 0.75,
                "troilite at 4.7 sits just above a cut of " + Elutriation.CUT_DENSITY
                        + " and should mostly stay while still contaminating - got " + marginal);
    }
}
