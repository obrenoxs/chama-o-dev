package io.github.obrenoxs.chamaodev.authentication.service;

import io.github.obrenoxs.chamaodev.authentication.config.AppAdminProperties;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoleResolverTest {

    private final UserService userService = mock(UserService.class);

    @Test
    void rolesOf_shouldGiveMaintainerOnlyToGithubIdsInTheList() {
        RoleResolver resolver = new RoleResolver(userService, new AppAdminProperties(List.of(111L, 222L)));
        when(userService.requireUser(1L)).thenReturn(new User(222L, "a", "A", null));
        when(userService.requireUser(2L)).thenReturn(new User(333L, "b", "B", null));

        assertThat(resolver.rolesOf(1L)).containsExactly("MAINTAINER");
        assertThat(resolver.rolesOf(2L)).isEmpty();
    }

    @Test
    void rolesOf_shouldGiveNobodyMaintainerWhenTheListIsEmptyOrAbsent() {
        when(userService.requireUser(1L)).thenReturn(new User(222L, "a", "A", null));

        assertThat(new RoleResolver(userService, new AppAdminProperties(List.of())).rolesOf(1L)).isEmpty();
        assertThat(new RoleResolver(userService, new AppAdminProperties(null)).rolesOf(1L)).isEmpty();
    }

    @Test
    void rolesOf_shouldPropagateTheInvalidTokenWhenTheAccountIsGone() {
        RoleResolver resolver = new RoleResolver(userService, new AppAdminProperties(List.of(222L)));
        when(userService.requireUser(9L)).thenThrow(
                new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Token ausente ou inválido."));

        assertThatThrownBy(() -> resolver.rolesOf(9L)).isInstanceOf(BusinessException.class);
    }
}
