package play.xponer.astronima.crafting;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Everything needed to survive must be reachable <em>without lighting anything</em>.
 *
 * <p>This is the test that was missing, and its absence hid a hard softlock. The
 * existing reachability test walks the crafting graph and asks whether each result can
 * be reached from world sources — which it could. What it never asked is whether the
 * recipes along the way can physically <em>run on this rock</em>.
 *
 * <p>They could not. Burning requires oxygen, so furnaces refuse to run in vacuum
 * (v0.29, and enforced by mixin). Iron ingots came only from smelting. Every tier-1
 * machine needed a rod made from an ingot. So the entire mechanical tier — the one
 * whose whole purpose is to produce metal without fire — could only be built by
 * someone who already had fire, on a world that has none.
 *
 * <p>The graph was consistent and the game was unwinnable. A reachability test that
 * does not know the mod's own physics will happily certify that.
 */
class NoFireReachabilityTest {
    /**
     * Things a castaway must be able to build before they have any oxygen to spare.
     *
     * <p>Deliberately the whole mechanical tier plus its product: if any of these needs
     * a flame, the opening hours have no way out.
     */
    private static final List<String> MUST_NOT_NEED_FIRE = List.of(
            "astronima:hammer_stone",
            "astronima:cold_forge",
            "astronima:ore_crusher",
            "astronima:magnetic_separator",
            "astronima:metal_billet",
            "astronima:tool_head",
            "astronima:meteoric_pickaxe",
            "astronima:iron_rod");

    /**
     * Everything obtainable with no combustion anywhere in its history.
     *
     * <p>Cooking sources are simply excluded rather than penalised: on the asteroid a
     * furnace does not run slowly, it does not run.
     */
    private static Set<String> reachableWithoutFire() {
        Set<String> reachable = new HashSet<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            if (source instanceof CraftingTree.WorldSource world) {
                reachable.add(world.id());
            }
        }

        boolean grew = true;
        while (grew) {
            grew = false;
            for (CraftingTree.Source source : CraftingTree.sources()) {
                String result = switch (source) {
                    case CraftingTree.Shaped shaped -> shaped.result();
                    case CraftingTree.Shapeless shapeless -> shapeless.result();
                    case CraftingTree.Transformation transformation -> transformation.result();
                    // Cooking needs a furnace, and a furnace needs oxygen.
                    case CraftingTree.Cooking ignored -> null;
                    case CraftingTree.WorldSource ignored -> null;
                };
                if (result == null || reachable.contains(result)) {
                    continue;
                }
                if (reachable.containsAll(inputsOf(source))) {
                    reachable.add(result);
                    grew = true;
                }
            }
        }
        return reachable;
    }

    private static Set<String> inputsOf(CraftingTree.Source source) {
        return switch (source) {
            case CraftingTree.Shaped shaped -> new HashSet<>(shaped.keys().values());
            case CraftingTree.Shapeless shapeless -> new HashSet<>(shapeless.inputs().keySet());
            case CraftingTree.Transformation transformation -> Set.of(transformation.from());
            default -> Set.of();
        };
    }

    @Test
    void theMechanicalTierNeedsNoFlame() {
        Set<String> reachable = reachableWithoutFire();
        for (String id : MUST_NOT_NEED_FIRE) {
            assertTrue(reachable.contains(id),
                    id + " cannot be built without smelting, on a world where smelting "
                            + "is impossible — that is a softlock, not a difficulty curve");
        }
    }

    /**
     * The specific circle that caused it: rods came from ingots, and the machines that
     * were supposed to produce metal without fire all needed rods to build.
     */
    @Test
    void rodsComeFromTheTierRatherThanGateIt() {
        Set<String> reachable = reachableWithoutFire();
        assertTrue(reachable.contains("astronima:metal_billet"),
                "cold-worked metal must be obtainable with no flame anywhere in its history");
        assertTrue(reachable.contains("astronima:iron_rod"),
                "rod stock must be makeable from cold-worked metal, or it gates the tier "
                        + "that is supposed to produce it");
    }

    /**
     * Smelting is still allowed to exist — it is a perfectly good recipe for anyone
     * who has built up an oxygen supply. It simply must never be the only route.
     */
    @Test
    void smeltingRemainsAvailableButOptional() {
        boolean hasCooking = CraftingTree.sources().stream()
                .anyMatch(CraftingTree.Cooking.class::isInstance);
        assertTrue(hasCooking,
                "smelting should still be worth doing once you have air to burn");
    }
}
