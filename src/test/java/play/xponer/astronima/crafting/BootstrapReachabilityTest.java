package play.xponer.astronima.crafting;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The softlock invariant: from empty hands, a player must be able to reach every
 * life-critical item. Walks {@link CraftingTree} — the same model the recipe datagen
 * emits from — to a fixed point starting from bare-hands world sources.
 */
class BootstrapReachabilityTest {
    @Test
    void everyRecipeResultIsReachableFromBareHands() {
        List<CraftingTree.Source> sources = CraftingTree.sources();
        Set<String> reachable = new HashSet<>();
        for (CraftingTree.Source source : sources) {
            if (source instanceof CraftingTree.WorldSource world) {
                reachable.add(world.id());
            }
        }

        boolean progress = true;
        while (progress) {
            progress = false;
            for (CraftingTree.Source source : sources) {
                String result = switch (source) {
                    case CraftingTree.WorldSource ignored -> null;
                    case CraftingTree.Shaped shaped ->
                            reachable.containsAll(shaped.keys().values()) ? shaped.result() : null;
                    case CraftingTree.Shapeless shapeless ->
                            reachable.containsAll(shapeless.inputs().keySet()) ? shapeless.result() : null;
                    case CraftingTree.Cooking cooking ->
                            reachable.contains(cooking.input()) ? cooking.result() : null;
                    case CraftingTree.Transformation transformation ->
                            reachable.contains(transformation.from()) ? transformation.result() : null;
                };
                if (result != null && reachable.add(result)) {
                    progress = true;
                }
            }
        }

        for (CraftingTree.Source source : sources) {
            String result = switch (source) {
                case CraftingTree.WorldSource ignored -> null;
                case CraftingTree.Shaped shaped -> shaped.result();
                case CraftingTree.Shapeless shapeless -> shapeless.result();
                case CraftingTree.Cooking cooking -> cooking.result();
                case CraftingTree.Transformation transformation -> transformation.result();
            };
            if (result != null) {
                assertTrue(reachable.contains(result),
                        "Recipe result is unreachable from bare hands: " + result);
            }
        }
        for (String required : CraftingTree.LIFE_CRITICAL) {
            assertTrue(reachable.contains(required),
                    "LIFE-CRITICAL item is unreachable: " + required);
        }
    }

    /** Usage notes document real things: every noted id must exist in the tree. */
    @Test
    void usageNotesReferToKnownItems() {
        Set<String> known = new HashSet<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            switch (source) {
                case CraftingTree.WorldSource world -> known.add(world.id());
                case CraftingTree.Shaped shaped -> known.add(shaped.result());
                case CraftingTree.Shapeless shapeless -> known.add(shapeless.result());
                case CraftingTree.Cooking cooking -> known.add(cooking.result());
                case CraftingTree.Transformation transformation -> known.add(transformation.result());
            }
        }
        for (String noted : CraftingTree.usageNotes().keySet()) {
            assertTrue(known.contains(noted),
                    "Usage note refers to an item with no source in the tree: " + noted);
        }
    }
}
