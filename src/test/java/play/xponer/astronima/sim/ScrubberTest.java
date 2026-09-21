package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The absorbent bed, as the thing the player actually lives off.
 *
 * <p>The lesson the scrubber exists to teach is that it does not simply "remove CO2": it
 * settles a room where absorption balances production. Everything here is a step of that
 * story rather than a check that a multiplication happened.
 */
class ScrubberTest {

    /**
     * <em>"Two of us in the room the scrubber was sized for."</em>
     *
     * <p>First-order in concentration is the whole mechanic: doubling the CO2 in the air
     * doubles what the bed takes out, which is why a room with more people in it settles at
     * a higher CO2 level instead of the scrubber simply keeping up. If this were flat-rate,
     * room size and occupancy would stop mattering and the machine would be a timer.
     */
    @Test
    void twiceTheCarbonDioxideIsTwiceTheAbsorption() {
        double thin = Scrubber.absorbedMol(0.4, 1.0);
        double thick = Scrubber.absorbedMol(0.8, 1.0);

        assertTrue(thin > 0, "a bed in CO2-bearing air must absorb something");
        assertEquals(2.0, thick / thin, 1e-9,
                "absorption must scale with ppCO2, or occupancy stops mattering");
    }

    /** Clean air gives the bed nothing to do, and must not consume it. */
    @Test
    void aBedInCleanAirIsNotConsumed() {
        assertEquals(0.0, Scrubber.absorbedMol(0.0, 60.0), 1e-12);
        assertEquals(0.0, Scrubber.absorbedMol(-1.0, 60.0), 1e-12,
                "a negative partial pressure is nonsense and must not run the bed backwards");
    }

    /**
     * <em>"How long does a cartridge last?"</em>
     *
     * <p>Anchored, because a cartridge is a consumable the player plans around: at a
     * habitat's normal CO2 level one canister must be worth a meaningful stretch of play
     * rather than minutes. Asserted as a range so the constant can be tuned without
     * rewriting the test, and so a change that made cartridges disposable would fail.
     */
    @Test
    void aCartridgeLastsAWorthwhileTime() {
        double habitatPpCO2KPa = 0.4; // a lived-in room, well below the harmful band
        double perSecond = Scrubber.absorbedMol(habitatPpCO2KPa, 1.0);
        double minutes = Scrubber.CARTRIDGE_CAPACITY_MOL / perSecond / 60.0;

        assertTrue(minutes > 20, "a cartridge lasting " + minutes
                + " minutes of room air is a chore, not a consumable");
        assertTrue(minutes < 24 * 60, "a cartridge lasting " + minutes
                + " minutes may as well be permanent, and the LiOH chain stops mattering");
    }

    /**
     * <em>"It says spent but it will not take a new cartridge."</em>
     *
     * <p>The failure this constant exists to prevent, and it is a two-sided one: a bed the
     * machine calls swappable must read as spent on the gauge, and a bed the gauge calls
     * fine must be refused a swap. One threshold, both directions.
     */
    @Test
    void theSwapThresholdAndTheGaugeAgree() {
        assertTrue(Scrubber.needsSwap(Scrubber.SWAP_THRESHOLD_MOL),
                "a cartridge exactly at the threshold may be swapped");
        assertFalse(Scrubber.needsSwap(Scrubber.SWAP_THRESHOLD_MOL + 0.01),
                "a cartridge above the threshold is still doing work");
        assertEquals(Scrubber.SWAP_THRESHOLD_FRACTION,
                Scrubber.chargeFraction(Scrubber.SWAP_THRESHOLD_MOL), 1e-12,
                "the fraction a gauge shows at the swap point must be the swap point");
    }

    /** The gauge cannot read past its ends, whatever the bed says. */
    @Test
    void theChargeFractionStaysOnTheDial() {
        assertEquals(1.0, Scrubber.chargeFraction(Scrubber.CARTRIDGE_CAPACITY_MOL), 1e-12);
        assertEquals(0.0, Scrubber.chargeFraction(0), 1e-12);
        assertEquals(0.0, Scrubber.chargeFraction(-5), 1e-12);
        assertEquals(1.0, Scrubber.chargeFraction(Scrubber.CARTRIDGE_CAPACITY_MOL * 2), 1e-12);
    }
}
