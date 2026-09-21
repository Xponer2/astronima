package play.xponer.astronima.telescope;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * PLAN.md rule 77: a plain instance field on an {@code Entity} subclass is only ever its default
 * value on the client — found the hard way when {@code telescopePos} was exactly that, and every
 * client-side mount thought its telescope stood at the world origin the instant live seat-tracking
 * (design/astra-telescope.md §6.4/§8a) started reading it every tick: "камера где-то в блоках под
 * землёй." A field the client has to read honestly belongs in {@code SynchedEntityData}, never a
 * bare field.
 *
 * <p>A source scan, not a reflective field check ({@code EntityRendererCoverageTest}'s own reason
 * applies here too, for a different cause): this test module has no Minecraft classes on its
 * runtime classpath at all (unlike {@code runGameTestServer}), so {@code TelescopeMountEntity}
 * cannot even be loaded here, let alone reflected on — the class itself has to stay unmentioned
 * except as a source file to read.
 */
class TelescopeMountEntityTest {

    private static final Path SOURCE = Path.of(
            "src/main/java/play/xponer/astronima/telescope/TelescopeMountEntity.java");

    /** A non-static field declared with {@code BlockPos} as its literal type — the exact shape of
     * the regression. Deliberately does not match {@code EntityDataAccessor<BlockPos>} declarations
     * (the type immediately after the modifier is {@code EntityDataAccessor}, not {@code BlockPos}
     * itself), which is the correct, synced way to hold this same value. */
    private static final Pattern PLAIN_BLOCK_POS_FIELD =
            Pattern.compile("(?m)^\\s*(?:private|protected|public)\\s+(?:final\\s+)?BlockPos\\s+\\w+\\s*[=;]");

    @Test
    void telescopePosIsNotAPlainInstanceFieldOnTheMountEntity() throws IOException {
        String source = Files.readString(SOURCE);
        Matcher match = PLAIN_BLOCK_POS_FIELD.matcher(source);
        String found = match.find() ? match.group().strip() : null;
        assertTrue(found == null,
                "found a plain instance field declared as BlockPos in TelescopeMountEntity.java (\""
                        + found + "\") — the client only ever sees such a field's default value, "
                        + "never what the server actually set it to; it must be backed by "
                        + "SynchedEntityData instead (PLAN.md rule 77)");
    }
}
