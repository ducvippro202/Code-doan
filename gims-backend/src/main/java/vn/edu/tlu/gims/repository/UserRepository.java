package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
}
