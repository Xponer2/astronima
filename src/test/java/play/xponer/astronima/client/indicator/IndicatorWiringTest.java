package play.xponer.astronima.client.indicator;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the two ways an indicator can be perfectly correct and still invisible.
 *
 * <p>Both have now happened, months apart, and neither was caught by anything:
 *
 * <ol>
 *   <li>{@code PlumbingReadings.valve} was written and unit-tested — including the
 *       bore-versus-flow surprise it exists to teach — and then <em>nothing ever drew
 *       it</em>. The tests passed the whole time because they asserted on the reading, and
 *       a reading nothing consumes is a number in a vacuum.
 *   <li>The gauge panel was drawn on the {@code debugQuads} render type, which nothing in
 *       vanilla renders through. Every gauge in the mod was invisible in play while every
 *       gate stayed green, because no automated gate draws a frame.
 * </ol>
 *
 * <p>Read as source text rather than through the renderers, because those need a running
 * client — and a guard that only works inside the game is no use at the point this mistake
 * gets made. Neither check can prove pixels reach the screen; both make the specific
 * wiring failures that produced two invisible features fail the build instead.
 */
class IndicatorWiringTest {
    private static final Path READINGS = Path.of(
            "src/main/java/play/xponer/astronima/client/indicator/PlumbingReadings.java");
    private static final Path INDICATOR_DIR = Path.of(
            "src/main/java/play/xponer/astronima/client");

    /**
     * Every reading the mod can produce is drawn by something.
     *
     * <p>The check is deliberately about <em>consumption</em>, not about the reading being
     * correct: a factory that no renderer calls is a gauge the player will never see, and
     * that is indistinguishable from the feature not existing.
     */
    @Test
    void everyReadingIsDrawnBySomething() throws IOException {
        Set<String> factories = new LinkedHashSet<>();
        Matcher declared = Pattern.compile(
                "public static Reading\\s+([a-zA-Z][a-zA-Z0-9]*)\\s*\\(")
                .matcher(Files.readString(READINGS));
        while (declared.find()) {
            factories.add(declared.group(1));
        }
        assertTrue(factories.size() >= 3,
                "found no reading factories - has PlumbingReadings been restructured?");

        String consumers = concatSources(INDICATOR_DIR);
        List<String> undrawn = new ArrayList<>();
        for (String factory : factories) {
            if (!consumers.contains("PlumbingReadings." + factory + "(")) {
                undrawn.add(factory);
            }
        }
        assertTrue(undrawn.isEmpty(),
                "readings that are computed and tested but nothing ever draws, so the"
                        + " player never sees them: " + undrawn);
    }

    /**
     * Nothing in the client draws through {@code debugQuads}.
     *
     * <p>It is a debug pipeline that vanilla itself submits nothing on, so geometry sent to
     * it silently does not appear. It looks entirely reasonable at the call site, which is
     * why it survived so long.
     */
    @Test
    void noIndicatorDrawsOnADebugRenderType() throws IOException {
        List<String> offenders = new ArrayList<>();
        try (var files = Files.walk(INDICATOR_DIR)) {
            for (Path source : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                // Comments stripped first: these files deliberately *describe* the mistake
                // in their javadoc, and matching prose rather than a call is how a guard
                // becomes noise everyone learns to ignore.
                if (CALLS_DEBUG_QUADS.matcher(stripComments(Files.readString(source))).find()) {
                    offenders.add(source.getFileName().toString());
                }
            }
        }
        assertTrue(offenders.isEmpty(),
                "these draw on debugQuads, which renders nothing in the world: " + offenders);
    }

    /** An actual call, not the word appearing in prose. */
    private static final Pattern CALLS_DEBUG_QUADS = Pattern.compile("\\bdebugQuads\\s*\\(");

    private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\n]*", " ");
    }

    private static String concatSources(Path root) throws IOException {
        StringBuilder all = new StringBuilder();
        try (var files = Files.walk(root)) {
            for (Path source : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                all.append(stripComments(Files.readString(source)));
            }
        }
        return all.toString();
    }
}
