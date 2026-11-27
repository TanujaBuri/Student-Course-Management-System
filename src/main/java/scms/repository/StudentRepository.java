package scms.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import scms.entity.Student;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

}