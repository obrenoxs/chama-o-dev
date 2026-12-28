package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class GitHubOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private static final String INVALID_USER_INFO = "invalid_user_info";

    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
    private final UserService userService;

    @Autowired
    public GitHubOAuth2UserService(UserService userService) {
        this(new DefaultOAuth2UserService(), userService);
    }

    GitHubOAuth2UserService(OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate, UserService userService) {
        this.delegate = delegate;
        this.userService = userService;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User githubUser = delegate.loadUser(userRequest);
        Map<String, Object> attributes = githubUser.getAttributes();

        if (!(attributes.get("id") instanceof Number id) || !(attributes.get("login") instanceof String login)
                || login.isBlank()) {
            throw new OAuth2AuthenticationException(new OAuth2Error(INVALID_USER_INFO));
        }

        User user = userService.upsert(id.longValue(), login, asString(attributes.get("name")),
                asString(attributes.get("avatar_url")));
        return new GitHubLoginUser(user, attributes);
    }

    private static String asString(Object value) {
        return value instanceof String text ? text : null;
    }
}
