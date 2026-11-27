package scms.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import scms.dto.StudentRequestDTO;
import scms.dto.StudentResponseDTO;
import scms.dto.StudentUpdateDTO;
import scms.dto.UserSummaryDTO;
import scms.entity.Student;
import scms.service.StudentService;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    // POST /api/students — Create a new student profile
    @PostMapping
    public ResponseEntity<StudentResponseDTO> createStudent(
            @Valid @RequestBody StudentRequestDTO request) {

        Student savedStudent = studentService.createStudent(
                request.getUserId(),
                request.getFullName(),
                request.getDepartment(),
                request.getYear()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(toResponseDTO(savedStudent));
    }

    // GET /api/students — Get all students
    @GetMapping
    public ResponseEntity<List<StudentResponseDTO>> getAllStudents() {

        List<StudentResponseDTO> students = studentService
                .findAllStudents()
                .stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(students);
    }

    // GET /api/students/{id} — Get one student by student ID
    @GetMapping("/{id}")
    public ResponseEntity<StudentResponseDTO> getStudentById(
            @PathVariable Long id) {

        Student student = studentService.findStudentById(id);
        return ResponseEntity.ok(toResponseDTO(student));
    }

    // GET /api/students/user/{userId} — Get student profile by user ID
    @GetMapping("/user/{userId}")
    public ResponseEntity<StudentResponseDTO> getStudentByUserId(
            @PathVariable Long userId) {

        Student student = studentService.findStudentByUserId(userId);
        return ResponseEntity.ok(toResponseDTO(student));
    }

    // PUT /api/students/{id} — Update a student profile
    @PutMapping("/{id}")
    public ResponseEntity<StudentResponseDTO> updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentUpdateDTO request) {

        Student updatedStudent = studentService.updateStudent(
                id,
                request.getFullName(),
                request.getDepartment(),
                request.getYear()
        );

        return ResponseEntity.ok(toResponseDTO(updatedStudent));
    }

    // Private helper — converts Student entity to StudentResponseDTO
    private StudentResponseDTO toResponseDTO(Student student) {

        UserSummaryDTO userSummary = new UserSummaryDTO(
                student.getUser().getId(),
                student.getUser().getEmail(),
                student.getUser().getRole()
        );

        return new StudentResponseDTO(
                student.getId(),
                userSummary,
                student.getFullName(),
                student.getDepartment(),
                student.getYear()
        );
    }
}