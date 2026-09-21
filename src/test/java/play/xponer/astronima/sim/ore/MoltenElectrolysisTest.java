package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The electrolysis cell's own chemistry, independent of the block entity — see
 * {@code design/electrolysis.md} §3 and §6.
 */
class MoltenElectrolysisTest {

    /**
     * The real numbers {@link MoltenElectrolysis#oxideMolarMassGPerMetalMol} has to
     * reproduce, checked against the actual molar masses of FeO, SiO2 and Al2O3 (per mole
     * of aluminium, since two Al atoms share one Al2O3 formula unit).
     */
    @Test
    void oxideMolarMassMatchesTheRealCompounds() {
        assertEquals(71.845, MoltenElectrolysis.oxideMolarMassGPerMetalMol(ElectrolysisSpecies.IRON),
                0.01, "FeO: Fe 55.845 + O 16.00");
        assertEquals(60.085, MoltenElectrolysis.oxideMolarMassGPerMetalMol(ElectrolysisSpecies.SILICON),
                0.01, "SiO2: Si 28.085 + O2 32.00");
        assertEquals(50.982, MoltenElectrolysis.oxideMolarMassGPerMetalMol(ElectrolysisSpecies.ALUMINUM),
                0.01, "half of Al2O3's 101.964 g/mol, since two Al atoms share one formula unit");
    }

    /** Real decomposition voltages rank iron easiest, silicon next, aluminium hardest. */
    @Test
    void speciesAreOrderedByRealDecompositionVoltage() {
        assertTrue(ElectrolysisSpecies.IRON.relativeVoltage() < ElectrolysisSpecies.SILICON.relativeVoltage(),
                "iron has to need less voltage than silicon, or the electrode cost curve lies");
        assertTrue(ElectrolysisSpecies.SILICON.relativeVoltage() < ElectrolysisSpecies.ALUMINUM.relativeVoltage(),
                "silicon has to need less voltage than aluminium");
    }

    /**
     * <em>"Does it actually conserve mass?"</em> The invariant this whole tier is built on:
     * whatever leaves as metal and oxygen is exactly what the residue lost, for every
     * randomised body and every target species.
     */
    @Test
    void massIsConservedAcrossEveryTargetAndBody() {
        Random random = new Random(20260815L);
        for (int trial = 0; trial < 500; trial++) {
            double totalGrams = random.nextDouble() * 5000 + 1;
            OreBody body = OreBody.of(totalGrams, java.util.Map.of(
                    Mineral.MAGNETITE, random.nextDouble(),
                    Mineral.SERPENTINE, random.nextDouble(),
                    Mineral.OLIVINE, random.nextDouble(),
                    Mineral.KAMACITE, random.nextDouble()));
            ElectrolysisSpecies target = ElectrolysisSpecies.values()[
                    random.nextInt(ElectrolysisSpecies.values().length)];

            MoltenElectrolysis.Charge charge = MoltenElectrolysis.Charge.of(body, target);
            double metalGrams = 0;
            double o2Grams = 0;
            for (int step = 0; step < 200 && !charge.isSpent(); step++) {
                MoltenElectrolysis.Step result = MoltenElectrolysis.step(charge, 0.1);
                metalGrams += result.metalMol() * target.molarMassGPerMol();
                o2Grams += result.o2Mol() * MoltenElectrolysis.M_O2;
                charge = result.charge();
            }

            double accountedFor = metalGrams + o2Grams + charge.residueGrams()
                    + charge.remainingOxideGrams();
            assertEquals(body.totalMass(), accountedFor, 0.01,
                    "mass appeared or vanished converting " + body + " toward " + target
                            + ": body=" + body.totalMass() + " metal=" + metalGrams
                            + " o2=" + o2Grams + " residue=" + charge.residueGrams()
                            + " remaining=" + charge.remainingOxideGrams());
        }
    }

    /**
     * <em>"One target, not a mixture"</em> — the simplification named in §3 and §7. Running
     * a charge to completion must never touch the residue mass at all, whatever the target.
     */
    @Test
    void onlyTheTargetSpeciesConvertsNeverTheResidue() {
        OreBody body = OreBody.chondrite(4000);
        MoltenElectrolysis.Charge charge = MoltenElectrolysis.Charge.of(body, ElectrolysisSpecies.SILICON);
        double residueBefore = charge.residueGrams();
        double startingOxide = charge.remainingOxideGrams();

        // Geometric decay at a fixed rate never exactly reaches zero in finite steps (the same
        // asymptote the carbonyl refiner's own step math has) - what this test actually checks
        // is that residue never moves, at any point along the way, not that the charge empties.
        for (int step = 0; step < 500; step++) {
            charge = MoltenElectrolysis.step(charge, 0.05).charge();
        }

        assertTrue(charge.remainingOxideGrams() < startingOxide * 0.01,
                "500 steps at 5% each should have converted the overwhelming majority of the"
                        + " oxide: started at " + startingOxide + " g, still " + charge.remainingOxideGrams());
        assertEquals(residueBefore, charge.residueGrams(), 1e-9,
                "the residue mass moved during conversion - the target is no longer isolated"
                        + " from the rest of the body");
    }

    /** A body with nothing electrolytic in it (pure native metal) has nothing to convert. */
    @Test
    void aBodyWithNoElectrolyticMineralHasNothingToConvert() {
        OreBody body = OreBody.of(1000, java.util.Map.of(Mineral.KAMACITE, 1.0));
        MoltenElectrolysis.Charge charge = MoltenElectrolysis.Charge.of(body, ElectrolysisSpecies.IRON);

        assertTrue(charge.isSpent(),
                "a body with no ELECTROLYTIC-tagged mineral should start already spent");
        assertEquals(1000.0, charge.residueGrams(), 0.01,
                "the whole body should be residue when none of it is this tier's feedstock");
    }

    /**
     * <em>"Feed it a body that is entirely the target oxide."</em> Every gram should be
     * recoverable, and the yield should be exactly what the stoichiometry predicts.
     */
    @Test
    void aBodyThatIsAllElectrolyticMassRecoversItsFullYieldFraction() {
        OreBody body = OreBody.of(1000, java.util.Map.of(Mineral.MAGNETITE, 1.0));
        MoltenElectrolysis.Charge charge = MoltenElectrolysis.Charge.of(body, ElectrolysisSpecies.IRON);

        double expectedOxide = 1000 * ElectrolysisSpecies.IRON.yieldFraction();
        assertEquals(expectedOxide, charge.remainingOxideGrams(), 0.01);

        MoltenElectrolysis.Step whole = MoltenElectrolysis.step(charge, 1.0);
        assertTrue(whole.charge().isSpent(), "a rate of 1.0 should convert the whole charge in one step");
        double expectedMetalMol = expectedOxide / MoltenElectrolysis.oxideMolarMassGPerMetalMol(ElectrolysisSpecies.IRON);
        assertEquals(expectedMetalMol, whole.metalMol(), 1e-6);
        assertEquals(expectedMetalMol * ElectrolysisSpecies.IRON.o2PerMetalMol(), whole.o2Mol(), 1e-6);
    }

    /** A rate of zero should move nothing, however many steps run. */
    @Test
    void zeroRateMovesNothing() {
        OreBody body = OreBody.chondrite(2000);
        MoltenElectrolysis.Charge charge = MoltenElectrolysis.Charge.of(body, ElectrolysisSpecies.ALUMINUM);
        double before = charge.remainingOxideGrams();

        MoltenElectrolysis.Step step = MoltenElectrolysis.step(charge, 0);

        assertEquals(0.0, step.metalMol(), 1e-12);
        assertEquals(0.0, step.o2Mol(), 1e-12);
        assertEquals(before, step.charge().remainingOxideGrams(), 1e-9);
    }
}
