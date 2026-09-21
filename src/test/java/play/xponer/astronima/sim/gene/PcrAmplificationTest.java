package play.xponer.astronima.sim.gene;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PcrAmplificationTest {

    @Test
    void tooShortLeavesTheStrandUnderDenatured() {
        assertEquals(PcrAmplification.Result.UNDER_DENATURED,
                PcrAmplification.run(PcrAmplification.MINIMUM_HOLD_SECONDS - 0.1));
    }

    @Test
    void withinTheRealWindowAmplifies() {
        assertEquals(PcrAmplification.Result.AMPLIFIED,
                PcrAmplification.run((PcrAmplification.MINIMUM_HOLD_SECONDS
                        + PcrAmplification.SAFE_HOLD_SECONDS) / 2));
    }

    @Test
    void tooLongDegradesTheReaction() {
        assertEquals(PcrAmplification.Result.DEGRADED,
                PcrAmplification.run(PcrAmplification.SAFE_HOLD_SECONDS + 0.1));
    }

    /** <em>"I held it for exactly the minimum, right on the line - real, or a false positive?"</em> */
    @Test
    void theRealBoundariesThemselvesAreInsideTheSafeWindow() {
        assertEquals(PcrAmplification.Result.AMPLIFIED,
                PcrAmplification.run(PcrAmplification.MINIMUM_HOLD_SECONDS));
        assertEquals(PcrAmplification.Result.AMPLIFIED,
                PcrAmplification.run(PcrAmplification.SAFE_HOLD_SECONDS));
    }
}
