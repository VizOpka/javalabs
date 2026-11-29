package task5;

import org.junit.jupiter.api.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DeterministicRaceTest {

    @Test @Timeout(10)
    void twoThreadsLoseOneUpdateDeterministically() throws Exception {
        SteppedCounter counter = new SteppedCounter();
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Runnable task = () -> {
                try { start.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                counter.increment(() -> {
                    try { barrier.await(3, TimeUnit.SECONDS); }
                    catch (Exception e) { throw new RuntimeException(e); }
                });
            };
            Future<?> a = pool.submit(task);
            Future<?> b = pool.submit(task);
            start.countDown();
            a.get(5, TimeUnit.SECONDS);
            b.get(5, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, counter.get(), "оба прочитали 0 -> оба записали 1");
    }

    @Test @Timeout(10)
    void threeThreadsLoseTwoUpdates() throws Exception {
        SteppedCounter counter = new SteppedCounter();
        Phaser phaser = new Phaser(3);
        ExecutorService pool = Executors.newFixedThreadPool(3);
        CountDownLatch start = new CountDownLatch(1);
        try {
            for (int i = 0; i < 3; i++) {
                pool.submit(() -> {
                    try { start.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    counter.increment(phaser::arriveAndAwaitAdvance);
                });
            }
            start.countDown();
            pool.shutdown();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, counter.get());
    }

    @Test @Timeout(10)
    void monitorForbidsInterleaving() throws Exception {
        SteppedCounter counter = new SteppedCounter();
        CyclicBarrier barrier = new CyclicBarrier(2);
        AtomicInteger broken = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Runnable task = () -> {
                try { start.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                counter.incrementSync(() -> {
                    try { barrier.await(500, TimeUnit.MILLISECONDS); }
                    catch (Exception e) { broken.incrementAndGet(); }
                });
            };
            Future<?> a = pool.submit(task);
            Future<?> b = pool.submit(task);
            start.countDown();
            a.get(5, TimeUnit.SECONDS);
            b.get(5, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(2, counter.get());
        assertEquals(2, broken.get(), "под монитором барьер из 2 участников не собирается");
    }
}