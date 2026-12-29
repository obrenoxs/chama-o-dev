package io.github.obrenoxs.chamaodev.shared.config;

import com.jayway.jsonpath.JsonPath;
import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "app.docs.enabled=true")
class OpenApiEnabledIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    private String apiDocs() throws Exception {
        return mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void docs_shouldListPublicAndAuthenticatedRoutes() throws Exception {
        String json = apiDocs();

        Map<String, Object> paths = JsonPath.read(json, "$.paths");
        assertThat(paths).containsKeys("/api/tickets", "/api/tickets/{id}", "/api/me", "/api/me/tickets",
                "/api/me/tickets/available", "/api/me/tickets/{ticketId}/complete", "/api/profiles/{username}",
                "/api/auth/refresh", "/api/admin/tickets", "/api/admin/tickets/{id}/active");
    }

    @Test
    void docs_shouldDeclareTheBearerSchemeOnlyOnProtectedRoutes() throws Exception {
        String json = apiDocs();

        assertThat(JsonPath.<String>read(json, "$.components.securitySchemes.bearerAuth.scheme")).isEqualTo("bearer");
        assertThat(JsonPath.<String>read(json, "$.components.securitySchemes.bearerAuth.bearerFormat")).isEqualTo("JWT");
        assertThat(JsonPath.<Object>read(json, "$.paths['/api/me/tickets'].get.security")).isNotNull();
        assertThat(JsonPath.<Object>read(json, "$.paths['/api/admin/tickets'].post.security")).isNotNull();
        assertThatPathHasNoSecurity(json, "/api/tickets");
    }

    private static void assertThatPathHasNoSecurity(String json, String path) {
        Map<String, Object> get = JsonPath.read(json, "$.paths['" + path + "'].get");
        assertThat(get).doesNotContainKey("security");
    }

    @Test
    void docs_shouldDocumentEveryErrorCodeInTheSingleErrorFormat() throws Exception {
        String json = apiDocs();

        Map<String, Object> examples = JsonPath.read(json, "$.components.examples");
        for (ApiErrorCode code : ApiErrorCode.values()) {
            assertThat(examples).containsKey(code.name());
            assertThat(JsonPath.<String>read(json, "$.components.examples." + code.name() + ".value.code"))
                    .isEqualTo(code.name());
            assertThat(JsonPath.<Integer>read(json, "$.components.examples." + code.name() + ".value.status"))
                    .isEqualTo(code.status().value());
        }
        Map<String, Object> schema = JsonPath.read(json, "$.components.schemas.ApiError.properties");
        assertThat(schema).containsOnlyKeys("timestamp", "status", "code", "message", "path");
    }

    @Test
    void docs_shouldAttachTheErrorsOfEachRoute() throws Exception {
        String json = apiDocs();

        assertThat(errorsOf(json, "/api/me/tickets/{ticketId}/start", "post", "409")).containsKey("TICKET_ALREADY_STARTED");
        assertThat(errorsOf(json, "/api/me/tickets/{ticketId}/complete", "post", "422"))
                .containsKeys("INVALID_REPOSITORY_URL", "REPOSITORY_NOT_FOUND_OR_PRIVATE", "REPOSITORY_NOT_FROM_TEMPLATE");
        assertThat(errorsOf(json, "/api/me/tickets/{ticketId}/ci/refresh", "post", "429")).containsKey("CI_REFRESH_TOO_SOON");
        assertThat(errorsOf(json, "/api/me/tickets/{ticketId}/complete", "post", "401"))
                .containsKeys("INVALID_TOKEN", "TOKEN_EXPIRED");
        assertThat(errorsOf(json, "/api/me", "delete", "422")).containsKey("ACCOUNT_DELETION_NOT_CONFIRMED");
        assertThat(errorsOf(json, "/api/admin/tickets", "post", "403")).containsKey("FORBIDDEN");
        assertThat(errorsOf(json, "/api/admin/tickets", "post", "409")).containsKey("TICKET_ALREADY_EXISTS");
        assertThat(errorsOf(json, "/api/auth/refresh", "post", "401")).containsKey("INVALID_REFRESH_TOKEN");
        assertThat(errorsOf(json, "/api/profiles/{username}", "get", "404")).containsKey("USER_NOT_FOUND");
    }

    private static Map<String, Object> errorsOf(String json, String path, String method, String status) {
        return JsonPath.read(json, "$.paths['" + path + "']." + method + ".responses['" + status
                + "'].content['application/json'].examples");
    }

    @Test
    void swaggerUi_shouldBeServed() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void docs_shouldOnlyOpenReadAccessAndLeaveBusinessRoutesProtected() throws Exception {
        assertThat(mockMvc.perform(post("/v3/api-docs")).andReturn().getResponse().getStatus()).isGreaterThanOrEqualTo(400);
        assertThat(mockMvc.perform(delete("/swagger-ui/index.html")).andReturn().getResponse().getStatus())
                .isGreaterThanOrEqualTo(400);
        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/tickets")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/env")).andExpect(status().is4xxClientError());
    }
}
