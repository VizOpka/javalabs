package lab10;

import java.util.*;
import java.util.concurrent.*;

public class Task3 {

    record CourseData(long id, String title) {}
    record Failed(long id, Throwable error) {}

    static ExecutorService pool = Executors.newFixedThreadPool(4);

    static CompletableFuture<CourseData> loadCourse(long id) {
        return CompletableFuture.supplyAsync(() -> {
            if (id == 3) throw new RuntimeException("course " + id + " failed");
            return new CourseData(id, "Course-" + id);
        }, pool);
    }

    public static void main(String[] args) throws Exception {
        List<Long> ids = List.of(1L, 2L, 3L, 4L);

        List<CompletableFuture<CourseData>> futures = ids.stream()
                .map(Task3::loadCourse)
                .toList();

        CompletableFuture<Void> all = CompletableFuture.allOf(
                futures.toArray(CompletableFuture[]::new));

        CompletableFuture<List<CourseData>> failFast = all.thenApply(v ->
                futures.stream().map(CompletableFuture::join).toList());

        try {
            System.out.println("fail-fast = " + failFast.get());
        } catch (ExecutionException e) {
            System.out.println("fail-fast error: " + e.getCause());
        }

        CompletableFuture<List<Object>> partial = all.handle((v, ex) ->
                futures.stream()
                        .map(f -> {
                            if (f.isCompletedExceptionally()) {
                                try { f.join(); } catch (CompletionException ce) {
                                    return (Object) new Failed(ids.get(futures.indexOf(f)), ce.getCause());
                                }
                            }
                            return (Object) f.join();
                        })
                        .toList());

        System.out.println("partial = " + partial.get());

        pool.shutdown();
    }
}