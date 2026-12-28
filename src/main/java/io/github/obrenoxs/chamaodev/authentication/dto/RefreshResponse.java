package io.github.obrenoxs.chamaodev.authentication.dto;

public record RefreshResponse(String accessToken, long expiresIn) {

    @Override
    public String toString() {
        return "RefreshResponse[expiresIn=" + expiresIn + "]";
    }
}
