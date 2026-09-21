package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The mesh, against answers that come from Ohm rather than from this code.
 *
 * <p>Every figure here is one a first-year textbook gives, which is the point: a solver checked
 * against its own output is a very confident tautology.
 */
class ResistorNetworkTest {

    private static final double CLOSE = 1e-6;

    @Test
    void resistorsEndToEndAdd() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 1.0);
        mesh.link(1, 2, 1.0);
        mesh.link(2, 3, 1.0);
        assertEquals(3.0, mesh.resistanceBetween(0, 3), CLOSE);
    }

    /**
     * <strong>The one that was backwards.</strong>
     *
     * <p>Two conductors side by side between the same two points are half the resistance, and the
     * shipped model made them twice it — so a player adding a second wire to a run that was
     * overheating made it worse, which is the exact opposite of the correct fix.
     */
    @Test
    void twoConductorsSideBySideAreHalfTheResistance() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 2.0);
        mesh.link(0, 1, 2.0);
        assertEquals(1.0, mesh.resistanceBetween(0, 1), CLOSE);

        ResistorNetwork viaPaths = new ResistorNetwork();
        viaPaths.link(0, 1, 1.0);
        viaPaths.link(1, 3, 1.0);
        viaPaths.link(0, 2, 1.0);
        viaPaths.link(2, 3, 1.0);
        assertEquals(1.0, viaPaths.resistanceBetween(0, 3), CLOSE,
                "two equal two-ohm paths between the same ends are one ohm, not four");
    }

    /**
     * <strong>A spur that goes nowhere costs nothing.</strong>
     *
     * <p>Current cannot enter a dead end — it would have to come back out the way it went in. The
     * shipped model charged for every pixel in the network, so the stub left over from a route that
     * was abandoned quietly made the whole run worse.
     */
    @Test
    void aDeadEndCarriesNothingAndCostsNothing() {
        ResistorNetwork plain = new ResistorNetwork();
        plain.link(0, 1, 1.0);
        plain.link(1, 2, 1.0);

        ResistorNetwork spurred = new ResistorNetwork();
        spurred.link(0, 1, 1.0);
        spurred.link(1, 2, 1.0);
        spurred.link(1, 3, 1.0);      // a stub off the middle
        spurred.link(3, 4, 1.0);      // and it keeps going, to nowhere

        assertEquals(plain.resistanceBetween(0, 2), spurred.resistanceBetween(0, 2), CLOSE);
    }

    /**
     * <strong>A bridge, which is why this is a solver and not a reducer.</strong>
     *
     * <p>Cross-connect two runs in the middle and the shape is a Wheatstone bridge: not series, not
     * parallel, not reducible to either by any amount of collapsing. A reducer would refuse it or
     * quietly answer something else. The figure comes from solving G·v = i by hand.
     */
    @Test
    void anUnbalancedBridgeIsSolvedNotReduced() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 2.0);
        mesh.link(0, 2, 3.0);
        mesh.link(1, 3, 4.0);
        mesh.link(2, 3, 1.0);
        mesh.link(1, 2, 5.0);         // the bridge arm
        assertEquals(2.2666667, mesh.resistanceBetween(0, 3), 1e-6);
    }

    /**
     * A balanced bridge carries nothing across its middle, so the arm may as well not be there.
     *
     * <p>Worth its own case because it is the one shape where a wrong solver still looks plausible:
     * the answer equals the series-parallel answer, and only the unbalanced case above tells them
     * apart.
     */
    @Test
    void aBalancedBridgeIgnoresItsOwnArm() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 1.0);
        mesh.link(0, 2, 1.0);
        mesh.link(1, 3, 1.0);
        mesh.link(2, 3, 1.0);
        mesh.link(1, 2, 7.0);
        assertEquals(1.0, mesh.resistanceBetween(0, 3), CLOSE);
    }

    @Test
    void twoPiecesOfWireThatDoNotTouchAreNotConnected() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 1.0);
        mesh.link(2, 3, 1.0);
        assertEquals(ResistorNetwork.DISCONNECTED, mesh.resistanceBetween(0, 3));
        assertEquals(ResistorNetwork.DISCONNECTED, mesh.resistanceBetween(0, 9));
    }

    @Test
    void aPointIsNoDistanceFromItself() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 5.0);
        assertEquals(0.0, mesh.resistanceBetween(0, 0));
    }

    /** A bridging part joins its two ends and adds nothing worth measuring beside metres of wire. */
    @Test
    void aBondedPairIsEffectivelyOnePoint() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 1.0);
        mesh.bond(1, 2);
        mesh.link(2, 3, 1.0);
        assertEquals(2.0, mesh.resistanceBetween(0, 3), 1e-4);
    }

    // ---------------------------------------------------------------- who carries what

    @Test
    void everythingInOneLineCarriesTheWholeCurrent() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 1.0);
        mesh.link(1, 2, 4.0);
        mesh.link(2, 3, 0.25);
        double[] share = mesh.shareOfCurrent(0, 3);
        for (double each : share) {
            assertEquals(1.0, each, CLOSE, "a series link carries all of it, whatever its size");
        }
    }

    /**
     * <strong>An equal pair halves, and that is the fix a player expects to work.</strong>
     *
     * <p>Both wires were being marked with the whole current, so each was heated as if it were
     * alone — four times over, because I²R — and the instrument said the second wire had not
     * helped.
     */
    @Test
    void anEqualPairSharesTheCurrentInHalf() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 2.0);
        mesh.link(0, 1, 2.0);
        double[] share = mesh.shareOfCurrent(0, 1);
        assertEquals(0.5, share[0], CLOSE);
        assertEquals(0.5, share[1], CLOSE);
    }

    /**
     * <strong>An unequal pair does not.</strong> Current divides by conductance, so the short way
     * takes most of it — which is why bolting a long detour beside a short run barely helps, and
     * why the short one is the one that gets hot.
     */
    @Test
    void anUnequalPairDividesByConductanceNotEvenly() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 1.0);
        mesh.link(0, 1, 3.0);
        double[] share = mesh.shareOfCurrent(0, 1);
        assertEquals(0.75, share[0], CLOSE, "the low-resistance path takes three quarters");
        assertEquals(0.25, share[1], CLOSE);
    }

    @Test
    void nothingAtAllFlowsIntoADeadEnd() {
        ResistorNetwork mesh = new ResistorNetwork();
        mesh.link(0, 1, 1.0);
        mesh.link(1, 2, 1.0);
        mesh.link(1, 3, 1.0);         // the spur
        mesh.link(3, 4, 1.0);
        double[] share = mesh.shareOfCurrent(0, 2);
        assertEquals(1.0, share[0], CLOSE);
        assertEquals(1.0, share[1], CLOSE);
        assertEquals(0.0, share[2], CLOSE, "current entered a dead end, which has nowhere to go");
        assertEquals(0.0, share[3], CLOSE);
    }

    /**
     * <strong>Power balance, asserted as a property rather than as a repetition (rule 19).</strong>
     *
     * <p>On a bridge there is no textbook figure to look up per branch, and writing down whatever
     * this code produces would be a tautology dressed as a test. What is true of <em>any</em>
     * correct division is that the heat made in all the branches equals the heat made by the whole:
     * {@code Σ Iᵢ²Rᵢ = I²R}. Get the split wrong by any amount and the two sides part company.
     *
     * <p>Checked over three shapes, ending with the unbalanced bridge — the one whose branch
     * currents cannot be guessed and which is exactly what a player builds by cross-connecting two
     * runs.
     */
    @Test
    void theBranchesMakeExactlyAsMuchHeatAsTheWhole() {
        int[][][] shapes = {
            {{0, 1}, {1, 2}, {2, 3}},                                  // one line
            {{0, 1}, {0, 1}, {0, 1}},                                  // three side by side
            {{0, 1}, {0, 2}, {1, 3}, {2, 3}, {1, 2}},                  // an unbalanced bridge
        };
        double[][] resistances = {
            {1.0, 4.0, 0.25},
            {1.0, 2.0, 6.0},
            {2.0, 3.0, 4.0, 1.0, 5.0},
        };
        for (int shape = 0; shape < shapes.length; shape++) {
            ResistorNetwork mesh = new ResistorNetwork();
            for (int i = 0; i < shapes[shape].length; i++) {
                mesh.link(shapes[shape][i][0], shapes[shape][i][1], resistances[shape][i]);
            }
            int sink = shape == 1 ? 1 : 3;
            double[] share = mesh.shareOfCurrent(0, sink);
            double inBranches = 0;
            for (int i = 0; i < share.length; i++) {
                inBranches += share[i] * share[i] * resistances[shape][i];
            }
            assertEquals(mesh.resistanceBetween(0, sink), inBranches, 1e-9,
                    "shape " + shape + " divides the current in a way that makes the wrong amount"
                            + " of heat, so whatever it is, it is not this circuit");
        }
    }

    /** Every amp that goes in at the source leaves it, and arrives at the sink. */
    @Test
    void theSourceAndTheSinkEachSeeExactlyWhatWasPushedIn() {
        ResistorNetwork mesh = new ResistorNetwork();
        int[][] links = {{0, 1}, {0, 2}, {1, 3}, {2, 3}, {1, 2}};
        double[] ohms = {2.0, 3.0, 4.0, 1.0, 5.0};
        for (int i = 0; i < links.length; i++) {
            mesh.link(links[i][0], links[i][1], ohms[i]);
        }
        double[] share = mesh.shareOfCurrent(0, 3);
        double leavingSource = 0;
        double arriving = 0;
        for (int i = 0; i < links.length; i++) {
            if (links[i][0] == 0 || links[i][1] == 0) {
                leavingSource += share[i];
            }
            if (links[i][0] == 3 || links[i][1] == 3) {
                arriving += share[i];
            }
        }
        assertEquals(1.0, leavingSource, 1e-9);
        assertEquals(1.0, arriving, 1e-9);
        assertTrue(share[4] > 0, "the bridge arm carried nothing, so this is not a bridge");
    }

    /**
     * <strong>A run the size of a base's trunk reduces to one resistor and never sees the matrix.</strong>
     *
     * <p>The reduction is not a nicety. Two thousand pixels of conductor is a two-thousand-square
     * matrix, which is four million doubles and eight billion operations — twenty times a second,
     * per consumer. Collapsing the series chain first turns it into one resistor and one division.
     *
     * <p>So this is a timing assertion, deliberately. The bound is one second against work that
     * takes microseconds once the chain has collapsed — a thousandfold margin, which is not
     * measuring the machine. What it measures is whether the chain collapsed at all: it does not,
     * and a two-thousand-square elimination lands at a second or two, which is a frame budget spent
     * forty times over.
     *
     * <p>Five seconds was the first bound and it was <strong>too generous to catch anything</strong>
     * — the unreduced solve fitted inside it and the mutation stayed green. A timing guard whose
     * bound is above the failure it is guarding against is decoration.
     */
    @Test
    void aRunTheLengthOfABaseStillAnswers() {
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(1), () -> {
            ResistorNetwork mesh = new ResistorNetwork();
            int last = 0;
            for (int i = 0; i < 2000; i++) {
                mesh.link(i, i + 1, 0.001);
                last = i + 1;
            }
            assertEquals(2.0, mesh.resistanceBetween(0, last), 1e-9);
        });
    }

    /**
     * <strong>And a trunk hung with abandoned stubs, which is what pruning is for.</strong>
     *
     * <p>Pruning a dead end changes no answer — the solver gets a spur right whether or not the
     * spur is there, and a mutation removing the prune stays green on every other test in this
     * file. <em>That is the correct outcome and it is recorded rather than hidden.</em> What
     * pruning changes is the size of the problem, and a stub is the single most common thing left
     * behind by a route a player changed their mind about.
     *
     * <p>A spine with a stub on every node cannot collapse at all until the stubs go: the stub is
     * degree one, so it is not a chain, and the spine node it hangs off is degree three, so it is
     * not one either. Four thousand nodes reach the matrix, and the matrix is where the frame goes.
     */
    @Test
    void aTrunkHungWithAbandonedStubsStillAnswers() {
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(1), () -> {
            ResistorNetwork mesh = new ResistorNetwork();
            int spine = 2000;
            for (int i = 0; i < spine; i++) {
                mesh.link(i, i + 1, 0.001);
                mesh.link(i, spine + 1 + i, 0.001);      // a stub to nowhere off every node
            }
            assertEquals(2.0, mesh.resistanceBetween(0, spine), 1e-9);
        });
    }

    /** Reduction order must not decide the answer, or a relog changes a run's resistance. */
    @Test
    void theSameMeshAnswersTheSameWhicheverWayItIsBuilt() {
        ResistorNetwork forwards = new ResistorNetwork();
        ResistorNetwork backwards = new ResistorNetwork();
        int[][] links = {{0, 1}, {1, 2}, {2, 3}, {0, 4}, {4, 3}, {1, 4}, {2, 4}};
        double[] ohms = {1.5, 2.5, 0.5, 3.0, 1.0, 4.0, 2.0};
        for (int i = 0; i < links.length; i++) {
            forwards.link(links[i][0], links[i][1], ohms[i]);
        }
        for (int i = links.length - 1; i >= 0; i--) {
            backwards.link(links[i][1], links[i][0], ohms[i]);
        }
        double one = forwards.resistanceBetween(0, 3);
        double other = backwards.resistanceBetween(0, 3);
        assertEquals(one, other, 1e-9);
        assertTrue(one > 0 && Double.isFinite(one), "the mesh answered " + one);
    }
}
