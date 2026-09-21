package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/asteroid-body-resources.md §3. A probability that only ever raises
 * itself, and only when the geometry actually demands it.
 */
class ResourceFloorTest {

    @Test
    void leavesAnAlreadyGenerousProbabilityUntouched() {
        // A huge band relative to the floor: the base probability alone already clears it.
        double result = ResourceFloor.probabilityForFloor(10_000_000, 50_000, 0.010);
        assertEquals(0.010, result, 1.0e-12,
                "a probability that already clears the floor should not be raised at all");
    }

    @Test
    void raisesAProbabilityThatWouldFallShort() {
        // A small band: 0.001 * 1000 = 1, far short of a 500 floor.
        double result = ResourceFloor.probabilityForFloor(1_000, 500, 0.001);
        assertEquals(0.5, result, 1.0e-12,
                "the floor should have been reached exactly (500 / 1000), not merely approached");
    }

    @Test
    void neverReturnsLessThanTheBaseProbability() {
        // A floor so low the base already vastly exceeds it - max() must still pick the base.
        double result = ResourceFloor.probabilityForFloor(1_000_000, 1, 0.22);
        assertEquals(0.22, result, 1.0e-12);
    }

    @Test
    void aZeroOrNegativeBandVolumeFallsBackToTheBaseRatherThanDividingByIt() {
        assertEquals(0.010, ResourceFloor.probabilityForFloor(0, 50_000, 0.010), 1.0e-12,
                "dividing by a zero band volume must not happen - this is the guard against it");
        assertEquals(0.010, ResourceFloor.probabilityForFloor(-5, 50_000, 0.010), 1.0e-12);
    }

    @Test
    void theFloorScalesInverselyWithBandVolume() {
        // Half the band volume for the same floor should demand double the probability.
        double smaller = ResourceFloor.probabilityForFloor(1_000, 500, 0.001);
        double larger = ResourceFloor.probabilityForFloor(2_000, 500, 0.001);
        assertTrue(smaller > larger,
                "a smaller eligible band should need a higher per-block chance to hit the same"
                        + " total, not a lower one");
    }
}
