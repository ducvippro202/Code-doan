package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.InternshipPosition;
import vn.edu.tlu.gims.entity.enums.PositionStatus;

import java.util.List;

public interface InternshipPositionRepository extends JpaRepository<InternshipPosition, Long> {
    List<InternshipPosition> findByStatusOrderByIdAsc(PositionStatus status);
    List<InternshipPosition> findByStatusAndBatchIdOrderByIdAsc(PositionStatus status, Long batchId);
    List<InternshipPosition> findByCompanyIdOrderByIdDesc(Long companyId);
    List<InternshipPosition> findByCompanyIdAndBatchIdOrderByIdDesc(Long companyId, Long batchId);
    List<InternshipPosition> findByStatusNotOrderByIdDesc(PositionStatus excludedStatus);
    List<InternshipPosition> findByStatusNotAndBatchIdOrderByIdDesc(PositionStatus excludedStatus, Long batchId);
}
