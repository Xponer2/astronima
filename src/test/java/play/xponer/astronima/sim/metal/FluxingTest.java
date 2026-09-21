package play.xponer.astronima.sim.metal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real MgO-flux gangue removal — see design/iron-smelter.md. */
class FluxingTest {

    private static final double ORE_GRAMS = 1000.0;

    @Test
    void noOreYieldsNothing() {
        Fluxing.Batch batch = Fluxing.smelt(0.0, 100.0);
        assertEquals(0.0, batch.ironGrams());
        assertEquals(0.0, batch.slagGrams());
        assertEquals(0.0, batch.fluxRatio());
    }

    @Test
    void noFluxStillYieldsCrudeIronNotNothing() {
        Fluxing.Batch batch = Fluxing.smelt(ORE_GRAMS, 0.0);
        double expectedCrude = ORE_GRAMS * Fluxing.IRON_FRACTION_OF_HEMATITE
                * Fluxing.UNFLUXED_IRON_FRACTION;
        assertEquals(expectedCrude, batch.ironGrams(), 1e-6,
                "real bloomery iron predates flux - an unfluxed batch should be dirty, not empty");
        assertEquals(0.0, batch.slagGrams(), 1e-6, "no flux reacted, so no slag formed");
    }

    @Test
    void stoichiometricFluxReachesFullIronYield() {
        double neededFlux = ORE_GRAMS * Fluxing.GANGUE_FRACTION_OF_HEMATITE
                * (Fluxing.FLUX_MOLAR_MASS / Fluxing.GANGUE_MOLAR_MASS);
        Fluxing.Batch batch = Fluxing.smelt(ORE_GRAMS, neededFlux);
        assertEquals(1.0, batch.fluxRatio(), 1e-6);
        double expectedFull = ORE_GRAMS * Fluxing.IRON_FRACTION_OF_HEMATITE;
        assertEquals(expectedFull, batch.ironGrams(), 1e-6);
    }

    @Test
    void excessFluxDoesNotHelpFurther() {
        double neededFlux = ORE_GRAMS * Fluxing.GANGUE_FRACTION_OF_HEMATITE
                * (Fluxing.FLUX_MOLAR_MASS / Fluxing.GANGUE_MOLAR_MASS);
        Fluxing.Batch exact = Fluxing.smelt(ORE_GRAMS, neededFlux);
        Fluxing.Batch excess = Fluxing.smelt(ORE_GRAMS, neededFlux * 10);
        assertEquals(exact.ironGrams(), excess.ironGrams(), 1e-6);
        assertEquals(exact.slagGrams(), excess.slagGrams(), 1e-6,
                "flux beyond what the gangue needs should not react into more slag either");
        assertEquals(1.0, excess.fluxRatio());
    }

    @Test
    void ironYieldRisesMonotonicallyWithFlux() {
        double neededFlux = ORE_GRAMS * Fluxing.GANGUE_FRACTION_OF_HEMATITE
                * (Fluxing.FLUX_MOLAR_MASS / Fluxing.GANGUE_MOLAR_MASS);
        double previous = -1;
        for (double fraction = 0.0; fraction <= 1.0; fraction += 0.1) {
            Fluxing.Batch batch = Fluxing.smelt(ORE_GRAMS, neededFlux * fraction);
            assertTrue(batch.ironGrams() >= previous,
                    "more flux should never yield less iron (at fraction " + fraction + ")");
            previous = batch.ironGrams();
        }
    }

    @Test
    void slagScalesWithHowMuchFluxActuallyReacted() {
        double neededFlux = ORE_GRAMS * Fluxing.GANGUE_FRACTION_OF_HEMATITE
                * (Fluxing.FLUX_MOLAR_MASS / Fluxing.GANGUE_MOLAR_MASS);
        Fluxing.Batch half = Fluxing.smelt(ORE_GRAMS, neededFlux * 0.5);
        Fluxing.Batch full = Fluxing.smelt(ORE_GRAMS, neededFlux);
        assertEquals(0.5, half.fluxRatio(), 1e-6);
        assertEquals(full.slagGrams() * 0.5, half.slagGrams(), 1e-6);
    }

    @Test
    void moreOreNeverYieldsLessIronAtTheSameFluxRatio() {
        Fluxing.Batch small = Fluxing.smelt(500.0, 500.0);
        Fluxing.Batch large = Fluxing.smelt(2000.0, 2000.0);
        assertTrue(large.ironGrams() > small.ironGrams());
    }

    @Test
    void ironAndSlagNeverExceedTheOreItCameFrom() {
        Fluxing.Batch batch = Fluxing.smelt(ORE_GRAMS, ORE_GRAMS);
        assertTrue(batch.ironGrams() + batch.slagGrams() < ORE_GRAMS,
                "iron plus slag should be a real subset of the ore's own mass, not exceed it");
    }
}
