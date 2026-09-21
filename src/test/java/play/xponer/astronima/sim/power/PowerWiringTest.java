package play.xponer.astronima.sim.power;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the world actually applies this tier's two laws, asserted as source facts.
 *
 * <p><strong>What could not be staged, and why</strong> (rule 14). A cable's resistive loss is
 * small by construction, because the whole tier's power is small: one array makes 37 W and a
 * fifteen-block run keeps about 5.6 W of it. Against a buried, insulated room's 216 W heat
 * budget that is under three per cent — <em>not measurable as a temperature</em>, so no
 * gametest can watch a corridor warm from one cable. Building twenty arrays to make it visible
 * would be staging an experiment no player will ever run.
 *
 * <p><strong>Where the assertions went instead.</strong> That the arithmetic conserves energy —
 * delivered plus heat equals sent — is asserted in {@link TransmissionTest}. That the delivery
 * side reaches the player is asserted by {@code scenario_a_long_cable_run_delivers_less}. What
 * neither can see is whether the *heat* half is wired at all: a run that quietly dropped its
 * losses would pass both. That is what this file checks.
 *
 * <p>The gap is worth stating rather than papering over: at this tier the heating is a
 * conservation law rather than a thermal effect a player will feel. It becomes one when
 * generation scales — the fuel cell and the RTG are kilowatt devices, and a lossy run from one
 * of those is a genuinely warm corridor.
 */
class PowerWiringTest {

    private static final Path MAIN = Path.of("src/main/java/play/xponer/astronima");

    /**
     * <em>"Where did the rest of it go?"</em> — answered by the code, not only by the model.
     *
     * <p>Both paths that move energy have to shed what they lose: the array pushing into a run,
     * and a machine drawing back down one. Mutating {@code PowerRun.shedAlong} into a no-op
     * produced no failure anywhere until this existed, which is the definition of an unguarded
     * law.
     */
    @Test
    void bothEndsOfARunShedWhatTheRunLoses() throws IOException {
        String array = Files.readString(
                MAIN.resolve("block/entity/SolarArrayBlockEntity.java"));
        String machine = Files.readString(
                MAIN.resolve("block/entity/ProcessingBlockEntity.java"));

        assertTrue(array.contains("PowerRun.sendAlong"),
                "the solar array sends energy down a run and never accounts for what the run"
                        + " keeps - those joules simply cease to exist, which is the one thing"
                        + " this tier is written to make impossible");
        assertTrue(machine.contains("PowerRun.sendAlong"),
                "a machine draws back down a run and never accounts for what the run keeps -"
                        + " same disappearance, from the other end");
    }

    /**
     * <strong>And it is now impossible to write the bug this test was written for.</strong>
     *
     * <p>The original shape was two calls — deliver, then shed — and forgetting the second made
     * joules cease to exist with nothing red anywhere. That is why this file exists at all. One
     * method that returns what arrives <em>and</em> deposits what did not cannot be half-used, so
     * the guard below is about keeping it that way: if a "delivered without shedding" method ever
     * comes back, the trap comes back with it.
     */
    @Test
    void thereIsNoWayToDeliverWithoutShedding() throws IOException {
        String run = Files.readString(MAIN.resolve("power/PowerRun.java"));
        assertTrue(run.contains("shedAlong(level, run, split.heatJ())"),
                "PowerRun.sendAlong no longer deposits the loss it computed");
        assertTrue(!java.nio.file.Files.exists(
                        java.nio.file.Path.of("src/main/java/play/xponer/astronima/sim/power",
                                "Transmission.java")),
                "the flat per-block loss is back. design/electrical.md opens by promising to"
                        + " replace it with the law, and two conductor physics in one game means"
                        + " a run costs different amounts depending on which system laid it");
    }

    /**
     * The loss lands on the <em>cable</em>, not at either end.
     *
     * <p>The array is usually outdoors and the machine is usually in the workshop; depositing
     * the loss at either would put the warmth somewhere the player did not lay it, and the
     * placement decision this slice exists for would evaporate.
     */
    @Test
    void theLossIsDepositedAlongTheCableItself() throws IOException {
        String run = Files.readString(MAIN.resolve("power/PowerRun.java"));

        assertTrue(run.contains("run.cables()"),
                "the losses are not spread over the cable blocks, so they are landing at one"
                        + " end of the run - which is not where a conductor gets warm");
        assertTrue(run.contains("addHeatJoules"),
                "PowerRun does not put anything into the atmosphere at all");
    }

    /**
     * And the two energy sources must still agree about what a machine does to its room.
     *
     * <p>{@code machines.md} §7: the physics must not change with the energy source. A cranked
     * machine and a powered one doing the same work heat the room by the same amount, which is
     * asserted numerically in {@link PowerBalanceTest} and structurally here — one method
     * decides it for both.
     */
    @Test
    void oneMethodDecidesTheHeatForBothEnergySources() throws IOException {
        String machine = Files.readString(
                MAIN.resolve("block/entity/ProcessingBlockEntity.java"));

        int shedders = machine.split("private void shedWorkHeat", -1).length - 1;
        assertTrue(shedders == 1,
                "found " + shedders + " methods deciding a machine's waste heat - two of them"
                        + " is two answers, and machines.md §7 says the physics must not change"
                        + " with the energy source");
    }
}
