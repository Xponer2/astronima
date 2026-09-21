package play.xponer.astronima.sim.power;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The generator getting dirty, and whether that is a decision or a timer.
 */
class FoulingTest {

    private static final double FUEL = 1.0;

    /**
     * <em>"Why does mine need shovelling twice as often as yours?"</em>
     *
     * <p><strong>The row that decides whether this is a mechanic at all.</strong> Taken
     * literally, "machines accumulate waste and jam" is a durability bar; what makes it
     * something else is that the rate is set by choices the player made — how much air they
     * gave it, and which pocket they tapped. If a careful engine fouls as fast as a careless
     * one, the sludge carries no information and is pure chore.
     */
    @Test
    void carelessFeedingFoulsFarFasterThanCarefulFeeding() {
        double careful = Fouling.sludgeFrom(FUEL, 0, 0);
        double starved = Fouling.sludgeFrom(FUEL, 1, 0);
        double sour = Fouling.sludgeFrom(FUEL, 0, 1);

        assertTrue(starved > careful * 4,
                "running the engine starved of air produced " + starved + " against a"
                        + " well-fed " + careful + " - the sludge says nothing about how it"
                        + " was run, so it is a timer");
        assertTrue(sour > starved,
                "sour gas (" + sour + ") fouls less than merely running rich (" + starved
                        + ") - sulfur is the worse of the two and the numbers should say so");
    }

    /**
     * And a careful engine still needs touching eventually. A machine that never fouled would
     * make the shovel a thing only careless players ever meet, which is a mechanic half the
     * audience never sees.
     */
    @Test
    void evenAPerfectlyFedEngineFoulsSlowly() {
        assertTrue(Fouling.sludgeFrom(FUEL, 0, 0) > 0,
                "a well-fed engine leaves nothing at all, so maintenance is optional");
    }

    /**
     * <em>"It stopped and I had no warning."</em>
     *
     * <p>That is the trap this curve exists to avoid. A machine that works perfectly and then
     * dies cannot be scheduled around; one that visibly gets worse is a maintenance interval
     * the player sets for themselves.
     */
    @Test
    void outputFallsGraduallyRatherThanCliffEdging() {
        double capacity = 10;

        assertEquals(1.0, Fouling.output(0, capacity), 1e-9);
        assertEquals(0.5, Fouling.output(5, capacity), 1e-9,
                "half full should be half output; a machine at full power until the last"
                        + " moment gives the player nothing to act on");
        assertTrue(Fouling.output(9, capacity) > 0, "nearly full should still be running");
        assertTrue(Fouling.jammed(capacity, capacity), "packed solid should stop it");
        assertFalse(Fouling.jammed(capacity * 0.99, capacity));
    }

    /**
     * <em>"How rich is rich?"</em>
     *
     * <p>An engine wants excess air to burn clean — running at exactly the stoichiometric ratio
     * is already sooty. That is a fact about combustion rather than a penalty invented here, so
     * the threshold has to sit above stoichiometric and not at it.
     */
    @Test
    void stoichiometricIsAlreadyRunningRich() {
        double stoich = Fouling.richness(2.0, 1.0, 2.0);
        double plenty = Fouling.richness(8.0, 1.0, 2.0);

        assertTrue(stoich > 0,
                "burning at exactly the stoichiometric ratio counted as clean - real engines"
                        + " need excess air and soot without it");
        assertEquals(0, plenty, 1e-9, "four times the air it needs still counted as rich");
        assertEquals(1.0, Fouling.richness(0, 1.0, 2.0), 1e-9);
    }

    /**
     * The two penalties are separate physical processes — unburnt carbon and sulfur deposits —
     * so they add. Multiplying them would let a clean-but-starved engine behave as though it
     * were spotless, which is the sort of formula that looks tidy and is wrong.
     */
    @Test
    void thePenaltiesAddRatherThanMultiply() {
        double both = Fouling.sludgeFrom(FUEL, 1, 1);
        double rich = Fouling.sludgeFrom(FUEL, 1, 0);
        double sour = Fouling.sludgeFrom(FUEL, 0, 1);
        double clean = Fouling.sludgeFrom(FUEL, 0, 0);

        assertEquals(rich + sour - clean, both, 1e-9,
                "starved AND sour came to " + both + " rather than the sum of its two causes -"
                        + " one of them is being swallowed");
    }

    /** Sourness is the sulfur share of what actually reaches the burner. */
    @Test
    void sournessIsMeasuredAgainstTheCombustibleCharge() {
        assertEquals(0, Fouling.sourness(0, 10), 1e-9);
        assertEquals(0.5, Fouling.sourness(5, 5), 1e-9);
        assertEquals(1.0, Fouling.sourness(10, 0), 1e-9);
        assertEquals(0, Fouling.sourness(0, 0), 1e-9, "an empty room must not read as sour");
    }
}
