package play.xponer.astronima.sim.suit.repair;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.suit.SuitSubsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Properties every repair must satisfy, whatever its verb.
 *
 * <p>The most important one is that none of them can strand a player: a repair that
 * could become impossible would be a softlock in a game where the suit is the only
 * thing keeping you alive.
 */
class RepairTaskTest {
    @Test
    void everySubsystemHasItsOwnKindOfWork() {
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            RepairTask task = RepairTasks.forSubsystem(subsystem);
            assertSame(subsystem, task.subsystem());
            assertFalse(task.isComplete(), subsystem + " must not start finished");
            assertEquals(0f, task.progress(), 1e-6, subsystem + " must start at zero");
        }
    }

    /** Six subsystems, six distinct classes — the whole point of the package. */
    @Test
    void noTwoSubsystemsShareAProcedure() {
        var classes = new java.util.HashSet<Class<?>>();
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            classes.add(RepairTasks.forSubsystem(subsystem).getClass());
        }
        assertEquals(SuitSubsystem.values().length, classes.size(),
                "each subsystem needs a genuinely different interaction, not a reskin");
    }

    /**
     * Quality is a floor, not a cliff. However badly a job goes it must stay usable,
     * or a player could repair themselves into a suit that is worse than no suit.
     */
    @Test
    void qualityNeverFallsBelowTheUsableFloor() {
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            RepairTask task = RepairTasks.forSubsystem(subsystem);
            abuse(task);
            assertTrue(task.quality() >= 0.4f,
                    subsystem + " bottomed out at " + task.quality());
            assertTrue(task.quality() <= 1.0f, subsystem + " exceeded full quality");
        }
    }

    /** Progress must stay in range no matter how badly the operator behaves. */
    @Test
    void progressStaysInRangeUnderAbuse() {
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            RepairTask task = RepairTasks.forSubsystem(subsystem);
            abuse(task);
            assertTrue(task.progress() >= 0f && task.progress() <= 1f,
                    subsystem + " reported progress " + task.progress());
        }
    }

    @Test
    void everyTaskAlwaysHasSomethingToTellTheOperator() {
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            RepairTask task = RepairTasks.forSubsystem(subsystem);
            assertNotEquals("", task.hintKey(), subsystem + " gave no hint");
            abuse(task);
            assertNotEquals("", task.hintKey(), subsystem + " gave no hint after abuse");
        }
    }

    /** Hammers a task with plausible-but-wrong input of every kind it accepts. */
    private static void abuse(RepairTask task) {
        for (int i = 0; i < 200; i++) {
            switch (task) {
                case SealPressureTest seal -> {
                    seal.applyHold(0.05);
                    if (i % 40 == 0) {
                        seal.release();
                    }
                    if (i % 70 == 0) {
                        seal.restart();
                    }
                }
                case LatchSequence latches -> {
                    latches.beginTorque(i % (LatchSequence.LATCH_COUNT + 2) - 1);
                    if (i % 3 == 0) {
                        latches.release();
                    }
                    latches.rework(i % LatchSequence.LATCH_COUNT);
                }
                case RegulatorCalibration dial -> dial.setDial(i % 2 == 0 ? -5 : 5);
                case CartridgeSeating push -> {
                    push.beginPush();
                    if (i % 5 == 0) {
                        push.release();
                    }
                }
                case InsulationRoute route -> route.steer(i % 2 == 0 ? -3 : 3);
                case SolderJoints board -> board.touch(i * 0.013 % 1.0, i * 0.031 % 1.0);
                case GloveLeakHunt glove -> {
                    if (i % 7 == 0) {
                        glove.reverse();
                    }
                    if (i % 11 == 0) {
                        glove.patch();
                    }
                    if (i % 23 == 0) {
                        glove.repressurise();
                    }
                }
                default -> throw new AssertionError("unhandled task " + task.getClass());
            }
            task.tick(0.05);
        }
    }
}
