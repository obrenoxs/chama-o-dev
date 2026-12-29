package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StoredDataIntegrationTest extends IntegrationTestBase {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void rn04_theUserTableKeepsOnlyPublicGitHubDataAndNoCredentials() {
        List<String> columns = jdbc.queryForList(
                "select column_name from information_schema.columns where table_name = 'app_user'", String.class);

        assertThat(columns).containsExactlyInAnyOrder("id", "github_id", "username", "name", "avatar_url",
                "created_at", "last_login_at");
        assertThat(columns).noneMatch(c -> c.contains("mail") || c.contains("password") || c.contains("token")
                || c.contains("secret"));
    }

    @Test
    void rn04_noTableOfTheSchemaStoresAGitHubTokenOrAnEmail() {
        List<String> suspicious = jdbc.queryForList("""
                select table_name || '.' || column_name from information_schema.columns
                where table_schema = 'public' and table_name <> 'flyway_schema_history'
                  and (column_name like '%mail%' or column_name like '%password%' or column_name like '%secret%'
                       or column_name like '%access_token%' or column_name like '%oauth%')
                """, String.class);

        assertThat(suspicious).isEmpty();
    }

    @Test
    void rn39_everyDateColumnStoresAnInstantWithTimeZone() {
        List<String> notUtcSafe = jdbc.queryForList("""
                select table_name || '.' || column_name || ':' || data_type from information_schema.columns
                where table_schema = 'public' and table_name <> 'flyway_schema_history'
                  and data_type like 'timestamp%' and data_type <> 'timestamp with time zone'
                """, String.class);
        Integer dateColumns = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where table_schema = 'public' and table_name <> 'flyway_schema_history'
                  and data_type = 'timestamp with time zone'
                """, Integer.class);

        assertThat(notUtcSafe).isEmpty();
        assertThat(dateColumns).isGreaterThanOrEqualTo(6);
    }
}
