package task5;

public class SteppedCounter {
    private int value;

    public void increment(Runnable afterRead) {
        int read = value;
        afterRead.run();
        value = read + 1;
    }

    public synchronized void incrementSync(Runnable afterRead) {
        int read = value;
        afterRead.run();
        value = read + 1;
    }

    public int get() { return value; }
}