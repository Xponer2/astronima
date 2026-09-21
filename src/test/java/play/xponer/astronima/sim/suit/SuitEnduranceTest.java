package play.xponer.astronima.sim.suit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the pacing promised in design/suit.md §3.4. These are design decisions, not
 * physics, which is exactly why they need a test: nothing else would notice if a
 * casual tweak turned the cartridge into either a formality or a second job.
 */
class SuitEnduranceTest {
    @Test
    void aTankIsAnErrandNotAnExpedition() {
        double minutes = SuitEndurance.TANK_SECONDS / 60.0;
        assertTrue(minutes > 8 && minutes < 15,
                "a tank should be roughly ten minutes of EVA, got " + minutes);
    }

    /**
     * The whole point of the sizing: swapping the cartridge must land on a different
     * beat from swapping the tank, or the two chores collapse into one.
     */
    @Test
    void theCartridgeOutlivesTheTankButNotBySoMuchThatItIsForgotten() {
        double ratio = SuitEndurance.tanksPerCartridge();
        assertTrue(ratio > 1.5 && ratio < 3.0,
                "a cartridge should cover about two tanks, got " + ratio);
    }

    @Test
    void wearSpansExactlyTheItemsLife() {
        int durability = 1200;
        double perSecond = SuitEndurance.wearPerSecond(durability, SuitEndurance.CARTRIDGE_SECONDS);
        assertEquals(durability, perSecond * SuitEndurance.CARTRIDGE_SECONDS, 1e-9,
                "a cartridge must be exactly spent when its lifetime elapses");
    }

    /**
     * A tick is 0.05 s, so per-tick wear is a small fraction of a durability point.
     * Truncating it would mean nothing ever wears out — the reason SuitLifeSupport
     * carries the remainder rather than rounding.
     */
    @Test
    void perTickWearIsFractional_soItMustBeAccumulated() {
        double perTick = SuitEndurance.wearPerSecond(1200, SuitEndurance.CARTRIDGE_SECONDS) * 0.05;
        assertTrue(perTick < 1.0,
                "per-tick wear below one unit is what makes carrying the remainder necessary");
        assertTrue(perTick > 0);
    }
}
