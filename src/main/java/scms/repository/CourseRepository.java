package scms.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import scms.entity.Course;

public interface CourseRepository extends JpaRepository<Course, Long> {

    boolean existsByCourseCode(String courseCode);

    Optional<Course> findByCourseCode(String courseCode);

}