package play.xponer.astronima.sim.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every row of every table.
 *
 * <p>There are twenty-four of them and no excuse for sampling. A gate with a wrong row has
 * <em>no symptom at the gate</em>: the player sees a circuit misbehaving several components
 * downstream and no way to tell which part is lying to them.
 */
class GateTest {

    @Test
    void andIsBoth() {
        assertFalse(Gate.AND.apply(false, false));
        assertFalse(Gate.AND.apply(true, false));
        assertFalse(Gate.AND.apply(false, true));
        assertTrue(Gate.AND.apply(true, true));
    }

    @Test
    void orIsEither() {
        assertFalse(Gate.OR.apply(false, false));
        assertTrue(Gate.OR.apply(true, false));
        assertTrue(Gate.OR.apply(false, true));
        assertTrue(Gate.OR.apply(true, true));
    }

    @Test
    void xorIsExactlyOne() {
        assertFalse(Gate.XOR.apply(false, false));
        assertTrue(Gate.XOR.apply(true, false));
        assertTrue(Gate.XOR.apply(false, true));
        assertFalse(Gate.XOR.apply(true, true));
    }

    @Test
    void nandIsNotBoth() {
        assertTrue(Gate.NAND.apply(false, false));
        assertTrue(Gate.NAND.apply(true, false));
        assertTrue(Gate.NAND.apply(false, true));
        assertFalse(Gate.NAND.apply(true, true));
    }

    @Test
    void norIsNeither() {
        assertTrue(Gate.NOR.apply(false, false));
        assertFalse(Gate.NOR.apply(true, false));
        assertFalse(Gate.NOR.apply(false, true));
        assertFalse(Gate.NOR.apply(true, true));
    }

    @Test
    void notInvertsItsFirstInputAndIgnoresTheOther() {
        assertTrue(Gate.NOT.apply(false, false));
        assertTrue(Gate.NOT.apply(false, true));
        assertFalse(Gate.NOT.apply(true, false));
        assertFalse(Gate.NOT.apply(true, true));
        assertTrue(Gate.NOT.isSingleInput());
    }

    /** NAND and NOR really are each other's duals — the property that makes them universal. */
    @Test
    void nandAndNorAreTheNegationsTheyClaimToBe() {
        for (boolean a : new boolean[] {false, true}) {
            for (boolean b : new boolean[] {false, true}) {
                assertEquals(!Gate.AND.apply(a, b), Gate.NAND.apply(a, b));
                assertEquals(!Gate.OR.apply(a, b), Gate.NOR.apply(a, b));
            }
        }
    }

    /** Every gate is named and described, because both end up in front of the player. */
    @Test
    void everyGateIntroducesItself() {
        for (Gate gate : Gate.values()) {
            assertFalse(gate.label().isBlank(), gate + " has no label");
            assertFalse(gate.description().isBlank(), gate + " has no description");
        }
    }

    /** Only NOT is single-input; the rest must actually read both. */
    @Test
    void onlyNotIgnoresItsSecondInput() {
        for (Gate gate : Gate.values()) {
            if (gate == Gate.NOT) {
                continue;
            }
            boolean readsBoth = gate.apply(false, false) != gate.apply(false, true)
                    || gate.apply(true, false) != gate.apply(true, true);
            assertTrue(readsBoth, gate + " ignores its second input but is not marked single");
            assertFalse(gate.isSingleInput());
        }
    }
}
