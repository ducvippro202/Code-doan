package vn.edu.tlu.gims.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.InternshipPosition;
import vn.edu.tlu.gims.entity.enums.PositionStatus;

import java.util.List;
import java.util.Optional;

public interface InternshipPositionRepository extends JpaRepository<InternshipPosition, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM InternshipPosition p WHERE p.id = :id")
    Optional<InternshipPosition> findByIdForUpdate(@Param("id") Long id);

    List<InternshipPosition> findByStatusOrderByIdAsc(PositionStatus status);
    List<InternshipPosition> findByStatusAndBatchIdOrderByIdAsc(PositionStatus status, Long batchId);
    List<InternshipPosition> findByCompanyIdOrderByIdDesc(Long companyId);
    List<InternshipPosition> findByCompanyIdAndBatchIdOrderByIdDesc(Long companyId, Long batchId);
    List<InternshipPosition> findByStatusNotOrderByIdDesc(PositionStatus excludedStatus);
    List<InternshipPosition> findByStatusNotAndBatchIdOrderByIdDesc(PositionStatus excludedStatus, Long batchId);
}
