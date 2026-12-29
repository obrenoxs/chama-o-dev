package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.user.dto.UserSummaryResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserLookupIntegrationTest extends IntegrationTestBase {

    private static final long GITHUB_ID_A = 9_830_001L;
    private static final long GITHUB_ID_B = 9_830_002L;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        jdbc.update("delete from app_user where github_id in (?, ?)", GITHUB_ID_A, GITHUB_ID_B);
    }

    @Test
    void findByUsername_shouldIgnoreCase() {
        userService.upsert(GITHUB_ID_A, "Obrenoxs-Test", "Breno", "https://avatar/1");

        UserSummaryResponse response = userService.findByUsername("obrenoxs-TEST");

        assertThat(response.username()).isEqualTo("Obrenoxs-Test");
        assertThat(response.name()).isEqualTo("Breno");
        assertThat(response.id()).isNotNull();
    }

    @Test
    void findByUsername_shouldAnswer404ForAnUnknownName() {
        assertThatThrownBy(() -> userService.findByUsername("ninguem-assim-9999"))
                .isInstanceOfSatisfying(BusinessException.class, ex -> assertThat(ex.getCode()).isEqualTo("USER_NOT_FOUND"));
    }

    @Test
    void findByUsername_shouldPickTheMostRecentLoginWhenTwoUsersShareTheName() {
        userService.upsert(GITHUB_ID_A, "nome-repetido", "Antigo dono", null);
        userService.upsert(GITHUB_ID_B, "nome-repetido", "Novo dono", null);
        setLastLogin(GITHUB_ID_A, "2026-01-01T10:00:00Z");
        setLastLogin(GITHUB_ID_B, "2026-02-01T10:00:00Z");

        assertThat(userService.findByUsername("nome-repetido").name()).isEqualTo("Novo dono");

        setLastLogin(GITHUB_ID_A, "2026-03-01T10:00:00Z");
        assertThat(userService.findByUsername("nome-repetido").name()).isEqualTo("Antigo dono");
    }

    @Test
    void login_shouldRenewLastLoginAndLetTheLatestLoginWinAfterAUsernameChange() {
        userService.upsert(GITHUB_ID_A, "dono-original", "A", null);
        setLastLogin(GITHUB_ID_A, "2026-01-01T10:00:00Z");
        userService.upsert(GITHUB_ID_B, "dono-original", "B", null);
        setLastLogin(GITHUB_ID_B, "2026-01-02T10:00:00Z");
        assertThat(userService.findByUsername("dono-original").name()).isEqualTo("B");

        userService.upsert(GITHUB_ID_A, "dono-original", "A", null);

        assertThat(userService.findByUsername("dono-original").name()).isEqualTo("A");
        Instant lastLogin = jdbc.queryForObject("select last_login_at from app_user where github_id = ?",
                java.sql.Timestamp.class, GITHUB_ID_A).toInstant();
        assertThat(lastLogin).isAfter(Instant.parse("2026-06-01T00:00:00Z"));
    }

    @Test
    void migration_shouldCreateTheCaseInsensitiveIndex() {
        Integer count = jdbc.queryForObject(
                "select count(*) from pg_indexes where indexname = 'idx_app_user_username_lower'", Integer.class);
        assertThat(count).isEqualTo(1);
    }

    @Test
    void findByUsername_shouldNeverExposeTheGithubId() {
        userService.upsert(GITHUB_ID_A, "sem-github-id", "A", null);

        assertThat(UserSummaryResponse.class.getRecordComponents())
                .extracting(c -> c.getName()).doesNotContain("githubId");
    }

    private void setLastLogin(long githubId, String instant) {
        jdbc.update("update app_user set last_login_at = ?::timestamptz where github_id = ?", instant, githubId);
    }
}
