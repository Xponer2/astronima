package play.xponer.astronima.sim.astra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-field-live.md §1/§4, verified as player scenarios (rule 11): a player standing at
 * the rim feels nothing, a player standing at the core stands in the richest astra on the rock,
 * and a flare genuinely thickens the field rather than only threatening the player through it.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>At the rim (shellCoordinate 1.0), baseline density reads as imperceptible — astra-core.md
 *       §3's own claim, held exactly where the game begins.</li>
 *   <li>At the core (shellCoordinate 0.0), baseline density is at its richest.</li>
 *   <li>Density strictly decreases as shellCoordinate increases, sampled across the whole range —
 *       not just at the two endpoints (asteroid-body.md §8's own "sample more than the ends"
 *       discipline, applied to a new curve over the same coordinate).</li>
 *   <li>A flare at full intensity reads richer than no flare at all, at the same position — the
 *       "feed" half of astra-core.md §2.2's "flares are both feed and threat" must actually move
 *       the reading, not just the threat half.</li>
 *   <li>Zero flare intensity leaves the reading exactly at its unmodulated baseline.</li>
 *   <li>Out-of-range inputs (floating-point slop past either end of [0, 1]) are clamped rather
 *       than producing nonsense (negative density, NaN, or a reading past what the shape allows
 *       for a real position).</li>
 * </ul>
 * <strong>Mutations proven to go red (rule 12's second half), reverted after each check:</strong>
 * flattening the radial term to a constant breaks the monotonicity scenario; removing the flare
 * boost entirely breaks the flare-response scenario. Both were planted by hand against this file's
 * own logic while writing it, run red, then reverted.
 */
class AstraFieldGeometryTest {

    private static final double TOLERANCE = 1.0e-9;

    @Test
    void atTheRimBaselineDensityIsExactlyImperceptible() {
        assertEquals(0.0, AstraFieldGeometry.baselineDensity(1.0, 0.0), TOLERANCE,
                "the rim is where the game begins - astra-core.md §3 promises imperceptible "
                        + "density there, and this must hold exactly, not approximately");
    }

    @Test
    void attTheCoreBaselineDensityIsAtItsRichestWithNoFlare() {
        assertEquals(1.0, AstraFieldGeometry.baselineDensity(0.0, 0.0), TOLERANCE,
                "the core is the richest point on the rock; with no flare boost this is the "
                        + "curve's own unmodulated peak");
    }

    @Test
    void densityStrictlyDecreasesFromCoreToRimAcrossTheWholeRange() {
        double[] shellCoordinates = {0.0, 0.1, 0.25, 0.4, 0.5, 0.6, 0.75, 0.9, 1.0};
        double previous = Double.POSITIVE_INFINITY;
        for (double t : shellCoordinates) {
            double density = AstraFieldGeometry.baselineDensity(t, 0.0);
            assertTrue(density < previous,
                    "density must strictly fall as shellCoordinate rises from " + previous
                            + " toward the rim, but reading at t=" + t + " was " + density
                            + " which did not fall below the previous sample");
            previous = density;
        }
    }

    @Test
    void aFlareAtFullIntensityReadsRicherThanNoFlareAtTheSamePosition() {
        double workingDepth = 0.5;
        double withoutFlare = AstraFieldGeometry.baselineDensity(workingDepth, 0.0);
        double atFlarePeak = AstraFieldGeometry.baselineDensity(workingDepth, 1.0);

        assertTrue(atFlarePeak > withoutFlare,
                "astra-core.md §2.2: flares are both feed and threat - a flare must genuinely "
                        + "thicken the field, not merely threaten the player standing in it");
    }

    @Test
    void zeroFlareIntensityLeavesTheReadingAtItsUnmodulatedBaseline() {
        double workingDepth = 0.3;
        double explicit = AstraFieldGeometry.baselineDensity(workingDepth, 0.0);
        double negativeSlop = AstraFieldGeometry.baselineDensity(workingDepth, -0.0001);

        assertEquals(explicit, negativeSlop, TOLERANCE,
                "a flare intensity of exactly zero, or a hair below it from floating-point "
                        + "slop, must both read as the plain unmodulated baseline");
    }

    @Test
    void outOfRangeInputsAreClampedRatherThanProducingNonsense() {
        double pastTheRim = AstraFieldGeometry.baselineDensity(1.5, 0.0);
        double belowTheCore = AstraFieldGeometry.baselineDensity(-0.2, 0.0);
        double overdrivenFlare = AstraFieldGeometry.baselineDensity(0.5, 5.0);

        assertEquals(0.0, pastTheRim, TOLERANCE,
                "a shellCoordinate past 1.0 must read exactly like the rim, never negative or NaN");
        assertEquals(1.0, belowTheCore, TOLERANCE,
                "a shellCoordinate below 0.0 must read exactly like the core, not extrapolate "
                        + "past it");
        assertEquals(AstraFieldGeometry.baselineDensity(0.5, 1.0), overdrivenFlare, TOLERANCE,
                "a flare intensity above 1.0 must clamp to the same reading as a real flare peak, "
                        + "never boost past it");
    }
}
