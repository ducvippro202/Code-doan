package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.RevokedToken;

import java.time.Instant;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, Long> {
    boolean existsByTokenId(String tokenId);
    long deleteByExpiresAtBefore(Instant cutoff);
}
