package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The roster {@code ChemistryTooltip} reads, held to the same chemistry {@code FormulaTest}
 * already holds the ore chain to.
 */
class ChemistryTest {

    // ---- substances -------------------------------------------------------------

    @Test
    void everySubstanceFormulaParsesWithAPositiveMolarMass() {
        for (Map.Entry<String, Chemistry.Entry> entry : Chemistry.roster().entrySet()) {
            Chemistry.Entry chem = entry.getValue();
            if (chem.formulaText() == null) {
                continue;
            }
            assertTrue(chem.molarMass() > 0, entry.getKey() + " has a non-positive molar mass");
            assertFalse(chem.elementMassFractions().isEmpty(),
                    entry.getKey() + " parsed a formula with no elements in it");
        }
    }

    /** Doc comments in {@code ModBlocks} name these formulas; this catches the comment drifting. */
    @Test
    void theOreVeinFormulasMatchWhatModBlocksDocumentsThemAs() {
        assertEquals("Fe2O3", Chemistry.of("astronima:hematite_ore").orElseThrow().formulaText());
        assertEquals("NaClO3", Chemistry.of("astronima:chlorate_ore").orElseThrow().formulaText());
    }

    /** {@code Dehydroxylation}'s own doc comment names the retort's product this way. */
    @Test
    void bakedSilicateIsTheDehydroxylationProduct() {
        assertEquals("Mg3Si2O7", Chemistry.of("astronima:baked_silicate").orElseThrow().formulaText());
    }

    @Test
    void siliconIsElementalSilicon() {
        Chemistry.Entry silicon = Chemistry.of("astronima:silicon").orElseThrow();
        assertEquals(1.0, silicon.elementMassFractions().get(Element.SILICON), 1e-9);
        assertEquals(28.085, silicon.molarMass(), 1e-3);
    }

    // ---- mixtures -----------------------------------------------------------------

    /**
     * The whole point of deriving these from {@code OreBody} rather than typing a second set of
     * numbers: every gram is accounted for, either as an element or as the organic share.
     */
    @Test
    void everyMixtureAccountsForAllOfItsMass() {
        for (String id : new String[] {"astronima:asteroid_rock", "astronima:regolith",
                "astronima:metal_rich_ore"}) {
            Chemistry.Entry mixture = Chemistry.of(id).orElseThrow();
            double total = mixture.organicResidueFraction();
            for (double fraction : mixture.elementMassFractions().values()) {
                total += fraction;
            }
            assertEquals(1.0, total, 0.01, id + " loses mass: accounts for only " + total);
        }
    }

    @Test
    void chondriteIsMostlyOxygenAndMagnesium() {
        Chemistry.Entry chondrite = Chemistry.of("astronima:asteroid_rock").orElseThrow();
        // Serpentine + olivine are just over 70% of a chondrite (OreBody.chondrite), and both
        // are oxygen-bearing magnesium silicates — oxygen must come out on top.
        double oxygen = chondrite.elementMassFractions().get(Element.OXYGEN);
        double iron = chondrite.elementMassFractions().getOrDefault(Element.IRON, 0.0);
        assertTrue(oxygen > iron, "a silicate-dominated rock should carry more oxygen than iron");
    }

    @Test
    void metalRichHasMoreIronThanChondrite() {
        double ironInChondrite = Chemistry.of("astronima:asteroid_rock").orElseThrow()
                .elementMassFractions().getOrDefault(Element.IRON, 0.0);
        double ironInMetalRich = Chemistry.of("astronima:metal_rich_ore").orElseThrow()
                .elementMassFractions().getOrDefault(Element.IRON, 0.0);
        assertTrue(ironInMetalRich > ironInChondrite,
                "a metal-rich seam should carry more iron than ordinary chondrite");
    }

    // ---- alloys -------------------------------------------------------------------

    /**
     * The forge's real alloys, at their representative (chondritic-feedstock) nickel fraction —
     * {@code sim/metal/ColdWorking.BASE_NICKEL}, not an invented ratio.
     */
    @Test
    void alloysCarryTheirRealRepresentativeNickelFraction() {
        for (String id : new String[] {"astronima:iron_nickel_grains", "astronima:metal_billet",
                "astronima:tool_head"}) {
            Chemistry.Entry alloy = Chemistry.of(id).orElseThrow();
            assertFalse(alloy.isNoteOnly(), id + " should be a real alloy, not a note");
            assertEquals(play.xponer.astronima.sim.metal.ColdWorking.BASE_NICKEL,
                    alloy.elementMassFractions().get(Element.NICKEL), 1e-9);
            assertEquals(1.0 - play.xponer.astronima.sim.metal.ColdWorking.BASE_NICKEL,
                    alloy.elementMassFractions().get(Element.IRON), 1e-9);
        }
    }

    // ---- notes ----------------------------------------------------------------------

    @Test
    void organicsAndMagicAreNotesNotInventedFormulas() {
        assertEquals(Chemistry.NOTE_MIXTURE, Chemistry.of("astronima:tholin_clump").orElseThrow().noteKey());
        assertEquals(Chemistry.NOTE_MAGIC, Chemistry.of("astronima:asterium_grains").orElseThrow().noteKey());
    }

    // ---- assemblies -----------------------------------------------------------------

    /**
     * <em>"Every tool, machine and fixture derives from what it is actually made of."</em> A
     * wrench (an iron rod and an iron ingot, both real iron all the way down) should show real
     * iron rather than having no entry at all — the gap this whole derivation pass exists to
     * close.
     */
    @Test
    void assembledToolsDeriveRealElementsFromTheirRealIngredients() {
        Chemistry.Entry wrench = Chemistry.of("astronima:wrench").orElseThrow();
        assertFalse(wrench.isNoteOnly(), "a wrench is real iron parts, not a note");
        assertEquals(1.0, wrench.elementMassFractions().get(Element.IRON), 1e-6);
    }

    /** A vanilla item this mod's own tree produces is chemistry too — real iron, smelted. */
    @Test
    void vanillaItemsThisModProducesAreCoveredToo() {
        Chemistry.Entry ingot = Chemistry.of("minecraft:iron_ingot").orElseThrow();
        assertEquals(1.0, ingot.elementMassFractions().get(Element.IRON), 1e-6);
    }

    /**
     * An assembly built partly from something with no fixed formula (real organics, a
     * deliberately unspecified isotope) has to say so honestly rather than silently under-report
     * the ingredient it cannot express as a number.
     */
    @Test
    void anAssemblyWithAnyNoteOnlyIngredientBecomesNoteOnlyItself() {
        assertTrue(Chemistry.of("minecraft:torch").orElseThrow().isNoteOnly(),
                "a torch is tholins (no fixed formula) and an iron rod - it cannot be a clean formula");
        assertTrue(Chemistry.of("astronima:rtg").orElseThrow().isNoteOnly(),
                "an RTG is built around a deliberately unspecified isotope capsule");
    }

}
