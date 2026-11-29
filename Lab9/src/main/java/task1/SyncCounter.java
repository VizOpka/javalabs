package task1;

public class SyncCounter implements Counter {
    private int value;
    private final Object lock = new Object();
    @Override public void increment() {
        synchronized (lock) { value++; }
    }
    @Override public int get() {
        synchronized (lock) { return value; }
    }
}