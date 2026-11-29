package task6;

import java.util.Set;

public interface Course {
    enum EnrollmentResult { ENROLLED, ALREADY_ENROLLED, COURSE_FULL }
    EnrollmentResult enroll(String studentId);
    int enrolledCount();
    Set<String> students();
}