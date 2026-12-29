package io.github.obrenoxs.chamaodev.shared.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.Environment;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

class ProdProfileConfigTest {

    private static final String[] REQUIRED = {
            "DB_URL=jdbc:postgresql://db.invalido:5432/teste",
            "DB_USER=usuario-falso",
            "DB_PASSWORD=senha-falsa-de-teste",
            "FRONTEND_REDIRECT_URL=https://app.exemplo.com/auth/callback",
            "GITHUB_CLIENT_ID=id-falso",
            "GITHUB_CLIENT_SECRET=segredo-falso",
            "JWT_SECRET=segredo-jwt-falso-de-teste-com-mais-de-32-bytes"
    };

    private void withProd(String[] extra, Consumer<Environment> check) {
        String[] all = new String[REQUIRED.length + extra.length + 1];
        System.arraycopy(REQUIRED, 0, all, 0, REQUIRED.length);
        System.arraycopy(extra, 0, all, REQUIRED.length, extra.length);
        all[all.length - 1] = "spring.profiles.active=prod";
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withPropertyValues(all)
                .run(context -> check.accept(context.getEnvironment()));
    }

    @Test
    void port_shouldComeFromThePortVariableOrFallBackTo8080() {
        withProd(new String[]{"PORT=9191"}, env -> assertThat(env.getProperty("server.port")).isEqualTo("9191"));
        withProd(new String[]{}, env -> assertThat(env.getProperty("server.port")).isEqualTo("8080"));
    }

    @Test
    void proxyHeaders_shouldBeHonoredBecauseTheHostTerminatesTls() {
        withProd(new String[]{}, env ->
                assertThat(env.getProperty("server.forward-headers-strategy")).isEqualTo("framework"));
    }

    @Test
    void database_shouldUseASmallPoolAndTheInjectedCredentials() {
        withProd(new String[]{}, env -> {
            assertThat(env.getProperty("spring.datasource.hikari.maximum-pool-size")).isEqualTo("5");
            assertThat(env.getProperty("spring.datasource.hikari.minimum-idle")).isEqualTo("1");
            assertThat(env.getProperty("spring.datasource.url")).isEqualTo("jdbc:postgresql://db.invalido:5432/teste");
        });
    }

    @Test
    void safetySwitches_shouldBeOnInProduction() {
        withProd(new String[]{}, env -> {
            assertThat(env.getProperty("spring.flyway.locations")).isEqualTo("classpath:db/migration");
            assertThat(env.getProperty("app.security.cookie-secure")).isEqualTo("true");
            assertThat(env.getProperty("app.docs.enabled")).isEqualTo("false");
            assertThat(env.getProperty("management.endpoint.health.show-details")).isEqualTo("never");
        });
    }

    @Test
    void database_shouldHaveNoDefaultValues() {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withPropertyValues("spring.profiles.active=prod")
                .run(context -> assertThat(
                        org.assertj.core.api.Assertions.catchThrowable(
                                () -> context.getEnvironment().getProperty("spring.datasource.url")))
                        .hasMessageContaining("DB_URL"));
    }
}
