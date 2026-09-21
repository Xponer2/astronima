package play.xponer.astronima.sim.cryo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sanity checks on the declared constants themselves (design/cryogenics.md §1) — every real
 * value here should be internally consistent before anything downstream trusts it.
 */
class CryogenTest {

    /** Real cryogens boil in this order, coldest first — a sign error anywhere would put two
     *  of these out of their well-known real ordering. */
    @Test
    void boilingPointsAreOrderedTheRealWay() {
        assertTrue(Cryogen.LH2.boilingPointK() < Cryogen.LN2.boilingPointK(),
                "hydrogen boils far colder than nitrogen");
        assertTrue(Cryogen.LN2.boilingPointK() < Cryogen.LOX.boilingPointK(),
                "nitrogen boils colder than oxygen — this is why air fractionates into the two");
    }

    /** Every cryogen's critical temperature must sit above its own boiling point, or the
     *  liquid/vapor boundary this whole phase models would not exist at all. */
    @Test
    void criticalTemperatureIsAboveBoilingPointForEveryCryogen() {
        for (Cryogen cryogen : Cryogen.values()) {
            assertTrue(cryogen.criticalTemperatureK() > cryogen.boilingPointK(),
                    cryogen + ": critical temperature must exceed boiling point");
        }
    }

    /** Each cryogen maps to the room-gas species it actually condenses from. */
    @Test
    void eachCryogenMapsToItsOwnGasSpecies() {
        assertEquals(play.xponer.astronima.sim.Gas.NITROGEN, Cryogen.LN2.gas());
        assertEquals(play.xponer.astronima.sim.Gas.OXYGEN, Cryogen.LOX.gas());
        assertEquals(play.xponer.astronima.sim.Gas.HYDROGEN, Cryogen.LH2.gas());
    }
}
