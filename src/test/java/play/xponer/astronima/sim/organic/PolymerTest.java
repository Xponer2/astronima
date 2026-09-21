package play.xponer.astronima.sim.organic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolymerTest {

    @Test
    void warmRepairKeepsFullQuality() {
        assertEquals(0.8, Polymer.embrittledQuality(0.8, 293.15), 1e-9);
        assertEquals(0.8, Polymer.embrittledQuality(0.8, Polymer.EMBRITTLEMENT_ONSET_K), 1e-9);
    }

    @Test
    void coldRepairStartsWithLessLife() {
        double warm = Polymer.embrittledQuality(1.0, 293.15);
        double cold = Polymer.embrittledQuality(1.0, 240.0);
        assertTrue(cold < warm, "a cold-applied patch must start with less life than a warm one");
    }

    @Test
    void deepColdFloorsRatherThanZeroesOut() {
        double deepCold = Polymer.embrittledQuality(1.0, 150.0);
        assertEquals(Polymer.COLD_QUALITY_FLOOR, deepCold, 1e-9,
                "a desperate repair in the open should still help, not do nothing");
        assertTrue(deepCold > 0, "the floor must never be zero — see the class doc");
    }

    @Test
    void colderNeverHelpsMoreThanWarmer() {
        double a = Polymer.embrittledQuality(1.0, 250.0);
        double b = Polymer.embrittledQuality(1.0, 230.0);
        double c = Polymer.embrittledQuality(1.0, 200.0);
        assertTrue(a >= b);
        assertTrue(b >= c);
    }
}
