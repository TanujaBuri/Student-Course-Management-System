package scms.service;

import java.util.List;

import org.springframework.stereotype.Service;

import scms.entity.Student;
import scms.entity.User;
import scms.exception.DuplicateResourceException;
import scms.exception.ResourceNotFoundException;
import scms.repository.StudentRepository;
import scms.repository.UserRepository;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public StudentService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            CurrentUserService currentUserService) {

        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    // Create a new student profile linked to an existing user
    public Student createStudent(Long userId, String fullName,
                                  String department, Integer year) {

        currentUserService.verifyOwnerOrAdmin(userId);

        // Step 1: Check the user exists
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with ID: " + userId));

        // Step 2: Check the user doesn't already have a profile
        if (studentRepository.existsByUserId(userId)) {
            throw new DuplicateResourceException(
                    "Student profile already exists for user ID: "
                    + userId);
        }

        // Step 3: Create and save the student profile
        Student student = new Student(
                user,
                fullName.trim(),
                department.trim(),
                year
        );
        return studentRepository.save(student);
    }

    // Find a student by their student ID (owner or ADMIN only)
    public Student findStudentById(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student not found with ID: " + id));

        currentUserService.verifyOwnerOrAdmin(student.getUser().getId());
        return student;
    }

    // Find a student by their linked user ID (owner or ADMIN only)
    public Student findStudentByUserId(Long userId) {
        currentUserService.verifyOwnerOrAdmin(userId);

        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student profile not found for user ID: "
                        + userId));
    }

    // Get all students (ADMIN-only via SecurityConfig)
    public List<Student> findAllStudents() {
        return studentRepository.findAll();
    }

    // Update an existing student's profile details (ownership checked by findStudentById)
    public Student updateStudent(Long id, String fullName,
                                  String department, Integer year) {

        Student existingStudent = findStudentById(id);

        existingStudent.setFullName(fullName.trim());
        existingStudent.setDepartment(department.trim());
        existingStudent.setYear(year);

        return studentRepository.save(existingStudent);
    }
}