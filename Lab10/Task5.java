package lab10;

import java.util.*;
import java.util.concurrent.*;

public class Task5 {

    static final int TASKS = 10_000;

    static String blockingTask() throws Exception {
        Thread.sleep(10);
        return "ok";
    }

    public static void main(String[] args) throws Exception {
        long t0 = System.nanoTime();
        try (ExecutorService platform = Executors.newFixedThreadPool(200)) {
            List<Future<String>> fs = new ArrayList<>();
            for (int i = 0; i < TASKS; i++) fs.add(platform.submit(Task5::blockingTask));
            for (Future<String> f : fs) f.get();
        }
        long platformMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("platform: " + platformMs + " ms, threads=200, tasks=" + TASKS);

        t0 = System.nanoTime();
        try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<String>> fs = new ArrayList<>();
            for (int i = 0; i < TASKS; i++) fs.add(virtual.submit(Task5::blockingTask));
            for (Future<String> f : fs) f.get();
        }
        long virtualMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("virtual: " + virtualMs + " ms, threads=" + TASKS + ", tasks=" + TASKS);
    }
}