package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.Application;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    Optional<Application> findByStudentIdAndBatchId(Long studentId, Long batchId);
    Optional<Application> findFirstByStudentIdOrderByIdDesc(Long studentId);
    List<Application> findByPositionCompanyIdOrderByIdAsc(Long companyId);
    List<Application> findByPositionCompanyIdAndStatusOrderByIdAsc(Long companyId, ApplicationStatus status);
    long countByPositionId(Long positionId);
    long countByPositionIdAndStatus(Long positionId, ApplicationStatus status);
    List<Application> findByBatchIdOrderByIdAsc(Long batchId);
}
