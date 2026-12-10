package vn.edu.tlu.gims.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    long countByCompanyIdAndBatchIdAndStatus(Long companyId, Long batchId, PositionStatus status);
    long countByCompanyIdAndStatus(Long companyId, PositionStatus status);
    long countByBatchIdAndStatus(Long batchId, PositionStatus status);
    long countByStatus(PositionStatus status);

    @Query("""
            SELECT p FROM InternshipPosition p
            JOIN FETCH p.company c
            LEFT JOIN FETCH c.user
            JOIN FETCH p.batch b
            JOIN FETCH p.major m
            WHERE p.status = vn.edu.tlu.gims.entity.enums.PositionStatus.APPROVED
              AND b.id = :batchId
              AND (:fieldLower IS NULL OR LOWER(p.fieldName) = :fieldLower)
              AND (:majorId IS NULL OR m.id = :majorId)
              AND (:kwPattern IS NULL
                   OR LOWER(p.title) LIKE :kwPattern
                   OR LOWER(c.name) LIKE :kwPattern
                   OR (p.skillsText IS NOT NULL AND LOWER(p.skillsText) LIKE :kwPattern))
            ORDER BY p.id ASC
            """)
    List<InternshipPosition> findApprovedFiltered(
            @Param("batchId") Long batchId,
            @Param("fieldLower") String fieldLower,
            @Param("majorId") Long majorId,
            @Param("kwPattern") String kwPattern
    );

    @Query(
            value = """
                    SELECT p FROM InternshipPosition p
                    JOIN FETCH p.company c
                    LEFT JOIN FETCH c.user
                    JOIN FETCH p.batch b
                    JOIN FETCH p.major m
                    WHERE p.status = vn.edu.tlu.gims.entity.enums.PositionStatus.APPROVED
                      AND b.id = :batchId
                      AND (:fieldLower IS NULL OR LOWER(p.fieldName) = :fieldLower)
                      AND (:majorId IS NULL OR m.id = :majorId)
                      AND (:kwPattern IS NULL
                           OR LOWER(p.title) LIKE :kwPattern
                           OR LOWER(c.name) LIKE :kwPattern
                           OR (p.skillsText IS NOT NULL AND LOWER(p.skillsText) LIKE :kwPattern))
                    ORDER BY p.id ASC
                    """,
            countQuery = """
                    SELECT COUNT(p) FROM InternshipPosition p
                    JOIN p.company c
                    JOIN p.batch b
                    JOIN p.major m
                    WHERE p.status = vn.edu.tlu.gims.entity.enums.PositionStatus.APPROVED
                      AND b.id = :batchId
                      AND (:fieldLower IS NULL OR LOWER(p.fieldName) = :fieldLower)
                      AND (:majorId IS NULL OR m.id = :majorId)
                      AND (:kwPattern IS NULL
                           OR LOWER(p.title) LIKE :kwPattern
                           OR LOWER(c.name) LIKE :kwPattern
                           OR (p.skillsText IS NOT NULL AND LOWER(p.skillsText) LIKE :kwPattern))
                    """
    )
    Page<InternshipPosition> findApprovedFilteredPage(
            @Param("batchId") Long batchId,
            @Param("fieldLower") String fieldLower,
            @Param("majorId") Long majorId,
            @Param("kwPattern") String kwPattern,
            Pageable pageable
    );

    @Query("""
            SELECT p FROM InternshipPosition p
            JOIN FETCH p.company c
            LEFT JOIN FETCH c.user
            JOIN FETCH p.batch b
            JOIN FETCH p.major m
            WHERE c.id = :companyId AND b.id = :batchId
            ORDER BY p.id DESC
            """)
    List<InternshipPosition> findByCompanyIdAndBatchIdWithDetailsOrderByIdDesc(
            @Param("companyId") Long companyId,
            @Param("batchId") Long batchId
    );

    @Query("""
            SELECT p FROM InternshipPosition p
            JOIN FETCH p.company c
            LEFT JOIN FETCH c.user
            JOIN FETCH p.batch b
            JOIN FETCH p.major m
            WHERE b.id = :batchId
              AND p.status <> vn.edu.tlu.gims.entity.enums.PositionStatus.DRAFT
              AND (:status IS NULL OR p.status = :status)
            ORDER BY p.id DESC
            """)
    List<InternshipPosition> findForFacultyFiltered(
            @Param("batchId") Long batchId,
            @Param("status") PositionStatus status
    );

    @Query(
            value = """
                    SELECT p FROM InternshipPosition p
                    JOIN FETCH p.company c
                    LEFT JOIN FETCH c.user
                    JOIN FETCH p.batch b
                    JOIN FETCH p.major m
                    WHERE b.id = :batchId
                      AND p.status <> vn.edu.tlu.gims.entity.enums.PositionStatus.DRAFT
                      AND (:status IS NULL OR p.status = :status)
                    ORDER BY p.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(p) FROM InternshipPosition p
                    WHERE p.batch.id = :batchId
                      AND p.status <> vn.edu.tlu.gims.entity.enums.PositionStatus.DRAFT
                      AND (:status IS NULL OR p.status = :status)
                    """
    )
    Page<InternshipPosition> findForFacultyFilteredPage(
            @Param("batchId") Long batchId,
            @Param("status") PositionStatus status,
            Pageable pageable
    );
}
