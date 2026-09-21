package play.xponer.astronima.sim.physio;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VitalSignsTest {
    @Test
    void healthyPacksToNothing() {
        int packed = VitalSigns.pack(new EnumMap<>(Ailment.class));
        assertTrue(VitalSigns.isHealthy(packed));
        assertTrue(VitalSigns.unpack(packed).isEmpty());
        assertEquals(Ailment.Severity.NONE, VitalSigns.worst(packed));
    }

    /** Every ailment must survive a round trip at every severity, independently. */
    @Test
    void eachAilmentRoundTripsWithoutDisturbingTheOthers() {
        for (Ailment ailment : Ailment.values()) {
            for (Ailment.Severity severity : Ailment.Severity.values()) {
                Map<Ailment, Ailment.Severity> input = new EnumMap<>(Ailment.class);
                input.put(ailment, severity);
                int packed = VitalSigns.pack(input);

                assertEquals(severity, VitalSigns.severityOf(packed, ailment), ailment + " " + severity);
                for (Ailment other : Ailment.values()) {
                    if (other != ailment) {
                        assertEquals(Ailment.Severity.NONE, VitalSigns.severityOf(packed, other),
                                ailment + " leaked into " + other);
                    }
                }
            }
        }
    }

    @Test
    void severalConditionsAtOnceAreAllReported() {
        Map<Ailment, Ailment.Severity> input = new EnumMap<>(Ailment.class);
        input.put(Ailment.HYPOXIA, Ailment.Severity.SEVERE);
        input.put(Ailment.CARBON_MONOXIDE, Ailment.Severity.MILD);
        input.put(Ailment.DECOMPRESSION, Ailment.Severity.CRITICAL);
        int packed = VitalSigns.pack(input);

        Map<Ailment, Ailment.Severity> active = VitalSigns.unpack(packed);
        assertEquals(3, active.size(), "all three must survive together");
        assertEquals(input, active);
        assertEquals(Ailment.Severity.CRITICAL, VitalSigns.worst(packed));
        assertFalse(VitalSigns.isHealthy(packed));
    }

    /**
     * The whole point of the monitor: conditions that share symptoms must still be
     * distinguishable, so each needs its own name and its own advice.
     */
    @Test
    void everyAilmentIsDistinctlyNamedAndActionable() {
        Set<String> names = new HashSet<>();
        Set<String> remedies = new HashSet<>();
        for (Ailment ailment : Ailment.values()) {
            assertTrue(names.add(ailment.displayName()), "duplicate name: " + ailment);
            assertTrue(remedies.add(ailment.remedy()), "duplicate remedy: " + ailment);
            assertFalse(ailment.remedy().isBlank(), ailment + " must say what to do");
            assertEquals(ailment.name().toLowerCase(java.util.Locale.ROOT), ailment.key());
        }
    }
}
