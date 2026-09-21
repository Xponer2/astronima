package play.xponer.astronima.sim.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The seven scenarios from {@code design/calibration.md} §4, written before the code. */
class CalibrationTest {

    /**
     * A long shift at a machine, in work units.
     *
     * <p>Read off the rate the game actually charges rather than guessed: a cranked machine does
     * {@link #crankRate()} work a tick at twenty ticks a second, so this is five minutes of
     * somebody standing there turning the handle. The number that used to be here was a guess -
     * 400, labelled "about an hour" - and it was out by two orders of magnitude, which is how the
     * drift rates came to be tuned so hot that a crusher ruined itself in under a minute.
     */
    private static final double A_LONG_SHIFT = crankRate() * 20 * 60 * 5;

    /**
     * Work per tick for a machine somebody is cranking, read from the class that charges it.
     *
     * <p>Copying the number here would make this test agree with itself forever while the game
     * moved underneath it, which is exactly the failure that produced this rewrite.
     */
    private static double crankRate() {
        try {
            String source = java.nio.file.Files.readString(java.nio.file.Path.of(
                    "src/main/java/play/xponer/astronima/block/entity/ProcessingBlockEntity.java"));
            java.util.regex.Matcher rate = java.util.regex.Pattern
                    .compile("CRANK_RATE = (\\d+)").matcher(source);
            assertTrue(rate.find(), "ProcessingBlockEntity no longer states a CRANK_RATE, so"
                    + " nothing here knows how fast work is actually done");
            return Double.parseDouble(rate.group(1));
        } catch (java.io.IOException e) {
            throw new AssertionError("cannot read the rate work is charged at", e);
        }
    }

    /**
     * <strong>1. A machine you never touch gets worse, and visibly.</strong>
     *
     * <p>The whole point of replacing the slider. A setting that stays where you put it forever is
     * what made the dial a decoration.
     */
    @Test
    void aShiftOfCrushingOpensTheJawsEnoughToNotice() {
        double set = 0.4;
        double now = Calibration.after(set, Calibration.Drift.CRUSHER, A_LONG_SHIFT);

        assertTrue(now > set,
                "the jaws did not open at all, so the setting is still a thing you touch once");
        assertTrue(Calibration.isWorthResetting(set, now),
                "a shift of work did not drift far enough for the machine to be worth walking "
                        + "back to - then the maintenance loop never starts and nothing changed");
    }

    /**
     * <strong>2. Re-calibrating puts it back exactly.</strong>
     *
     * <p>No slow loss that cannot be undone. A machine that got permanently worse every time you
     * used it would be a chore tax with extra steps, and it would make a player stop using it.
     */
    @Test
    void settingItAgainPutsItExactlyBack() {
        double set = 0.4;
        double drifted = Calibration.after(set, Calibration.Drift.CRUSHER, A_LONG_SHIFT);
        assertTrue(drifted != set, "nothing to put back");

        double afterCalibrating = Calibration.after(set, Calibration.Drift.CRUSHER, 0);
        assertEquals(set, afterCalibrating, 1e-9,
                "calibrating did not restore the setting, so a machine gets permanently worse "
                        + "and a player learns to stop using it");
        assertFalse(Calibration.isWorthResetting(set, afterCalibrating),
                "and it should not immediately want doing again");
    }

    /**
     * <strong>3. Drift is proportional to use, not to time.</strong>
     *
     * <p>A player who leaves for the night must not come back to a crusher that ruined itself
     * doing nothing. The suit's wear model already draws this distinction and it is the right one.
     */
    @Test
    void aMachineStandingIdleStaysWhereItWasPut() {
        double set = 0.4;
        assertEquals(set, Calibration.after(set, Calibration.Drift.CRUSHER, 0), 1e-9,
                "an idle machine drifted, so leaving the game running is a punishment");
        assertTrue(Calibration.after(set, Calibration.Drift.CRUSHER, 40)
                        < Calibration.after(set, Calibration.Drift.CRUSHER, 400),
                "ten times the work did not drift it further, so the drift is a timer rather "
                        + "than wear");
    }

    /**
     * <strong>4. A powered servo holds it — to a band, not to a point.</strong>
     *
     * <p>The reward for the electrical tier, and one a player can feel, because they will have
     * spent hours re-setting the thing by hand first. It is deliberately not a cancellation: a
     * servo that held a machine exactly true would turn the whole of this file off for anybody
     * past the tier, and the machines would stop being machines again (design §6.2).
     */
    @Test
    void aServoHoldsTheSettingWithinItsOwnDeadband() {
        double set = 0.4;
        double held = servoed(set, Calibration.Drift.CRUSHER, A_LONG_SHIFT);

        assertTrue(Calibration.error(set, held) <= Calibration.SERVO_DEADBAND + 1e-9,
                "a servoed machine drifted past its deadband over a long shift (" + held
                        + " against a set " + set + ") - then automating it buys nothing and the "
                        + "tier has no reward at the end of it");
        assertFalse(Calibration.isWorthResetting(set, held),
                "a servoed machine still ended up worth walking back to, so the wire bought a "
                        + "smaller chore rather than no chore");
        assertTrue(Calibration.error(set, held) > 0,
                "the servo cancelled the drift outright - then the whole mechanic switches off at "
                        + "the electrical tier and the machines stop being machines");
    }

    /**
     * <strong>4a. A servo does not calibrate.</strong>
     *
     * <p>Powering a servo on a machine that has already gone out of true must not put it back. A
     * servo holds where it finds things; putting a machine right is a person with a tool. The
     * version of this that read the held state at display time would have handed the player a free
     * instant recalibration for the price of one wire (design §6.3).
     */
    @Test
    void aServoHoldsWhereItFindsThingsRatherThanPuttingThemRight() {
        double set = 0.4;
        double alreadyOut = Calibration.Drift.CRUSHER.workToService() * 2;
        double drifted = Calibration.after(set, Calibration.Drift.CRUSHER, alreadyOut);
        assertTrue(Calibration.isWorthResetting(set, drifted), "nothing to fail to put right");

        // The servo comes on now, and the machine keeps working.
        double charged = alreadyOut;
        for (int tick = 0; tick < 2000; tick++) {
            charged += Calibration.workCharged(charged, 4, Calibration.Drift.CRUSHER, true);
        }
        assertEquals(drifted, Calibration.after(set, Calibration.Drift.CRUSHER, charged), 1e-9,
                "switching a servo on pulled the machine back towards true - one wire is not a "
                        + "recalibration, and a player who never touches a wrench again has not "
                        + "learned the mechanic, they have skipped it");
    }

    /** Where a machine ends up after this much work with a servo holding it the whole time. */
    private static double servoed(double set, Calibration.Drift drift, double work) {
        double charged = 0;
        for (double done = 0; done < work; done++) {
            charged += Calibration.workCharged(charged, 1, drift, true);
        }
        return Calibration.after(set, drift, charged);
    }

    /**
     * <strong>5. An unpowered servo is not a servo.</strong>
     *
     * <p>It is a machine that needs feeding, not a permanent upgrade. Otherwise the electrical
     * tier is a one-time purchase rather than something you keep running.
     */
    @Test
    void cuttingThePowerLetsTheDriftResume() {
        double set = 0.4;
        // A shift under the servo, then a shift with the run down.
        double charged = 0;
        for (double done = 0; done < A_LONG_SHIFT; done++) {
            charged += Calibration.workCharged(charged, 1, Calibration.Drift.CRUSHER, true);
        }
        double held = Calibration.after(set, Calibration.Drift.CRUSHER, charged);
        for (double done = 0; done < A_LONG_SHIFT; done++) {
            charged += Calibration.workCharged(charged, 1, Calibration.Drift.CRUSHER, false);
        }
        double loose = Calibration.after(set, Calibration.Drift.CRUSHER, charged);

        assertTrue(loose > held,
                "an unpowered servo still held the setting, so the run does not have to stay up "
                        + "and the wire is decoration");
        assertTrue(Calibration.isWorthResetting(set, loose),
                "and a machine left running with its servo dead should end up wanting a wrench "
                        + "like any other");
    }

    /**
     * <strong>The deadband is under the threshold that asks for a wrench.</strong>
     *
     * <p>Otherwise the reward is a machine that still asks, and the wire bought nothing. The two
     * numbers are set independently and only this holds them against each other.
     */
    @Test
    void aServoedMachineNeverAsksForAWrench() {
        assertTrue(Calibration.SERVO_DEADBAND < Calibration.WORTH_RESETTING,
                "a servo holds to " + Calibration.SERVO_DEADBAND + " and a machine is worth "
                        + "walking back to at " + Calibration.WORTH_RESETTING + ", so wiring one "
                        + "up buys the player nothing at all");
    }

    /**
     * <strong>6. The retort is exempt, and every other machine is not.</strong>
     *
     * <p>Its right answer already moves on its own — the sun does that — so it keeps a live
     * control. One live dial in seven is a mechanic; seven is a habit.
     */
    @Test
    void exactlyOneMachineKeepsALiveControl() {
        int still = 0;
        for (Calibration.Drift drift : Calibration.Drift.values()) {
            if (!drift.drifts()) {
                still++;
            }
        }
        assertEquals(1, still,
                "there should be exactly one machine that does not drift - the retort, whose "
                        + "answer the sun changes for it. More than one and the maintenance loop "
                        + "is optional; none and the retort has two reasons to be adjusted");
        assertFalse(Calibration.Drift.NONE.drifts(), "and it should be the one named NONE");
    }

    /**
     * <strong>7. The player is never stuck.</strong>
     *
     * <p>However far a machine has gone, one calibration fixes it, and calibrating costs minutes
     * rather than a resource. A maintenance mechanic that can strand somebody is a trap.
     */
    @Test
    void evenAMachineDriftedToItsEndIsOneCalibrationFromRight() {
        for (Calibration.Drift drift : Calibration.Drift.values()) {
            double ruined = Calibration.after(0.5, drift, 100_000);
            assertTrue(ruined >= 0 && ruined <= 1,
                    drift + " drifted outside the range a setting can even have");

            assertEquals(0.5, Calibration.after(0.5, drift, 0), 1e-9,
                    drift + " could not be put back after being left forever");
        }
        assertTrue(Calibration.SECONDS_TO_CALIBRATE > 0
                        && Calibration.SECONDS_TO_CALIBRATE <= 10,
                "calibrating should be a job and not a punishment");
    }

    /**
     * <strong>A service interval is a length of time somebody would actually accept.</strong>
     *
     * <p>The failure this catches is the one that shipped: rates tuned against nothing, so a
     * crusher went a full range out of true in fifty seconds of grinding. Stated as a band rather
     * than as exact numbers, because the numbers are a design choice and the band is the claim —
     * often enough to be a habit, rare enough not to be a tax.
     *
     * <p>The bounds are in minutes of somebody standing at the machine turning the handle, which
     * is the fastest anything in the game consumes work and therefore the worst case.
     */
    @Test
    void everyMachineAsksForAWrenchOnASchedulePeopleWouldAccept() {
        double perMinute = crankRate() * 20 * 60;
        for (Calibration.Drift drift : Calibration.Drift.values()) {
            if (!drift.drifts()) {
                continue;
            }
            double minutes = drift.workToService() / perMinute;
            assertTrue(minutes >= 0.1,
                    drift + " needs a wrench after " + minutes + " minutes of solid work, which is"
                            + " a machine that eats itself rather than a machine you maintain");
            assertTrue(minutes <= 5,
                    drift + " goes " + minutes + " minutes of solid work before it is worth"
                            + " touching, so a player will never see it drift and the mechanic is"
                            + " a number in a file");
        }
    }

    /**
     * <strong>A machine that has not yet earned a service still fills a sack.</strong>
     *
     * <p>Where two systems met and broke each other. The crusher stamps its product with the gap it
     * was ground at; once the jaws drift, every batch is a hair different, and an exactly-stamped
     * product will not stack with the batch before it. The machine jammed its own output slot after
     * one batch — with no error, because nothing was wrong with either half.
     *
     * <p>So the product carries a size <em>band</em>, and a band has to be at least as wide as the
     * drift the panel is willing to tolerate. Otherwise the interlock is back: the machine says it
     * is fine and the output slot says it is not.
     */
    @Test
    void aSizeBandIsWiderThanTheDriftAMachineIsAllowedToKeep() {
        assertTrue(play.xponer.astronima.sim.ore.Comminution.gradeWidth()
                        >= Calibration.WORTH_RESETTING,
                "one size band is " + play.xponer.astronima.sim.ore.Comminution.gradeWidth()
                        + " of the dial and a machine may drift " + Calibration.WORTH_RESETTING
                        + " before the panel asks for a wrench, so a crusher nobody has neglected"
                        + " still changes grade mid-run and jams its own output slot");
    }

    /**
     * <strong>Each machine drifts the way its own wear actually goes.</strong>
     *
     * <p>Transcribed from the design table rather than derived, because a direction is a claim
     * about the world: liners wear <em>open</em>, springs take a set and go <em>soft</em>. Getting
     * one backwards would give a player a machine that improves itself with use.
     */
    @Test
    void wearGoesTheWayThePhysicalThingActuallyWears() {
        assertEquals(+1, Calibration.Drift.CRUSHER.direction(),
                "liner wear opens the jaws - a crusher that closed up with use would grind finer "
                        + "the longer you neglected it");
        assertEquals(-1, Calibration.Drift.FORGE.direction(), "a spring takes a set and softens");
        assertEquals(-1, Calibration.Drift.SEPARATOR.direction(), "a warm magnet is a weak magnet");
    }
}
