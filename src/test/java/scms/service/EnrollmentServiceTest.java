package scms.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import scms.entity.Course;
import scms.entity.Enrollment;
import scms.entity.EnrollmentStatus;
import scms.entity.Role;
import scms.entity.Student;
import scms.entity.User;
import scms.exception.BusinessRuleException;
import scms.exception.DuplicateResourceException;
import scms.repository.CourseRepository;
import scms.repository.EnrollmentRepository;
import scms.repository.StudentRepository;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private EnrollmentService enrollmentService;

    private User user;
    private Student student;
    private Course course;

    @BeforeEach
    void setUp() {
        user = new User("alice@example.com", "hashed", Role.STUDENT);
        user.setId(1L);

        student = new Student(user, "Alice Johnson", "CS", 2);
        student.setId(10L);

        course = new Course("CS101", "Intro to CS", 3, 2);
        course.setId(100L);
    }

    @Test
    void enrollStudent_Success() {
        when(studentRepository.findById(10L))
                .thenReturn(Optional.of(student));
        when(courseRepository.findById(100L))
                .thenReturn(Optional.of(course));
        when(enrollmentRepository.findByStudentIdAndCourseId(10L, 100L))
                .thenReturn(Optional.empty());
        when(enrollmentRepository.countByCourseIdAndStatus(
                100L, EnrollmentStatus.ACTIVE)).thenReturn(1L);
        when(enrollmentRepository.save(any(Enrollment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Enrollment result = enrollmentService.enrollStudent(10L, 100L);

        assertNotNull(result);
        assertEquals(EnrollmentStatus.ACTIVE, result.getStatus());
        assertEquals(student, result.getStudent());
        assertEquals(course, result.getCourse());
        verify(currentUserService).verifyOwnerOrAdmin(1L);
        verify(enrollmentRepository).save(any(Enrollment.class));
    }

    @Test
    void enrollStudent_AlreadyActive_ThrowsDuplicateResourceException() {
        Enrollment active = new Enrollment(
                student, course, LocalDate.now(), EnrollmentStatus.ACTIVE);

        when(studentRepository.findById(10L))
                .thenReturn(Optional.of(student));
        when(courseRepository.findById(100L))
                .thenReturn(Optional.of(course));
        when(enrollmentRepository.findByStudentIdAndCourseId(10L, 100L))
                .thenReturn(Optional.of(active));

        assertThrows(DuplicateResourceException.class,
                () -> enrollmentService.enrollStudent(10L, 100L));

        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void enrollStudent_CourseFull_ThrowsBusinessRuleException() {
        when(studentRepository.findById(10L))
                .thenReturn(Optional.of(student));
        when(courseRepository.findById(100L))
                .thenReturn(Optional.of(course));
        when(enrollmentRepository.findByStudentIdAndCourseId(10L, 100L))
                .thenReturn(Optional.empty());
        when(enrollmentRepository.countByCourseIdAndStatus(
                100L, EnrollmentStatus.ACTIVE)).thenReturn(2L);

        assertThrows(BusinessRuleException.class,
                () -> enrollmentService.enrollStudent(10L, 100L));

        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void enrollStudent_ReactivatesDroppedEnrollment() {
        Enrollment dropped = new Enrollment(
                student, course,
                LocalDate.now().minusDays(10),
                EnrollmentStatus.DROPPED);
        dropped.setId(500L);

        when(studentRepository.findById(10L))
                .thenReturn(Optional.of(student));
        when(courseRepository.findById(100L))
                .thenReturn(Optional.of(course));
        when(enrollmentRepository.findByStudentIdAndCourseId(10L, 100L))
                .thenReturn(Optional.of(dropped));
        when(enrollmentRepository.countByCourseIdAndStatus(
                100L, EnrollmentStatus.ACTIVE)).thenReturn(1L);
        when(enrollmentRepository.save(dropped)).thenReturn(dropped);

        Enrollment result = enrollmentService.enrollStudent(10L, 100L);

        assertEquals(500L, result.getId());
        assertEquals(EnrollmentStatus.ACTIVE, result.getStatus());
        assertEquals(LocalDate.now(), result.getEnrollmentDate());
    }

    @Test
    void dropEnrollment_Success() {
        Enrollment active = new Enrollment(
                student, course, LocalDate.now(), EnrollmentStatus.ACTIVE);
        active.setId(500L);

        when(enrollmentRepository.findById(500L))
                .thenReturn(Optional.of(active));
        when(enrollmentRepository.save(active)).thenReturn(active);

        Enrollment result = enrollmentService.dropEnrollment(500L);

        assertEquals(EnrollmentStatus.DROPPED, result.getStatus());
        verify(currentUserService).verifyOwnerOrAdmin(1L);
    }

    @Test
    void dropEnrollment_AlreadyDropped_ThrowsBusinessRuleException() {
        Enrollment dropped = new Enrollment(
                student, course, LocalDate.now(), EnrollmentStatus.DROPPED);
        dropped.setId(500L);

        when(enrollmentRepository.findById(500L))
                .thenReturn(Optional.of(dropped));

        assertThrows(BusinessRuleException.class,
                () -> enrollmentService.dropEnrollment(500L));

        verify(enrollmentRepository, never()).save(any());
    }
}