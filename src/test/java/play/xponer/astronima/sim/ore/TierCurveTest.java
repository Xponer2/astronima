package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shape of the curve a player actually experiences at the crusher.
 *
 * <p>The individual pieces are tested elsewhere; what this pins down is the
 * <em>felt</em> result of composing them at the values the game ships with. A model
 * can be perfectly correct and still produce a tier nobody would want to engage with —
 * if every setting yielded the same thing, or if ordinary rock were worthless, or if a
 * seam were no better than the ground you are already standing on.
 *
 * <p>Measured at ship values (magnet 0.75, 4 kg per block):
 * <pre>
 *   Chondrite          0%    50%   100%      Metal-rich seam
 *     recovery        23%    56%    84%        24%    59%    88%
 *     grade           18%    21%    20%        47%    52%    51%
 *     grains           0      1      2          3      9     14
 * </pre>
 *
 * <p>Grade peaking rather than falling is the model behaving correctly: a coarse
 * grind sends composite rock to the magnet, so the concentrate is dirty at both ends
 * of the dial and cleanest in between.
 */
class TierCurveTest {
    private static final double FIELD = 0.75;

    private record Point(double recovery, double grade, int grains, int turns) {}

    private static Point at(OreGrade grade, double setting) {
        double microns = Comminution.particleSizeMicrons(setting);
        double liberation = Comminution.liberation(microns);
        MagneticSeparation.Result result =
                MagneticSeparation.separate(grade.body(), liberation, setting, FIELD);
        double nativeMetal = result.concentrate().massOf(Mineral.KAMACITE)
                * Mineral.KAMACITE.metalMassFraction();
        return new Point(result.recovery(), result.grade(), (int) (nativeMetal / 55.0),
                8 + (int) Math.round(Comminution.workPerKilogram(microns) * 4));
    }

    /** The dial has to move things substantially, or it is decoration. */
    @Test
    void theDialChangesTheOutcomeSubstantially() {
        for (OreGrade grade : OreGrade.values()) {
            Point coarse = at(grade, 0.0);
            Point fine = at(grade, 1.0);

            assertTrue(fine.recovery() - coarse.recovery() > 0.3,
                    grade + ": recovery should climb substantially across the dial, got "
                            + coarse.recovery() + " to " + fine.recovery());
            assertTrue(fine.grains() > coarse.grains(),
                    grade + ": a finer grind should put more metal in the bin");
        }
    }

    /**
     * Grade peaks in the middle, which is the whole reason the dial is a judgement
     * rather than a slider to max out. Too coarse and the concentrate is composite
     * rock; too fine and slimes dilute it.
     */
    @Test
    void gradePeaksAtAMiddlingGrind() {
        for (OreGrade grade : OreGrade.values()) {
            double best = 0;
            double bestSetting = 0;
            for (double setting = 0; setting <= 1.0001; setting += 0.05) {
                double value = at(grade, setting).grade();
                if (value > best) {
                    best = value;
                    bestSetting = setting;
                }
            }
            assertTrue(bestSetting > 0.2 && bestSetting < 0.95,
                    grade + ": cleanest product should come from a middling grind, got "
                            + bestSetting);
        }
    }

    /**
     * Recovery and cost move smoothly, so the dial teaches rather than surprises.
     * Grade is deliberately excluded: it has a peak, which is the point.
     */
    @Test
    void recoveryAndCostAreMonotonic() {
        for (OreGrade grade : OreGrade.values()) {
            Point previous = at(grade, 0.0);
            for (double setting = 0.2; setting <= 1.0001; setting += 0.2) {
                Point current = at(grade, setting);
                assertTrue(current.recovery() >= previous.recovery(),
                        grade + " recovery dipped at " + setting);
                assertTrue(current.turns() >= previous.turns(),
                        grade + " got cheaper to grind finer at " + setting);
                previous = current;
            }
        }
    }

    /** Ordinary rock must pay something, or there is nothing to do in the first hour. */
    @Test
    void plainChondriteStillPaysSomething() {
        assertTrue(at(OreGrade.CHONDRITE, 0.5).grains() >= 1,
                "a block of ordinary rock should yield at least one grain");
    }

    /** And a seam must pay enough to be worth hunting for. */
    @Test
    void aSeamIsWorthTheWalk() {
        int plain = at(OreGrade.CHONDRITE, 0.5).grains();
        int seam = at(OreGrade.METAL_RICH, 0.5).grains();
        assertTrue(seam >= plain * 4,
                "a seam should pay several times ordinary rock, got " + seam + " vs " + plain);
    }

    /** Hand-cranking has to stay tolerable, or the tier is a chore rather than a choice. */
    @Test
    void grindingNeverBecomesAbsurd() {
        Point finest = at(OreGrade.CHONDRITE, 1.0);
        assertTrue(finest.turns() <= 24,
                "the finest grind takes " + finest.turns() + " clicks, which is a chore");
        assertTrue(finest.turns() > at(OreGrade.CHONDRITE, 0.0).turns(),
                "fine grinding must cost more than coarse, or the trade is free");
    }
}
