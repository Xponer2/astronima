package play.xponer.astronima.sim.cryo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Heat leaking into a stored cryogenic liquid (design/cryogenics.md §1.2/§6) — the same
 * conduction law the habitat's own heat balance uses, at a much colder set point.
 */
class BoilOffTest {

    /** A room at or below the liquid's own boiling point adds no heat — this model has no
     *  mechanism for a room to actively refrigerate the tank further. */
    @Test
    void heatLeakIsZeroWhenRoomIsAtOrBelowBoilingPoint() {
        double atBoiling = BoilOff.heatLeakWatts(BoilOff.DEWAR_U_VALUE, Cryogen.LN2.boilingPointK(),
                Cryogen.LN2.boilingPointK());
        double colder = BoilOff.heatLeakWatts(BoilOff.DEWAR_U_VALUE, 50.0, Cryogen.LN2.boilingPointK());

        assertEquals(0.0, atBoiling);
        assertEquals(0.0, colder);
    }

    /** Matches the declared conduction law by hand for a warm room. */
    @Test
    void heatLeakMatchesTheConductionLawByHand() {
        double roomK = 293.0;
        double expected = BoilOff.DEWAR_U_VALUE * BoilOff.TANK_SURFACE_AREA_M2
                * (roomK - Cryogen.LOX.boilingPointK());

        assertEquals(expected, BoilOff.heatLeakWatts(BoilOff.DEWAR_U_VALUE, roomK,
                Cryogen.LOX.boilingPointK()), 1e-9);
    }

    /** No heat leak, nothing boils off. */
    @Test
    void noHeatLeakBoilsOffNothing() {
        assertEquals(0.0, BoilOff.molesBoiledOff(0.0, 100.0, Cryogen.LN2.latentHeatVaporizationJPerMol(),
                1000.0));
    }

    /** An empty tank has nothing left to boil, regardless of how much heat arrives. */
    @Test
    void anEmptyTankBoilsOffNothing() {
        assertEquals(0.0, BoilOff.molesBoiledOff(500.0, 100.0,
                Cryogen.LN2.latentHeatVaporizationJPerMol(), 0.0));
    }

    /** Matches energy/latent-heat by hand when there is plenty of liquid left. */
    @Test
    void molesBoiledOffMatchesEnergyOverLatentHeatByHand() {
        double heatLeakWatts = 500.0;
        double dtSeconds = 60.0;
        double latent = Cryogen.LN2.latentHeatVaporizationJPerMol();
        double expected = heatLeakWatts * dtSeconds / latent;

        assertEquals(expected, BoilOff.molesBoiledOff(heatLeakWatts, dtSeconds, latent, 1_000_000.0),
                1e-6);
    }

    /** Boil-off can never exceed the liquid actually available — a tank cannot go negative. */
    @Test
    void molesBoiledOffIsCappedAtWhatIsActuallyThere() {
        double moles = BoilOff.molesBoiledOff(1_000_000.0, 3600.0,
                Cryogen.LN2.latentHeatVaporizationJPerMol(), 5.0);
        assertEquals(5.0, moles);
    }

    /** The design doc's own purchasable claim: an aerogel-wrapped tank leaks strictly less heat
     *  than a bare one, everything else equal. */
    @Test
    void aerogelWrappedTankLeaksLessHeatThanABareOne() {
        double roomK = 293.0;
        double bare = BoilOff.heatLeakWatts(BoilOff.DEWAR_U_VALUE, roomK, Cryogen.LN2.boilingPointK());
        double wrapped = BoilOff.heatLeakWatts(BoilOff.AEROGEL_WRAPPED_U_VALUE, roomK,
                Cryogen.LN2.boilingPointK());

        assertTrue(wrapped < bare, "aerogel wrapping should leak less heat than a bare dewar");
    }
}
