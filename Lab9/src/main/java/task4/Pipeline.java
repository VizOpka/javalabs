package task4;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class Pipeline {
    public record Request(long id) {}

    public static final class Result {
        public final int processed;
        public final int failed;
        public Result(int processed, int failed) { this.processed = processed; this.failed = failed; }
    }

public Result run(List<Request> requests, int capacity, int producers, int consumers,
                  Consumer<Request> handler) throws Exception {
    BlockingQueue<Request> queue = new ArrayBlockingQueue<>(capacity);
    Request poison = new Request(-1);

    AtomicInteger failed = new AtomicInteger();
    ExecutorService prodPool = Executors.newFixedThreadPool(producers, named("producer"));
    ExecutorService consPool = Executors.newFixedThreadPool(consumers, named("consumer"));
    try {
        for (int c = 0; c < consumers; c++) {
            consPool.submit(() -> {
                try {
                    while (true) {
                        Request r = queue.take();
                        if (r == poison) return;
                        try { handler.accept(r); }
                        catch (RuntimeException ex) { failed.incrementAndGet(); }
                    }
                } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        }

        int chunk = (requests.size() + producers - 1) / Math.max(1, producers);
        for (int p = 0; p < producers; p++) {
            int from = p * chunk, to = Math.min(requests.size(), from + chunk);
            prodPool.submit(() -> {
                try {
                    for (int i = from; i < to; i++) queue.put(requests.get(i));
                } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        }
        prodPool.shutdown();
        if (!prodPool.awaitTermination(30, TimeUnit.SECONDS))
            throw new IllegalStateException("producers stuck");

        for (int c = 0; c < consumers; c++) {
            if (!queue.offer(poison, 5, TimeUnit.SECONDS))
                throw new IllegalStateException("consumers gone, cannot deliver poison");
        }
        consPool.shutdown();
        if (!consPool.awaitTermination(30, TimeUnit.SECONDS))
            throw new IllegalStateException("consumers stuck (handler hung?)");

        return new Result(requests.size(), failed.get());
    } finally {
        shutdown(prodPool);
        shutdown(consPool);
    }
}

    private static void shutdown(ExecutorService pool) {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(2, TimeUnit.SECONDS)) pool.shutdownNow();
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private static ThreadFactory named(String prefix) {
        AtomicInteger n = new AtomicInteger();
        return r -> { Thread t = new Thread(r, prefix + "-" + n.incrementAndGet()); t.setDaemon(true); return t; };
    }

    public static int poolSize(boolean cpuBound, int waitMs, int cpuMs) {
        int n = Runtime.getRuntime().availableProcessors();
        return cpuBound ? n : n * (1 + waitMs / Math.max(1, cpuMs));
    }
}