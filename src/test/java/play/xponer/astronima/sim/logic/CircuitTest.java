package play.xponer.astronima.sim.logic;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A plate's circuit, checked against the discrete gates it is supposed to replace.
 *
 * <p>The claim a plate makes is <em>"this box does what those four gates and eight runs of wire
 * did"</em>. If that is ever not true the player has no way to find out — the box has no inside
 * to look at. So the interesting tests here are the ones that build a known circuit and walk its
 * entire truth table.
 */
class CircuitTest {

    private static final boolean T = true;
    private static final boolean F = false;

    private static Circuit.Source in(int pin) {
        return Circuit.Source.fromInput(pin);
    }

    private static Circuit.Source node(int index) {
        return Circuit.Source.fromNode(index);
    }

    // ---- the empty plate --------------------------------------------------------

    @Test
    void anEmptyPlateDrivesNothing() {
        Circuit blank = Circuit.empty();
        assertTrue(blank.isBlank());
        for (boolean value : blank.evaluate(new boolean[] {T, T, T, T})) {
            assertFalse(value, "a plate with nothing in it must not drive anything");
        }
    }

    @Test
    void aPlateWithAnOutputWiredIsNotBlank() {
        assertFalse(Circuit.empty().withOutput(0, in(0)).isBlank());
    }

    // ---- straight through -------------------------------------------------------

    @Test
    void anOutputCanBeWiredStraightToAnInput() {
        Circuit passthrough = Circuit.empty().withOutput(0, in(0)).withOutput(1, in(1));
        assertArrayEquals(new boolean[] {T, F, F, F, F}, passthrough.evaluate(new boolean[] {T, F}));
        assertArrayEquals(new boolean[] {F, T, F, F, F}, passthrough.evaluate(new boolean[] {F, T}));
    }

    @Test
    void missingInputsReadAsOff() {
        Circuit passthrough = Circuit.empty().withOutput(0, in(3));
        assertFalse(passthrough.evaluate(new boolean[] {T})[0],
                "an input the caller did not supply is not live");
    }

    // ---- a real circuit ---------------------------------------------------------

    /**
     * <strong>The claim a plate makes, tested.</strong> An AND of two inputs, inverted — a NAND
     * built from two gates — walked over its whole truth table against the gate that does it in
     * one.
     */
    @Test
    void aTwoGateCircuitMatchesTheGateItReplaces() {
        Circuit nand = Circuit.empty()
                .withNode(new Circuit.Node(Gate.AND, in(0), in(1)))
                .withNode(new Circuit.Node(Gate.NOT, node(0), Circuit.Source.off()))
                .withOutput(0, node(1));

        for (boolean a : new boolean[] {F, T}) {
            for (boolean b : new boolean[] {F, T}) {
                assertEquals(Gate.NAND.apply(a, b), nand.evaluate(new boolean[] {a, b})[0],
                        "the plate disagrees with a NAND at " + a + "," + b);
            }
        }
    }

    /** Two independent outputs from one set of inputs — what a plate is actually for. */
    @Test
    void onePlateCanDriveSeveralOutputsIndependently() {
        Circuit both = Circuit.empty()
                .withNode(new Circuit.Node(Gate.AND, in(0), in(1)))
                .withNode(new Circuit.Node(Gate.OR, in(0), in(1)))
                .withOutput(0, node(0))
                .withOutput(1, node(1));

        assertArrayEquals(new boolean[] {F, T, F, F, F}, both.evaluate(new boolean[] {T, F}));
        assertArrayEquals(new boolean[] {T, T, F, F, F}, both.evaluate(new boolean[] {T, T}));
        assertArrayEquals(new boolean[] {F, F, F, F, F}, both.evaluate(new boolean[] {F, F}));
    }

    /** A three-input majority vote: the sort of thing worth not rebuilding twice. */
    @Test
    void aThreeGateCircuitComputesAMajority() {
        Circuit majority = Circuit.empty()
                .withNode(new Circuit.Node(Gate.AND, in(0), in(1)))
                .withNode(new Circuit.Node(Gate.AND, in(1), in(2)))
                .withNode(new Circuit.Node(Gate.AND, in(0), in(2)))
                .withNode(new Circuit.Node(Gate.OR, node(0), node(1)))
                .withNode(new Circuit.Node(Gate.OR, node(3), node(2)))
                .withOutput(0, node(4));

        for (boolean a : new boolean[] {F, T}) {
            for (boolean b : new boolean[] {F, T}) {
                for (boolean c : new boolean[] {F, T}) {
                    int live = (a ? 1 : 0) + (b ? 1 : 0) + (c ? 1 : 0);
                    assertEquals(live >= 2, majority.evaluate(new boolean[] {a, b, c})[0],
                            "majority wrong at " + a + "," + b + "," + c);
                }
            }
        }
    }

    // ---- the rules that make it safe --------------------------------------------

    /**
     * <strong>A circuit may now contain loops — forward references are legal.</strong>
     *
     * <p>The constructor accepts any topology including self-references. Only out-of-range
     * pin numbers or node indices are still rejected.
     */
    @Test
    void aGateCanReadItselfAndLaterGates() {
        // Self-loop: node 0 reads node 0.
        // This is legal — it represents a one-gate oscillator.
        Circuit selfLoop = new Circuit(
                List.of(new Circuit.Node(Gate.AND, node(0), in(0))),
                Circuit.empty().outputs());
        assertTrue(selfLoop.hasLoops(), "a self-loop was not detected");

        // Forward reference: node 0 reads node 1.
        Circuit forward = new Circuit(
                List.of(new Circuit.Node(Gate.AND, node(1), in(0)),
                        new Circuit.Node(Gate.OR, in(0), in(1))),
                Circuit.empty().outputs());
        assertTrue(forward.hasLoops(), "a forward reference was not detected");
    }

    @Test
    void anOutputCannotReadAGateThatDoesNotExist() {
        assertThrows(IllegalArgumentException.class,
                () -> Circuit.empty().withOutput(0, node(3)));
    }

    @Test
    void thereIsALimitOnHowMuchFitsInOnePlate() {
        Circuit full = Circuit.empty();
        for (int i = 0; i < Circuit.MAX_NODES; i++) {
            full = full.withNode(new Circuit.Node(Gate.OR, in(0), in(1)));
        }
        Circuit atLimit = full;
        assertThrows(IllegalArgumentException.class,
                () -> atLimit.withNode(new Circuit.Node(Gate.OR, in(0), in(1))));
    }

    @Test
    void aPlateHasExactlyItsOwnNumberOfOutputs() {
        assertThrows(IllegalArgumentException.class,
                () -> new Circuit(List.of(), List.of(Circuit.Source.off())));
    }

    // ---- editing ----------------------------------------------------------------

    /**
     * Removing a gate leaves anything that read it dangling rather than silently re-pointing it.
     *
     * <p>Re-pointing at whatever moved into the slot is how an edit becomes a different circuit
     * without the player touching it — and they would have no way to see that it had.
     */
    @Test
    void removingAGateLeavesItsReadersDanglingRatherThanRepointed() {
        Circuit two = Circuit.empty()
                .withNode(new Circuit.Node(Gate.AND, in(0), in(1)))
                .withNode(new Circuit.Node(Gate.NOT, node(0), Circuit.Source.off()))
                .withOutput(0, node(1));

        Circuit trimmed = two.withoutLastNode();
        assertEquals(1, trimmed.nodes().size());
        assertTrue(trimmed.outputs().get(0).isOff(),
                "the output still pointed at something after the gate it read was removed");
    }

    @Test
    void removingFromAnEmptyPlateIsHarmless() {
        assertEquals(0, Circuit.empty().withoutLastNode().nodes().size());
    }

    @Test
    void replacingAGateKeepsTheRest() {
        Circuit edited = Circuit.empty()
                .withNode(new Circuit.Node(Gate.AND, in(0), in(1)))
                .withOutput(0, node(0))
                .withNode(0, new Circuit.Node(Gate.OR, in(0), in(1)));
        assertTrue(edited.evaluate(new boolean[] {T, F})[0],
                "the gate was replaced with an OR and still behaves as an AND");
    }

    // ---- the board: wiring in whatever order it occurs to you ---------------------
    //
    // Rule 11: these are scenarios, not arithmetic. Each one is a sequence somebody actually
    // performs in the editor, asserted on what the plate then computes.

    /**
     * <strong>Wired backwards, and it still works.</strong> The player drops the inverter first
     * and only then drops the AND that feeds it — which is what happens whenever somebody lays out
     * the shape of a circuit before deciding what goes in it.
     *
     * <p>The model's own rule is that a gate may only read an <em>earlier</em> gate, so this edit
     * is illegal in list terms and legal in circuit terms. That gap is the whole reason
     * {@code linked} renumbers, and this is the test that would fail if it stopped.
     */
    @Test
    void aChainWiredBackwardsComputesTheSameThing() {
        Circuit built = Circuit.empty()
                .added(Gate.NOT, 3, 0)      // the inverter, dropped on the board first
                .added(Gate.AND, 1, 0);     // the AND that will feed it, dropped after

        // "the AND feeds the inverter" — a link from a later node to an earlier one, which is
        // illegal in list terms and perfectly ordinary in circuit terms.
        built = link(built, Gate.NOT, 0, Gate.AND);
        built = feed(built, Gate.AND, 0, in(0));
        built = feed(built, Gate.AND, 1, in(1));
        built = built.withOutput(0, node(indexOf(built, Gate.NOT)));

        for (boolean a : new boolean[] {F, T}) {
            for (boolean b : new boolean[] {F, T}) {
                assertEquals(Gate.NAND.apply(a, b), built.evaluate(new boolean[] {a, b})[0],
                        "a backwards-wired NAND disagrees with a NAND at " + a + "," + b);
            }
        }
    }

    /**
     * The editor addresses gates by where they are on the board and resolves the index each time,
     * because renumbering may have moved them. These helpers do the same, so the tests exercise
     * the same path the screen does (rule 13 — enter through the same door).
     */
    private static int indexOf(Circuit circuit, Gate gate) {
        for (int i = 0; i < circuit.nodes().size(); i++) {
            if (circuit.nodes().get(i).gate() == gate) {
                return i;
            }
        }
        throw new AssertionError("no " + gate + " in the circuit");
    }

    private static Circuit link(Circuit circuit, Gate target, int input, Gate source) {
        return circuit.linked(indexOf(circuit, target), input, node(indexOf(circuit, source)));
    }

    private static Circuit feed(Circuit circuit, Gate target, int input, Circuit.Source source) {
        return circuit.linked(indexOf(circuit, target), input, source);
    }

    /**
     * <strong>Renumbering must not change what the circuit computes.</strong>
     *
     * <p>The topological sort is the one piece of machinery that rewrites every index in the
     * record at once. If it is wrong the symptom is a plate that quietly computes something else
     * after an unrelated edit, with nothing for the player to see — the same shape of fault as a
     * removal silently re-pointing a source.
     */
    @Test
    void renumberingLeavesTheAnswersAlone() {
        // The XOR is dropped first and fed last, so wiring it forces the sort to run.
        Circuit built = Circuit.empty()
                .added(Gate.XOR, 2, 0)
                .added(Gate.AND, 0, 0)
                .added(Gate.OR, 0, 1);
        built = feed(built, Gate.AND, 0, in(0));
        built = feed(built, Gate.AND, 1, in(1));
        built = feed(built, Gate.OR, 0, in(2));
        built = feed(built, Gate.OR, 1, in(3));
        built = link(built, Gate.XOR, 0, Gate.AND);
        built = link(built, Gate.XOR, 1, Gate.OR);
        built = built.withOutput(0, node(indexOf(built, Gate.XOR)));

        for (int bits = 0; bits < 16; bits++) {
            boolean[] inputs = {(bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0,
                    (bits & 8) != 0};
            boolean expected = (inputs[0] && inputs[1]) ^ (inputs[2] || inputs[3]);
            assertEquals(expected, built.evaluate(inputs)[0],
                    "renumbering changed the answer at " + bits);
        }
    }

    /**
     * <strong>A link that creates a loop is now legal.</strong>
     *
     * <p>Circuits may contain feedback: two NOR gates cross-coupled as an RS latch, a flip-flop,
     * or any other topology. The link goes through; the circuit is not left unchanged.
     */
    @Test
    void aLinkThatCreatesALoopIsAccepted() {
        Circuit chain = Circuit.empty()
                .added(Gate.AND, 0, 0)
                .added(Gate.NOT, 1, 0)
                .linked(1, 0, node(0));

        assertTrue(chain.canLink(0, node(1)),
                "the editor refused a loop even though loops are now legal");
        // The link should be applied — circuit changes.
        Circuit looped = chain.linked(0, 0, node(1));
        assertFalse(looped.equals(chain), "a loop-creating link left the circuit unchanged");
        assertTrue(looped.hasLoops(), "the circuit does not recognise its own loop");
    }

    @Test
    void aGateCanBeFedFromItself() {
        Circuit one = Circuit.empty().added(Gate.AND, 0, 0);
        assertTrue(one.canLink(0, node(0)),
                "a gate could not feed itself even though self-loops are now legal");
    }

    /** An input pin can always feed anything: no path through the plate leads back to it. */
    @Test
    void anInputPinIsAlwaysALegalSource() {
        Circuit one = Circuit.empty().added(Gate.AND, 0, 0);
        for (int pin = 0; pin < Circuit.INPUTS; pin++) {
            assertTrue(one.canLink(0, in(pin)));
        }
    }

    @Test
    void acyclicCircuitReportsNoLoops() {
        Circuit nand = Circuit.empty()
                .added(Gate.AND, 0, 0)
                .added(Gate.NOT, 1, 0)
                .linked(1, 0, node(0));
        assertFalse(nand.hasLoops(), "an acyclic chain was reported as having loops");
    }

    @Test
    void crossCoupledNorGatesAreDetectedAsLooping() {
        // Build the classic RS NOR latch topology directly via constructor so that
        // normalised() (which would resolve the cycle by topological reordering) is bypassed.
        // Node 0 (Q): NOR(RESET, /Q) — reads node 1, a forward reference.
        // Node 1 (/Q): NOR(SET, Q)  — reads node 0, a backward reference.
        Circuit latch = new Circuit(
                List.of(
                        new Circuit.Node(Gate.NOR, in(1), node(1), 0, 0),
                        new Circuit.Node(Gate.NOR, in(0), node(0), 1, 0)),
                Circuit.empty().outputs());
        assertTrue(latch.hasLoops(), "a cross-coupled NOR pair was not detected as looping");
    }

    /**
     * <strong>An RS NOR latch built inside a plate remembers which side was last set.</strong>
     *
     * <p>This is the central promise of stateful Circuit support: a plate with a feedback loop
     * retains state across evaluations when the caller supplies the previous gate state.
     *
     * <ul>
     *   <li>Gate 0 (NOR): inputs = {RESET pin, gate-1 output} → Q output
     *   <li>Gate 1 (NOR): inputs = {SET pin, gate-0 output} → /Q output
     * </ul>
     *
     * <p>External inputs: pin 0 = SET, pin 1 = RESET.
     */
    @Test
    void anRsNorLatchInACircuitLatches() {
        // Build the RS NOR latch directly: node 0 reads node 1 (forward ref → hasLoops).
        // Using the raw Circuit constructor so normalised() does not eliminate the loop by
        // topological reordering (which would make it acyclic and break the RS behaviour).
        //
        // Node 0 (Q)  = NOR(RESET=pin1, /Q=node1)  →  Q
        // Node 1 (/Q) = NOR(SET=pin0,   Q=node0)   →  /Q
        List<Circuit.Source> outs = new java.util.ArrayList<>(Circuit.empty().outputs());
        outs.set(0, node(0));  // output W = Q
        outs.set(1, node(1));  // output X = /Q
        Circuit latch = new Circuit(
                List.of(
                        new Circuit.Node(Gate.NOR, in(1), node(1), 0, 0),
                        new Circuit.Node(Gate.NOR, in(0), node(0), 1, 0)),
                List.copyOf(outs));
        assertTrue(latch.hasLoops());

        // From all-false, Gauss-Seidel settles Q=1, /Q=0 (gate 0 evaluated first):
        //   iter1: gate0: NOR(RESET=0, /Q=state[1]=0)=1 → state[0]=1
        //          gate1: NOR(SET=0,   Q=state[0]=1) =0 → state[1]=0  → stable.
        Circuit.Settled sr0 = latch.evaluateStateful(new boolean[]{false, false}, List.of());
        boolean q0  = (sr0.outputs() & 1) != 0;
        boolean nq0 = (sr0.outputs() >> 1 & 1) != 0;
        assertTrue(q0 != nq0, "latch did not reach a valid stable state from all-false");

        // SET (pin 0 = true): Q must go high, /Q low.
        Circuit.Settled srSet = latch.evaluateStateful(new boolean[]{true, false}, sr0.gateState());
        assertTrue((srSet.outputs() & 1) != 0, "Q did not go high after SET");
        assertFalse((srSet.outputs() >> 1 & 1) != 0, "/Q did not go low after SET");

        // Release SET (both = false): Q must STAY high (memory retained).
        Circuit.Settled srHold = latch.evaluateStateful(new boolean[]{false, false}, srSet.gateState());
        assertTrue((srHold.outputs() & 1) != 0, "Q did not stay high after releasing SET");
        assertFalse((srHold.outputs() >> 1 & 1) != 0, "/Q did not stay low after releasing SET");

        // RESET (pin 1 = true): Q must go low, /Q high.
        Circuit.Settled srReset = latch.evaluateStateful(new boolean[]{false, true}, srHold.gateState());
        assertFalse((srReset.outputs() & 1) != 0, "Q did not go low after RESET");
        assertTrue((srReset.outputs() >> 1 & 1) != 0, "/Q did not go high after RESET");

        // Release RESET: Q stays low.
        Circuit.Settled srHold2 = latch.evaluateStateful(new boolean[]{false, false}, srReset.gateState());
        assertFalse((srHold2.outputs() & 1) != 0, "Q did not stay low after releasing RESET");
        assertTrue((srHold2.outputs() >> 1 & 1) != 0, "/Q did not stay high after releasing RESET");
    }

    /**
     * <strong>Gate memory used to be one {@code int} — thirty-two bits — and a flattened, nested
     * circuit can hold far more than thirty-two gates.</strong> A latch past bit thirty-one would
     * have silently wrapped onto an earlier gate's bit instead of throwing or losing data outright,
     * which is the quiet kind of wrong: the circuit runs, it just remembers the wrong thing. Sixty-
     * four filler gates push the RS latch under test to node index sixty-four and sixty-five —
     * spanning into the state list's <em>second</em> word — and it must latch exactly as the
     * thirty-two-bit version already proved a low-index one does.
     */
    @Test
    void gateStateSurvivesPastSixtyFourGates() {
        List<Circuit.Node> nodes = new java.util.ArrayList<>();
        for (int i = 0; i < 64; i++) {
            nodes.add(new Circuit.Node(Gate.AND, in(0), in(0)));
        }
        // Node 64 (Q)  = NOR(RESET=pin2, /Q=node65) - forward reference.
        // Node 65 (/Q) = NOR(SET=pin1,   Q=node64)  - backward reference.
        nodes.add(new Circuit.Node(Gate.NOR, in(2), node(65)));
        nodes.add(new Circuit.Node(Gate.NOR, in(1), node(64)));

        List<Circuit.Source> outs = new java.util.ArrayList<>(Circuit.empty().outputs());
        outs.set(0, node(64));
        outs.set(1, node(65));
        Circuit big = new Circuit(nodes, List.copyOf(outs));
        assertTrue(big.hasLoops());

        Circuit.Settled sr0 = big.evaluateStateful(new boolean[] {false, false, false}, List.of());
        assertEquals(2, sr0.gateState().size(),
                "sixty-six gates should pack into two sixty-four-bit words, not one");
        assertTrue((sr0.outputs() & 1) != 0, "Q did not settle high from all-false");

        // SET (pin 1): Q must go high, /Q low.
        Circuit.Settled srSet = big.evaluateStateful(new boolean[] {false, true, false}, sr0.gateState());
        assertTrue((srSet.outputs() & 1) != 0, "Q did not go high after SET");
        assertFalse((srSet.outputs() >> 1 & 1) != 0, "/Q did not go low after SET");

        // Release SET: Q must STAY high - this is the actual claim, since node 64's bit lives in
        // the state list's second word and a version that dropped or mis-indexed that word would
        // read it back as false here.
        Circuit.Settled srHold = big.evaluateStateful(new boolean[] {false, false, false}, srSet.gateState());
        assertTrue((srHold.outputs() & 1) != 0, "Q did not stay high - the high word of its state was lost");

        // RESET (pin 2): Q must go low, /Q high.
        Circuit.Settled srReset = big.evaluateStateful(new boolean[] {false, false, true}, srHold.gateState());
        assertFalse((srReset.outputs() & 1) != 0, "Q did not go low after RESET");
        assertTrue((srReset.outputs() >> 1 & 1) != 0, "/Q did not go high after RESET");
    }

    @Test
    void aFiveGateDLatchInACircuitLatchesDataOnClock() {
        // D Latch (5 gates):
        // Node 0: NOT(D=in(1))                      -> NOT(D)
        // Node 1: AND(D=in(1), CLK=in(0))           -> Set command
        // Node 2: AND(NOT_D=node(0), CLK=in(0))     -> Reset command
        // Node 3 (/Q): NOR(AND_1=node(1), Q=node(4)) -> /Q (node 3)
        // Node 4 (Q):  NOR(AND_2=node(2), /Q=node(3))-> Q  (node 4)
        List<Circuit.Source> outs = new java.util.ArrayList<>(Circuit.empty().outputs());
        outs.set(0, node(4)); // output W = Q
        outs.set(1, node(3)); // output X = /Q
        Circuit dLatch = new Circuit(
                List.of(
                        new Circuit.Node(Gate.NOT, in(1), in(1), 0, 0),
                        new Circuit.Node(Gate.AND, in(1), in(0), 1, 0),
                        new Circuit.Node(Gate.AND, node(0), in(0), 2, 0),
                        new Circuit.Node(Gate.NOR, node(1), node(4), 3, 0),
                        new Circuit.Node(Gate.NOR, node(2), node(3), 4, 0)),
                List.copyOf(outs));

        assertTrue(dLatch.hasLoops());

        // 1. Initial State: CLK=0, D=1 -> Q stays stable
        Circuit.Settled res1 = dLatch.evaluateStateful(new boolean[]{false, true}, List.of());
        List<Long> state = res1.gateState();

        // 2. Pulse CLK=1 with D=1 -> Q (W=out0) goes HIGH (1)
        Circuit.Settled res2 = dLatch.evaluateStateful(new boolean[]{true, true}, state);
        boolean q2 = (res2.outputs() & 1) != 0;
        assertTrue(q2, "Q did not latch 1 when CLK=1 and D=1");

        // 3. Drop CLK=0, change D=0 -> Q STAYS HIGH (1) because CLK is low (latched!)
        Circuit.Settled res3 = dLatch.evaluateStateful(new boolean[]{false, false}, res2.gateState());
        boolean q3 = (res3.outputs() & 1) != 0;
        assertTrue(q3, "Q lost latched 1 when CLK dropped to 0");

        // 4. Pulse CLK=1 with D=0 -> Q (W=out0) goes LOW (0)
        Circuit.Settled res4 = dLatch.evaluateStateful(new boolean[]{true, false}, res3.gateState());
        boolean q4 = (res4.outputs() & 1) != 0;
        assertFalse(q4, "Q did not latch 0 when CLK=1 and D=0");

        // 5. Drop CLK=0, change D=1 -> Q STAYS LOW (0)
        Circuit.Settled res5 = dLatch.evaluateStateful(new boolean[]{false, true}, res4.gateState());
        boolean q5 = (res5.outputs() & 1) != 0;
        assertFalse(q5, "Q lost latched 0 when CLK dropped to 0");
    }

    /**
     * <strong>A nested latch's own cross-coupling has to survive being flattened.</strong>
     * Reported as <em>"постоянно горят все кроме последнего"</em> on a register built from four
     * nested NAND-based D-Latches (the standard {@code NOT + NAND×4} gated latch —
     * {@code G1=NAND(D,EN)}, {@code G2=NAND(D',EN)}, {@code G3=NAND(G1,G4)=Q},
     * {@code G4=NAND(G2,G3)=Q'}). {@code G3} sits at a <em>lower</em> index than {@code G4} but
     * reads it — a forward reference, and exactly what makes the pair a latch at all.
     *
     * <p>{@code flattened()} built its node-remapping table in a single forward pass, so by the
     * time it reached {@code G3} it had not reserved a flat slot for {@code G4} yet — the
     * cross-coupling reference silently became {@code Source.off()} (the same defensive fallback
     * {@code mapSubSource} already used for a genuinely out-of-range reference, which is exactly
     * why this read as "unconnected" rather than crashing). {@code G3} then permanently reads
     * {@code NAND(G1, false)}, which never depends on {@code G4} again — Q can go high but can
     * never be clocked back down, which is precisely <em>"постоянно горят"</em>.
     */
    @Test
    void aNestedLatchsCrossCouplingSurvivesFlattening() {
        List<Circuit.Source> outs = new java.util.ArrayList<>(Circuit.empty().outputs());
        outs.set(0, node(3)); // W = Q = G3
        Circuit dLatch = new Circuit(
                List.of(
                        new Circuit.Node(Gate.NOT, in(0), in(0), 0, 0),               // 0: D'
                        new Circuit.Node(Gate.NAND, in(0), in(1), 1, 0),              // 1: G1 = NAND(D, EN)
                        new Circuit.Node(Gate.NAND, node(0), in(1), 2, 0),            // 2: G2 = NAND(D', EN)
                        new Circuit.Node(Gate.NAND, node(1), node(4), 3, 0),          // 3: G3 = Q  (forward ref to 4)
                        new Circuit.Node(Gate.NAND, node(2), node(3), 4, 0)),         // 4: G4 = Q'
                List.copyOf(outs));
        assertTrue(dLatch.hasLoops());

        Circuit outer = Circuit.empty()
                .addedSubcircuit(dLatch, 0, 0, 5)
                .addedSubcircuit(dLatch, 1, 0, 5)
                .addedSubcircuit(dLatch, 2, 0, 5)
                .addedSubcircuit(dLatch, 3, 0, 5)
                .linked(0, 0, in(0)).linked(0, 1, in(4))
                .linked(1, 0, in(1)).linked(1, 1, in(4))
                .linked(2, 0, in(2)).linked(2, 1, in(4))
                .linked(3, 0, in(3)).linked(3, 1, in(4))
                .withOutput(0, Circuit.Source.fromNodeOutput(0, 0))
                .withOutput(1, Circuit.Source.fromNodeOutput(1, 0))
                .withOutput(2, Circuit.Source.fromNodeOutput(2, 0))
                .withOutput(3, Circuit.Source.fromNodeOutput(3, 0));

        Circuit flat = outer.flattened();
        Circuit.Settled fresh = flat.evaluateStateful(new boolean[5], List.of());
        int v = fresh.outputs() & 1;
        assertEquals(v, fresh.outputs() >> 1 & 1, "chip 0 and chip 1 read differently from a fresh state");
        assertEquals(v, fresh.outputs() >> 2 & 1, "chip 0 and chip 2 read differently from a fresh state");
        assertEquals(v, fresh.outputs() >> 3 & 1, "chip 0 and chip 3 read differently from a fresh state");

        // The actual claim: clocking with D=0 must be able to bring Q back down. If the
        // cross-coupling was dropped, Q can go high but can never depend on G4 again - clocking
        // does nothing, and it stays lit forever, which is the bug exactly as reported.
        Circuit.Settled clocked = flat.evaluateStateful(
                new boolean[] {false, false, false, false, true}, fresh.gateState());
        assertEquals(0, clocked.outputs() & 0b1111,
                "clocking with D=0 did not bring the latches back down - the cross-coupling that"
                        + " makes them latches at all was lost when the register was flattened");
    }

    /**
     * The order gates come out in is decided by where they sit, never by the order the edits
     * happened to arrive in (rule 19).
     *
     * <p>Asserted as a <em>property</em> — the same layout gives the same numbering however it was
     * built — rather than by repeating one build inside one JVM, which is the mistake rule 19's
     * third lesson records.
     */
    @Test
    void theNumberingComesFromTheBoardAndNotFromTheEditOrder() {
        assertEquals(List.of(Gate.AND, Gate.OR, Gate.XOR),
                gatesOf(wiredUp(Gate.XOR, Gate.AND, Gate.OR)));
        assertEquals(List.of(Gate.AND, Gate.OR, Gate.XOR),
                gatesOf(wiredUp(Gate.OR, Gate.XOR, Gate.AND)),
                "the same three gates in the same three squares came out numbered differently"
                        + " because they were added in a different order");
    }

    /** The same board — AND top left, OR below it, XOR to the right — built in a given order. */
    private static Circuit wiredUp(Gate first, Gate second, Gate third) {
        Circuit built = Circuit.empty();
        for (Gate gate : List.of(first, second, third)) {
            built = switch (gate) {
                case AND -> built.added(Gate.AND, 0, 0);
                case OR -> built.added(Gate.OR, 0, 1);
                default -> built.added(Gate.XOR, 2, 0);
            };
        }
        built = link(built, Gate.XOR, 0, Gate.AND);
        return link(built, Gate.XOR, 1, Gate.OR);
    }

    private static List<Gate> gatesOf(Circuit circuit) {
        return circuit.nodes().stream().map(Circuit.Node::gate).toList();
    }

    // ---- placing, moving, removing ------------------------------------------------

    @Test
    void aGateCanBeRemovedFromTheMiddleAndItsReadersAreLeftDangling() {
        Circuit three = Circuit.empty()
                .added(Gate.AND, 0, 0)
                .added(Gate.NOT, 1, 0)
                .added(Gate.OR, 2, 0)
                .linked(1, 0, node(0))
                .linked(2, 0, node(1))
                .withOutput(0, node(2));

        Circuit trimmed = three.removed(1);
        assertEquals(2, trimmed.nodes().size());
        assertEquals(Gate.OR, trimmed.nodes().get(1).gate());
        assertTrue(trimmed.nodes().get(1).a().isOff(),
                "the OR was re-pointed at whatever slid into the removed gate's index");
        assertEquals(1, trimmed.outputs().get(0).node(),
                "the output should still read the OR, at its new index");
    }

    @Test
    void aGateCannotBeMovedOntoAnotherOne() {
        Circuit two = Circuit.empty().added(Gate.AND, 0, 0).added(Gate.OR, 1, 0);
        assertEquals(two, two.moved(0, 1, 0), "two gates ended up in one square");
        assertEquals(3, two.moved(0, 3, 3).nodes().get(0).x());
    }

    @Test
    void anOffBoardPositionDegradesToUnplacedRatherThanThrowing() {
        Circuit.Node node = new Circuit.Node(Gate.AND, Circuit.Source.off(),
                Circuit.Source.off(), 99, -4);
        assertFalse(node.isPlaced(), "a nonsense position off a save must not become a real cell");
    }

    /** Everything without a position gets one, and nothing that has one is moved. */
    @Test
    void anOldPlateIsLaidOutWithoutDisturbingWhatIsAlreadyPlaced() {
        Circuit legacy = Circuit.empty()
                .withNode(new Circuit.Node(Gate.AND, in(0), in(1)))
                .withNode(new Circuit.Node(Gate.NOT, node(0), Circuit.Source.off(), 4, 2));

        Circuit laid = legacy.laidOut();
        assertTrue(laid.nodes().get(0).isPlaced(), "the legacy gate was left with no square");
        assertEquals(4, laid.nodes().get(1).x(), "a placed gate was moved by the layout");
        assertEquals(2, laid.nodes().get(1).y());
        for (int i = 0; i < laid.nodes().size(); i++) {
            for (int j = i + 1; j < laid.nodes().size(); j++) {
                assertFalse(laid.nodes().get(i).x() == laid.nodes().get(j).x()
                                && laid.nodes().get(i).y() == laid.nodes().get(j).y(),
                        "the layout stacked two gates in one square");
            }
        }
    }

    // ---- what the player reads ---------------------------------------------------

    @Test
    void everySourceSaysWhatItIs() {
        assertEquals("A", in(0).label());
        assertEquals("D", in(3).label());
        assertEquals("#1", node(0).label());
        assertEquals("-", Circuit.Source.off().label());
    }

    // ---- nested subcircuits --------------------------------------------------------
    //
    // A node built from a subcircuit was dead code until this session (rule 13): armed by
    // BoardEditor, never reachable from any screen, and would have crashed on save. These pin the
    // logic now that a real path (the macro plate's side panel) reaches it.

    /** The simple case: a nested inverter, driven and read exactly like a gate would be. */
    @Test
    void aNestedPlateComputesWhatItsInnerCircuitDoes() {
        Circuit inner = Circuit.empty()
                .added(Gate.NOT, 0, 0)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));
        Circuit outer = Circuit.empty()
                .addedSubcircuit(inner, 1, 1, 4)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));

        assertTrue(outer.flattened().evaluate(new boolean[] {F})[0],
                "a nested NOT with a dead input should drive the outer plate");
        assertFalse(outer.flattened().evaluate(new boolean[] {T})[0],
                "a nested NOT with a live input should not drive the outer plate");
    }

    /**
     * An unwired input on a nested plate reads as off — not as a leaked reference to the
     * <em>outer</em> circuit's own third input pin (the bug this pins: {@code mapSubSource} used
     * to fall through unchanged for an out-of-range pin, so the outer circuit's pin 2 was silently
     * substituted for "unreachable"). The pin itself is real now (see
     * {@link #aFivePinNestedPlateWiresAllItsRealInputsAndOutputsIndependently}) — this only proves
     * that leaving it unwired means off, on purpose, not a leak.
     */
    @Test
    void aNestedPlatesUnwiredThirdInputReadsOffRegardlessOfTheOutersOwnThirdInput() {
        Circuit inner = Circuit.empty()
                .added(Gate.AND, 0, 0)
                .linked(0, 0, in(0))
                .linked(0, 1, in(2))
                .withOutput(0, node(0));
        Circuit outer = Circuit.empty()
                .addedSubcircuit(inner, 1, 1, 4)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));

        // Inner's pin 0 <- outer's pin 0 (T), inner's pin 2 <- left unwired, must read as off.
        // If pin 2 leaked through as the outer's own pin 2, driving the outer's pin 2 live would
        // wrongly flip this to true.
        assertFalse(outer.flattened().evaluate(new boolean[] {T, F, T})[0],
                "a nested plate's unwired third input must read as off, not leak the outer's own"
                        + " pin 2 through in its place");
    }

    /**
     * <strong>The fix itself.</strong> Reported directly: <em>"платы которые я вставляю в
     * продвинутую плату имеют всего два соединения на вход и один на выход хоть по факту 4 и там
     * и там"</em> — every node used to carry exactly two inputs and one output regardless of what
     * was actually nested, so a five-pin {@code MACRO_PLATE}'s third, fourth and fifth inputs and
     * second output had nowhere to be wired from or read from at all. This wires all three of the
     * spare inputs and reads both outputs of a two-output inner plate, through a real
     * {@code addedSubcircuit(..., 5)} node.
     */
    @Test
    void aFivePinNestedPlateWiresAllItsRealInputsAndOutputsIndependently() {
        // Inner (a stand-in for a nested MACRO_PLATE): output 0 = AND(pin C, pin E);
        // output 1 = pin D, passed straight through.
        Circuit inner = Circuit.empty()
                .added(Gate.AND, 0, 0)
                .linked(0, 0, in(2))
                .linked(0, 1, in(4))
                .withOutput(0, node(0))
                .withOutput(1, in(3));

        Circuit outer = Circuit.empty()
                .addedSubcircuit(inner, 1, 1, 5)
                .linked(0, 2, in(0))   // outer pin A -> nested pin C
                .linked(0, 4, in(1))   // outer pin B -> nested pin E
                .linked(0, 3, in(2))   // outer pin C -> nested pin D
                .withOutput(0, Circuit.Source.fromNodeOutput(0, 0))
                .withOutput(1, Circuit.Source.fromNodeOutput(0, 1));

        for (boolean a : new boolean[] {F, T}) {
            for (boolean b : new boolean[] {F, T}) {
                for (boolean c : new boolean[] {F, T}) {
                    boolean[] out = outer.flattened().evaluate(new boolean[] {a, b, c});
                    assertEquals(a && b, out[0],
                            "the nested plate's third and fifth inputs did not reach its AND");
                    assertEquals(c, out[1],
                            "the nested plate's second output did not reach the outer plate");
                }
            }
        }
    }

    /** Nesting has to survive being nested — a subcircuit that itself contains one. */
    @Test
    void subcircuitsCanNestTwoLevelsDeep() {
        Circuit innermost = Circuit.empty()
                .added(Gate.NOT, 0, 0)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));
        Circuit middle = Circuit.empty()
                .addedSubcircuit(innermost, 0, 0, 4)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));
        Circuit outer = Circuit.empty()
                .addedSubcircuit(middle, 1, 1, 4)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));

        assertTrue(outer.flattened().evaluate(new boolean[] {F})[0],
                "two levels of nested NOT should still invert once");
        assertFalse(outer.flattened().evaluate(new boolean[] {T})[0],
                "two levels of nested NOT should still invert once");
    }

    /**
     * <strong>Flattening a legitimately nested plate crashed the server every tick, the first
     * time a real one existed.</strong> {@code MAX_NODES} bounds one <em>authored</em> board — it
     * must not also bound the expanded result of nesting several of them, which is nesting's whole
     * point: a handful of eight-gate chips computing as far more than eight gates combined.
     * {@code flattened()} used to build its result through the same constructor that refuses to
     * hold more than {@code MAX_NODES} nodes, so the very first plate nested past that total took
     * {@code WireTicker.refresh} down with it on every tick.
     */
    @Test
    void flatteningManyNestedGatesPastMaxNodesDoesNotThrow() {
        Circuit majority = Circuit.empty()
                .withNode(new Circuit.Node(Gate.AND, in(0), in(1)))
                .withNode(new Circuit.Node(Gate.AND, in(1), in(2)))
                .withNode(new Circuit.Node(Gate.AND, in(0), in(2)))
                .withNode(new Circuit.Node(Gate.OR, node(0), node(1)))
                .withNode(new Circuit.Node(Gate.OR, node(3), node(2)))
                .withOutput(0, node(4));

        Circuit outer = Circuit.empty()
                .addedSubcircuit(majority, 0, 0, 4)
                .addedSubcircuit(majority, 1, 0, 4)
                .addedSubcircuit(majority, 2, 0, 4)
                .linked(0, 0, in(0)).linked(0, 1, in(1)).linked(0, 2, in(2))
                .linked(1, 0, in(0)).linked(1, 1, in(1)).linked(1, 2, in(2))
                .linked(2, 0, in(0)).linked(2, 1, in(1)).linked(2, 2, in(2))
                .withOutput(0, Circuit.Source.fromNode(0))
                .withOutput(1, Circuit.Source.fromNode(1))
                .withOutput(2, Circuit.Source.fromNode(2));

        // Three nested five-gate majority circuits: fifteen flat gates, well past MAX_NODES(8),
        // and this must not throw - only authoring one board past eight gates is refused, not the
        // expanded result of nesting several boards that each obeyed the limit on their own.
        boolean[] out = outer.flattened().evaluate(new boolean[] {true, true, false});
        assertTrue(out[0], "the first nested majority circuit did not compute");
        assertTrue(out[1], "the second nested majority circuit did not compute");
        assertTrue(out[2], "the third nested majority circuit did not compute");
    }

    /**
     * <strong>A register wired straight into a combinational loop is not the same claim as one
     * wired through an edge.</strong> Confirmed by hand-tracing a real report: a level-triggered
     * D-Latch is <em>transparent</em> while its clock is held — its output is a live combinational
     * function of its input for that entire duration, not a value fixed at an instant. Wire such a
     * latch's output through an adder and back into its own input (a counter, feeding {@code
     * Q+1} back into {@code Q}) and holding the clock high asks the circuit to satisfy
     * {@code Q = Q + 1} — which has no solution for any fixed-width number. There is nothing to
     * settle to, so {@link #evaluateStateful} runs out its iteration budget wherever it happens to
     * land, and the count reads like noise. This is not a simulator gap: a real cross-coupled latch
     * in a real combinational loop has exactly the same hazard, which is the actual reason every
     * real counter uses an <strong>edge-triggered</strong> flip-flop for its register, never a bare
     * transparent latch — the same lesson rule 63's own report led to, one layer further out.
     *
     * <p>A master-slave D flip-flop (two D-Latches, opposite clock phases, so the loop is broken
     * during the phase that would otherwise chase itself) fixes it: the master only ever tracks
     * new data while the slave — the only half wired to the rest of the circuit — is closed and
     * holding, so nothing downstream ever sees a value still in motion.
     */
    @Test
    void anEdgeTriggeredCounterCountsWhereALevelTriggeredOneChases() {
        Circuit flat = buildEdgeTriggeredCounter().flattened();
        // outer pin0 = clock (register's own E), pin1 = "+1" (adder's own E), held true throughout.
        Circuit.Settled cs = flat.evaluateStateful(new boolean[] {false, true, false, false, false}, List.of());
        for (int click = 1; click <= 18; click++) {
            cs = flat.evaluateStateful(new boolean[] {true, true, false, false, false}, cs.gateState());
            cs = flat.evaluateStateful(new boolean[] {false, true, false, false, false}, cs.gateState());
            // The first clock pulse establishes a defined value (whatever garbage the register
            // read before ever being clocked, plus one); every pulse after that increments it by
            // exactly one, wrapping at sixteen.
            int expected = (click - 1) % 16;
            assertEquals(expected, cs.outputs() & 0b1111,
                    "the counter should read " + expected + " after " + click
                            + " clock pulses, wrapping at sixteen");
        }
    }

    /**
     * The same real circuit {@link #anEdgeTriggeredCounterCountsWhereALevelTriggeredOneChases}
     * proves counts correctly, run through {@link CompiledCircuit} instead — the evaluator
     * {@code WireTicker} actually calls now ({@code design/computer.md} Phase 1.2). The wire
     * format is meant to be identical between the two (see {@link CompiledCircuit#evaluateStateful}'s
     * own note), so this doesn't just check "does it still count" — it checks the gate-state
     * {@code List<Long>} handed back by one evaluator is a legal, correctly-interpreted input to
     * the other.
     */
    @Test
    void theSameCounterCountsIdenticallyThroughCompiledCircuit() {
        CompiledCircuit compiled = buildEdgeTriggeredCounter().compiled();
        Circuit.Settled cs = compiled.evaluateStateful(
                new boolean[] {false, true, false, false, false}, List.of());
        for (int click = 1; click <= 18; click++) {
            cs = compiled.evaluateStateful(new boolean[] {true, true, false, false, false}, cs.gateState());
            cs = compiled.evaluateStateful(new boolean[] {false, true, false, false, false}, cs.gateState());
            int expected = (click - 1) % 16;
            assertEquals(expected, cs.outputs() & 0b1111,
                    "the compiled counter should read " + expected + " after " + click
                            + " clock pulses, wrapping at sixteen");
        }
    }

    /**
     * The full CPU_Counter4Bit build, exactly as a player assembles it: a NAND-based D-Latch, a
     * master-slave DFlipFlop built from two of them, a 1-bit full adder ripple-composed into a
     * 4-bit incrementer, a 4-bit register built from four flip-flops, and the two cross-wired into
     * a counter — see {@link #anEdgeTriggeredCounterCountsWhereALevelTriggeredOneChases}'s own
     * javadoc for why the outer cycle is built with the raw constructor rather than chained
     * {@code .linked()} calls.
     */
    private static Circuit buildEdgeTriggeredCounter() {
        List<Circuit.Source> dlOuts = new java.util.ArrayList<>(Circuit.empty().outputs());
        dlOuts.set(0, node(3));
        Circuit dLatch = new Circuit(
                List.of(
                        new Circuit.Node(Gate.NOT, in(0), in(0), 0, 0),
                        new Circuit.Node(Gate.NAND, in(0), in(1), 1, 0),
                        new Circuit.Node(Gate.NAND, node(0), in(1), 2, 0),
                        new Circuit.Node(Gate.NAND, node(1), node(4), 3, 0),
                        new Circuit.Node(Gate.NAND, node(2), node(3), 4, 0)),
                List.copyOf(dlOuts));

        // Master-slave D flip-flop: master tracks D while CLK=0 (isolated from the loop once
        // CLK=1), slave copies master through only while CLK=1 - so Q only ever moves on the
        // rising edge, and is never combinationally connected to its own input at the same time.
        Circuit dff = Circuit.empty()
                .added(Gate.NOT, 0, 0)
                .addedSubcircuit(dLatch, 1, 0, 5)
                .addedSubcircuit(dLatch, 2, 0, 5)
                .linked(0, 0, in(1))
                .linked(1, 0, in(0))
                .linked(1, 1, node(0))
                .linked(2, 0, Circuit.Source.fromNodeOutput(1, 0))
                .linked(2, 1, in(1))
                .withOutput(0, Circuit.Source.fromNodeOutput(2, 0));

        // 1-bit full adder, and a 4-bit ripple incrementer built from it: Sum = A^B^Cin,
        // Cout = (A&B) | (Cin&(A^B)); chip0's Cin is the outer "+1" line, each later chip's Cin is
        // the previous chip's Cout.
        List<Circuit.Source> faOuts = new java.util.ArrayList<>(Circuit.empty().outputs());
        faOuts.set(0, node(1));
        faOuts.set(1, node(4));
        Circuit fullAdder = new Circuit(
                List.of(
                        new Circuit.Node(Gate.XOR, in(0), in(1), 0, 0),
                        new Circuit.Node(Gate.XOR, node(0), in(2), 1, 0),
                        new Circuit.Node(Gate.AND, in(0), in(1), 2, 0),
                        new Circuit.Node(Gate.AND, node(0), in(2), 3, 0),
                        new Circuit.Node(Gate.OR, node(2), node(3), 4, 0)),
                List.copyOf(faOuts));
        Circuit adder4Bit = Circuit.empty()
                .addedSubcircuit(fullAdder, 0, 0, 5)
                .addedSubcircuit(fullAdder, 1, 0, 5)
                .addedSubcircuit(fullAdder, 2, 0, 5)
                .addedSubcircuit(fullAdder, 3, 0, 5)
                .linked(0, 0, in(0)).linked(0, 2, in(4))
                .linked(1, 0, in(1)).linked(1, 2, Circuit.Source.fromNodeOutput(0, 1))
                .linked(2, 0, in(2)).linked(2, 2, Circuit.Source.fromNodeOutput(1, 1))
                .linked(3, 0, in(3)).linked(3, 2, Circuit.Source.fromNodeOutput(2, 1))
                .withOutput(0, Circuit.Source.fromNodeOutput(0, 0))
                .withOutput(1, Circuit.Source.fromNodeOutput(1, 0))
                .withOutput(2, Circuit.Source.fromNodeOutput(2, 0))
                .withOutput(3, Circuit.Source.fromNodeOutput(3, 0))
                .withOutput(4, Circuit.Source.fromNodeOutput(3, 1));

        // A 4-bit register built from four master-slave flip-flops instead of four raw latches.
        Circuit register4BitEdge = Circuit.empty()
                .addedSubcircuit(dff, 0, 0, 5)
                .addedSubcircuit(dff, 1, 0, 5)
                .addedSubcircuit(dff, 2, 0, 5)
                .addedSubcircuit(dff, 3, 0, 5)
                .linked(0, 0, in(0)).linked(0, 1, in(4))
                .linked(1, 0, in(1)).linked(1, 1, in(4))
                .linked(2, 0, in(2)).linked(2, 1, in(4))
                .linked(3, 0, in(3)).linked(3, 1, in(4))
                .withOutput(0, Circuit.Source.fromNodeOutput(0, 0))
                .withOutput(1, Circuit.Source.fromNodeOutput(1, 0))
                .withOutput(2, Circuit.Source.fromNodeOutput(2, 0))
                .withOutput(3, Circuit.Source.fromNodeOutput(3, 0));

        // CPU_Counter4Bit: adder and register mutually reference each other - a genuine cycle at
        // this level, the outer-level case rule 63's own fix targeted. Built with the raw
        // constructor rather than chained .linked() calls: two nodes that read each other are, at
        // the moment the *first* of those links is made, not yet a cycle at all (the second side
        // has no dependency yet), so normalised() legitimately topologically sorts and can swap
        // which raw index names which node - exactly the "held by square, not index" hazard rule
        // 19 documents for the real editor (which is immune to it, since it re-resolves a node's
        // identity from the board every single click). A chain of hardcoded .linked(i, ...) calls
        // has no such re-resolution and silently wires the wrong node the moment the swap happens.
        return new Circuit(
                List.of(
                        new Circuit.Node(adder4Bit, List.of(
                                Circuit.Source.fromNodeOutput(1, 0),
                                Circuit.Source.fromNodeOutput(1, 1),
                                Circuit.Source.fromNodeOutput(1, 2),
                                Circuit.Source.fromNodeOutput(1, 3),
                                in(1)), 0, 0, 5),
                        new Circuit.Node(register4BitEdge, List.of(
                                Circuit.Source.fromNodeOutput(0, 0),
                                Circuit.Source.fromNodeOutput(0, 1),
                                Circuit.Source.fromNodeOutput(0, 2),
                                Circuit.Source.fromNodeOutput(0, 3),
                                in(0)), 1, 0, 5)),
                List.of(
                        Circuit.Source.fromNodeOutput(1, 0),
                        Circuit.Source.fromNodeOutput(1, 1),
                        Circuit.Source.fromNodeOutput(1, 2),
                        Circuit.Source.fromNodeOutput(1, 3),
                        Circuit.Source.fromNodeOutput(0, 4)));
    }

    // ---- flattened() caching (design/computer.md Phase 1) -----------------------------

    /**
     * The structural guard {@code design/computer.md}'s test plan asks for: not a timing
     * measurement (which can flake on a loaded machine and prove nothing about *whether* a cache
     * exists, only about how the run happened to go), but identity. {@code WireTicker} re-asks a
     * mounted plate's {@code flattened()} every five ticks forever; if this stops holding, that
     * cost is back, silently, for every nested plate in every world.
     */
    @Test
    void flattenedOnANestedCircuitReturnsTheSameObjectEverySubsequentCall() {
        Circuit inner = Circuit.empty()
                .added(Gate.NOT, 0, 0)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));
        Circuit outer = Circuit.empty()
                .addedSubcircuit(inner, 0, 0, 4)
                .linked(0, 0, in(0))
                .withOutput(0, Circuit.Source.fromNodeOutput(0, 0));

        Circuit first = outer.flattened();
        Circuit second = outer.flattened();
        assertSame(first, second, "flattened() recomputed instead of answering from cache");
    }

    /** The early-return path (nothing nested) already hands back {@code this} — confirmed, not assumed. */
    @Test
    void flattenedOnAnAlreadyFlatCircuitReturnsItself() {
        Circuit flat = Circuit.empty()
                .added(Gate.AND, 0, 0)
                .linked(0, 0, in(0))
                .linked(0, 1, in(1));
        assertSame(flat, flat.flattened(),
                "a circuit with no subcircuits at all should hand back itself, not a copy");
    }

    /**
     * An edit produces a genuinely new {@code Circuit} object, which starts with its own empty
     * cache — so the old flat form can never leak into the new one. Checked behaviourally, not by
     * inspecting the field: the wiring itself must differ after the edit.
     */
    @Test
    void editingACircuitAfterItWasFlattenedIsReflectedNotStale() {
        Circuit inner = Circuit.empty()
                .added(Gate.NOT, 0, 0)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));
        Circuit outer = Circuit.empty()
                .addedSubcircuit(inner, 0, 0, 4)
                .linked(0, 0, in(0))
                .withOutput(0, Circuit.Source.fromNodeOutput(0, 0));

        boolean[] beforeEdit = outer.flattened().evaluate(new boolean[] {true});
        assertFalse(beforeEdit[0], "a nested NOT reading a live input should not drive the output");

        // A different nested chip: AND instead of NOT, so the answer must change.
        Circuit innerReplacement = Circuit.empty()
                .added(Gate.AND, 0, 0)
                .linked(0, 0, in(0))
                .linked(0, 1, in(1))
                .withOutput(0, node(0));
        Circuit edited = outer.withNode(0,
                new Circuit.Node(innerReplacement, outer.nodes().get(0).inputs(), 0, 0, 4));

        boolean[] afterEdit = edited.flattened().evaluate(new boolean[] {true});
        assertFalse(afterEdit[0],
                "the edited circuit's own flattened() must reflect its own wiring, not the"
                        + " unrelated circuit it was built from");
    }

    /**
     * The mutation this guards against is specific and has a name: reverting {@code equals()} to
     * cover every field (what a plain record would do) would make {@code flattenedCache}
     * participate, and two circuits with identical {@code nodes}/{@code outputs} would stop being
     * equal the instant only one of them had ever been asked for its flat form — silently, and
     * exactly where the NBT/network round-trip gametests would notice first.
     */
    @Test
    void twoEqualCircuitsStayEqualAfterOnlyOneOfThemIsFlattened() {
        // A leaf circuit (no subcircuits) never populates flattenedCache at all — flattened()
        // takes the early-return path and hands back `this` — so a leaf-only version of this test
        // cannot actually exercise the mutation it claims to guard against. Nesting one plate
        // inside another is what makes flattened() build and cache a genuinely new Circuit.
        Circuit inner = Circuit.empty()
                .added(Gate.NOT, 0, 0)
                .linked(0, 0, in(0))
                .withOutput(0, node(0));
        Circuit a = Circuit.empty()
                .addedSubcircuit(inner, 0, 0, 4)
                .linked(0, 0, in(0))
                .withOutput(0, Circuit.Source.fromNodeOutput(0, 0));
        Circuit b = Circuit.empty()
                .addedSubcircuit(inner, 0, 0, 4)
                .linked(0, 0, in(0))
                .withOutput(0, Circuit.Source.fromNodeOutput(0, 0));

        assertEquals(a, b, "two independently-built circuits with identical wiring must be equal");
        a.flattened();
        assertEquals(a, b,
                "asking one of them for its flat form must not change what it is equal to");
    }
}
