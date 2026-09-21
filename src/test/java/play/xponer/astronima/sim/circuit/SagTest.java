package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The divider, against figures that come from Ohm rather than from this code. */
class SagTest {

    private static final double VOLTS = Delivery.BUS_VOLTS;
    private static final double RATED = 250.0;
    private static final double CLOSE = 1e-9;

    @Test
    void aRatingIsAResistance() {
        // 48 V into 250 W is 9.216 ohms, which is the number the line is competing against.
        assertEquals(48.0 * 48.0 / 250.0, Sag.loadOhms(RATED, VOLTS), CLOSE);
    }

    @Test
    void withNoLineAtAllTheMachineGetsEverything() {
        assertEquals(1.0, Sag.fraction(0, RATED, VOLTS), CLOSE);
        assertEquals(VOLTS, Sag.voltsAt(0, RATED, VOLTS), CLOSE);
        assertEquals(RATED, Sag.drawWatts(0, RATED, VOLTS), 1e-9);
    }

    /**
     * <strong>Half the volts is a quarter of the work</strong>, and that square is the whole
     * mechanic: a run that is a bit too thin is a nuisance, and one that is twice too thin is a
     * machine that has stopped.
     */
    @Test
    void aLineAsBigAsTheLoadHalvesTheVoltsAndQuartersTheWork() {
        double line = Sag.loadOhms(RATED, VOLTS);
        assertEquals(VOLTS / 2, Sag.voltsAt(line, RATED, VOLTS), CLOSE);
        assertEquals(0.25, Sag.fraction(line, RATED, VOLTS), CLOSE);
    }

    /**
     * <strong>Everything the source sends is accounted for.</strong> What it supplies is what the
     * machine gets plus what the line burns — a property rather than a figure, so it holds at every
     * point on the curve rather than at the one somebody wrote down (rule 19).
     */
    @Test
    void whatTheSourceSuppliesIsWhatArrivesPlusWhatTheLineBurns() {
        for (double line : new double[] {0.0, 0.05, 0.5, 2.0, 9.216, 40.0, 500.0}) {
            double amps = Sag.amps(line, RATED, VOLTS);
            double burned = amps * amps * line;
            double arrived = RATED * Sag.fraction(line, RATED, VOLTS);
            assertEquals(Sag.drawWatts(line, RATED, VOLTS), arrived + burned, 1e-9,
                    "the books do not balance at " + line + " ohms of line");
        }
    }

    /**
     * <strong>A starved machine draws less, not more.</strong>
     *
     * <p>The counter-intuitive half, and the one the old model had backwards: it grossed the ask up
     * to cover the loss, so a badly wired base drained its batteries <em>faster</em> and ran at full
     * speed. The truth is the opposite — an undervolted machine is a smaller load, so it costs less
     * and gets nothing done, and that is a much better lesson about a bad run.
     */
    @Test
    void aStarvedMachineIsACheaperLoad() {
        double near = Sag.drawWatts(0.1, RATED, VOLTS);
        double far = Sag.drawWatts(40.0, RATED, VOLTS);
        assertTrue(far < near, "a machine at the end of a bad run drew " + far
                + " W where one on a good run drew " + near + " W");
        assertTrue(far < RATED, "an undervolted machine must not cost more than its rating");
    }

    @Test
    void moreLineIsAlwaysWorseAndNeverNegative() {
        double previous = Double.MAX_VALUE;
        for (double line = 0; line < 200; line += 0.37) {
            double now = Sag.fraction(line, RATED, VOLTS);
            assertTrue(now <= previous, "adding wire helped, at " + line + " ohms");
            assertTrue(now >= 0 && now <= 1, "a fraction of " + now);
            previous = now;
        }
    }

    /** A machine that is rated at nothing is not a divide-by-zero. */
    @Test
    void aLoadThatWantsNothingTakesNothing() {
        assertEquals(0.0, Sag.fraction(1.0, 0, VOLTS), CLOSE);
        assertEquals(0.0, Sag.amps(1.0, 0, VOLTS), CLOSE);
        assertEquals(0.0, Sag.drawWatts(1.0, 0, VOLTS), CLOSE);
    }

    /**
     * The figures a player will actually meet, so the mechanic is neither invisible nor a cliff.
     *
     * <p>Four metres of standard conductor must be beneath notice, and a hundred metres of signal
     * wire must be hopeless. If the first ever bit, every base in the world would break; if the
     * second did not, the gauge ladder would be decoration.
     */
    @Test
    void aShortFatRunIsFreeAndALongThinOneIsHopeless() {
        double shortFat = WireGauge.STANDARD.over(ConductorMaterial.IRON, 4.0)
                .resistance(ConductorMaterial.REFERENCE_K);
        double longThin = WireGauge.SIGNAL.over(ConductorMaterial.IRON, 100.0)
                .resistance(ConductorMaterial.REFERENCE_K);

        assertTrue(Sag.fraction(shortFat, RATED, VOLTS) > 0.97,
                "four metres of standard conductor already costs a machine real work");
        assertTrue(Sag.fraction(longThin, RATED, VOLTS) < 0.25,
                "a hundred metres of signal wire runs a machine at "
                        + Math.round(Sag.fraction(longThin, RATED, VOLTS) * 100) + "%, which is"
                        + " not a lesson about sizing a conductor");
    }
}
