package io.github.obrenoxs.chamaodev.github.exception;

public class GitHubUnavailableException extends RuntimeException {

    public GitHubUnavailableException(String message) {
        super(message);
    }

    public GitHubUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}