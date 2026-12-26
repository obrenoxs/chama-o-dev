package io.github.obrenoxs.chamaodev.github.dto;

import io.github.obrenoxs.chamaodev.github.exception.InvalidRepositoryUrlException;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record GitHubRepositoryRef(String owner, String repo) {

    private static final Pattern URL_PATTERN = Pattern.compile(
            "https://github\\.com/([A-Za-z0-9-]{1,39})/([A-Za-z0-9._-]{1,100})/?",
            Pattern.CASE_INSENSITIVE);

    private static final String GIT_SUFFIX = ".git";

    public static GitHubRepositoryRef parse(String url) {
        if (url == null || url.isBlank()) {
            throw new InvalidRepositoryUrlException("O link do repositório não pode estar vazio");
        }

        Matcher matcher = URL_PATTERN.matcher(url.strip());
        if (!matcher.matches()) {
            throw new InvalidRepositoryUrlException("O link deve ter o formato https://github.com/<dono>/<repo>");
        }

        String owner = matcher.group(1);
        String repo = matcher.group(2);

        if (repo.toLowerCase(Locale.ROOT).endsWith(GIT_SUFFIX)) {
            repo = repo.substring(0, repo.length() - GIT_SUFFIX.length());
        }

        if (repo.isEmpty() || repo.equals(".") || repo.equals("..")) {
            throw new InvalidRepositoryUrlException("O nome do repositório é inválido");
        }

        return new GitHubRepositoryRef(owner, repo);
    }
}