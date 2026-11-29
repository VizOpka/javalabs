package task6;

import java.util.*;
import java.util.concurrent.*;

public class ConcurrentCourse implements Course {
    private final ConcurrentMap<String, Integer> seats = new ConcurrentHashMap<>();
    private final BlockingQueue<Integer> freeSeats;
    private static final int PENDING = 0;

    public ConcurrentCourse(int capacity) {
        freeSeats = new ArrayBlockingQueue<>(Math.max(1, capacity));
        for (int i = 1; i <= capacity; i++) freeSeats.add(i);
    }

    @Override public EnrollmentResult enroll(String studentId) {
        if (seats.putIfAbsent(studentId, PENDING) != null) return EnrollmentResult.ALREADY_ENROLLED;
        Integer seat = freeSeats.poll();
        if (seat == null) { seats.remove(studentId, PENDING); return EnrollmentResult.COURSE_FULL; }
        seats.put(studentId, seat);
        return EnrollmentResult.ENROLLED;
    }
    @Override public int enrolledCount() {
        return (int) seats.values().stream().filter(v -> v > PENDING).count();
    }
    @Override public Set<String> students() {
        Set<String> out = new HashSet<>();
        seats.forEach((s, v) -> { if (v > PENDING) out.add(s); });
        return out;
    }
}