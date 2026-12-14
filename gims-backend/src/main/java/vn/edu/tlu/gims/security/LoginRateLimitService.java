package vn.edu.tlu.gims.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.edu.tlu.gims.exception.TooManyRequestsException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginRateLimitService {

    private final int maxAttemptsPerAccount;
    private final int maxAttemptsPerIp;
    private final long windowSeconds;

    private final Map<String, Deque<Instant>> accountFailures = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> ipFailures = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> registerAttemptsByIp = new ConcurrentHashMap<>();

    public LoginRateLimitService(
            @Value("${app.security.login-rate-limit.max-attempts-per-account:5}") int maxAttemptsPerAccount,
            @Value("${app.security.login-rate-limit.max-attempts-per-ip:20}") int maxAttemptsPerIp,
            @Value("${app.security.login-rate-limit.window-seconds:300}") long windowSeconds
    ) {
        this.maxAttemptsPerAccount = Math.max(1, maxAttemptsPerAccount);
        this.maxAttemptsPerIp = Math.max(1, maxAttemptsPerIp);
        this.windowSeconds = Math.max(10L, windowSeconds);
    }

    public void checkAllowed(String clientIp, String username) {
        Instant now = Instant.now();
        String ipKey = normalizeIp(clientIp);
        String accountKey = buildAccountKey(ipKey, username);

        checkBucket(accountFailures.get(accountKey), maxAttemptsPerAccount, now,
                "Bạn đã đăng nhập sai quá nhiều lần. Vui lòng thử lại sau %d giây.");
        checkBucket(ipFailures.get(ipKey), maxAttemptsPerIp, now,
                "Địa chỉ mạng của bạn đã gửi quá nhiều yêu cầu đăng nhập thất bại. Vui lòng thử lại sau %d giây.");
    }

    public void recordFailure(String clientIp, String username) {
        Instant now = Instant.now();
        String ipKey = normalizeIp(clientIp);
        String accountKey = buildAccountKey(ipKey, username);

        addAttempt(accountFailures, accountKey, now);
        addAttempt(ipFailures, ipKey, now);
    }

    public void recordSuccess(String clientIp, String username) {
        String ipKey = normalizeIp(clientIp);
        accountFailures.remove(buildAccountKey(ipKey, username));
    }

    public void checkRegisterAllowed(String clientIp) {
        Instant now = Instant.now();
        String ipKey = normalizeIp(clientIp);
        checkBucket(registerAttemptsByIp.get(ipKey), maxAttemptsPerAccount, now,
                "Bạn đã gửi quá nhiều yêu cầu đăng ký tài khoản. Vui lòng thử lại sau %d giây.");
    }

    public void recordRegisterAttempt(String clientIp) {
        Instant now = Instant.now();
        String ipKey = normalizeIp(clientIp);
        addAttempt(registerAttemptsByIp, ipKey, now);
    }

    public void clearAll() {
        accountFailures.clear();
        ipFailures.clear();
        registerAttemptsByIp.clear();
    }

    private void checkBucket(Deque<Instant> bucket, int limit, Instant now, String messageTemplate) {
        if (bucket == null) return;
        synchronized (bucket) {
            pruneOld(bucket, now);
            if (bucket.size() >= limit) {
                Instant oldest = bucket.peekFirst();
                long retryAfter = oldest != null
                        ? Math.max(1L, windowSeconds - Duration.between(oldest, now).getSeconds())
                        : windowSeconds;
                throw new TooManyRequestsException(messageTemplate.formatted(retryAfter), retryAfter);
            }
        }
    }

    private void addAttempt(Map<String, Deque<Instant>> map, String key, Instant now) {
        Deque<Instant> bucket = map.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (bucket) {
            pruneOld(bucket, now);
            bucket.addLast(now);
        }
    }

    private void pruneOld(Deque<Instant> bucket, Instant now) {
        Instant cutoff = now.minusSeconds(windowSeconds);
        while (!bucket.isEmpty() && bucket.peekFirst().isBefore(cutoff)) {
            bucket.pollFirst();
        }
    }

    private String normalizeIp(String ip) {
        return (ip == null || ip.isBlank()) ? "unknown" : ip.trim();
    }

    private String buildAccountKey(String ipKey, String username) {
        String normalizedUser = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        return ipKey + ":" + normalizedUser;
    }
}
