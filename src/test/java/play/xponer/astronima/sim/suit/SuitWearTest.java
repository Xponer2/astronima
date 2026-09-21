package play.xponer.astronima.sim.suit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuitWearTest {
    @Test
    void eachSubsystemKeepsItsOwnLife() {
        int packed = SuitWear.NONE;
        packed = SuitWear.withLife(packed, SuitSubsystem.HELMET_SEAL, 12);
        packed = SuitWear.withLife(packed, SuitSubsystem.STATUS_DISPLAY, 3);

        assertEquals(12, SuitWear.lifeOf(packed, SuitSubsystem.HELMET_SEAL));
        assertEquals(3, SuitWear.lifeOf(packed, SuitSubsystem.STATUS_DISPLAY));
        assertEquals(0, SuitWear.lifeOf(packed, SuitSubsystem.REGULATOR),
                "an untouched subsystem must not pick up life from its neighbours");
    }

    /** Six nibbles must fit without treading on each other. */
    @Test
    void everySubsystemSurvivesAFullHouse() {
        int packed = SuitWear.intact();
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            assertEquals(SuitWear.FULL, SuitWear.lifeOf(packed, subsystem), subsystem.name());
        }
    }

    /**
     * The heart of §3.3: a rushed fix is a real decision with a tail, not a cosmetic
     * score. It must start meaningfully closer to failing.
     */
    @Test
    void repairQualitySetsHowLongTheFixLasts() {
        int perfect = SuitWear.startingLife(1.0f);
        int fumbled = SuitWear.startingLife(0.4f);

        assertEquals(SuitWear.FULL, perfect);
        assertTrue(fumbled < perfect / 2,
                "a bad repair should start less than half as good, got " + fumbled);
        assertTrue(fumbled >= 1, "but it must still work when you close the panel");
    }

    /** Even a catastrophic repair has to leave something, or the part was wasted. */
    @Test
    void noRepairEverStartsDead() {
        for (float quality = 0f; quality <= 1f; quality += 0.05f) {
            assertTrue(SuitWear.startingLife(quality) >= 1,
                    "quality " + quality + " produced a dead subsystem");
        }
    }

    @Test
    void useWearsASubsystemOutEventually() {
        int packed = SuitWear.withLife(SuitWear.NONE, SuitSubsystem.REGULATOR, SuitWear.FULL);
        assertFalse(SuitWear.isWornOut(packed, SuitSubsystem.REGULATOR));

        packed = SuitWear.wear(packed, SuitSubsystem.REGULATOR, SuitWear.FULL);
        assertTrue(SuitWear.isWornOut(packed, SuitSubsystem.REGULATOR));
        assertEquals(0, SuitWear.lifeOf(packed, SuitSubsystem.REGULATOR),
                "wear must clamp at zero rather than underflow into another subsystem");
    }

    @Test
    void wearingOneSubsystemLeavesTheOthersAlone() {
        int packed = SuitWear.intact();
        packed = SuitWear.wear(packed, SuitSubsystem.THERMAL_LAYER, 5);

        assertEquals(SuitWear.FULL - 5, SuitWear.lifeOf(packed, SuitSubsystem.THERMAL_LAYER));
        assertEquals(SuitWear.FULL, SuitWear.lifeOf(packed, SuitSubsystem.HELMET_SEAL));
    }

    /**
     * Lifetimes are in seconds of the stress that actually wears the part, and they
     * have to be long enough that a good repair is not a chore treadmill.
     */
    @Test
    void aGoodRepairComfortablyOutlastsSeveralOutings() {
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            double hours = SuitWear.lifetimeSeconds(subsystem) / 3600.0;
            assertTrue(hours >= 2.0,
                    subsystem + " wears out in " + hours + " h, which is busywork");
            assertTrue(SuitWear.wearPerSecond(subsystem) > 0, subsystem + " never wears");
        }
    }

    /** A suit on a hook is not wearing out; only stress spends life. */
    @Test
    void zeroStressCostsNothing() {
        int packed = SuitWear.intact();
        assertEquals(packed, SuitWear.wear(packed, SuitSubsystem.HELMET_SEAL, 0));
        assertEquals(packed, SuitWear.wear(packed, SuitSubsystem.HELMET_SEAL, -3));
    }

    @Test
    void fractionTracksLife() {
        int packed = SuitWear.withLife(SuitWear.NONE, SuitSubsystem.TANK_MOUNT, SuitWear.FULL);
        assertEquals(1f, SuitWear.fraction(packed, SuitSubsystem.TANK_MOUNT), 1e-6);
        packed = SuitWear.withLife(packed, SuitSubsystem.TANK_MOUNT, 0);
        assertEquals(0f, SuitWear.fraction(packed, SuitSubsystem.TANK_MOUNT), 1e-6);
    }

    /**
     * Game-design audit #2, finding D: the instrument shows only the worst subsystem, so getting
     * "worst" wrong would point a player at the wrong repair while a different one actually fails
     * first.
     */
    @Test
    void worstSubsystemFindsTheLowestLifeNotJustAnyLowOne() {
        int packed = SuitWear.intact();
        packed = SuitWear.withLife(packed, SuitSubsystem.REGULATOR, 4);
        packed = SuitWear.withLife(packed, SuitSubsystem.HELMET_SEAL, 9);

        assertEquals(SuitSubsystem.REGULATOR, SuitWear.worstSubsystem(packed),
                "the lowest-life subsystem must win, not merely a subsystem below full");
    }

    @Test
    void worstSubsystemOnAnIntactSuitIsStillARealAnswer() {
        // Every subsystem ties at FULL - the method must still name one rather than null, or the
        // instrument has nothing to draw on a fresh suit.
        assertEquals(SuitWear.FULL,
                SuitWear.lifeOf(SuitWear.intact(), SuitWear.worstSubsystem(SuitWear.intact())));
    }

    // --------------------------------------------------------------- stress accrual

    /**
     * The encoding constraint that has to hold or wear silently breaks: a nibble
     * cannot take longer to consume than the ten-bit counter can measure, or the
     * accumulator wraps and the subsystem becomes immortal.
     */
    @Test
    void everyLifetimeFitsTheStressCounter() {
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            int perNibble = SuitWear.secondsPerNibble(subsystem);
            assertTrue(perNibble <= SuitWear.MAX_SECONDS_PER_NIBBLE,
                    subsystem + " needs " + perNibble + " s per nibble, over the "
                            + SuitWear.MAX_SECONDS_PER_NIBBLE + " s the counter holds");
            assertTrue(perNibble > 0, subsystem + " would wear out instantly");
        }
    }

    /** Short bursts must not round away — the trap that makes wear never happen. */
    @Test
    void secondBySecondStressAddsUpToRealWear() {
        SuitSubsystem subsystem = SuitSubsystem.THERMAL_LAYER;
        int life = SuitWear.withLife(SuitWear.NONE, subsystem, SuitWear.FULL);
        long stress = SuitWear.NO_STRESS;

        for (int second = 0; second < SuitWear.secondsPerNibble(subsystem); second++) {
            SuitWear.Stressed result = SuitWear.applyStress(life, stress, subsystem, 1);
            life = result.life();
            stress = result.stress();
        }
        assertEquals(SuitWear.FULL - 1, SuitWear.lifeOf(life, subsystem),
                "a nibble's worth of seconds, applied one at a time, must cost a nibble");
    }

    @Test
    void stressBelowAWholeNibbleIsRememberedNotDiscarded() {
        SuitSubsystem subsystem = SuitSubsystem.REGULATOR;
        int life = SuitWear.withLife(SuitWear.NONE, subsystem, SuitWear.FULL);

        SuitWear.Stressed result = SuitWear.applyStress(life, SuitWear.NO_STRESS, subsystem, 5);
        assertEquals(SuitWear.FULL, SuitWear.lifeOf(result.life(), subsystem),
                "five seconds must not cost a whole nibble");
        assertEquals(5, SuitWear.stressOf(result.stress(), subsystem),
                "but it must be remembered");
    }

    @Test
    void stressIsKeptSeparatelyPerSubsystem() {
        SuitWear.Stressed result = SuitWear.applyStress(SuitWear.intact(), SuitWear.NO_STRESS,
                SuitSubsystem.HELMET_SEAL, 40);
        assertEquals(40, SuitWear.stressOf(result.stress(), SuitSubsystem.HELMET_SEAL));
        assertEquals(0, SuitWear.stressOf(result.stress(), SuitSubsystem.STATUS_DISPLAY),
                "one subsystem's stress must not leak into another's counter");
    }

    /** A whole lifetime of stress wears a subsystem out, and no further. */
    @Test
    void afullLifetimeOfStressExhaustsIt() {
        SuitSubsystem subsystem = SuitSubsystem.HELMET_SEAL;
        int life = SuitWear.withLife(SuitWear.NONE, subsystem, SuitWear.FULL);
        long stress = SuitWear.NO_STRESS;

        for (int second = 0; second < SuitWear.lifetimeSeconds(subsystem) + 100; second++) {
            SuitWear.Stressed result = SuitWear.applyStress(life, stress, subsystem, 1);
            life = result.life();
            stress = result.stress();
        }
        assertTrue(SuitWear.isWornOut(life, subsystem));
        assertEquals(0, SuitWear.lifeOf(life, subsystem));
    }

    /** A worn-out subsystem cannot go further negative and corrupt its neighbours. */
    @Test
    void stressingADeadSubsystemChangesNothing() {
        int life = SuitWear.intact();
        life = SuitWear.withLife(life, SuitSubsystem.REGULATOR, 0);
        SuitWear.Stressed result = SuitWear.applyStress(life, SuitWear.NO_STRESS,
                SuitSubsystem.REGULATOR, 10_000);

        assertEquals(life, result.life());
        assertEquals(SuitWear.FULL, SuitWear.lifeOf(result.life(), SuitSubsystem.HELMET_SEAL));
    }

    /**
     * A bad repair really does fail sooner, in stress-seconds — the player-visible
     * consequence the whole degradation model exists to produce.
     */
    @Test
    void aFumbledRepairFailsSoonerThanACleanOne() {
        assertTrue(secondsUntilFailure(0.4f) * 2 < secondsUntilFailure(1.0f),
                "a fumbled fix should not last anything like as long as a clean one");
    }

    private static int secondsUntilFailure(float quality) {
        SuitSubsystem subsystem = SuitSubsystem.HELMET_SEAL;
        int life = SuitWear.withLife(SuitWear.NONE, subsystem, SuitWear.startingLife(quality));
        long stress = SuitWear.NO_STRESS;
        int seconds = 0;
        while (!SuitWear.isWornOut(life, subsystem) && seconds < 200_000) {
            SuitWear.Stressed result = SuitWear.applyStress(life, stress, subsystem, 1);
            life = result.life();
            stress = result.stress();
            seconds++;
        }
        return seconds;
    }
}
