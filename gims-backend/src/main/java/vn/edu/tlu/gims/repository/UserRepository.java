package vn.edu.tlu.gims.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.User;
import vn.edu.tlu.gims.entity.enums.Role;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByUsernameIgnoreCase(String username);
    boolean existsByUsername(String username);
    boolean existsByUsernameIgnoreCase(String username);
    List<User> findByRoleInOrderByIdDesc(Collection<Role> roles);

    @Query("SELECT LOWER(u.username) FROM User u WHERE LOWER(u.username) IN :usernames")
    List<String> findExistingUsernamesLower(@Param("usernames") Collection<String> usernames);

    @Query("""
            SELECT u FROM User u
            WHERE u.role IN :roles
              AND (:kwPattern IS NULL
                   OR LOWER(u.fullName) LIKE :kwPattern
                   OR LOWER(u.username) LIKE :kwPattern
                   OR (u.email IS NOT NULL AND LOWER(u.email) LIKE :kwPattern)
                   OR EXISTS (SELECT 1 FROM Student s WHERE s.user = u
                              AND (LOWER(s.studentCode) LIKE :kwPattern
                                   OR (s.className IS NOT NULL AND LOWER(s.className) LIKE :kwPattern)))
                   OR EXISTS (SELECT 1 FROM Company c WHERE c.user = u
                              AND (LOWER(c.shortName) LIKE :kwPattern
                                   OR (c.representative IS NOT NULL AND LOWER(c.representative) LIKE :kwPattern)))
                   OR EXISTS (SELECT 1 FROM Lecturer l WHERE l.user = u
                              AND (LOWER(l.lecturerCode) LIKE :kwPattern
                                   OR (l.department IS NOT NULL AND LOWER(l.department) LIKE :kwPattern))))
            ORDER BY u.id DESC
            """)
    List<User> findManagedAccountsFiltered(
            @Param("roles") Collection<Role> roles,
            @Param("kwPattern") String kwPattern
    );

    @Query(
            value = """
                    SELECT u FROM User u
                    WHERE u.role IN :roles
                      AND (:kwPattern IS NULL
                           OR LOWER(u.fullName) LIKE :kwPattern
                           OR LOWER(u.username) LIKE :kwPattern
                           OR (u.email IS NOT NULL AND LOWER(u.email) LIKE :kwPattern)
                           OR EXISTS (SELECT 1 FROM Student s WHERE s.user = u
                                      AND (LOWER(s.studentCode) LIKE :kwPattern
                                           OR (s.className IS NOT NULL AND LOWER(s.className) LIKE :kwPattern)))
                           OR EXISTS (SELECT 1 FROM Company c WHERE c.user = u
                                      AND (LOWER(c.shortName) LIKE :kwPattern
                                           OR (c.representative IS NOT NULL AND LOWER(c.representative) LIKE :kwPattern)))
                           OR EXISTS (SELECT 1 FROM Lecturer l WHERE l.user = u
                                      AND (LOWER(l.lecturerCode) LIKE :kwPattern
                                           OR (l.department IS NOT NULL AND LOWER(l.department) LIKE :kwPattern))))
                    ORDER BY u.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(u) FROM User u
                    WHERE u.role IN :roles
                      AND (:kwPattern IS NULL
                           OR LOWER(u.fullName) LIKE :kwPattern
                           OR LOWER(u.username) LIKE :kwPattern
                           OR (u.email IS NOT NULL AND LOWER(u.email) LIKE :kwPattern)
                           OR EXISTS (SELECT 1 FROM Student s WHERE s.user = u
                                      AND (LOWER(s.studentCode) LIKE :kwPattern
                                           OR (s.className IS NOT NULL AND LOWER(s.className) LIKE :kwPattern)))
                           OR EXISTS (SELECT 1 FROM Company c WHERE c.user = u
                                      AND (LOWER(c.shortName) LIKE :kwPattern
                                           OR (c.representative IS NOT NULL AND LOWER(c.representative) LIKE :kwPattern)))
                           OR EXISTS (SELECT 1 FROM Lecturer l WHERE l.user = u
                                      AND (LOWER(l.lecturerCode) LIKE :kwPattern
                                           OR (l.department IS NOT NULL AND LOWER(l.department) LIKE :kwPattern))))
                    """
    )
    Page<User> findManagedAccountsFilteredPage(
            @Param("roles") Collection<Role> roles,
            @Param("kwPattern") String kwPattern,
            Pageable pageable
    );
}
