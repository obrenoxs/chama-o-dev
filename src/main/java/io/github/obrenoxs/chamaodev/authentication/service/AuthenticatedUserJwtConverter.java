package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.shared.security.AuthenticatedUser;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class AuthenticatedUserJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final Set<String> KNOWN_ROLES = Set.of(RoleResolver.MAINTAINER);

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String username = jwt.getClaimAsString("username");
        if (username == null || username.isBlank()) {
            throw new InvalidBearerTokenException("Token without username");
        }
        Long userId;
        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new InvalidBearerTokenException("Token with invalid subject");
        }
        return UsernamePasswordAuthenticationToken.authenticated(
                new AuthenticatedUser(userId, username), jwt, authoritiesOf(jwt));
    }

    private static List<GrantedAuthority> authoritiesOf(Jwt jwt) {
        List<String> roles;
        try {
            roles = jwt.getClaimAsStringList(JwtService.ROLES_CLAIM);
        } catch (RuntimeException e) {
            throw new InvalidBearerTokenException("Token with invalid roles");
        }
        if (roles == null) {
            return List.of();
        }
        return roles.stream()
                .filter(KNOWN_ROLES::contains)
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
