package play.xponer.astronima.sim.thermal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The thermal instrument, read as the player reads it: <em>is this a problem, and what do I
 * do about it?</em>
 */
class ThermalVerdictTest {

    /**
     * <em>"It says seven degrees. Is that bad?"</em>
     *
     * <p><strong>The row the instrument exists for.</strong> The analyzer has shown a
     * temperature since the first tier and it cannot answer that question: a cold store room
     * and a habitat on its way to sixty below read identically. Only the direction separates
     * them, and only one of them is worth walking back inside for.
     */
    @Test
    void theSameTemperatureReadsDifferentlyDependingOnWhereItIsGoing() {
        ThermalVerdict.Reading storeRoom = ThermalVerdict.read(280, 600, 600, 0.0, 1.0);
        ThermalVerdict.Reading emergency = ThermalVerdict.read(280, 600, 0, 0.0, 1.0);

        assertEquals(ThermalVerdict.Trend.STEADY, storeRoom.trend());
        assertEquals(ThermalVerdict.Trend.FALLING, emergency.trend());
        assertTrue(storeRoom.isGood());
        assertFalse(emergency.isGood(),
                "a room losing 600 W with nothing putting any back read as fine");
    }

    /**
     * <em>"It says it is cold. I insulated it and it is still cold."</em>
     *
     * <p>Cold has three answers in this game and they are not interchangeable. A shell open
     * to the sky is shedding kilowatts against a 2.7 K background, and no amount of
     * insulation on the buried faces touches that — so telling someone to insulate would be
     * true, useless, and expensive. The verdict has to name the term that currently dominates.
     */
    @Test
    void theAdviceNamesTheLeverWithTheMostLeftInIt() {
        String exposed = ThermalVerdict.read(270, 20_000, 100, 0.8, 0.0).advice();
        String buriedAndBare = ThermalVerdict.read(270, 9_000, 100, 0.0, 0.0).advice();
        String doneEverything = ThermalVerdict.read(270, 700, 100, 0.0, 1.0).advice();

        assertTrue(exposed.toLowerCase().contains("bury"),
                "a shell facing open sky was not told to cover up: " + exposed);
        assertTrue(buriedAndBare.toLowerCase().contains("insulate it"),
                "bare plate against rock was not told to insulate: " + buriedAndBare);
        // The imperative, not the word: "covered and insulated" mentions insulation while
        // telling the player it is already done, which is the opposite of an instruction.
        assertFalse(doneEverything.toLowerCase().contains("insulate it"),
                "a fully insulated buried room was still told to insulate: " + doneEverything);
        assertFalse(doneEverything.toLowerCase().contains("bury it"),
                "a fully buried room was still told to bury it: " + doneEverything);
    }

    /**
     * <em>"It keeps flickering between falling and steady."</em>
     *
     * <p>The steady band is a share of the loss, not a fixed wattage, and this is why: a
     * hundred watts either way is noise in a hangar shedding twelve kilowatts and is the
     * entire budget of a well-insulated cupboard. A fixed threshold makes one of those read
     * as permanently steady and the other as permanently unstable, and both are wrong.
     */
    @Test
    void steadinessIsJudgedAgainstTheRoomsOwnScale() {
        // A hangar 100 W short of breaking even: noise, it is holding.
        assertEquals(ThermalVerdict.Trend.STEADY,
                ThermalVerdict.read(290, 12_000, 11_900, 0.0, 0.0).trend());
        // A tiny insulated room 100 W short: that is most of its budget, it is falling.
        assertEquals(ThermalVerdict.Trend.FALLING,
                ThermalVerdict.read(290, 300, 200, 0.0, 1.0).trend());
    }

    /**
     * Working in a room has to be able to turn the arrow round, or the counter is not a
     * counter and T3 was a story rather than a mechanic.
     */
    @Test
    void puttingMoreInThanTheHullShedsShowsAsWarming() {
        ThermalVerdict.Reading reading = ThermalVerdict.read(285, 400, 900, 0.0, 1.0);

        assertEquals(ThermalVerdict.Trend.RISING, reading.trend());
        assertTrue(reading.isGood());
    }

    /**
     * A room that is holding and comfortable should say so plainly, and not in the language
     * of a warning. Every line that reads like an alarm when nothing is wrong is a line the
     * player learns to skip, which costs them the one time it matters.
     */
    @Test
    void aWarmRoomThatIsHoldingIsNotDescribedAsAProblem() {
        ThermalVerdict.Reading reading = ThermalVerdict.read(293, 500, 500, 0.0, 1.0);

        assertTrue(reading.isGood());
        assertFalse(reading.advice().toLowerCase().contains("falling"));
        assertFalse(reading.advice().toLowerCase().contains("cold"));
    }
}
