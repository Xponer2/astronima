package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HabitatStandardTest {
    private static final double GOOD_PPO2 = 21.0;
    private static final double GOOD_PRESSURE = 101.0;
    private static final double GOOD_PPCO2 = 0.04;

    @Test
    void aSealedRoomOfDecentSizeIsAShelter() {
        assertTrue(HabitatStandard.isSealedShelter(true, 27));
    }

    /** An unsealed room is not shelter however large it is. */
    @Test
    void anOpenRoomIsNeverShelter() {
        assertFalse(HabitatStandard.isSealedShelter(false, 1000));
    }

    /**
     * A single sealed block is not a habitat, and the minimum exists so the milestone
     * cannot be claimed by walling yourself into a one-block hole.
     */
    @Test
    void aCupboardDoesNotCount() {
        assertFalse(HabitatStandard.isSealedShelter(true, 1));
        assertTrue(HabitatStandard.isSealedShelter(true, HabitatStandard.MIN_VOLUME_BLOCKS));
    }

    @Test
    void aProperlyPressurisedRoomIsAHabitat() {
        assertTrue(HabitatStandard.isBreathableHabitat(true, 27,
                GOOD_PPO2, GOOD_PRESSURE, GOOD_PPCO2));
    }

    /**
     * Every one of the four conditions has to be able to fail the test on its own,
     * because each is a distinct way to die in a room that otherwise looks fine.
     */
    @Test
    void eachConditionCanFailAlone() {
        assertFalse(HabitatStandard.isBreathableHabitat(false, 27,
                        GOOD_PPO2, GOOD_PRESSURE, GOOD_PPCO2),
                "an unsealed room does not stay breathable");
        assertFalse(HabitatStandard.isBreathableHabitat(true, 27,
                        5.0, GOOD_PRESSURE, GOOD_PPCO2),
                "thin oxygen is not breathable however pressurised");
        assertFalse(HabitatStandard.isBreathableHabitat(true, 27,
                        GOOD_PPO2, 3.0, GOOD_PPCO2),
                "below the Armstrong limit your blood boils, oxygen or not");
        assertFalse(HabitatStandard.isBreathableHabitat(true, 27,
                        GOOD_PPO2, GOOD_PRESSURE, 4.0),
                "carbon dioxide poisons a room that has plenty of oxygen");
    }

    /**
     * The advancement and the biomonitor must agree about what is breathable. A room
     * the monitor calls survivable and the milestone calls insufficient would be the
     * game arguing with itself.
     */
    @Test
    void theThresholdMatchesTheRestOfThePhysiology() {
        assertTrue(O2Status.classify(HabitatStandard.BREATHABLE_PPO2_KPA) == O2Status.NORMAL,
                "the habitat threshold should sit inside the normal oxygen band");
        assertFalse(O2Status.classify(HabitatStandard.BREATHABLE_PPO2_KPA - 3) == O2Status.NORMAL,
                "and just below it should not be normal");
    }

    /** The Armstrong limit is a real number, not a tuned one. */
    @Test
    void theArmstrongLimitIsWhereWaterBoilsAtBodyTemperature() {
        assertTrue(HabitatStandard.ARMSTRONG_LIMIT_KPA > 6.0
                        && HabitatStandard.ARMSTRONG_LIMIT_KPA < 7.0,
                "about 6.3 kPa, and it should stay that because it is physics");
    }

    /** Shelter is a strictly weaker claim than habitat, so one implies the other. */
    @Test
    void everyHabitatIsAlsoShelter() {
        boolean habitat = HabitatStandard.isBreathableHabitat(true, 27,
                GOOD_PPO2, GOOD_PRESSURE, GOOD_PPCO2);
        assertTrue(habitat && HabitatStandard.isSealedShelter(true, 27),
                "a breathable habitat must also qualify as shelter");
    }
}
