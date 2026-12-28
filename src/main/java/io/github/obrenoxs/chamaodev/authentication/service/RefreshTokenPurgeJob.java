package io.github.obrenoxs.chamaodev.authentication.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RefreshTokenPurgeJob {

    private final RefreshTokenService refreshTokenService;

    public RefreshTokenPurgeJob(RefreshTokenService refreshTokenService) {
        this.refreshTokenService = refreshTokenService;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "UTC")
    public void purgeExpiredTokens() {
        refreshTokenService.purgeExpired();
    }
}
