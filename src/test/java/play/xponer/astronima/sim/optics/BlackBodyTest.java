package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlackBodyTest {

    private static int red(int rgb) {
        return (rgb >> 16) & 0xFF;
    }

    private static int green(int rgb) {
        return (rgb >> 8) & 0xFF;
    }

    private static int blue(int rgb) {
        return rgb & 0xFF;
    }

    /** 6600 K is the algorithm's own crossover: red saturated, blue just reaching saturation. */
    @Test
    void sixSixHundredKelvinIsWhite() {
        int rgb = BlackBody.rgb(6600);
        assertEquals(255, red(rgb));
        assertTrue(green(rgb) >= 250, "green must be near-saturated at the white point, was " + green(rgb));
        assertEquals(255, blue(rgb));
    }

    /** A candle flame / dull-red hot metal reads warm: red high, blue at zero. */
    @Test
    void aThousandKelvinIsDeepOrange() {
        int rgb = BlackBody.rgb(1000);
        assertEquals(255, red(rgb));
        assertTrue(green(rgb) > 0 && green(rgb) < 150, "green out of the warm band: " + green(rgb));
        assertEquals(0, blue(rgb), "nothing this cool should carry any blue");
    }

    /** A welding arc / hot star reads cool: blue saturated, red has fallen well off. */
    @Test
    void fifteenThousandKelvinIsBlueWhite() {
        int rgb = BlackBody.rgb(15000);
        assertEquals(255, blue(rgb));
        assertTrue(red(rgb) < 220, "red should have fallen off by 15000 K, was " + red(rgb));
        assertTrue(red(rgb) > 100, "but not vanished - 15000 K is not violet, was " + red(rgb));
    }

    /** Getting hotter must never make red climb back up, or the ramp is not monotonic. */
    @Test
    void redNeverIncreasesWithRisingTemperatureAboveTheCrossover() {
        int previous = red(BlackBody.rgb(6600));
        for (double t = 6600; t <= 40000; t += 500) {
            int current = red(BlackBody.rgb(t));
            assertTrue(current <= previous, "red rose from " + previous + " to " + current + " at " + t + " K");
            previous = current;
        }
    }

    @Test
    void everyChannelStaysInByteRangeAcrossTheWholeValidSpan() {
        for (double t = 1000; t <= 40000; t += 137) {
            int rgb = BlackBody.rgb(t);
            for (int channel : new int[] {red(rgb), green(rgb), blue(rgb)}) {
                assertTrue(channel >= 0 && channel <= 255, "channel out of range at " + t + " K: " + channel);
            }
        }
    }

    @Test
    void temperaturesBelowTheValidRangeClampRatherThanExtrapolate() {
        assertEquals(BlackBody.rgb(1000), BlackBody.rgb(200),
                "below 1000 K the fit is not defined; it must hold at its floor, not extrapolate");
    }

    // ------------------------------------------------------------- glow visibility

    @Test
    void nothingGlowsBelowTheDraperPoint() {
        assertFalse(BlackBody.isVisiblyGlowing(797));
        assertFalse(BlackBody.isVisiblyGlowing(293)); // room temperature
        assertEquals(0.0, BlackBody.intensity01(293));
    }

    @Test
    void glowStartsAtTheDraperPointAndBrightensToOneByWhite() {
        assertTrue(BlackBody.isVisiblyGlowing(798));
        assertEquals(0.0, BlackBody.intensity01(798), 1e-9);
        assertEquals(1.0, BlackBody.intensity01(6600), 1e-9);
        assertEquals(1.0, BlackBody.intensity01(40000), 1e-9, "must clamp, not keep climbing past white");

        double previous = 0.0;
        for (double t = 798; t <= 6600; t += 100) {
            double now = BlackBody.intensity01(t);
            assertTrue(now >= previous, "intensity fell from " + previous + " to " + now + " at " + t + " K");
            previous = now;
        }
    }
}
