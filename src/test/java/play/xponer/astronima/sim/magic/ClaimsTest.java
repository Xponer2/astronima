package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/astra-research-m4a.md §4.
 */
class ClaimsTest {

    @Test
    void sameElementsWantsOrionAndHelix() {
        assertEquals(Set.of("orion_nebula", "helix_nebula"), Claims.SAME_ELEMENTS.requiredEvidence());
    }

    @Test
    void holdingBothCorrectPlatesResolves() {
        var plates = List.of(
                new CapturedSpectrum(ObservationTarget.ORION_NEBULA, 0.0),
                new CapturedSpectrum(ObservationTarget.HELIX_NEBULA, 0.0));
        var resolution = Research.resolve(ResearchState.NONE, Claims.SAME_ELEMENTS,
                Claims.evidenceFor(Claims.SAME_ELEMENTS, plates));
        assertTrue(resolution.held());
    }

    @Test
    void holdingOnlyOneRefutes() {
        var plates = List.of(new CapturedSpectrum(ObservationTarget.ORION_NEBULA, 0.0));
        var resolution = Research.resolve(ResearchState.NONE, Claims.SAME_ELEMENTS,
                Claims.evidenceFor(Claims.SAME_ELEMENTS, plates));
        assertTrue(!resolution.held());
    }

    @Test
    void holdingNeitherRefutes() {
        var resolution = Research.resolve(ResearchState.NONE, Claims.SAME_ELEMENTS,
                Claims.evidenceFor(Claims.SAME_ELEMENTS, List.of()));
        assertTrue(!resolution.held());
    }

    /** An unrelated plate (not one of this claim's own evidence ids) is filtered out before
     *  resolve ever sees it — a player will realistically carry more than one exposure. */
    @Test
    void anUnrelatedThirdPlateDoesNotPreventResolving() {
        var plates = List.of(
                new CapturedSpectrum(ObservationTarget.ORION_NEBULA, 0.0),
                new CapturedSpectrum(ObservationTarget.HELIX_NEBULA, 0.0),
                new CapturedSpectrum(ObservationTarget.PLEIADES, 0.0));
        var resolution = Research.resolve(ResearchState.NONE, Claims.SAME_ELEMENTS,
                Claims.evidenceFor(Claims.SAME_ELEMENTS, plates));
        assertTrue(resolution.held());
    }

    /** Two plates of the same nebula are one piece of evidence, not two. */
    @Test
    void evidenceForCollapsesDuplicateTargets() {
        var plates = List.of(
                new CapturedSpectrum(ObservationTarget.ORION_NEBULA, 0.0),
                new CapturedSpectrum(ObservationTarget.ORION_NEBULA, 5.0));
        assertEquals(Set.of("orion_nebula"), Claims.evidenceFor(Claims.SAME_ELEMENTS, plates));
    }

    /** An unrelated plate contributes nothing to this claim's own evidence set — proven directly,
     *  not only indirectly through whether resolve happens to still succeed. */
    @Test
    void evidenceForExcludesObjectsTheClaimDoesNotWant() {
        var plates = List.of(new CapturedSpectrum(ObservationTarget.PLEIADES, 0.0));
        assertEquals(Set.of(), Claims.evidenceFor(Claims.SAME_ELEMENTS, plates));
    }

    @Test
    void objectIdIsLowercaseEnumName() {
        assertEquals("orion_nebula", Claims.objectId(ObservationTarget.ORION_NEBULA));
    }

    /** {@code ClaimResolvePayload}'s own evidence source (design/astra-research-m4b.md §3) — a
     *  set of identified object ids, filtered the same way as the plates overload. */
    @Test
    void evidenceForIdentifiedObjectsResolvesWhenBothArePresent() {
        var identified = Set.of("orion_nebula", "helix_nebula");
        var resolution = Research.resolve(ResearchState.NONE, Claims.SAME_ELEMENTS,
                Claims.evidenceFor(Claims.SAME_ELEMENTS, identified));
        assertTrue(resolution.held());
    }

    @Test
    void evidenceForIdentifiedObjectsExcludesWhatTheClaimDoesNotWant() {
        var identified = Set.of("orion_nebula", "pleiades");
        assertEquals(Set.of("orion_nebula"), Claims.evidenceFor(Claims.SAME_ELEMENTS, identified));
    }

    /** design/astra-research-m4b.md §4's own world event: a claim resolve attempt must depend on
     *  identification, not merely capture — captured-but-unidentified objects offer no evidence
     *  at all, closing §4a.0's hole for real rather than only at the network-payload layer. */
    @Test
    void beingMerelyCapturedIsNotEvidenceOnceIdentificationExists() {
        var capturedOnly = Set.of("orion_nebula", "helix_nebula");
        var state = ResearchState.NONE.withCaptured("orion_nebula").withCaptured("helix_nebula");
        assertEquals(Set.of(), Claims.evidenceFor(Claims.SAME_ELEMENTS, state.identifiedObjects()),
                "capturedTargets is not identifiedObjects — a resolve reading the latter must see nothing yet");
        // Sanity: the same two ids *would* satisfy the claim once actually identified.
        assertEquals(capturedOnly, Claims.evidenceFor(Claims.SAME_ELEMENTS, capturedOnly));
    }

    /**
     * The second claim (design/astra-research.md §3.3, substitution recorded in §3.3.1): the
     * generic resolve mechanism is already proven by {@code SAME_ELEMENTS}'s own tests above,
     * so this only has to prove {@code METAL_ASSAY}'s own specific evidence set is right.
     */
    @Test
    void metalAssayWantsAndromedaAndM32() {
        assertEquals(Set.of("andromeda_galaxy", "m32"), Claims.METAL_ASSAY.requiredEvidence());
    }

    @Test
    void metalAssayResolvesOnceBothAreIdentified() {
        var identified = Set.of("andromeda_galaxy", "m32");
        var resolution = Research.resolve(ResearchState.NONE, Claims.METAL_ASSAY,
                Claims.evidenceFor(Claims.METAL_ASSAY, identified));
        assertTrue(resolution.held());
    }

    @Test
    void metalAssayDoesNotResolveOnAndromedaAlone() {
        var identified = Set.of("andromeda_galaxy");
        var resolution = Research.resolve(ResearchState.NONE, Claims.METAL_ASSAY,
                Claims.evidenceFor(Claims.METAL_ASSAY, identified));
        assertTrue(!resolution.held());
    }

    /** Every real object both claims share (H_ALPHA's Orion/Helix pair, IRON_I's Andromeda/M32
     *  pair) must actually carry the line the claim's own doc says it does — otherwise the claim
     *  would be resolvable evidence-wise while the "same line" story it tells is simply false. */
    @Test
    void theClaimedSharedLineIsActuallyOnBothObjects() {
        assertTrue(ObservationTarget.ANDROMEDA_GALAXY.lines().contains(SpectralLine.IRON_I));
        assertTrue(ObservationTarget.M32.lines().contains(SpectralLine.IRON_I));
    }
}
