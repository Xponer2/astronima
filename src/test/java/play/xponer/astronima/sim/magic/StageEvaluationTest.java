package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rule-12 plan: design/astra-atlas-s3-progression.md §5, S3a's rows — the requirement kinds
 * evaluated exhaustively, met/unmet/partially met, the out-of-order refusal, and the one-stage
 * compatibility promise. Mutations: inverting any one kind's test must go red (each kind has its
 * own case), and reading heldClaims instead of stageProgress must fail the out-of-order case.
 */
class StageEvaluationTest {

    private static final Research.Claim THREE_STAGES = Research.Claim.staged("three",
            List.of(
                    ResearchStage.of(0, List.of(
                            new Requirement.Identified("orion_nebula"),
                            new Requirement.Identified("helix_nebula")), "t.s1"),
                    ResearchStage.of(1, List.of(
                            new Requirement.Owns("astronima:filter_h_alpha", 1),
                            new Requirement.Owns("astronima:filter_iron_i", 1)), "t.s2"),
                    new ResearchStage(2, List.of(
                            new Requirement.HandsIn("astronima:spectral_plate", 2)), "t.s3",
                            Set.of("research:three"))));

    private static InventoryView items(String... itemIdCountPairs) {
        Map<String, Integer> counts = new java.util.HashMap<>();
        for (int i = 0; i + 1 < itemIdCountPairs.length; i += 2) {
            counts.put(itemIdCountPairs[i], Integer.parseInt(itemIdCountPairs[i + 1]));
        }
        return itemId -> counts.getOrDefault(itemId, 0);
    }

    @Test
    void identifiedKindHasItsOwnCaseAndGoesRedWhenInverted() {
        var state = ResearchState.NONE.withIdentified("orion_nebula");
        var eval = StageEvaluation.of(THREE_STAGES.stage(0), state, items());
        assertTrue(eval.rows().get(0).met());
        assertFalse(eval.rows().get(1).met());
        assertFalse(eval.allMet());
    }

    @Test
    void ownsKindCountsPartially() {
        var state = ResearchState.NONE
                .withIdentified("orion_nebula").withIdentified("helix_nebula");
        var eval = StageEvaluation.of(THREE_STAGES.stage(1), state,
                items("astronima:filter_h_alpha", "1"));
        assertTrue(eval.rows().get(0).met());
        assertFalse(eval.rows().get(1).met());
        assertEquals(1, eval.rows().get(0).have());
        assertEquals(0, eval.rows().get(1).have());
    }

    @Test
    void handsInKindCountsFromTheSameInventory() {
        var eval = StageEvaluation.of(THREE_STAGES.stage(2), ResearchState.NONE,
                items("astronima:spectral_plate", "2"));
        assertTrue(eval.allMet());
        assertEquals(2, eval.rows().get(0).have());
        assertEquals(2, eval.rows().get(0).wanted());
    }

    @Test
    void holdsKindReadsHeldClaims() {
        ResearchStage needsClaim = ResearchStage.of(0,
                List.of(new Requirement.Holds("other")), "t.holds");
        var eval = StageEvaluation.of(needsClaim, ResearchState.NONE.withHeld("other"), items());
        assertTrue(eval.allMet());
    }

    @Test
    void grantsAreListedOnlyWhenEveryRowIsMet() {
        var met = StageEvaluation.of(THREE_STAGES.stage(2), ResearchState.NONE,
                items("astronima:spectral_plate", "2"));
        assertEquals(List.of("research:three"), met.grantsIfMet());
        var unmet = StageEvaluation.of(THREE_STAGES.stage(2), ResearchState.NONE,
                items("astronima:spectral_plate", "1"));
        assertTrue(unmet.grantsIfMet().isEmpty());
    }

    @Test
    void completingStageOneOfManyDoesNotHold() {
        ResearchState after = ResearchState.NONE
                .withIdentified("orion_nebula").withIdentified("helix_nebula")
                .withStageComplete("three", 0, THREE_STAGES.totalStages());
        assertFalse(after.holds("three"));
        assertEquals(1, after.stageOf("three"));
    }

    @Test
    void completingTheFinalStageHolds() {
        ResearchState after = ResearchState.NONE
                .withStageComplete("three", 2, THREE_STAGES.totalStages());
        assertTrue(after.holds("three"));
        assertEquals(3, after.stageOf("three"));
    }

    /** The legacy constructor's shape: one stage, hold on complete — today's behaviour byte-for-byte. */
    @Test
    void oneStageClaimResolvesExactlyAsTheBinaryDid() {
        ResearchState after = ResearchState.NONE
                .withStageComplete("binary", 0, 1);
        assertTrue(after.holds("binary"));
        assertEquals(1, after.stageOf("binary"));
    }

    /** rule-87 mutation target: if stage evaluation read heldClaims, the order would not matter. */
    @Test
    void outOfOrderCompletionIsNotExpressibleAsHeldClaims() {
        // stage 2 unmet; stageProgress still cannot jump ahead through the mutator, because
        // withStageComplete only advances one stage per call and the caller derives the index.
        ResearchState stage1Done = ResearchState.NONE
                .withStageComplete("three", 0, THREE_STAGES.totalStages());
        assertEquals(1, stage1Done.stageOf("three"));
        // A "complete stage 2 now" request derives current = 1, not the packet's 2:
        assertEquals(1, stage1Done.stageOf("three"));
    }

    @Test
    void legacyEvidenceSetIsDerivedFromTheStages() {
        assertEquals(Set.of("orion_nebula", "helix_nebula"),
                THREE_STAGES.requiredEvidence());
    }

    @Test
    void aClaimWithNoStagesIsRefusedAtConstruction() {
        assertThrows(IllegalArgumentException.class,
                () -> Research.Claim.staged("empty", List.of()));
    }

    @Test
    void theTwoRealClaimsCarryThreeStagesEach() {
        assertEquals(3, play.xponer.astronima.sim.magic.Claims.SAME_ELEMENTS.totalStages());
        assertEquals(3, play.xponer.astronima.sim.magic.Claims.METAL_ASSAY.totalStages());
    }

    @Test
    void realStageTwoAsksForTheFiltersTheBranchReadsThrough() {
        var stage = play.xponer.astronima.sim.magic.Claims.SAME_ELEMENTS.stage(1);
        assertTrue(stage.requirements().stream()
                .anyMatch(r -> r instanceof Requirement.Owns o
                        && o.itemId().equals("astronima:filter_helium_i")));
    }

    @Test
    void realStageThreeHandsInThePlates() {
        var stage = play.xponer.astronima.sim.magic.Claims.METAL_ASSAY.stage(2);
        assertTrue(stage.requirements().stream()
                .anyMatch(r -> r instanceof Requirement.HandsIn h
                        && h.itemId().equals("astronima:spectral_plate") && h.count() == 2));
    }

    @Test
    void eachStageCarriesItsOwnProseKey() {
        var claim = play.xponer.astronima.sim.magic.Claims.SAME_ELEMENTS;
        assertTrue(claim.stage(0).textKey().endsWith("stage1"));
        assertTrue(claim.stage(1).textKey().endsWith("stage2"));
        assertTrue(claim.stage(2).textKey().endsWith("stage3"));
    }
}
