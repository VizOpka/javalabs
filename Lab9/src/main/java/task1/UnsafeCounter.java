package task1;

public class UnsafeCounter implements Counter {
    private int value;
    @Override public void increment() { value++; }
    @Override public int get() { return value; }
}