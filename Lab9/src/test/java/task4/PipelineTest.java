package task4;

import org.junit.jupiter.api.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class PipelineTest {

    private static List<Pipeline.Request> reqs(int n) {
        return LongStream.range(0, n).mapToObj(Pipeline.Request::new).toList();
    }

    @Test @Timeout(60)
    void allRequestsProcessedExactlyOnce() throws Exception {
        Set<Long> seen = ConcurrentHashMap.newKeySet();
        Pipeline.Result r = new Pipeline().run(reqs(4000), 16, 2, 4,
                req -> assertTrue(seen.add(req.id())));
        assertEquals(4000, r.processed);
        assertEquals(4000, seen.size());
    }

    @Test @Timeout(60)
    void failingHandlerDoesNotStopConsumers() throws Exception {
        Pipeline.Result r = new Pipeline().run(reqs(4000), 16, 2, 4, req -> {
            if (req.id() % 10 == 0) throw new RuntimeException("boom");
        });
        assertEquals(400, r.failed);
        assertEquals(4000, r.processed);
    }

    @Test @Timeout(60)
    void tinyQueueStillCompletesWithoutLoss() throws Exception {
        Set<Long> seen = ConcurrentHashMap.newKeySet();
        new Pipeline().run(reqs(2000), 1, 1, 1, req -> assertTrue(seen.add(req.id())));
        assertEquals(2000, seen.size());
    }

    @Test @Timeout(10)
    void capacityCreatesBackpressure() throws Exception {
        BlockingQueue<Integer> q = new ArrayBlockingQueue<>(1);
        q.put(1);
        assertFalse(q.offer(2), "полная очередь: offer должен вернуть false");
        assertEquals(0, q.remainingCapacity());

        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<?> f = pool.submit(() -> { try { q.put(3); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } });
            Thread.sleep(200);
            assertFalse(f.isDone(), "put должен блокироваться на полной очереди");
            q.take();
            f.get(2, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void poolSizingMatchesFormula() {
        int n = Runtime.getRuntime().availableProcessors();
        assertEquals(n, Pipeline.poolSize(true, 0, 1));
        assertEquals(n * (1 + 90 / 10), Pipeline.poolSize(false, 90, 10));
    }
}