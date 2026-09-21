package play.xponer.astronima.sim.tool;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The wear rules, and the softlock invariant they exist to guarantee.
 */
class ToolWearTest {

    // ------------------------------------------------------- Archard's equation

    /**
     * The whole reason forging quality matters after the forge: wear rate is inversely
     * proportional to hardness, so a well-worked head lasts proportionally longer.
     */
    @Test
    void wearRateIsInverselyProportionalToHardness() {
        double soft = ToolWear.wearPerBlock(0.3, 1.0);
        double hard = ToolWear.wearPerBlock(0.9, 1.0);
        assertEquals(3.0, soft / hard, 0.01,
                "tripling hardness should third the wear rate");
    }

    @Test
    void harderToolsLastProportionallyLonger() {
        double poor = ToolWear.lifeInBlocks(0.3);
        double good = ToolWear.lifeInBlocks(0.9);
        assertTrue(good > poor * 2.5,
                "a well-forged head should be several times longer-lived: "
                        + good + " vs " + poor);
    }

    /** Harder rock wears a tool faster, in proportion to how hard it is. */
    @Test
    void heavierWorkWearsFaster() {
        double light = ToolWear.wearPerBlock(0.6, 1.0);
        double heavy = ToolWear.wearPerBlock(0.6, 2.0);
        assertEquals(2.0, heavy / light, 1e-9);
    }

    /**
     * A tool's life should be a serious dig, not a novelty. If a freshly forged pickaxe
     * cannot clear a decent tunnel, forging is a chore rather than an investment.
     */
    @Test
    void awellForgedToolLastsASeriousDig() {
        double blocks = ToolWear.lifeInBlocks(0.8);
        assertTrue(blocks > 400 && blocks < 3000,
                "a good head should cut hundreds of blocks, got " + blocks);
    }

    // ---------------------------------------------------- the green compact

    /**
     * The improvised rung has to be clearly worse than the forged one, or there is no
     * reason to ever build a forge.
     */
    @Test
    void aPressedHeadIsMarkedlyWorseThanAForgedOne() {
        ToolHead pressed = ToolHead.pressed();
        ToolHead forged = ToolHead.forged(0.8, false);

        assertTrue(forged.remainingLifeInBlocks() > pressed.remainingLifeInBlocks() * 3,
                "forging properly should be worth several times the tool life: "
                        + forged.remainingLifeInBlocks() + " vs "
                        + pressed.remainingLifeInBlocks());
    }

    /** But it is a real tool, reachable within minutes, not a token. */
    @Test
    void aPressedHeadIsStillWorthMaking() {
        ToolHead pressed = ToolHead.pressed();
        assertEquals(ToolWear.Edge.SHARP, pressed.condition());
        assertTrue(pressed.remainingLifeInBlocks() > 50,
                "an improvised tool should still clear a useful amount of rock, got "
                        + pressed.remainingLifeInBlocks());
    }

    /**
     * Pressing admits of no skill, so every green compact is the same. The way to a
     * better tool is the forge, not more careful pressing.
     */
    @Test
    void everyPressedHeadIsIdentical() {
        assertEquals(ToolHead.pressed(), ToolHead.pressed());
        assertEquals(ToolHead.GREEN_COMPACT_HARDNESS, ToolHead.pressed().hardness(), 1e-9);
    }

    // ------------------------------------------------- the softlock invariant

    /**
     * The invariant, asserted rather than argued.
     *
     * <p>No amount of use, on any tool, at any hardness, can produce something that
     * does not cut. A player who loses everything but one spent pickaxe can still get
     * back to metal, slowly.
     */
    @Test
    void noAmountOfUseEverProducesAToolThatCannotCut() {
        for (double hardness = 0.0; hardness <= 1.0; hardness += 0.05) {
            ToolHead head = ToolHead.forged(hardness, true);
            for (int block = 0; block < 100_000; block++) {
                head = head.mine(5.0); // punishing rock, every block
            }
            assertTrue(head.speedMultiplier() >= ToolWear.SPENT_SPEED,
                    "a fully spent head at hardness " + hardness
                            + " stopped cutting: " + head.speedMultiplier());
            assertTrue(head.speedMultiplier() > 0,
                    "speed reached zero, which is a softlock");
        }
    }

    /** And the tool still exists — there is no state in which it is gone. */
    @Test
    void aSpentToolIsStillATool() {
        ToolHead head = ToolHead.forged(0.5, false);
        for (int block = 0; block < 100_000; block++) {
            head = head.mine(1.0);
        }
        assertEquals(ToolWear.Edge.SPENT, head.condition());
        assertEquals(0.0, head.edge(), 1e-9);
        assertTrue(head.speedMultiplier() > 0);
    }

    // ------------------------------------------------------------- blunting

    @Test
    void theEdgePassesThroughEveryBandInOrder() {
        ToolHead head = ToolHead.forged(0.7, false);
        ToolWear.Edge previous = ToolWear.Edge.SHARP;
        int transitions = 0;
        for (int block = 0; block < 100_000 && head.condition() != ToolWear.Edge.SPENT; block++) {
            head = head.mine(1.0);
            if (head.condition() != previous) {
                assertTrue(head.condition().ordinal() == previous.ordinal() + 1,
                        "edge skipped a band: " + previous + " to " + head.condition());
                previous = head.condition();
                transitions++;
            }
        }
        assertEquals(3, transitions, "should pass sharp - dulled - blunt - spent");
    }

    @Test
    void aSharpToolCutsAtFullSpeed() {
        assertEquals(1.0, ToolWear.speedMultiplier(ToolWear.SHARP), 1e-9);
    }

    /** Slower as it blunts, monotonically, with no band where wear helps. */
    @Test
    void speedFallsMonotonicallyWithTheEdge() {
        double previous = Double.MAX_VALUE;
        for (double edge = 1.0; edge >= 0; edge -= 0.01) {
            double speed = ToolWear.speedMultiplier(edge);
            assertTrue(speed <= previous, "a blunter tool cut faster at edge " + edge);
            previous = speed;
        }
    }

    // -------------------------------------------------------------- chipping

    /**
     * Over-working metal is a mistake you live with rather than one you see at the
     * forge: a cracked head holds its edge and then loses a piece of it.
     */
    @Test
    void crackedHeadsChipAndSoundHeadsDoNot() {
        ToolHead sound = ToolHead.forged(0.7, false);
        ToolHead brittle = ToolHead.forged(0.7, true);
        for (int block = 0; block < 300; block++) {
            sound = sound.mine(1.0);
            brittle = brittle.mine(1.0);
        }
        assertTrue(sound.edge() > 0, "the test must compare tools that still have an edge");
        assertTrue(brittle.edge() < sound.edge(),
                "a cracked head should be worse off after the same work: "
                        + brittle.edge() + " vs " + sound.edge());
    }

    /** But chipping is partial. Even a brittle tool never fails outright. */
    @Test
    void chippingIsNeverFatal() {
        assertTrue(ToolWear.chip(0.05) >= 0);
        assertEquals(0.0, ToolWear.chip(0.0), 1e-9);
    }

    // ---------------------------------------------------------- resharpening

    @Test
    void grindingRestoresTheEdgeCompletely() {
        ToolHead head = ToolHead.forged(0.6, false);
        for (int block = 0; block < 500; block++) {
            head = head.mine(1.0);
        }
        assertTrue(head.edge() < ToolWear.SHARP);

        ToolHead ground = head.resharpen();
        assertEquals(ToolWear.SHARP, ground.edge(), 1e-9);
        assertEquals(head.resharpenings() - 1, ground.resharpenings());
    }

    /** Finite, because grinding removes material. A head becomes a stub. */
    @Test
    void grindingRunsOut() {
        ToolHead head = ToolHead.forged(0.6, false);
        for (int life = 0; life < ToolHead.MAX_RESHARPENINGS; life++) {
            for (int block = 0; block < 5000; block++) {
                head = head.mine(1.0);
            }
            head = head.resharpen();
        }
        for (int block = 0; block < 5000; block++) {
            head = head.mine(1.0);
        }
        assertEquals(0, head.resharpenings());
        assertTrue(!head.canResharpen(), "a stub should have nothing left to grind");
    }

    /** And a stub is still a working tool, not a dead one. */
    @Test
    void aStubStillCuts() {
        ToolHead stub = new ToolHead(0.0, 0.6, false, 0);
        assertEquals(stub, stub.resharpen(), "grinding a stub should be a no-op");
        assertTrue(stub.speedMultiplier() >= ToolWear.SPENT_SPEED);
    }

    /** Grinding a sharp tool wastes a life, so it is refused. */
    @Test
    void thereIsNoPointGrindingASharpEdge() {
        ToolHead fresh = ToolHead.forged(0.6, false);
        assertTrue(!fresh.canResharpen());
        assertEquals(ToolHead.MAX_RESHARPENINGS, fresh.resharpen().resharpenings());
    }

    // ------------------------------------------------------- remaining life

    /**
     * The number that makes forging legible, so it has to count the grinds too.
     */
    @Test
    void remainingLifeCountsEveryGrindLeft() {
        ToolHead fresh = ToolHead.forged(0.8, false);
        double oneLife = ToolWear.lifeInBlocks(0.8);
        assertEquals(oneLife * (1 + ToolHead.MAX_RESHARPENINGS),
                fresh.remainingLifeInBlocks(), oneLife * 0.02);
    }

    @Test
    void remainingLifeFallsAsYouWork() {
        ToolHead head = ToolHead.forged(0.7, false);
        double before = head.remainingLifeInBlocks();
        for (int block = 0; block < 200; block++) {
            head = head.mine(1.0);
        }
        assertTrue(head.remainingLifeInBlocks() < before);
        assertTrue(head.remainingLifeInBlocks() >= 0, "life must never read negative");
    }

    /** A record's bounds must hold whatever is handed to it. */
    @Test
    void stateStaysInRange() {
        ToolHead absurd = new ToolHead(5.0, 9.0, false, -4);
        assertEquals(ToolWear.SHARP, absurd.edge(), 1e-9);
        assertEquals(1.0, absurd.hardness(), 1e-9);
        assertEquals(0, absurd.resharpenings());
    }
}
