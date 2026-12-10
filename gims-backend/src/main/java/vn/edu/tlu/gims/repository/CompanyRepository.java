package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.tlu.gims.entity.Company;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByUserId(Long userId);
    Optional<Company> findByName(String name);
    List<Company> findAllByOrderByIdDesc();

    @Query("SELECT c FROM Company c LEFT JOIN FETCH c.user ORDER BY c.id DESC")
    List<Company> findAllWithUserOrderByIdDesc();

    @Query("SELECT c FROM Company c JOIN FETCH c.user WHERE c.user.id IN :userIds")
    List<Company> findByUserIdIn(@Param("userIds") Collection<Long> userIds);
}
