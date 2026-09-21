package play.xponer.astronima.sim.physio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Plan the test (rule 12): design/biomonitor-chips.md §7.
 */
class DiagnosisTest {

    @Test
    void noChipShowsTheRawSymptomForAnyAilment() {
        for (Ailment ailment : Ailment.values()) {
            assertEquals(Diagnosis.Detail.RAW_SYMPTOM, Diagnosis.detailFor(ailment, false),
                    ailment + " should never be diagnosed with no chip at all");
        }
    }

    @Test
    void aChipNamesEveryIdentifiedAilmentInFull() {
        for (Ailment ailment : Ailment.values()) {
            if (ailment.isUnidentified()) {
                continue;
            }
            assertEquals(Diagnosis.Detail.FULL, Diagnosis.detailFor(ailment, true),
                    ailment + " is a real, measurable cause and a chip should name it outright");
        }
    }

    @Test
    void aChipAloneStillLeavesUnknownInfectionAsSystemAndRegionOnly() {
        assertEquals(Diagnosis.Detail.SYSTEM_REGION,
                Diagnosis.detailFor(Ailment.UNKNOWN_INFECTION, true),
                "an organism is not a directly-measurable quantity - a basic chip cannot resolve it");
    }

    @Test
    void aBorrowedSymptomIsNamedExactlyLikeTheRealThing() {
        // pathogens.md's own misdirection depends on this: a strain expressing as hypothermia
        // must read as real hypothermia, not as a hint that something else is going on.
        assertEquals(Diagnosis.Detail.FULL, Diagnosis.detailFor(Ailment.HYPOTHERMIA, true));
    }
}
