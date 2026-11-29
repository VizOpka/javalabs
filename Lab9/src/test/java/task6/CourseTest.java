package task6;

import org.junit.jupiter.api.*;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class CourseTest {

    static List<Course> implementations(int capacity) {
        return List.of(new CoarseLockCourse(capacity), new AtomicCourse(capacity), new ConcurrentCourse(capacity));
    }

    private static <T> List<T> concurrently(int n, Callable<T> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < n; i++) futures.add(pool.submit(() -> { start.await(); return action.call(); }));
            start.countDown();
            List<T> out = new ArrayList<>();
            for (Future<T> f : futures) out.add(f.get(20, TimeUnit.SECONDS));
            return out;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test @Timeout(120)
    void manyStudentsLimitedCapacity() throws Exception {
        for (Course course : implementations(10)) {
            List<Course.EnrollmentResult> results = concurrently(100,
                    () -> course.enroll("s-" + ThreadLocalRandom.current().nextInt(1000)));
            long enrolled = results.stream().filter(r -> r == Course.EnrollmentResult.ENROLLED).count();
            assertTrue(enrolled <= 10, course.getClass().getSimpleName());
            assertEquals(course.enrolledCount(), course.students().size());
        }
    }

    @Test @Timeout(60)
    void oneStudentOnlyOnce() throws Exception {
        for (Course course : implementations(10)) {
            List<Course.EnrollmentResult> results = concurrently(64, () -> course.enroll("same"));
            assertEquals(1, results.stream().filter(r -> r == Course.EnrollmentResult.ENROLLED).count());
            assertEquals(63, results.stream().filter(r -> r == Course.EnrollmentResult.ALREADY_ENROLLED).count());
        }
    }

    @Test @Timeout(60)
    void refusalDoesNotChangeState() {
        for (Course course : implementations(2)) {
            assertEquals(Course.EnrollmentResult.ENROLLED, course.enroll("a"));
            assertEquals(Course.EnrollmentResult.ENROLLED, course.enroll("b"));
            int before = course.enrolledCount();
            assertEquals(Course.EnrollmentResult.COURSE_FULL, course.enroll("c"));
            assertEquals(Course.EnrollmentResult.ALREADY_ENROLLED, course.enroll("a"));
            assertEquals(before, course.enrolledCount());
            assertEquals(before, course.students().size());
        }
    }
}