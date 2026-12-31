package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Behind the front-end proxy the host of the request is not the address the browser uses, so
 * production fixes the OAuth redirect_uri with an environment variable (docs/08, section 9).
 */
@TestPropertySource(properties = "server.forward-headers-strategy=framework")
@ContextConfiguration(initializers = FixedRedirectUriIntegrationTest.ProductionVariable.class)
class FixedRedirectUriIntegrationTest extends IntegrationTestBase {

    private static final String REDIRECT_URI = "https://front.exemplo.com/login/oauth2/code/github";

    static class ProductionVariable implements ApplicationContextInitializer<ConfigurableApplicationContext> {

        @Override
        public void initialize(ConfigurableApplicationContext context) {
            // Same kind of source as a real environment variable, so the name is what is tested
            context.getEnvironment().getPropertySources().addAfter(
                    StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME,
                    new SystemEnvironmentPropertySource("test-" + StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                            Map.of("SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_REDIRECTURI", REDIRECT_URI)));
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void login_shouldUseTheFixedRedirectUri_whateverHostTheRequestClaims() throws Exception {
        String location = mockMvc.perform(get("/oauth2/authorization/github")
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "atacante.exemplo.com"))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);

        assertThat(location)
                .contains("redirect_uri=" + REDIRECT_URI)
                .doesNotContain("atacante");
    }
}
