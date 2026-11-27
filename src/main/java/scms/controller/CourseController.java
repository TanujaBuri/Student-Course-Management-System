package scms.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import scms.dto.CourseRequestDTO;
import scms.entity.Course;
import scms.service.CourseService;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    // POST /api/courses — Create a new course
    @PostMapping
    public ResponseEntity<Course> createCourse(
            @Valid @RequestBody CourseRequestDTO request) {

        Course savedCourse = courseService.createCourse(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedCourse);
    }

    // GET /api/courses — Get all courses
    @GetMapping
    public ResponseEntity<List<Course>> getAllCourses() {

        List<Course> courses = courseService.findAllCourses();
        return ResponseEntity.ok(courses);
    }

    // GET /api/courses/{id} — Get one course by ID
    @GetMapping("/{id}")
    public ResponseEntity<Course> getCourseById(
            @PathVariable Long id) {

        Course course = courseService.findCourseById(id);
        return ResponseEntity.ok(course);
    }

    // GET /api/courses/code/{courseCode} — Get one course by code
    @GetMapping("/code/{courseCode}")
    public ResponseEntity<Course> getCourseByCode(
            @PathVariable String courseCode) {

        Course course = courseService.findCourseByCode(courseCode);
        return ResponseEntity.ok(course);
    }

    // PUT /api/courses/{id} — Update an existing course
    @PutMapping("/{id}")
    public ResponseEntity<Course> updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody CourseRequestDTO request) {

        Course updatedCourse =
                courseService.updateCourse(id, request);
        return ResponseEntity.ok(updatedCourse);
    }
}