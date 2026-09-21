package play.xponer.astronima.registry;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/presentation.md §7's sound guard, built: three lists have to agree, or a track ships
 * silently unplayable the way every entry in the demolished hand-written {@code sounds.json}
 * did (design/astra-incognita.md §1 finding 11) — registered by nothing, defined by nothing,
 * chosen by nothing.
 *
 * <p>{@code net.minecraft.sounds.SoundEvent} is not on the test classpath (this project's test
 * sourceset has no Minecraft on it at all), so this reads the three source files as text rather
 * than loading the classes — the same technique {@code JeiCoverageTest} and
 * {@code LadderPageTest} already use for exactly this reason.
 *
 * <h2>Rule 33, found the way it always is</h2>
 * The first version of this test did not strip {@code //} comments before matching, on the
 * theory that none of the three patterns could appear in a comment without also being a real
 * call in this codebase's style. The very first mutation run disproved it: commenting out
 * {@code track(ModSounds.MUSIC_CRYSTAL_CAVE, "crystal_cave");} left the assertion green,
 * because the regex cannot tell a live call from a dead one typed the same way. {@link #stripLineComments}
 * exists because of that run, not in anticipation of it.
 */
class SoundCoverageTest {
    private static final Path MOD_SOUNDS = Path.of(
            "src/main/java/play/xponer/astronima/registry/ModSounds.java");
    private static final Path PROVIDER = Path.of(
            "src/main/java/play/xponer/astronima/datagen/ModSoundDefinitionsProvider.java");
    private static final Path SELECTION = Path.of(
            "src/main/java/play/xponer/astronima/client/MusicSelection.java");

    /** {@code register("music.deep_space_drift");} -> {@code music.deep_space_drift} */
    private static final Pattern REGISTERED = Pattern.compile("register\\(\"([^\"]+)\"\\)");
    /** {@code track(ModSounds.MUSIC_DEEP_SPACE_DRIFT, "deep_space_drift");} -> {@code deep_space_drift} */
    private static final Pattern DEFINED = Pattern.compile("track\\(ModSounds\\.\\w+,\\s*\"([^\"]+)\"\\)");
    /** One enum constant per line inside {@code enum Track { ... }} — matches whole words only. */
    private static final Pattern TRACK_CONSTANT = Pattern.compile("\\b([A-Z][A-Z0-9_]*)\\b");

    @Test
    void everyRegisteredSoundHasADatagenDefinition() throws IOException {
        Set<String> registered = idsIn(MOD_SOUNDS, REGISTERED);
        Set<String> defined = new TreeSet<>();
        for (String name : idsIn(PROVIDER, DEFINED)) {
            defined.add("music." + name);
        }
        assertTrue(!registered.isEmpty(), "the scan itself found nothing - it is checking the "
                + "wrong file or the pattern stopped matching (rule 29)");

        Set<String> registeredButNotDefined = new TreeSet<>(registered);
        registeredButNotDefined.removeAll(defined);
        assertTrue(registeredButNotDefined.isEmpty(),
                "registered in ModSounds but never given a sounds.json entry, so it will never "
                        + "load a file and can only ever play silence: " + registeredButNotDefined);

        Set<String> definedButNotRegistered = new TreeSet<>(defined);
        definedButNotRegistered.removeAll(registered);
        assertTrue(definedButNotRegistered.isEmpty(),
                "given a sounds.json entry for an id ModSounds never registered - a dead entry "
                        + "nothing can ever ask for: " + definedButNotRegistered);
    }

    @Test
    void everyMusicTrackHasSomewhereItActuallyPlays() throws IOException {
        Set<String> registered = idsIn(MOD_SOUNDS, REGISTERED);
        Set<String> trackConstants = enumConstantsIn(SELECTION, "Track");
        assertTrue(!trackConstants.isEmpty(), "the scan itself found no Track constants - it is "
                + "checking the wrong block or the pattern stopped matching (rule 29)");

        // "music.deep_space_drift" -> "DEEP_SPACE_DRIFT"
        Set<String> expectedConstants = new TreeSet<>();
        for (String id : registered) {
            expectedConstants.add(id.substring("music.".length()).toUpperCase(Locale.ROOT));
        }

        Set<String> registeredButNeverChosen = new TreeSet<>(expectedConstants);
        registeredButNeverChosen.removeAll(trackConstants);
        assertTrue(registeredButNeverChosen.isEmpty(),
                "registered and defined, but MusicSelection.Track has no matching constant, so "
                        + "the situational selector can never pick it - a track nobody will ever "
                        + "hear: " + registeredButNeverChosen);

        Set<String> chosenButNeverRegistered = new TreeSet<>(trackConstants);
        chosenButNeverRegistered.removeAll(expectedConstants);
        assertTrue(chosenButNeverRegistered.isEmpty(),
                "MusicSelection.Track names a track no SoundEvent was ever registered for - "
                        + "AstronimaMusicSelector's switch must already refuse to compile over "
                        + "this, which means the enum and the registry have genuinely diverged: "
                        + chosenButNeverRegistered);
    }

    private static Set<String> idsIn(Path file, Pattern pattern) throws IOException {
        Set<String> found = new TreeSet<>();
        Matcher matcher = pattern.matcher(stripLineComments(Files.readString(file)));
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        return found;
    }

    /** Every {@code UPPER_SNAKE_CASE} word between {@code enum <name> {} and its closing brace. */
    private static Set<String> enumConstantsIn(Path file, String enumName) throws IOException {
        String source = stripLineComments(Files.readString(file));
        int start = source.indexOf("enum " + enumName + " {");
        assertTrue(start >= 0, "no `enum " + enumName + " {` found in " + file);
        int end = source.indexOf('}', start);
        String body = source.substring(start, end);

        Set<String> constants = new HashSet<>();
        Matcher matcher = TRACK_CONSTANT.matcher(body);
        while (matcher.find()) {
            constants.add(matcher.group(1));
        }
        constants.remove(enumName.toUpperCase(Locale.ROOT)); // in case the name itself is all-caps
        return constants;
    }

    /**
     * Blanks everything from {@code //} to end of line, so a call commented out during
     * debugging reads as absent rather than as a live registration. Line comments only — this
     * codebase's javadoc blocks that mention a call by name (as this very file's class comment
     * now does) use {@code {@code ...}}, which still contains the literal text; a scan that
     * cared would need block-comment stripping too, but nothing here has hit that yet.
     */
    private static String stripLineComments(String source) {
        return source.replaceAll("//[^\\n]*", "");
    }
}
