package play.xponer.astronima.sim.processor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code design/processor.md} §5.3 / §8: {@code WirePart.machine} is {@link Machine#pack()}'s own
 * output, so a save/reload round trip is really a {@code pack}/{@link Machine#unpack} round trip —
 * checked here Minecraft-free, where a mismatch is a one-line stack trace instead of a gametest
 * failure three refreshes later.
 */
class MachinePackingTest {

    @Test
    void aFreshMachinePacksToExactlyPackedWordsLongs() {
        assertEquals(Machine.PACKED_WORDS, new Machine().pack().size());
    }

    @Test
    void unpackingAFreshPackIsAFreshMachine() {
        Machine restored = Machine.unpack(new Machine().pack());
        assertEquals(0, restored.a());
        assertEquals(0, restored.pc());
        assertFalse(restored.zero());
        assertFalse(restored.carry());
        assertFalse(restored.halted());
        assertEquals(0, restored.outPort(0));
        assertEquals(0, restored.outPort(1));
    }

    @Test
    void everyByteOfMemorySurvivesAPackUnpackRoundTrip() {
        byte[] program = new byte[Machine.MEMORY_SIZE];
        for (int i = 0; i < program.length; i++) {
            program[i] = (byte) (i * 37); // an arbitrary, non-repeating pattern
        }
        Machine original = Machine.loaded(program);
        Machine restored = Machine.unpack(original.pack());
        for (int i = 0; i < Machine.MEMORY_SIZE; i++) {
            assertEquals(original.memoryAt(i), restored.memoryAt(i), "byte " + i + " did not survive");
        }
    }

    @Test
    void everyRegisterFlagAndPortSurvivesTheRoundTrip() {
        Machine ran = Machine.loaded(new byte[] {
                (byte) Opcode.LDA_IMM.code(), (byte) 0xFE,
                (byte) Opcode.ADD_IMM.code(), (byte) 0x03, // carries: A=1, C=1, Z=0
                (byte) Opcode.OUT.code(), 0,
                (byte) Opcode.OUT.code(), 1,
                (byte) Opcode.STROBE.code(),
        }).run(20, 0).machine();

        Machine restored = Machine.unpack(ran.pack());
        assertEquals(ran.a(), restored.a());
        assertEquals(ran.pc(), restored.pc());
        assertEquals(ran.zero(), restored.zero());
        assertEquals(ran.carry(), restored.carry());
        assertEquals(ran.haltCause(), restored.haltCause());
        assertEquals(ran.outPort(0), restored.outPort(0));
        assertEquals(ran.outPort(1), restored.outPort(1));
    }

    @Test
    void aHaltedMachineStaysHaltedAcrossTheRoundTrip() {
        Machine halted = Machine.loaded(new byte[] {(byte) Opcode.HLT.code()}).run(10, 0).machine();
        Machine restored = Machine.unpack(halted.pack());
        assertTrue(restored.halted());
        assertEquals(Machine.HaltCause.INSTRUCTION_HLT, restored.haltCause());
    }

    /** design/processor.md §5.3's own "malformed reads as blank rather than throwing." */
    @Test
    void aWrongSizedListUnpacksAsAFreshMachineRatherThanThrowing() {
        Machine restored = Machine.unpack(List.of(1L, 2L, 3L));
        assertEquals(0, restored.a());
        assertFalse(restored.halted());
    }

    @Test
    void anEmptyListUnpacksAsAFreshMachine() {
        Machine restored = Machine.unpack(List.of());
        assertEquals(0, restored.a());
        assertFalse(restored.halted());
    }
}
