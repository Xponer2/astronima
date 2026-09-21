package play.xponer.astronima.block.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code CO2 + 4 H2 -> CH4 + 2 H2O}: every atom the reactor's batch constants claim to react
 * must actually balance, the same way {@code ChemistryTest} holds the crafting tree's formulas
 * to their own chemistry.
 */
class SabatierReactorBlockEntityTest {

    @Test
    void reagentsAreInTheRealOneToFourRatio() {
        assertEquals(4.0 * SabatierReactorBlockEntity.CO2_PER_BATCH_MOL,
                SabatierReactorBlockEntity.H2_PER_BATCH_MOL, 1e-9,
                "CO2 + 4 H2 -> ... is fixed stoichiometry, not two independent dial settings");
    }

    @Test
    void carbonIsConserved() {
        // One carbon atom per CO2 in, one carbon atom per CH4 out.
        assertEquals(SabatierReactorBlockEntity.CO2_PER_BATCH_MOL,
                SabatierReactorBlockEntity.CH4_PER_BATCH_MOL, 1e-9);
    }

    @Test
    void hydrogenIsConserved() {
        // 4 H2 (8 H atoms) per CO2 in; CH4 (4 H) + 2 H2O (4 H) out, per CO2 - the "2" in
        // "2 H2O" is not a free constant, it falls out of the other three.
        double hydrogenAtomsIn = SabatierReactorBlockEntity.H2_PER_BATCH_MOL * 2;
        double hydrogenAtomsOut = SabatierReactorBlockEntity.CH4_PER_BATCH_MOL * 4
                + SabatierReactorBlockEntity.H2O_PER_BATCH_MOL * 2;
        assertEquals(hydrogenAtomsIn, hydrogenAtomsOut, 1e-9,
                "the reactor's own batch constants do not conserve hydrogen atoms");
    }
}
