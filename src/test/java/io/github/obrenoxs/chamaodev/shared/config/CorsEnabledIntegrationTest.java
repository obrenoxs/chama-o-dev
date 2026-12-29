package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "app.cors.allowed-origins=https://app.exemplo.com,http://localhost:5173")
class CorsEnabledIntegrationTest extends IntegrationTestBase {

    private static final String ALLOWED = "https://app.exemplo.com";

    @Autowired
    private MockMvc mockMvc;

    private MockHttpServletResponse preflight(String origin, String method, String headers) throws Exception {
        var request = options("/api/me/tickets/1/complete")
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method);
        if (headers != null) {
            request.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, headers);
        }
        return mockMvc.perform(request).andReturn().getResponse();
    }

    @Test
    void preflight_shouldBeAcceptedForTheConfiguredOriginWithTheExactOriginAndCredentials() throws Exception {
        for (String origin : new String[]{ALLOWED, "http://localhost:5173"}) {
            MockHttpServletResponse response = preflight(origin, "POST", "Authorization,Content-Type");

            assertThat(response.getStatus()).isEqualTo(200);
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isEqualTo(origin);
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS)).isEqualTo("true");
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS)).contains("POST");
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isNotEqualTo("*");
        }
    }

    @Test
    void preflight_shouldAllowEachDeclaredMethod() throws Exception {
        for (String method : new String[]{"GET", "POST", "PUT", "PATCH", "DELETE"}) {
            assertThat(preflight(ALLOWED, method, null).getStatus()).as(method).isEqualTo(200);
        }
    }

    @Test
    void preflight_shouldBeRefusedForOtherOriginsAndLookalikes() throws Exception {
        for (String origin : new String[]{"https://evil.com", "https://app.exemplo.com.evil.com",
                "http://app.exemplo.com", "https://app.exemplo.com:8443", "https://sub.app.exemplo.com", "null"}) {
            MockHttpServletResponse response = preflight(origin, "POST", "Authorization");

            assertThat(response.getStatus()).as(origin).isEqualTo(403);
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).as(origin).isNull();
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS)).as(origin).isNull();
        }
    }

    @Test
    void preflight_shouldRefuseMethodsAndHeadersThatWereNotDeclared() throws Exception {
        assertThat(preflight(ALLOWED, "TRACE", null).getStatus()).isEqualTo(403);
        assertThat(preflight(ALLOWED, "HEAD", null).getStatus()).isEqualTo(403);
        assertThat(preflight(ALLOWED, "POST", "X-Evil").getStatus()).isEqualTo(403);
        assertThat(preflight(ALLOWED, "POST", "Cookie").getStatus()).isEqualTo(403);
    }

    @Test
    void actualRequest_shouldEchoTheExactOriginAndNeverUseAWildcard() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(get("/api/tickets?difficulty=EASY").header(HttpHeaders.ORIGIN, ALLOWED))
                .andExpect(status().isOk()).andReturn().getResponse();

        assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isEqualTo(ALLOWED);
        assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS)).isEqualTo("true");
        assertThat(response.getHeaders(HttpHeaders.VARY)).contains(HttpHeaders.ORIGIN);
    }

    @Test
    void actualRequest_shouldBeRefusedForAnotherOrigin() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(get("/api/tickets?difficulty=EASY").header(HttpHeaders.ORIGIN, "https://evil.com"))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isNull();
    }

    @Test
    void routesShouldStayProtectedEvenFromAnAllowedOrigin() throws Exception {
        for (String path : new String[]{"/api/me", "/api/me/tickets", "/api/admin/tickets"}) {
            mockMvc.perform(get(path).header(HttpHeaders.ORIGIN, ALLOWED)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void corsShouldNotLeakToTheLoginChain() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(get("/actuator/health").header(HttpHeaders.ORIGIN, ALLOWED))
                .andReturn().getResponse();

        assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isNull();
    }
}
