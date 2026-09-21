package play.xponer.astronima.sim.processor;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The table itself, checked as a table — every byte value used exactly once, every operand size
 * exactly what {@code design/processor.md} §3 states.
 */
class OpcodeTest {

    @Test
    void everyOpcodeByteIsDistinct() {
        Set<Integer> codes = new HashSet<>();
        for (Opcode opcode : Opcode.values()) {
            assertTrue(codes.add(opcode.code()), opcode + " reuses a byte another opcode already claims");
        }
    }

    @Test
    void everyOpcodeRoundTripsThroughItsOwnCode() {
        for (Opcode opcode : Opcode.values()) {
            assertEquals(opcode, Opcode.byCode(opcode.code()).orElseThrow());
        }
    }

    @Test
    void unclaimedBytesDecodeToNothing() {
        assertTrue(Opcode.byCode(0x18).isEmpty());
        assertTrue(Opcode.byCode(0x80).isEmpty());
        assertTrue(Opcode.byCode(0xFE).isEmpty());
    }

    @Test
    void immediateAndMemoryFormsAreDisambiguatedByTheHash() {
        assertEquals(Opcode.LDA_IMM, Opcode.byMnemonic("LDA", true).orElseThrow());
        assertEquals(Opcode.LDA_MEM, Opcode.byMnemonic("LDA", false).orElseThrow());
        assertEquals(Opcode.ADD_IMM, Opcode.byMnemonic("ADD", true).orElseThrow());
        assertEquals(Opcode.ADD_MEM, Opcode.byMnemonic("ADD", false).orElseThrow());
        assertEquals(Opcode.SUB_IMM, Opcode.byMnemonic("SUB", true).orElseThrow());
        assertEquals(Opcode.SUB_MEM, Opcode.byMnemonic("SUB", false).orElseThrow());
    }

    @Test
    void everyMnemonicHasAnOperandByteCountOfZeroOrOne() {
        for (Opcode opcode : Opcode.values()) {
            assertTrue(opcode.operandBytes() == 0 || opcode.operandBytes() == 1,
                    opcode + " has an operand wider than this design allows");
        }
    }
}
