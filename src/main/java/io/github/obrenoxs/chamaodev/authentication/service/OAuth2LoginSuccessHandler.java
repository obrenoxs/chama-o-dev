package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.authentication.config.AppFrontendProperties;
import io.github.obrenoxs.chamaodev.authentication.service.RefreshTokenService.IssuedToken;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final RefreshTokenService refreshTokenService;
    private final RefreshTokenCookies cookies;
    private final AppFrontendProperties frontend;

    public OAuth2LoginSuccessHandler(RefreshTokenService refreshTokenService, RefreshTokenCookies cookies,
                                     AppFrontendProperties frontend) {
        this.refreshTokenService = refreshTokenService;
        this.cookies = cookies;
        this.frontend = frontend;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        if (!(authentication.getPrincipal() instanceof GitHubLoginUser loginUser)) {
            throw new AuthenticationServiceException("Unexpected principal after GitHub login");
        }

        IssuedToken issued = refreshTokenService.issue(loginUser.getUser());
        response.addHeader(HttpHeaders.SET_COOKIE, cookies.create(issued).toString());

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();

        response.sendRedirect(frontend.redirectUrl());
    }
}
