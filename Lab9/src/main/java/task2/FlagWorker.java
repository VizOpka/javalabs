package task2;

public class FlagWorker implements Runnable {
    private volatile boolean running = true;
    private long count;

    public long count() { return count; }
    public void stop() { running = false; }

    @Override public void run() {
        while (running) { count++; } 
    }

    // Некорректный вариант для демонстрации:
    public static class Broken implements Runnable {
        private boolean running = true;
        private long count;
        public long count() { return count; }
        public void stop() { running = false; }
        @Override public void run() {
            while (running) { count++; } 
        }
    }
}