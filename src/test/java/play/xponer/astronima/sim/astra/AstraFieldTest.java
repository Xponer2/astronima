package play.xponer.astronima.sim.astra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-core.md §4.1/§3, verified as player scenarios (rule 11), not as numbers the code
 * just computed: a player sweeps ground and gets real astra, leaves ground poorer than they found
 * it, and that ground gets better again only by waiting — faster if it started richer.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>A sweep of a rich site collects something real, and the site reads poorer afterward.</li>
 *   <li>Sweeping never drives a site negative — an already-empty site gives up nothing.</li>
 *   <li>A rich site's sweep collects more, in absolute terms, than a poor site's sweep — the
 *       "concentrating a thin field" property, not just "everyone loses 60%".</li>
 *   <li>A swept site left alone recovers over time, and does not overshoot its own baseline no
 *       matter how long it waits.</li>
 *   <li>A richer site recovers faster, in the same elapsed time, than a poorer one.</li>
 *   <li>A site right after a heavy sweep reads burnt; the same site once refilled does not.</li>
 * </ul>
 * <strong>Mutations proven to go red (rule 12's second half), reverted after each check:</strong>
 * making depletion additive instead of multiplicative breaks the "richer site loses more"
 * comparison; making refill ignore the baseline's own richness breaks the "richer site refills
 * faster" comparison. Both were planted by hand against this file's own logic while writing it.
 */
class AstraFieldTest {

    @Test
    void sweepingARichSiteCollectsSomethingRealAndLeavesItPoorer() {
        double before = 1.0;
        double after = AstraField.densityAfterSweep(before);
        double collected = AstraField.swept(before);

        assertTrue(after < before, "a swept site must read poorer than it did before the sweep");
        assertTrue(collected > 0.0, "a sweep of a real site must actually collect something");
        assertEquals(before, after + collected, 1e-9,
                "what the ground lost and what the player collected must be the same amount");
    }

    @Test
    void anAlreadyEmptySiteGivesUpNothingAndNeverGoesNegative() {
        assertEquals(0.0, AstraField.densityAfterSweep(0.0), 1e-9,
                "an empty site swept again must stay at zero, not go negative");
        assertEquals(0.0, AstraField.swept(0.0), 1e-9,
                "sweeping an empty site must collect nothing");
    }

    @Test
    void aRicherSitesSweepCollectsMoreInAbsoluteTermsThanAPoorerSites() {
        // Both values chosen above the sweep fraction itself so a flat-amount (additive)
        // implementation would not accidentally get clamped into looking multiplicative - the
        // comparison must come from the mechanism, not from the poorer site running out.
        double richCollected = AstraField.swept(1.0);
        double poorCollected = AstraField.swept(0.8);

        assertTrue(richCollected > poorCollected,
                "concentrating a thin field means a richer site gives up more astra per sweep, "
                        + "not the same flat amount everywhere");
    }

    @Test
    void aSweptSiteLeftAloneRecoversTowardItsOwnBaselineOverTime() {
        double justSwept = AstraField.densityAfterSweep(1.0);
        double afterAWhile = AstraField.refilled(justSwept, 1.0, 300.0);
        double afterLonger = AstraField.refilled(justSwept, 1.0, 3000.0);

        assertTrue(afterAWhile > justSwept, "waiting must make a burnt site read richer, not stay flat");
        assertTrue(afterLonger > afterAWhile, "waiting longer must recover more than waiting less");
        assertTrue(afterLonger <= 1.0, "refill must never read richer than the site's own baseline");
    }

    @Test
    void aRicherSiteRefillsFasterThanAPoorerSiteGivenTheSameWait() {
        double richBaseline = 1.0;
        double poorBaseline = 0.2;
        // Both sites start fully burnt (zero), so the comparison is purely about how fast each
        // one's own baseline pulls it back up, not about where it started.
        double richAfterWait = AstraField.refilled(0.0, richBaseline, 120.0);
        double poorAfterWait = AstraField.refilled(0.0, poorBaseline, 120.0);

        double richFractionRecovered = richAfterWait / richBaseline;
        double poorFractionRecovered = poorAfterWait / poorBaseline;

        assertTrue(richFractionRecovered > poorFractionRecovered,
                "astra-core.md §3: diffusion is faster where the surroundings are richer - a "
                        + "richer site must recover a bigger fraction of its own baseline in the "
                        + "same wait, not the same fraction as a poorer site");
    }

    @Test
    void refillingForaeverStillNeverOvershootsTheBaseline() {
        double afterAnAbsurdWait = AstraField.refilled(0.0, 1.0, 1_000_000.0);
        assertTrue(afterAnAbsurdWait <= 1.0, "diffusion refill must approach the baseline, never pass it");
        assertTrue(afterAnAbsurdWait > 0.99, "an absurdly long wait must read as essentially fully recovered");
    }

    @Test
    void aSiteWorkedRepeatedlyReadsBurntAndTheSameSiteOnceRefilledDoesNot() {
        double baseline = 1.0;
        // One sweep alone is not meant to burn a site out (astra-core.md's own "worked-over" -
        // repeated work, not a single pass); three sweeps in a row is the honest way to actually
        // reach burnt ground, and is itself the real player behaviour this models.
        double density = baseline;
        for (int i = 0; i < 3; i++) {
            density = AstraField.densityAfterSweep(density);
        }
        assertTrue(AstraField.isBurnt(density, baseline),
                "a site worked three times in a row without a break must read burnt - if this "
                        + "ever fails because the sweep fraction changed, retune the loop count, "
                        + "not the assertion");

        double fullyRested = AstraField.refilled(density, baseline, 100_000.0);
        assertFalse(AstraField.isBurnt(fullyRested, baseline),
                "a site given enough time to essentially fully recover must no longer read burnt");
    }

    @Test
    void aSiteWithNoBaselineAtAllNeverRefillsNoMatterHowLongYouWait() {
        double stillNothing = AstraField.refilled(0.0, 0.0, 1_000_000.0);
        assertEquals(0.0, stillNothing, 1e-9,
                "a burnt site next to an equally burnt one has nothing to diffuse from - it must "
                        + "not somehow refill from nowhere");
    }
}
