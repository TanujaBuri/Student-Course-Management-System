package scms.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import scms.entity.Course;
import scms.entity.Enrollment;
import scms.entity.EnrollmentStatus;
import scms.entity.Student;
import scms.exception.BusinessRuleException;
import scms.exception.DuplicateResourceException;
import scms.exception.ResourceNotFoundException;
import scms.repository.CourseRepository;
import scms.repository.EnrollmentRepository;
import scms.repository.StudentRepository;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final CurrentUserService currentUserService;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            StudentRepository studentRepository,
            CourseRepository courseRepository,
            CurrentUserService currentUserService) {

        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.currentUserService = currentUserService;
    }

    // Enroll a student into a course (owner or ADMIN only)
    @Transactional
    public Enrollment enrollStudent(Long studentId, Long courseId) {

        // Rule 1: Student must exist
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student not found with ID: " + studentId));

        // Ownership check before exposing course/duplicate details
        currentUserService.verifyOwnerOrAdmin(student.getUser().getId());

        // Rule 2: Course must exist
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found with ID: " + courseId));

        // Rule 3: Check if an enrollment row already exists for this pair
        Optional<Enrollment> existingOpt =
                enrollmentRepository.findByStudentIdAndCourseId(
                        studentId, courseId);

        if (existingOpt.isPresent()
                && existingOpt.get().getStatus() == EnrollmentStatus.ACTIVE) {
            throw new DuplicateResourceException(
                    "Student is already enrolled in this course");
        }

        // Rule 4: Course must have available capacity (ACTIVE only)
        long activeEnrollments =
                enrollmentRepository.countByCourseIdAndStatus(
                        courseId, EnrollmentStatus.ACTIVE);

        if (activeEnrollments >= course.getCapacity()) {
            throw new BusinessRuleException(
                    "Course is full. No available capacity");
        }

        // Rule 5: Reactivate existing DROPPED row instead of inserting duplicate
        if (existingOpt.isPresent()) {
            Enrollment existingEnrollment = existingOpt.get();
            existingEnrollment.setStatus(EnrollmentStatus.ACTIVE);
            existingEnrollment.setEnrollmentDate(LocalDate.now());
            return enrollmentRepository.save(existingEnrollment);
        }

        // Otherwise create a brand-new enrollment
        Enrollment enrollment = new Enrollment(
                student,
                course,
                LocalDate.now(),
                EnrollmentStatus.ACTIVE
        );

        return enrollmentRepository.save(enrollment);
    }

    // Drop an active enrollment (ownership checked by findEnrollmentById)
    @Transactional
    public Enrollment dropEnrollment(Long id) {

        Enrollment enrollment = findEnrollmentById(id);

        if (enrollment.getStatus() == EnrollmentStatus.DROPPED) {
            throw new BusinessRuleException(
                    "Enrollment is already dropped");
        }

        enrollment.setStatus(EnrollmentStatus.DROPPED);
        return enrollmentRepository.save(enrollment);
    }

    // Find a single enrollment by its ID (owner or ADMIN only)
    public Enrollment findEnrollmentById(Long id) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Enrollment not found with ID: " + id));

        currentUserService.verifyOwnerOrAdmin(
                enrollment.getStudent().getUser().getId());
        return enrollment;
    }

    // Get all enrollments for a specific student (owner or ADMIN only)
    public List<Enrollment> findEnrollmentsByStudentId(
            Long studentId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student not found with ID: " + studentId));

        currentUserService.verifyOwnerOrAdmin(student.getUser().getId());

        return enrollmentRepository.findByStudentId(studentId);
    }

    // Get all enrollments for a specific course (ADMIN-only via SecurityConfig)
    public List<Enrollment> findEnrollmentsByCourseId(
            Long courseId) {

        if (!courseRepository.existsById(courseId)) {
            throw new ResourceNotFoundException(
                    "Course not found with ID: " + courseId);
        }

        return enrollmentRepository.findByCourseId(courseId);
    }
}