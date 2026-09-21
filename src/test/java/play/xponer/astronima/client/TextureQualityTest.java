package play.xponer.astronima.client;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mechanical checks on texture quality.
 *
 * <p>The mod's textures were called slop, fairly, and the fix was a generator built on
 * consistent rules. This test guards the two properties that separated the old output
 * from the new one, so a regression is caught here rather than by someone looking at
 * the game and being disappointed.
 *
 * <p>It cannot judge whether a texture is <em>good</em> — no test can. It can judge
 * whether it is <em>flat</em>, which is what "programmer art" concretely means: a
 * shape filled with one colour, with no light falling across it.
 */
class TextureQualityTest {
    private static final Path TEXTURES =
            Path.of("src", "main", "resources", "assets", "astronima", "textures");

    /** Below this many distinct brightness levels, a texture has no shading at all. */
    private static final int MIN_TONES = 4;

    private static List<Path> texturesIn(String... dirs) throws IOException {
        List<Path> found = new ArrayList<>();
        for (String dir : dirs) {
            Path root = TEXTURES.resolve(dir);
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(p -> p.toString().endsWith(".png")).forEach(found::add);
            }
        }
        return found;
    }

    private static int[][] luminance(Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        int[][] out = new int[image.getHeight()][image.getWidth()];
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                int alpha = (argb >>> 24);
                if (alpha < 40) {
                    out[y][x] = -1; // transparent, excluded from every measure
                    continue;
                }
                int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
                out[y][x] = (int) (r * 0.3 + g * 0.6 + b * 0.1);
            }
        }
        return out;
    }

    /** Every texture must have light falling across it, not one flat fill. */
    @Test
    void noTextureIsFlat() throws IOException {
        List<String> flat = new ArrayList<>();
        for (Path texture : texturesIn("item", "block", "entity")) {
            Set<Integer> tones = new HashSet<>();
            for (int[] row : luminance(texture)) {
                for (int value : row) {
                    if (value >= 0) {
                        tones.add(value);
                    }
                }
            }
            if (tones.size() < MIN_TONES) {
                flat.add(TEXTURES.relativize(texture) + " has " + tones.size() + " tones");
            }
        }
        assertTrue(flat.isEmpty(), "flat, unshaded textures: " + flat);
    }

    /**
     * Surfaces that genuinely repeat across a wall or a cave face.
     *
     * <p>Deliberately not every block. A machine housing or a door has a bezel — a
     * light top-left edge and a dark bottom-right one — and that contrast is the whole
     * reason it reads as a discrete object sitting in the world rather than wallpaper.
     * Measuring it as a tiling seam would be measuring the wrong thing, and "fixing"
     * it would mean deleting the shading that makes machines look like machines.
     */
    private static final Set<String> TILING_SURFACES = Set.of(
            "asteroid_rock.png", "regolith.png", "hull_plate.png", "water_ice.png",
            "hematite_ore.png", "chlorate_ore.png", "gas_pocket_core.png");

    /**
     * Tiling surfaces repeat across a wall, so their left and right edges have to be
     * plausible neighbours. Noise that does not wrap produces a visible grid the
     * moment two blocks sit side by side — far more obvious in play than in the file.
     */
    @Test
    void tilingSurfacesHaveNoSeam() throws IOException {
        List<String> seams = new ArrayList<>();
        for (Path texture : texturesIn("block")) {
            if (!TILING_SURFACES.contains(texture.getFileName().toString())) {
                continue;
            }
            int[][] lum = luminance(texture);
            int height = lum.length;
            int width = lum[0].length;

            double seam = 0;
            int seamCount = 0;
            for (int y = 0; y < height; y++) {
                if (lum[y][0] >= 0 && lum[y][width - 1] >= 0) {
                    seam += Math.abs(lum[y][0] - lum[y][width - 1]);
                    seamCount++;
                }
            }
            double interior = 0;
            int interiorCount = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width - 1; x++) {
                    if (lum[y][x] >= 0 && lum[y][x + 1] >= 0) {
                        interior += Math.abs(lum[y][x] - lum[y][x + 1]);
                        interiorCount++;
                    }
                }
            }
            if (seamCount == 0 || interiorCount == 0) {
                continue; // mostly transparent (torch, glow stick): nothing to tile
            }
            double seamAverage = seam / seamCount;
            double interiorAverage = interior / interiorCount;
            // A wrapping texture's edge should be no more jarring than its interior.
            if (seamAverage > Math.max(6.0, interiorAverage * 1.8)) {
                seams.add(String.format("%s seam=%.1f interior=%.1f",
                        TEXTURES.relativize(texture), seamAverage, interiorAverage));
            }
        }
        assertTrue(seams.isEmpty(), "block textures with a visible tiling seam: " + seams);
    }

    /** Item icons need a border, or they bleed into whatever is behind them. */
    @Test
    void itemIconsAreOutlined() throws IOException {
        List<String> unoutlined = new ArrayList<>();
        for (Path texture : texturesIn("item")) {
            BufferedImage image = ImageIO.read(texture.toFile());
            int opaque = 0;
            int dark = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getRGB(x, y);
                    if ((argb >>> 24) < 40) {
                        continue;
                    }
                    opaque++;
                    int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
                    if (r * 0.3 + g * 0.6 + b * 0.1 < 45) {
                        dark++;
                    }
                }
            }
            if (opaque > 0 && dark * 100 / opaque < 5) {
                unoutlined.add(TEXTURES.relativize(texture).toString());
            }
        }
        assertTrue(unoutlined.isEmpty(), "item icons without a dark border: " + unoutlined);
    }

    /**
     * Ore has to look like ore.
     *
     * <p>Reported from play: hematite ore was indistinguishable from plain rock. It
     * was not merely similar — it was byte-identical, because the inclusion pass was
     * gated on a product of two noise fields that, for that seed, never crossed its
     * threshold. Nothing caught it: the texture was not flat, tiled correctly, and
     * had a perfectly reasonable tone count.
     *
     * <p>Two properties are checked, because either alone can be satisfied by a
     * texture that still reads as bare stone: enough pixels must actually differ, and
     * the grains must differ in <em>brightness</em>, not only in hue. Hue is the first
     * thing to go in a dark cave, which is precisely where ore is looked at.
     */
    @Test
    void oresAreDistinguishableFromTheirHostRock() throws IOException {
        BufferedImage host = ImageIO.read(TEXTURES.resolve("block/asteroid_rock.png").toFile());
        List<String> failures = new ArrayList<>();

        for (String ore : List.of("hematite_ore.png", "chlorate_ore.png")) {
            BufferedImage image = ImageIO.read(TEXTURES.resolve("block/" + ore).toFile());
            int differing = 0;
            double brightnessGap = 0;

            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int a = image.getRGB(x, y);
                    int b = host.getRGB(x, y);
                    if (a == b) {
                        continue;
                    }
                    differing++;
                    brightnessGap += Math.abs(brightness(a) - brightness(b));
                }
            }
            int total = image.getWidth() * image.getHeight();
            if (differing * 100 / total < 8) {
                failures.add(ore + " differs from bare rock in only "
                        + (differing * 100 / total) + "% of pixels");
            } else if (brightnessGap / differing < 12) {
                failures.add(ore + " grains differ in hue but barely in brightness ("
                        + Math.round(brightnessGap / differing) + "), so they vanish in dim light");
            }
        }
        assertTrue(failures.isEmpty(), "ore textures that read as plain rock: " + failures);
    }

    private static double brightness(int argb) {
        return ((argb >> 16) & 0xFF) * 0.3 + ((argb >> 8) & 0xFF) * 0.6 + (argb & 0xFF) * 0.1;
    }
}
