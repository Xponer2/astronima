package play.xponer.astronima.crafting;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Datagen must emit the same bytes twice.
 *
 * <p>Recipes are declared with {@link Map#of}, which randomises its iteration order once
 * per JVM run. Datagen used to read the ingredient list straight off the map, so every
 * {@code runData} rewrote the ingredient arrays of the multi-input recipes and every run
 * produced a diff that no source change explained — which is exactly the noise that hides
 * a real recipe change in review.
 *
 * <p>The bug cannot be caught by running the generator twice in one JVM: the salt is fixed
 * for the life of the process, so a same-process comparison passes while the committed
 * files still churn between runs. What these tests pin instead is the property that makes
 * the output reproducible — the emitted order is a function of a recipe's <em>contents</em>
 * and never of the map instance carrying them.
 */
class RecipeOrderTest {
    /** A map that iterates in exactly the order given, standing in for one arbitrary shuffle. */
    private static Map<String, Integer> iteratingIn(List<String> ids) {
        Map<String, Integer> map = new LinkedHashMap<>();
        ids.forEach(id -> map.put(id, 1));
        return map;
    }

    private static final List<String> ALARM_INPUTS = List.of(
            "minecraft:iron_ingot", "astronima:hull_plate", "astronima:mineral_salts");

    @Test
    void shapelessOrderIgnoresTheMapsOwnIterationOrder() {
        var forward = new CraftingTree.Shapeless("astronima:alarm", 1, iteratingIn(ALARM_INPUTS));
        var reversed = new CraftingTree.Shapeless("astronima:alarm", 1, iteratingIn(ALARM_INPUTS.reversed()));

        assertEquals(forward.orderedInputs(), reversed.orderedInputs(),
                "two maps holding the same inputs must emit the same ingredient order — "
                        + "otherwise datagen output depends on which map instance carried them");
        assertEquals(forward.principalInput(), reversed.principalInput(),
                "the principal input names the criterion and the _from_ recipe id, so a map "
                        + "that iterates differently must not be able to rename a generated file");
    }

    @Test
    void shapedOrderIgnoresTheMapsOwnIterationOrder() {
        Map<Character, String> forwardKeys = new LinkedHashMap<>();
        forwardKeys.put('P', "astronima:hull_plate");
        forwardKeys.put('I', "minecraft:iron_ingot");
        Map<Character, String> reversedKeys = new LinkedHashMap<>();
        reversedKeys.put('I', "minecraft:iron_ingot");
        reversedKeys.put('P', "astronima:hull_plate");

        var forward = new CraftingTree.Shaped("astronima:oxygen_tank_empty", 1, List.of("I", "P"), forwardKeys);
        var reversed = new CraftingTree.Shaped("astronima:oxygen_tank_empty", 1, List.of("I", "P"), reversedKeys);

        assertEquals(forward.orderedKeys(), reversed.orderedKeys());
        assertEquals(forward.principalInput(), reversed.principalInput());
    }

    /** Sorted by id — arbitrary, but written down so a change to it is a deliberate one. */
    @Test
    void inputsComeOutSortedById() {
        var alarm = new CraftingTree.Shapeless("astronima:alarm", 1, iteratingIn(ALARM_INPUTS));

        assertEquals(List.of("astronima:hull_plate", "astronima:mineral_salts", "minecraft:iron_ingot"),
                alarm.orderedInputs());
        assertEquals("astronima:hull_plate", alarm.principalInput());
    }

    /**
     * An ordered view that quietly dropped a duplicate or an entry would cost a real
     * ingredient, which is a far worse failure than the churn this all started with.
     */
    @Test
    void everyRealRecipeOrdersAllOfItsInputs() {
        for (CraftingTree.Source source : CraftingTree.sources()) {
            switch (source) {
                case CraftingTree.Shapeless shapeless -> {
                    assertEquals(shapeless.inputs().keySet().size(), shapeless.orderedInputs().size(),
                            "ordered inputs lost an entry for " + shapeless.result());
                    assertTrue(shapeless.inputs().containsKey(shapeless.principalInput()),
                            "principal input is not an input of " + shapeless.result());
                }
                case CraftingTree.Shaped shaped -> {
                    assertEquals(shaped.keys().size(), shaped.orderedKeys().size(),
                            "ordered keys lost an entry for " + shaped.result());
                    assertTrue(shaped.keys().containsValue(shaped.principalInput()),
                            "principal input is not a key of " + shaped.result());
                }
                case CraftingTree.WorldSource ignored -> { }
                case CraftingTree.Cooking ignored -> { }
                case CraftingTree.Transformation ignored -> { }
            }
        }
    }
}
