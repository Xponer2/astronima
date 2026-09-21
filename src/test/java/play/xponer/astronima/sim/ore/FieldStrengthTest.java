package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The separator's field strength has to be a decision, not a slider to max out.
 *
 * <p>It was not, and the measurement is what showed it: at ship values, turning the
 * field up improved recovery <em>and</em> grade together, so there was no reason ever
 * to run it anywhere but maximum. A control with a strictly best setting is not a
 * control.
 *
 * <p>The cause was physical rather than a tuning slip. Capture was gated on a hard
 * susceptibility threshold, so weakly magnetic minerals could never be caught however
 * strong the field, and the field could only ever add good material. Real magnetic
 * capture goes as {@code chi B^2} against a cut, which means a stronger field
 * <em>lowers the cut point</em> and starts lifting middlings — part-metal, part-rock
 * particles that bring a little metal and a lot of gangue.
 */
class FieldStrengthTest {
    private static final double FINENESS = 0.5;

    private static MagneticSeparation.Result run(double field) {
        return MagneticSeparation.separate(OreBody.chondrite(4000),
                Comminution.liberationFromSetting(FINENESS), FINENESS, field);
    }

    /** Capture follows chi B squared, so both terms must matter. */
    @Test
    void captureRisesWithBothSusceptibilityAndField() {
        double weakField = MagneticSeparation.captureFraction(1.0, 0.3);
        double strongField = MagneticSeparation.captureFraction(1.0, 0.9);
        assertTrue(strongField > weakField, "more field must capture more");

        double weakMineral = MagneticSeparation.captureFraction(0.005, 0.75);
        double strongMineral = MagneticSeparation.captureFraction(1.0, 0.75);
        assertTrue(strongMineral > weakMineral * 5,
                "a ferromagnet must be captured far more readily than a paramagnet");
    }

    /**
     * The heart of it: raising the field lowers the cut point, so material that was
     * ignored starts coming along. Without this the dial cannot have a downside.
     */
    @Test
    void aStrongerFieldStartsLiftingMiddlings() {
        double atLow = MagneticSeparation.captureFraction(
                MagneticSeparation.MIDDLINGS_SUSCEPTIBILITY, 0.4);
        double atHigh = MagneticSeparation.captureFraction(
                MagneticSeparation.MIDDLINGS_SUSCEPTIBILITY, 0.9);
        assertTrue(atHigh > atLow * 2,
                "middlings capture should climb sharply with field, got "
                        + atLow + " to " + atHigh);
    }

    @Test
    void recoveryClimbsWithField() {
        assertTrue(run(0.9).recovery() > run(0.4).recovery(),
                "a stronger magnet must catch more of the metal");
    }

    /**
     * The property that makes it a choice: grade must not simply track recovery. Past
     * the clean cut, more field costs purity.
     */
    @Test
    void gradeIsNotBestAtMaximumField() {
        double best = 0;
        double bestField = 0;
        for (double field = 0.25; field <= 0.9001; field += 0.05) {
            double grade = run(field).grade();
            if (grade > best) {
                best = grade;
                bestField = field;
            }
        }
        assertTrue(bestField < 0.85,
                "the cleanest concentrate should come from a moderate field, not the "
                        + "strongest one — best was at " + bestField);
        assertTrue(run(bestField).grade() > run(0.9).grade(),
                "turning the field past the optimum must cost grade");
    }

    /** And the trade must be worth something: max field really does catch more. */
    @Test
    void theTradeRunsBothWays() {
        MagneticSeparation.Result clean = run(0.5);
        MagneticSeparation.Result greedy = run(0.9);

        assertTrue(greedy.recovery() > clean.recovery(), "greedy catches more metal");
        assertTrue(greedy.grade() < clean.grade(), "and pays for it in purity");
    }

    /** Mass balance still holds with the new capture model. */
    @Test
    void massIsStillConserved() {
        for (double field = 0.1; field <= 1.0; field += 0.1) {
            MagneticSeparation.Result result = run(field);
            assertEquals(4000.0,
                    result.concentrate().totalMass() + result.tailings().totalMass(), 1e-6);
        }
    }

    /**
     * The wall that creates demand for the chemical tier survives the rewrite: nickel
     * locked in pentlandite is paramagnetic and stays in the tailings at any field.
     */
    @Test
    void noFieldStrengthRecoversPentlandite() {
        OreBody feed = OreBody.of(4000, java.util.Map.of(Mineral.PENTLANDITE, 1.0));
        MagneticSeparation.Result result = MagneticSeparation.separate(feed, 1.0, 0.0, 1.0);
        assertTrue(result.concentrate().massOf(Mineral.PENTLANDITE) < 4000 * 0.15,
                "pentlandite must stay in the tailings whatever the field");
    }
}
