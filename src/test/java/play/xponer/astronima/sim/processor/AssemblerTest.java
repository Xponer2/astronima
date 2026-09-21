package play.xponer.astronima.sim.processor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code design/processor.md} §8's own "the row that matters most": the assembler and
 * {@link Machine} must agree about every opcode. The whole-table round trip below is the test that
 * actually proves that, the same move {@code CircuitFuzzTest} already made for the gate engine —
 * exhaustive over the table rather than a sample of it.
 */
class AssemblerTest {

    // ---- the row that matters most: every opcode, assembled and checked byte-for-byte ----------

    @Test
    void everyOpcodeAssemblesToExactlyItsOwnByte() {
        record Case(String source, Opcode opcode, Integer operand) {
            Case(String source, Opcode opcode) {
                this(source, opcode, null);
            }
        }
        Case[] cases = {
                new Case("NOP", Opcode.NOP),
                new Case("LDA #5", Opcode.LDA_IMM, 5),
                new Case("LDA 5", Opcode.LDA_MEM, 5),
                new Case("STA 5", Opcode.STA, 5),
                new Case("ADD #5", Opcode.ADD_IMM, 5),
                new Case("ADD 5", Opcode.ADD_MEM, 5),
                new Case("SUB #5", Opcode.SUB_IMM, 5),
                new Case("SUB 5", Opcode.SUB_MEM, 5),
                new Case("AND 5", Opcode.AND, 5),
                new Case("OR 5", Opcode.OR, 5),
                new Case("XOR 5", Opcode.XOR, 5),
                new Case("NOT", Opcode.NOT),
                new Case("INC", Opcode.INC),
                new Case("DEC", Opcode.DEC),
                new Case("SHL", Opcode.SHL),
                new Case("SHR", Opcode.SHR),
                new Case("JMP 5", Opcode.JMP, 5),
                new Case("JZ 5", Opcode.JZ, 5),
                new Case("JNZ 5", Opcode.JNZ, 5),
                new Case("JC 5", Opcode.JC, 5),
                new Case("JNC 5", Opcode.JNC, 5),
                new Case("OUT 0", Opcode.OUT, 0),
                new Case("IN 0", Opcode.IN, 0),
                new Case("STROBE", Opcode.STROBE),
                new Case("HLT", Opcode.HLT),
        };
        assertEquals(Opcode.values().length, cases.length, "every opcode in the enum must have a case here");

        for (Case testCase : cases) {
            Assembler.Result result = Assembler.assemble(testCase.source());
            assertTrue(result.ok(), testCase.source() + " failed to assemble: " + result.errors());
            assertEquals(testCase.opcode().code() & 0xFF, result.bytes()[0] & 0xFF,
                    testCase.source() + " assembled to the wrong opcode byte");
            if (testCase.operand() != null) {
                assertEquals(testCase.operand().intValue(), result.bytes()[1] & 0xFF,
                        testCase.source() + " assembled the wrong operand byte");
            }
        }
    }

    // ---- literals -----------------------------------------------------------------------------

    @Test
    void decimalHexAndBinaryLiteralsOfTheSameValueAssembleIdentically() {
        Assembler.Result dec = Assembler.assemble("LDA #26");
        Assembler.Result hex = Assembler.assemble("LDA #0x1A");
        Assembler.Result bin = Assembler.assemble("LDA #0b00011010");
        assertTrue(dec.ok() && hex.ok() && bin.ok());
        assertEquals(26, dec.bytes()[1] & 0xFF);
        assertEquals(26, hex.bytes()[1] & 0xFF);
        assertEquals(26, bin.bytes()[1] & 0xFF);
    }

    // ---- labels ---------------------------------------------------------------------------------

    @Test
    void aForwardLabelResolvesToWhereItEndsUpDefined() {
        Assembler.Result result = Assembler.assemble("""
                JMP loop
                NOP
                loop:
                HLT
                """);
        assertTrue(result.ok(), result.errors().toString());
        assertEquals(3, result.bytes()[1] & 0xFF, "loop: sits right after JMP's 2 bytes and one NOP");
    }

    @Test
    void aBackwardLabelResolvesToItsEarlierAddress() {
        Assembler.Result result = Assembler.assemble("""
                start:
                NOP
                JMP start
                """);
        assertTrue(result.ok(), result.errors().toString());
        assertEquals(0, result.bytes()[2] & 0xFF);
    }

    @Test
    void anUndefinedLabelNamesTheLineAndRefuses() {
        Assembler.Result result = Assembler.assemble("JMP nowhere");
        assertFalse(result.ok());
        assertTrue(result.errors().get(0).contains("line 1"));
        assertTrue(result.errors().get(0).contains("nowhere"));
    }

    @Test
    void aDuplicateLabelIsRefused() {
        Assembler.Result result = Assembler.assemble("""
                here:
                NOP
                here:
                HLT
                """);
        assertFalse(result.ok());
        assertTrue(result.errors().get(0).contains("here"));
    }

    // ---- range checks -----------------------------------------------------------------------------

    @Test
    void outWithAPortThatDoesNotExistIsRefused() {
        Assembler.Result result = Assembler.assemble("OUT 7");
        assertFalse(result.ok(), "there is no port 7 - only p0..p3 (port 0) and q0..q3 (port 1)");
    }

    @Test
    void inWithAnyPortOtherThanZeroIsRefused() {
        Assembler.Result result = Assembler.assemble("IN 1");
        assertFalse(result.ok(), "there is only one input port");
    }

    @Test
    void anImmediateOver255IsRefused() {
        Assembler.Result result = Assembler.assemble("LDA #300");
        assertFalse(result.ok());
    }

    @Test
    void aProgramOver256BytesIsRefused() {
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < 200; i++) {
            source.append("LDA #1\n"); // 2 bytes each = 400 bytes
        }
        Assembler.Result result = Assembler.assemble(source.toString());
        assertFalse(result.ok());
    }

    // ---- a refusal changes nothing (§8's second row) -----------------------------------------------

    @Test
    void aRefusedAssemblyProducesNoBytesAtAll() {
        Assembler.Result result = Assembler.assemble("JMP nowhere");
        assertEquals(0, result.bytes().length,
                "a refused assembly must hand back nothing a caller could mistake for a real program");
    }

    // ---- comments, blank lines, directives -----------------------------------------------------

    @Test
    void commentsAndBlankLinesAreIgnored() {
        Assembler.Result result = Assembler.assemble("""

                ; a comment on its own line
                NOP ; and a trailing one
                HLT
                """);
        assertTrue(result.ok(), result.errors().toString());
        assertEquals(Opcode.NOP.code(), result.bytes()[0] & 0xFF);
        assertEquals(Opcode.HLT.code(), result.bytes()[1] & 0xFF);
    }

    @Test
    void byteDirectiveEmitsExactlyOneLiteralByte() {
        Assembler.Result result = Assembler.assemble(".byte 0x2A");
        assertTrue(result.ok(), result.errors().toString());
        assertEquals(0x2A, result.bytes()[0] & 0xFF);
    }

    @Test
    void orgMovesWhereTheNextByteIsWritten() {
        Assembler.Result result = Assembler.assemble("""
                .org 10
                HLT
                """);
        assertTrue(result.ok(), result.errors().toString());
        assertEquals(Opcode.HLT.code(), result.bytes()[10] & 0xFF);
        assertEquals(0, result.bytes()[0] & 0xFF, "nothing should have been written before address 10");
    }

    @Test
    void anEmptyProgramAssemblesToAllZeroesWithNoErrors() {
        Assembler.Result result = Assembler.assemble("");
        assertTrue(result.ok());
        assertEquals(256, result.bytes().length);
        for (byte b : result.bytes()) {
            assertEquals(0, b);
        }
    }

    // ---- an assembled program actually runs correctly (integration, not just encoding) ----------

    @Test
    void anAssembledProgramExecutesToTheAnswerItWasWrittenFor() {
        // A = 2 + 3, output on port 0, strobe.
        Assembler.Result result = Assembler.assemble("""
                LDA #2
                ADD #3
                OUT 0
                STROBE
                """);
        assertTrue(result.ok(), result.errors().toString());
        Machine.RunResult ran = Machine.loaded(result.bytes()).run(10, 0);
        assertTrue(ran.strobed());
        assertEquals(5, ran.machine().outPort(0));
    }
}
