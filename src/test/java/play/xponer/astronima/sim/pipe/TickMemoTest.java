package play.xponer.astronima.sim.pipe;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The measured fact behind the {@code PipeNetworks} leader-election fix: given P callers
 * asking the same question in the same tick, how many times does the expensive answer
 * actually get computed. Neither {@code PipeNetworks} nor {@code BlockPos} is importable
 * from this test module at all (rule 1 — nothing under {@code sim/} may depend on
 * Minecraft, and this module has none of it on its classpath), so plain strings stand in
 * for pipe network positions and an {@link AtomicInteger} stands in for the flood fill —
 * exactly the substitution the task that produced this fix asked for: "a test that counts
 * how many times the walk function runs," not a trust-me claim about wall-clock speed.
 */
class TickMemoTest {

    @Test
    void severalCallersSharingAKeyInOneTickPayForTheWalkOnce() {
        TickMemo<String, Integer> memo = new TickMemo<>();
        AtomicInteger walks = new AtomicInteger();

        // Five ports on one run, all resolving the same network in the same tick - the
        // exact shape of GasPortBlockEntity.serverTick.
        for (int port = 0; port < 5; port++) {
            memo.get(100L, "run-a", key -> {
                walks.incrementAndGet();
                return 42;
            });
        }
        assertEquals(1, walks.get(),
                "five ports on one run asked the same question in the same tick; the walk"
                        + " should have run once, not once per port");
    }

    @Test
    void costScalesWithIntervalsNotWithIntervalsTimesPorts() {
        TickMemo<String, Integer> memo = new TickMemo<>();
        AtomicInteger walks = new AtomicInteger();
        int ports = 6;
        int intervals = 10;

        for (int interval = 0; interval < intervals; interval++) {
            long gameTime = interval * 20L;
            for (int port = 0; port < ports; port++) {
                memo.get(gameTime, "run-a", key -> {
                    walks.incrementAndGet();
                    return 1;
                });
            }
        }

        // Naive (one walk per port per interval) would be intervals * ports = 60. The
        // whole point of the cache is that a shared run's cost is O(intervals), not
        // O(intervals * ports) - this is that claim, made falsifiable.
        assertEquals(intervals, walks.get(),
                "a network with " + ports + " ports should pay for the walk once per"
                        + " interval, not once per port per interval - got "
                        + walks.get() + " walks over " + intervals + " intervals");
    }

    @Test
    void aDifferentNetworkInTheSameTickIsWalkedSeparately() {
        TickMemo<String, Integer> memo = new TickMemo<>();
        AtomicInteger walks = new AtomicInteger();

        memo.get(100L, "run-a", key -> {
            walks.incrementAndGet();
            return 1;
        });
        memo.get(100L, "run-b", key -> {
            walks.incrementAndGet();
            return 2;
        });

        assertEquals(2, walks.get(),
                "two unrelated runs must each be walked once in the same tick - sharing"
                        + " across them would answer one run's question with another's");
    }

    @Test
    void aMissIsCachedTooSoATooSmallRunIsNotRewalkedByEveryCaller() {
        TickMemo<String, Integer> memo = new TickMemo<>();
        AtomicInteger walks = new AtomicInteger();

        for (int port = 0; port < 3; port++) {
            Integer result = memo.get(5L, "too-small", key -> {
                walks.incrementAndGet();
                return null;
            });
            assertNull(result, "the run genuinely resolves to nothing");
        }

        assertEquals(1, walks.get(),
                "a run too small to be a network is still one run - three ports each"
                        + " finding nothing must not each re-walk it");
    }

    @Test
    void supplyLetsTheFirstWalkAnswerForEveryPortItFound() {
        TickMemo<String, Integer> memo = new TickMemo<>();
        AtomicInteger walks = new AtomicInteger();

        // Port "a" does the real walk and, having discovered ports b and c on the same
        // run, hands them the answer directly - mirroring PipeNetworks caching a
        // Resolved network under every port position a flood fill actually found.
        Integer forA = memo.get(9L, "a", key -> {
            walks.incrementAndGet();
            return 99;
        });
        memo.supply(9L, "b", forA);
        memo.supply(9L, "c", forA);

        assertEquals(99, memo.get(9L, "b", key -> {
            walks.incrementAndGet();
            return -1;
        }));
        assertEquals(99, memo.get(9L, "c", key -> {
            walks.incrementAndGet();
            return -1;
        }));
        assertEquals(1, walks.get(), "b and c were pre-supplied by a's walk and must not"
                + " walk again themselves");
    }

    @Test
    void theNextIntervalWalksAgainRatherThanServingAStaleAnswerForever() {
        TickMemo<String, Integer> memo = new TickMemo<>();
        AtomicInteger walks = new AtomicInteger();

        memo.get(0L, "run-a", key -> {
            walks.incrementAndGet();
            return 1;
        });
        memo.get(0L, "run-a", key -> {
            walks.incrementAndGet();
            return 1;
        });
        assertEquals(1, walks.get(), "same tick, same key: one walk");

        memo.get(20L, "run-a", key -> {
            walks.incrementAndGet();
            return 1;
        });
        assertEquals(2, walks.get(),
                "the next interval is a genuinely different question - the topology may"
                        + " have changed, and this is deliberately not the persistent,"
                        + " event-invalidated cache that would let it stay stale on purpose");
    }
}
