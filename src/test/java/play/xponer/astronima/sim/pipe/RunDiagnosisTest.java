package play.xponer.astronima.sim.pipe;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.pipe.RunDiagnosis.Survey;
import play.xponer.astronima.sim.pipe.RunDiagnosis.Verdict;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the wrench says about a line, as the builds a player actually produces.
 *
 * <p>The interesting part is not any single verdict — it is the <strong>ordering</strong>.
 * A run can have three things wrong at once, and naming the least important one sends the
 * player to the wrong block, which is worse than saying nothing because they will act on it.
 */
class RunDiagnosisTest {

    /** A good line: two rooms joined, valve wide, nothing pushing. */
    private static Survey healthy() {
        return new Survey(6, 2, 0, 1.0, false, false, null);
    }

    /**
     * <em>"I ran a pipe out of the room and nothing happens."</em>
     *
     * <p>The commonest first build in the mod, and it does nothing at all: gas moves
     * <em>between</em> volumes, so one volume is a dead end by definition. Until now the
     * only evidence was a pipe sitting there.
     */
    @Test
    void aLineToNowhereSaysSo() {
        Survey oneRoom = new Survey(6, 1, 0, 1.0, false, false, null);

        assertSame(Verdict.GOES_NOWHERE, RunDiagnosis.verdict(oneRoom));
        assertTrue(RunDiagnosis.verdict(oneRoom).isFault());
        assertTrue(RunDiagnosis.label(oneRoom).contains("two ends"),
                "the label must say what to do, got: " + RunDiagnosis.label(oneRoom));
    }

    /**
     * <em>"Same line, but with a pump on it."</em>
     *
     * <p>A pump is the second end. One room and a pump is a complete, working build — and
     * calling it a dead end would tell a player their correct airlock is wrong, which is
     * precisely the class of mistake PLAN rule 17 was written about.
     */
    @Test
    void aPumpIsTheOtherEndOfALine() {
        Survey pumped = new Survey(6, 1, 0, 1.0, true, false, null);

        assertFalse(RunDiagnosis.verdict(pumped).isFault(),
                "one room plus a pump is a working build, not a dead end");
        assertSame(Verdict.IDLE, RunDiagnosis.verdict(pumped));
    }

    /**
     * <em>"The valve is shut and I cannot tell."</em>
     *
     * <p>Reported from play more than once. It outranks everything: nothing past a shut
     * valve is even reachable, so any other complaint about the run is about a line the
     * player cannot see the far end of anyway.
     */
    @Test
    void aShutValveOutranksEveryOtherFault() {
        // Shut, *and* going nowhere, *and* not moving — three things wrong at once.
        Survey shutAndStranded = new Survey(6, 0, 0, 0.0, false, false, null);

        assertSame(Verdict.SHUT_VALVE, RunDiagnosis.verdict(shutAndStranded),
                "a shut valve must be named first - everything beyond it is unreachable");
        assertTrue(RunDiagnosis.label(shutAndStranded).contains("open it"),
                "got: " + RunDiagnosis.label(shutAndStranded));
    }

    /**
     * A part-open valve is not a fault — it is a decision — but it is worth saying, because
     * the flow it passes is nothing like the bore it shows.
     */
    @Test
    void aThrottledLineReportsFlowRatherThanBore() {
        Survey half = new Survey(6, 2, 0, 0.5, false, false, null);

        assertSame(Verdict.THROTTLED, RunDiagnosis.verdict(half));
        assertFalse(RunDiagnosis.verdict(half).isFault(),
                "throttling is something the player chose, not something broken");
        // Half bore is a sixteenth of the flow. Showing "50%" here would be the comfortable
        // lie the valve's own gauge already refuses to tell.
        assertTrue(RunDiagnosis.label(half).contains("6%"),
                "expected the flow, not the bore, got: " + RunDiagnosis.label(half));
    }

    /** A wide-open line is not reported as throttled by a rounding error. */
    @Test
    void aWideOpenLineIsNotCalledThrottled() {
        assertSame(Verdict.IDLE, RunDiagnosis.verdict(healthy()));
        assertSame(Verdict.THROTTLED,
                RunDiagnosis.verdict(new Survey(6, 2, 0, 0.9, false, false, null)),
                "nine-tenths of a bore is two-thirds of the flow - worth saying");
    }

    /** Gas actually moving outranks the shape of the line: it is plainly working. */
    @Test
    void aWorkingLineSaysItIsWorking() {
        Survey moving = new Survey(6, 2, 1, 1.0, true, true, null);

        assertSame(Verdict.FLOWING, RunDiagnosis.verdict(moving));
        assertFalse(RunDiagnosis.verdict(moving).isFault());
    }

    /**
     * D3's own "colour-coded contents" half, in words: a run carrying a known gas says which
     * one, and a run with nothing in it says nothing extra rather than a false "()" .
     */
    @Test
    void theLabelNamesTheGasWhenOneIsKnown() {
        Survey carryingOxygen = new Survey(6, 2, 1, 1.0, true, true,
                play.xponer.astronima.sim.Gas.OXYGEN);
        Survey carryingNothingKnown = new Survey(6, 2, 1, 1.0, true, true, null);

        assertTrue(RunDiagnosis.label(carryingOxygen).contains("O2"),
                "got: " + RunDiagnosis.label(carryingOxygen));
        assertFalse(RunDiagnosis.label(carryingNothingKnown).contains("("),
                "no known gas should mean no parenthetical at all, got: "
                        + RunDiagnosis.label(carryingNothingKnown));
    }

    /**
     * A line that is moving gas <em>through a throttle</em> still reads as working.
     *
     * <p>Deliberate: the player who set the throttle does not need telling about it every
     * time they look, and "carrying gas" is the answer to the question they asked.
     */
    @Test
    void movingOutranksThrottled() {
        assertSame(Verdict.FLOWING, RunDiagnosis.verdict(new Survey(6, 2, 0, 0.5, true, true, null)));
    }

    /** Every verdict has something to say, and no two say the same thing. */
    @Test
    void everyVerdictIsReachableAndDistinct() {
        Survey[] rows = {
                new Survey(1, 0, 0, 0.0, false, false, null),   // shut
                new Survey(6, 1, 0, 1.0, false, false, null),   // nowhere
                new Survey(6, 2, 0, 0.5, false, false, null),   // throttled
                new Survey(6, 2, 0, 1.0, false, false, null),   // idle
                new Survey(6, 2, 0, 1.0, true, true, null),     // flowing
        };
        var seen = new java.util.HashSet<Verdict>();
        var labels = new java.util.HashSet<String>();
        for (Survey row : rows) {
            seen.add(RunDiagnosis.verdict(row));
            labels.add(RunDiagnosis.label(row));
            assertFalse(RunDiagnosis.label(row).isBlank());
        }
        assertEquals(Verdict.values().length, seen.size(),
                "a verdict nothing can produce is dead code: " + seen);
        assertEquals(rows.length, labels.size(),
                "two different states read the same to the player: " + labels);
    }
}
