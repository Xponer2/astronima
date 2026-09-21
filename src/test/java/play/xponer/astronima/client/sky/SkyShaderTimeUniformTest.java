package play.xponer.astronima.client.sky;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The galactic band's own shader reads a real time value now (design/sky.md §5.7's S7b) — it did
 * not before, and the bug this guards against is exactly the shape that produced that gap: a
 * shader reading {@code ModelOffset.x} fed a literal, constant offset at its Java call site,
 * which freezes it silently. No crash, no warning, no log line — it simply never moves, which is
 * precisely why every earlier round of animation tuning missed that this one layer had no time
 * input at all (design/astra-atlas-redesign.md §6's own measurement).
 *
 * <p>Reads source text rather than driving a real GPU, the same reason every other completeness
 * gate in this project does — no GPU on the test classpath, and a guard that only works inside a
 * running client is no use at the point this mistake gets made (design/sky.md §6's own risk
 * table already names GLSL as the one artefact with no automated verification; this is the one
 * corner of that gap that *is* mechanically checkable — not whether the shader looks right, only
 * whether it was ever given a chance to move at all).
 */
class SkyShaderTimeUniformTest {

    private static final Path SHADER = Path.of(
            "src/main/resources/assets/astronima/shaders/core/astronima_galaxy.fsh");
    private static final Path RENDERER = Path.of(
            "src/main/java/play/xponer/astronima/client/sky/AsteroidSkyRenderer.java");

    @Test
    void galaxyBandShaderActuallyReadsModelOffset() throws IOException {
        String shader = Files.readString(SHADER);
        assertTrue(shader.contains("ModelOffset.x"),
                "the band's own shader must read a time value from ModelOffset.x — if this ever "
                        + "stops being true, the Java-side check below is guarding nothing");
    }

    @Test
    void galaxyBandCallSiteFeedsARealTimeValueNotAConstantZero() throws IOException {
        String renderer = Files.readString(RENDERER);
        int declarationStart = renderer.indexOf("GpuBufferSlice bandTransform");
        assertTrue(declarationStart >= 0,
                "bandTransform's own declaration moved or was renamed — update this test's anchor");
        int declarationEnd = renderer.indexOf(';', declarationStart);
        assertTrue(declarationEnd > declarationStart, "could not find the end of bandTransform's declaration");
        String declaration = renderer.substring(declarationStart, declarationEnd);

        // The bug shape: a bare, argument-less `new Vector3f()` as the ModelOffset argument.
        // Any real time-carrying offset has arguments (`new Vector3f(bandTimeSeconds, 0.0F, 0.0F)`,
        // the same shape every other animated body's own write site already uses).
        assertFalse(declaration.contains("new Vector3f()"),
                "bandTransform is written with a constant, argument-less offset — the band's own "
                        + "shader reads ModelOffset.x for real time now, and this would silently "
                        + "freeze it exactly the way it was frozen before design/sky.md §5.7's S7b");
    }
}
