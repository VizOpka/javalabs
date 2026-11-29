package lab10;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public class Task6 {

    static final class Deadline {
        private final long endNanos;
        Deadline(Duration budget) {
            this.endNanos = System.nanoTime() + budget.toNanos();
        }
        Duration remaining() {
            long r = endNanos - System.nanoTime();
            return r <= 0 ? Duration.ZERO : Duration.ofNanos(r);
        }
        boolean expired() { return remaining().isZero(); }
    }

    static String stage(String name, Duration work) throws Exception {
        Thread.sleep(work.toMillis());
        return name + " done";
    }

    public static void main(String[] args) throws Exception {
        Deadline deadline = new Deadline(Duration.ofMillis(500));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<String>> started = new ArrayList<>();
        List<String> results = new ArrayList<>();

        try {
            Future<String> f1 = pool.submit(() -> stage("stage1", Duration.ofMillis(200)));
            started.add(f1);

            Future<String> f2 = pool.submit(() -> stage("stage2", Duration.ofMillis(200)));
            started.add(f2);

            Duration remaining = deadline.remaining();
            if (remaining.isZero()) {
                System.out.println("deadline expired before stage3");
            } else {
                Future<String> f3 = pool.submit(() -> stage("stage3", Duration.ofMillis(400)));
                started.add(f3);
                try {
                    results.add(f3.get(remaining.toMillis(), TimeUnit.MILLISECONDS));
                } catch (TimeoutException e) {
                    System.out.println("stage3 timeout, cancelling");
                    f3.cancel(true);
                }
            }

            for (Future<String> f : started) {
                if (f.isCancelled()) continue;
                try {
                    Duration left = deadline.remaining();
                    if (left.isZero()) { f.cancel(true); continue; }
                    results.add(f.get(left.toMillis(), TimeUnit.MILLISECONDS));
                } catch (TimeoutException e) {
                    f.cancel(true);
                } catch (ExecutionException e) {
                    System.out.println("error: " + e.getCause());
                }
            }
        } finally {
            for (Future<String> f : started) f.cancel(true);
            pool.shutdown();
            if (!pool.awaitTermination(1, TimeUnit.SECONDS)) pool.shutdownNow();
        }

        System.out.println("results = " + results);
        System.out.println("expired = " + deadline.expired());
    }
}