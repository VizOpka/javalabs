package lab10;

import java.util.List;
import java.util.concurrent.*;

public class Task2 {

    record User(long id, String name) {}
    record Enrollment(long id, String courseName) {}
    record CourseCard(User user, List<Enrollment> enrollments) {}

    static ExecutorService pool = Executors.newFixedThreadPool(4);

    static CompletableFuture<User> loadUser(long id) {
        return CompletableFuture.supplyAsync(() -> {
            System.out.println("loadUser in " + Thread.currentThread().getName());
            return new User(id, "user-" + id);
        }, pool);
    }

    static CompletableFuture<List<Enrollment>> loadEnrollments(User user) {
        return CompletableFuture.supplyAsync(() -> {
            System.out.println("loadEnrollments in " + Thread.currentThread().getName());
            return List.of(new Enrollment(1, "Java"), new Enrollment(2, "SQL"));
        }, pool);
    }

    static String format(CourseCard card) {
        return card.user().name() + " -> " + card.enrollments().size() + " enrollments";
    }

    public static void main(String[] args) throws Exception {
        CompletableFuture<String> chain = loadUser(1)
                .thenApply(user -> {
                    System.out.println("thenApply in " + Thread.currentThread().getName());
                    return user;
                })
                .thenApply(user -> {
                    System.out.println("thenAccept stage in " + Thread.currentThread().getName());
                    return user;
                })
                .thenApply(user -> new CourseCard(user, List.of()))
                .thenApply(Task2::format)
                .thenAccept(s -> System.out.println("thenAccept: " + s));

        chain.get();

        CompletableFuture<List<Enrollment>> flat = loadUser(2)
                .thenCompose(Task2::loadEnrollments);

        System.out.println("flat = " + flat.get());

        CompletableFuture<List<Enrollment>> nested = loadUser(3)
                .thenApply(user -> loadEnrollments(user));

        System.out.println("nested type = " + nested.getClass().getSimpleName());

        pool.shutdown();
    }
}