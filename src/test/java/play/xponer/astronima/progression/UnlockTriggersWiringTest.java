package play.xponer.astronima.progression;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/codex-disclosure.md §3/§6. Neither {@code UnlockTriggers} (a real
 * {@code Player}, a real inventory, a real position) nor {@code UnlockToast} (a real
 * {@code GuiGraphicsExtractor}) can be exercised from this sourceset — the same MC-classpath
 * gap {@code MicrogravityWiringTest}'s own class doc already names. Checked as source facts
 * instead: that the real condition is really checked, and that granting really writes through
 * {@code Unlocks}, not around it.
 */
class UnlockTriggersWiringTest {

    private static final Path MAIN = Path.of("src/main/java/play/xponer/astronima");

    @Test
    void theRimTriggerReadsTheRealBodyRadiusNotAGuessedNumber() throws IOException {
        String triggers = Files.readString(MAIN.resolve("progression/UnlockTriggers.java"));
        assertTrue(triggers.contains("AsteroidBody.EQUATORIAL_RADIUS"),
                "the rim trigger does not read the real body radius, so it could silently drift "
                        + "from the actual shape of the world if the body's own numbers change");
        assertTrue(triggers.contains("Math.hypot(player.getX(), player.getZ())"),
                "the rim trigger is not measuring the player's real horizontal distance from the "
                        + "body's own centre");
    }

    @Test
    void everyOreUnlockChecksRealPossessionOfTheRealItem() throws IOException {
        String triggers = Files.readString(MAIN.resolve("progression/UnlockTriggers.java"));
        for (String item : new String[]{"HEMATITE_ORE", "ILMENITE_ORE", "METAL_RICH_ORE"}) {
            assertTrue(triggers.contains("ModItems." + item),
                    "no trigger checks the player's real " + item + " possession");
        }
        assertTrue(triggers.contains("player.getInventory().contains("),
                "ore unlocks are not checked against the player's real inventory");
    }

    @Test
    void grantingActuallyWritesThroughUnlocksWith() throws IOException {
        String triggers = Files.readString(MAIN.resolve("progression/UnlockTriggers.java"));
        assertTrue(triggers.contains(".with(") && triggers.contains("ModAttachments.UNLOCKS"),
                "a trigger firing must actually call Unlocks.with and save it back to the "
                        + "attachment, or the condition can be true forever and nothing changes");
    }

    /**
     * The same resilience {@code AsteroidGravity}'s own doc argues for: a grant that only fires
     * from a one-shot event is a grant that occasionally never fires. This mod's whole
     * "checked every tick" pattern is exactly what UnlockTriggers has to use too.
     */
    @Test
    void checksEveryTickRatherThanAOneShotEvent() throws IOException {
        String triggers = Files.readString(MAIN.resolve("progression/UnlockTriggers.java"));
        assertTrue(triggers.contains("EntityTickEvent.Post"),
                "unlock triggers are not re-checked every tick, so a missed one-shot event "
                        + "could leave a real, already-true condition ungranted forever");
    }

    @Test
    void theToastReadsWhatToShowFromCodexRevealNotASecondGuess() throws IOException {
        String toast = Files.readString(MAIN.resolve("client/UnlockToast.java"));
        assertTrue(toast.contains("CodexReveal.find"),
                "the toast does not ask CodexReveal what a granted id reveals, so its text could "
                        + "disagree with the page it is describing");
    }

    @Test
    void theToastDetectsNewIdsByDiffingAgainstWhatItSawLastTick() throws IOException {
        String toast = Files.readString(Path.of("src/main/java/play/xponer/astronima/client/UnlockToast.java"));
        assertTrue(toast.contains("lastSeen"),
                "the toast has no memory of what it already showed, so it cannot tell a newly "
                        + "granted id from one the player has held since before this session");
    }

    /**
     * GuiTextTest's own two rules, restated for this one new overlay: no raw {@code
     * graphics.text(}, and every {@code RegisterGuiLayersEvent} reserves its place.
     */
    @Test
    void theToastObeysTheModsOwnGuiConventions() throws IOException {
        String toast = Files.readString(Path.of("src/main/java/play/xponer/astronima/client/UnlockToast.java"));
        assertTrue(!toast.contains("graphics.text("),
                "the toast draws text directly instead of going through MachineFrame, so a long "
                        + "title or a non-English one will run off the panel");
        assertTrue(toast.contains("HudPanels.reserve"),
                "the toast never reserves its own screen space, so a pop-up readout can be laid "
                        + "straight on top of it");
    }
}
