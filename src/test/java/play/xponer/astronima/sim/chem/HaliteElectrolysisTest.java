package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Downs cell's own chemistry, independent of the block entity — see
 * {@code design/halogens.md} §1 and §5.
 */
class HaliteElectrolysisTest {

    /**
     * <em>"Feed it a full charge at rate 1."</em> The real 2:1 mole ratio (2 NaCl -> 2 Na + Cl2)
     * has to come out exact, and the charge has to actually empty.
     */
    @Test
    void aFullChargeAtFullRateYieldsTheRealTwoToOneRatio() {
        HaliteElectrolysis.Charge charge = HaliteElectrolysis.Charge.of(200.0);
        double haliteMol = 200.0 / HaliteElectrolysis.MOLAR_MASS_NACL;

        HaliteElectrolysis.Step whole = HaliteElectrolysis.step(charge, 1.0);

        assertTrue(whole.charge().isSpent(), "a rate of 1.0 should convert the whole charge");
        assertEquals(haliteMol, whole.sodiumMol(), 1e-9,
                "1 mol Na per 1 mol NaCl (2 NaCl -> 2 Na + Cl2)");
        assertEquals(haliteMol / 2.0, whole.cl2Mol(), 1e-9,
                "1 mol Cl2 per 2 mol NaCl - half the sodium yield, exactly");
        assertEquals(2.0, whole.sodiumMol() / whole.cl2Mol(), 1e-9,
                "the real Downs-process mole ratio: twice as much sodium as chlorine");
    }

    /** A partial rate scales linearly, the same shape every sibling {@code step} uses. */
    @Test
    void aPartialRateScalesLinearly() {
        HaliteElectrolysis.Charge charge = HaliteElectrolysis.Charge.of(400.0);

        HaliteElectrolysis.Step quarter = HaliteElectrolysis.step(charge, 0.25);
        HaliteElectrolysis.Step whole = HaliteElectrolysis.step(charge, 1.0);

        assertEquals(whole.sodiumMol() * 0.25, quarter.sodiumMol(), 1e-9);
        assertEquals(whole.cl2Mol() * 0.25, quarter.cl2Mol(), 1e-9);
    }

    /** Mass conservation: whatever leaves as sodium and chlorine is exactly what the charge lost. */
    @Test
    void massIsConservedAcrossRepeatedSteps() {
        HaliteElectrolysis.Charge charge = HaliteElectrolysis.Charge.of(1000.0);
        double naMol = 0;
        double cl2Mol = 0;
        for (int step = 0; step < 200 && !charge.isSpent(); step++) {
            HaliteElectrolysis.Step result = HaliteElectrolysis.step(charge, 0.05);
            naMol += result.sodiumMol();
            cl2Mol += result.cl2Mol();
            charge = result.charge();
        }

        double naGrams = naMol * HaliteElectrolysis.MOLAR_MASS_NA;
        double haliteConsumedGrams = naMol * HaliteElectrolysis.MOLAR_MASS_NACL;
        assertEquals(1000.0 - charge.remainingHaliteGrams(), haliteConsumedGrams, 0.01,
                "the halite consumed must match exactly what the reaction accounts for");
        assertTrue(naGrams > 0 && cl2Mol > 0, "200 steps at 5% each should have produced both"
                + " products - this test would mean nothing if nothing moved");
    }

    /** An empty/spent charge yields nothing, never negative. */
    @Test
    void aSpentChargeYieldsNothing() {
        HaliteElectrolysis.Charge empty = HaliteElectrolysis.Charge.empty();
        assertTrue(empty.isSpent());

        HaliteElectrolysis.Step step = HaliteElectrolysis.step(empty, 1.0);
        assertEquals(0.0, step.sodiumMol(), 1e-12);
        assertEquals(0.0, step.cl2Mol(), 1e-12);
    }

    /** A rate of zero moves nothing, however the charge is loaded. */
    @Test
    void zeroRateMovesNothing() {
        HaliteElectrolysis.Charge charge = HaliteElectrolysis.Charge.of(500.0);
        HaliteElectrolysis.Step step = HaliteElectrolysis.step(charge, 0);

        assertEquals(0.0, step.sodiumMol(), 1e-12);
        assertEquals(0.0, step.cl2Mol(), 1e-12);
        assertEquals(500.0, step.charge().remainingHaliteGrams(), 1e-9);
    }

    /** A negative or over-1 rate clamps, the same as every sibling {@code step}. */
    @Test
    void rateClampsToZeroOneRange() {
        HaliteElectrolysis.Charge charge = HaliteElectrolysis.Charge.of(300.0);

        HaliteElectrolysis.Step overOne = HaliteElectrolysis.step(charge, 5.0);
        HaliteElectrolysis.Step full = HaliteElectrolysis.step(charge, 1.0);
        assertEquals(full.sodiumMol(), overOne.sodiumMol(), 1e-9);

        HaliteElectrolysis.Step negative = HaliteElectrolysis.step(charge, -2.0);
        assertEquals(0.0, negative.sodiumMol(), 1e-12);
    }
}
