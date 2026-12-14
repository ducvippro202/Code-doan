package vn.edu.tlu.gims.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.Student;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserId(Long userId);
    Optional<Student> findByStudentCode(String studentCode);
    boolean existsByStudentCode(String studentCode);
    List<Student> findAllByOrderByIdAsc();

    @Query("SELECT s FROM Student s JOIN FETCH s.user JOIN FETCH s.major ORDER BY s.id ASC")
    List<Student> findAllWithUserAndMajorOrderByIdAsc();

    @Query("SELECT s FROM Student s JOIN FETCH s.user JOIN FETCH s.major WHERE s.user.id IN :userIds")
    List<Student> findByUserIdInWithMajor(@Param("userIds") Collection<Long> userIds);

    @Query("SELECT LOWER(s.studentCode) FROM Student s WHERE LOWER(s.studentCode) IN :codes")
    List<String> findExistingStudentCodesLower(@Param("codes") Collection<String> codes);

    @Query("""
            SELECT s FROM Student s
            JOIN FETCH s.user u
            JOIN FETCH s.major m
            WHERE (:majorId IS NULL OR m.id = :majorId)
              AND (:kwPattern IS NULL OR LOWER(u.fullName) LIKE :kwPattern OR LOWER(s.studentCode) LIKE :kwPattern)
            ORDER BY s.id ASC
            """)
    List<Student> findAllFiltered(
            @Param("majorId") Long majorId,
            @Param("kwPattern") String kwPattern
    );

    @Query(
            value = """
                    SELECT s FROM Student s
                    JOIN FETCH s.user u
                    JOIN FETCH s.major m
                    WHERE (:majorId IS NULL OR m.id = :majorId)
                      AND (:kwPattern IS NULL OR LOWER(u.fullName) LIKE :kwPattern OR LOWER(s.studentCode) LIKE :kwPattern)
                    ORDER BY s.id ASC
                    """,
            countQuery = """
                    SELECT COUNT(s) FROM Student s
                    JOIN s.user u
                    JOIN s.major m
                    WHERE (:majorId IS NULL OR m.id = :majorId)
                      AND (:kwPattern IS NULL OR LOWER(u.fullName) LIKE :kwPattern OR LOWER(s.studentCode) LIKE :kwPattern)
                    """
    )
    Page<Student> findPageFiltered(
            @Param("majorId") Long majorId,
            @Param("kwPattern") String kwPattern,
            Pageable pageable
    );
}
