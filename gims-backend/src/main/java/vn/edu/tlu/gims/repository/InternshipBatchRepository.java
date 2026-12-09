package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.InternshipBatch;
import vn.edu.tlu.gims.entity.enums.BatchStatus;

import java.util.List;
import java.util.Optional;

public interface InternshipBatchRepository extends JpaRepository<InternshipBatch, Long> {
    List<InternshipBatch> findAllByOrderByIdDesc();
    List<InternshipBatch> findByStatus(BatchStatus status);
    boolean existsByStatus(BatchStatus status);
    boolean existsByStatusAndIdNot(BatchStatus status, Long id);
    Optional<InternshipBatch> findFirstByStatusOrderByIdDesc(BatchStatus status);
    Optional<InternshipBatch> findFirstByOrderByIdDesc();
}
