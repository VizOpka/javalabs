package task1;

public class DecomposedCounter implements Counter {
    private int value;
    @Override public void increment() {
        int read = value;        
        int computed = read + 1; 
        value = computed;        
    }
    @Override public int get() { return value; }
}