package play.xponer.astronima.sim.airlock;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.airlock.DeviceBinding.Role;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Commissioning, as the sequence of clicks a player actually makes.
 *
 * <p>Not "does an EnumMap store a long" — the rows here are the things that go wrong when
 * someone stands at a panel and fills it in: they bind in the wrong order, they re-bind a
 * terminal they already filled, they land the same door on both ends, they clear one
 * terminal and expect the other three to still be there.
 */
class DeviceBindingTest {

    // Devices are opaque longs here, exactly as the model sees them. Named so the
    // scenarios read like the build rather than like an integer test.
    private static final long INNER = 101;
    private static final long OUTER = 202;
    private static final long PUMP = 303;
    private static final long TANK = 404;

    /** A panel filled in the order the guide gives. */
    private static DeviceBinding commissioned() {
        DeviceBinding bindings = new DeviceBinding();
        bindings.bind(Role.INNER_DOOR, INNER);
        bindings.bind(Role.OUTER_DOOR, OUTER);
        bindings.bind(Role.PUMP, PUMP);
        bindings.bind(Role.TANK, TANK);
        return bindings;
    }

    /**
     * <em>"I clicked all four terminals and clicked the four blocks."</em>
     *
     * <p>The whole point: the panel is complete and each terminal holds the device the
     * player put on it — not the one next to it.
     */
    @Test
    void everyTerminalHoldsTheDeviceItWasGiven() {
        DeviceBinding bindings = commissioned();

        assertTrue(bindings.complete(), "four filled terminals is a commissioned panel");
        assertTrue(bindings.unbound().isEmpty());
        assertEquals(INNER, bindings.device(Role.INNER_DOOR));
        assertEquals(OUTER, bindings.device(Role.OUTER_DOOR));
        assertEquals(PUMP, bindings.device(Role.PUMP));
        assertEquals(TANK, bindings.device(Role.TANK));
    }

    /**
     * <em>"I only got as far as the doors before I ran out of pipe."</em>
     *
     * <p>A half-commissioned panel is the normal state while building, so it has to say
     * <em>which</em> terminals are still empty — that list is what the panel draws as
     * dashed outlines, and it is the player's to-do list.
     */
    @Test
    void aHalfFilledPanelNamesTheTerminalsStillEmpty() {
        DeviceBinding bindings = new DeviceBinding();
        bindings.bind(Role.OUTER_DOOR, OUTER);
        bindings.bind(Role.INNER_DOOR, INNER);

        assertFalse(bindings.complete());
        assertEquals(EnumSet.of(Role.PUMP, Role.TANK), bindings.unbound());
        assertEquals(DeviceBinding.NONE, bindings.device(Role.PUMP));
    }

    /**
     * <em>"I clicked the wrong door, so I clicked the terminal again and clicked the right
     * one."</em>
     *
     * <p>Re-binding a filled terminal replaces it. Refusing until the player cleared it
     * first would be a second step that buys nothing, and mis-clicking is the single most
     * common thing that happens at a panel.
     */
    @Test
    void rebindingATerminalReplacesWhatWasThere() {
        DeviceBinding bindings = commissioned();
        long betterPump = 999;

        bindings.bind(Role.PUMP, betterPump);

        assertEquals(betterPump, bindings.device(Role.PUMP));
        assertTrue(bindings.complete(), "replacing a device does not un-commission the panel");
        assertEquals(TANK, bindings.device(Role.TANK), "the other terminals are untouched");
    }

    /**
     * <em>"I cleared the pump terminal to re-run the pipework."</em>
     *
     * <p>Clearing empties exactly one terminal. A CLEAR that took the neighbouring role
     * with it would be discovered only by a player whose airlock stopped working for no
     * visible reason.
     */
    @Test
    void clearingATerminalEmptiesThatOneOnly() {
        DeviceBinding bindings = commissioned();

        bindings.clear(Role.PUMP);

        assertEquals(EnumSet.of(Role.PUMP), bindings.unbound());
        assertFalse(bindings.complete());
        assertEquals(INNER, bindings.device(Role.INNER_DOOR));
        assertEquals(OUTER, bindings.device(Role.OUTER_DOOR));
        assertEquals(TANK, bindings.device(Role.TANK));
    }

    /**
     * <em>"Both my doors are in the same wall, so I clicked the same one twice."</em>
     *
     * <p>This is the mistake nothing on the block can reveal — the door is a perfectly good
     * door, it just cannot be both ends. The model stores what the player asked for and
     * <em>reports the clash</em>, so the panel can name it on the terminal they filled
     * instead of the click silently doing nothing.
     */
    @Test
    void oneDoorOnTwoTerminalsIsReportedRatherThanSwallowed() {
        DeviceBinding bindings = commissioned();

        bindings.bind(Role.INNER_DOOR, OUTER);

        assertTrue(bindings.isShared(Role.INNER_DOOR), "the inner terminal is the outer door");
        assertTrue(bindings.isShared(Role.OUTER_DOOR), "and it is reported at both ends");
        assertEquals(EnumSet.of(Role.INNER_DOOR, Role.OUTER_DOOR),
                bindings.rolesHolding(OUTER));
    }

    /** Four different devices clash with nothing — the check must not cry wolf. */
    @Test
    void aProperlyCommissionedPanelReportsNoClash() {
        DeviceBinding bindings = commissioned();

        for (Role role : Role.values()) {
            assertFalse(bindings.isShared(role), role + " reported a clash that is not there");
        }
    }

    /**
     * <em>"The pump I bound got mined."</em>
     *
     * <p>Asking which terminals a block sits on is how a broken block tells the panel who
     * to name. A block that is bound to nothing must answer with nothing rather than with
     * a role picked by accident.
     */
    @Test
    void aBlockNobodyBoundIsOnNoTerminal() {
        DeviceBinding bindings = commissioned();

        assertEquals(EnumSet.of(Role.PUMP), bindings.rolesHolding(PUMP));
        assertTrue(bindings.rolesHolding(555).isEmpty());
        assertTrue(bindings.rolesHolding(DeviceBinding.NONE).isEmpty(),
                "the empty marker is not a device and must never match a terminal");
    }

    /**
     * A controller nobody has commissioned yet — the state the migration looks for, and
     * the state a freshly placed block is in.
     */
    @Test
    void aFreshPanelIsEmptyAndKnowsIt() {
        DeviceBinding bindings = new DeviceBinding();

        assertTrue(bindings.empty());
        assertFalse(bindings.complete());
        assertEquals(EnumSet.allOf(Role.class), bindings.unbound());

        bindings.bind(Role.TANK, TANK);
        assertFalse(bindings.empty(), "one filled terminal is not a fresh panel");

        bindings.clearAll();
        assertTrue(bindings.empty(), "clearing everything puts it back to fresh");
    }

    /** Terminals are captioned with what they are, not with an enum constant. */
    @Test
    void terminalsAreCaptionedInWords() {
        assertEquals("INNER DOOR", Role.INNER_DOOR.label());
        assertEquals("outer door", Role.OUTER_DOOR.words());
    }
}
