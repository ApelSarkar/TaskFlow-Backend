package com.taskmanager.scheduler;

import com.taskmanager.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenCleanupScheduler {

    private final RefreshTokenRepository refreshTokenRepository;

    /**
     * Runs every day at midnight.
     * Deletes expired and revoked refresh tokens to keep the DB clean.
     */
    @Scheduled(cron = "0 0 0 * * *")
    public void cleanupExpiredTokens() {
        int deleted = refreshTokenRepository.deleteExpiredAndRevoked(LocalDateTime.now());
        log.info("Token cleanup: deleted {} expired/revoked refresh tokens", deleted);
    }

    /**
     * Also run every hour for more responsive cleanup (optional).
     */
    @Scheduled(fixedRate = 3_600_000) // every 1 hour
    public void cleanupExpiredTokensHourly() {
        int deleted = refreshTokenRepository.deleteExpiredAndRevoked(LocalDateTime.now());
        if (deleted > 0) {
            log.info("Hourly token cleanup: deleted {} tokens", deleted);
        }
    }
}