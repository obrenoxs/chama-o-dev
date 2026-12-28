package io.github.obrenoxs.chamaodev.authentication.service;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RefreshTokenPurgeJobTest {

    private final RefreshTokenService service = mock(RefreshTokenService.class);
    private final RefreshTokenPurgeJob job = new RefreshTokenPurgeJob(service);

    @Test
    void purgeExpiredTokens_shouldDelegateToTheService() {
        job.purgeExpiredTokens();

        verify(service).purgeExpired();
    }

    @Test
    void purgeExpiredTokens_shouldRunDailyAtThreeAmUtc() throws NoSuchMethodException {
        Scheduled scheduled = RefreshTokenPurgeJob.class.getMethod("purgeExpiredTokens").getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.cron()).isEqualTo("0 0 3 * * *");
        assertThat(scheduled.zone()).isEqualTo("UTC");
    }
}
