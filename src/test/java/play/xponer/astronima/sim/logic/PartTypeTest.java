package play.xponer.astronima.sim.logic;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The parts that mount in the wire layer: where their pads are, and what they put out.
 *
 * <p>These replaced blocks, and the blocks' truth tables were already covered by {@link GateTest}.
 * What is new — and what nothing else in the build can see — is the <em>geometry</em>: a pad in
 * the wrong place is a component that cannot be wired, and two pads in the wrong places are a
 * short circuit that looks like a working circuit.
 */
class PartTypeTest {

    private static final boolean T = true;
    private static final boolean F = false;

    /**
     * <strong>Two pads are never neighbours, and this is not tidiness.</strong>
     *
     * <p>Wire connects by pixel adjacency — that is the whole reason a part needed no new
     * connection rule. So two pads one pixel apart are two conductors touching bare metal, and a
     * player landing a run on each would have shorted them together with nothing to see. Two
     * pixels apart is the closest a pair may sit.
     */
    @Test
    void noTwoPadsAreAdjacent() {
        for (PartType type : PartType.values()) {
            List<PartType.Pad> pads = type.pads();
            for (int i = 0; i < pads.size(); i++) {
                for (int j = i + 1; j < pads.size(); j++) {
                    int du = Math.abs(pads.get(i).u() - pads.get(j).u());
                    int dv = Math.abs(pads.get(i).v() - pads.get(j).v());
                    assertTrue(Math.max(du, dv) >= 2,
                            type + " has " + pads.get(i).label() + " and " + pads.get(j).label()
                                    + " touching - two runs landing on them would short");
                }
            }
        }
    }

    /** A pad outside the housing is a connection point floating off the component. */
    @Test
    void everyPadIsOnItsOwnPart() {
        for (PartType type : PartType.values()) {
            for (PartType.Pad pad : type.pads()) {
                assertTrue(pad.u() >= 0 && pad.u() < type.width()
                                && pad.v() >= 0 && pad.v() < type.height(),
                        type + "'s pad " + pad.label() + " is off the housing");
            }
        }
    }

    /**
     * A part is either a source or a bridge; anything else cannot be part of a circuit.
     *
     * <p>A fuse drives nothing on purpose — it has no opinion about the circuit, it merely joins
     * its two ends while it is intact. That is a different verb, so it gets a different clause
     * rather than an exemption: what is forbidden is a part that neither drives nor conducts,
     * because such a thing is a decoration with pads on it.
     */
    @Test
    void everyPartEitherDrivesSomethingOrJoinsTwoThings() {
        for (PartType type : PartType.values()) {
            if (type.isBridge()) {
                assertTrue(type.outputs().isEmpty(),
                        type + " both drives and bridges, which is two components in one housing");
                assertEquals(2, type.pads().size(),
                        type + " is a bridge and must have exactly two ends to join");
                continue;
            }
            assertFalse(type.outputs().isEmpty(),
                    type + " neither drives anything nor joins anything - it cannot be wired into"
                            + " a circuit at all");
        }
    }

    /**
     * <strong>The breaker is the one part a hand and the world can both set.</strong>
     *
     * <p>Operable <em>and</em> a bridge, which no other part is, and that overlap is the component:
     * the thing that protects a circuit is the thing you throw to work on one. If it ever stops
     * being both it has become either a fuse or a switch, and one of those already exists.
     */
    @Test
    void aBreakerIsBothThrownAndTripped() {
        assertTrue(PartType.BREAKER.isBridge(), "a breaker that does not conduct protects nothing");
        assertTrue(PartType.BREAKER.isOperable(),
                "a breaker that cannot be thrown is a fuse with extra steps");
        assertTrue(PartType.FUSE.isBridge(),
                "the two protections are the same component electrically - both are a length of"
                        + " conductor with a condition on it, and both take their rating from the"
                        + " run they are spliced into rather than from a number of their own");
        for (PartType type : PartType.values()) {
            if (type != PartType.BREAKER) {
                assertFalse(type.isBridge() && type.isOperable(),
                        type + " is now both thrown and tripped, so it is a second breaker");
            }
        }
    }

    /**
     * <strong>One input, on a single-input gate.</strong>
     *
     * <p>An inverter with two input pads of which only one is read is a trap: both look
     * connectable, and the wrong one fails silently. A scenario caught its own author doing
     * exactly that with the block version, and the fix was to stop publishing the second stud.
     */
    @Test
    void anInverterHasExactlyOneInput() {
        assertEquals(1, PartType.GATE_NOT.inputs().size());
        for (PartType type : PartType.values()) {
            if (type.isGate() && !type.gate().isSingleInput()) {
                assertEquals(2, type.inputs().size(), type + " should read two lines");
            }
        }
    }

    /**
     * <strong>Every part can be asked what it is doing, without exception.</strong>
     *
     * <p>Written after a crash. {@code evaluate} ended in a {@code default} branch that reached for
     * the part's gate, so the first part added without one — the fuse — took the server down the
     * moment the ticker looked at it. A default branch over an enum is a promise that every future
     * member behaves like the ones that existed when it was written, and this is the guard that
     * refuses to make it.
     */
    @Test
    void everyPartCanBeEvaluated() {
        for (PartType type : PartType.values()) {
            for (boolean held : new boolean[] {false, true}) {
                int bits = type.evaluate(new boolean[] {T, F, T, F}, held, Circuit.empty(), 0L);
                assertTrue(bits >= 0, type + " answered " + bits);
                assertTrue(bits < (1 << Math.max(1, type.outputs().size())),
                        type + " drove a pad it does not have");
            }
        }
    }

    /** Ids are what recipes, JEI pages and language keys are hung on; two the same loses one. */
    @Test
    void everyPartHasItsOwnId() {
        Set<String> seen = new HashSet<>();
        for (PartType type : PartType.values()) {
            assertTrue(seen.add(type.id()), "two parts answer to " + type.id());
            assertFalse(type.id().isBlank());
        }
    }

    /**
     * <strong>The ids are the ones the blocks had.</strong>
     *
     * <p>Deliberately asserted rather than left to the enum's own names. These parts replace
     * blocks that already had recipes, JEI pages, advancements and language entries, and a rename
     * would have orphaned every one of them silently — including whatever a player already had in
     * a chest.
     */
    @Test
    void thePartsKeepTheIdsTheirBlocksHad() {
        assertEquals("gate_and", PartType.GATE_AND.id());
        assertEquals("gate_not", PartType.GATE_NOT.id());
        assertEquals("signal_switch", PartType.SWITCH.id());
        assertEquals("signal_button", PartType.BUTTON.id());
        assertEquals("circuit_plate", PartType.PLATE.id());
    }

    // ---- what they compute --------------------------------------------------------

    /** Every gate part answers exactly as the gate it is named for. */
    @Test
    void aGatePartAgreesWithItsOwnTruthTable() {
        for (PartType type : PartType.values()) {
            if (!type.isGate()) {
                continue;
            }
            for (boolean a : new boolean[] {F, T}) {
                for (boolean b : new boolean[] {F, T}) {
                    boolean[] inputs = type.gate().isSingleInput()
                            ? new boolean[] {a} : new boolean[] {a, b};
                    int bits = type.evaluate(inputs, false, Circuit.empty(), 0L);
                    assertEquals(type.gate().apply(a, b), (bits & 1) != 0,
                            type + " disagrees with itself at " + a + "," + b);
                }
            }
        }
    }

    /** A switch and a button drive exactly while they are held, and never otherwise. */
    @Test
    void aHandControlDrivesWhileItIsHeld() {
        for (PartType type : List.of(PartType.SWITCH, PartType.BUTTON)) {
            assertEquals(0, type.evaluate(new boolean[0], false, Circuit.empty(), 0L));
            assertEquals(1, type.evaluate(new boolean[0], true, Circuit.empty(), 0L));
        }
    }

    /**
     * <em>"The plate drives W and nothing else."</em>
     *
     * <p>A plate has four outputs and one bit each, and the thing that can go wrong is the
     * <em>order</em>: a circuit whose second output is live must light the second pad, not the
     * first. That is invisible in play until somebody wires the wrong pad and blames the wiring.
     */
    @Test
    void aPlateLightsTheOutputTheCircuitNamed() {
        Circuit onlyY = Circuit.empty().withOutput(2, Circuit.Source.fromInput(0));
        int bits = PartType.PLATE.evaluate(new boolean[] {T, F, F, F}, false, onlyY, 0L);
        assertEquals(1 << 2, bits, "the plate lit the wrong output pad");
        assertEquals(0, PartType.PLATE.evaluate(new boolean[] {F, F, F, F}, false, onlyY, 0L));
    }

    /**
     * A plate deliberately exposes <strong>fewer</strong> pads than a circuit can hold: four,
     * strictly, so the physical part never promises a pin nothing can reach. The macro plate is
     * the one sized to the circuit's full five-pin capacity — see below.
     */
    @Test
    void aPlateHasExactlyFourPads() {
        assertEquals(4, PartType.PLATE.inputs().size());
        assertEquals(4, PartType.PLATE.outputs().size());
    }

    /**
     * The macro plate is the part that actually uses the circuit's full width: five in, five out,
     * matching {@link Circuit#INPUTS}/{@link Circuit#OUTPUTS} exactly rather than leaving a pin the
     * model can compute but no pad can ever reach.
     */
    @Test
    void aMacroPlateHasAPadForEveryPinItsCircuitHas() {
        assertEquals(Circuit.INPUTS, PartType.MACRO_PLATE.inputs().size());
        assertEquals(Circuit.OUTPUTS, PartType.MACRO_PLATE.outputs().size());
    }
}
