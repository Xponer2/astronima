package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StarFieldTest {

    @Test
    void sameIndexAndSeedIsTheSameStarEveryTime() {
        StarField.Star a = StarField.starAt(42, 7L);
        StarField.Star b = StarField.starAt(42, 7L);
        assertEquals(a, b);
    }

    @Test
    void differentSeedsAreDifferentSkies() {
        StarField.Star a = StarField.starAt(0, 1L);
        StarField.Star b = StarField.starAt(0, 2L);
        assertTrue(a.x() != b.x() || a.y() != b.y() || a.z() != b.z(),
                "two different seeds produced the identical star at index 0");
    }

    @Test
    void everyStarSitsOnTheUnitSphere() {
        for (StarField.Star star : StarField.generate(500, 99L)) {
            double lengthSq = star.x() * star.x() + star.y() * star.y() + star.z() * star.z();
            assertEquals(1.0, lengthSq, 1e-9,
                    "star direction was not unit length: " + star);
        }
    }

    @Test
    void positionsAreNotClumpedAtThePoles() {
        // A naive (theta, phi) sampling clumps stars near z = +-1. The z-coordinate of a
        // correctly uniform sphere sample is itself uniform on [-1, 1], so its own mean should
        // sit near zero and its extremes should not all crowd one end.
        List<StarField.Star> stars = StarField.generate(4000, 11L);
        double sumZ = 0;
        int nearPole = 0;
        for (StarField.Star star : stars) {
            sumZ += star.z();
            if (Math.abs(star.z()) > 0.98) {
                nearPole++;
            }
        }
        double meanZ = sumZ / stars.size();
        assertTrue(Math.abs(meanZ) < 0.05, "mean z should be near zero for a uniform sphere, was " + meanZ);
        // A uniform-in-z distribution puts about 2% of stars in |z| > 0.98 by construction;
        // a pole-clumped (naive angle) sampling would put far more there.
        assertTrue(nearPole < stars.size() * 0.06,
                "too many stars crowded near the poles: " + nearPole + " of " + stars.size());
    }

    @Test
    void brightnessIsSkewedTowardFaint() {
        // The whole point of a magnitude distribution (design/vfx-craft.md's own diagnosis of
        // "no scale contrast"): the brightest star must stand out from the typical one, not sit
        // within a similar range of it.
        List<StarField.Star> stars = StarField.generate(2000, 5L);
        double[] sorted = stars.stream().mapToDouble(StarField.Star::brightness01).sorted().toArray();
        double median = sorted[sorted.length / 2];
        double brightest = sorted[sorted.length - 1];
        assertTrue(brightest > median * 5,
                "brightest star (" + brightest + ") should dwarf the median (" + median + ")");
    }

    @Test
    void brightnessStaysWithinItsDeclaredRange() {
        for (StarField.Star star : StarField.generate(500, 3L)) {
            assertTrue(star.brightness01() >= 0.0 && star.brightness01() <= 1.0,
                    "brightness out of 0..1: " + star.brightness01());
        }
    }

    @Test
    void coloursSpanFromRedThroughToBlueWhite() {
        // BlackBody.rgb saturates blue near 6600K and the whole visible range keeps some red -
        // the real signal that colour actually varies is the blue channel spreading, not
        // collapsing to one value across the population.
        List<StarField.Star> stars = StarField.generate(3000, 21L);
        int minBlue = 255;
        int maxBlue = 0;
        for (StarField.Star star : stars) {
            int blue = star.colorRgb() & 0xFF;
            minBlue = Math.min(minBlue, blue);
            maxBlue = Math.max(maxBlue, blue);
        }
        assertTrue(maxBlue - minBlue > 80,
                "star colours barely varied: blue channel ranged " + minBlue + ".." + maxBlue);
    }

    @Test
    void populationIsDominatedByCoolerStars() {
        // TEMPERATURE_SKEW should make the roll land below the midpoint more often than above
        // it - a real sky is not half blue giants. Read temperatureK directly rather than
        // reconstruct it from colour: BlackBody.rgb saturates blue at 6600 K, so any proxy
        // built from colour alone cannot tell a 7000 K star from a 30000 K one.
        List<StarField.Star> stars = StarField.generate(2000, 13L);
        double midpoint = (StarField.MIN_TEMPERATURE_K + StarField.MAX_TEMPERATURE_K) / 2.0;
        long belowMidpoint = stars.stream().filter(s -> s.temperatureK() < midpoint).count();
        assertTrue(belowMidpoint > stars.size() * 0.7,
                "expected most stars to read cooler than the midpoint, got "
                        + belowMidpoint + " of " + stars.size());
    }

    @Test
    void generateProducesExactlyTheRequestedCount() {
        assertEquals(250, StarField.generate(250, 1L).size());
    }
}
