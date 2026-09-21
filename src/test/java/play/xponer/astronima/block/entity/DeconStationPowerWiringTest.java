package play.xponer.astronima.block.entity;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Game-design audit #2, finding G: the decon booth's UV lamp never checked {@code CableNetworks}
 * at all, making it the one Power-tier machine in the mod immune to a power outage. The actual
 * decision ({@code Decontamination.lampShouldRun}) is a plain-JUnit-testable, Minecraft-free
 * method covered directly by {@code DecontaminationTest} — this guard exists because no gametest
 * harness player is discoverable via {@code getNearestPlayer} (see
 * reference-gametest-harness-limits), so there is no real door left to prove the *wiring* itself
 * through except reading the source, the same reason {@code VrPodSafetyWiringTest} exists.
 */
class DeconStationPowerWiringTest {

    private static final Path SOURCE = Path.of(
            "src/main/java/play/xponer/astronima/block/entity/DeconStationBlockEntity.java");

    @Test
    void theLampPhaseActuallyDrawsPowerBeforeDecidingWhetherToRun() throws IOException {
        String source = Files.readString(SOURCE);
        int at = source.indexOf("public void serverTick(");
        assertTrue(at > 0, "serverTick is gone or renamed; this guard has nothing to check");
        String body = source.substring(at, source.indexOf("\n    }", at));

        int drawCall = body.indexOf("drawLampPower(");
        int litSeconds = body.indexOf("litSeconds");
        int decision = body.indexOf("Decontamination.lampShouldRun(");
        assertTrue(drawCall >= 0,
                "serverTick no longer calls drawLampPower at all - the lamp would run for free "
                        + "again, exactly the bug this rule fixed");
        assertTrue(litSeconds >= 0,
                "serverTick no longer scales exposure by the drawn power fraction");
        assertTrue(decision >= 0,
                "serverTick no longer calls Decontamination.lampShouldRun at all");
        assertTrue(drawCall < decision,
                "serverTick decides whether the lamp should run before actually drawing power - "
                        + "the draw has to happen first, or the decision is reading stale power");
    }
}
