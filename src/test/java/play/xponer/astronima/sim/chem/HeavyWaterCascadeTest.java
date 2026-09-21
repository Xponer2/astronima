package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The isotope cascade's own maths, independent of any block — see {@code design/heavy-water.md}
 * §2/§6. Every claim the design doc makes about the real numbers is checked here, not just stated
 * in prose.
 */
class HeavyWaterCascadeTest {

    /** Zero stages does nothing — the starting fraction comes back unchanged. */
    @Test
    void zeroStagesLeavesTheFractionUntouched() {
        assertEquals(HeavyWaterCascade.NATURAL_D2O_FRACTION,
                HeavyWaterCascade.fractionAfterStages(HeavyWaterCascade.NATURAL_D2O_FRACTION, 0),
                1e-12, "no stages run, so nothing should have changed");
    }

    /**
     * One stage matches the ratio formula the design doc derives, computed independently here
     * rather than by calling back into the production method for its own expected value.
     */
    @Test
    void oneStageMatchesTheRatioFormulaByHand() {
        double start = HeavyWaterCascade.NATURAL_D2O_FRACTION;
        double ratio = start / (1.0 - start);
        double expectedRatio = ratio * HeavyWaterCascade.ELECTROLYTIC_SEPARATION_FACTOR;
        double expectedFraction = expectedRatio / (1.0 + expectedRatio);

        assertEquals(expectedFraction, HeavyWaterCascade.fractionAfterStages(start, 1), 1e-9,
                "one stage should multiply the D2O:H2O ratio by the separation factor, "
                        + "not add a fixed amount to the fraction");
    }

    /** A cascade can never run backwards: every added stage strictly increases the fraction. */
    @Test
    void everyAdditionalStageStrictlyIncreasesTheFraction() {
        double fraction = HeavyWaterCascade.NATURAL_D2O_FRACTION;
        for (int stage = 1; stage <= 12; stage++) {
            double next = HeavyWaterCascade.fractionAfterStages(HeavyWaterCascade.NATURAL_D2O_FRACTION,
                    stage);
            assertTrue(next > fraction,
                    "stage " + stage + " (" + next + ") should be strictly richer than stage "
                            + (stage - 1) + " (" + fraction + ")");
            fraction = next;
        }
    }

    /**
     * The design doc's own headline claim: eight real electrolytic stages from natural water
     * cross 99.5% D2O, and seven do not. If this ever fails, the doc's own worked example (and
     * the in-game pacing it promises) is wrong, not just the test.
     */
    @Test
    void eightStagesFromNaturalWaterCrossNinetyNinePointFivePercent() {
        double afterSeven = HeavyWaterCascade.fractionAfterStages(
                HeavyWaterCascade.NATURAL_D2O_FRACTION, 7);
        double afterEight = HeavyWaterCascade.fractionAfterStages(
                HeavyWaterCascade.NATURAL_D2O_FRACTION, 8);

        assertTrue(afterSeven < 0.995, "seven stages (" + afterSeven + ") should not yet be"
                + " reactor-grade — the eighth stage is the one that matters");
        assertTrue(afterEight >= 0.995, "eight stages (" + afterEight + ") should cross 99.5%"
                + " D2O, the design doc's own worked example");
    }

    /** However many stages run, the fraction stays a real fraction — never negative, never past 1. */
    @Test
    void neverExceedsValidFractionBoundsEvenAtExtremeStageCounts() {
        for (int stages : new int[] {0, 1, 8, 20, 100, 1000}) {
            double fraction = HeavyWaterCascade.fractionAfterStages(
                    HeavyWaterCascade.NATURAL_D2O_FRACTION, stages);
            assertTrue(fraction >= 0.0 && fraction <= 1.0,
                    stages + " stages produced an out-of-range fraction: " + fraction);
        }
    }

    /** The volume side of the cascade: a small batch still consumes its declared floor of one
     *  bottle, never zero — free enrichment from nothing fed in would be the actual exploit. */
    @Test
    void aPartialBatchStillConsumesAtLeastOneBottle() {
        for (int fed = 1; fed <= 4; fed++) {
            assertEquals(1, HeavyWaterCascade.bottlesConsumedFor(fed),
                    "feeding " + fed + " bottles should still cost the declared floor of one");
        }
    }

    /** Matches the design doc's own worked examples for the output-fraction-per-stage constant. */
    @Test
    void bottlesConsumedMatchesTheDeclaredOutputFractionPerStage() {
        assertEquals(2, HeavyWaterCascade.bottlesConsumedFor(10),
                "ten bottles at one-fifth per stage should consume two");
        assertEquals(7, HeavyWaterCascade.bottlesConsumedFor(39),
                "thirty-nine bottles at one-fifth per stage should consume seven, not eight — "
                        + "this floors rather than rounds");
    }
}
