package vn.edu.tlu.gims.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.entity.RevokedToken;
import vn.edu.tlu.gims.repository.RevokedTokenRepository;

import java.time.Instant;

@Service
public class TokenRevocationService {

    private static final Logger log = LoggerFactory.getLogger(TokenRevocationService.class);

    private final JwtService jwtService;
    private final RevokedTokenRepository revokedTokenRepository;

    public TokenRevocationService(JwtService jwtService, RevokedTokenRepository revokedTokenRepository) {
        this.jwtService = jwtService;
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Transactional
    public void revokeToken(String rawAuthorizationOrJwt) {
        if (rawAuthorizationOrJwt == null || rawAuthorizationOrJwt.isBlank()) {
            return;
        }
        String token = rawAuthorizationOrJwt.startsWith("Bearer ")
                ? rawAuthorizationOrJwt.substring(7).trim()
                : rawAuthorizationOrJwt.trim();
        JwtService.ParsedToken parsed = jwtService.parseValidToken(token);
        if (parsed == null || parsed.tokenId() == null || parsed.tokenId().isBlank()) {
            return;
        }
        if (!revokedTokenRepository.existsByTokenId(parsed.tokenId())) {
            revokedTokenRepository.save(new RevokedToken(parsed.tokenId(), parsed.expiresAt()));
        }
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String tokenId) {
        return tokenId != null && !tokenId.isBlank() && revokedTokenRepository.existsByTokenId(tokenId);
    }

    @Scheduled(cron = "0 30 * * * *")
    @Transactional
    public long purgeExpiredTokens() {
        long removed = revokedTokenRepository.deleteByExpiresAtBefore(Instant.now());
        if (removed > 0) {
            log.info("Purged {} expired revoked JWT record(s)", removed);
        }
        return removed;
    }
}
