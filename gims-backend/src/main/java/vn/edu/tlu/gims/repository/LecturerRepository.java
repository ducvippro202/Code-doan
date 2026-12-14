package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.Lecturer;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LecturerRepository extends JpaRepository<Lecturer, Long> {
    Optional<Lecturer> findByUserId(Long userId);
    Optional<Lecturer> findByLecturerCode(String lecturerCode);
    boolean existsByLecturerCode(String lecturerCode);

    @Query("SELECT l FROM Lecturer l JOIN FETCH l.user ORDER BY l.id ASC")
    List<Lecturer> findAllWithUserOrderByIdAsc();

    @Query("SELECT l FROM Lecturer l JOIN FETCH l.user WHERE l.approved = true AND l.user.active = true ORDER BY l.id ASC")
    List<Lecturer> findAllApprovedActiveWithUserOrderByIdAsc();

    @Query("SELECT l FROM Lecturer l JOIN FETCH l.user WHERE l.user.id IN :userIds")
    List<Lecturer> findByUserIdIn(@Param("userIds") Collection<Long> userIds);
}
