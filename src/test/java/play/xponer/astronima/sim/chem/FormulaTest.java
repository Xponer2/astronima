package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.ore.Mineral;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The formulas the ore chain has always carried, now held to their own chemistry.
 *
 * <p>The last test in this file is the one worth having. Every mineral states a formula
 * <em>and</em> a hand-typed metal fraction, and until now those were two independent constants
 * describing one fact — so a typo in either was invisible to the whole build. Magnetite is 72 %
 * iron <strong>because</strong> it is Fe₃O₄, and that sentence is now a gate.
 */
class FormulaTest {

    // ---- reading a formula ----------------------------------------------------

    @Test
    void countsAreRead() {
        Formula magnetite = Formula.parse("Fe3O4");
        assertEquals(3.0, magnetite.atoms(Element.IRON), 1e-9);
        assertEquals(4.0, magnetite.atoms(Element.OXYGEN), 1e-9);
        assertEquals(0.0, magnetite.atoms(Element.NICKEL), 1e-9, "nothing it does not contain");
    }

    @Test
    void anAbsentSubscriptMeansOne() {
        Formula troilite = Formula.parse("FeS");
        assertEquals(1.0, troilite.atoms(Element.IRON), 1e-9);
        assertEquals(1.0, troilite.atoms(Element.SULFUR), 1e-9);
    }

    /**
     * The case a regular expression gets wrong: the hydroxyl group multiplies <em>both</em> of
     * its elements, and its oxygen adds to the oxygen already outside the brackets.
     */
    @Test
    void groupsMultiplyEverythingInsideThem() {
        Formula serpentine = Formula.parse("Mg3Si2O5(OH)4");
        assertEquals(3.0, serpentine.atoms(Element.MAGNESIUM), 1e-9);
        assertEquals(2.0, serpentine.atoms(Element.SILICON), 1e-9);
        assertEquals(4.0, serpentine.atoms(Element.HYDROGEN), 1e-9);
        assertEquals(9.0, serpentine.atoms(Element.OXYGEN), 1e-9,
                "five outside the brackets plus four inside them");
    }

    /** {@code Co} is cobalt; {@code CO} is carbon monoxide. A parser must not blur them. */
    @Test
    void twoLetterSymbolsWinOverOneLetterOnes() {
        Formula cobalt = Formula.parse("Co");
        assertEquals(1.0, cobalt.atoms(Element.COBALT), 1e-9);
        assertEquals(0.0, cobalt.atoms(Element.CARBON), 1e-9);

        Formula carbonMonoxide = Formula.parse("CO");
        assertEquals(1.0, carbonMonoxide.atoms(Element.CARBON), 1e-9);
        assertEquals(1.0, carbonMonoxide.atoms(Element.OXYGEN), 1e-9);
        assertEquals(0.0, carbonMonoxide.atoms(Element.COBALT), 1e-9);
    }

    // ---- solid solutions ------------------------------------------------------

    @Test
    void aSharedSiteIsSplitBetweenItsMembers() {
        Formula pentlandite = Formula.parse("(Fe,Ni)9S8");
        assertEquals(4.5, pentlandite.atoms(Element.IRON), 1e-9);
        assertEquals(4.5, pentlandite.atoms(Element.NICKEL), 1e-9);
        assertEquals(8.0, pentlandite.atoms(Element.SULFUR), 1e-9);
    }

    /**
     * And it says so, because that split is an assumption rather than a measurement — real
     * olivine runs from pure forsterite to pure fayalite and the notation does not say where.
     */
    @Test
    void aSharedSiteAdmitsThatItIsGuessing() {
        assertTrue(Formula.parse("(Mg,Fe)2SiO4").isSolidSolution());
        assertFalse(Formula.parse("Fe3O4").isSolidSolution(),
                "a fixed formula is not a guess and must not claim to be one");
    }

    // ---- mass ------------------------------------------------------------------

    @Test
    void molarMassIsTheSumOfWhatIsInIt() {
        // 2 × 1.008 + 15.999
        assertEquals(18.015, Formula.parse("H2O").molarMass(), 1e-3);
    }

    @Test
    void massFractionIsWhatAnOreChainActuallyAsks() {
        // 3 × 55.845 / (3 × 55.845 + 4 × 15.999)
        assertEquals(0.7236, Formula.parse("Fe3O4").massFraction(Element.IRON), 1e-4);
    }

    /** The superconductor the electrical tier ends on, parsed as the ceramic it is. */
    @Test
    void theSuperconductorIsAnOrdinaryFormula() {
        Formula ybco = Formula.parse("YBa2Cu3O7");
        assertEquals(1.0, ybco.atoms(Element.YTTRIUM), 1e-9);
        assertEquals(2.0, ybco.atoms(Element.BARIUM), 1e-9);
        assertEquals(3.0, ybco.atoms(Element.COPPER), 1e-9);
        assertEquals(7.0, ybco.atoms(Element.OXYGEN), 1e-9);
    }

    /** Non-stoichiometric compounds are real; wüstite is never exactly FeO. */
    @Test
    void subscriptsMayBeFractional() {
        assertEquals(0.95, Formula.parse("Fe0.95O").atoms(Element.IRON), 1e-9);
    }

    // ---- refusing what is not a formula ---------------------------------------

    @Test
    void thingsThatAreNotFormulasAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> Formula.parse("kerogen"),
                "an organic mixture has no formula and must not be invented one");
        assertThrows(IllegalArgumentException.class, () -> Formula.parse(""));
        assertThrows(IllegalArgumentException.class, () -> Formula.parse("Xx3"));
        assertThrows(IllegalArgumentException.class, () -> Formula.parse("Fe(O"));
        assertThrows(IllegalArgumentException.class, () -> Formula.parse("Fe)"));
    }

    @Test
    void tryParseIsHowACallerAsksWithoutBeingThrownAt() {
        assertTrue(Formula.tryParse("Fe3O4").isPresent());
        assertFalse(Formula.tryParse("kerogen").isPresent());
    }

    // ---- the guard: the ore chain must agree with chemistry --------------------

    /**
     * Which element each mineral's {@code metalMassFraction} is actually claiming.
     *
     * <p>It is <em>the metal that mineral is mined for</em>, not all the metal in it — ilmenite
     * is 68 % metal by mass but the 0.368 it states is its iron, because the titanium leaves by
     * a different door. Naming the target here is what makes the check meaningful.
     */
    private static final Map<Mineral, Element> MINED_FOR = new EnumMap<>(Mineral.class);

    static {
        MINED_FOR.put(Mineral.MAGNETITE, Element.IRON);
        MINED_FOR.put(Mineral.TROILITE, Element.IRON);
        MINED_FOR.put(Mineral.PENTLANDITE, Element.NICKEL);
        MINED_FOR.put(Mineral.ILMENITE, Element.IRON);
    }

    /**
     * <strong>The test this file exists for.</strong> Every mineral mined for a metal must
     * contain the fraction of it that it says it does — computed from the formula, not typed
     * beside it.
     *
     * <p>Mutation-checkable by hand: change one digit of any formula in {@code Mineral}, or one
     * digit of any fraction, and this goes red. Before it existed, both were free to be wrong.
     */
    @Test
    void everyOresStatedMetalContentMatchesItsFormula() {
        for (Map.Entry<Mineral, Element> entry : MINED_FOR.entrySet()) {
            Mineral mineral = entry.getKey();
            Element metal = entry.getValue();
            Formula formula = Formula.parse(mineral.formula());
            assertEquals(mineral.metalMassFraction(), formula.massFraction(metal), 0.01,
                    mineral + " claims " + mineral.metalMassFraction() + " of "
                            + metal.displayName() + ", but " + mineral.formula() + " is "
                            + formula.massFraction(metal));
        }
    }

    /**
     * And every mineral's formula must parse at all — except the ones that genuinely are not
     * formulas, which are listed rather than skipped silently (rule 14).
     *
     * <p>The exceptions and why:
     * <ul>
     *   <li><strong>Tholin</strong> — {@code "kerogen"} is a class of organic macromolecules
     *       with no fixed composition. Giving it one would be inventing chemistry.</li>
     *   <li><strong>Kamacite</strong> — {@code "(Fe,Ni)"} is an alloy, and its stated 0.93 is
     *       the iron content of that alloy, which the notation does not carry. It parses; it is
     *       simply not checkable against the fraction, so it is absent from {@link #MINED_FOR}
     *       rather than from here.</li>
     * </ul>
     */
    @Test
    void everyMineralFormulaIsEitherRealOrKnownNotToBe() {
        for (Mineral mineral : Mineral.values()) {
            Optional<Formula> parsed = Formula.tryParse(mineral.formula());
            if (mineral == Mineral.THOLIN) {
                assertFalse(parsed.isPresent(),
                        "kerogen has no formula; if this now parses, someone has invented one");
                continue;
            }
            assertTrue(parsed.isPresent(),
                    mineral + " has formula '" + mineral.formula() + "' which does not parse");
        }
    }
}
