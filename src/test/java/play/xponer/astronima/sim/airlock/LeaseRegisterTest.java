package play.xponer.astronima.sim.airlock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rule that keeps a player from being sealed into their own airlock.
 *
 * <p>A controller holds a door's latch shut. It can vanish in ways nothing is told about —
 * mined, blown up, the chunk unloaded, the server killed mid-cycle — so none of them is
 * handled: they all simply stop the renewals, and a hold nobody renews lapses. These are
 * the ways that can go wrong, written as what happens to the person standing in the
 * chamber.
 */
class LeaseRegisterTest {

    private static final long LEASE = 60;
    private static final long DOOR = 12345;

    /** <em>"The cycle is running."</em> A machine renewing every tick never drops a hold. */
    @Test
    void aHoldRenewedEveryTickStaysLive() {
        LeaseRegister register = new LeaseRegister(LEASE);

        for (long now = 0; now < LEASE * 5; now++) {
            register.renew(DOOR, now);
            assertTrue(register.isLive(DOOR, now),
                    "a controller renewing every tick lost its door at tick " + now);
        }
    }

    /**
     * <em>"I mined the controller and the door is still shut."</em>
     *
     * <p>The whole reason this class exists. Live right up to the lease, gone after it —
     * and "after it" has to actually arrive, or a player waits forever at a door.
     */
    @Test
    void aHoldNobodyRenewsLapses() {
        LeaseRegister register = new LeaseRegister(LEASE);
        register.renew(DOOR, 1000);

        assertTrue(register.isLive(DOOR, 1000 + LEASE),
                "a hold must survive right up to its lease, or a working machine flickers");
        assertFalse(register.isLive(DOOR, 1000 + LEASE + 1),
                "a hold nobody renewed must lapse - this is the softlock rule");
        assertFalse(register.isLive(DOOR, 1000 + LEASE * 100));
    }

    /** A door nobody ever held is not held. Sounds trivial; it is the default answer. */
    @Test
    void aDoorNobodyTookIsFree() {
        assertFalse(new LeaseRegister(LEASE).isLive(DOOR, 0));
    }

    /**
     * <em>"The server restarted mid-cycle."</em>
     *
     * <p>What a restart looks like from in here is an <strong>empty register and a game
     * clock that carried on</strong> — so every latch saved on a door reads as unheld and
     * releases itself. That is the behaviour that makes a crash mid-cycle safe without
     * anything having to run on shutdown, and it is worth pinning because someone will one
     * day be tempted to persist this map.
     */
    @Test
    void aFreshRegisterHoldsNothingHoweverLateTheClockIs() {
        LeaseRegister afterRestart = new LeaseRegister(LEASE);

        assertFalse(afterRestart.isLive(DOOR, 9_999_999),
                "a register that came back empty must not claim to hold a saved latch");
        assertEquals(0, afterRestart.size());
    }

    /**
     * And a clock that went <em>backwards</em> — a world restored from an older save —
     * cannot leave a latch stuck either.
     */
    @Test
    void aHoldTakenInTheFutureDoesNotStickForever() {
        LeaseRegister register = new LeaseRegister(LEASE);
        register.renew(DOOR, 10_000);

        assertFalse(register.isLive(DOOR, 10_000 - LEASE - 1),
                "a hold from far in the future must not read as live in the past");
        assertTrue(register.isLive(DOOR, 10_000), "the tick it was taken is live");
    }

    /** Letting go on purpose is immediate — the controller finishing a phase. */
    @Test
    void releasingIsImmediate() {
        LeaseRegister register = new LeaseRegister(LEASE);
        register.renew(DOOR, 100);
        register.release(DOOR);

        assertFalse(register.isLive(DOOR, 100),
                "a released door must be free at once, not at the end of its lease");
    }

    /** Holds are per-door: releasing one must not free the other end of the airlock. */
    @Test
    void oneDoorsHoldIsNotAnothers() {
        LeaseRegister register = new LeaseRegister(LEASE);
        long other = 999;
        register.renew(DOOR, 50);
        register.renew(other, 50);

        register.release(DOOR);

        assertFalse(register.isLive(DOOR, 50));
        assertTrue(register.isLive(other, 50), "releasing one door freed the other as well");
    }

    /**
     * The book does not grow forever.
     *
     * <p>Every door any airlock ever latched would otherwise stay on it for the life of the
     * server. Pruning happens when something is looked at rather than on a timer, so a world
     * with no airlocks in it pays nothing.
     */
    @Test
    void longDeadHoldsAreForgotten() {
        LeaseRegister register = new LeaseRegister(LEASE);
        register.renew(DOOR, 0);
        assertEquals(1, register.size());

        register.prune(LEASE * 2);
        assertEquals(1, register.size(), "a recently lapsed hold is still worth remembering");

        register.prune(LEASE * 10);
        assertEquals(0, register.size(), "a long-dead hold must not stay on the books");
    }
}
