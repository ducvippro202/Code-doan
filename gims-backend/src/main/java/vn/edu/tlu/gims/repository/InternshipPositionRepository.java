package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.InternshipPosition;
import vn.edu.tlu.gims.entity.enums.PositionStatus;

import java.util.List;

public interface InternshipPositionRepository extends JpaRepository<InternshipPosition, Long> {
    List<InternshipPosition> findByStatusOrderByIdAsc(PositionStatus status);
    List<InternshipPosition> findByCompanyIdOrderByIdDesc(Long companyId);
    List<InternshipPosition> findByStatusNotOrderByIdDesc(PositionStatus excludedStatus);
}
