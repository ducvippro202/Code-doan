package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.Task;

import java.util.Collection;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByCompanyIdOrderByDeadlineAsc(Long companyId);
    List<Task> findByCompanyIdAndBatchIdOrderByDeadlineAsc(Long companyId, Long batchId);
    long countByCompanyId(Long companyId);

    @Query("""
            SELECT t FROM Task t
            JOIN FETCH t.company
            JOIN FETCH t.batch
            LEFT JOIN FETCH t.position
            WHERE t.company.id IN :companyIds AND t.batch.id = :batchId
            ORDER BY t.deadline ASC
            """)
    List<Task> findByCompanyIdInAndBatchIdWithPosition(
            @Param("companyIds") Collection<Long> companyIds,
            @Param("batchId") Long batchId
    );

    @Query("""
            SELECT t FROM Task t
            JOIN FETCH t.company
            JOIN FETCH t.batch
            LEFT JOIN FETCH t.position
            WHERE t.company.id = :companyId AND t.batch.id = :batchId
            ORDER BY t.deadline ASC
            """)
    List<Task> findByCompanyIdAndBatchIdWithDetailsOrderByDeadlineAsc(
            @Param("companyId") Long companyId,
            @Param("batchId") Long batchId
    );
}
