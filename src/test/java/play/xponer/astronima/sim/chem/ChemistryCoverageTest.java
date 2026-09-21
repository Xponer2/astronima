package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.crafting.CraftingTree;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every item this mod can actually put in a player's hand has real chemistry on it.
 *
 * <p>Reported directly: <em>"every item needs its own formula — and not only mod items, vanilla
 * ones this mod's own tree produces too."</em> Before this, {@code Chemistry}'s own class doc said
 * outright that a tool or a machine "has no entry" and the tooltip silently skipped it — true by
 * design at the time, and exactly the gap the report named. {@link Chemistry#deriveAssemblies()}
 * closes it by reading real ingredient chemistry straight off {@code CraftingTree}'s own real
 * recipes rather than leaving an assembled item with nothing on it; this is the guard that keeps
 * it closed the day a new item is added and nobody remembers to give it an entry by hand.
 *
 * <p>Walks {@code CraftingTree.sources()} rather than a hand-kept item list, the same reason every
 * other coverage test in this project does: a list has to be remembered, a walk cannot be
 * forgotten.
 */
class ChemistryCoverageTest {

    /** Every id {@code CraftingTree} can actually produce, by any means — the same shape
     *  {@code NoDeadEndsTest.produced()} already uses, kept here rather than shared because the
     *  two tests are allowed to disagree about scope without one silently weakening the other. */
    static Set<String> produced() {
        Set<String> results = new LinkedHashSet<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            switch (source) {
                case CraftingTree.WorldSource world -> results.add(world.id());
                case CraftingTree.Shaped shaped -> results.add(shaped.result());
                case CraftingTree.Shapeless shapeless -> results.add(shapeless.result());
                case CraftingTree.Cooking cooking -> results.add(cooking.result());
                case CraftingTree.Transformation transformation -> results.add(transformation.result());
            }
        }
        return results;
    }

    /**
     * <strong>"I clicked it and JEI's own info panel had nothing chemical on it."</strong> The
     * check the whole class exists for.
     */
    @Test
    void everyProducibleItemHasAChemistryEntry() {
        Set<String> produced = produced();
        assertTrue(produced.size() > 100,
                "found only " + produced.size() + " producible items - has the pattern this scan "
                        + "matches on stopped finding CraftingTree's own sources?");

        List<String> bare = new ArrayList<>();
        for (String id : produced) {
            if (Chemistry.of(id).isEmpty()) {
                bare.add(id);
            }
        }
        assertTrue(bare.isEmpty(),
                "these are producible but have no chemistry entry at all, so ChemistryTooltip "
                        + "shows a player nothing: " + bare);
    }

    /**
     * <strong>And an entry is not a blank.</strong> A note with no key, or a numeric entry with
     * neither a formula, any element, nor an organic share, tells a player exactly as little as
     * having no entry at all — it would just do it more quietly.
     */
    @Test
    void noEntryIsSilentlyEmpty() {
        List<String> empty = new ArrayList<>();
        for (var entry : Chemistry.roster().entrySet()) {
            Chemistry.Entry chem = entry.getValue();
            boolean hasSomething = chem.isNoteOnly()
                    || chem.formulaText() != null
                    || !chem.elementMassFractions().isEmpty()
                    || chem.organicResidueFraction() > 0.0;
            if (!hasSomething) {
                empty.add(entry.getKey());
            }
        }
        assertTrue(empty.isEmpty(), "these roster entries carry nothing at all: " + empty);
    }
}
