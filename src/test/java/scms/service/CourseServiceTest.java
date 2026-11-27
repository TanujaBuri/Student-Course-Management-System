package scms.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import scms.dto.CourseRequestDTO;
import scms.entity.Course;
import scms.entity.EnrollmentStatus;
import scms.exception.BusinessRuleException;
import scms.exception.DuplicateResourceException;
import scms.repository.CourseRepository;
import scms.repository.EnrollmentRepository;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @InjectMocks
    private CourseService courseService;

    private Course existingCourse;

    @BeforeEach
    void setUp() {
        existingCourse = new Course("CS101", "Intro to CS", 3, 2);
        existingCourse.setId(1L);
    }

    @Test
    void createCourse_NormalizesCodeAndName_Success() {
        CourseRequestDTO request = new CourseRequestDTO();
        request.setCourseCode("  cs101 ");
        request.setCourseName("  Intro to CS  ");
        request.setCredits(3);
        request.setCapacity(25);

        when(courseRepository.existsByCourseCode("CS101"))
                .thenReturn(false);
        when(courseRepository.save(any(Course.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Course saved = courseService.createCourse(request);

        assertEquals("CS101", saved.getCourseCode());
        assertEquals("Intro to CS", saved.getCourseName());
        assertEquals(25, saved.getCapacity());
        verify(courseRepository).save(any(Course.class));
    }

    @Test
    void createCourse_DuplicateCode_ThrowsDuplicateResourceException() {
        CourseRequestDTO request = new CourseRequestDTO();
        request.setCourseCode("cs101");
        request.setCourseName("Intro to CS");
        request.setCredits(3);
        request.setCapacity(25);

        when(courseRepository.existsByCourseCode("CS101"))
                .thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> courseService.createCourse(request));

        verify(courseRepository, never()).save(any());
    }

    @Test
    void updateCourse_SameCodeAllowed_Success() {
        CourseRequestDTO request = new CourseRequestDTO();
        request.setCourseCode("CS101");
        request.setCourseName("Updated CS");
        request.setCredits(4);
        request.setCapacity(10);

        when(courseRepository.findById(1L))
                .thenReturn(Optional.of(existingCourse));
        when(enrollmentRepository.countByCourseIdAndStatus(
                1L, EnrollmentStatus.ACTIVE)).thenReturn(2L);
        when(courseRepository.save(existingCourse))
                .thenReturn(existingCourse);

        Course updated = courseService.updateCourse(1L, request);

        assertEquals("Updated CS", updated.getCourseName());
        assertEquals(10, updated.getCapacity());
        verify(courseRepository, never()).existsByCourseCode(any());
    }

    @Test
    void updateCourse_CapacityBelowActiveEnrollments_ThrowsBusinessRuleException() {
        CourseRequestDTO request = new CourseRequestDTO();
        request.setCourseCode("CS101");
        request.setCourseName("Intro to CS");
        request.setCredits(3);
        request.setCapacity(1);

        when(courseRepository.findById(1L))
                .thenReturn(Optional.of(existingCourse));
        when(enrollmentRepository.countByCourseIdAndStatus(
                1L, EnrollmentStatus.ACTIVE)).thenReturn(2L);

        assertThrows(BusinessRuleException.class,
                () -> courseService.updateCourse(1L, request));

        verify(courseRepository, never()).save(any());
    }
}