package play.xponer.astronima.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the two ways a hand-built block model looks fine in a modelling tool and is
 * see-through in game. Both were shipped, and neither was catchable by any existing gate,
 * because nothing automated draws a frame.
 *
 * <ol>
 *   <li><strong>Holes.</strong> The gas tank is an octagon made of three crossed boxes.
 *       Each box was given only the faces that "obviously" show, but where one box stops
 *       the next one's wing tip is exposed — 432 half-pixel surfaces with no quad on them,
 *       which the player sees as looking straight through the tank into whatever is behind.
 *   <li><strong>Recessed faces on an occluding block.</strong> The pump and the port both
 *       have an inset panel, so their outward face is only a ring of frame. Registered
 *       without {@code noOcclusion}, the neighbour behind them culls its own face — and the
 *       hole in the ring looks into deleted geometry.
 * </ol>
 *
 * <p>Both checks are geometry on the JSON, at half-pixel resolution. They cannot prove a
 * model looks good; they prove it is closed and honest about what it covers, which is the
 * part a person cannot eyeball reliably.
 */
class BlockModelIntegrityTest {
    private static final Path MODELS =
            Path.of("src/main/resources/assets/astronima/models/block");
    private static final Path BLOCKS =
            Path.of("src/main/java/play/xponer/astronima/registry/ModBlocks.java");

    /** Half a pixel: the finest coordinate any of these models actually uses. */
    private static final int GRID = 32;

    /**
     * Parts of a multipart model, whose open ends butt against the piece they attach to.
     *
     * <p>Listed rather than detected: a pipe arm ends flush against the pipe core and its
     * inner face is deliberately absent, and inferring that from the blockstate would make
     * this guard cleverer than it is trustworthy.
     */
    private static final Set<String> MULTIPART_PIECES = Set.of("gas_pipe_arm", "power_cable_arm");

    /** Shown in an inventory or a hand, never placed, so occlusion cannot apply to it. */
    private static final Set<String> NOT_PLACED = Set.of("gas_valve_inventory");

    @Test
    void noBlockModelHasAHoleInIt() throws IOException {
        List<String> broken = new ArrayList<>();
        for (Path model : handBuiltModels()) {
            String name = fileName(model);
            if (MULTIPART_PIECES.contains(name)) {
                continue;
            }
            Solid solid = Solid.of(read(model));
            int holes = solid.uncoveredSurfaces();
            if (holes > 0) {
                broken.add(name + " (" + holes + " surfaces with no face on them)");
            }
        }
        assertTrue(broken.isEmpty(),
                "these models have exposed geometry with no quad drawn on it, which the"
                        + " player sees as looking straight through the block: " + broken);
    }

    /**
     * A block whose model does not fill a whole side must not occlude, or the neighbour
     * behind it deletes its own face and the gap opens onto nothing.
     */
    @Test
    void everyBlockWithARecessedFaceDeclaresNoOcclusion() throws IOException {
        String registry = Files.readString(BLOCKS);
        Set<String> reported = new TreeSet<>();

        for (Path model : handBuiltModels()) {
            String name = fileName(model);
            if (NOT_PLACED.contains(name)) {
                continue;
            }
            Solid solid = Solid.of(read(model));
            List<String> partial = solid.sidesNotFullyCovered();
            if (partial.isEmpty()) {
                continue;
            }
            String block = blockOf(name);
            if (!declaresNoOcclusion(registry, block)) {
                reported.add(block + " (model " + name + " leaves " + partial
                        + " only partly covered)");
            }
        }
        assertTrue(reported.isEmpty(),
                "these blocks occlude their neighbours while not actually covering the"
                        + " side they occlude, so the neighbour's culled face shows as a"
                        + " hole - they need noOcclusion(): " + reported);
    }

    // ---------------------------------------------------------------- geometry

    /** A model reduced to filled cells and the cell surfaces that carry a quad. */
    private record Solid(Set<Long> filled, Set<Long> faced) {

        private static final Map<String, int[]> SIDES = Map.of(
                "west", new int[]{0, -1}, "east", new int[]{0, 1},
                "down", new int[]{1, -1}, "up", new int[]{1, 1},
                "north", new int[]{2, -1}, "south", new int[]{2, 1});

        static Solid of(JsonObject model) {
            Set<Long> filled = new HashSet<>();
            Set<Long> faced = new HashSet<>();
            JsonArray elements = model.getAsJsonArray("elements");
            if (elements == null) {
                return new Solid(filled, faced);
            }
            for (var raw : elements) {
                JsonObject element = raw.getAsJsonObject();
                int[][] span = span(element);
                for (int x = span[0][0]; x < span[0][1]; x++) {
                    for (int y = span[1][0]; y < span[1][1]; y++) {
                        for (int z = span[2][0]; z < span[2][1]; z++) {
                            filled.add(key(x, y, z));
                        }
                    }
                }
                JsonObject faces = element.getAsJsonObject("faces");
                if (faces == null) {
                    continue;
                }
                for (String side : faces.keySet()) {
                    int[] axis = SIDES.get(side);
                    int edge = axis[1] > 0 ? span[axis[0]][1] - 1 : span[axis[0]][0];
                    for (int x = span[0][0]; x < span[0][1]; x++) {
                        for (int y = span[1][0]; y < span[1][1]; y++) {
                            for (int z = span[2][0]; z < span[2][1]; z++) {
                                int[] cell = {x, y, z};
                                if (cell[axis[0]] == edge) {
                                    faced.add(surface(x, y, z, side));
                                }
                            }
                        }
                    }
                }
            }
            return new Solid(filled, faced);
        }

        /** Filled cells whose outside neighbour is empty and which carry no quad. */
        int uncoveredSurfaces() {
            int holes = 0;
            for (long cell : filled) {
                int x = (int) (cell & 0xFFFF) - 64;
                int y = (int) ((cell >> 16) & 0xFFFF) - 64;
                int z = (int) ((cell >> 32) & 0xFFFF) - 64;
                for (var side : SIDES.entrySet()) {
                    int[] axis = side.getValue();
                    int[] neighbour = {x, y, z};
                    neighbour[axis[0]] += axis[1];
                    if (filled.contains(key(neighbour[0], neighbour[1], neighbour[2]))) {
                        continue;
                    }
                    if (!faced.contains(surface(x, y, z, side.getKey()))) {
                        holes++;
                    }
                }
            }
            return holes;
        }

        /** Block sides the model does not paint edge to edge. */
        List<String> sidesNotFullyCovered() {
            List<String> partial = new ArrayList<>();
            for (var side : SIDES.entrySet()) {
                int[] axis = side.getValue();
                int plane = axis[1] > 0 ? GRID - 1 : 0;
                boolean complete = true;
                outer:
                for (int a = 0; a < GRID; a++) {
                    for (int b = 0; b < GRID; b++) {
                        int[] cell = new int[3];
                        int[] others = others(axis[0]);
                        cell[others[0]] = a;
                        cell[others[1]] = b;
                        cell[axis[0]] = plane;
                        if (!faced.contains(surface(cell[0], cell[1], cell[2], side.getKey()))) {
                            complete = false;
                            break outer;
                        }
                    }
                }
                if (!complete) {
                    partial.add(side.getKey());
                }
            }
            return partial;
        }

        private static int[] others(int axis) {
            return switch (axis) {
                case 0 -> new int[]{1, 2};
                case 1 -> new int[]{0, 2};
                default -> new int[]{0, 1};
            };
        }

        /** Element bounds in half-pixel cells; models may poke outside the cube. */
        private static int[][] span(JsonObject element) {
            JsonArray from = element.getAsJsonArray("from");
            JsonArray to = element.getAsJsonArray("to");
            int[][] span = new int[3][2];
            for (int axis = 0; axis < 3; axis++) {
                double a = from.get(axis).getAsDouble();
                double b = to.get(axis).getAsDouble();
                span[axis][0] = (int) Math.round(Math.min(a, b) * 2);
                span[axis][1] = (int) Math.round(Math.max(a, b) * 2);
            }
            return span;
        }

        /** Offset by 64 so geometry outside the cube still packs into a positive key. */
        private static long key(int x, int y, int z) {
            return (long) (x + 64) | ((long) (y + 64) << 16) | ((long) (z + 64) << 32);
        }

        private static long surface(int x, int y, int z, String side) {
            return key(x, y, z) * 8 + switch (side) {
                case "west" -> 0;
                case "east" -> 1;
                case "down" -> 2;
                case "up" -> 3;
                case "north" -> 4;
                default -> 5;
            };
        }
    }

    // ---------------------------------------------------------------- plumbing

    private static List<Path> handBuiltModels() throws IOException {
        try (var files = Files.list(MODELS)) {
            return files.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
    }

    private static JsonObject read(Path model) throws IOException {
        return JsonParser.parseString(Files.readString(model)).getAsJsonObject();
    }

    private static String fileName(Path model) {
        String name = model.getFileName().toString();
        return name.substring(0, name.length() - ".json".length());
    }

    /** Model name to block name: strips the state and variant suffixes we actually use. */
    private static String blockOf(String model) {
        String name = model.replaceAll("_(on|off|open|closed|inventory|core|arm)$", "");
        return name.replaceAll("_\\d+$", "");
    }

    /**
     * Whether the registration for this block asks for {@code noOcclusion}.
     *
     * <p>Read as source text: the alternative is loading the registry, which needs a game.
     * The window is deliberately generous — it only has to reach the end of one
     * {@code registerBlock} call.
     */
    private static boolean declaresNoOcclusion(String registry, String block) {
        int at = registry.indexOf("registerBlock(\"" + block + "\"");
        if (at < 0) {
            // Not registered under that name - nothing to assert, and a missing model
            // would be caught by datagen rather than here.
            return true;
        }
        int end = registry.indexOf(");", at);
        String call = end < 0 ? registry.substring(at) : registry.substring(at, end);
        return call.contains("noOcclusion()");
    }
}
