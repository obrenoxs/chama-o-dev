package io.github.obrenoxs.chamaodev.shared.exception;

import org.springframework.http.HttpStatus;

import java.time.Instant;

public record ErrorResponse(Instant timestamp, int status, String code, String message, String path) {

    public static ErrorResponse of(HttpStatus status, String code, String message, String path) {
        return new ErrorResponse(Instant.now(), status.value(), code, message, path);
    }
}
