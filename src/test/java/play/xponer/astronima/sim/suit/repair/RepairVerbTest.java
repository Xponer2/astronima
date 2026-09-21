package play.xponer.astronima.sim.suit.repair;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Each verb tested on its own terms — what specifically makes it that kind of work,
 * and what specifically goes wrong when it is done badly.
 */
class RepairVerbTest {
    private static final double STEP = 0.05;

    // ------------------------------------------------------ helmet seal: apply, watch

    /** The band is two-sided: holding longer is not a safe strategy. */
    @Test
    void tooMuchSealantLeaksJustAsTooLittleDoes() {
        assertTrue(leakFor(0.5) > 0, "a thin smear must leak");
        assertEquals(0.0, leakFor(1.0), 1e-9, "correct coverage must hold flat");
        assertTrue(leakFor(1.6) > 0, "a proud bead must leak too");
    }

    private static double leakFor(double coverage) {
        SealPressureTest seal = new SealPressureTest();
        seal.applyHold(coverage / SealPressureTest.APPLY_RATE);
        seal.release();
        return seal.leakRateKPaPerSecond();
    }

    @Test
    void aGoodSealHoldsItsTraceAndPasses() {
        SealPressureTest seal = new SealPressureTest();
        seal.applyHold(1.0 / SealPressureTest.APPLY_RATE);
        seal.release();
        runFor(seal, SealPressureTest.HOLD_SECONDS + 0.2);

        assertTrue(seal.isComplete());
        assertEquals(SealPressureTest.TEST_PRESSURE_KPA, seal.pressureKPa(), 0.01,
                "a good seal should not drop pressure at all");
        assertEquals(1f, seal.quality(), 1e-6);
    }

    /** A bad seal fails the test and sends you back to reapply — never destroys it. */
    @Test
    void aBadSealFailsTheTestAndIsWorthLessWhenItFinallyPasses() {
        SealPressureTest seal = new SealPressureTest();
        seal.applyHold(0.3 / SealPressureTest.APPLY_RATE);
        seal.release();
        runFor(seal, SealPressureTest.HOLD_SECONDS + 0.2);

        assertFalse(seal.isComplete());
        assertEquals(SealPressureTest.Phase.APPLYING, seal.phase(), "it must send you back");
        assertEquals(2, seal.attempts());

        seal.applyHold(1.0 / SealPressureTest.APPLY_RATE);
        seal.release();
        runFor(seal, SealPressureTest.HOLD_SECONDS + 0.2);
        assertTrue(seal.isComplete());
        assertTrue(seal.quality() < 1f, "the redo should cost quality");
    }

    // ------------------------------------------------------- tank mount: order, torque

    @Test
    void latchesMustBeTorquedInTheStarPattern() {
        LatchSequence latches = new LatchSequence();
        int expected = latches.expectedLatch();
        int wrong = (expected + 1) % LatchSequence.LATCH_COUNT;

        latches.beginTorque(wrong);
        assertEquals(-1, latches.holding(), "the wrong latch must not engage");
        assertEquals(1, latches.mistakes());

        latches.beginTorque(expected);
        assertEquals(expected, latches.holding());
    }

    @Test
    void torqueMustLandInSpec_notMerelyBeApplied() {
        assertEquals(LatchSequence.LatchState.UNTOUCHED, torqueFor(0.3),
                "under-torqued is not done");
        assertEquals(LatchSequence.LatchState.TIGHT, torqueFor(1.0));
        assertEquals(LatchSequence.LatchState.STRIPPED, torqueFor(1.6),
                "over-torque must strip the thread");
    }

    private static LatchSequence.LatchState torqueFor(double torque) {
        LatchSequence latches = new LatchSequence();
        int latch = latches.expectedLatch();
        latches.beginTorque(latch);
        latches.tick(torque / LatchSequence.TORQUE_RATE);
        latches.release();
        return latches.stateOf(latch);
    }

    @Test
    void aStrippedLatchCanAlwaysBeRecut() {
        LatchSequence latches = new LatchSequence();
        int latch = latches.expectedLatch();
        latches.beginTorque(latch);
        latches.tick(2.0 / LatchSequence.TORQUE_RATE);
        latches.release();
        assertEquals(LatchSequence.LatchState.STRIPPED, latches.stateOf(latch));

        latches.rework(latch);
        assertEquals(LatchSequence.LatchState.UNTOUCHED, latches.stateOf(latch),
                "a stripped latch must be recoverable, or the suit is bricked");
    }

    @Test
    void aCleanSequenceCompletesTheMount() {
        LatchSequence latches = new LatchSequence();
        for (int i = 0; i < LatchSequence.LATCH_COUNT; i++) {
            latches.beginTorque(latches.expectedLatch());
            latches.tick(1.0 / LatchSequence.TORQUE_RATE);
            latches.release();
        }
        assertTrue(latches.isComplete());
        assertEquals(0, latches.mistakes());
        assertEquals(1f, latches.quality(), 1e-6);
    }

    // ------------------------------------------------- regulator: continuous nulling

    /** A single perfect action cannot pass this one — only sustained control can. */
    @Test
    void oneGoodMomentIsNotEnough() {
        RegulatorCalibration dial = new RegulatorCalibration();
        dial.setDial(dial.setpoint());
        dial.tick(STEP);
        assertFalse(dial.isComplete(), "a moment of null must not finish a calibration");
    }

    @Test
    void trackingTheSetpointCalibratesIt() {
        RegulatorCalibration dial = new RegulatorCalibration();
        for (int i = 0; i < 200 && !dial.isComplete(); i++) {
            dial.setDial(dial.setpoint());
            dial.tick(STEP);
        }
        assertTrue(dial.isComplete(), "following the setpoint exactly must succeed");
        assertTrue(dial.quality() > 0.95f, "perfect tracking should be a perfect job");
    }

    @Test
    void sittingAtTheEdgeOfToleranceStillPassesButIsWorseWork() {
        RegulatorCalibration sloppy = new RegulatorCalibration();
        for (int i = 0; i < 400 && !sloppy.isComplete(); i++) {
            sloppy.setDial(sloppy.setpoint() + RegulatorCalibration.TOLERANCE * 0.95);
            sloppy.tick(STEP);
        }
        assertTrue(sloppy.isComplete());
        assertTrue(sloppy.quality() < 0.7f,
                "scraping the tolerance should show up as a worse regulator, got "
                        + sloppy.quality());
    }

    @Test
    void wanderingOffCostsGroundButNotEverything() {
        RegulatorCalibration dial = new RegulatorCalibration();
        for (int i = 0; i < 40; i++) {
            dial.setDial(dial.setpoint());
            dial.tick(STEP);
        }
        double earned = dial.dwellSeconds();
        assertTrue(earned > 0);

        dial.setDial(0.0);
        for (int i = 0; i < 10; i++) {
            dial.tick(STEP);
        }
        assertTrue(dial.dwellSeconds() < earned, "losing the null must cost progress");
        assertTrue(dial.dwellSeconds() > 0, "but not all of it");
    }

    // --------------------------------------------------- scrubber bay: one committed push

    @Test
    void resistanceRisesWithDepth_soTheDetentCanBeFelt() {
        CartridgeSeating push = new CartridgeSeating();
        push.beginPush();
        double atStart = push.pushSpeed();
        push.tick(1.5);
        assertTrue(push.pushSpeed() < atStart,
                "it must slow as it goes in, or the seat is pure reaction time");
    }

    @Test
    void releasingOnTheDetentSeatsIt() {
        CartridgeSeating push = seatAt(CartridgeSeating.SEAT_DEPTH);
        assertTrue(push.isComplete());
        assertTrue(push.quality() > 0.95f, "a clean seat should be a full-life gasket");
    }

    /** Scraping in at the edge of the window works, but the gasket has taken a set. */
    @Test
    void seatingLateIsWorseThanSeatingOnTheDetent() {
        float onDetent = seatAt(CartridgeSeating.SEAT_DEPTH).quality();
        float atEdge = seatAt(CartridgeSeating.CRUSH_DEPTH - 0.005).quality();
        assertTrue(atEdge < onDetent, "a late release should cost quality");
        assertTrue(atEdge >= 0.4f, "but never below the usable floor");
    }

    @Test
    void pushingPastTheDetentCrushesTheGasketAndStartsOver() {
        CartridgeSeating push = seatAt(1.0);
        assertFalse(push.isComplete());
        assertEquals(0.0, push.depth(), 1e-9, "a crushed gasket means starting again");
        assertTrue(push.failedAttempts() > 0);
    }

    @Test
    void stoppingShortDoesNotSeatIt() {
        CartridgeSeating push = seatAt(0.3);
        assertFalse(push.isComplete());
        assertEquals(0.0, push.depth(), 1e-9, "below the grip it springs back out");
    }

    private static CartridgeSeating seatAt(double depth) {
        CartridgeSeating push = new CartridgeSeating();
        push.beginPush();
        for (int i = 0; i < 500 && push.depth() < depth && push.isPushing(); i++) {
            push.tick(STEP);
        }
        push.release();
        return push;
    }

    // ------------------------------------------------- thermal layer: steady tracing

    @Test
    void followingTheChannelFeedsTheThread() {
        InsulationRoute route = new InsulationRoute();
        for (int i = 0; i < 1000 && !route.isComplete(); i++) {
            route.steer(InsulationRoute.channelCentreAt(route.position()));
            route.tick(STEP);
        }
        assertTrue(route.isComplete(), "tracing the channel exactly must finish the route");
        assertEquals(0, route.slips());
        assertEquals(1f, route.quality(), 1e-6);
    }

    @Test
    void leavingTheChannelDropsBackToTheLastAnchor() {
        InsulationRoute route = new InsulationRoute();
        for (int i = 0; i < 100; i++) {
            route.steer(InsulationRoute.channelCentreAt(route.position()));
            route.tick(STEP);
        }
        double reached = route.position();
        assertTrue(reached > route.lastAnchor(), "should be past an anchor to test the drop");

        route.steer(1.0);
        runFor(route, InsulationRoute.SLIP_GRACE_SECONDS + STEP);
        assertTrue(route.position() < reached, "a sustained slip must cost ground");
        assertEquals(1, route.slips());
    }

    /**
     * The fix for a task that was unplayable: a momentary overshoot is not a slip.
     * Without slack, this was the one interaction testing reflexes, which is exactly
     * what threading insulation should not be.
     */
    @Test
    void aBriefWobbleIsForgiven() {
        InsulationRoute route = new InsulationRoute();
        for (int i = 0; i < 60; i++) {
            route.steer(InsulationRoute.channelCentreAt(route.position()));
            route.tick(STEP);
        }
        double reached = route.position();

        // Out of the channel, but corrected well inside the grace window.
        route.steer(1.0);
        route.tick(InsulationRoute.SLIP_GRACE_SECONDS * 0.5);
        assertEquals(0, route.slips(), "a corrected wobble must not count as a slip");
        assertEquals(reached, route.position(), 1e-9, "and must not lose ground");

        // Back in the channel, the grace resets: the next wobble gets full slack too.
        route.steer(InsulationRoute.channelCentreAt(route.position()));
        route.tick(STEP);
        route.steer(1.0);
        route.tick(InsulationRoute.SLIP_GRACE_SECONDS * 0.9);
        assertEquals(0, route.slips(), "grace must reset once back on the channel");
    }

    /** Off the channel the feed stops at once, even while the slip is still forgiven. */
    @Test
    void beingOffChannelStopsProgressImmediately() {
        InsulationRoute route = new InsulationRoute();
        for (int i = 0; i < 40; i++) {
            route.steer(InsulationRoute.channelCentreAt(route.position()));
            route.tick(STEP);
        }
        double reached = route.position();
        route.steer(1.0);
        route.tick(STEP);
        assertEquals(reached, route.position(), 1e-9,
                "you should not keep threading while outside the channel");
    }

    /** The channel has to be wide enough to actually steer down. */
    @Test
    void theChannelIsWideEnoughToFollow() {
        assertTrue(InsulationRoute.CHANNEL_HALF_WIDTH >= 0.15,
                "a channel this narrow is a twitch test, not a steering one");
    }

    /** Ground is lost back to an anchor, never all the way to the start. */
    @Test
    void slipsNeverUndoTheWholeRoute() {
        InsulationRoute route = new InsulationRoute();
        for (int i = 0; i < 400 && route.position() < 0.7; i++) {
            route.steer(InsulationRoute.channelCentreAt(route.position()));
            route.tick(STEP);
        }
        for (int i = 0; i < 50; i++) {
            route.steer(-1.0);
            route.tick(STEP);
        }
        assertTrue(route.position() >= 0.5,
                "a slip should cost one segment, not the whole job, got " + route.position());
    }

    // ------------------------------------------------------ status display: accuracy

    @Test
    void hittingEveryPadFinishesTheBoard() {
        SolderJoints board = new SolderJoints();
        for (int i = 0; i < board.padCount(); i++) {
            assertEquals(SolderJoints.Touch.SOLDERED, board.touch(board.padX(i), board.padY(i)));
        }
        assertTrue(board.isComplete());
        assertEquals(1f, board.quality(), 1e-6);
    }

    /** A near miss creates new work rather than merely failing — the verb's signature. */
    @Test
    void aNearMissBridgesAndMustBeWicked() {
        SolderJoints board = new SolderJoints();
        double offset = (SolderJoints.PAD_RADIUS + SolderJoints.BRIDGE_RADIUS) / 2;
        // Offset away from the rest of the board, so the near miss can only be
        // attributed to pad 0 and not to a neighbour that happens to be closer.
        assertEquals(SolderJoints.Touch.BRIDGED, board.touch(board.padX(0) - offset, board.padY(0)));
        assertTrue(board.isBridged(0));

        // Soldering every other pad cannot finish the board while a bridge remains.
        for (int i = 1; i < board.padCount(); i++) {
            board.touch(board.padX(i), board.padY(i));
        }
        assertFalse(board.isComplete(), "a bridged board must not pass");

        assertEquals(SolderJoints.Touch.WICKED, board.touch(board.padX(0), board.padY(0)));
        assertEquals(SolderJoints.Touch.SOLDERED, board.touch(board.padX(0), board.padY(0)));
        assertTrue(board.isComplete());
    }

    @Test
    void aTouchInOpenBoardIsJustAMiss() {
        SolderJoints board = new SolderJoints();
        assertEquals(SolderJoints.Touch.MISSED, board.touch(0.99, 0.99));
        assertEquals(1, board.misses());
    }

    private static void runFor(RepairTask task, double seconds) {
        for (double t = 0; t < seconds; t += STEP) {
            task.tick(STEP);
        }
    }
}
