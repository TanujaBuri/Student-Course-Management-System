package scms.service;

import java.util.List;

import org.springframework.stereotype.Service;

import scms.dto.CourseRequestDTO;
import scms.entity.EnrollmentStatus;
import scms.entity.Course;
import scms.exception.BusinessRuleException;
import scms.exception.DuplicateResourceException;
import scms.exception.ResourceNotFoundException;
import scms.repository.CourseRepository;
import scms.repository.EnrollmentRepository;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;

    public CourseService(
            CourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository) {

        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    // Create a new course
    public Course createCourse(CourseRequestDTO request) {

        String normalizedCode =
                request.getCourseCode().trim().toUpperCase();

        if (courseRepository.existsByCourseCode(normalizedCode)) {
            throw new DuplicateResourceException(
                    "Course code already exists: " + normalizedCode);
        }

        Course course = new Course(
                normalizedCode,
                request.getCourseName().trim(),
                request.getCredits(),
                request.getCapacity()
        );

        return courseRepository.save(course);
    }

    // Find a single course by its database ID
    public Course findCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found with ID: " + id));
    }

    // Find a single course by its course code
    public Course findCourseByCode(String courseCode) {
        String normalizedCode = courseCode.trim().toUpperCase();

        return courseRepository.findByCourseCode(normalizedCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found with code: " + normalizedCode));
    }

    // Get all courses
    public List<Course> findAllCourses() {
        return courseRepository.findAll();
    }

    // Update an existing course
    public Course updateCourse(Long id, CourseRequestDTO request) {

        // Step 1: Ensure the course exists (reuses findCourseById)
        Course existingCourse = findCourseById(id);

        String normalizedCode =
                request.getCourseCode().trim().toUpperCase();

        // Step 2: Only reject duplicate code if the code actually changed
        if (!existingCourse.getCourseCode().equals(normalizedCode)
                && courseRepository.existsByCourseCode(normalizedCode)) {
            throw new DuplicateResourceException(
                    "Course code already exists: " + normalizedCode);
        }

        // Step 3: Prevent shrinking capacity below enrolled student count
                long currentEnrollments =
                enrollmentRepository.countByCourseIdAndStatus(id, EnrollmentStatus.ACTIVE);

        if (request.getCapacity() < currentEnrollments) {
            throw new BusinessRuleException(
                    "Capacity (" + request.getCapacity()
                    + ") cannot be less than currently enrolled students ("
                    + currentEnrollments + ")");
        }

        // Step 4: Apply updates and save (updates existing DB row)
        existingCourse.setCourseCode(normalizedCode);
        existingCourse.setCourseName(request.getCourseName().trim());
        existingCourse.setCredits(request.getCredits());
        existingCourse.setCapacity(request.getCapacity());

        return courseRepository.save(existingCourse);
    }
}