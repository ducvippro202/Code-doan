package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.Submission;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    Optional<Submission> findByTaskIdAndStudentId(Long taskId, Long studentId);
    List<Submission> findByStudentId(Long studentId);
    List<Submission> findByStudentIdAndTaskBatchId(Long studentId, Long batchId);
    List<Submission> findByTaskId(Long taskId);
    long countByStudentId(Long studentId);
    long countByTaskId(Long taskId);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.task t
            JOIN FETCH s.student st
            JOIN FETCH st.user
            WHERE st.id IN :studentIds AND t.batch.id = :batchId
            """)
    List<Submission> findByStudentIdInAndTaskBatchIdWithTask(
            @Param("studentIds") Collection<Long> studentIds,
            @Param("batchId") Long batchId
    );

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.task
            JOIN FETCH s.student st
            JOIN FETCH st.user
            WHERE s.task.id IN :taskIds
            ORDER BY s.id ASC
            """)
    List<Submission> findByTaskIdInWithDetails(@Param("taskIds") Collection<Long> taskIds);

    @Query("""
            SELECT s FROM Submission s
            JOIN FETCH s.task
            JOIN FETCH s.student st
            JOIN FETCH st.user
            WHERE s.task.id IN :taskIds AND st.id = :studentId
            """)
    List<Submission> findByTaskIdInAndStudentIdWithDetails(
            @Param("taskIds") Collection<Long> taskIds,
            @Param("studentId") Long studentId
    );

    @Query("""
            SELECT s.task.id, COUNT(s)
            FROM Submission s
            WHERE s.task.id IN :taskIds
            GROUP BY s.task.id
            """)
    List<Object[]> countGroupedByTaskIds(@Param("taskIds") Collection<Long> taskIds);
}
