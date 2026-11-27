package scms.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import scms.dto.EnrollmentRequestDTO;
import scms.dto.EnrollmentResponseDTO;
import scms.entity.Enrollment;
import scms.service.EnrollmentService;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    // POST /api/enrollments — Enroll a student into a course
    @PostMapping
    public ResponseEntity<EnrollmentResponseDTO> enrollStudent(
            @Valid @RequestBody EnrollmentRequestDTO request) {

        Enrollment enrollment = enrollmentService.enrollStudent(
                request.getStudentId(),
                request.getCourseId()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(toResponseDTO(enrollment));
    }

    // GET /api/enrollments/{id} — Get one enrollment by ID
    @GetMapping("/{id}")
    public ResponseEntity<EnrollmentResponseDTO> getEnrollmentById(
            @PathVariable Long id) {

        Enrollment enrollment =
                enrollmentService.findEnrollmentById(id);
        return ResponseEntity.ok(toResponseDTO(enrollment));
    }

    // GET /api/enrollments/student/{studentId}
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<EnrollmentResponseDTO>>
            getEnrollmentsByStudent(
                    @PathVariable Long studentId) {

        List<EnrollmentResponseDTO> enrollments = enrollmentService
                .findEnrollmentsByStudentId(studentId)
                .stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(enrollments);
    }

    // GET /api/enrollments/course/{courseId}
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<EnrollmentResponseDTO>>
            getEnrollmentsByCourse(
                    @PathVariable Long courseId) {

        List<EnrollmentResponseDTO> enrollments = enrollmentService
                .findEnrollmentsByCourseId(courseId)
                .stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(enrollments);
    }

    // PATCH /api/enrollments/{id}/drop — Drop an enrollment
    @PatchMapping("/{id}/drop")
    public ResponseEntity<EnrollmentResponseDTO> dropEnrollment(
            @PathVariable Long id) {

        Enrollment droppedEnrollment =
                enrollmentService.dropEnrollment(id);
        return ResponseEntity.ok(toResponseDTO(droppedEnrollment));
    }

    // Private helper — converts Enrollment entity to DTO
    private EnrollmentResponseDTO toResponseDTO(
            Enrollment enrollment) {

        return new EnrollmentResponseDTO(
                enrollment.getId(),
                enrollment.getStudent().getId(),
                enrollment.getStudent().getFullName(),
                enrollment.getCourse().getId(),
                enrollment.getCourse().getCourseCode(),
                enrollment.getCourse().getCourseName(),
                enrollment.getEnrollmentDate(),
                enrollment.getStatus()
        );
    }
}