package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Protection sized to the conductor, against the conductor's own published limits.
 *
 * <p>Nothing here is a number this code chose: every figure is {@link Cooling}'s ampacity times the
 * continuous-load fraction, so the tests are about the <em>relationship</em> rather than about a
 * table somebody typed in (rule 19).
 */
class ProtectionTest {

    private static double vacuumLimit(WireGauge gauge, ConductorMaterial metal) {
        return Cooling.inVacuum(gauge.metre(metal), 0).ratingAmps();
    }

    /**
     * <strong>Protection is always under the wire it protects.</strong> A fuse rated at or above
     * its conductor is not protection; it is a component that watches the wire burn.
     */
    @Test
    void protectionAlwaysGivesUpBeforeTheConductorDoes() {
        for (WireGauge gauge : WireGauge.values()) {
            for (ConductorMaterial metal : ConductorMaterial.values()) {
                double rating = Protection.ratingAmps(gauge, metal);
                double limit = vacuumLimit(gauge, metal);
                assertTrue(rating < limit, gauge + " " + metal + " protection trips at " + rating
                        + " A and the conductor gives up at " + limit + " A");
                assertTrue(rating > 0, gauge + " " + metal + " protects at nothing at all");
            }
        }
    }

    /**
     * <strong>The old flat twelve amps was decoration on anything thinner than standard.</strong>
     *
     * <p>Signal wire gives up at under three amps in vacuum, so a fuse waiting for twelve waits for
     * a current the conductor cannot survive reaching — and a single machine five metres down
     * signal wire pulls more than four.
     */
    @Test
    void aFlatTwelveAmpsWouldNeverHaveSavedSignalWire() {
        double signal = vacuumLimit(WireGauge.SIGNAL, ConductorMaterial.IRON);
        assertTrue(signal < 12.0, "signal wire survives twelve amps, so there was nothing to fix");
        assertTrue(Protection.ratingAmps(WireGauge.SIGNAL, ConductorMaterial.IRON) < signal);
    }

    /**
     * <strong>Thicker is always more, and better metal is always more.</strong>
     *
     * <p>The property that makes the ladder a ladder. If either ordering ever inverted, upgrading a
     * run would downgrade its protection and the tier's central decision would punish itself.
     */
    @Test
    void thickerAndBetterAlwaysProtectAtMore() {
        WireGauge[] thickening = {WireGauge.SIGNAL, WireGauge.STANDARD, WireGauge.BUSBAR};
        for (ConductorMaterial metal : ConductorMaterial.values()) {
            double previous = 0;
            for (WireGauge gauge : thickening) {
                double now = Protection.ratingAmps(gauge, metal);
                assertTrue(now > previous, "thickening from the rung below dropped " + metal
                        + " protection to " + now + " A");
                previous = now;
            }
        }
        assertTrue(Protection.ratingAmps(WireGauge.STANDARD, ConductorMaterial.COPPER)
                        > Protection.ratingAmps(WireGauge.STANDARD, ConductorMaterial.IRON),
                "copper protects at no more than iron, so the metal ladder buys nothing here");
    }

    /**
     * <strong>The standard rung still sits where the lesson needs it.</strong>
     *
     * <p>{@code design/electrical.md} §4.2b's whole scenario is two machines on a run being fine and
     * a third not. Deriving the rating instead of choosing it moved the figure from twelve amps to
     * eleven, and that band is what had to survive the change.
     */
    @Test
    void twoMachinesPassAndAThirdDoesNot() {
        double rating = Protection.ratingAmps(WireGauge.STANDARD, ConductorMaterial.IRON);
        double perMachine = Delivery.amps(
                play.xponer.astronima.sim.thermal.HeatBalance.WORKED_MACHINE_W, Delivery.BUS_VOLTS);
        assertTrue(rating > 2 * perMachine, "two machines draw " + 2 * perMachine
                + " A and protection trips at " + rating + " A - the tier's own example blows");
        assertTrue(rating < 3 * perMachine, "three machines draw " + 3 * perMachine
                + " A and protection holds at " + rating + " A - nothing ever trips");
    }

    /** Four fifths of the conductor, which is the continuous-load rule and not a taste. */
    @Test
    void theMarginIsTheContinuousLoadRule() {
        assertEquals(0.8, Protection.CONTINUOUS_FRACTION, 1e-9);
        for (WireGauge gauge : WireGauge.values()) {
            assertEquals(vacuumLimit(gauge, ConductorMaterial.IRON) * 0.8,
                    Protection.ratingAmps(gauge, ConductorMaterial.IRON), 1e-9);
        }
    }

    /**
     * <strong>Rated for vacuum, because a fuse cannot know where the run goes.</strong>
     *
     * <p>The same conductor carries far more in air. Rating for air would leave every stretch that
     * crosses a vacuum bay unprotected — and the exposed stretch is exactly where a run fails.
     */
    @Test
    void theRatingIsTheColdestCaseNotTheRoomYouAreStandingIn() {
        Conductor metre = WireGauge.STANDARD.metre(ConductorMaterial.IRON);
        double inAir = Cooling.of(metre, 0, 101.3, 293.15).ratingAmps();
        assertTrue(inAir > vacuumLimit(WireGauge.STANDARD, ConductorMaterial.IRON),
                "air is not cooling the wire, so this test is measuring nothing");
        assertTrue(Protection.ratingAmps(metre) < inAir * Protection.CONTINUOUS_FRACTION,
                "protection is sized for the warm room, so the run's exposed stretch has none");
    }
}
