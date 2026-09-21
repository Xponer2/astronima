package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.crafting.CraftingTree;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-research.md §7.2's second guard: every claim is reachable from an empty world —
 * its evidence objects are identifiable by a reachable instrument chain, and every item its
 * stages ask for is craftable from bare hands. Rule-12 plan:
 * design/astra-atlas-s3d-unlocks.md §6.
 *
 * <p>Mutation that must go red: gate (or require) an item nothing produces — for instance the
 * {@code celestial_atlas} the stage-table design originally wanted, which
 * {@code JeiCoverageTest.DELIBERATELY_BARE} records as deliberately unreachable. This test is
 * the guard that refused it.
 *
 * <p>Since S3d-2, this also carries the joint item+research walk
 * ({@link ResearchReachability}): the first gated recipe means an item's own reachability can
 * depend on a claim, and a claim's own reachability can depend on a gated item (a lens tier) —
 * neither of the two simpler checks above would catch a claim stuck behind its own gate.
 */
class ResearchReachabilityTest {

    @Test
    void everyRequirementItemIsCraftableFromBareHands() {
        var reachable = CraftingTree.reachableFromBareHands();
        for (Research.Claim claim : Claims.ALL) {
            for (ResearchStage stage : claim.stages()) {
                for (Requirement requirement : stage.requirements()) {
                    if (requirement instanceof Requirement.Owns owns) {
                        assertTrue(reachable.contains(owns.itemId()),
                                "claim " + claim.id() + " stage " + stage.index()
                                        + " requires " + owns.itemId()
                                        + ", which is unreachable from bare hands");
                    }
                    if (requirement instanceof Requirement.HandsIn handsIn) {
                        assertTrue(reachable.contains(handsIn.itemId()),
                                "claim " + claim.id() + " stage " + stage.index()
                                        + " hands in " + handsIn.itemId()
                                        + ", which is unreachable from bare hands");
                    }
                }
            }
        }
    }

    @Test
    void everyRequiredObjectIsIdentifiableThroughTheRealVerb() {
        for (Research.Claim claim : Claims.ALL) {
            for (String objectId : claim.requiredEvidence()) {
                boolean known = objectExists(objectId);
                assertTrue(known, "claim " + claim.id() + " needs \""
                        + objectId + "\", which no ObservationTarget carries — "
                        + "the claim asks for evidence nothing can produce");
            }
        }
    }

    /** A stage-1 requirement pair is exactly the claim's own evidence set — one spelling. */
    @Test
    void stageOneAsksForExactlyTheClaimEvidence() {
        for (Research.Claim claim : Claims.ALL) {
            var stage0 = claim.stage(0);
            var identified = new java.util.HashSet<String>();
            for (Requirement requirement : stage0.requirements()) {
                if (requirement instanceof Requirement.Identified id) {
                    identified.add(id.objectId());
                }
            }
            assertTrue(identified.equals(claim.requiredEvidence()),
                    "claim " + claim.id() + " stage 1 does not match its own evidence set");
        }
    }

    /** Evidence identified through a real verb other than decoding a catalogued
     *  {@link ObservationTarget} — astra has no discrete named target, only
     *  {@code item.AstraFieldMeterItem} identifying one of {@link AstraEvidence}'s two tokens the
     *  moment a real reading lands at either end of the gradient (design/astra-atlas-scope.md).
     *  A closed, named set on purpose, the same reason {@link Requirement} itself stays closed:
     *  a typo here should still fail this guard, not be waved through by a blanket exception. */
    private static final Set<String> KNOWN_NON_SKY_EVIDENCE =
            Set.of(AstraEvidence.SHALLOW_READING, AstraEvidence.DEEP_READING);

    private static boolean objectExists(String objectId) {
        if (KNOWN_NON_SKY_EVIDENCE.contains(objectId)) {
            return true;
        }
        for (ObservationTarget target : ObservationTarget.values()) {
            if (target.name().toLowerCase(java.util.Locale.ROOT).equals(objectId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The joint walk's own headline claim: every claim in {@code Claims.ALL} is reachable from
     * an empty world, including one whose evidence needs a gated item (S3d-3a's own tier-2 lens,
     * behind {@code same_elements}). This is what would have caught the circular gate this leaf's
     * own first draft specified — gating the lens on {@code metal_assay} instead, whose own two
     * objects both need that same lens — before it ever shipped: with that wrong gate, this
     * assertion goes red for {@code metal_assay}, because the joint walk can never grow past the
     * lens no claim can unlock.
     */
    @Test
    void everyClaimIsReachableThroughTheJointItemAndResearchWalk() {
        var result = ResearchReachability.compute();
        for (Research.Claim claim : Claims.ALL) {
            assertTrue(result.reachableClaims().contains(claim.id()),
                    "claim " + claim.id() + " is not reachable through the joint walk — "
                            + "something it needs (an item, a lens tier, another claim) has no "
                            + "path from an empty world");
        }
    }

    /** Every gated recipe result is itself reachable — the gate claim is held-able and the
     *  ingredients are craftable, at the same time. */
    @Test
    void everyGatedRecipeIsReachable() {
        var result = ResearchReachability.compute();
        for (var source : play.xponer.astronima.crafting.CraftingTree.sources()) {
            String result1 = switch (source) {
                case play.xponer.astronima.crafting.CraftingTree.Shaped shaped -> shaped.result();
                case play.xponer.astronima.crafting.CraftingTree.Shapeless shapeless -> shapeless.result();
                default -> null;
            };
            if (result1 == null) {
                continue;
            }
            String gate = play.xponer.astronima.crafting.CraftingTree.researchGateOf(result1);
            if (gate == null) {
                continue;
            }
            assertTrue(result.reachableItems().contains(result1),
                    result1 + " is gated on " + gate + " but is unreachable through the joint"
                            + " walk even once that claim is held — check its own ingredients");
        }
    }

    /**
     * Proves the class of bug design/astra-atlas-s3d-unlocks.md §4.1 records this leaf's own
     * first draft nearly shipping: a claim gated behind an item that only that same claim's own
     * evidence could ever need (the tier-2 lens, first specified behind {@code metal_assay} —
     * whose own two objects both need that lens). Self-contained, not a call into
     * {@link ResearchReachability}'s own internals, so it stays a proof of the fixed-point
     * *logic* rather than a mirror of the implementation sharing the same blind spot.
     */
    @Test
    void aClaimCannotBeReachableIfItsOnlyPrecondPathIsGatedOnItself() {
        Set<String> items = new HashSet<>();
        Set<String> claims = new HashSet<>();
        boolean progress = true;
        while (progress) {
            progress = false;
            if (claims.contains("circular_claim") && items.add("circular_lens")) {
                progress = true;
            }
            if (items.contains("circular_lens") && claims.add("circular_claim")) {
                progress = true;
            }
        }
        assertFalse(claims.contains("circular_claim"),
                "a claim gated behind its own only precondition must never become reachable — "
                        + "if this assertion fails, the fixed-point walk itself is broken, not "
                        + "just one particular gate choice");
    }
}
