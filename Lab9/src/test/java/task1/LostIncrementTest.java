package task1;

import org.junit.jupiter.api.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class LostIncrementTest {

    private static int run(Counter counter, int threads, int perThread) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            for (int i = 0; i < threads; i++) {
                pool.submit(() -> {
                    start.await();
                    for (int j = 0; j < perThread; j++) counter.increment();
                    return null;
                });
            }
            start.countDown();
            pool.shutdown();
            assertTrue(pool.awaitTermination(60, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        return counter.get();
    }

    @Test @Timeout(120)
    void unsafeCounterLosesIncrements() throws Exception {
        int threads = 8, perThread = 5_000_000;
        int expected = threads * perThread;
        boolean everLost = false;
        for (int attempt = 0; attempt < 10 && !everLost; attempt++) {
            int actual = run(new UnsafeCounter(), threads, perThread);
            assertTrue(actual <= expected, "итог не может превышать ожидаемый");
            if (actual < expected) everLost = true;
        }
        assertTrue(everLost, "гонка должна была проявиться хотя бы раз");
    }

    @Test @Timeout(120)
    void decomposedCounterLosesIncrements() throws Exception {
        int threads = 8, perThread = 5_000_000;
        int expected = threads * perThread;
        boolean everLost = false;
        for (int attempt = 0; attempt < 10 && !everLost; attempt++) {
            int actual = run(new DecomposedCounter(), threads, perThread);
            assertTrue(actual <= expected);
            if (actual < expected) everLost = true;
        }
        assertTrue(everLost);
    }

    @Test @Timeout(120)
    void synchronizedCounterNeverLoses() throws Exception {
        int threads = 8, perThread = 500_000;
        assertEquals(threads * perThread, run(new SyncCounter(), threads, perThread));
    }
}