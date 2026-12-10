package vn.edu.tlu.gims.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.edu.tlu.gims.entity.User;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs
    ) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "Thiếu cấu hình biến môi trường GIMS_JWT_SECRET (app.jwt.secret). "
                            + "Vui lòng sao chép .env.example thành .env hoặc thiết lập biến môi trường GIMS_JWT_SECRET (>= 32 ký tự)."
            );
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "Khóa bí mật GIMS_JWT_SECRET phải có độ dài tối thiểu 32 byte (256-bit) cho thuật toán HS256"
            );
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
    }

    public String generateToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getUsername())
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    public ParsedToken parseValidToken(String token) {
        try {
            Claims claims = parseClaims(token);
            Date exp = claims.getExpiration();
            if (exp != null && exp.after(new Date()) && claims.getSubject() != null) {
                return new ParsedToken(claims.getId(), claims.getSubject(), exp.toInstant());
            }
            return null;
        } catch (Exception ex) {
            return null;
        }
    }

    public String extractValidUsername(String token) {
        ParsedToken parsed = parseValidToken(token);
        return parsed != null ? parsed.username() : null;
    }

    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isTokenValid(String token) {
        return parseValidToken(token) != null;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public record ParsedToken(String tokenId, String username, Instant expiresAt) {}
}
