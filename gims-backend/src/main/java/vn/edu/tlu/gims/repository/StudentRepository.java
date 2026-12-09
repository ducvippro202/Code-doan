package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.Student;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserId(Long userId);
    Optional<Student> findByStudentCode(String studentCode);
    boolean existsByStudentCode(String studentCode);
    List<Student> findAllByOrderByIdAsc();
}
