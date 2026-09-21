package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WavelengthColorTest {

    private static int red(int rgb) {
        return (rgb >> 16) & 0xFF;
    }

    private static int green(int rgb) {
        return (rgb >> 8) & 0xFF;
    }

    private static int blue(int rgb) {
        return rgb & 0xFF;
    }

    @Test
    void outsideTheVisibleRangeIsBlack() {
        assertEquals(0x000000, WavelengthColor.rgb(379.9));
        assertEquals(0x000000, WavelengthColor.rgb(780.1));
        assertEquals(0x000000, WavelengthColor.rgb(0.0));
        assertEquals(0x000000, WavelengthColor.rgb(2000.0));
    }

    @Test
    void hAlphaReadsRed() {
        // 656.3 nm, the tier's own H_ALPHA line - the red of every nebula photograph.
        int rgb = WavelengthColor.rgb(SpectralLine.H_ALPHA.wavelengthNm());
        assertTrue(red(rgb) > 200, "expected strongly red, was #" + Integer.toHexString(rgb));
        assertTrue(green(rgb) < 30 && blue(rgb) < 30,
                "expected no green or blue in it, was #" + Integer.toHexString(rgb));
    }

    @Test
    void calciumHAndKReadViolet() {
        // 396.8 / 393.4 nm - the violet-blue Fraunhofer pair, per the codex page's own claim.
        for (SpectralLine line : new SpectralLine[] {SpectralLine.CALCIUM_H, SpectralLine.CALCIUM_K}) {
            int rgb = WavelengthColor.rgb(line.wavelengthNm());
            assertTrue(blue(rgb) > red(rgb) && blue(rgb) > green(rgb),
                    line + " should read blue-dominant, was #" + Integer.toHexString(rgb));
            assertEquals(0, green(rgb), line + " should have no green in it");
        }
    }

    @Test
    void ironReadsGreen() {
        // 527.0 nm, deep in the green band - not the same colour as anything else in the set.
        int rgb = WavelengthColor.rgb(SpectralLine.IRON_I.wavelengthNm());
        assertTrue(green(rgb) > red(rgb) && green(rgb) > blue(rgb),
                "expected green-dominant, was #" + Integer.toHexString(rgb));
        assertEquals(0, blue(rgb), "527 nm is past the green/cyan boundary, no blue left");
    }

    @Test
    void theForbiddenLineReadsTheSameTealEveryNebulaPhotographShowsIt() {
        // 500.7 nm - [O III], right at the green/cyan boundary.
        int rgb = WavelengthColor.rgb(SpectralLine.FORBIDDEN_OIII.wavelengthNm());
        assertEquals(0, red(rgb), "500.7 nm has no red component at all");
        assertTrue(green(rgb) > 200, "should be strongly green, was #" + Integer.toHexString(rgb));
        assertTrue(blue(rgb) > 0, "just past 490 nm there should still be some cyan left, was #"
                + Integer.toHexString(rgb));
    }

    @Test
    void sodiumAndHeliumBothReadYellow() {
        // 589.6/589.0 (sodium) and 587.6 (helium) sit within 2 nm of each other - the entire
        // reason helium was so hard to tell from sodium contamination when it was discovered.
        for (SpectralLine line : new SpectralLine[] {
                SpectralLine.SODIUM_D1, SpectralLine.SODIUM_D2, SpectralLine.HELIUM_I}) {
            int rgb = WavelengthColor.rgb(line.wavelengthNm());
            assertTrue(red(rgb) > 200, line + " should be strongly red-ish (yellow has full red)");
            assertTrue(green(rgb) > 150, line + " should carry real green too, was #"
                    + Integer.toHexString(rgb));
            assertEquals(0, blue(rgb), line + " should have no blue at all");
        }
    }

    @Test
    void intensityDimsNearTheEdgesOfVision() {
        // The same pure-red band (645-780 nm) dims toward violet and infrared rather than
        // staying flat - a physically real falloff, not a a hard cutoff.
        int atSix50 = WavelengthColor.rgb(650.0);
        int atSeven70 = WavelengthColor.rgb(770.0);
        assertTrue(red(atSix50) > red(atSeven70),
                "650 nm should be brighter than 770 nm, which is near the edge of vision");
    }
}
