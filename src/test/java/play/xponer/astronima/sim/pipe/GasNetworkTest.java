package play.xponer.astronima.sim.pipe;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Gas;
import play.xponer.astronima.sim.GasMixture;
import play.xponer.astronima.sim.RoomState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The invariants a plumbing system is worthless without: it must conserve gas, it must
 * not depend on the order pipes were placed, and it must settle rather than oscillate.
 */
class GasNetworkTest {
    private static final double ROOM_TEMP_K = 293.15;

    private static RoomState room(long id, int volumeBlocks, double oxygenMoles) {
        GasMixture mixture = new GasMixture();
        mixture.add(Gas.OXYGEN, oxygenMoles);
        return new RoomState(id, volumeBlocks, mixture, ROOM_TEMP_K);
    }

    private static RoomState empty(long id, int volumeBlocks) {
        return new RoomState(id, volumeBlocks, new GasMixture(), ROOM_TEMP_K);
    }

    // ------------------------------------------------------------- conservation

    /**
     * Nothing is created or destroyed by moving it around. Asserted over many ticks
     * because a per-tick rounding error is exactly the kind of leak that only shows up
     * after an hour of play.
     */
    @Test
    void gasIsConservedAcrossTheWholeNetwork() {
        GasNetwork network = new GasNetwork();
        int a = network.addNode(room(1, 20, 40));
        int b = network.addNode(empty(2, 20));
        int c = network.addNode(empty(3, 60));
        network.connectBlocks(a, b, 3);
        network.connectBlocks(b, c, 5);

        double before = network.totalMoles();
        for (int tick = 0; tick < 5000; tick++) {
            network.tick(0.05);
        }
        assertEquals(before, network.totalMoles(), before * 1e-9,
                "a pipe network must not leak or invent gas");
    }

    /** No node may ever hold a negative amount of anything. */
    @Test
    void noNodeEverGoesNegative() {
        GasNetwork network = new GasNetwork();
        int a = network.addNode(room(1, 5, 2));
        int b = network.addNode(empty(2, 200));
        int c = network.addNode(empty(3, 200));
        // Two wide, fast routes out of one tiny node: the case most likely to overdraw.
        network.connect(a, b, Conduit.conductance(0.2, 1.0));
        network.connect(a, c, Conduit.conductance(0.2, 1.0));

        for (int tick = 0; tick < 2000; tick++) {
            network.tick(0.05);
            for (RoomState node : network.nodes()) {
                for (Gas gas : Gas.values()) {
                    assertTrue(node.gases().get(gas) >= 0,
                            "node held a negative amount of " + gas);
                }
            }
        }
    }

    /**
     * Conservation and the negative-clamp are in tension, and this is where they meet.
     *
     * <p>Every edge is computed from the same start-of-tick snapshot, so several wide
     * pipes out of one small node can each independently decide to take most of what is
     * there. The clamp that stops a node going negative would then quietly destroy the
     * excess — mass lost, no error, discoverable only as a habitat that slowly empties.
     */
    @Test
    void gasIsConservedEvenWhenSeveralWidePipesDrainOneSmallNode() {
        GasNetwork network = new GasNetwork();
        int tiny = network.addNode(room(1, 1, 5));
        double wide = Conduit.conductance(0.25, 1.0);
        for (int sink = 0; sink < 4; sink++) {
            network.connect(tiny, network.addNode(empty(2 + sink, 100)), wide);
        }

        double before = network.totalMoles();
        network.tick(10.0);
        assertEquals(before, network.totalMoles(), before * 1e-9,
                "the clamp that prevents negative gas must not destroy any");
    }

    // -------------------------------------------------------- order independence

    /**
     * The invariant that stops plumbing being maddening: two pipes into one tank must
     * behave the same however they were placed. Block placement order is invisible, so
     * depending on it would be an unfixable bug from the player's side.
     */
    @Test
    void theResultDoesNotDependOnTheOrderPipesWerePlaced() {
        List<Double> results = new ArrayList<>();

        for (int permutation = 0; permutation < 6; permutation++) {
            GasNetwork network = new GasNetwork();
            int source = network.addNode(room(1, 30, 60));
            int hub = network.addNode(empty(2, 10));
            int sinkA = network.addNode(empty(3, 25));
            int sinkB = network.addNode(empty(4, 25));

            List<int[]> connections = new ArrayList<>(List.of(
                    new int[] {source, hub, 2},
                    new int[] {hub, sinkA, 4},
                    new int[] {hub, sinkB, 4}));
            Collections.rotate(connections, permutation);
            if (permutation % 2 == 1) {
                Collections.reverse(connections);
            }
            for (int[] connection : connections) {
                network.connectBlocks(connection[0], connection[1], connection[2]);
            }

            for (int tick = 0; tick < 500; tick++) {
                network.tick(0.05);
            }
            results.add(network.nodes().get(sinkA).gases().get(Gas.OXYGEN));
        }

        double first = results.get(0);
        for (double result : results) {
            assertEquals(first, result, first * 1e-9,
                    "placement order changed the outcome: " + results);
        }
    }

    /** Symmetric topology must give symmetric results, for the same reason. */
    @Test
    void identicalBranchesFillIdentically() {
        GasNetwork network = new GasNetwork();
        int source = network.addNode(room(1, 40, 80));
        int left = network.addNode(empty(2, 20));
        int right = network.addNode(empty(3, 20));
        network.connectBlocks(source, left, 3);
        network.connectBlocks(source, right, 3);

        for (int tick = 0; tick < 400; tick++) {
            network.tick(0.05);
        }
        assertEquals(network.nodes().get(left).gases().get(Gas.OXYGEN),
                network.nodes().get(right).gases().get(Gas.OXYGEN), 1e-9,
                "two identical branches must fill identically");
    }

    // ----------------------------------------------------------------- settling

    /**
     * Equilibrium is equal <em>concentration</em>, not equal moles — a tank twice the
     * size ends up holding twice the gas.
     */
    @Test
    void gasSettlesToEqualConcentrationNotEqualMoles() {
        GasNetwork network = new GasNetwork();
        int small = network.addNode(room(1, 10, 90));
        int large = network.addNode(empty(2, 20));
        network.connectBlocks(small, large, 1);

        for (int tick = 0; tick < 20000; tick++) {
            network.tick(0.05);
        }
        double smallMoles = network.nodes().get(small).gases().get(Gas.OXYGEN);
        double largeMoles = network.nodes().get(large).gases().get(Gas.OXYGEN);
        assertEquals(2.0, largeMoles / smallMoles, 1e-4,
                "twice the volume should settle holding twice the gas");
    }

    /** It must approach equilibrium, never overshoot and oscillate around it. */
    @Test
    void aHugeStepStillCannotOvershoot() {
        GasNetwork network = new GasNetwork();
        int a = network.addNode(room(1, 10, 100));
        int b = network.addNode(empty(2, 10));
        network.connect(a, b, Conduit.conductance(0.3, 1.0));

        // One absurd step: exponential relaxation must still land short of equilibrium.
        network.tick(10_000);
        double aMoles = network.nodes().get(a).gases().get(Gas.OXYGEN);
        double bMoles = network.nodes().get(b).gases().get(Gas.OXYGEN);
        assertTrue(aMoles >= 0 && bMoles >= 0, "overshoot produced negative gas");
        assertEquals(50, aMoles, 0.5, "equal volumes should settle to equal shares");
    }

    /** A wider pipe fills a room faster, which is the whole point of pipe sizing. */
    @Test
    void widerPipesFillFaster() {
        double narrow = filledAfter(Conduit.conductance(0.02, 5.0));
        double wide = filledAfter(Conduit.conductance(0.04, 5.0));
        assertTrue(wide > narrow * 2,
                "a pipe of twice the radius should fill far faster: " + wide + " vs " + narrow);
    }

    private static double filledAfter(double conductance) {
        GasNetwork network = new GasNetwork();
        int source = network.addNode(room(1, 50, 200));
        int sink = network.addNode(empty(2, 20));
        network.connect(source, sink, conductance);
        for (int tick = 0; tick < 20; tick++) {
            network.tick(0.05);
        }
        return network.nodes().get(sink).gases().get(Gas.OXYGEN);
    }

    // ------------------------------------------------------------- degenerate

    @Test
    void anUnconnectedNetworkDoesNothing() {
        GasNetwork network = new GasNetwork();
        network.addNode(room(1, 10, 20));
        double before = network.totalMoles();
        network.tick(0.05);
        assertEquals(before, network.totalMoles(), 1e-12);
    }

    @Test
    void aPipeToItselfIsRejected() {
        GasNetwork network = new GasNetwork();
        int a = network.addNode(room(1, 10, 20));
        network.connectBlocks(a, a, 3);
        assertTrue(network.edges().isEmpty(), "a pipe from a node to itself is not a pipe");
    }

    @Test
    void aBlockedRunMovesNothing() {
        GasNetwork network = new GasNetwork();
        int a = network.addNode(room(1, 10, 20));
        int b = network.addNode(empty(2, 10));
        network.connect(a, b, 0);
        network.tick(0.05);
        assertEquals(0.0, network.nodes().get(b).gases().get(Gas.OXYGEN), 1e-12);
    }
}
