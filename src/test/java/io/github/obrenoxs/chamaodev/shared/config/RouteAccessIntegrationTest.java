package io.github.obrenoxs.chamaodev.shared.config;

import io.github.obrenoxs.chamaodev.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

class RouteAccessIntegrationTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    private record Route(HttpMethod method, String path, int status, String code) {
    }

    private MockHttpServletResponse call(HttpMethod method, String path) throws Exception {
        return mockMvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andReturn().getResponse();
    }

    @Test
    void rn05_publicRoutesAnswerWithoutLogin() throws Exception {
        List<Route> routes = List.of(
                new Route(HttpMethod.GET, "/api/tickets?difficulty=EASY", 200, null),
                new Route(HttpMethod.GET, "/api/tickets/987654321", 404, "TICKET_NOT_FOUND"),
                new Route(HttpMethod.GET, "/api/profiles/ninguem", 404, "USER_NOT_FOUND"),
                new Route(HttpMethod.POST, "/api/auth/refresh", 401, "INVALID_REFRESH_TOKEN"),
                new Route(HttpMethod.POST, "/api/auth/logout", 204, null),
                new Route(HttpMethod.GET, "/actuator/health", 200, null));

        for (Route route : routes) {
            MockHttpServletResponse response = call(route.method(), route.path());
            assertThat(response.getStatus()).as(route.method() + " " + route.path()).isEqualTo(route.status());
            if (route.code() != null) {
                assertThat(response.getContentAsString()).as(route.path()).contains("\"code\":\"" + route.code() + "\"");
            }
        }
    }

    @Test
    void rn05_everyRouteThatChangesOrReadsPersonalDataRequiresALogin() throws Exception {
        List<Route> routes = List.of(
                new Route(HttpMethod.GET, "/api/me", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.DELETE, "/api/me", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.GET, "/api/me/tickets", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.GET, "/api/me/tickets/available?difficulty=EASY", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.POST, "/api/me/tickets/1/start", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.POST, "/api/me/tickets/1/complete", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.PUT, "/api/me/tickets/1/solution", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.POST, "/api/me/tickets/1/ci/refresh", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.POST, "/api/admin/tickets", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.PATCH, "/api/admin/tickets/1/active", 401, "INVALID_TOKEN"),
                new Route(HttpMethod.GET, "/api/qualquer-coisa-nova", 401, "INVALID_TOKEN"));

        for (Route route : routes) {
            MockHttpServletResponse response = call(route.method(), route.path());
            assertThat(response.getStatus()).as(route.method() + " " + route.path()).isEqualTo(route.status());
            assertThat(response.getContentAsString()).as(route.path()).contains("\"code\":\"" + route.code() + "\"");
        }
    }

    @Test
    void rn01_thereIsNoOwnSignUpOrPasswordLogin() throws Exception {
        for (String path : new String[]{"/login", "/api/auth/login", "/api/auth/register", "/api/users", "/signup",
                "/register"}) {
            MockHttpServletResponse response = mockMvc.perform(request(HttpMethod.POST, path)
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .content("username=breno&password=fake-password&email=a@b.com"))
                    .andReturn().getResponse();

            assertThat(response.getStatus()).as(path).isGreaterThanOrEqualTo(400);
            assertThat(response.getCookie("JSESSIONID")).as(path).isNull();
            assertThat(response.getHeader("Set-Cookie")).as(path).isNull();
        }
    }

    @Test
    void rn01_theOnlyWayToLogInIsGitHub() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(request(HttpMethod.GET, "/oauth2/authorization/github"))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(302);
        assertThat(response.getRedirectedUrl()).startsWith("https://github.com/login/oauth/authorize");
    }
}
