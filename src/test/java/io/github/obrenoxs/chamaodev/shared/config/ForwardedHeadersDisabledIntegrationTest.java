package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class ForwardedHeadersDisabledIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void withoutTheStrategy_shouldIgnoreProxyHeaders() throws Exception {
        String location = mockMvc.perform(get("/oauth2/authorization/github")
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "api.exemplo.com"))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);

        assertThat(location).doesNotContain("api.exemplo.com").contains("redirect_uri=http://");
    }
}
