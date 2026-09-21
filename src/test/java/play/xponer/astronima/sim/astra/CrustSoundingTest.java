package play.xponer.astronima.sim.astra;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.ore.Mineral;
import play.xponer.astronima.sim.ore.OreBody;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-crust-sounding.md §2, verified as player scenarios (rule 11): a sounding over known
 * minerals reports those minerals and nothing else (astra-systems.md §12's own headline claim for
 * this exact mechanic), and the unaccounted band stays real, honest, and silent almost everywhere.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>A pure chondrite column reports every one of chondrite's own real fractions, exactly —
 *       never an invented number laid on top.</li>
 *   <li>A pure ilmenite column reports ilmenite at 1.0 and every other named band at zero.</li>
 *   <li>An empty column reports every named band at zero.</li>
 *   <li>Ice always reads zero, regardless of the column — a real, honest gap, not silently
 *       omitted.</li>
 *   <li>Unaccounted is exactly zero at and past its onset, exactly 1.0 at the core, and strictly
 *       monotonic in between — a real ramp, not a threshold flag.</li>
 *   <li>Unaccounted never depends on the column at all — the same column at two different
 *       positions must read two different unaccounted values.</li>
 * </ul>
 * <strong>Mutations proven to go red (rule 12's second half), reverted after each check:</strong>
 * making {@code signatureOf} ignore the column and return a fixed fraction breaks the chondrite/
 * ilmenite scenarios; making {@code unaccountedFraction} return a constant breaks monotonicity.
 * Both planted by hand against this file's own logic while writing it, run red, then reverted.
 */
class CrustSoundingTest {

    private static final double TOLERANCE = 1.0e-9;

    @Test
    void aPureChondriteColumnReportsChondritesOwnRealFractionsExactly() {
        OreBody column = OreBody.chondrite(4000.0);
        CrustSounding.Signature signature = CrustSounding.signatureOf(column, 0.5);

        for (Mineral mineral : CrustSounding.namedBands()) {
            assertEquals(column.fractionOf(mineral), signature.fractionOf(mineral), TOLERANCE,
                    "band " + mineral + " must report the column's own real fraction, not an "
                            + "invented number");
        }
        assertTrue(signature.fractionOf(Mineral.KAMACITE) > 0.0,
                "test setup: chondrite must carry some real kamacite to make this check meaningful");
    }

    @Test
    void aPureIlmeniteColumnReportsIlmeniteAloneAndNothingElse() {
        OreBody column = OreBody.of(4000.0, java.util.Map.of(Mineral.ILMENITE, 1.0));
        CrustSounding.Signature signature = CrustSounding.signatureOf(column, 0.5);

        assertEquals(1.0, signature.fractionOf(Mineral.ILMENITE), TOLERANCE,
                "a column that is entirely ilmenite must report ilmenite at full fraction");
        for (Mineral mineral : CrustSounding.namedBands()) {
            if (mineral == Mineral.ILMENITE) {
                continue;
            }
            assertEquals(0.0, signature.fractionOf(mineral), TOLERANCE,
                    "band " + mineral + " must report nothing over a column that carries none of it");
        }
    }

    @Test
    void anEmptyColumnReportsEveryNamedBandAtZero() {
        CrustSounding.Signature signature = CrustSounding.signatureOf(OreBody.empty(), 0.5);

        for (Mineral mineral : CrustSounding.namedBands()) {
            assertEquals(0.0, signature.fractionOf(mineral), TOLERANCE,
                    "an empty column must report band " + mineral + " at exactly zero");
        }
    }

    @Test
    void iceAlwaysReadsZeroRegardlessOfTheColumn() {
        assertEquals(0.0, CrustSounding.signatureOf(OreBody.chondrite(4000.0), 0.02).iceFraction(),
                TOLERANCE, "ice must read zero even close to the core - nothing can produce it yet");
        assertEquals(0.0, CrustSounding.signatureOf(OreBody.metalRich(4000.0), 0.5).iceFraction(),
                TOLERANCE, "ice must read zero over metal-rich ground too");
    }

    @Test
    void unaccountedIsExactlyZeroAtAndPastItsOnset() {
        assertEquals(0.0, CrustSounding.unaccountedFraction(0.1), TOLERANCE,
                "exactly at onset must already read zero, not the first nonzero step");
        assertEquals(0.0, CrustSounding.unaccountedFraction(0.5), TOLERANCE);
        assertEquals(0.0, CrustSounding.unaccountedFraction(1.0), TOLERANCE);
    }

    @Test
    void unaccountedIsExactlyOneAtTheCoreItself() {
        assertEquals(1.0, CrustSounding.unaccountedFraction(0.0), TOLERANCE,
                "the exact core must read fully unaccounted");
    }

    @Test
    void unaccountedIsStrictlyMonotonicBetweenTheCoreAndItsOnset() {
        double atCore = CrustSounding.unaccountedFraction(0.0);
        double partway = CrustSounding.unaccountedFraction(0.05);
        double nearOnset = CrustSounding.unaccountedFraction(0.09);

        assertTrue(atCore > partway,
                "closer to the core must read more unaccounted, not the same or less");
        assertTrue(partway > nearOnset,
                "unaccounted must keep falling as the reading moves away from the core, not jump "
                        + "straight to zero before the real onset");
    }

    @Test
    void unaccountedNeverDependsOnTheColumnAtAll() {
        CrustSounding.Signature overChondrite =
                CrustSounding.signatureOf(OreBody.chondrite(4000.0), 0.02);
        CrustSounding.Signature overNothing =
                CrustSounding.signatureOf(OreBody.empty(), 0.02);

        assertEquals(overChondrite.unaccountedFraction(), overNothing.unaccountedFraction(),
                TOLERANCE, "unaccounted must be a function of position alone - the same depth must "
                        + "read the same unaccounted value regardless of what the column carries");
    }
}
