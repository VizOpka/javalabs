package lab10;

import java.util.*;
import java.util.concurrent.*;

public class Task4 {

    static final int CPU = Runtime.getRuntime().availableProcessors();

    static ExecutorService cpuPool = Executors.newFixedThreadPool(CPU);
    static ExecutorService ioPool = Executors.newFixedThreadPool(2 * CPU);

    static int cpuBound(int n) {
        long s = 0;
        for (int i = 0; i < n; i++) s += (long) i * i;
        return (int) (s % 1000);
    }

    static String blockingIo() throws Exception {
        Thread.sleep(100);
        return "io";
    }

    static void demonstrateStarvation() throws Exception {
        ExecutorService tiny = Executors.newFixedThreadPool(2);
        List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            fs.add(tiny.submit(() -> {
                try { blockingIo(); } catch (Exception e) { }
            }));
        }
        long start = System.nanoTime();
        for (Future<?> f : fs) f.get();
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.println("starvation: 4 blocking tasks on 2 threads = " + ms + " ms");
        tiny.shutdown();
    }

    static void demonstrateSeparation() throws Exception {
        List<Future<Integer>> cpuF = new ArrayList<>();
        List<Future<String>> ioF = new ArrayList<>();
        for (int i = 0; i < CPU; i++) cpuF.add(cpuPool.submit(() -> cpuBound(1_000_000)));
        for (int i = 0; i < 8; i++) ioF.add(ioPool.submit(Task4::blockingIo));
        for (Future<Integer> f : cpuF) f.get();
        for (Future<String> f : ioF) f.get();
        System.out.println("separation OK");
    }

    public static void main(String[] args) throws Exception {
        demonstrateStarvation();
        demonstrateSeparation();

        try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<String>> fs = new ArrayList<>();
            for (int i = 0; i < 10_000; i++) {
                fs.add(virtual.submit(() -> {
                    try { return blockingIo(); }
                    catch (Exception e) { throw new RuntimeException(e); }
                }));
            }
            for (Future<String> f : fs) f.get();
            System.out.println("virtual threads OK: " + fs.size());
        }

        cpuPool.shutdown();
        ioPool.shutdown();
    }
}