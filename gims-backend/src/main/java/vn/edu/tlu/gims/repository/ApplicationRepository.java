package vn.edu.tlu.gims.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.Application;
import vn.edu.tlu.gims.entity.enums.ApplicationStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    Optional<Application> findByStudentIdAndBatchId(Long studentId, Long batchId);
    Optional<Application> findFirstByStudentIdOrderByIdDesc(Long studentId);
    List<Application> findByPositionCompanyIdOrderByIdAsc(Long companyId);
    List<Application> findByPositionCompanyIdAndBatchIdOrderByIdAsc(Long companyId, Long batchId);
    List<Application> findByPositionCompanyIdAndStatusOrderByIdAsc(Long companyId, ApplicationStatus status);
    List<Application> findByPositionCompanyIdAndBatchIdAndStatusOrderByIdAsc(Long companyId, Long batchId, ApplicationStatus status);
    long countByPositionId(Long positionId);
    long countByPositionIdAndStatus(Long positionId, ApplicationStatus status);
    long countByPositionCompanyIdAndBatchIdAndStatus(Long companyId, Long batchId, ApplicationStatus status);
    long countByPositionCompanyIdAndStatus(Long companyId, ApplicationStatus status);
    List<Application> findByBatchIdOrderByIdAsc(Long batchId);

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.student s
            JOIN FETCH a.position p
            JOIN FETCH p.company c
            LEFT JOIN FETCH a.lecturer l
            LEFT JOIN FETCH l.user
            WHERE s.id IN :studentIds AND a.batch.id = :batchId
            """)
    List<Application> findByStudentIdInAndBatchIdWithDetails(
            @Param("studentIds") Collection<Long> studentIds,
            @Param("batchId") Long batchId
    );

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.student s
            JOIN FETCH s.user
            JOIN FETCH s.major
            JOIN FETCH a.position p
            JOIN FETCH p.company c
            LEFT JOIN FETCH a.lecturer l
            LEFT JOIN FETCH l.user
            WHERE c.id = :companyId
              AND a.batch.id = :batchId
              AND a.status = vn.edu.tlu.gims.entity.enums.ApplicationStatus.APPROVED
            ORDER BY a.id ASC
            """)
    List<Application> findApprovedByCompanyIdAndBatchIdWithStudentDetails(
            @Param("companyId") Long companyId,
            @Param("batchId") Long batchId
    );

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.student s
            JOIN FETCH s.user
            JOIN FETCH s.major
            JOIN FETCH a.position p
            JOIN FETCH p.company c
            JOIN FETCH a.batch b
            LEFT JOIN FETCH a.lecturer l
            LEFT JOIN FETCH l.user
            WHERE c.id = :companyId
              AND b.id = :batchId
              AND (:positionId IS NULL OR p.id = :positionId)
              AND (:status IS NULL OR a.status = :status)
            ORDER BY a.id ASC
            """)
    List<Application> findCompanyApplicationsFiltered(
            @Param("companyId") Long companyId,
            @Param("batchId") Long batchId,
            @Param("positionId") Long positionId,
            @Param("status") ApplicationStatus status
    );

    @Query(
            value = """
                    SELECT a FROM Application a
                    JOIN FETCH a.student s
                    JOIN FETCH s.user
                    JOIN FETCH s.major
                    JOIN FETCH a.position p
                    JOIN FETCH p.company c
                    JOIN FETCH a.batch b
                    LEFT JOIN FETCH a.lecturer l
                    LEFT JOIN FETCH l.user
                    WHERE c.id = :companyId
                      AND b.id = :batchId
                      AND (:positionId IS NULL OR p.id = :positionId)
                      AND (:status IS NULL OR a.status = :status)
                    ORDER BY a.id ASC
                    """,
            countQuery = """
                    SELECT COUNT(a) FROM Application a
                    WHERE a.position.company.id = :companyId
                      AND a.batch.id = :batchId
                      AND (:positionId IS NULL OR a.position.id = :positionId)
                      AND (:status IS NULL OR a.status = :status)
                    """
    )
    Page<Application> findCompanyApplicationsFilteredPage(
            @Param("companyId") Long companyId,
            @Param("batchId") Long batchId,
            @Param("positionId") Long positionId,
            @Param("status") ApplicationStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT a.position.id, a.status, COUNT(a)
            FROM Application a
            WHERE a.position.id IN :positionIds
            GROUP BY a.position.id, a.status
            """)
    List<Object[]> countGroupedByPositionIdsAndStatus(@Param("positionIds") Collection<Long> positionIds);

    @Query("""
            SELECT a.position.id, COUNT(a)
            FROM Application a
            WHERE a.position.company.id = :companyId
              AND a.batch.id = :batchId
              AND a.status = vn.edu.tlu.gims.entity.enums.ApplicationStatus.APPROVED
            GROUP BY a.position.id
            """)
    List<Object[]> countApprovedGroupedByPositionForCompany(
            @Param("companyId") Long companyId,
            @Param("batchId") Long batchId
    );
}
