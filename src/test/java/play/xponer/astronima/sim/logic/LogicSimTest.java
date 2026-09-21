package play.xponer.astronima.sim.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that {@link LogicSim} can represent real memory and arithmetic circuits.
 *
 * <p>The tests are deliberately written as "Проект X" to mirror the tutorial steps a player
 * follows in the game — so that anyone reading both can see exactly which in-world behaviour
 * each assertion covers.
 *
 * <p>Importantly: none of these circuits are expressible in {@link Circuit} (which forbids
 * loops), yet all of them work correctly here, because {@code LogicSim} carries state and
 * allows feedback.
 */
class LogicSimTest {

    // ---- Проект 2: RS-триггер (ячейка памяти) -----------------------------------
    //
    // Standard SR NOR latch:
    //
    //   Q  = NOR(R, /Q)   — top gate
    //   /Q = NOR(S,  Q)   — bottom gate
    //
    // Inputs:  S (SET button), R (RESET button)
    // Outputs: Q (stored bit), /Q (complement)
    //
    // Both Q and /Q form a cross-coupled feedback loop — the exact topology Circuit forbids.

    /** Convenience holder so tests do not repeat the same four-variable setup. */
    private record RsLatch(LogicSim sim, int s, int r, int q, int notQ) {}

    private static RsLatch buildRsLatch() {
        LogicSim sim = new LogicSim();
        int s    = sim.addSource();        // SET button
        int r    = sim.addSource();        // RESET button
        int q    = sim.addGate(Gate.NOR);  // Q  = NOR(R, /Q)
        int notQ = sim.addGate(Gate.NOR);  // /Q = NOR(S,  Q)

        sim.connect(r,    q,    0); // Q.A    ← R
        sim.connect(notQ, q,    1); // Q.B    ← /Q  (feedback loop)
        sim.connect(s,    notQ, 0); // /Q.A   ← S
        sim.connect(q,    notQ, 1); // /Q.B   ←  Q  (feedback loop)

        sim.settle(); // resolve the all-false initial state to a real stable state
        return new RsLatch(sim, s, r, q, notQ);
    }

    @Test
    void rsLatch_afterSettle_outputsAreComplementary() {
        // After wiring and settling with S=0, R=0, the latch is in one of its two stable states.
        // We do not mandate which one; what matters is that Q and /Q are never equal.
        RsLatch l = buildRsLatch();
        assertNotEquals(l.sim().output(l.q()), l.sim().output(l.notQ()),
                "Q and /Q must be complementary in any stable state");
    }

    @Test
    void rsLatch_pressSet_qBecomesOne() {
        RsLatch l = buildRsLatch();

        l.sim().setSource(l.s(), true);    // press SET
        assertTrue(l.sim().output(l.q()), "Q should be 1 while SET is held");
        assertFalse(l.sim().output(l.notQ()), "/Q should be 0 while SET is held");
    }

    @Test
    void rsLatch_releaseSet_qStaysOne() {
        // This is the whole point of a memory cell: it remembers after the input is gone.
        RsLatch l = buildRsLatch();

        l.sim().setSource(l.s(), true);    // press SET
        l.sim().setSource(l.s(), false);   // release SET

        assertTrue(l.sim().output(l.q()), "Q must stay 1 after releasing SET — 1 bit of RAM");
        assertFalse(l.sim().output(l.notQ()), "/Q must stay 0");
    }

    @Test
    void rsLatch_pressReset_qBecomesZero() {
        RsLatch l = buildRsLatch();

        l.sim().setSource(l.s(), true);    // SET
        l.sim().setSource(l.s(), false);   // release — Q=1 latched

        l.sim().setSource(l.r(), true);    // press RESET
        assertFalse(l.sim().output(l.q()), "Q should be 0 while RESET is held");
        assertTrue(l.sim().output(l.notQ()), "/Q should be 1 while RESET is held");
    }

    @Test
    void rsLatch_releaseReset_qStaysZero() {
        RsLatch l = buildRsLatch();

        l.sim().setSource(l.s(), true);
        l.sim().setSource(l.s(), false);   // Q=1 latched
        l.sim().setSource(l.r(), true);    // RESET
        l.sim().setSource(l.r(), false);   // release

        assertFalse(l.sim().output(l.q()), "Q must stay 0 after releasing RESET");
        assertTrue(l.sim().output(l.notQ()), "/Q must stay 1");
    }

    @Test
    void rsLatch_setThenResetThenSet_cyclesBothWays() {
        // Verifies that the latch can be written and overwritten an arbitrary number of times —
        // a requirement for anything that calls itself a memory cell.
        RsLatch l = buildRsLatch();

        l.sim().setSource(l.s(), true);
        l.sim().setSource(l.s(), false);
        assertTrue(l.sim().output(l.q()), "first SET: Q=1");

        l.sim().setSource(l.r(), true);
        l.sim().setSource(l.r(), false);
        assertFalse(l.sim().output(l.q()), "first RESET: Q=0");

        l.sim().setSource(l.s(), true);
        l.sim().setSource(l.s(), false);
        assertTrue(l.sim().output(l.q()), "second SET: Q=1 again");

        l.sim().setSource(l.r(), true);
        l.sim().setSource(l.r(), false);
        assertFalse(l.sim().output(l.q()), "second RESET: Q=0 again");
    }

    // ---- Проект 1: Полусумматор (Half Adder) ------------------------------------
    //
    // Sum   = XOR(A, B)
    // Carry = AND(A, B)
    //
    // No feedback — expressible in Circuit too — but a useful sanity check that
    // LogicSim handles the simple feed-forward case correctly as well.

    @Test
    void halfAdder_allFourInputCombinations() {
        LogicSim sim = new LogicSim();
        int a     = sim.addSource();
        int b     = sim.addSource();
        int sum   = sim.addGate(Gate.XOR);
        int carry = sim.addGate(Gate.AND);
        sim.connect(a, sum,   0);
        sim.connect(b, sum,   1);
        sim.connect(a, carry, 0);
        sim.connect(b, carry, 1);
        sim.settle();

        // 0 + 0 = 0, carry 0
        assertFalse(sim.output(sum));
        assertFalse(sim.output(carry));

        // 1 + 0 = 1, carry 0
        sim.setSource(a, true);
        assertTrue(sim.output(sum));
        assertFalse(sim.output(carry));

        // 1 + 1 = 10 in binary: sum 0, carry 1
        sim.setSource(b, true);
        assertFalse(sim.output(sum));
        assertTrue(sim.output(carry));

        // 0 + 1 = 1, carry 0
        sim.setSource(a, false);
        assertTrue(sim.output(sum));
        assertFalse(sim.output(carry));
    }

    // ---- Проект 3: Управляемый шлагбаум (AND-gate as a controlled pass) ---------

    @Test
    void andGate_asDataGate_blocksAndPassesSignal() {
        LogicSim sim = new LogicSim();
        int data   = sim.addSource(); // data line (from memory, from a latch...)
        int enable = sim.addSource(); // control (from a controller or decoder)
        int gate   = sim.addGate(Gate.AND);
        sim.connect(data,   gate, 0);
        sim.connect(enable, gate, 1);
        sim.settle();

        // Enable=0: gate blocks, output always 0
        sim.setSource(data, true);
        assertFalse(sim.output(gate), "data blocked when enable=0");

        // Enable=1: gate passes, output follows data
        sim.setSource(enable, true);
        assertTrue(sim.output(gate), "data passes when enable=1");

        sim.setSource(data, false);
        assertFalse(sim.output(gate), "data=0 passes as 0 when enable=1");
    }

    // ---- NOR gate truth table ---------------------------------------------------

    @Test
    void norGate_truthTable() {
        LogicSim sim = new LogicSim();
        int a   = sim.addSource();
        int b   = sim.addSource();
        int nor = sim.addGate(Gate.NOR);
        sim.connect(a, nor, 0);
        sim.connect(b, nor, 1);
        sim.settle();

        assertTrue(sim.output(nor));           // NOR(0,0) = 1

        sim.setSource(a, true);
        assertFalse(sim.output(nor));          // NOR(1,0) = 0

        sim.setSource(b, true);
        assertFalse(sim.output(nor));          // NOR(1,1) = 0

        sim.setSource(a, false);
        assertFalse(sim.output(nor));          // NOR(0,1) = 0

        sim.setSource(b, false);
        assertTrue(sim.output(nor));           // NOR(0,0) = 1
    }

    // ---- NOT chain propagation --------------------------------------------------

    @Test
    void notChain_propagatesCorrectly() {
        LogicSim sim = new LogicSim();
        int src  = sim.addSource();
        int not1 = sim.addGate(Gate.NOT);
        int not2 = sim.addGate(Gate.NOT);
        sim.connect(src,  not1, 0);
        sim.connect(not1, not2, 0);
        sim.settle();

        assertTrue(sim.output(not1),  "NOT(0) = 1");
        assertFalse(sim.output(not2), "NOT(1) = 0");

        sim.setSource(src, true);
        assertFalse(sim.output(not1), "NOT(1) = 0");
        assertTrue(sim.output(not2),  "NOT(0) = 1");
    }

    // ---- oscillator cap — does not hang -----------------------------------------

    @Test
    void ringOscillator_terminatesWithinPropagationLimit() {
        // Three NOT gates in a closed ring — a true oscillator if driven.
        // The test verifies only that setSource returns (the limit kicks in), not what value
        // the gates settle to, because that is genuinely undefined for an oscillating circuit.
        LogicSim sim = new LogicSim();
        int src  = sim.addSource();
        int not1 = sim.addGate(Gate.NOT);
        int not2 = sim.addGate(Gate.NOT);
        int not3 = sim.addGate(Gate.NOT);

        sim.connect(src,  not1, 0); // source drives the chain
        sim.connect(not1, not2, 0);
        sim.connect(not2, not3, 0);
        sim.connect(not3, not1, 1); // close the loop: not3 → not1.B

        sim.settle();

        // These must return — not spin forever.
        sim.setSource(src, true);
        sim.setSource(src, false);
    }

    // ---- connection management --------------------------------------------------

    @Test
    void reconnect_oldEdgeIsGone_newEdgeWorks() {
        // If src1 is replaced by src2 on a gate's input, driving src1 must no longer affect
        // the gate. This verifies that the readers list is correctly pruned on reconnect.
        LogicSim sim = new LogicSim();
        int src1 = sim.addSource();
        int src2 = sim.addSource();
        int not  = sim.addGate(Gate.NOT);
        sim.connect(src1, not, 0);
        sim.settle();
        assertTrue(sim.output(not), "NOT(0)=1 with src1=0");

        sim.connect(src2, not, 0); // replace src1 with src2
        // Driving the old connection should have no effect
        sim.setSource(src1, true);
        assertTrue(sim.output(not), "src1 is no longer connected; NOT(src2=0)=1 still");

        // Driving the new one should work
        sim.setSource(src2, true);
        assertFalse(sim.output(not), "NOT(src2=1)=0");
    }

    @Test
    void setSource_onGate_throws() {
        LogicSim sim = new LogicSim();
        int gate = sim.addGate(Gate.AND);
        assertThrows(IllegalArgumentException.class, () -> sim.setSource(gate, true),
                "driving a gate as if it were a source must be refused");
    }

    @Test
    void connect_badInputIndex_throws() {
        LogicSim sim = new LogicSim();
        int src  = sim.addSource();
        int gate = sim.addGate(Gate.AND);
        assertThrows(IllegalArgumentException.class, () -> sim.connect(src, gate, 2),
                "input index 2 does not exist");
    }
}
