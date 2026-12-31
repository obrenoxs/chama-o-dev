package io.github.obrenoxs.chamaodev.github.client;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.obrenoxs.chamaodev.LogCapture;
import io.github.obrenoxs.chamaodev.github.config.GitHubApiProperties;
import io.github.obrenoxs.chamaodev.github.config.GitHubClientConfig;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.dto.GitHubWorkflowRun;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitHubClientTest {

    private static final String REPOSITORY_JSON = """
            {
              "id": 1,
              "full_name": "aluno/meu-chamado",
              "private": false,
              "default_branch": "main",
              "is_template": false,
              "template_repository": {
                "full_name": "chamaodev-chamados/chamado-001-estorno-de-pedido",
                "private": false
              },
              "unknown_field": {"a": 1}
            }
            """;

    private static final String REPOSITORY_WITHOUT_TEMPLATE_JSON = """
            {
              "full_name": "chamaodev-chamados/chamado-001-estorno-de-pedido",
              "private": false,
              "default_branch": "main",
              "is_template": true
            }
            """;

    private static final String RUNS_JSON = """
            {
              "total_count": 1,
              "workflow_runs": [
                {"id": 9, "status": "completed", "conclusion": "success", "head_branch": "main"}
              ]
            }
            """;

    private static final String NO_RUNS_JSON = """
            {"total_count": 0, "workflow_runs": []}
            """;

    private final GitHubRepositoryRef ref = new GitHubRepositoryRef("aluno", "meu-chamado");
    private final AtomicReference<URI> requestUri = new AtomicReference<>();
    private final AtomicReference<Headers> requestHeaders = new AtomicReference<>();

    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void getRepository_shouldReturnInfo_whenGitHubAnswers200() {
        stub(200, REPOSITORY_JSON);

        GitHubRepositoryInfo info = newClient(null, Duration.ofSeconds(2)).getRepository(ref);

        assertThat(info.fullName()).isEqualTo("aluno/meu-chamado");
        assertThat(info.isPrivate()).isFalse();
        assertThat(info.defaultBranch()).isEqualTo("main");
        assertThat(info.isTemplate()).isFalse();
        assertThat(info.templateFullName()).isEqualTo("chamaodev-chamados/chamado-001-estorno-de-pedido");
    }

    @Test
    void getRepository_shouldCallExpectedPathWithRequiredHeaders() {
        stub(200, REPOSITORY_JSON);

        newClient(null, Duration.ofSeconds(2)).getRepository(ref);

        assertThat(requestUri.get().toString()).isEqualTo("/repos/aluno/meu-chamado");
        assertThat(requestHeaders.get().getFirst("Accept")).isEqualTo("application/vnd.github+json");
        assertThat(requestHeaders.get().getFirst("X-GitHub-Api-Version")).isNotBlank();
        assertThat(requestHeaders.get().getFirst("User-Agent")).isNotBlank();
        assertThat(requestHeaders.get().getFirst("Authorization")).isNull();
    }

    @Test
    void getRepository_shouldSendBearerToken_whenTokenIsConfigured() {
        stub(200, REPOSITORY_JSON);

        newClient("fake-token-for-tests", Duration.ofSeconds(2)).getRepository(ref);

        assertThat(requestHeaders.get().getFirst("Authorization")).isEqualTo("Bearer fake-token-for-tests");
    }

    @Test
    void getRepository_shouldIgnoreTheLineBreakPastedAroundTheToken() {
        stub(200, REPOSITORY_JSON);

        newClient(" fake-token-for-tests\n", Duration.ofSeconds(2)).getRepository(ref);

        assertThat(requestHeaders.get().getFirst("Authorization")).isEqualTo("Bearer fake-token-for-tests");
    }

    @Test
    void getRepository_shouldReturnNullTemplate_whenResponseHasNoTemplateRepository() {
        stub(200, REPOSITORY_WITHOUT_TEMPLATE_JSON);

        GitHubRepositoryInfo info = newClient(null, Duration.ofSeconds(2)).getRepository(ref);

        assertThat(info.templateFullName()).isNull();
        assertThat(info.isTemplate()).isTrue();
    }

    @Test
    void getRepository_shouldThrowRepositoryNotFound_when404() {
        stub(404, "{\"message\": \"Not Found\"}");

        assertThatThrownBy(() -> newClient(null, Duration.ofSeconds(2)).getRepository(ref))
                .isInstanceOf(RepositoryNotFoundException.class);
    }

    @Test
    void getRepository_shouldNotFollowRedirect_andThrowRepositoryNotFound() {
        stub(301, "", "Location", "http://127.0.0.1:1/somewhere-else");

        assertThatThrownBy(() -> newClient(null, Duration.ofSeconds(2)).getRepository(ref))
                .isInstanceOf(RepositoryNotFoundException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 429})
    void getRepository_shouldThrowUnavailable_whenRateLimitIsExhausted(int status) {
        stub(status, "{\"message\": \"rate limit exceeded\"}", "X-RateLimit-Remaining", "0");

        assertThatThrownBy(() -> newClient(null, Duration.ofSeconds(2)).getRepository(ref))
                .isInstanceOf(GitHubUnavailableException.class)
                .hasMessageContaining("rate limit");
    }

    @Test
    void getRepository_shouldThrowUnavailable_when403WithoutRateLimitHeader() {
        stub(403, "{\"message\": \"forbidden\"}");

        assertThatThrownBy(() -> newClient(null, Duration.ofSeconds(2)).getRepository(ref))
                .isInstanceOf(GitHubUnavailableException.class)
                .hasMessageContaining("refused");
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 422, 500, 502, 503})
    void getRepository_shouldThrowUnavailable_onUnexpectedStatus(int status) {
        stub(status, "{\"message\": \"error\"}");

        assertThatThrownBy(() -> newClient(null, Duration.ofSeconds(2)).getRepository(ref))
                .isInstanceOf(GitHubUnavailableException.class);
    }

    @Test
    void getRepository_shouldLogTheRejectedTokenWithoutPrintingTheTokenOrTheResponseBody() {
        stub(401, "{\"message\": \"Bad credentials fake-body-secret\"}");

        try (LogCapture logs = LogCapture.start()) {
            assertThatThrownBy(() -> newClient("fake-token-for-tests", Duration.ofSeconds(2)).getRepository(ref))
                    .isInstanceOf(GitHubUnavailableException.class);

            String text = logs.text();
            assertThat(text).contains("GitHub rejected the configured API token (status 401)");
            assertThat(text).doesNotContain("fake-token-for-tests").doesNotContain("Bearer")
                    .doesNotContain("fake-body-secret").doesNotContain("Bad credentials");
        }
    }

    @Test
    void getRepository_shouldThrowUnavailableWithCause_whenReadTimesOut() {
        stubSlow(1000);

        assertThatThrownBy(() -> newClient(null, Duration.ofMillis(200)).getRepository(ref))
                .isInstanceOf(GitHubUnavailableException.class)
                .hasCauseInstanceOf(Exception.class);
    }

    @Test
    void getRepository_shouldThrowUnavailableWithCause_whenConnectionFails() {
        GitHubClient client = newClient(null, Duration.ofSeconds(2));
        server.stop(0);

        assertThatThrownBy(() -> client.getRepository(ref))
                .isInstanceOf(GitHubUnavailableException.class)
                .hasCauseInstanceOf(Exception.class);
    }

    @Test
    void getLatestCompletedRun_shouldReturnRun_whenThereIsOne() {
        stub(200, RUNS_JSON);

        Optional<GitHubWorkflowRun> run = newClient(null, Duration.ofSeconds(2))
                .getLatestCompletedRun(ref, "main");

        assertThat(run).isPresent();
        assertThat(run.get().status()).isEqualTo("completed");
        assertThat(run.get().conclusion()).isEqualTo("success");
    }

    @Test
    void getLatestCompletedRun_shouldCallExpectedUrl() {
        stub(200, RUNS_JSON);

        newClient(null, Duration.ofSeconds(2)).getLatestCompletedRun(ref, "main");

        assertThat(requestUri.get().toString()).isEqualTo(
                "/repos/aluno/meu-chamado/actions/workflows/ci.yml/runs?branch=main&status=completed&per_page=1");
    }

    @Test
    void getLatestCompletedRun_shouldSendBranchWithSlashIntact() {
        stub(200, RUNS_JSON);

        newClient(null, Duration.ofSeconds(2)).getLatestCompletedRun(ref, "feature/x");

        assertThat(requestUri.get().getQuery()).contains("branch=feature/x");
    }

    @Test
    void getLatestCompletedRun_shouldNotLetBranchInjectQueryParameters() {
        stub(200, RUNS_JSON);

        newClient(null, Duration.ofSeconds(2)).getLatestCompletedRun(ref, "main&per_page=100");

        assertThat(requestUri.get().getRawQuery().split("&")).hasSize(3);
    }

    @Test
    void getLatestCompletedRun_shouldReturnEmpty_whenThereAreNoRuns() {
        stub(200, NO_RUNS_JSON);

        assertThat(newClient(null, Duration.ofSeconds(2)).getLatestCompletedRun(ref, "main")).isEmpty();
    }

    @Test
    void getLatestCompletedRun_shouldReturnEmpty_whenWorkflowDoesNotExist() {
        stub(404, "{\"message\": \"Not Found\"}");

        assertThat(newClient(null, Duration.ofSeconds(2)).getLatestCompletedRun(ref, "main")).isEmpty();
    }

    @Test
    void getLatestCompletedRun_shouldThrowUnavailable_when500() {
        stub(500, "{\"message\": \"error\"}");

        assertThatThrownBy(() -> newClient(null, Duration.ofSeconds(2)).getLatestCompletedRun(ref, "main"))
                .isInstanceOf(GitHubUnavailableException.class);
    }

    private GitHubClient newClient(String token, Duration readTimeout) {
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        GitHubApiProperties properties =
                new GitHubApiProperties(baseUrl, token, Duration.ofSeconds(1), readTimeout, "ci.yml");
        return new GitHubClient(new GitHubClientConfig().gitHubRestClient(properties), properties);
    }

    private void stub(int status, String body, String... responseHeaders) {
        server.createContext("/", exchange -> {
            record(exchange);
            for (int i = 0; i < responseHeaders.length; i += 2) {
                exchange.getResponseHeaders().add(responseHeaders[i], responseHeaders[i + 1]);
            }
            reply(exchange, status, body);
        });
    }

    private void stubSlow(long millis) {
        server.createContext("/", exchange -> {
            record(exchange);
            try {
                Thread.sleep(millis);
                reply(exchange, 200, REPOSITORY_JSON);
            } catch (IOException | InterruptedException ignored) {
                exchange.close();
            }
        });
    }

    private void record(HttpExchange exchange) {
        requestUri.set(exchange.getRequestURI());
        requestHeaders.set(exchange.getRequestHeaders());
    }

    private void reply(HttpExchange exchange, int status, String body) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
        exchange.close();
    }
}