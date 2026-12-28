package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.entity.RefreshToken;
import io.github.obrenoxs.chamaodev.authentication.repository.RefreshTokenRepository;
import io.github.obrenoxs.chamaodev.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository repository;
    private final AppSecurityProperties properties;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repository, AppSecurityProperties properties, Clock clock) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public IssuedToken issue(User user) {
        return create(user, clock.instant());
    }

    @Transactional
    public Optional<Rotation> rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        Instant now = clock.instant();

        Optional<RefreshToken> found = repository.findByTokenHash(hash(rawToken));
        if (found.isEmpty()) {
            return Optional.empty();
        }

        RefreshToken token = found.get();
        User user = token.getUser();

        if (token.isRevoked()) {
            return reuseDetected(user.getId(), now);
        }
        if (token.isExpired(now)) {
            return Optional.empty();
        }
        if (repository.revokeIfActive(token.getId(), now) == 0) {
            return reuseDetected(user.getId(), now);
        }

        IssuedToken issued = create(user, now);
        return Optional.of(new Rotation(issued, user.getId(), user.getUsername()));
    }

    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        repository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> repository.revokeIfActive(token.getId(), clock.instant()));
    }

    @Transactional
    public int purgeExpired() {
        int deleted = repository.deleteExpired(clock.instant());
        log.info("Purged {} expired refresh tokens", deleted);
        return deleted;
    }

    private Optional<Rotation> reuseDetected(Long userId, Instant now) {
        int revoked = repository.revokeAllByUserId(userId, now);
        log.warn("Refresh token reuse detected for user {}; revoked {} active tokens", userId, revoked);
        return Optional.empty();
    }

    private IssuedToken create(User user, Instant now) {
        String rawToken = generateRawToken();
        Instant expiresAt = now.plus(properties.refreshTokenTtl());
        repository.save(new RefreshToken(user, hash(rawToken), expiresAt));
        return new IssuedToken(rawToken, expiresAt);
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    public record IssuedToken(String value, Instant expiresAt) {

        @Override
        public String toString() {
            return "IssuedToken[expiresAt=" + expiresAt + "]";
        }
    }

    public record Rotation(IssuedToken token, Long userId, String username) {
    }
}