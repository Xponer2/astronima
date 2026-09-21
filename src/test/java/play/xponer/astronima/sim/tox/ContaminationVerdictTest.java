package play.xponer.astronima.sim.tox;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Gas;
import play.xponer.astronima.sim.GasMixture;
import play.xponer.astronima.sim.RoomState;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The analyzer's answer to <em>"something is wrong in here — what?"</em>
 */
class ContaminationVerdictTest {

    /** A habitat-sized room holding ordinary air, ready to be spoiled. */
    private static RoomState habitat() {
        RoomState room = new RoomState(1, 125, new GasMixture(), 293.15);
        room.addGasAt(Gas.OXYGEN, 850, 293.15);
        room.addGasAt(Gas.NITROGEN, 3200, 293.15);
        return room;
    }

    /**
     * <em>"The panel is full of numbers and I am still dying."</em>
     *
     * <p><strong>The row the whole class exists for.</strong> Ranking by partial pressure
     * would nominate carbon dioxide in almost every room that has ever held a person, while
     * chlorine — dangerous a thousandfold lower — sat unmentioned underneath it. The ranking
     * has to be by what the gas is <em>doing</em>, not by how much of it there is.
     */
    @Test
    void theWorstGasWinsAndNotTheLargestOne() {
        RoomState room = habitat();
        room.addGasAt(Gas.CARBON_DIOXIDE, 60, 293.15);   // plenty of it, and survivable
        room.addGasAt(Gas.CHLORINE, 0.5, 293.15);        // a trace, and far worse

        ContaminationVerdict.Reading reading = ContaminationVerdict.read(room);

        assertEquals(Gas.CHLORINE, reading.gas(),
                "the verdict named " + reading.gas() + " while " + room.partialPressureKPa(
                        Gas.CHLORINE) + " kPa of chlorine was in the room - it is ranking by"
                        + " quantity, so the dangerous gases will always hide under the CO2");
    }

    /**
     * <em>"So I should vent the module because I have been breathing?"</em>
     *
     * <p>No, and getting this wrong would cost the instrument its credibility. Carbon dioxide
     * has a machine that takes it out at the rate crew make it. An instrument that answered
     * "dump your atmosphere" to the most common reading in the game is one the player stops
     * reading long before the day it matters.
     */
    @Test
    void aGasWithAMachineIsToldToUseTheMachine() {
        RoomState room = habitat();
        room.addGasAt(Gas.CARBON_DIOXIDE, 200, 293.15);

        ContaminationVerdict.Reading reading = ContaminationVerdict.read(room);

        assertFalse(reading.isClean(),
                "a room at " + room.partialPressureKPa(Gas.CARBON_DIOXIDE)
                        + " kPa of CO2 reported nothing wrong at all");
        assertEquals(ContaminationVerdict.Remedy.FILTER, reading.remedy(),
                "the answer to CO2 was " + reading.remedy() + " rather than running a"
                        + " scrubber - the instrument reaches for the biggest hammer");
        assertTrue(reading.advice().toLowerCase().contains("scrubber"), reading.advice());
    }

    /**
     * <em>"Nothing filters this. Now what?"</em>
     *
     * <p>The gap this whole slice was opened for: six shipped hazards with a diagnosis and no
     * remedy. The verdict has to say the thing the player can actually do.
     */
    @Test
    void aGasWithNoMachineIsToldToPurge() {
        RoomState room = habitat();
        room.addGasAt(Gas.CHLORINE, 1.0, 293.15);

        ContaminationVerdict.Reading reading = ContaminationVerdict.read(room);

        assertEquals(ContaminationVerdict.Remedy.PURGE, reading.remedy());
        assertTrue(reading.needsPurge());
        assertTrue(reading.advice().toLowerCase().contains("purge"), reading.advice());
    }

    /** Clean air says nothing. A line that is always on screen is a line nobody reads. */
    @Test
    void aCleanRoomHasNothingToSay() {
        ContaminationVerdict.Reading reading = ContaminationVerdict.read(habitat());

        assertTrue(reading.isClean());
        assertEquals("", reading.advice());
        assertEquals(ContaminationVerdict.Remedy.NONE, reading.remedy());
    }

    /**
     * The list of filterable species and the machines that exist must not drift apart.
     *
     * <p>If someone builds a machine that takes out ammonia and forgets this list, the
     * instrument will keep telling players to dump their atmosphere over a gas they could
     * have filtered — which is the quiet kind of wrong, since the advice still works.
     */
    @Test
    void everyGasTheModCanRemoveIsAnsweredWithTheMachine() {
        assertTrue(ContaminationVerdict.isFilterable(Gas.CARBON_DIOXIDE),
                "the scrubber removes CO2 and the verdict does not know it");
        assertTrue(ContaminationVerdict.isFilterable(Gas.WATER_VAPOR),
                "the dehumidifier removes water vapour and the verdict does not know it");
        assertFalse(ContaminationVerdict.isFilterable(Gas.CHLORINE),
                "chlorine is listed as filterable and nothing in the mod filters it");
    }
}
