package task3;

import org.junit.jupiter.api.*;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class SessionRegistryTest {

    private static <T> List<T> concurrently(int n, Callable<T> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < n; i++) futures.add(pool.submit(() -> { start.await(); return action.call(); }));
            start.countDown();
            List<T> out = new ArrayList<>();
            for (Future<T> f : futures) out.add(f.get(10, TimeUnit.SECONDS));
            return out;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test @Timeout(30)
    void getOrCreateReturnsSameObject() throws Exception {
        SessionRegistry registry = new SessionRegistry();
        List<SessionRegistry.Session> got = concurrently(64, () -> registry.getOrCreate("u1"));
        assertEquals(1, new HashSet<>(got).size());
        assertEquals(1, registry.size());
    }

    @Test @Timeout(30)
    void createIfAbsentTrueExactlyOnce() throws Exception {
        SessionRegistry registry = new SessionRegistry();
        List<Boolean> results = concurrently(64, () -> registry.createIfAbsent("u1"));
        assertEquals(1, results.stream().filter(Boolean::booleanValue).count());
    }

    @Test @Timeout(30)
    void conditionalRemoveDoesNotTouchNewerSession() {
        SessionRegistry registry = new SessionRegistry();
        SessionRegistry.Session old = registry.getOrCreate("u1");
        registry.remove(old);
        SessionRegistry.Session fresh = registry.getOrCreate("u1");
        assertFalse(registry.remove(old), "старая ссылка не должна удалять новую сессию");
        assertTrue(registry.find("u1").isPresent());
        assertSame(fresh, registry.find("u1").orElseThrow());
    }
}