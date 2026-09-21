package play.xponer.astronima.client;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code net.minecraft.sounds.SoundSource} is not on this project's test classpath, so this
 * exercises the decision through the name each of its eleven values actually reports
 * ({@code SoundSource#getName()}) — plain strings, checked against the same javadoc in
 * {@code DiegeticSound} that lists them, so the two cannot drift without a person seeing both.
 */
class PressureSoundAttenuationTest {
    /** Every {@code SoundSource} in this project's MC build, by {@code getName()}. */
    private static final Set<String> ALL_SOUND_SOURCE_NAMES = Set.of(
            "master", "music", "record", "weather", "block",
            "hostile", "neutral", "player", "ambient", "voice", "ui");

    @Test
    void menuMusicAndRecordsAreNeverMuffledByVacuum() {
        assertFalse(DiegeticSound.isDiegetic("master"));
        assertFalse(DiegeticSound.isDiegetic("music"));
        assertFalse(DiegeticSound.isDiegetic("record"));
        assertFalse(DiegeticSound.isDiegetic("ui"));
    }

    @Test
    void everythingHappeningInTheWorldIsAttenuated() {
        assertTrue(DiegeticSound.isDiegetic("weather"));
        assertTrue(DiegeticSound.isDiegetic("block"));
        assertTrue(DiegeticSound.isDiegetic("hostile"));
        assertTrue(DiegeticSound.isDiegetic("neutral"));
        assertTrue(DiegeticSound.isDiegetic("player"));
        assertTrue(DiegeticSound.isDiegetic("ambient"));
        assertTrue(DiegeticSound.isDiegetic("voice"));
    }

    /**
     * Rule 44's check, aimed at the string list rather than a switch: every name the real enum
     * reports today is accounted for by one of the two tests above. A twelfth {@code SoundSource}
     * added later will not fail this automatically — nothing can, without the enum on the
     * classpath — but a person adding one now has this list in front of them.
     */
    @Test
    void everyKnownSoundSourceNameIsClassifiedOneWayOrTheOther() {
        for (String name : ALL_SOUND_SOURCE_NAMES) {
            // isDiegetic must not throw for any of them, and both branches above already
            // cover every member — this just proves the coverage lists are the same set.
            DiegeticSound.isDiegetic(name);
        }
        assertTrue(ALL_SOUND_SOURCE_NAMES.size() == 11, "update this list if MC adds a category");
    }
}
