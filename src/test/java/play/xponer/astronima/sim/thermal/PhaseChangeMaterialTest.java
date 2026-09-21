package play.xponer.astronima.sim.thermal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Plan (rule 12): design/phase-change-blocks.md §6. */
class PhaseChangeMaterialTest {

    private static final double CAPACITY_J_PER_K = 1_000_000.0;
    private static final double MASS_KG = PhaseChangeMaterial.MASS_PER_BLOCK_KG;

    @Test
    void belowTheMeltPointWithNothingMeltedNothingHappens() {
        // meltFraction 0 (fully frozen already) is the only "below the melt point" case with
        // nothing left to release - any melted fraction at all would correctly start releasing
        // latent heat instead, which is exactly what the mirror tests below check.
        var step = PhaseChangeMaterial.step(300.0, 0.0, MASS_KG, CAPACITY_J_PER_K);
        assertEquals(300.0, step.temperatureK());
        assertEquals(0.0, step.meltFraction());
    }

    @Test
    void warmingThroughTheMeltPointBanksTheOvershootAsLatentHeatExactly() {
        // A small overshoot, well inside the block's remaining latent capacity (0.9 * 2 kg *
        // 200,000 J/kg = 360,000 J here) - large enough to move the fraction, nowhere near
        // enough to fully melt it and spill into the "leftover passes through" case below.
        double observedT = PhaseChangeMaterial.MELT_POINT_K + 0.05;
        var step = PhaseChangeMaterial.step(observedT, 0.1, MASS_KG, CAPACITY_J_PER_K);
        assertEquals(PhaseChangeMaterial.MELT_POINT_K, step.temperatureK(),
                "unmelted capacity remains, so the room must be pinned at the melt point");
        double overshootJ = (observedT - PhaseChangeMaterial.MELT_POINT_K) * CAPACITY_J_PER_K;
        double expectedFraction = 0.1 + overshootJ / (MASS_KG * PhaseChangeMaterial.LATENT_HEAT_J_PER_KG);
        assertEquals(expectedFraction, step.meltFraction(), 1e-12);
    }

    @Test
    void aFullyMeltedBlockLetsTheTemperatureStraightThrough() {
        double observedT = PhaseChangeMaterial.MELT_POINT_K + 5.0;
        var step = PhaseChangeMaterial.step(observedT, 1.0, MASS_KG, CAPACITY_J_PER_K);
        assertEquals(observedT, step.temperatureK(),
                "no latent capacity left to spend, so the room must keep the heat it was given");
        assertEquals(1.0, step.meltFraction());
    }

    @Test
    void coolingThroughTheMeltPointIsTheExactMirrorOfWarming() {
        // A small deficit, well inside the block's remaining latent capacity (0.9 * 2 kg *
        // 200,000 J/kg = 360,000 J here) - same reasoning as the warming test above, mirrored.
        double observedT = PhaseChangeMaterial.MELT_POINT_K - 0.05;
        var step = PhaseChangeMaterial.step(observedT, 0.9, MASS_KG, CAPACITY_J_PER_K);
        assertEquals(PhaseChangeMaterial.MELT_POINT_K, step.temperatureK(),
                "unfrozen capacity remains, so the room must be pinned at the melt point");
        double deficitJ = (PhaseChangeMaterial.MELT_POINT_K - observedT) * CAPACITY_J_PER_K;
        double expectedFraction = 0.9 - deficitJ / (MASS_KG * PhaseChangeMaterial.LATENT_HEAT_J_PER_KG);
        assertEquals(expectedFraction, step.meltFraction(), 1e-12);
    }

    @Test
    void aFullyFrozenBlockLetsCoolingStraightThrough() {
        double observedT = PhaseChangeMaterial.MELT_POINT_K - 5.0;
        var step = PhaseChangeMaterial.step(observedT, 0.0, MASS_KG, CAPACITY_J_PER_K);
        assertEquals(observedT, step.temperatureK(),
                "no latent capacity left to release, so the room must keep falling");
        assertEquals(0.0, step.meltFraction());
    }

    @Test
    void anOvershootBiggerThanRemainingCapacitySpendsItAllAndLetsTheRestThrough() {
        // Only a fifth of the block's latent capacity is left to melt.
        double meltFraction = 0.8;
        double latentCapacityJ = MASS_KG * PhaseChangeMaterial.LATENT_HEAT_J_PER_KG;
        double neededToFullyMeltJ = (1.0 - meltFraction) * latentCapacityJ;
        // An observed temperature whose implied overshoot is twice what remains can melt.
        double overshootJ = neededToFullyMeltJ * 2;
        double observedT = PhaseChangeMaterial.MELT_POINT_K + overshootJ / CAPACITY_J_PER_K;

        var step = PhaseChangeMaterial.step(observedT, meltFraction, MASS_KG, CAPACITY_J_PER_K);
        assertEquals(1.0, step.meltFraction(), "the block's own remaining capacity is fully spent");
        double leftoverJ = overshootJ - neededToFullyMeltJ;
        double expectedT = PhaseChangeMaterial.MELT_POINT_K + leftoverJ / CAPACITY_J_PER_K;
        assertEquals(expectedT, step.temperatureK(), 1e-9,
                "the joules left after fully melting must still raise the room's temperature");
    }

    @Test
    void aDeficitBiggerThanRemainingCapacitySpendsItAllAndLetsTheRestThrough() {
        double meltFraction = 0.2;
        double latentCapacityJ = MASS_KG * PhaseChangeMaterial.LATENT_HEAT_J_PER_KG;
        double neededToFullyFreezeJ = meltFraction * latentCapacityJ;
        double deficitJ = neededToFullyFreezeJ * 2;
        double observedT = PhaseChangeMaterial.MELT_POINT_K - deficitJ / CAPACITY_J_PER_K;

        var step = PhaseChangeMaterial.step(observedT, meltFraction, MASS_KG, CAPACITY_J_PER_K);
        assertEquals(0.0, step.meltFraction(), "the block's own remaining capacity is fully spent");
        double leftoverJ = deficitJ - neededToFullyFreezeJ;
        double expectedT = PhaseChangeMaterial.MELT_POINT_K - leftoverJ / CAPACITY_J_PER_K;
        assertEquals(expectedT, step.temperatureK(), 1e-9,
                "the joules left after fully freezing must still lower the room's temperature");
    }

    @Test
    void sittingExactlyAtTheMeltPointWithHeadroomLeftDoesNotSpuriouslyMelt() {
        var step = PhaseChangeMaterial.step(PhaseChangeMaterial.MELT_POINT_K, 0.5, MASS_KG,
                CAPACITY_J_PER_K);
        assertEquals(PhaseChangeMaterial.MELT_POINT_K, step.temperatureK());
        assertEquals(0.5, step.meltFraction(),
                "a room sitting exactly at the melt point has crossed nothing yet, so no fraction "
                        + "of it should already read as melted");
    }
}
