package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GitHubOAuth2UserServiceTest {

    @SuppressWarnings("unchecked")
    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate = mock(OAuth2UserService.class);
    private final UserService userService = mock(UserService.class);
    private final OAuth2UserRequest request = mock(OAuth2UserRequest.class);
    private final GitHubOAuth2UserService service = new GitHubOAuth2UserService(delegate, userService);

    @Test
    void loadUser_shouldUpsertTheUserFromGitHubAttributes() {
        User saved = new User(987L, "breno", "Breno", "https://avatar");
        when(delegate.loadUser(request)).thenReturn(githubUser(attributes(987, "breno", "Breno", "https://avatar")));
        when(userService.upsert(987L, "breno", "Breno", "https://avatar")).thenReturn(saved);

        OAuth2User result = service.loadUser(request);

        assertThat(result).isInstanceOf(GitHubLoginUser.class);
        assertThat(((GitHubLoginUser) result).getUser()).isSameAs(saved);
        assertThat(result.getName()).isEqualTo("breno");
        assertThat(result.getAuthorities()).isEmpty();
    }

    @Test
    void loadUser_shouldAcceptIdsBiggerThanInteger() {
        when(delegate.loadUser(request)).thenReturn(githubUser(attributes(5_000_000_000L, "breno", null, null)));
        when(userService.upsert(5_000_000_000L, "breno", null, null)).thenReturn(new User(5_000_000_000L, "breno", null, null));

        assertThat(service.loadUser(request).getName()).isEqualTo("breno");
    }

    @Test
    void loadUser_shouldAcceptUsersWithoutNameOrAvatar() {
        when(delegate.loadUser(request)).thenReturn(githubUser(attributes(987, "breno", null, null)));
        when(userService.upsert(987L, "breno", null, null)).thenReturn(new User(987L, "breno", null, null));

        assertThat(service.loadUser(request)).isInstanceOf(GitHubLoginUser.class);
    }

    @Test
    void loadUser_shouldAcceptNullFieldsAsGitHubSendsThem() {
        Map<String, Object> attributes = attributes(987, "breno", null, null);
        attributes.put("name", null);
        attributes.put("email", null);
        attributes.put("company", null);
        when(delegate.loadUser(request)).thenReturn(githubUser(attributes));
        when(userService.upsert(987L, "breno", null, null)).thenReturn(new User(987L, "breno", null, null));

        OAuth2User result = service.loadUser(request);

        assertThat(result.getAttributes()).containsEntry("email", null);
        assertThatThrownBy(() -> result.getAttributes().put("login", "other"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void loadUser_shouldRejectResponseWithoutId() {
        Map<String, Object> attributes = attributes(987, "breno", "Breno", null);
        attributes.remove("id");
        attributes.put("node_id", "x");
        when(delegate.loadUser(request)).thenReturn(githubUser(attributes, "login"));

        assertThatThrownBy(() -> service.loadUser(request)).isInstanceOf(OAuth2AuthenticationException.class);
        verify(userService, never()).upsert(any(), any(), any(), any());
    }

    @Test
    void loadUser_shouldRejectBlankLogin() {
        when(delegate.loadUser(request)).thenReturn(githubUser(attributes(987, " ", "Breno", null)));

        assertThatThrownBy(() -> service.loadUser(request)).isInstanceOf(OAuth2AuthenticationException.class);
        verify(userService, never()).upsert(any(), any(), any(), any());
    }

    @Test
    void loginUser_shouldNotExposeAttributesInToString() {
        GitHubLoginUser user = new GitHubLoginUser(new User(1L, "breno", null, null), Map.of("id", 1, "email", "a@b.c"));

        assertThat(user.toString()).doesNotContain("a@b.c");
    }

    private static Map<String, Object> attributes(Number id, String login, String name, String avatar) {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", id);
        attributes.put("login", login);
        if (name != null) {
            attributes.put("name", name);
        }
        if (avatar != null) {
            attributes.put("avatar_url", avatar);
        }
        return attributes;
    }

    private static OAuth2User githubUser(Map<String, Object> attributes) {
        return githubUser(attributes, "login");
    }

    private static OAuth2User githubUser(Map<String, Object> attributes, String nameKey) {
        return new DefaultOAuth2User(List.of(), attributes, nameKey);
    }
}
