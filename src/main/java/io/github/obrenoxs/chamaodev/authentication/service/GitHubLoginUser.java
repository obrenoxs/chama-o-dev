package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.user.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GitHubLoginUser implements OAuth2User {

    private final User user;
    private final Map<String, Object> attributes;

    public GitHubLoginUser(User user, Map<String, Object> attributes) {
        this.user = user;
        // GitHub sends absent fields (email, company...) as null, which Map.copyOf refuses
        this.attributes = Collections.unmodifiableMap(new HashMap<>(attributes));
    }

    public User getUser() {
        return user;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public String getName() {
        return user.getUsername();
    }

    @Override
    public String toString() {
        return "GitHubLoginUser[username=" + user.getUsername() + "]";
    }
}
