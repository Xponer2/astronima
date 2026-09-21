package play.xponer.astronima.sim.physio;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.physio.Macronutrition.Macro;
import play.xponer.astronima.sim.physio.Macronutrition.MacroProfile;
import play.xponer.astronima.sim.physio.Macronutrition.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MacronutritionTest {

    @Test
    void eachReserveDrainsAtItsOwnRealRateOverARealDay() {
        double seconds = 24.0 * 3600.0;
        State after = Macronutrition.drained(State.FULL, seconds, 1.0);
        assertEquals(0.0, after.carbohydrate(), 1e-9, "carbohydrate empties in about a real day");
        assertTrue(after.protein() > 0.85, "protein should barely move in a single real day");
        assertTrue(after.fat() > 0.95, "fat should barely move at all in a single real day");
    }

    /** <em>"Carbs run out first, then protein, then fat - is that ordering actually real, or did
     *  the constants get swapped somewhere?"</em> */
    @Test
    void carbohydrateDrainsFasterThanProteinWhichDrainsFasterThanFat() {
        State after = Macronutrition.drained(State.FULL, 3600.0, 1.0);
        double carbLoss = 1.0 - after.carbohydrate();
        double proteinLoss = 1.0 - after.protein();
        double fatLoss = 1.0 - after.fat();
        assertTrue(carbLoss > proteinLoss, "carbohydrate should be the fastest real reserve to go");
        assertTrue(proteinLoss > fatLoss, "protein should drain faster than the real long-term fat reserve");
    }

    @Test
    void drainingNeverGoesNegative() {
        State after = Macronutrition.drained(State.FULL, 365.0 * 24.0 * 3600.0, 1.0);
        assertEquals(0.0, after.protein());
        assertEquals(0.0, after.carbohydrate());
        assertEquals(0.0, after.fat());
    }

    @Test
    void feedingOneMacroLeavesTheOtherTwoUnchanged() {
        State empty = new State(0.0, 0.0, 0.0);
        MacroProfile proteinOnly = new MacroProfile(1.0, 0.0, 0.0);
        State after = Macronutrition.fed(empty, proteinOnly, 20.0);
        assertTrue(after.protein() > 0.0, "protein should have been fed");
        assertEquals(0.0, after.carbohydrate(), "an unrelated macro must not move");
        assertEquals(0.0, after.fat(), "an unrelated macro must not move");
    }

    @Test
    void feedingNeverExceedsFull() {
        State after = Macronutrition.fed(State.FULL, new MacroProfile(1.0, 1.0, 1.0), 20.0);
        assertEquals(1.0, after.protein());
        assertEquals(1.0, after.carbohydrate());
        assertEquals(1.0, after.fat());
    }

    /** <em>"I'm full on protein and fat but starving of carbohydrate - does the body read that as
     *  two-thirds fed, or as actually starving?"</em> Liebig's Law of the Minimum, the one claim
     *  the whole {@code immunityOf} rewire depends on (design/macronutrients.md §1, §3g). */
    @Test
    void overallSufficiencyIsTheMinimumNotTheAverage() {
        State state = new State(1.0, 0.0, 1.0);
        assertEquals(0.0, state.overallSufficiency(),
                "a body starving of even one macro is not two-thirds fed");
    }

    @Test
    void mostDeficientNamesTheWorstReserve() {
        assertEquals(Macro.CARBOHYDRATE, new State(1.0, 0.2, 0.8).mostDeficient());
        assertEquals(Macro.PROTEIN, new State(0.1, 0.9, 0.9).mostDeficient());
        assertEquals(Macro.FAT, new State(0.9, 0.9, 0.1).mostDeficient());
    }
}
