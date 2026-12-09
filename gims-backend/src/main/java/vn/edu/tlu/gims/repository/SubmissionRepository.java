package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.Submission;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    Optional<Submission> findByTaskIdAndStudentId(Long taskId, Long studentId);
    List<Submission> findByStudentId(Long studentId);
    List<Submission> findByStudentIdAndTaskBatchId(Long studentId, Long batchId);
    List<Submission> findByTaskId(Long taskId);
    long countByStudentId(Long studentId);
    long countByTaskId(Long taskId);
}
