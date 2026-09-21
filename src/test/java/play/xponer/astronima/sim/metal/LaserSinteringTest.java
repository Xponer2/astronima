package play.xponer.astronima.sim.metal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The selective-laser-sintering process window — the first control in the mod that is a plane, not
 * a line. These pin that the four regimes land where the real volumetric-energy-density physics
 * puts them, and, above all, that the two dials do not collapse into one: the same energy density
 * reached fast versus slow gives a <em>different</em> part.
 *
 * <p>Powers and speeds here were computed against the model's own arithmetic in Python before the
 * test was written, not read back out of it (rule 19).
 */
class LaserSinteringTest {

    /** VED = P/(v·h·t): a plain arithmetic check, so the rest of the model rests on a known number. */
    @Test
    void energyDensityIsPowerOverSweptVolumeRate() {
        // 120 W at 600 mm/s, 0.1 mm hatch, 0.03 mm layer -> 120 / (600·0.1·0.03) = 66.7 J/mm³.
        assertEquals(66.67, LaserSintering.energyDensity(120, 600), 0.1);
    }

    /** Each corner of the process plane is the regime the VED window and the balling limit predict. */
    @Test
    void eachCornerOfThePlaneIsItsPredictedRegime() {
        assertEquals(LaserSintering.Regime.SOUND, LaserSintering.regime(120, 600),
                "energy in the window and speed under the balling limit prints a sound part");
        assertEquals(LaserSintering.Regime.LACK_OF_FUSION, LaserSintering.regime(60, 900),
                "too little energy leaves the powder unmelted");
        assertEquals(LaserSintering.Regime.KEYHOLING, LaserSintering.regime(300, 500),
                "too much energy vaporises the pool into keyhole porosity");
        assertEquals(LaserSintering.Regime.BALLING, LaserSintering.regime(280, 1600),
                "scanned too fast the track beads up, even with the energy in the window");
    }

    /**
     * The row the whole machine turns on (rule 8): the <em>same</em> energy density, reached fast
     * versus slow, gives a different part. If this failed the two dials would be one and the
     * printer would be the retort with a laser.
     *
     * <p>Mutation guard: drop the balling term from soundness and the fast pass prints just as
     * well as the slow one, and this goes red.
     */
    @Test
    void theSameEnergyReachedTooFastBallsInsteadOfPrinting() {
        // Both deliver VED = 50 J/mm³ — identical energy per mm³.
        assertEquals(LaserSintering.energyDensity(240, 1600),
                LaserSintering.energyDensity(90, 600), 0.5);

        assertTrue(LaserSintering.isSound(90, 600),
                "run slow, the same energy prints a sound part");
        assertTrue(!LaserSintering.isSound(240, 1600),
                "run fast, the identical energy balls the track and ruins the part");
    }

    /**
     * The keyhole rollover: past the window more energy makes the part <em>worse</em>, not better.
     *
     * <p>Mutation guard: remove the rollover so density only ever rises with VED, and this goes red.
     */
    @Test
    void tooMuchEnergyKeyholesRatherThanImproving() {
        double inWindow = LaserSintering.relativeDensity(120, 600);   // VED 66.7
        double wayOver = LaserSintering.relativeDensity(300, 500);    // VED 200
        assertTrue(wayOver < inWindow,
                "keyholing must cost density, not buy it: over=" + wayOver + " window=" + inWindow);
        assertEquals(LaserSintering.FULL_DENSITY, inWindow, 1e-9,
                "a part in the window reaches full density");
    }

    /**
     * A sound pocket exists in the plane, and it is neither the whole plane nor a single point — a
     * window too wide makes the two dials a formality, too narrow makes the machine unusable.
     */
    @Test
    void thereIsASoundPocketThatIsNeitherEmptyNorTheWholePlane() {
        int sound = 0;
        int total = 0;
        for (double p = 50; p <= 400; p += 25) {
            for (double v = 200; v <= 2000; v += 100) {
                total++;
                if (LaserSintering.isSound(p, v)) {
                    sound++;
                }
            }
        }
        double fraction = sound / (double) total;
        assertTrue(fraction > 0.05 && fraction < 0.6,
                "the sound pocket should be a real but demanding fraction of the plane, got "
                        + fraction);
    }
}
