package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.chem.Element;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The wire, priced by Ohm rather than by a percentage.
 *
 * <p>The test that matters here is {@link #theBusVoltageIsTheDecision()}. It is the whole
 * argument of {@code design/electrical.md} §3.3 as an assertion: one run, one machine, three
 * voltages, and a factor of nearly two hundred in what it costs. If that ever stops holding,
 * the tier has no content and this is a throughput number with SI labels on it.
 */
class ConductorTest {

    /** The design's worked example: twenty blocks of ordinary iron wire. */
    private static Conductor twentyBlocksOfIron() {
        return new Conductor(ConductorMaterial.IRON, Conductor.mm2(Conductor.STANDARD_MM2), 20.0);
    }

    @Test
    void resistanceIsResistivityTimesLengthOverArea() {
        // 9.71e-8 Ω·m × 20 m / 4e-6 m²
        assertEquals(0.4855, twentyBlocksOfIron().resistance(293.15), 1e-4);
    }

    @Test
    void aThickerConductorIsProportionallyBetter() {
        Conductor thin = twentyBlocksOfIron();
        Conductor fat = new Conductor(ConductorMaterial.IRON,
                Conductor.mm2(Conductor.HEAVY_MM2), 20.0);
        assertEquals(thin.resistance(293.15) / 4.0, fat.resistance(293.15), 1e-6,
                "16 mm² is four times 4 mm², so it must be a quarter of the resistance");
    }

    @Test
    void aLongerRunIsProportionallyWorse() {
        Conductor run = twentyBlocksOfIron();
        assertEquals(run.resistance(293.15) * 2, run.withLength(40).resistance(293.15), 1e-9);
    }

    /**
     * <strong>The centrepiece.</strong> A player lays twenty blocks of iron to a 250 W machine
     * and chooses a bus voltage. Same wire, same machine, same power.
     */
    @Test
    void theBusVoltageIsTheDecision() {
        Conductor run = twentyBlocksOfIron();
        double watts = 250.0;

        double at12 = run.lossWatts(watts / 12.0, 293.15);
        double at48 = run.lossWatts(watts / 48.0, 293.15);
        double at160 = run.lossWatts(watts / 160.0, 293.15);

        assertEquals(210.7, at12, 1.0, "at 12 V the run eats most of the machine");
        assertEquals(13.2, at48, 0.5, "at 48 V it is a few per cent");
        assertEquals(1.19, at160, 0.1, "at 160 V it is nothing");

        assertTrue(at12 / at160 > 150,
                "the whole engineering decision is that this ratio is enormous, not that it"
                        + " exists: " + (at12 / at160));
        assertTrue(at12 > watts * 0.8, "12 V over this run is not a tax, it is a wall");
    }

    @Test
    void theRunEatsVoltageAsWellAsPower() {
        Conductor run = twentyBlocksOfIron();
        // 250 W at 12 V is 20.83 A, and 20.83 A through 0.4855 Ω drops over ten volts —
        // which is most of a 12 V bus, and why the machine at the end barely turns.
        assertEquals(10.1, run.voltageDrop(250.0 / 12.0, 293.15), 0.3);
    }

    // ---- the material ladder ---------------------------------------------------

    /**
     * The progression is a physical fact, not a tier list: each rung is genuinely a better
     * conductor than the last, and the mod's mineral chain decides when you reach it.
     */
    @Test
    void theConductorLadderIsInTheOrderTheMineralsAllow() {
        double iron = ConductorMaterial.IRON.resistivity20C();
        double nickel = ConductorMaterial.NICKEL.resistivity20C();
        double aluminium = ConductorMaterial.ALUMINIUM.resistivity20C();
        double copper = ConductorMaterial.COPPER.resistivity20C();
        double silver = ConductorMaterial.SILVER.resistivity20C();

        assertTrue(iron > nickel, "iron is the worst common conductor, and it is what you start with");
        assertTrue(nickel > aluminium);
        assertTrue(aluminium > copper);
        assertTrue(copper > silver, "silver is the best there is, and far too dear for a corridor");

        assertEquals(5.78, iron / copper, 0.1,
                "iron really is nearly six times worse than copper — the reason the ladder is"
                        + " worth climbing at all");
    }

    /** The trap worth having: a strong metal is not a good wire. */
    @Test
    void titaniumIsAStrongMetalAndATerribleConductor() {
        assertTrue(ConductorMaterial.TITANIUM.resistivity20C()
                        > 15 * ConductorMaterial.ALUMINIUM.resistivity20C(),
                "a player who assumes titanium is an upgrade must be able to measure that it is not");
    }

    // ---- temperature ------------------------------------------------------------

    @Test
    void aHotWireIsAWorseWire() {
        double cold = ConductorMaterial.IRON.resistivity(293.15);
        double hot = ConductorMaterial.IRON.resistivity(400.0);
        assertTrue(hot > cold * 1.5,
                "at its insulation limit iron is half again as resistive — which is the runaway,"
                        + " and the reason a fuse is not optional");
    }

    @Test
    void resistivityNeverFallsBelowItsResidualValue() {
        // Linear extrapolation to the cold side would go negative, which would be a wire that
        // generates energy. It must floor instead.
        double veryCold = ConductorMaterial.IRON.resistivity(20.0);
        assertTrue(veryCold > 0, "a conductor cannot have negative resistance");
        assertEquals(ConductorMaterial.IRON.resistivity20C() * ConductorMaterial.RESIDUAL_FRACTION,
                veryCold, 1e-12);
    }

    // ---- the chemistry tie-in ---------------------------------------------------

    /**
     * A conductor knows what it is made of, which is what lets the rest of the mod reason about
     * it — recycling, tags, and the chemistry tier — instead of a second table saying so.
     */
    @Test
    void everyConductorCarriesItsOwnChemistry() {
        assertEquals(1.0, ConductorMaterial.IRON.formula().atoms(Element.IRON), 1e-9);
        assertEquals(1.0, ConductorMaterial.COPPER.formula().atoms(Element.COPPER), 1e-9);
        for (ConductorMaterial material : ConductorMaterial.values()) {
            assertTrue(material.formula().molarMass() > 0,
                    material + " must have a real composition");
            assertTrue(material.meltingPointK() > 400,
                    material + " must survive its own insulation limit");
        }
    }
}
