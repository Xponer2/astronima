package play.xponer.astronima.registry;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/presentation.md §7's particle guard: a {@code ModParticles} registration and at least
 * one {@link Particles#ALL} entry have to name each other, or a type ships with no emitter (dead
 * registration) or an emitter claims to draw a type nothing ever registered (dead entry) — the
 * same failure mode {@code SoundCoverageTest} already holds {@code ModSounds} to.
 *
 * <p>Matched by {@code Emitter.particleType}, not {@code Emitter.name} — two roles can (and, for
 * incandescence, do) share one registered type, so this is a many-emitters-to-one-registration
 * check, unlike {@code SoundCoverageTest}'s one-to-one.
 *
 * <p>{@code ModParticles} imports {@code net.minecraft.core.particles.ParticleType} and is not
 * on this test sourceset's classpath, so its half is read as text, the same technique
 * {@code SoundCoverageTest} uses and for the same reason. {@link Particles} is Minecraft-free
 * and is read directly.
 */
class ParticleCoverageTest {
    private static final Path MOD_PARTICLES = Path.of(
            "src/main/java/play/xponer/astronima/registry/ModParticles.java");

    /** {@code PARTICLE_TYPES.register("incandescence", ...)} -> {@code incandescence} */
    private static final Pattern REGISTERED = Pattern.compile("PARTICLE_TYPES\\.register\\(\"([^\"]+)\"");

    @Test
    void everyRegisteredParticleTypeHasAtLeastOnePublishedEmitter() throws IOException {
        Set<String> registered = idsIn(MOD_PARTICLES, REGISTERED);
        assertTrue(!registered.isEmpty(), "the scan itself found nothing - it is checking the "
                + "wrong file or the pattern stopped matching (rule 29)");

        Set<String> emittedTypes = new TreeSet<>();
        for (Particles.Emitter emitter : Particles.ALL) {
            emittedTypes.add(emitter.particleType());
        }

        Set<String> registeredButNoEmitter = new TreeSet<>(registered);
        registeredButNoEmitter.removeAll(emittedTypes);
        assertTrue(registeredButNoEmitter.isEmpty(),
                "registered in ModParticles but no Particles.ALL entry draws it, so it can only "
                        + "ever be a type nothing ever spawns: " + registeredButNoEmitter);

        Set<String> emitterButNotRegistered = new TreeSet<>(emittedTypes);
        emitterButNotRegistered.removeAll(registered);
        assertTrue(emitterButNotRegistered.isEmpty(),
                "Particles.ALL names an emitter for a type ModParticles never registered: "
                        + emitterButNotRegistered);
    }

    @Test
    void everyEmitterHasItsOwnName() {
        Set<String> names = new TreeSet<>();
        for (Particles.Emitter emitter : Particles.ALL) {
            assertTrue(names.add(emitter.name()),
                    "two emitters share the name \"" + emitter.name()
                            + "\" - a role has to be tellable from its sibling");
        }
    }

    private static Set<String> idsIn(Path file, Pattern pattern) throws IOException {
        Set<String> found = new TreeSet<>();
        Matcher matcher = pattern.matcher(stripLineComments(Files.readString(file)));
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        return found;
    }

    private static String stripLineComments(String source) {
        return source.replaceAll("//[^\\n]*", "");
    }
}
