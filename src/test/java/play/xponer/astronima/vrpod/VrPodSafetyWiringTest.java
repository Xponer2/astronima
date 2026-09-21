package play.xponer.astronima.vrpod;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * The one thing that matters about "explosions reset instead of killing"
 * (design/vr-simulation-pod.md §3/§4/§6): that it can never fire outside the VR Simulation Pod's
 * own dimension. This project's gametest harness cannot give a real death to a real player (see
 * reference-gametest-harness-limits), so unlike every other mechanic here this one is guarded by
 * reading the source rather than by running the event — the mutation record in that design doc's
 * §7 is the reason this file exists: mutating the dimension check to its opposite passed every
 * other test in the suite.
 */
class VrPodSafetyWiringTest {

    private static final Path SAFETY = Path.of(
            "src/main/java/play/xponer/astronima/vrpod/VrPodSafety.java");

    @Test
    void theDeathGuardChecksTheVrLevelBeforeCancellingAnything() throws IOException {
        String source = Files.readString(SAFETY);
        int at = source.indexOf("public static void onLivingDeath(");
        assertTrue(at > 0, "onLivingDeath is gone or renamed; this guard has nothing to check");
        String body = source.substring(at, source.indexOf("\n    }", at));

        int dimensionCheck = body.indexOf("ModDimensions.VR_LEVEL");
        int cancel = body.indexOf("setCanceled(true)");
        assertTrue(dimensionCheck >= 0,
                "onLivingDeath no longer checks ModDimensions.VR_LEVEL at all - it would forgive "
                        + "death everywhere in the game, not only inside the pod");
        assertTrue(cancel >= 0, "onLivingDeath no longer cancels the event at all");
        assertTrue(dimensionCheck < cancel,
                "onLivingDeath cancels death before checking which level it is in - the dimension "
                        + "check has to gate the cancellation, not follow it");
    }

    /**
     * Game-design audit #2, finding B: dropping the one {@code vr_simulation_pod} item while
     * already inside the void voids it for good, and the death-cancel above then means the
     * player can never even die to reset - a permanent softlock on a server where they aren't
     * opped for the debug-command exit. Cancelling {@link ItemTossEvent} alone does not undo the
     * inventory removal (the event's own doc comment says so), so the guard checks that the
     * stack is actually handed back, not merely that the event is cancelled.
     */
    @Test
    void theItemTossGuardChecksTheVrLevelAndActuallyReturnsTheStack() throws IOException {
        String source = Files.readString(SAFETY);
        int at = source.indexOf("public static void onItemToss(");
        assertTrue(at > 0, "onItemToss is gone or renamed; this guard has nothing to check");
        String body = source.substring(at, source.indexOf("\n    }", at));

        int dimensionCheck = body.indexOf("ModDimensions.VR_LEVEL");
        int podCheck = body.indexOf("ModItems.VR_SIMULATION_POD");
        int cancel = body.indexOf("setCanceled(true)");
        int giveBack = body.indexOf("getInventory().add(");
        assertTrue(dimensionCheck >= 0,
                "onItemToss no longer checks ModDimensions.VR_LEVEL at all - it would swallow "
                        + "every dropped item everywhere in the game, not only the pod inside it");
        assertTrue(podCheck >= 0,
                "onItemToss no longer checks ModItems.VR_SIMULATION_POD - it would swallow every "
                        + "dropped item inside the VR level, not only the pod");
        assertTrue(cancel >= 0, "onItemToss no longer cancels the event at all");
        assertTrue(giveBack >= 0,
                "onItemToss cancels the toss but no longer hands the stack back - cancelling "
                        + "ItemTossEvent alone still voids the item, per the event's own doc comment");
        assertTrue(dimensionCheck < cancel && podCheck < cancel,
                "onItemToss cancels the toss before checking level/item - both checks have to "
                        + "gate the cancellation, not follow it");
    }
}
