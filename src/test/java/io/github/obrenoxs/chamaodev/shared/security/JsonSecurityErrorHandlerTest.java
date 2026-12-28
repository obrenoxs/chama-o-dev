package io.github.obrenoxs.chamaodev.shared.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class JsonSecurityErrorHandlerTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();
    private final JsonSecurityErrorHandler handler = new JsonSecurityErrorHandler(mapper);

    @Test
    void commence_shouldAnswerTokenExpiredWhenTheDecoderSaysSo() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.commence(request(), response,
                new InvalidBearerTokenException("An error occurred while attempting to decode the Jwt: Jwt expired at 2026-01-01T00:00:00Z"));

        JsonNode body = mapper.readTree(response.getContentAsString());
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(body.get("code").asString()).isEqualTo("TOKEN_EXPIRED");
        assertThat(body.get("status").asInt()).isEqualTo(401);
        assertThat(body.get("path").asString()).isEqualTo("/api/me");
        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
        assertThat(response.getContentType()).startsWith("application/json");
    }

    @Test
    void commence_shouldAnswerInvalidTokenWithoutLeakingTheReason() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.commence(request(), response, new InvalidBearerTokenException("Signed JWT rejected: Invalid signature"));

        JsonNode body = mapper.readTree(response.getContentAsString());
        assertThat(body.get("code").asString()).isEqualTo("INVALID_TOKEN");
        assertThat(response.getContentAsString()).doesNotContain("signature");
    }

    @Test
    void commence_shouldAnswerInvalidTokenWhenThereIsNoToken() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.commence(request(), response, new BadCredentialsException(null));

        assertThat(mapper.readTree(response.getContentAsString()).get("code").asString()).isEqualTo("INVALID_TOKEN");
    }

    @Test
    void handle_shouldAnswer403Forbidden() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(request(), response, new AccessDeniedException("denied"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(mapper.readTree(response.getContentAsString()).get("code").asString()).isEqualTo("FORBIDDEN");
    }

    private static MockHttpServletRequest request() {
        return new MockHttpServletRequest("GET", "/api/me");
    }
}
