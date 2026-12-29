package io.github.obrenoxs.chamaodev.user.controller;

import io.github.obrenoxs.chamaodev.shared.config.ApiErrors;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.github.obrenoxs.chamaodev.shared.security.AuthenticatedUser;
import io.github.obrenoxs.chamaodev.user.dto.DeleteAccountRequest;
import io.github.obrenoxs.chamaodev.user.dto.UserResponse;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static io.github.obrenoxs.chamaodev.shared.config.ApiErrorCode.*;

@RestController
@RequestMapping("/api/me")
@Tag(name = "Conta", description = "Dados e exclusão da própria conta.")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @ApiErrors({USER_NOT_FOUND})
    @GetMapping
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return userService.findById(user.id());
    }

    @ApiErrors({USER_NOT_FOUND, ACCOUNT_DELETION_NOT_CONFIRMED, VALIDATION_ERROR})
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser user,
                       @Valid @RequestBody DeleteAccountRequest request) {
        userService.delete(user.id(), request.confirmUsername());
    }
}
