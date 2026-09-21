package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real wet oxide etching's own maths, independent of any block — see {@code
 *  design/halogens.md} §44 (Part C4). */
class WaferEtchingTest {

    /** Real 1:6:1 SiO2:HF:H2SiF6 ratio, at a full one-mole (one wafer) charge. */
    @Test
    void aFullChargeYieldsTheRealStoichiometricRatio() {
        assertEquals(6.0, WaferEtching.hfMolRequired(1.0), 1e-9);
        assertEquals(1.0, WaferEtching.dieMolFrom(1.0), 1e-9);
        assertEquals(1.0, WaferEtching.fluorosilicicAcidMolFrom(1.0), 1e-9);
    }

    @Test
    void noFeedYieldsNothing() {
        assertEquals(0.0, WaferEtching.hfMolRequired(0.0), 1e-9);
        assertEquals(0.0, WaferEtching.dieMolFrom(0.0), 1e-9);
        assertEquals(0.0, WaferEtching.fluorosilicicAcidMolFrom(0.0), 1e-9);
    }

    @Test
    void negativeFeedNeverYieldsNegativeOutput() {
        assertEquals(0.0, WaferEtching.hfMolRequired(-5.0), 1e-9);
        assertEquals(0.0, WaferEtching.dieMolFrom(-5.0), 1e-9);
        assertEquals(0.0, WaferEtching.fluorosilicicAcidMolFrom(-5.0), 1e-9);
    }

    @Test
    void moreFeedNeverYieldsLess() {
        assertTrue(WaferEtching.hfMolRequired(10.0) > WaferEtching.hfMolRequired(1.0));
        assertTrue(WaferEtching.dieMolFrom(10.0) > WaferEtching.dieMolFrom(1.0));
    }

    @Test
    void justUnderTheGateIsNotReady() {
        assertFalse(WaferEtching.readyRoom(WaferEtching.ETCH_MIN_CLEANLINESS - 0.001));
    }

    @Test
    void atOrAboveTheGateIsReady() {
        assertTrue(WaferEtching.readyRoom(WaferEtching.ETCH_MIN_CLEANLINESS));
        assertTrue(WaferEtching.readyRoom(1.0));
    }
}
