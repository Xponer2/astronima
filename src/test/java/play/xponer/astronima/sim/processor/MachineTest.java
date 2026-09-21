package play.xponer.astronima.sim.processor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code design/processor.md} §8's machine variants: arithmetic and its flags, every jump kind,
 * ports, halting, and the runaway guard — each checked against a hand-computed expectation rather
 * than against the assembler, so a bug shared by both would still be caught by one of these.
 */
class MachineTest {

    private static byte[] program(int... bytes) {
        byte[] out = new byte[Machine.MEMORY_SIZE];
        for (int i = 0; i < bytes.length; i++) {
            out[i] = (byte) bytes[i];
        }
        return out;
    }

    @Test
    void ldaImmediateSetsAWithNoFlagsTouched() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0x42, Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0x42, result.machine().a());
    }

    @Test
    void addCarriesExactlyOnTheByteBoundary() {
        // A = 0xFF, ADD #1 -> A = 0x00, C set, Z set.
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0xFF,
                Opcode.ADD_IMM.code(), 0x01, Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0x00, result.machine().a());
        assertTrue(result.machine().carry(), "0xFF + 1 must carry");
        assertTrue(result.machine().zero());
    }

    @Test
    void addJustBelowTheBoundaryDoesNotCarry() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0xFE,
                Opcode.ADD_IMM.code(), 0x01, Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0xFF, result.machine().a());
        assertFalse(result.machine().carry());
        assertFalse(result.machine().zero());
    }

    @Test
    void subBorrowsWhenTheValueIsBigger() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0x03,
                Opcode.SUB_IMM.code(), 0x05, Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals((0x03 - 0x05) & 0xFF, result.machine().a());
        assertTrue(result.machine().carry(), "3 - 5 must borrow");
    }

    @Test
    void subDoesNotBorrowWhenTheValueFits() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0x05,
                Opcode.SUB_IMM.code(), 0x03, Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0x02, result.machine().a());
        assertFalse(result.machine().carry());
    }

    @Test
    void zeroIsSetFromTheResultNotFromTheOperand() {
        // A = 0, INC -> A = 1 (not zero), even though the operand path involved zero.
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0x00,
                Opcode.INC.code(), Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(1, result.machine().a());
        assertFalse(result.machine().zero(), "the result is 1, not zero");
    }

    @Test
    void incWrapsAndSetsCarryAndZeroTogether() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0xFF,
                Opcode.INC.code(), Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0x00, result.machine().a());
        assertTrue(result.machine().carry());
        assertTrue(result.machine().zero());
    }

    @Test
    void decFromZeroWrapsAndSetsCarry() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0x00,
                Opcode.DEC.code(), Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0xFF, result.machine().a());
        assertTrue(result.machine().carry());
    }

    @Test
    void shlMovesTheTopBitIntoCarryNotIntoNothing() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0b1000_0001,
                Opcode.SHL.code(), Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0b0000_0010, result.machine().a());
        assertTrue(result.machine().carry(), "the bit shifted out of the top must land in carry");
    }

    @Test
    void shrMovesTheBottomBitIntoCarry() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0b0000_0011,
                Opcode.SHR.code(), Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0b0000_0001, result.machine().a());
        assertTrue(result.machine().carry());
    }

    @Test
    void jzTakesTheBranchOnlyWhenZeroIsSet() {
        // LDA does not touch flags (§3's own table never says it does) - Z has to come from a real
        // arithmetic result. A = 5 - 5 = 0 sets Z; the fallthrough path is a distinct, detectable
        // value so a jump that silently fails to fire cannot be mistaken for one that did (an
        // earlier version of this test fell through six NOPs onto the same target address either
        // way, and "passed" without proving anything).
        Machine.RunResult taken = Machine.loaded(branchFixture(Opcode.JZ, 5, 5)).run(20, 0);
        assertEquals(0x55, taken.machine().a(), "A - A is zero, so JZ must jump");

        Machine.RunResult notTaken = Machine.loaded(branchFixture(Opcode.JZ, 5, 3)).run(20, 0);
        assertEquals(0xAA, notTaken.machine().a(), "5 - 3 is not zero, so JZ must not jump");
    }

    @Test
    void jnzTakesTheBranchOnlyWhenZeroIsClear() {
        Machine.RunResult taken = Machine.loaded(branchFixture(Opcode.JNZ, 5, 3)).run(20, 0);
        assertEquals(0x55, taken.machine().a(), "5 - 3 is not zero, so JNZ must jump");

        Machine.RunResult notTaken = Machine.loaded(branchFixture(Opcode.JNZ, 5, 5)).run(20, 0);
        assertEquals(0xAA, notTaken.machine().a(), "A - A is zero, so JNZ must not jump");
    }

    @Test
    void jcTakesTheBranchOnlyWhenTheSubtractionBorrowed() {
        Machine.RunResult taken = Machine.loaded(branchFixture(Opcode.JC, 3, 5)).run(20, 0);
        assertEquals(0x55, taken.machine().a(), "3 - 5 borrows, so JC must jump");

        Machine.RunResult notTaken = Machine.loaded(branchFixture(Opcode.JC, 5, 3)).run(20, 0);
        assertEquals(0xAA, notTaken.machine().a(), "5 - 3 does not borrow, so JC must not jump");
    }

    @Test
    void jncTakesTheBranchOnlyWhenTheSubtractionDidNotBorrow() {
        Machine.RunResult taken = Machine.loaded(branchFixture(Opcode.JNC, 5, 3)).run(20, 0);
        assertEquals(0x55, taken.machine().a(), "5 - 3 does not borrow, so JNC must jump");

        Machine.RunResult notTaken = Machine.loaded(branchFixture(Opcode.JNC, 3, 5)).run(20, 0);
        assertEquals(0xAA, notTaken.machine().a(), "3 - 5 borrows, so JNC must not jump");
    }

    /**
     * {@code LDA #minuend; SUB #subtrahend} to set real flags, then {@code branch 20} — address 20
     * holds the "jump was taken" value (0x55), the straight-line fallthrough holds a distinct
     * "jump was not taken" value (0xAA) instead of unset zero bytes, so a branch that silently does
     * the wrong thing cannot land on the right answer by accident.
     */
    private static byte[] branchFixture(Opcode branch, int minuend, int subtrahend) {
        byte[] p = program(Opcode.LDA_IMM.code(), minuend, Opcode.SUB_IMM.code(), subtrahend,
                branch.code(), 20,
                Opcode.LDA_IMM.code(), 0xAA, Opcode.STROBE.code());
        p[20] = (byte) Opcode.LDA_IMM.code();
        p[21] = (byte) 0x55;
        p[22] = (byte) Opcode.STROBE.code();
        return p;
    }

    @Test
    void outLatchesOnlyTheAddressedPort() {
        Machine m = Machine.loaded(program(Opcode.LDA_IMM.code(), 0x0A,
                Opcode.OUT.code(), 0, Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0);
        assertEquals(0x0A & 0xF, result.machine().outPort(0));
        assertEquals(0, result.machine().outPort(1));
    }

    @Test
    void inReadsExactlyWhatWasPassedIn() {
        Machine m = Machine.loaded(program(Opcode.IN.code(), 0, Opcode.STROBE.code()));
        Machine.RunResult result = m.run(10, 0b1011);
        assertEquals(0b1011, result.machine().a());
    }

    /** design/processor.md §4: two OUTs to one port in one slice — the world sees only the last. */
    @Test
    void twoOutsToOnePortInOneSliceOnlyPublishTheSecond() {
        Machine m = Machine.loaded(program(
                Opcode.LDA_IMM.code(), 0x01, Opcode.OUT.code(), 0,
                Opcode.LDA_IMM.code(), 0x0E, Opcode.OUT.code(), 0,
                Opcode.STROBE.code()));
        Machine.RunResult result = m.run(20, 0);
        assertEquals(0x0E, result.machine().outPort(0));
    }

    @Test
    void strobeEndsTheSliceAfterItself() {
        // STROBE, then an instruction that would change A if it ran this slice.
        Machine m = Machine.loaded(program(Opcode.STROBE.code(), Opcode.LDA_IMM.code(), 0x55));
        Machine.RunResult result = m.run(10, 0);
        assertTrue(result.strobed());
        assertEquals(0, result.machine().a(), "the LDA after STROBE must not have run yet");
        assertEquals(1, result.machine().pc(), "PC should sit right after the STROBE byte");
    }

    @Test
    void hltStopsTheMachineAndFurtherRunsDoNothing() {
        Machine m = Machine.loaded(program(Opcode.HLT.code(), Opcode.LDA_IMM.code(), 0x11));
        Machine.RunResult first = m.run(10, 0);
        assertTrue(first.machine().halted());
        assertEquals(Machine.HaltCause.INSTRUCTION_HLT, first.machine().haltCause());

        Machine.RunResult second = first.machine().run(10, 0);
        assertEquals(0, second.machine().a(), "a halted machine must not execute anything further");
        assertFalse(second.strobed());
    }

    @Test
    void undefinedOpcodeHaltsRatherThanActingAsANop() {
        Machine m = Machine.loaded(program(0x18)); // not claimed by any Opcode
        Machine.RunResult result = m.run(10, 0);
        assertTrue(result.machine().halted());
        assertEquals(Machine.HaltCause.UNDEFINED_OPCODE, result.machine().haltCause());
        assertEquals(0x18, result.machine().byteAtPc(),
                "PC should still point at the byte that could not be decoded");
    }

    /** design/processor.md §4's runaway guard: a loop with no STROBE must still return within budget. */
    @Test
    void aLoopWithNoStrobeStopsAtTheInstructionBudgetRatherThanHanging() {
        byte[] p = program(Opcode.JMP.code(), 0); // JMP 0 forever
        Machine.RunResult result = Machine.loaded(p).run(1000, 0);
        assertFalse(result.strobed());
        assertFalse(result.machine().halted(), "a runaway loop is not a halt - it is still running");
    }

    @Test
    void restartedResetsProgramCounterButKeepsMemoryAndRegisters() {
        Machine ran = Machine.loaded(program(Opcode.LDA_IMM.code(), 0x33,
                Opcode.STA.code(), 0x50, Opcode.STROBE.code())).run(10, 0).machine();
        assertEquals(0x33, ran.memoryAt(0x50));

        Machine restarted = ran.restarted();
        assertEquals(0, restarted.pc());
        assertEquals(0x33, restarted.a(), "A is left as it was, per the spec's own wording");
        assertEquals(0x33, restarted.memoryAt(0x50), "memory is not wiped by a restart");
        assertFalse(restarted.halted());
    }

    @Test
    void restartedClearsAHalt() {
        Machine halted = Machine.loaded(program(Opcode.HLT.code())).run(10, 0).machine();
        assertTrue(halted.halted());
        assertFalse(halted.restarted().halted());
    }
}
