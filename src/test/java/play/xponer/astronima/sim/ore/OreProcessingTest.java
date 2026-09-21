package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreProcessingTest {
    private static final double KILO = 1000.0;

    // ------------------------------------------------------------------ assemblages

    @Test
    void aChondriteIsMostlySilicateWithAFewPercentNativeMetal() {
        OreBody ore = OreBody.chondrite(KILO);
        assertEquals(KILO, ore.totalMass(), 1e-6);

        assertTrue(ore.fractionOf(Mineral.SERPENTINE) > 0.4,
                "hydrated silicate should dominate a CM chondrite");
        double metal = ore.fractionOf(Mineral.KAMACITE);
        assertTrue(metal > 0.01 && metal < 0.1,
                "native metal is a few percent, not a jackpot — got " + metal);
    }

    /** Prospecting has to be worth doing, or the map is scenery. */
    @Test
    void aMetalRichSeamIsMeaningfullyBetter() {
        assertTrue(OreBody.metalRich(KILO).containedMetalGrams()
                        > OreBody.chondrite(KILO).containedMetalGrams() * 2,
                "a rich seam should be worth going out of your way for");
    }

    @Test
    void massIsConservedByEveryStreamOperation() {
        OreBody ore = OreBody.chondrite(KILO);
        assertEquals(KILO, ore.scaled(0.4).totalMass() + ore.scaled(0.6).totalMass(), 1e-6);
        assertEquals(2 * KILO, ore.plus(ore).totalMass(), 1e-6);
    }

    // ------------------------------------------------------------------ comminution

    @Test
    void finerSettingsGiveSmallerParticles() {
        double coarse = Comminution.particleSizeMicrons(0);
        double fine = Comminution.particleSizeMicrons(1);
        assertTrue(fine < coarse);
        assertEquals(Comminution.COARSEST_MICRONS, coarse, 1e-6);
        assertEquals(Comminution.FINEST_MICRONS, fine, 1e-6);
    }

    /** Liberation is the point of crushing, so it must actually improve with it. */
    @Test
    void crushingFinerLiberatesMoreGrains() {
        double coarse = Comminution.liberationFromSetting(0.0);
        double medium = Comminution.liberationFromSetting(0.5);
        double fine = Comminution.liberationFromSetting(1.0);

        assertTrue(coarse < medium && medium < fine);
        assertTrue(coarse < 0.15, "barely-crushed ore should be mostly locked");
        assertTrue(fine > 0.8, "finely ground ore should be mostly free");
    }

    /**
     * Liberation saturates once particles are finer than the grains themselves —
     * there is nothing left to liberate. Above the grain size each halving still buys
     * a lot, which is why the curve is S-shaped rather than simply flattening, and why
     * the useful settings cluster around the grain size.
     */
    @Test
    void liberationSaturatesBelowTheGrainSize() {
        double grain = Comminution.GRAIN_SIZE_MICRONS;
        double nearGrain = Comminution.liberation(grain) - Comminution.liberation(grain * 2);
        double wellBelow = Comminution.liberation(grain / 8) - Comminution.liberation(grain / 4);

        assertTrue(wellBelow < nearGrain,
                "grinding below the grain size must buy less than grinding toward it");
        assertTrue(Comminution.liberation(grain / 16) < 1.0, "and never quite reach one");
    }

    /**
     * The decision-relevant version, and the reason "grind everything to dust" is not
     * a strategy: measured against the work it costs, extra fineness always pays worse.
     * Liberation is bounded, energy is not.
     */
    @Test
    void liberationPerUnitOfWorkAlwaysDiminishes() {
        double previous = Double.MAX_VALUE;
        for (double setting = 0.2; setting <= 1.0; setting += 0.2) {
            double size = Comminution.particleSizeMicrons(setting);
            double perWork = Comminution.liberation(size) / Comminution.workPerKilogram(size);
            assertTrue(perWork < previous,
                    "liberation per unit work should keep falling, broke at " + setting);
            previous = perWork;
        }
    }

    /** Fine grinding has to cost enough to make it a trade rather than a habit. */
    @Test
    void fineGrindingCostsSharplyMore() {
        double coarse = Comminution.workPerKilogram(Comminution.particleSizeMicrons(0.0));
        double medium = Comminution.workPerKilogram(Comminution.particleSizeMicrons(0.5));
        double fine = Comminution.workPerKilogram(Comminution.particleSizeMicrons(1.0));

        assertEquals(0.0, coarse, 1e-9, "the coarsest setting is the free one");
        assertTrue(fine > medium * 2, "the last stretch of the dial should hurt");
    }

    // ----------------------------------------------------------- magnetic separation

    /**
     * The invariant the whole chain rests on. Everything else can be tuned; if mass
     * stops balancing, the process is a lookup table wearing a physics costume.
     */
    @Test
    void separationConservesMassForAnyInput() {
        Random random = new Random(20260720);
        for (int trial = 0; trial < 200; trial++) {
            OreBody feed = randomOre(random);
            double liberation = random.nextDouble();
            double fineness = random.nextDouble();
            double field = random.nextDouble();

            MagneticSeparation.Result result =
                    MagneticSeparation.separate(feed, liberation, fineness, field);
            assertEquals(feed.totalMass(),
                    result.concentrate().totalMass() + result.tailings().totalMass(), 1e-6,
                    "mass vanished at liberation=" + liberation + " fineness=" + fineness);

            // And per mineral, not just in total: nothing may transmute.
            for (Mineral mineral : Mineral.values()) {
                assertEquals(feed.massOf(mineral),
                        result.concentrate().massOf(mineral) + result.tailings().massOf(mineral),
                        1e-6, mineral + " was not conserved");
            }
        }
    }

    /** A magnet has to actually concentrate something, or the tier does nothing. */
    @Test
    void aMagnetUpgradesTheOre() {
        OreBody feed = OreBody.chondrite(KILO);
        MagneticSeparation.Result result = MagneticSeparation.separate(
                feed, Comminution.liberationFromSetting(0.7), 0.7, 0.6);

        double feedGrade = feed.containedMetalGrams() / feed.totalMass();
        assertTrue(result.grade() > feedGrade * 1.25,
                "the concentrate should be meaningfully richer than the feed, got "
                        + result.grade() + " from " + feedGrade);
        assertTrue(result.recovery() > 0.4, "and should capture a decent share of the metal");
    }

    /**
     * There is an optimum grind, and it is not the finest one.
     *
     * <p>This is the textbook shape and the model now produces it rather than the
     * simplification it started with. Grinding too coarse is bad twice over: grains
     * stay locked, so metal is lost <em>and</em> the composite particles that do
     * report to the magnet are mostly rock. Grinding too fine recovers nearly
     * everything but entrains slimes that dilute the product. The best concentrate
     * comes from somewhere in between, which is what makes the dial a judgement.
     */
    @Test
    void thereIsAnOptimumGrindAndItIsNotTheFinest() {
        OreBody feed = OreBody.chondrite(KILO);

        double bestGrade = 0;
        double bestSetting = 0;
        for (double setting = 0; setting <= 1.0001; setting += 0.05) {
            double grade = atSetting(feed, setting).grade();
            if (grade > bestGrade) {
                bestGrade = grade;
                bestSetting = setting;
            }
        }
        assertTrue(bestSetting > 0.2 && bestSetting < 0.95,
                "the cleanest concentrate should come from a middling grind, got "
                        + bestSetting);
        assertTrue(atSetting(feed, 1.0).grade() < bestGrade,
                "grinding past the optimum must cost grade");
        assertTrue(atSetting(feed, 0.0).grade() < bestGrade,
                "and so must grinding short of it");
    }

    /** Recovery, unlike grade, does keep climbing: finer always frees more. */
    @Test
    void recoveryClimbsAllTheWay() {
        OreBody feed = OreBody.chondrite(KILO);
        assertTrue(atSetting(feed, 0.95).recovery() > atSetting(feed, 0.1).recovery(),
                "grinding finer frees locked grains, so recovery must rise");
    }

    /** Coarse crushing loses metal to the tailings — the thing a player must notice. */
    @Test
    void coarseCrushingThrowsMetalAway() {
        OreBody feed = OreBody.chondrite(KILO);
        assertTrue(atSetting(feed, 0.05).recovery() < 0.55,
                "barely crushed ore should lose much of its metal to the tailings");
    }

    @Test
    void aStrongerMagnetRecoversMore() {
        OreBody feed = OreBody.chondrite(KILO);
        double liberation = Comminution.liberationFromSetting(0.5);
        double weak = MagneticSeparation.separate(feed, liberation, 0.5, 0.1).recovery();
        double strong = MagneticSeparation.separate(feed, liberation, 0.5, 1.0).recovery();
        assertTrue(strong > weak);
    }

    /**
     * The wall that creates demand for tier 2. No amount of crushing or field strength
     * gets nickel out of pentlandite, because a magnet is the wrong tool for it.
     */
    @Test
    void noMagnetCanRecoverNickelFromPentlandite() {
        OreBody pentlandite = OreBody.of(KILO, Map.of(Mineral.PENTLANDITE, 1.0));
        MagneticSeparation.Result best =
                MagneticSeparation.separate(pentlandite, 1.0, 0.0, 1.0);

        assertTrue(best.concentrate().massOf(Mineral.PENTLANDITE) < KILO * 0.2,
                "pentlandite must stay in the tailings whatever you do to it");
        assertFalse(Mineral.PENTLANDITE.isMagnetic());
        assertEquals(Mineral.Tier.CHEMICAL, Mineral.PENTLANDITE.tier(),
                "which is exactly why the chemical tier has to exist");
    }

    /** Native metal is the one thing tier 1 can deliver outright. */
    @Test
    void kamaciteIsAlreadyMetalAndFollowsTheMagnet() {
        assertTrue(Mineral.KAMACITE.isNativeMetal());
        assertTrue(Mineral.KAMACITE.isMagnetic());
        assertTrue(Mineral.KAMACITE.metalMassFraction() > 0.9,
                "meteoric iron is metal, not ore — that is the whole early game");
        assertEquals(Mineral.Tier.MECHANICAL, Mineral.KAMACITE.tier());
    }

    /**
     * Ilmenite is the fluidized bed's whole reason to exist: a magnet does nothing to it, and
     * its iron is locked in oxide, so no tier-1 machine gets metal out of it — only hydrogen
     * reduction can, which is why it carries the new thermochemical tier.
     */
    @Test
    void ilmeniteYieldsNothingToAMagnetAndWaitsForReduction() {
        OreBody ilmenite = OreBody.of(KILO, Map.of(Mineral.ILMENITE, 1.0));
        MagneticSeparation.Result best =
                MagneticSeparation.separate(ilmenite, 1.0, 0.0, 1.0);

        assertTrue(best.concentrate().massOf(Mineral.ILMENITE) < KILO * 0.2,
                "ilmenite must stay in the tailings whatever field you throw at it");
        assertFalse(Mineral.ILMENITE.isMagnetic());
        assertFalse(Mineral.ILMENITE.isNativeMetal(),
                "the iron is bonded to oxygen — it is not metal until the bed reduces it");
        assertEquals("FeTiO3", Mineral.ILMENITE.formula());
        assertEquals(Mineral.Tier.THERMOCHEMICAL, Mineral.ILMENITE.tier(),
                "which is exactly why the fluidized-bed tier has to exist");
        // The density the fluidization window is built on must agree with the mineral, or the
        // regime the player sees and the ore they fed it would quietly disagree.
        assertEquals(play.xponer.astronima.sim.metal.CentrifugalBed.SOLID_DENSITY_KGM3,
                Mineral.ILMENITE.densityGPerCm3() * 1000, 1.0,
                "the bed assumes ilmenite's density; they must be the same number");
    }

    /** An empty feed must not produce NaN grades or divide by zero. */
    @Test
    void anEmptyFeedIsHarmless() {
        MagneticSeparation.Result result =
                MagneticSeparation.separate(OreBody.empty(), 0.5, 0.5, 1.0);
        assertEquals(0.0, result.grade(), 1e-9);
        assertEquals(0.0, result.recovery(), 1e-9);
        assertTrue(result.concentrate().isEmpty());
    }

    private static MagneticSeparation.Result atSetting(OreBody feed, double setting) {
        return MagneticSeparation.separate(feed,
                Comminution.liberationFromSetting(setting), setting, 1.0);
    }

    private static OreBody randomOre(Random random) {
        OreBody ore = OreBody.empty();
        for (Mineral mineral : Mineral.values()) {
            if (random.nextBoolean()) {
                ore = ore.with(mineral, random.nextDouble() * 500);
            }
        }
        return ore;
    }
}
