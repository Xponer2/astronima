package play.xponer.astronima.crafting;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The progression is a ladder, and a ladder with a rung above the one you are standing on is a
 * wall.
 */
class TierTest {

    /**
     * A {@code WorldSource} genuinely has no ingredient of any kind — it is a bootstrap find, not
     * a route whose ordering could ever be wrong. Grouping every route "any one passing is enough"
     * (see below) used to let a {@code WorldSource}'s automatic pass excuse a completely different,
     * real crafted route that does not stand on its own — game-design audit #2, finding H:
     * {@code astronima:eva_suit} has both a {@code WorldSource} (the starting kit) and a real
     * {@code Shaped} second-suit recipe that genuinely needs METAL-tier parts while the item itself
     * sits at SALVAGE, and the old grouping never checked that recipe at all because the starting
     * kit's automatic pass "covered" for it. Named here rather than silently exempted below:
     * declaring an item in {@link #TIER_INVERSION_EXEMPT} is the argued, on-purpose version of the
     * same fact this set exists to keep honest.
     */
    private static final Set<String> TIER_INVERSION_EXEMPT = Set.of(
            // The suit you start with keeps you alive at SALVAGE; a lost original does not need a
            // SALVAGE-cost replacement to avoid a dead end, only *a* real recipe (game-design audit
            // #2, finding B's own fix) - METAL-tier is the deliberately chosen, moderate cost for a
            // second one, not a gap this guard should keep re-discovering.
            "astronima:eva_suit");

    /**
     * <strong>Nothing needs an ingredient from further up the ladder than itself.</strong>
     *
     * <p>The bug this catches is invisible from inside the game: a recipe on the ore rung that
     * quietly wants a circuit board is not an error message, it is a thing the player simply
     * cannot build, and the reason is three crafts away from what they are looking at. By the time
     * anybody works it out they have decided the mod is broken.
     */
    @Test
    void noRecipeNeedsSomethingFromALaterTier() {
        // Grouped by result, because a thing is reachable if ANY route to it is. Several things
        // here have two recipes - an ingot from hematite and an ingot from reduced iron powder -
        // and the second is a bonus route on a later rung, not a gate. The first version of this
        // check demanded every route be in tier and reported three "inversions" that were nothing
        // of the kind; asking the wrong question loudly is still asking the wrong question.
        Map<String, List<CraftingTree.Source>> routes = new LinkedHashMap<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            routes.computeIfAbsent(resultOf(source), key -> new ArrayList<>()).add(source);
        }

        List<String> inverted = new ArrayList<>();
        routes.forEach((result, made) -> {
            Tiers.Tier tier = Tiers.of(result);
            if (tier == null || TIER_INVERSION_EXEMPT.contains(result)) {
                return; // the other test owns "no tier at all"; the exempt set owns "on purpose"
            }
            // A WorldSource has no ingredients to check and must never be counted as one of the
            // routes being OR'd together - it would trivially "pass" and hide every real crafted
            // route's own ordering, which is exactly finding H above.
            List<CraftingTree.Source> craftedRoutes = made.stream()
                    .filter(source -> !(source instanceof CraftingTree.WorldSource))
                    .toList();
            if (craftedRoutes.isEmpty()) {
                return; // a bootstrap-only find has no ordering to check
            }
            List<String> whyEachRouteFails = new ArrayList<>();
            for (CraftingTree.Source source : craftedRoutes) {
                String blocker = null;
                for (String ingredient : ingredientsOf(source)) {
                    Tiers.Tier needed = Tiers.of(ingredient);
                    if (needed != null && needed.ordinal() > tier.ordinal()) {
                        blocker = ingredient + " (" + needed + ")";
                        break;
                    }
                }
                if (blocker == null) {
                    return; // one crafted route is in tier, and one is all it takes
                }
                whyEachRouteFails.add(blocker);
            }
            inverted.add(result + " is " + tier
                    + " and every CRAFTED route to it needs something later: "
                    + String.join(", ", whyEachRouteFails));
        });
        if (!inverted.isEmpty()) {
            fail("these are gated behind something that comes later:\n"
                    + String.join("\n", inverted));
        }
    }

    /** A stale exemption is a lie about the design; keep the list honest, the same discipline
     *  every other declared-exception list in this codebase already keeps. */
    @Test
    void theTierInversionExemptListHasNoStaleEntries() {
        Map<String, List<CraftingTree.Source>> routes = new LinkedHashMap<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            routes.computeIfAbsent(resultOf(source), key -> new ArrayList<>()).add(source);
        }
        List<String> ghosts = new ArrayList<>();
        for (String result : TIER_INVERSION_EXEMPT) {
            Tiers.Tier tier = Tiers.of(result);
            List<CraftingTree.Source> made = routes.getOrDefault(result, List.of());
            List<CraftingTree.Source> craftedRoutes = made.stream()
                    .filter(source -> !(source instanceof CraftingTree.WorldSource))
                    .toList();
            boolean stillInverted = tier != null && !craftedRoutes.isEmpty()
                    && craftedRoutes.stream().allMatch(source ->
                    ingredientsOf(source).stream().anyMatch(ingredient -> {
                        Tiers.Tier needed = Tiers.of(ingredient);
                        return needed != null && needed.ordinal() > tier.ordinal();
                    }));
            if (!stillInverted) {
                ghosts.add(result);
            }
        }
        assertTrue(ghosts.isEmpty(),
                "declared as a deliberate tier inversion, but every crafted route is honestly in "
                        + "tier now - remove the exemption: " + ghosts);
    }

    /**
     * <strong>Everything the game can make has a rung.</strong>
     *
     * <p>The failure mode of every declared table in this project: it passes for whatever nobody
     * remembered to add. An unplaced item has no position in the progression, so no roster, no
     * ordering check and no tier label in JEI applies to it — and all three stay green.
     */
    @Test
    void everythingTheCraftingTreeCanProduceIsPlacedOnTheLadder() {
        List<String> unplaced = new ArrayList<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            String result = resultOf(source);
            if (Tiers.of(result) == null && !unplaced.contains(result)) {
                unplaced.add(result);
            }
        }
        assertTrue(unplaced.isEmpty(),
                "these can be made and belong to no rung of the ladder, so nothing checks where "
                        + "they sit in the progression: " + unplaced);
    }

    /**
     * <strong>Every rung has something on it.</strong>
     *
     * <p>An empty tier is either a tier that should not exist or content that was promised and not
     * built. Either way it is worth failing over rather than discovering when somebody opens the
     * roster and finds a heading with nothing under it.
     */
    @Test
    void everyRungHasSomethingOnIt() {
        for (Tiers.Tier tier : Tiers.Tier.values()) {
            assertTrue(!Tiers.on(tier).isEmpty(),
                    tier + " is an empty rung - either it should not be a tier or its content "
                            + "was never built");
        }
    }

    private static String resultOf(CraftingTree.Source source) {
        return switch (source) {
            case CraftingTree.Shaped shaped -> shaped.result();
            case CraftingTree.Shapeless shapeless -> shapeless.result();
            case CraftingTree.WorldSource world -> world.id();
            case CraftingTree.Transformation made -> made.result();
            case CraftingTree.Cooking cooked -> cooked.result();
            default -> throw new AssertionError("unhandled source " + source.getClass());
        };
    }

    private static List<String> ingredientsOf(CraftingTree.Source source) {
        return switch (source) {
            case CraftingTree.Shaped shaped -> List.copyOf(shaped.keys().values());
            case CraftingTree.Shapeless shapeless -> List.copyOf(shapeless.inputs().keySet());
            case CraftingTree.Transformation made -> List.of(made.from());
            case CraftingTree.Cooking cooked -> List.of(cooked.input());
            default -> List.of();
        };
    }
}
