package task6;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

public class AtomicCourse implements Course {
    private final int capacity;
    private final AtomicReference<Set<String>> state = new AtomicReference<>(Set.of());

    public AtomicCourse(int capacity) { this.capacity = capacity; }

    @Override public EnrollmentResult enroll(String studentId) {
        while (true) {
            Set<String> cur = state.get();
            if (cur.contains(studentId)) return EnrollmentResult.ALREADY_ENROLLED;
            if (cur.size() >= capacity) return EnrollmentResult.COURSE_FULL;
            Set<String> next = new HashSet<>(cur);
            next.add(studentId);
            if (state.compareAndSet(cur, Set.copyOf(next))) return EnrollmentResult.ENROLLED;
        }
    }
    @Override public int enrolledCount() { return state.get().size(); }
    @Override public Set<String> students() { return state.get(); }
}