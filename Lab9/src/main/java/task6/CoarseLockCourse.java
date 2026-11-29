package task6;

import java.util.*;

public class CoarseLockCourse implements Course {
    private final int capacity;
    private final Set<String> students = new HashSet<>();
    private final Object lock = new Object();

    public CoarseLockCourse(int capacity) { this.capacity = capacity; }

    @Override public EnrollmentResult enroll(String studentId) {
        synchronized (lock) {
            if (students.contains(studentId)) return EnrollmentResult.ALREADY_ENROLLED;
            if (students.size() >= capacity) return EnrollmentResult.COURSE_FULL;
            students.add(studentId);
            return EnrollmentResult.ENROLLED;
        }
    }
    @Override public int enrolledCount() { synchronized (lock) { return students.size(); } }
    @Override public Set<String> students() { synchronized (lock) { return Set.copyOf(students); } }
}