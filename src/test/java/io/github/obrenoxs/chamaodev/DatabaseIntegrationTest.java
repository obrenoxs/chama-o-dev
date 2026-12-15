package io.github.obrenoxs.chamaodev;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

public class DatabaseIntegrationTest extends IntegrationTestBase {

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldConnectToPostgresAndLeaveNoPendingMigrations() {
        String version = jdbcTemplate.queryForObject("select version()", String.class);

        assertThat(version).contains("PostgreSQL");
        assertThat(flyway.info().pending()).isEmpty();
    }
}