package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@TestPropertySource(properties = "server.forward-headers-strategy=framework")
class ForwardedHeadersIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void login_shouldBuildAnHttpsRedirectUriBehindTheTlsProxy() throws Exception {
        String location = mockMvc.perform(get("/oauth2/authorization/github")
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "api.exemplo.com")
                        .header("X-Forwarded-Port", "443"))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);

        assertThat(location).contains("redirect_uri=https://api.exemplo.com/login/oauth2/code/github");
    }
}
