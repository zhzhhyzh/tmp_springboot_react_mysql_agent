package com.example.app.auth;

import com.example.app.auth.dto.LoginReq;
import com.example.app.auth.dto.RefreshReq;
import com.example.app.auth.dto.RegisterReq;
import com.example.app.auth.dto.TokenResp;
import com.example.app.common.AuditLog;
import com.example.app.common.AuditLog.Actions;
import com.example.app.common.BusinessException;
import com.example.app.security.JwtTokenProvider;
import com.example.app.user.entity.UserAccount;
import com.example.app.user.entity.UserLogin;
import com.example.app.user.entity.UserProfile;
import com.example.app.user.repository.UserAccountRepository;
import com.example.app.user.repository.UserLoginRepository;
import com.example.app.user.repository.UserProfileRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserAccountRepository accountRepo;
    private final UserProfileRepository profileRepo;
    private final UserLoginRepository loginRepo;
    private final PasswordEncoder encoder;
    private final JwtTokenProvider jwt;
    private final StringRedisTemplate redis;

    @Transactional
    public TokenResp register(RegisterReq req, HttpServletRequest http) {
        log.info("register attempt username={} email={}", req.getUsername(), maskEmail(req.getEmail()));
        if (accountRepo.existsByUsername(req.getUsername())) {
            AuditLog.failure(Actions.USER_REGISTER, null, "username taken",
                    "username=" + req.getUsername());
            throw new BusinessException("username already taken");
        }
        if (accountRepo.existsByEmail(req.getEmail())) {
            AuditLog.failure(Actions.USER_REGISTER, null, "email taken",
                    "email=" + maskEmail(req.getEmail()));
            throw new BusinessException("email already taken");
        }

        UserAccount a = new UserAccount();
        a.setUsername(req.getUsername());
        a.setEmail(req.getEmail());
        a.setPasswordHash(encoder.encode(req.getPassword()));
        a.setStatus("ACTIVE");
        a.setRole("USER");
        accountRepo.save(a);

        UserProfile p = new UserProfile();
        p.setUserId(a.getId());
        p.setFullName(req.getFullName());
        profileRepo.save(p);

        AuditLog.event(Actions.USER_REGISTER, a.getId(), a.getId(),
                String.format("{username='%s', email='%s', role='%s'}",
                        a.getUsername(), maskEmail(a.getEmail()), a.getRole()));
        return issueTokens(a, http, true);
    }

    @Transactional
    public TokenResp login(LoginReq req, HttpServletRequest http) {
        log.info("login attempt username={}", req.getUsername());
        UserAccount a = accountRepo.findByUsername(req.getUsername())
                .orElseThrow(() -> {
                    AuditLog.failure(Actions.USER_LOGIN_FAIL, null, "user not found",
                            "username=" + req.getUsername());
                    return new BusinessException(401, "invalid credentials");
                });
        if (!"ACTIVE".equals(a.getStatus())) {
            AuditLog.failure(Actions.USER_LOGIN_FAIL, a.getId(), "account disabled",
                    "username=" + a.getUsername() + ", status=" + a.getStatus());
            throw new BusinessException(403, "account disabled");
        }
        if (!encoder.matches(req.getPassword(), a.getPasswordHash())) {
            logAttempt(a.getId(), http, false, null);
            AuditLog.failure(Actions.USER_LOGIN_FAIL, a.getId(), "bad password",
                    "username=" + a.getUsername());
            throw new BusinessException(401, "invalid credentials");
        }
        TokenResp resp = issueTokens(a, http, true);
        AuditLog.event(Actions.USER_LOGIN, a.getId(), a.getId(),
                String.format("{username='%s', role='%s'}", a.getUsername(), a.getRole()));
        return resp;
    }

    @Transactional
    public TokenResp refresh(RefreshReq req) {
        Jws<Claims> parsed;
        try {
            parsed = jwt.parse(req.getRefreshToken());
        } catch (Exception e) {
            AuditLog.failure(Actions.USER_REFRESH, null, "parse failed: " + e.getMessage(), "");
            throw new BusinessException(401, "invalid refresh token");
        }
        Claims c = parsed.getPayload();
        if (!"refresh".equals(c.get("type", String.class))) {
            AuditLog.failure(Actions.USER_REFRESH, null, "not a refresh token", "jti=" + c.getId());
            throw new BusinessException(401, "not a refresh token");
        }
        Long userId = Long.valueOf(c.getSubject());
        String oldJti = c.getId();
        String redisKey = "refresh:" + userId + ":" + oldJti;
        if (!Boolean.TRUE.equals(redis.hasKey(redisKey))) {
            AuditLog.failure(Actions.USER_REFRESH, userId, "revoked/unknown jti", "jti=" + oldJti);
            throw new BusinessException(401, "refresh token revoked");
        }
        redis.delete(redisKey);

        UserAccount a = accountRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(401, "user not found"));
        TokenResp resp = issueTokens(a, null, false);
        AuditLog.event(Actions.USER_REFRESH, userId, userId, "oldJti=" + oldJti);
        return resp;
    }

    public void logout(Long userId, String accessJti) {
        if (accessJti != null) {
            redis.opsForValue().set("bl:" + accessJti, "1",
                    Duration.ofSeconds(jwt.getAccessTtlSeconds()));
        }
        // revoke all refresh tokens for this user
        var keys = redis.keys("refresh:" + userId + ":*");
        int revokedRefresh = 0;
        if (keys != null && !keys.isEmpty()) {
            Long n = redis.delete(keys);
            revokedRefresh = n == null ? 0 : n.intValue();
        }
        AuditLog.event(Actions.USER_LOGOUT, userId,
                String.format("{blacklistedJti='%s', revokedRefreshCount=%d}",
                        accessJti, revokedRefresh));
    }

    private TokenResp issueTokens(UserAccount a, HttpServletRequest http, boolean recordLogin) {
        String accessJti = jwt.newJti();
        String refreshJti = jwt.newJti();
        String access = jwt.createAccessToken(a.getId(), a.getUsername(), a.getRole(), accessJti);
        String refresh = jwt.createRefreshToken(a.getId(), refreshJti);

        redis.opsForValue().set("refresh:" + a.getId() + ":" + refreshJti, "1",
                Duration.ofSeconds(jwt.getRefreshTtlSeconds()));

        if (recordLogin && http != null) {
            logAttempt(a.getId(), http, true, accessJti);
        }

        log.debug("tokens issued user={} accessJti={} refreshJti={}",
                a.getUsername(), accessJti, refreshJti);

        return new TokenResp(access, refresh, jwt.getAccessTtlSeconds(),
                new TokenResp.UserView(a.getId(), a.getUsername(), a.getEmail(), a.getRole()));
    }

    private void logAttempt(Long userId, HttpServletRequest http, boolean success, String jti) {
        UserLogin l = new UserLogin();
        l.setUserId(userId);
        l.setSuccess(success);
        l.setTokenId(jti);
        if (http != null) {
            l.setIp(clientIp(http));
            String ua = http.getHeader("User-Agent");
            l.setUserAgent(ua == null ? null : ua.substring(0, Math.min(ua.length(), 500)));
        }
        loginRepo.save(l);
    }

    private String clientIp(HttpServletRequest req) {
        String xf = req.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) return xf.split(",")[0].trim();
        return req.getRemoteAddr();
    }

    /** Mask the local-part of an email so audit logs don't leak the full address. */
    private String maskEmail(String email) {
        if (email == null) return null;
        int at = email.indexOf('@');
        if (at <= 1) return "***" + (at >= 0 ? email.substring(at) : "");
        return email.charAt(0) + "***" + email.substring(at);
    }
}
