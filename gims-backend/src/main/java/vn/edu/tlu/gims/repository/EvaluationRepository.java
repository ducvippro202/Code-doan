package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.Evaluation;

import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    Optional<Evaluation> findByStudentIdAndBatchId(Long studentId, Long batchId);
    Optional<Evaluation> findFirstByStudentIdOrderByIdDesc(Long studentId);
    List<Evaluation> findByBatchId(Long batchId);
}
