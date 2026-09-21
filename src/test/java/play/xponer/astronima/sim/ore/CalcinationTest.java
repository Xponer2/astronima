package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real magnesite calcination — see design/carbonate-calcination.md §5. */
class CalcinationTest {

    @Test
    void co2YieldMatchesTheRealMolarMassRatio() {
        double expected = 1000.0 * (44.01 / 84.31);
        assertEquals(expected, Calcination.co2GramsFrom(1000.0), 1e-6);
    }

    @Test
    void oxideYieldMatchesTheRealMolarMassRatio() {
        double expected = 1000.0 * (40.30 / 84.31);
        assertEquals(expected, Calcination.oxideGramsFrom(1000.0), 1e-6);
    }

    /** Calcination loses no mass, it only changes form: oxide plus CO2 should recover the whole
     *  carbonate mass fed in. */
    @Test
    void massBalancesExactly() {
        double fed = 1000.0;
        double recovered = Calcination.co2GramsFrom(fed) + Calcination.oxideGramsFrom(fed);
        assertEquals(fed, recovered, 1e-6,
                "MgO + CO2 should recover the whole carbonate mass - calcination cannot create"
                        + " or destroy matter");
    }

    @Test
    void noFeedYieldsNothing() {
        assertEquals(0.0, Calcination.co2GramsFrom(0.0));
        assertEquals(0.0, Calcination.oxideGramsFrom(0.0));
        assertEquals(0.0, Calcination.co2GramsFrom(-5.0),
                "a nonsense negative feed should not yield negative CO2");
    }

    @Test
    void moreFeedNeverYieldsLess() {
        assertTrue(Calcination.co2GramsFrom(5000.0) > Calcination.co2GramsFrom(500.0));
        assertTrue(Calcination.oxideGramsFrom(5000.0) > Calcination.oxideGramsFrom(500.0));
    }

    @Test
    void belowOnsetNothingBakes() {
        Calcination.Bake bake = Calcination.bake(1000.0, Calcination.ONSET_K - 1.0);
        assertEquals(0.0, bake.mgOGrams());
        assertEquals(0.0, bake.co2Grams());
        assertTrue(!bake.decrepitated());
    }

    @Test
    void conversionRisesLinearlyBetweenOnsetAndComplete() {
        double midpoint = (Calcination.ONSET_K + Calcination.COMPLETE_K) / 2.0;
        assertEquals(0.5, Calcination.conversion(midpoint), 1e-9);
        assertEquals(0.0, Calcination.conversion(Calcination.ONSET_K));
        assertEquals(1.0, Calcination.conversion(Calcination.COMPLETE_K));
    }

    @Test
    void aCleanBakeRecoversTheFullMassBalance() {
        Calcination.Bake bake = Calcination.bake(1000.0, Calcination.COMPLETE_K);
        assertEquals(1000.0, bake.mgOGrams() + bake.co2Grams(), 1e-6,
                "a clean bake below decrepitation should still balance mass exactly");
        assertTrue(!bake.decrepitated());
    }

    @Test
    void decrepitationLosesRealMassRatherThanChangingTheProduct() {
        Calcination.Bake clean = Calcination.bake(1000.0, Calcination.COMPLETE_K);
        Calcination.Bake decrepitated = Calcination.bake(1000.0, Calcination.DECREPITATION_K);
        assertTrue(decrepitated.decrepitated());
        assertTrue(decrepitated.mgOGrams() + decrepitated.co2Grams()
                        < clean.mgOGrams() + clean.co2Grams(),
                "decrepitation should recover less total mass, not the same mass differently"
                        + " split");
        // Still real MgO and CO2 in the same real ratio - decrepitation scatters product, it
        // does not transmute what is left into something else the way chlorine does.
        assertEquals(clean.mgOGrams() / clean.co2Grams(),
                decrepitated.mgOGrams() / decrepitated.co2Grams(), 1e-6);
    }

    @Test
    void co2MolesMatchesTheMolarMass() {
        Calcination.Bake bake = Calcination.bake(1000.0, Calcination.COMPLETE_K);
        assertEquals(bake.co2Grams() / Calcination.CO2_MOLAR_MASS, bake.co2Moles(), 1e-9);
    }
}
