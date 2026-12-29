package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;

class CorsDisabledIntegrationTest extends IntegrationTestBase {

    private static final String ORIGIN = "https://app.exemplo.com";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldSendNoCorsHeaderByDefault() throws Exception {
        var headerNames = mockMvc.perform(get("/api/tickets?difficulty=EASY").header(HttpHeaders.ORIGIN, ORIGIN))
                .andReturn().getResponse().getHeaderNames();

        assertThat(headerNames).noneMatch(name -> name.toLowerCase().startsWith("access-control-"));
    }

    @Test
    void preflight_shouldNotBeApprovedByDefault() throws Exception {
        var response = mockMvc.perform(options("/api/me/tickets/1/complete")
                        .header(HttpHeaders.ORIGIN, ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization,Content-Type"))
                .andReturn().getResponse();

        assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isNull();
        assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS)).isNull();
        assertThat(response.getStatus()).isGreaterThanOrEqualTo(400);
    }
}
