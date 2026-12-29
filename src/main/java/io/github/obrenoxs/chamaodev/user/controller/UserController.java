package io.github.obrenoxs.chamaodev.user.controller;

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

@RestController
@RequestMapping("/api/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return userService.findById(user.id());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser user,
                       @Valid @RequestBody DeleteAccountRequest request) {
        userService.delete(user.id(), request.confirmUsername());
    }
}
