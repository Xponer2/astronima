package play.xponer.astronima.sim.physio;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.physio.Macronutrition.MacroProfile;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MacroProfilesTest {

    @Test
    void algaeBiomassIsRealProteinHeavy() {
        MacroProfile profile = MacroProfiles.of("astronima:algae_biomass").orElseThrow();
        assertTrue(profile.proteinFraction() > profile.carbohydrateFraction(),
                "real Spirulina/Chlorella biomass is protein-dominant");
        assertTrue(profile.proteinFraction() > profile.fatFraction());
    }

    @Test
    void lettuceIsRealLowAcrossTheBoard() {
        MacroProfile lettuce = MacroProfiles.of("astronima:lettuce").orElseThrow();
        MacroProfile algae = MacroProfiles.of("astronima:algae_biomass").orElseThrow();
        assertTrue(lettuce.proteinFraction() < algae.proteinFraction(),
                "real lettuce is mostly water and fibre, not a protein source");
        assertTrue(lettuce.proteinFraction() + lettuce.carbohydrateFraction() + lettuce.fatFraction() < 0.1,
                "real lettuce's dry content is a small share of the whole food");
    }

    @Test
    void anUnregisteredFoodResolvesToEmptyNotAGuess() {
        assertEquals(Optional.empty(), MacroProfiles.of("minecraft:apple"));
    }
}
