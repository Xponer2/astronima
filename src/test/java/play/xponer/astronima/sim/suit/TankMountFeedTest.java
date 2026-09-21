package play.xponer.astronima.sim.suit;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/suit.md §5.1's own table names the true consequence of a broken tank mount: <em>"No
 * tank can feed you."</em> {@code SuitSubsystem.TANK_MOUNT} used to say the opposite — "no
 * oxygen tank can be fitted" — which reads like a promise that the tank slot itself rejects the
 * item. Nothing in the game ever enforced that: {@code ModItems.OXYGEN_TANK} is a plain
 * {@code Item} with no Curios {@code canEquip} override of any kind, so the slot has always
 * accepted a tank fitted over a broken mount. What actually stops the tank helping sits upstream
 * of the slot, in {@code SuitLifeSupport}: it never seals without
 * {@link SuitCondition#canHoldPressure}, so a fitted tank is simply never drawn from. This proves
 * that real fact, and guards the fault text against re-claiming the slot rejection that was never
 * built.
 */
class TankMountFeedTest {

    private static final int EVERYTHING_BUT_TANK_MOUNT =
            SuitCondition.intact() & ~SuitSubsystem.TANK_MOUNT.bit();

    /** The scenario the design doc describes: a full tank, hard vacuum, a broken mount. */
    @Test
    void aBrokenTankMountNeverSealsEvenWithAFullTankInHardVacuum() {
        boolean canHold = SuitCondition.canHoldPressure(EVERYTHING_BUT_TANK_MOUNT);
        assertFalse(canHold, "a broken tank mount must not read as able to hold pressure");

        // 0 kPa ambient O2 is the most desperate case there is for a fitted tank to matter,
        // and the suit still must not seal - the tank is fitted, but nothing ever draws from it.
        assertFalse(SuitCondition.isCurrentlySealed(0.0, canHold),
                "a suit with a broken tank mount must not seal in vacuum even with a full tank"
                        + " fitted - the mount, not the tank, is what is missing");
    }

    /** canHoldPressure is an AND of both halves; the mount is not special-cased out of it. */
    @Test
    void everySubsystemButTheMountBeingFixedIsStillNotEnough() {
        assertTrue(SuitCondition.isWorking(EVERYTHING_BUT_TANK_MOUNT, SuitSubsystem.HELMET_SEAL),
                "the scenario must actually isolate the tank mount as the only fault");
        assertFalse(SuitCondition.canHoldPressure(EVERYTHING_BUT_TANK_MOUNT),
                "a repaired helmet seal alone cannot hold pressure without the tank mount");
    }

    /** Guards the fault text itself against re-claiming a slot-rejection that was never built. */
    @Test
    void theFaultDescriptionDoesNotClaimTheSlotRejectsAFittedTank() {
        String fault = SuitSubsystem.TANK_MOUNT.faultDescription().toLowerCase(Locale.ROOT);
        assertFalse(fault.contains("can be fitted"),
                "the tank mount's fault text used to claim the slot itself rejects a tank, which"
                        + " nothing in the game enforces - the true consequence (design/suit.md"
                        + " §5.1) is that a fitted tank never feeds the suit");
    }
}
