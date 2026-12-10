package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.Evaluation;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    Optional<Evaluation> findByStudentIdAndBatchId(Long studentId, Long batchId);
    Optional<Evaluation> findFirstByStudentIdOrderByIdDesc(Long studentId);
    List<Evaluation> findByBatchId(Long batchId);

    @Query("""
            SELECT e FROM Evaluation e
            JOIN FETCH e.student
            LEFT JOIN FETCH e.company
            WHERE e.student.id IN :studentIds AND e.batch.id = :batchId
            """)
    List<Evaluation> findByStudentIdInAndBatchIdWithCompany(
            @Param("studentIds") Collection<Long> studentIds,
            @Param("batchId") Long batchId
    );
}
