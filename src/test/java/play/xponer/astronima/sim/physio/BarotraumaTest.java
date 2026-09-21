package play.xponer.astronima.sim.physio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rate curve, which is the whole mechanic: the same final pressure injures or does not
 * depending only on how fast you got there.
 *
 * <p>Written from the enumeration in design/barotrauma.md rather than from the code, so the
 * rows include the ones that would make the mechanic actively bad — chiefly an airlock that
 * hurt the person inside it.
 */
class BarotraumaTest {

    /**
     * The row that matters most. An airlock bleeds an atmosphere off over tens of seconds;
     * if that injured, the safe route would be as bad as the unsafe one and the mechanic
     * would teach nothing at all.
     */
    @Test
    void anAirlockPumpingDownAroundYouDoesNotInjure() {
        // 101 kPa to vacuum over 20 s, stepped every 0.05 s the way the game ticks.
        double perStep = 101.0 / (20.0 / 0.05);
        double worst = 0;
        for (double p = 101.0; p > 0; p -= perStep) {
            worst = Math.max(worst, Barotrauma.severity(p, p - perStep, 0.05));
        }
        assertEquals(0.0, worst, 1e-9,
                "a normal airlock pump-down injured its occupant, which would make the"
                        + " safe route as bad as the unsafe one");
    }

    /** The bulkhead opened straight onto vacuum: an atmosphere in one tick. */
    @Test
    void openingOntoVacuumInOneTickIsAsBadAsItGets() {
        assertEquals(1.0, Barotrauma.severity(101.0, 0.0, 0.05), 1e-9,
                "a whole atmosphere lost in a tick should be maximally severe");
    }

    /** Below the airway's rate the lungs keep up, however far the pressure eventually goes. */
    @Test
    void aBleedUnderTheAirwayRateNeverInjures() {
        double rate = Barotrauma.SAFE_FALL_KPA_PER_S * 0.9;
        assertTrue(!Barotrauma.injures(101.0, 101.0 - rate * 0.05, 0.05));
        // …and still not after it has taken the room all the way down.
        assertTrue(!Barotrauma.injures(10.0, 10.0 - rate * 0.05, 0.05));
    }

    /** Just past the rate it starts, and it starts small rather than jumping to lethal. */
    @Test
    void injuryBeginsGentlyOnceThatRateIsPassed() {
        double justOver = Barotrauma.SAFE_FALL_KPA_PER_S + 1.0;
        double severity = Barotrauma.severity(101.0, 101.0 - justOver * 0.05, 0.05);
        assertTrue(severity > 0, "just past the airway limit should injure");
        assertTrue(severity < 0.1,
                "and should do it gently — a cliff edge would read as a bug: " + severity);
    }

    /** Severity rises with the rate; it is a curve, not a switch. */
    @Test
    void fasterFallsHurtMore() {
        double slow = Barotrauma.severity(101.0, 101.0 - 1.0, 0.05);
        double fast = Barotrauma.severity(101.0, 101.0 - 3.0, 0.05);
        assertTrue(fast > slow, "a faster fall must hurt more: " + slow + " vs " + fast);
    }

    /** Coming home is free. Repressurising squeezes; it does not tear. */
    @Test
    void risingPressureNeverInjures() {
        assertEquals(0.0, Barotrauma.severity(0.0, 101.0, 0.05), 1e-9);
        assertEquals(0.0, Barotrauma.severity(50.0, 101.0, 0.05), 1e-9);
    }

    /**
     * The reason to wear the suit. A sealed one regulates its own pressure, so the worst
     * thing the world can do — an atmosphere gone in a tick — costs its wearer nothing.
     *
     * <p>Asserted here rather than in a scenario because no player the game-test harness
     * can build is able to wear a suit at all: equipment slots are granted when a player
     * joins a world, and neither a mock nor a fake player ever joins, so every one of them
     * reports an empty suit however it is fitted.
     */
    @Test
    void aSealedSuitIsUntouchedByTheWorstOfIt() {
        assertEquals(0f, Barotrauma.damage(true, 101.0, 0.0, 0.05), 1e-6f,
                "explosive decompression injured a sealed suit's wearer, which would make"
                        + " EVA on the surface unsurvivable");
        assertTrue(Barotrauma.damage(false, 101.0, 0.0, 0.05) > 0,
                "…and without the suit the very same event must hurt, or the suit is"
                        + " protecting against nothing");
    }

    /** Being hurt at all reads as an event, and the worst case reads as a catastrophe. */
    @Test
    void injuryIsNeverAScratchAndTheWorstCaseIsLethalToTheUnprepared() {
        double justOver = Barotrauma.SAFE_FALL_KPA_PER_S + 1.0;
        float mildest = Barotrauma.damage(false, 101.0, 101.0 - justOver * 0.05, 0.05);
        assertTrue(mildest >= Barotrauma.MINIMUM_DAMAGE,
                "the gentlest injury still has to be felt: " + mildest);
        float worst = Barotrauma.damage(false, 101.0, 0.0, 0.05);
        assertTrue(worst >= 18f,
                "losing an atmosphere in a tick has to read as a catastrophe, not a"
                        + " scratch: " + worst);
    }

    /** A step that does not injure costs nothing, suit or no suit. */
    @Test
    void aSafeStepCostsNothingEitherWay() {
        assertEquals(0f, Barotrauma.damage(false, 101.0, 100.9, 0.05), 1e-6f);
        assertEquals(0f, Barotrauma.damage(true, 101.0, 100.9, 0.05), 1e-6f);
    }

    /** Nothing happening is not an injury, and must not divide by zero either. */
    @Test
    void aStillRoomAndAZeroStepAreHarmless() {
        assertEquals(0.0, Barotrauma.severity(101.0, 101.0, 0.05), 1e-9);
        assertEquals(0.0, Barotrauma.severity(101.0, 0.0, 0.0), 1e-9);
    }
}
