package play.xponer.astronima.sim.metal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import play.xponer.astronima.sim.metal.IlmeniteReduction.Charge;
import play.xponer.astronima.sim.metal.IlmeniteReduction.Step;

/**
 * Reducing ilmenite, as the several ways a player spins the drum and either makes iron or loses it.
 *
 * <p>The blow-out scenario drives the real machine path (rule 13): {@link CentrifugalBed} turns a
 * grind and a spin into contact and entrainment, and {@link IlmeniteReduction} spends that on the
 * charge — the same two calls the block will make, in the same order.
 */
class IlmeniteReductionTest {

    /** Unlimited hydrogen, for the runs where the gas is not the thing under test. */
    private static final double AMPLE_H2 = 1e9;

    /**
     * <em>"Set it right and it makes iron, titania and water, one of each."</em>
     *
     * <p>A boiling bed with hydrogen to spare reduces the whole charge: equal moles of iron and
     * titania stay in the drum, and one mole of hydrogen is spent and one of water swept for every
     * mole of iron. The equation is balanced, and so is the batch.
     */
    @Test
    void aMatchedRunReducesTheChargeToIronTitaniaAndWater() {
        Charge charge = Charge.ofIlmenite(10);
        double water = 0;
        double h2 = 0;
        for (int i = 0; i < 500 && !charge.isReduced(); i++) {
            Step step = IlmeniteReduction.step(charge, AMPLE_H2, 1.0, 0.0, 0.1);
            water += step.waterProducedMol();
            h2 += step.h2ConsumedMol();
            charge = step.charge();
        }
        assertTrue(charge.isReduced(), "the charge never finished reducing");
        assertEquals(10, charge.ironMol(), 1e-6, "all ten moles of iron should be in the drum");
        assertEquals(10, charge.titaniaMol(), 1e-6, "and ten of titania beside it");
        assertEquals(10, water, 1e-6, "one mole of water swept per mole of iron");
        assertEquals(10, h2, 1e-6, "one mole of hydrogen spent per mole of iron");
    }

    /**
     * <em>"Does it give the hydrogen back like the refiner gives back its CO?"</em>
     *
     * <p><strong>No — it is spent, and that is the contrast the phase is built on.</strong> The
     * hydrogen takes the oxygen and leaves as water; it does not come back. So it is a hard limit:
     * with only three moles free, only three moles of ilmenite reduce however good the bed, and
     * those three moles of hydrogen are gone.
     */
    @Test
    void theHydrogenIsSpentNotHandedBack() {
        Step step = IlmeniteReduction.step(Charge.ofIlmenite(10), 3.0, 1.0, 0.0, 1.0);

        assertEquals(3, step.reducedMol(), 1e-9,
                "a boiling bed with only 3 mol of hydrogen should reduce exactly 3 mol of ilmenite");
        assertEquals(3, step.h2ConsumedMol(), 1e-9, "and spend all three");
        assertEquals(7, step.charge().ilmeniteMol(), 1e-9, "seven moles of ilmenite left unreduced");
    }

    /**
     * <em>"It is at temperature, it has hydrogen, and nothing is happening."</em>
     *
     * <p>Then it is spun too fast and packed to the wall — contact is zero, the gas channels past
     * a fixed bed, and no amount of hydrogen or time reduces anything. The stall, as opposed to
     * the blow-out, costs nothing but time.
     */
    @Test
    void aBedPackedToTheWallReducesNothing() {
        Charge charge = Charge.ofIlmenite(10);
        for (int i = 0; i < 500; i++) {
            charge = IlmeniteReduction.step(charge, AMPLE_H2, 0.0, 0.0, 0.1).charge();
        }
        assertEquals(10, charge.ilmeniteMol(), 1e-9,
                "with no contact the charge should be untouched");
        assertEquals(0, charge.ironMol(), 1e-9);
    }

    /**
     * <em>"I ground it to dust, spun it gently, and got almost no iron back."</em>
     *
     * <p><strong>The expensive mistake, and the reason the spin is a decision.</strong> Fine dust
     * at a slow spin blows out of the exhaust — feed and freshly-made iron alike — faster than it
     * reduces, so the drum empties out the vent and next to nothing is recovered. Contrast a
     * matched grind and spin, which keeps essentially all of it.
     */
    @Test
    void spinningTooSlowBlowsTheFeedOutTheExhaust() {
        double matched = recoveredIron(120, 50);   // grain-size feed, mid-window
        double blownOut = recoveredIron(30, 30);    // fine dust, below its 60 rpm floor

        assertTrue(matched > 9.9,
                "a matched run should recover nearly all ten moles, got " + matched);
        assertTrue(blownOut < 0.5,
                "a bed blown out the exhaust should recover a fraction, got " + blownOut);
    }

    /** Runs a full batch through the real two-call machine path and returns the iron left to tap. */
    private static double recoveredIron(double grindMicrons, double rpm) {
        double contact = CentrifugalBed.contactQuality(grindMicrons, rpm);
        double entrainment = CentrifugalBed.entrainmentSeverity(grindMicrons, rpm);
        Charge charge = Charge.ofIlmenite(10);
        for (int i = 0; i < 3000 && !charge.isReduced(); i++) {
            charge = IlmeniteReduction.step(charge, AMPLE_H2, contact, entrainment, 0.1).charge();
        }
        return charge.ironMol();
    }
}
