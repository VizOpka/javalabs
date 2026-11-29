package lab10;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class Task1 {

    static Runnable runnableTask = () -> System.out.println("Runnable выполнен");

    static Callable<Integer> callableTask = () -> {
        Thread.sleep(100);
        return 42;
    };

    static class LongTask implements Callable<String> {
        private final AtomicBoolean closed = new AtomicBoolean(false);

        @Override
        public String call() throws Exception {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(50);
                }
                return "завершена по interrupt";
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "interrupted";
            } finally {
                if (closed.compareAndSet(false, true)) {
                    System.out.println("Ресурсы освобождены");
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> rf = pool.submit(runnableTask);
            System.out.println("Runnable result = " + rf.get());

            Future<Integer> cf = pool.submit(callableTask);
            System.out.println("Callable result = " + cf.get());

            Future<Integer> fail = pool.submit(() -> { throw new java.io.IOException("boom"); });
            try {
                fail.get();
            } catch (ExecutionException e) {
                System.out.println("Ошибка вычисления: " + e.getCause());
            }

            Future<Integer> slow = pool.submit(() -> { Thread.sleep(5000); return 1; });
            try {
                slow.get(200, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                System.out.println("Timeout вычисления");
            }
            slow.cancel(true);

            Future<String> longF = pool.submit(new LongTask());
            Thread.sleep(300);
            longF.cancel(true);
            System.out.println("LongTask result = " + longF.get());
        } finally {
            pool.shutdown();
            if (!pool.awaitTermination(1, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        }
    }
}