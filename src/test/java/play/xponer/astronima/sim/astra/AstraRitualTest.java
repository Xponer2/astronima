package play.xponer.astronima.sim.astra;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-core.md §5.1 / design/astra-ritual-grammar.md §2, verified as player scenarios
 * (rule 11): a rich site sustains a ritual to completion, a poor one watches it die under a
 * structure that is still trying to pull, and the exact moment it dies is a real consequence of
 * the real numbers, not a coin flip.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>A rich, evenly-shared pool sustains the full required duration and completes.</li>
 *   <li>A pool with nothing in it stalls immediately, at elapsed zero.</li>
 *   <li>A pool that starts real but is not enough stalls partway through, neither instantly nor
 *       at the very end.</li>
 *   <li>More arms draw faster: the same starting pool sustains fewer arms longer than more.</li>
 *   <li>A richer baseline (faster refill) sustains longer than a poorer one, from the same
 *       starting density and the same demand — refill has to be doing real work.</li>
 *   <li>On completion, the total drawn is exactly the draw rate times the required duration —
 *       an accounting identity the model must not silently violate.</li>
 *   <li>On a stall, the total drawn is exactly the draw rate times however long it actually ran
 *       — never more than the pool could have given up to that point.</li>
 *   <li>{@code step} advances a running state by exactly one step's worth of real time, not the
 *       whole run at once — the shape a real block entity ticking once per real second needs.</li>
 *   <li>{@code step} is idempotent once a state is no longer running: calling it again on an
 *       already-completed or already-stalled state changes nothing.</li>
 *   <li>{@code run} and a hand-driven loop of {@code step} calls agree exactly — {@code run} is
 *       not a second implementation that could quietly drift from the one a real ritual ticks.</li>
 * </ul>
 * <strong>Mutations proven to go red (rule 12's second half), reverted after each check:</strong>
 * letting a step draw even when the pool cannot cover it (removing the stall check) breaks the
 * "never draws more than available" accounting; ignoring arm count in the draw rate breaks the
 * "more arms drain faster" comparison. Both planted by hand against this file's own logic while
 * writing it, run red, then reverted.
 */
class AstraRitualTest {

    private static final double TOLERANCE = 1.0e-6;

    @Test
    void aRichEvenlySharedPoolSustainsTheFullDurationAndCompletes() {
        List<AstraRitual.TapPoint> tapPoints = List.of(
                new AstraRitual.TapPoint(1.0, 1.0),
                new AstraRitual.TapPoint(1.0, 1.0),
                new AstraRitual.TapPoint(1.0, 1.0));

        AstraRitual.Outcome outcome = AstraRitual.run(tapPoints, 3);

        assertTrue(outcome.completed(), "three full-density arms must sustain a three-arm draw");
        assertEquals(60.0, outcome.elapsedSeconds(), TOLERANCE,
                "a completed ritual must have run for the full required duration");
    }

    @Test
    void aPoolWithNothingInItStallsImmediately() {
        List<AstraRitual.TapPoint> tapPoints = List.of(new AstraRitual.TapPoint(0.0, 0.0));

        AstraRitual.Outcome outcome = AstraRitual.run(tapPoints, 1);

        assertFalse(outcome.completed(), "an empty tap point must not sustain any real draw");
        assertEquals(0.0, outcome.elapsedSeconds(), TOLERANCE,
                "nothing to draw must stall on the very first step, not partway through");
        assertEquals(0.0, outcome.totalDrawn(), TOLERANCE,
                "a ritual that never drew anything must report zero drawn, not a phantom amount");
    }

    @Test
    void aPoolThatStartsRealButIsNotEnoughStallsPartwayThrough() {
        // Small enough that it cannot reach the 60-second requirement, large enough that it is
        // not the zero-pool case above - this must land strictly between the two.
        List<AstraRitual.TapPoint> tapPoints = List.of(new AstraRitual.TapPoint(0.05, 0.05));

        AstraRitual.Outcome outcome = AstraRitual.run(tapPoints, 1);

        assertFalse(outcome.completed(), "a small starting pool with a slow-refilling baseline "
                + "must not be able to sustain the full duration");
        assertTrue(outcome.elapsedSeconds() > 0.0, "some real draw must happen before it dies");
        assertTrue(outcome.elapsedSeconds() < 60.0, "it must not somehow reach the full duration");
    }

    @Test
    void moreArmsDrawFasterAndExhaustTheSameStartingPoolSooner() {
        List<AstraRitual.TapPoint> smallPool = List.of(new AstraRitual.TapPoint(0.1, 0.1));

        AstraRitual.Outcome fewerArms = AstraRitual.run(smallPool, 1);
        AstraRitual.Outcome moreArms = AstraRitual.run(smallPool, 4);

        assertFalse(fewerArms.completed());
        assertFalse(moreArms.completed());
        assertTrue(moreArms.elapsedSeconds() < fewerArms.elapsedSeconds(),
                "a higher arm count draws faster and must exhaust the identical starting pool in "
                        + "less time, not the same time regardless of demand");
    }

    @Test
    void aRicherBaselineSustainsLongerThanAPoorerOneFromTheSameStart() {
        List<AstraRitual.TapPoint> richBaseline = List.of(new AstraRitual.TapPoint(0.1, 1.0));
        List<AstraRitual.TapPoint> poorBaseline = List.of(new AstraRitual.TapPoint(0.1, 0.11));

        AstraRitual.Outcome richOutcome = AstraRitual.run(richBaseline, 1);
        AstraRitual.Outcome poorOutcome = AstraRitual.run(poorBaseline, 1);

        assertTrue(richOutcome.elapsedSeconds() > poorOutcome.elapsedSeconds(),
                "astra-core.md §3: diffusion is faster where the surroundings are richer - the "
                        + "same starting density with a richer baseline must be sustained longer, "
                        + "not for the same time regardless of what it refills toward");
    }

    @Test
    void onCompletionTotalDrawnIsExactlyRateTimesTheRequiredDuration() {
        List<AstraRitual.TapPoint> tapPoints = List.of(
                new AstraRitual.TapPoint(1.0, 1.0),
                new AstraRitual.TapPoint(1.0, 1.0));

        AstraRitual.Outcome outcome = AstraRitual.run(tapPoints, 2);

        assertTrue(outcome.completed());
        double expected = AstraRitual.drawRatePerSecond(2) * outcome.elapsedSeconds();
        assertEquals(expected, outcome.totalDrawn(), TOLERANCE,
                "total drawn must be an exact accounting of rate times time actually run");
    }

    @Test
    void onAStallTotalDrawnIsExactlyRateTimesHowLongItActuallyRan() {
        List<AstraRitual.TapPoint> tapPoints = List.of(new AstraRitual.TapPoint(0.05, 0.05));

        AstraRitual.Outcome outcome = AstraRitual.run(tapPoints, 1);

        assertFalse(outcome.completed());
        double expected = AstraRitual.drawRatePerSecond(1) * outcome.elapsedSeconds();
        assertEquals(expected, outcome.totalDrawn(), TOLERANCE,
                "a stalled ritual's own drawn total must match exactly what it drew before dying, "
                        + "never more than the pool could have actually given up");
    }

    @Test
    void stepAdvancesARunningStateByExactlyOneStepOfRealTime() {
        AstraRitual.State state = AstraRitual.State.start(
                List.of(new AstraRitual.TapPoint(1.0, 1.0)), 1);

        AstraRitual.State afterOneStep = AstraRitual.step(state);

        assertEquals(AstraRitual.Phase.RUNNING, afterOneStep.phase(),
                "one step on a rich pool must still be running, not already finished");
        assertEquals(1.0, afterOneStep.elapsedSeconds(), TOLERANCE,
                "one step must advance elapsed time by exactly one step's worth, not the whole run");
    }

    /**
     * <strong>Deliberately a completed state, not a stalled one.</strong> A stalled empty pool
     * would reproduce an identical result even without the idempotence guard — nothing changes
     * between two failed draw attempts against the same untouched tap points, so that shape
     * cannot actually tell a missing guard from a working one. A completed state is still rich
     * (it just finished sustaining a real draw): stepping it again with no guard would draw once
     * more and push elapsed time and total drawn past the required duration, which is the real
     * bug this test exists to catch.
     */
    @Test
    void stepIsIdempotentOnceAStateIsNoLongerRunning() {
        List<AstraRitual.TapPoint> tapPoints = List.of(new AstraRitual.TapPoint(1.0, 1.0));
        AstraRitual.State state = AstraRitual.State.start(tapPoints, 1);
        while (state.phase() == AstraRitual.Phase.RUNNING) {
            state = AstraRitual.step(state);
        }
        assertEquals(AstraRitual.Phase.COMPLETED, state.phase(), "test setup: must complete");

        AstraRitual.State steppedAgain = AstraRitual.step(state);

        assertEquals(state.phase(), steppedAgain.phase());
        assertEquals(state.elapsedSeconds(), steppedAgain.elapsedSeconds(), TOLERANCE,
                "stepping an already-completed state again must not advance elapsed time past "
                        + "the required duration it already finished at");
        assertEquals(state.totalDrawn(), steppedAgain.totalDrawn(), TOLERANCE,
                "stepping an already-completed state again must not draw even more astra from a "
                        + "ritual that already finished");
    }

    @Test
    void runAgreesExactlyWithAHandDrivenLoopOfStepCalls() {
        List<AstraRitual.TapPoint> tapPoints = List.of(
                new AstraRitual.TapPoint(1.0, 1.0),
                new AstraRitual.TapPoint(1.0, 1.0),
                new AstraRitual.TapPoint(1.0, 1.0));

        AstraRitual.Outcome viaRun = AstraRitual.run(tapPoints, 3);

        AstraRitual.State state = AstraRitual.State.start(tapPoints, 3);
        while (state.phase() == AstraRitual.Phase.RUNNING) {
            state = AstraRitual.step(state);
        }

        assertEquals(viaRun.completed(), state.phase() == AstraRitual.Phase.COMPLETED,
                "run() and a hand-driven step() loop must agree on the outcome - run() must not "
                        + "be a second, independently-drifting implementation of the same physics");
        assertEquals(viaRun.elapsedSeconds(), state.elapsedSeconds(), TOLERANCE);
        assertEquals(viaRun.totalDrawn(), state.totalDrawn(), TOLERANCE);
    }
}
