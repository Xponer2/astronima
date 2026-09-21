package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/astra-research-m2a.md §4.
 */
class SkyProjectionTest {

    private static final double EPSILON = 1e-9;

    @Test
    void straightUpLandsAtTheTopOfTheChart() {
        var point = SkyProjection.project(new SkyRotation.Vec3(0, 1, 0));
        assertEquals(0.0, point.v(), EPSILON);
    }

    @Test
    void straightDownLandsAtTheBottomOfTheChart() {
        var point = SkyProjection.project(new SkyRotation.Vec3(0, -1, 0));
        assertEquals(1.0, point.v(), EPSILON);
    }

    @Test
    void theFourCardinalAzimuthsSpreadEvenlyAcrossTheChartsWidth() {
        assertEquals(0.5, SkyProjection.project(new SkyRotation.Vec3(1, 0, 0)).u(), EPSILON);
        assertEquals(0.75, SkyProjection.project(new SkyRotation.Vec3(0, 0, 1)).u(), EPSILON);
        assertEquals(1.0, SkyProjection.project(new SkyRotation.Vec3(-1, 0, 0)).u(), EPSILON);
        assertEquals(0.25, SkyProjection.project(new SkyRotation.Vec3(0, 0, -1)).u(), EPSILON);
    }

    @Test
    void allFourCardinalAzimuthsSitOnTheChartsHorizon() {
        assertEquals(0.5, SkyProjection.project(new SkyRotation.Vec3(1, 0, 0)).v(), EPSILON);
        assertEquals(0.5, SkyProjection.project(new SkyRotation.Vec3(0, 0, 1)).v(), EPSILON);
        assertEquals(0.5, SkyProjection.project(new SkyRotation.Vec3(-1, 0, 0)).v(), EPSILON);
        assertEquals(0.5, SkyProjection.project(new SkyRotation.Vec3(0, 0, -1)).v(), EPSILON);
    }

    @Test
    void sweepingFromUpToDownIncreasesVMonotonically() {
        double previous = -1.0;
        for (int i = 0; i <= 10; i++) {
            double y = 1.0 - i * 0.2; // 1.0 down to -1.0
            double v = SkyProjection.project(new SkyRotation.Vec3(0.1, y, 0.1)).v();
            assertTrue(v > previous, "v must strictly increase as the direction sweeps downward");
            previous = v;
        }
    }

    /** Adjacent in reality, opposite ends of the chart — the expected seam, not a bug. */
    @Test
    void directionsOnOppositeSidesOfTheSeamLandAtOppositeEdges() {
        double epsilonAngle = 1e-4;
        var justPastPositiveSide = SkyProjection.project(
                new SkyRotation.Vec3(-Math.cos(epsilonAngle), 0, Math.sin(epsilonAngle)));
        var justPastNegativeSide = SkyProjection.project(
                new SkyRotation.Vec3(-Math.cos(epsilonAngle), 0, -Math.sin(epsilonAngle)));
        assertTrue(justPastPositiveSide.u() > 0.99, "expected near the u=1 edge");
        assertTrue(justPastNegativeSide.u() < 0.01, "expected near the u=0 edge");
    }

    @Test
    void projectionNormalisesItsInput() {
        var unit = SkyProjection.project(new SkyRotation.Vec3(0.6, 0.8, 0.0));
        var scaled = SkyProjection.project(new SkyRotation.Vec3(6.0, 8.0, 0.0));
        assertEquals(unit.u(), scaled.u(), EPSILON);
        assertEquals(unit.v(), scaled.v(), EPSILON);
    }
}
