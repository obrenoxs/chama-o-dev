package io.github.obrenoxs.chamaodev.github.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;

@Component
public class GitHubClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubClient.class);
    private static final String RATE_LIMIT_REMAINING = "X-RateLimit-Remaining";

    private final RestClient restClient;

    public GitHubClient(RestClient gitHubRestClient) {
        this.restClient = gitHubRestClient;
    }

    public GitHubRepositoryInfo getRepository(GitHubRepositoryRef ref) {
        try {
            RepositoryResponse body = restClient.get()
                    .uri("/repos/{owner}/{repo}", ref.owner(), ref.repo())
                    .retrieve()
                    .onStatus(
                            status -> status.isError() || status.is3xxRedirection(),
                            (request, response) -> {
                                throw toException(ref, response);
                            })
                    .body(RepositoryResponse.class);

            if (body == null) {
                throw new GitHubUnavailableException("GitHub returned an empty response");
            }
            return toInfo(body);
        } catch (ResourceAccessException e) {
            throw new GitHubUnavailableException("Could not reach GitHub", e);
        }
    }

    private RuntimeException toException(GitHubRepositoryRef ref, ClientHttpResponse response)
            throws IOException {
        HttpStatusCode status = response.getStatusCode();
        int code = status.value();

        if (code == 404 || status.is3xxRedirection()) {
            return new RepositoryNotFoundException(
                    "Repository not found or moved: " + ref.owner() + "/" + ref.repo());
        }
        if (code == 403 || code == 429) {
            String remaining = response.getHeaders().getFirst(RATE_LIMIT_REMAINING);
            if ("0".equals(remaining)) {
                return new GitHubUnavailableException("GitHub rate limit exhausted");
            }
            return new GitHubUnavailableException("GitHub refused the request (status " + code + ")");
        }
        if (code == 401) {
            log.error("GitHub rejected the configured API token (status 401)");
        }
        return new GitHubUnavailableException("Unexpected GitHub response (status " + code + ")");
    }

    private GitHubRepositoryInfo toInfo(RepositoryResponse body) {
        String template = body.templateRepository() == null
                ? null
                : body.templateRepository().fullName();
        return new GitHubRepositoryInfo(
                body.fullName(), body.isPrivate(), body.defaultBranch(), template, body.isTemplate());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RepositoryResponse(
            @JsonProperty("full_name") String fullName,
            @JsonProperty("private") boolean isPrivate,
            @JsonProperty("default_branch") String defaultBranch,
            @JsonProperty("is_template") boolean isTemplate,
            @JsonProperty("template_repository") TemplateResponse templateRepository) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TemplateResponse(@JsonProperty("full_name") String fullName) {
    }
}