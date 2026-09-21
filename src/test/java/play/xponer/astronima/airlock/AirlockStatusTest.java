package play.xponer.astronima.airlock;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.airlock.AirlockCycle;
import play.xponer.astronima.sim.airlock.DeviceBinding.Problem;
import play.xponer.astronima.sim.airlock.DeviceBinding.Role;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The panel must say what the machine says.
 *
 * <p>It is the only place a player can see what they commissioned, so it is trusted
 * absolutely — and a readout that is trusted and wrong is worse than none at all. The
 * status crosses to the client as a bare int array, which is exactly where a panel starts
 * lying quietly: one index inserted in the middle and the tank gauge shows the habitat's
 * pressure with nothing failing anywhere. These round-trip every field through the same
 * array the container syncs.
 */
class AirlockStatusTest {

    private static Map<Role, AirlockStatus.Terminal> terminals(
            Problem inner, int innerOffset, Problem outer, int outerOffset,
            Problem pump, Problem tank) {
        Map<Role, AirlockStatus.Terminal> map = new EnumMap<>(Role.class);
        map.put(Role.INNER_DOOR, new AirlockStatus.Terminal(inner, innerOffset));
        map.put(Role.OUTER_DOOR, new AirlockStatus.Terminal(outer, outerOffset));
        map.put(Role.PUMP, new AirlockStatus.Terminal(pump, AirlockStatus.packOffset(0, 0, 6)));
        map.put(Role.TANK, new AirlockStatus.Terminal(tank, AirlockStatus.packOffset(0, 0, 7)));
        return map;
    }

    private static AirlockStatus sample() {
        return new AirlockStatus(
                AirlockCycle.Phase.PUMPING, AirlockResolver.Fault.NONE,
                AirlockCycle.Fault.TANK_FULL,
                61.4, 2840.7, 101.3, 27, true, false,
                terminals(Problem.NONE, AirlockStatus.packOffset(-2, -1, 2),
                        Problem.NOT_ON_CHAMBER, AirlockStatus.packOffset(2, -1, 2),
                        Problem.NONE, Problem.NONE));
    }

    /** Everything that goes in comes back out, through the real array. */
    @Test
    void everyFieldSurvivesTheCrossing() {
        AirlockStatus sent = sample();
        int[] wire = new int[AirlockStatus.SIZE];
        for (int i = 0; i < wire.length; i++) {
            wire[i] = sent.encode(i);
        }
        AirlockStatus drawn = AirlockStatus.decode(i -> wire[i]);

        assertSame(sent.phase(), drawn.phase());
        assertSame(sent.chamberFault(), drawn.chamberFault());
        assertSame(sent.cycleFault(), drawn.cycleFault());
        assertEquals(sent.chamberKPa(), drawn.chamberKPa(), 0.05);
        assertEquals(sent.tankKPa(), drawn.tankKPa(), 0.05);
        assertEquals(sent.habitatKPa(), drawn.habitatKPa(), 0.05);
        assertEquals(sent.chamberVolume(), drawn.chamberVolume());
        assertEquals(sent.innerShut(), drawn.innerShut());
        assertEquals(sent.outerShut(), drawn.outerShut());
        for (Role role : Role.values()) {
            assertEquals(sent.terminal(role), drawn.terminal(role), role.toString());
        }
    }

    /**
     * Four terminals' problems share one integer, four nibbles apiece, so they are the
     * field most able to bleed into each other — one wrong shift and the panel sends the
     * player to the wrong block, which is the exact failure commissioning exists to end.
     */
    @Test
    void oneTerminalsFaultDoesNotBleedIntoTheNext() {
        for (Role faulted : Role.values()) {
            Map<Role, AirlockStatus.Terminal> map = new EnumMap<>(Role.class);
            for (Role role : Role.values()) {
                map.put(role, new AirlockStatus.Terminal(
                        role == faulted ? Problem.MISSING : Problem.NONE,
                        AirlockStatus.packOffset(1, 0, 0)));
            }
            AirlockStatus sent = new AirlockStatus(AirlockCycle.Phase.SEALED,
                    AirlockResolver.Fault.NONE, AirlockCycle.Fault.NONE,
                    0, 0, 0, 0, true, true, map);
            int[] wire = new int[AirlockStatus.SIZE];
            for (int i = 0; i < wire.length; i++) {
                wire[i] = sent.encode(i);
            }
            AirlockStatus drawn = AirlockStatus.decode(i -> wire[i]);

            assertSame(faulted, drawn.firstFault(), "the wrong terminal was named");
            for (Role role : Role.values()) {
                assertSame(role == faulted ? Problem.MISSING : Problem.NONE,
                        drawn.problem(role), role + " read the wrong nibble");
            }
        }
    }

    /**
     * The doors' offsets are the only thing that tells two identical bulkheads apart on a
     * diagram, so they have to survive the crossing exactly — including the sign.
     */
    @Test
    void aDeviceOffsetSurvivesAndReadsLikeACompass() {
        assertEquals("2E 1U", AirlockStatus.offsetLabel(AirlockStatus.packOffset(2, 1, 0)));
        assertEquals("3W 2N", AirlockStatus.offsetLabel(AirlockStatus.packOffset(-3, 0, -2)));
        assertEquals("1D 4S", AirlockStatus.offsetLabel(AirlockStatus.packOffset(0, -1, 4)));
        assertEquals("here", AirlockStatus.offsetLabel(AirlockStatus.packOffset(0, 0, 0)),
                "a device on the panel's own block is 'here', not blank");
        assertEquals("", AirlockStatus.offsetLabel(AirlockStatus.OFFSET_UNBOUND),
                "an empty terminal has no offset at all");
    }

    /**
     * Beyond the packable range it must say "far" rather than wrap.
     *
     * <p>A wrapped offset points confidently at the wrong side of the room, and the player
     * would trust it — the same class of quiet lie the whole encoding is written to avoid.
     */
    @Test
    void aDeviceTooFarToPackSaysSoRatherThanWrapping() {
        assertEquals("far", AirlockStatus.offsetLabel(AirlockStatus.packOffset(400, 0, 0)));
        assertEquals("far", AirlockStatus.offsetLabel(AirlockStatus.packOffset(0, 0, -99)));
    }

    /** Every fault points at a stage the diagram can light — none is homeless. */
    @Test
    void everyFaultLightsAStageOfTheLine() {
        for (AirlockResolver.Fault chamberFault :
                new AirlockResolver.Fault[] {AirlockResolver.Fault.NO_CHAMBER,
                        AirlockResolver.Fault.NOT_SEALED}) {
            AirlockStatus status = new AirlockStatus(AirlockCycle.Phase.SEALED, chamberFault,
                    AirlockCycle.Fault.NONE, 0, 0, 0, 0, true, true,
                    terminals(Problem.NONE, 0, Problem.NONE, 0, Problem.NONE, Problem.NONE));
            assertSame(AirlockStatus.Stage.CHAMBER, status.faultyStage(), chamberFault.toString());
        }
        Map<Role, AirlockStatus.Stage> expected = new EnumMap<>(Role.class);
        expected.put(Role.INNER_DOOR, AirlockStatus.Stage.DOORS);
        expected.put(Role.OUTER_DOOR, AirlockStatus.Stage.DOORS);
        expected.put(Role.PUMP, AirlockStatus.Stage.PUMP);
        expected.put(Role.TANK, AirlockStatus.Stage.TANK);
        for (Role role : Role.values()) {
            Map<Role, AirlockStatus.Terminal> map = new EnumMap<>(Role.class);
            for (Role other : Role.values()) {
                map.put(other, new AirlockStatus.Terminal(
                        other == role ? Problem.MISSING : Problem.NONE, 1));
            }
            AirlockStatus status = new AirlockStatus(AirlockCycle.Phase.SEALED,
                    AirlockResolver.Fault.NONE, AirlockCycle.Fault.NONE,
                    0, 0, 0, 0, true, true, map);
            assertSame(expected.get(role), status.faultyStage(),
                    role + " would be reported on the wrong part of the diagram");
        }
    }

    /** Every problem a terminal can carry has words; a blank fault teaches nothing. */
    @Test
    void everyProblemHasSomethingToSay() {
        for (Problem problem : Problem.values()) {
            assertFalse(problem.words().isBlank(), problem + " has no wording");
        }
    }

    /** A pump held by another controller is a fault, not a clean panel. */
    @Test
    void aPumpHeldElsewhereIsNotReportedAsCommissioned() {
        AirlockStatus status = new AirlockStatus(AirlockCycle.Phase.SEALED,
                AirlockResolver.Fault.NONE, AirlockCycle.Fault.NONE, 0, 0, 0, 0, true, true,
                terminals(Problem.NONE, 1, Problem.NONE, 1, Problem.IN_USE, Problem.NONE));
        assertFalse(status.commissioned(), "a pump in use must not read as a working airlock");
        assertSame(AirlockStatus.Stage.PUMP, status.faultyStage());
        assertFalse(status.blank(), "terminals were filled; this panel is not untouched");
    }

    /** A panel nobody has touched reads as blank, so the screen can say so plainly. */
    @Test
    void anUntouchedPanelReadsAsBlank() {
        Map<Role, AirlockStatus.Terminal> map = new EnumMap<>(Role.class);
        for (Role role : Role.values()) {
            map.put(role, new AirlockStatus.Terminal(Problem.UNBOUND,
                    AirlockStatus.OFFSET_UNBOUND));
        }
        AirlockStatus status = new AirlockStatus(AirlockCycle.Phase.SEALED,
                AirlockResolver.Fault.NONE, AirlockCycle.Fault.NONE, 0, 0, 0, 0, true, true, map);
        assertTrue(status.blank());
        assertFalse(status.commissioned());
    }

    /** Nonsense off the wire must not throw; a panel that crashes is worse than a dim one. */
    @Test
    void outOfRangeOrdinalsFallBackInsteadOfThrowing() {
        AirlockStatus drawn = AirlockStatus.decode(i -> 9999);
        assertSame(AirlockCycle.Phase.SEALED, drawn.phase());
        assertSame(AirlockResolver.Fault.NONE, drawn.chamberFault());
        assertSame(AirlockCycle.Fault.NONE, drawn.cycleFault());
    }
}
