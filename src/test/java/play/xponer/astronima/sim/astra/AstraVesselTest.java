package play.xponer.astronima.sim.astra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-core.md §5 / astra-precipitation.md §1.2, verified as player scenarios (rule 11): a
 * player who leaves a full collector alone comes back to less than they left, and the longer they
 * wait, the more they lose — but never more than they had.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>A held charge left alone for real time reads lower than it started, never higher.</li>
 *   <li>Waiting longer loses more, monotonically — not a one-shot penalty.</li>
 *   <li>It never overshoots past zero, however long the wait.</li>
 *   <li>Zero elapsed time, or an already-empty charge, changes nothing.</li>
 *   <li>A richer charge loses more in absolute terms over the same wait than a poorer one, the
 *       same "concentrating a thin field" shape {@code AstraField}'s own sweep already has, since
 *       both are proportional decay processes.</li>
 * </ul>
 * <strong>Mutation proven to go red (rule 12's second half), reverted after the check:</strong>
 * removing the exponent's negative sign (decaying away from zero instead of toward it) breaks the
 * "never exceeds where it started" scenario. Planted by hand against this file's own logic while
 * writing it, run red, then reverted.
 */
class AstraVesselTest {

    private static final double TOLERANCE = 1.0e-9;

    @Test
    void aHeldChargeLeftAloneReadsLowerNeverHigher() {
        double after = AstraVessel.afterLeak(5.0, 60.0);
        assertTrue(after < 5.0, "a real wait must leak something away, not leave the charge flat");
        assertTrue(after > 0.0, "a one-minute wait on a five-minute time constant must not have "
                + "leaked everything away yet");
    }

    @Test
    void waitingLongerLosesMoreMonotonically() {
        double afterShortWait = AstraVessel.afterLeak(5.0, 60.0);
        double afterLongWait = AstraVessel.afterLeak(5.0, 600.0);
        assertTrue(afterLongWait < afterShortWait,
                "waiting longer must leak more, not the same fixed amount regardless of time");
    }

    @Test
    void itNeverOvershootsPastZeroNoMatterHowLongTheWait() {
        double afterAnAbsurdWait = AstraVessel.afterLeak(5.0, 1_000_000.0);
        assertTrue(afterAnAbsurdWait >= 0.0, "a leak must never read negative");
        assertTrue(afterAnAbsurdWait < 0.001, "an absurdly long wait must read as essentially "
                + "fully leaked away");
    }

    @Test
    void zeroElapsedTimeOrAnAlreadyEmptyChargeChangesNothing() {
        assertEquals(5.0, AstraVessel.afterLeak(5.0, 0.0), TOLERANCE,
                "no time passing must leak nothing");
        assertEquals(0.0, AstraVessel.afterLeak(0.0, 600.0), TOLERANCE,
                "an already-empty charge has nothing left to leak");
    }

    @Test
    void aRicherChargeLosesMoreInAbsoluteTermsThanAPoorerOneOverTheSameWait() {
        double richLoss = 10.0 - AstraVessel.afterLeak(10.0, 120.0);
        double poorLoss = 2.0 - AstraVessel.afterLeak(2.0, 120.0);
        assertTrue(richLoss > poorLoss,
                "proportional decay means a fuller vessel loses more in absolute terms over the "
                        + "same wait, not the same flat amount regardless of how much it held");
    }
}
