package io.github.obrenoxs.chamaodev.authentication.controller;

import io.github.obrenoxs.chamaodev.shared.config.ApiErrors;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.github.obrenoxs.chamaodev.authentication.config.AppSecurityProperties;
import io.github.obrenoxs.chamaodev.authentication.dto.RefreshResponse;
import io.github.obrenoxs.chamaodev.authentication.service.JwtService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenCookies;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.Rotation;
import io.github.obrenoxs.chamaodev.authentication.service.RoleResolver;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static io.github.obrenoxs.chamaodev.shared.config.ApiErrorCode.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Renovação e encerramento de sessão. O login começa em /oauth2/authorization/github.")
public class AuthController {

    private final RefreshTokenService refreshTokenService;
    private final RefreshTokenCookies cookies;
    private final JwtService jwtService;
    private final AppSecurityProperties properties;
    private final RoleResolver roleResolver;

    public AuthController(RefreshTokenService refreshTokenService, RefreshTokenCookies cookies,
                          JwtService jwtService, AppSecurityProperties properties, RoleResolver roleResolver) {
        this.refreshTokenService = refreshTokenService;
        this.cookies = cookies;
        this.jwtService = jwtService;
        this.properties = properties;
        this.roleResolver = roleResolver;
    }

    @ApiErrors({INVALID_REFRESH_TOKEN})
    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponse> refresh(
            @CookieValue(name = RefreshTokenCookies.NAME, required = false) String refreshToken,
            HttpServletResponse response) {
        Rotation rotation = refreshTokenService.rotate(refreshToken).orElse(null);
        if (rotation == null) {
            response.addHeader(HttpHeaders.SET_COOKIE, cookies.clear().toString());
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                    "Sessão inválida ou expirada. Faça login novamente.");
        }

        String accessToken = jwtService.generateAccessToken(
                rotation.userId(), rotation.username(), roleResolver.rolesOf(rotation.userId()));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.create(rotation.token()).toString())
                .cacheControl(CacheControl.noStore())
                .body(new RefreshResponse(accessToken, properties.accessTokenTtl().toSeconds()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshTokenCookies.NAME, required = false) String refreshToken) {
        refreshTokenService.revoke(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
                .build();
    }
}
