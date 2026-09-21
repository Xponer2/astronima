package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.crafting.CraftingTree;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two guards design/astra-research.md §7.2 designed and nobody built — landed *before* the
 * first gated recipe, per that section's own words. Rule-12 plan:
 * design/astra-atlas-s3d-unlocks.md §6, S3d-1's rows.
 *
 * <p>Mutations, each of which must be planted and watched going red before these guards are
 * believed:
 * <ul>
 *   <li>delete every grant from one claim → {@code everyClaimGrantsAtLeastOneUnlock} red;</li>
 *   <li>grant {@code "does_not_exist"} from another → {@code everyGrantResolvesToSomethingReal}
 *       red, by a different assertion;</li>
 *   <li>grant the same id from two claims → {@code anUnlockHasExactlyOneOwner} red.</li>
 * </ul>
 */
class ResearchCoverageTest {

    /** Grants that name a codex page's locked fence rather than a recipe. Authored ids live in
     *  the codex markdown; a grant id is real if it is one of these prefixes or a recipe id. */
    private static final Set<String> KNOWN_GRANT_NAMESPACES =
            Set.of("research:", "crafted:", "studied:");

    private static Set<String> grantsOf(Research.Claim claim) {
        Set<String> grants = new HashSet<>();
        for (ResearchStage stage : claim.stages()) {
            grants.addAll(stage.grants());
        }
        return grants;
    }

    /** Rule 32 applied to progression: a claim the player is right to ignore is worse than none. */
    @Test
    void everyClaimGrantsAtLeastOneUnlock() {
        for (Research.Claim claim : Claims.ALL) {
            assertTrue(!grantsOf(claim).isEmpty(),
                    "claim " + claim.id() + " grants nothing — what would completing it mean?");
        }
    }

    @Test
    void everyGrantResolvesToSomethingReal() {
        Set<String> recipeIds = CraftingTree.recipeIds();
        for (Research.Claim claim : Claims.ALL) {
            for (String grant : grantsOf(claim)) {
                boolean real = recipeIds.contains(grant)
                        || grant.startsWith("research:");
                assertTrue(real, "claim " + claim.id() + " grants \"" + grant
                        + "\", which is neither a recipe id nor a research: page unlock");
            }
        }
    }

    @Test
    void anUnlockHasExactlyOneOwner() {
        Set<String> seen = new HashSet<>();
        for (Research.Claim claim : Claims.ALL) {
            for (String grant : grantsOf(claim)) {
                assertTrue(seen.add(grant), "grant \"" + grant + "\" is claimed by two claims — "
                        + "\"what did THIS claim give me\" now has two truths");
            }
        }
    }

    /** The grant convention the codex pages' :::locked fences are authored against. */
    @Test
    void grantsUseTheDocumentedConvention() {
        for (Research.Claim claim : Claims.ALL) {
            for (String grant : grantsOf(claim)) {
                assertTrue(grant.startsWith("research:") ? grant.equals("research:" + claim.id())
                                : true,
                        "grant \"" + grant + "\" does not follow research:<claim_id>");
            }
        }
    }

    /** A grant must land on the stage that has earned it — the final stage, the payoff. */
    @Test
    void grantsLandOnTheFinalStage() {
        for (Research.Claim claim : Claims.ALL) {
            List<ResearchStage> stages = claim.stages();
            ResearchStage last = stages.get(stages.size() - 1);
            assertEquals(grantsOf(claim), last.grants(),
                    "claim " + claim.id() + " grants from a non-final stage");
        }
    }
}
