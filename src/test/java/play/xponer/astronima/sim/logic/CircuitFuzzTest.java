package play.xponer.astronima.sim.logic;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Property-based coverage for {@link Circuit#flattened()} and the nested-subcircuit wiring it
 * does, aimed at the recurring bug class this file's history keeps hitting: a hardcoded 4-input
 * assumption, {@code MAX_NODES} wrongly applied to a flattened result, and a single-pass
 * forward-reference bug that broke nested latches (rule 63 in {@code PLAN.md}). Each of those was
 * found from one specific player-reported circuit and pinned with one specific regression test —
 * useful, but "all circuits" is not a claim any hand-written test can make. This file makes the
 * closest achievable claim instead: generate a large, reproducible (fixed-seed) population of
 * random circuit topologies and check {@code flattened()} against a structurally independent
 * reference evaluator on every one of them.
 *
 * <h2>Two groups</h2>
 * <ol>
 *   <li>{@link #flattenedAndCompiledAgreeWithNaiveEvaluationAcrossRandomAcyclicCircuits()} —
 *       random acyclic, arbitrarily nested circuits, checked against {@link #naiveEvaluate}, a
 *       second evaluator that does not call {@code flattened()} at all — <em>and</em> against
 *       {@link CompiledCircuit#evaluate}, the primitive-array evaluator {@code design/computer.md}
 *       Phase 1.2 added, so an optimisation aimed at not re-deriving the answer never gets to
 *       quietly derive a different one.</li>
 *   <li>{@link #edgeTriggeredCounterCountsAtEveryWidthFromOneToEightBits()} — the specific
 *       recurring-bug-class regression ({@code anEdgeTriggeredCounterCountsWhereALevelTriggeredOneChases}
 *       in {@link CircuitTest}) generalized from the one hand-picked 4-bit instance to every width
 *       from one to eight bits, to prove the master-slave-flip-flop recipe is sound in general, not
 *       just at the one width somebody happened to build and report.</li>
 *   <li>{@link #compiledSettlingMatchesTheObjectGraphEvaluatorAcrossRandomCyclicCircuitsAndSteps()}
 *       — {@code design/computer.md} Phase 1.3's own guard: random genuinely cyclic circuits,
 *       stepped through many random input vectors with each evaluator threading its own gate
 *       state forward, checked against {@link Circuit#evaluateStateful} — the original,
 *       untouched-by-1.3 algorithm — at every step, not just the last.</li>
 * </ol>
 */
class CircuitFuzzTest {

    private static Circuit.Source in(int pin) {
        return Circuit.Source.fromInput(pin);
    }

    private static Circuit.Source node(int index) {
        return Circuit.Source.fromNode(index);
    }

    private static Circuit.Source node(int index, int output) {
        return Circuit.Source.fromNodeOutput(index, output);
    }

    // =================================================================================
    // Group 1: random acyclic nested circuits vs. a structurally independent evaluator
    // =================================================================================

    /** Reproducible across runs — a failure here must be debuggable, not a one-off flake. */
    private static final long FUZZ_SEED = 20260812L;

    /** Comfortably under a second at this size (see class javadoc on the per-circuit gate counts). */
    private static final int CIRCUIT_COUNT = 1500;

    /**
     * Not an engine limit — {@link Circuit#flattened()} recurses into {@code node.subcircuit()}
     * unbounded, so nothing in the model itself caps how deep a chip may nest. This is purely how
     * far the generator bothers to go: six is already past anything a player builds by hand (the
     * mod's own worst case on record, the counter, is four), chosen generously rather than tightly.
     */
    private static final int MAX_NESTING_DEPTH = 6;

    @Test
    void flattenedAndCompiledAgreeWithNaiveEvaluationAcrossRandomAcyclicCircuits() {
        Random rng = new Random(FUZZ_SEED);
        for (int iteration = 0; iteration < CIRCUIT_COUNT; iteration++) {
            Circuit circuit = generateAcyclicCircuit(rng, MAX_NESTING_DEPTH);
            assertFalse(circuit.hasLoops(),
                    "the acyclic-by-construction generator produced a circuit hasLoops() disagrees"
                            + " with, at seed=" + FUZZ_SEED + ", iteration=" + iteration
                            + " -- this is a bug in the generator itself, not in Circuit"
                            + "\ncircuit=" + circuit);
            Circuit flat = circuit.flattened();
            CompiledCircuit compiled = circuit.compiled();

            for (int bits = 0; bits < 32; bits++) {
                boolean[] inputs = new boolean[Circuit.INPUTS];
                for (int pin = 0; pin < Circuit.INPUTS; pin++) {
                    inputs[pin] = (bits >> pin & 1) != 0;
                }
                boolean[] viaFlattenAndEvaluate = flat.evaluate(inputs);
                boolean[] viaCompiled = compiled.evaluate(inputs);
                boolean[] viaNaiveRecursion = naiveEvaluate(circuit, inputs);

                assertArrayEquals(viaNaiveRecursion, viaFlattenAndEvaluate,
                        "flattened().evaluate() disagreed with the independent naiveEvaluate()"
                                + " reference at seed=" + FUZZ_SEED + ", circuit iteration="
                                + iteration + ", inputs=" + Arrays.toString(inputs)
                                + " (bits=" + bits + ")"
                                + "\nnaive (expected)=" + Arrays.toString(viaNaiveRecursion)
                                + "\nflattened (actual)=" + Arrays.toString(viaFlattenAndEvaluate)
                                + "\ncircuit=" + circuit
                                + "\nflattened=" + flat);
                assertArrayEquals(viaNaiveRecursion, viaCompiled,
                        "compiled().evaluate() disagreed with the independent naiveEvaluate()"
                                + " reference at seed=" + FUZZ_SEED + ", circuit iteration="
                                + iteration + ", inputs=" + Arrays.toString(inputs)
                                + " (bits=" + bits + ")"
                                + "\nnaive (expected)=" + Arrays.toString(viaNaiveRecursion)
                                + "\ncompiled (actual)=" + Arrays.toString(viaCompiled)
                                + "\ncircuit=" + circuit
                                + "\nflattened=" + flat);
            }
        }
    }

    /**
     * Builds a random circuit whose nodes only ever read the plate's external inputs or a
     * <em>strictly earlier</em> node's <em>valid</em> output — never a later one, and never an
     * out-of-range output pin. Every reference is resolved to something real by construction, so
     * this never accidentally exercises the separately-tested "out-of-range degrades to off"
     * behaviour, and {@link Circuit#hasLoops()} is always {@code false} for the result, so
     * {@link Circuit#evaluate(boolean[])} always takes the fast single-pass path.
     *
     * <p>At each node, with a decreasing depth budget, either a plain gate is added (two random
     * sources) or — while budget remains — a recursively generated, strictly smaller subcircuit is
     * nested in, with a random pin count in {@code 1..Circuit.INPUTS}. Node count per level is
     * capped at {@link Circuit#MAX_NODES}, matching {@link Circuit#withNode}'s own authoring limit.
     */
    private static Circuit generateAcyclicCircuit(Random rng, int depthBudget) {
        Circuit circuit = Circuit.empty();
        int nodeCount = rng.nextInt(Circuit.MAX_NODES + 1);
        List<Integer> outputCounts = new ArrayList<>(nodeCount);

        for (int i = 0; i < nodeCount; i++) {
            boolean nestSubcircuit = depthBudget > 0 && rng.nextInt(3) == 0;
            if (nestSubcircuit) {
                int pins = 1 + rng.nextInt(Circuit.INPUTS);
                Circuit sub = generateAcyclicCircuit(rng, depthBudget - 1);
                List<Circuit.Source> inputs = new ArrayList<>(pins);
                for (int p = 0; p < pins; p++) {
                    inputs.add(randomEarlierSource(rng, i, outputCounts));
                }
                circuit = circuit.withNode(new Circuit.Node(sub, inputs, 0, 0, pins));
                outputCounts.add(pins);
            } else {
                Gate gate = randomGate(rng);
                Circuit.Source a = randomEarlierSource(rng, i, outputCounts);
                Circuit.Source b = gate.isSingleInput() ? Circuit.Source.off()
                        : randomEarlierSource(rng, i, outputCounts);
                circuit = circuit.withNode(new Circuit.Node(gate, a, b));
                outputCounts.add(1);
            }
        }

        for (int output = 0; output < Circuit.OUTPUTS; output++) {
            circuit = circuit.withOutput(output, randomOutputSource(rng, nodeCount, outputCounts));
        }
        return circuit;
    }

    /**
     * A source valid for the node currently being built at index {@code nodeIndex}: either one of
     * the plate's external inputs, or — when at least one earlier node exists — a randomly chosen
     * earlier node's randomly chosen <em>real</em> output pin (bounded by that node's own tracked
     * {@code outputCount()}, never a value that would degrade to {@code Source.off()}).
     */
    private static Circuit.Source randomEarlierSource(Random rng, int nodeIndex, List<Integer> outputCounts) {
        boolean canUseEarlierNode = nodeIndex > 0;
        if (!canUseEarlierNode || rng.nextBoolean()) {
            return in(rng.nextInt(Circuit.INPUTS));
        }
        int earlier = rng.nextInt(nodeIndex);
        int outCount = outputCounts.get(earlier);
        int pin = rng.nextInt(outCount);
        return node(earlier, pin);
    }

    /** Like {@link #randomEarlierSource}, but for a plate output — which may also be left off. */
    private static Circuit.Source randomOutputSource(Random rng, int nodeCount, List<Integer> outputCounts) {
        int choice = rng.nextInt(3);
        if (choice == 0) {
            return Circuit.Source.off();
        }
        if (choice == 1 || nodeCount == 0) {
            return in(rng.nextInt(Circuit.INPUTS));
        }
        int node = rng.nextInt(nodeCount);
        int outCount = outputCounts.get(node);
        int pin = rng.nextInt(outCount);
        return node(node, pin);
    }

    private static Gate randomGate(Random rng) {
        Gate[] gates = Gate.values();
        return gates[rng.nextInt(gates.length)];
    }

    /**
     * A second, structurally independent evaluator for acyclic circuits — it never calls
     * {@link Circuit#flattened()}. Since the circuit is acyclic by construction, nodes are
     * evaluated in plain declaration order (every reference is already in scope): a gate node
     * computes directly from its two resolved inputs, and a subcircuit node resolves its own
     * inputs against already-known values and then <em>recurses</em> into
     * {@code naiveEvaluate(node.subcircuit(), subInputs)} to get that subcircuit's own output
     * vector, taking whichever pin the node actually requested.
     *
     * <p>This recursion is the entire point of this method: it computes the same semantics
     * {@code flattened()} + {@code evaluate()} computes, but via a completely different code path
     * (no flattening, no flat-index remapping, no reserve/settle/emit passes) — so agreement
     * between the two is real evidence about {@code flattened()}, not a tautology.
     */
    private static boolean[] naiveEvaluate(Circuit circuit, boolean[] inputs) {
        List<Circuit.Node> nodes = circuit.nodes();
        boolean[][] nodeOutputs = new boolean[nodes.size()][];

        for (int i = 0; i < nodes.size(); i++) {
            Circuit.Node n = nodes.get(i);
            if (n.isSubcircuit()) {
                boolean[] subInputs = new boolean[n.inputs().size()];
                for (int k = 0; k < subInputs.length; k++) {
                    subInputs[k] = resolveNaive(n.inputs().get(k), inputs, nodeOutputs);
                }
                nodeOutputs[i] = naiveEvaluate(n.subcircuit(), subInputs);
            } else {
                boolean a = resolveNaive(n.a(), inputs, nodeOutputs);
                boolean b = resolveNaive(n.b(), inputs, nodeOutputs);
                nodeOutputs[i] = new boolean[] {n.gate().apply(a, b)};
            }
        }

        boolean[] result = new boolean[Circuit.OUTPUTS];
        for (int i = 0; i < Circuit.OUTPUTS; i++) {
            result[i] = resolveNaive(circuit.outputs().get(i), inputs, nodeOutputs);
        }
        return result;
    }

    private static boolean resolveNaive(Circuit.Source source, boolean[] inputs, boolean[][] nodeOutputs) {
        if (source.isInput()) {
            return source.pin() < inputs.length && inputs[source.pin()];
        }
        if (!source.isNode()) {
            return false;
        }
        boolean[] outs = nodeOutputs[source.node()];
        int out = source.output();
        return out >= 0 && out < outs.length && outs[out];
    }

    // =================================================================================
    // Group 2: the master-slave-flip-flop counter recipe, generalized from 4 bits to 1..8
    // =================================================================================
    //
    // Mirrors CircuitTest.anEdgeTriggeredCounterCountsWhereALevelTriggeredOneChases exactly at the
    // gate level (same D-Latch, same master-slave DFF, same 1-bit full adder), generalized to a
    // parametrized width. The one real wrinkle: every individual Circuit value here is still bound
    // by Circuit.INPUTS/OUTPUTS=5, so a single Circuit can never expose more than five independent
    // bits through its own external interface — an "8-bit adder" cannot be one Circuit that takes
    // eight bit inputs plus a carry-in. Widths above four are therefore built from two <=4-bit
    // chunks (the largest that fits one control line's worth of headroom: width+1 <= INPUTS),
    // cross-wired directly at the counter's own level exactly the way the original 4-bit counter
    // cross-wires its one adder chunk and one register chunk — carry rippling from the low chunk
    // into the high chunk via a plain node-to-node Source, never through any external pin.
    //
    // A second consequence of the five-output ceiling: for width > 5 a single counter Circuit
    // cannot expose every bit through its own five outputs at once. Two "view" Circuits are built
    // instead, sharing the identical `nodes` list (only `outputs` differs) — since flattened() is a
    // pure function of `nodes` alone, both views flatten to byte-for-byte the same flat node list
    // and therefore evolve identical gate state when fed the same inputs in lockstep, so reading a
    // different five-bit window from each view reconstructs the true multi-bit count.

    private static Circuit buildDLatch() {
        List<Circuit.Source> outs = new ArrayList<>(Circuit.empty().outputs());
        outs.set(0, node(3));
        return new Circuit(
                List.of(
                        new Circuit.Node(Gate.NOT, in(0), in(0), 0, 0),
                        new Circuit.Node(Gate.NAND, in(0), in(1), 1, 0),
                        new Circuit.Node(Gate.NAND, node(0), in(1), 2, 0),
                        new Circuit.Node(Gate.NAND, node(1), node(4), 3, 0),
                        new Circuit.Node(Gate.NAND, node(2), node(3), 4, 0)),
                List.copyOf(outs));
    }

    /** Master-slave D flip-flop: two D-Latches on opposite clock phases. dLatch pins: D, CLK. */
    private static Circuit buildDff(Circuit dLatch) {
        return Circuit.empty()
                .added(Gate.NOT, 0, 0)
                .addedSubcircuit(dLatch, 1, 0, 5)
                .addedSubcircuit(dLatch, 2, 0, 5)
                .linked(0, 0, in(1))
                .linked(1, 0, in(0))
                .linked(1, 1, node(0))
                .linked(2, 0, node(1, 0))
                .linked(2, 1, in(1))
                .withOutput(0, node(2, 0));
    }

    /** Sum = A^B^Cin, Cout = (A&B) | (Cin&(A^B)). Pins: A, B (unused, left off), Cin. */
    private static Circuit buildFullAdder() {
        List<Circuit.Source> outs = new ArrayList<>(Circuit.empty().outputs());
        outs.set(0, node(1));
        outs.set(1, node(4));
        return new Circuit(
                List.of(
                        new Circuit.Node(Gate.XOR, in(0), in(1), 0, 0),
                        new Circuit.Node(Gate.XOR, node(0), in(2), 1, 0),
                        new Circuit.Node(Gate.AND, in(0), in(1), 2, 0),
                        new Circuit.Node(Gate.AND, node(0), in(2), 3, 0),
                        new Circuit.Node(Gate.OR, node(2), node(3), 4, 0)),
                List.copyOf(outs));
    }

    /**
     * A {@code width}-bit ripple incrementer built from {@code width} full-adder chips
     * ({@code width} must be {@code 1..4} so pins {@code 0..width-1} (bits) plus pin {@code 4}
     * (Cin) fit within {@link Circuit#INPUTS}). Outputs {@code 0..width-1} are the sum bits;
     * output {@code width} (when it exists) is the final carry-out, a spare nobody downstream reads.
     */
    private static Circuit buildAdderOfWidth(int width, Circuit fullAdder) {
        Circuit c = Circuit.empty();
        for (int i = 0; i < width; i++) {
            c = c.addedSubcircuit(fullAdder, i, 0, 5);
        }
        for (int i = 0; i < width; i++) {
            Circuit.Source cin = i == 0 ? in(4) : node(i - 1, 1);
            c = c.linked(i, 0, in(i)).linked(i, 2, cin);
        }
        for (int i = 0; i < width; i++) {
            c = c.withOutput(i, node(i, 0));
        }
        if (width < Circuit.OUTPUTS) {
            c = c.withOutput(width, node(width - 1, 1));
        }
        return c;
    }

    /**
     * A {@code width}-bit register of master-slave flip-flops ({@code width} must be {@code 1..4}
     * for the same reason as {@link #buildAdderOfWidth}: pins {@code 0..width-1} are D bits, pin
     * {@code 4} is the shared clock). Outputs {@code 0..width-1} are the latched Q bits.
     */
    private static Circuit buildRegisterEdgeOfWidth(int width, Circuit dff) {
        Circuit c = Circuit.empty();
        for (int i = 0; i < width; i++) {
            c = c.addedSubcircuit(dff, i, 0, 5);
        }
        for (int i = 0; i < width; i++) {
            c = c.linked(i, 0, in(i)).linked(i, 1, in(4));
        }
        for (int i = 0; i < width; i++) {
            c = c.withOutput(i, node(i, 0));
        }
        return c;
    }

    /**
     * A 5-source input list for a chunk-adder/chunk-register node wrapped into the counter: pins
     * {@code 0..3} from {@code bitSource}, pin 4 the control line (clock or carry-in) — matching
     * the fixed pin layout {@link #buildAdderOfWidth}/{@link #buildRegisterEdgeOfWidth} read
     * internally, regardless of how many of those four bit pins the chunk actually uses.
     */
    private static List<Circuit.Source> fiveSlots(IntFunction<Circuit.Source> bitSource, Circuit.Source control) {
        List<Circuit.Source> list = new ArrayList<>(5);
        for (int i = 0; i < 4; i++) {
            list.add(bitSource.apply(i));
        }
        list.add(control);
        return list;
    }

    /**
     * The counter for a given width, as one or two "view" {@link Circuit}s sharing an identical
     * {@code nodes} list (see the block comment above this section for why more than one view is
     * sometimes needed, and why sharing {@code nodes} makes that safe). External inputs, for every
     * width: pin 0 = clock (the register's own edge), pin 1 = "+1" (the low chunk's carry-in).
     *
     * <p>Width {@code 1..4}: a single adder chunk and register chunk, cross-wired exactly as
     * {@code CircuitTest}'s hand-built {@code CPU_Counter4Bit} cross-wires its one adder and one
     * register — built with the <strong>raw constructor</strong>, not chained {@code .linked()}
     * calls, because the two nodes read each other (a genuine two-way cycle) and {@code .linked()}
     * calls made one at a time are not yet a cycle at the moment of the first call, which lets
     * {@code normalised()} legitimately topologically sort and silently swap which raw index names
     * which node (see {@code CircuitTest}'s own comment on this, and {@code PLAN.md} rule 63's
     * addendum).
     *
     * <p>Width {@code 5..8}: a low chunk (always 4 bits) and a high chunk ({@code width-4} bits,
     * {@code 1..4}), four nodes total, still built with the raw constructor for the same reason —
     * low-adder/low-register are a cycle, high-adder/high-register are a cycle, and the low chunk's
     * carry-out feeds the high chunk directly (node-to-node, not through any external pin).
     */
    private static List<Circuit> buildCounterViews(int width, Circuit fullAdder, Circuit dff) {
        if (width <= 4) {
            Circuit adder = buildAdderOfWidth(width, fullAdder);
            Circuit register = buildRegisterEdgeOfWidth(width, dff);
            List<Circuit.Node> nodes = List.of(
                    new Circuit.Node(adder, fiveSlots(i -> i < width ? node(1, i) : Circuit.Source.off(), in(1)),
                            0, 0, 5),
                    new Circuit.Node(register, fiveSlots(i -> i < width ? node(0, i) : Circuit.Source.off(), in(0)),
                            1, 0, 5));
            List<Circuit.Source> outs = new ArrayList<>(Circuit.empty().outputs());
            for (int i = 0; i < width; i++) {
                outs.set(i, node(1, i));
            }
            return List.of(new Circuit(nodes, List.copyOf(outs)));
        }

        int chunk1 = 4;
        int chunk2 = width - 4;
        Circuit adderLow = buildAdderOfWidth(chunk1, fullAdder);
        Circuit registerLow = buildRegisterEdgeOfWidth(chunk1, dff);
        Circuit adderHigh = buildAdderOfWidth(chunk2, fullAdder);
        Circuit registerHigh = buildRegisterEdgeOfWidth(chunk2, dff);

        // Indices in the shared node list: 0=adderLow, 1=registerLow, 2=adderHigh, 3=registerHigh.
        List<Circuit.Node> nodes = List.of(
                new Circuit.Node(adderLow, fiveSlots(i -> node(1, i), in(1)), 0, 0, 5),
                new Circuit.Node(registerLow, fiveSlots(i -> node(0, i), in(0)), 1, 0, 5),
                new Circuit.Node(adderHigh,
                        fiveSlots(i -> i < chunk2 ? node(3, i) : Circuit.Source.off(), node(0, 4)), 2, 0, 5),
                new Circuit.Node(registerHigh,
                        fiveSlots(i -> i < chunk2 ? node(2, i) : Circuit.Source.off(), in(0)), 3, 0, 5));

        List<Circuit.Source> outs0 = new ArrayList<>(Circuit.empty().outputs());
        for (int i = 0; i < 4; i++) {
            outs0.set(i, node(1, i));
        }
        outs0.set(4, node(3, 0));
        Circuit view0 = new Circuit(nodes, List.copyOf(outs0));

        if (chunk2 <= 1) {
            return List.of(view0);
        }

        List<Circuit.Source> outs1 = new ArrayList<>(Circuit.empty().outputs());
        for (int j = 0; j < chunk2 - 1; j++) {
            outs1.set(j, node(3, j + 1));
        }
        Circuit view1 = new Circuit(nodes, List.copyOf(outs1));
        return List.of(view0, view1);
    }

    /** Reassembles the full {@code width}-bit count from one or two views' {@link Circuit.Settled}. */
    private static int readCount(List<Circuit.Settled> states, int width) {
        int bits0 = states.get(0).outputs();
        if (width <= 4) {
            return bits0 & ((1 << width) - 1);
        }
        int count = bits0 & 0b1111;
        count |= ((bits0 >> 4) & 1) << 4;
        if (states.size() > 1) {
            int bits1 = states.get(1).outputs();
            int chunk2 = width - 4;
            for (int j = 0; j < chunk2 - 1; j++) {
                count |= ((bits1 >> j) & 1) << (5 + j);
            }
        }
        return count;
    }

    @Test
    void edgeTriggeredCounterCountsAtEveryWidthFromOneToEightBits() {
        Circuit fullAdder = buildFullAdder();
        Circuit dLatch = buildDLatch();
        Circuit dff = buildDff(dLatch);

        for (int width = 1; width <= 8; width++) {
            List<Circuit> views = buildCounterViews(width, fullAdder, dff);
            List<Circuit> flatViews = new ArrayList<>(views.size());
            for (Circuit view : views) {
                flatViews.add(view.flattened());
            }

            // pin0 = clock (register's own E), pin1 = "+1" (low chunk's carry-in), held true.
            boolean[] idle = {false, true, false, false, false};
            boolean[] risingEdge = {true, true, false, false, false};

            List<Circuit.Settled> states = new ArrayList<>(flatViews.size());
            for (Circuit flat : flatViews) {
                states.add(flat.evaluateStateful(idle, List.of()));
            }

            int modulus = 1 << width;
            int pulses = 2 * modulus + 2;
            Integer previous = null;

            for (int click = 1; click <= pulses; click++) {
                List<Circuit.Settled> afterHigh = new ArrayList<>(flatViews.size());
                for (int k = 0; k < flatViews.size(); k++) {
                    afterHigh.add(flatViews.get(k).evaluateStateful(risingEdge, states.get(k).gateState()));
                }
                List<Circuit.Settled> afterLow = new ArrayList<>(flatViews.size());
                for (int k = 0; k < flatViews.size(); k++) {
                    afterLow.add(flatViews.get(k).evaluateStateful(idle, afterHigh.get(k).gateState()));
                }
                states = afterLow;

                int count = readCount(states, width);
                if (previous != null) {
                    int expected = (previous + 1) % modulus;
                    assertEquals(expected, count,
                            "width " + width + " counter: expected count " + expected + " (mod "
                                    + modulus + ") after pulse " + click + ", following a previous"
                                    + " reading of " + previous);
                }
                previous = count;
            }
        }
    }

    // =================================================================================
    // Group 3: CompiledCircuit's dirty-tracked settling vs. the untouched object-graph
    // evaluator, across random cyclic circuits and many sequential steps
    // =================================================================================
    //
    // design/computer.md Phase 1.3's own risk, stated there and worth restating at the point it's
    // tested: a dirty-tracking settle loop that visits gates in a different order than the
    // original's plain ascending sweep can converge to a *different, still individually valid*
    // stable state for a symmetric latch — not a wrong answer exactly, but a silently changed one,
    // which is exactly the class of bug rule 19 and rule 63 are both about. Circuit#evaluateStateful
    // is untouched by Phase 1.3 and stays the oracle; every circuit here is fed the *same* random
    // input sequence through both evaluators, threading each one's own gateState forward
    // independently, and both the output bits and the full gateState word list must match at every
    // single step - not just the final one, since a scheduling divergence could plausibly self-heal
    // by the time a circuit fully re-settles and only show up mid-transient.

    private static final long CYCLIC_FUZZ_SEED = 20260813L;
    private static final int CYCLIC_CIRCUIT_COUNT = 2000;
    private static final int STEPS_PER_CIRCUIT = 30;

    @Test
    void compiledSettlingMatchesTheObjectGraphEvaluatorAcrossRandomCyclicCircuitsAndSteps() {
        Random rng = new Random(CYCLIC_FUZZ_SEED);
        for (int iteration = 0; iteration < CYCLIC_CIRCUIT_COUNT; iteration++) {
            Circuit circuit = generateCyclicCircuit(rng);
            CompiledCircuit compiled = circuit.compiled();

            List<Long> oldState = List.of();
            List<Long> newState = List.of();
            for (int step = 0; step < STEPS_PER_CIRCUIT; step++) {
                boolean[] inputs = new boolean[Circuit.INPUTS];
                for (int pin = 0; pin < Circuit.INPUTS; pin++) {
                    inputs[pin] = rng.nextBoolean();
                }
                Circuit.Settled viaObjectGraph = circuit.evaluateStateful(inputs, oldState);
                Circuit.Settled viaCompiled = compiled.evaluateStateful(inputs, newState);

                String context = " at seed=" + CYCLIC_FUZZ_SEED + ", circuit iteration=" + iteration
                        + ", step=" + step + ", inputs=" + Arrays.toString(inputs)
                        + "\ncircuit=" + circuit;
                assertEquals(viaObjectGraph.outputs(), viaCompiled.outputs(),
                        "compiled().evaluateStateful() produced different output bits than the"
                                + " object-graph Circuit#evaluateStateful()" + context);
                assertEquals(viaObjectGraph.gateState(), viaCompiled.gateState(),
                        "compiled().evaluateStateful() produced different gate state than the"
                                + " object-graph Circuit#evaluateStateful() - same output bits can"
                                + " still mean a different internal latch resolution waiting to"
                                + " show up on a later step" + context);

                oldState = viaObjectGraph.gateState();
                newState = viaCompiled.gateState();
            }
        }
    }

    /**
     * A flat (no nesting - Phase 1.3 is about settling, not about wiring, which groups 1 and 2
     * already cover), genuinely cyclic circuit: every source may reference any node, including
     * itself or one declared later, which is exactly the shape a latch needs and exactly the shape
     * {@link Circuit#hasLoops()} exists to detect. Built with the raw constructor, not incremental
     * {@code withNode}/{@code linked} calls, for the same reason every other cyclic fixture in this
     * file is: a source may legally point at a node that doesn't exist yet mid-build.
     */
    private static Circuit generateCyclicCircuit(Random rng) {
        int n = 1 + rng.nextInt(Circuit.MAX_NODES);
        List<Circuit.Node> nodes = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Gate gate = randomGate(rng);
            Circuit.Source a = randomAnySource(rng, n);
            Circuit.Source b = gate.isSingleInput() ? Circuit.Source.off() : randomAnySource(rng, n);
            nodes.add(new Circuit.Node(gate, a, b, 0, 0));
        }
        List<Circuit.Source> outputs = new ArrayList<>(Circuit.OUTPUTS);
        for (int o = 0; o < Circuit.OUTPUTS; o++) {
            outputs.add(randomAnySource(rng, n));
        }
        return new Circuit(nodes, outputs);
    }

    /** Any node's output (forward, backward, or self - a cycle is not a special case here), any external pin, or off. */
    private static Circuit.Source randomAnySource(Random rng, int n) {
        int choice = rng.nextInt(n + Circuit.INPUTS + 1);
        if (choice < n) {
            return node(choice);
        }
        if (choice < n + Circuit.INPUTS) {
            return in(choice - n);
        }
        return Circuit.Source.off();
    }
}
