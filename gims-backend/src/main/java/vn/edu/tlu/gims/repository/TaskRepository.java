package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.Task;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByCompanyIdOrderByDeadlineAsc(Long companyId);
    List<Task> findByCompanyIdAndBatchIdOrderByDeadlineAsc(Long companyId, Long batchId);
    long countByCompanyId(Long companyId);
}
