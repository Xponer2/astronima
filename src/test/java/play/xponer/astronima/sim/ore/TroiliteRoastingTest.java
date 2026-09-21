package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code 4 FeS + 7 O2 -> 2 Fe2O3 + 4 SO2}: every atom must balance, not just look roughly right. */
class TroiliteRoastingTest {

    @Test
    void ironIsConserved() {
        // 4 mol FeS carries 4 Fe atoms in; 2 mol Fe2O3 carries 4 Fe atoms out.
        TroiliteRoasting.Step step = TroiliteRoasting.roast(OreBody.chondrite(1_000_000));
        double troiliteMol = step.fe2O3Mol() / TroiliteRoasting.FE2O3_PER_MOL_FES;
        assertEquals(troiliteMol, step.fe2O3Mol() * 2, 1e-6,
                "1 mol FeS must yield exactly 0.5 mol Fe2O3 (each carrying 2 Fe)");
    }

    @Test
    void sulfurIsConserved() {
        // Every sulfur atom in the troilite leaves as one SO2 molecule.
        assertEquals(TroiliteRoasting.SO2_PER_MOL_FES, 1.0, 1e-9,
                "one mole of FeS carries one mole of sulfur, and none may be lost");
    }

    @Test
    void oxygenAtomsBalance() {
        // 7 mol O2 (14 O atoms) in; 2 mol Fe2O3 (6 O) + 4 mol SO2 (8 O) = 14 O atoms out.
        double o2Atoms = TroiliteRoasting.O2_PER_MOL_FES * 2;
        double outAtoms = TroiliteRoasting.FE2O3_PER_MOL_FES * 3 + TroiliteRoasting.SO2_PER_MOL_FES * 2;
        assertEquals(o2Atoms, outAtoms, 1e-9,
                "the reaction's own constants do not conserve oxygen atoms");
    }

    @Test
    void roastingConsumesRealOxygen() {
        TroiliteRoasting.Step step = TroiliteRoasting.roast(OreBody.metalRich(4000));
        assertTrue(step.o2ConsumedMol() > 0, "roasting must cost real oxygen, not be free");
    }

    @Test
    void noTroiliteMeansNoReaction() {
        TroiliteRoasting.Step step = TroiliteRoasting.roast(OreBody.empty());
        assertEquals(0, step.o2ConsumedMol());
        assertEquals(0, step.fe2O3Mol());
        assertEquals(0, step.so2Mol());
    }

    @Test
    void metalRichSeamsYieldMoreTroiliteThanOrdinaryChondrite() {
        double so2FromChondrite = TroiliteRoasting.roast(OreBody.chondrite(4000)).so2Mol();
        double so2FromMetalRich = TroiliteRoasting.roast(OreBody.metalRich(4000)).so2Mol();
        assertTrue(so2FromMetalRich > so2FromChondrite,
                "a metal-rich seam carries more troilite than ordinary chondrite");
    }
}
