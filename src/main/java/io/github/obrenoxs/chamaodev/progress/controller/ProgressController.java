package io.github.obrenoxs.chamaodev.progress.controller;

import io.github.obrenoxs.chamaodev.shared.config.ApiErrors;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.github.obrenoxs.chamaodev.progress.dto.SolutionRequest;
import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.progress.service.ProgressService;
import io.github.obrenoxs.chamaodev.shared.security.AuthenticatedUser;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static io.github.obrenoxs.chamaodev.shared.config.ApiErrorCode.*;

@RestController
@RequestMapping("/api/me/tickets")
@Tag(name = "Progresso", description = "Chamados do usuário autenticado.")
@SecurityRequirement(name = "bearerAuth")
@ApiErrors({VALIDATION_ERROR})
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping("/available")
    public PageResponse<TicketSummaryResponse> available(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam Difficulty difficulty,
            @RequestParam(required = false) TicketType type,
            @PositiveOrZero @RequestParam(defaultValue = "0") int page,
            @Max(50) @Min(1) @RequestParam(defaultValue = "10") int size) {
        return progressService.listAvailable(user.id(), difficulty, type, page, size);
    }

    @GetMapping
    public List<UserTicketResponse> mine(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) TicketStatus status) {
        return progressService.listMine(user.id(), status);
    }

    @ApiErrors({TICKET_NOT_FOUND, TICKET_ALREADY_STARTED})
    @PostMapping("/{ticketId}/start")
    public ResponseEntity<UserTicketResponse> start(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long ticketId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(progressService.start(user.id(), ticketId));
    }

    @ApiErrors({TICKET_NOT_FOUND, TICKET_NOT_IN_PROGRESS, INVALID_REPOSITORY_URL, REPOSITORY_NOT_FOUND_OR_PRIVATE, GITHUB_UNAVAILABLE, REPOSITORY_NOT_FROM_TEMPLATE, TICKET_CONCURRENT_UPDATE})
    @PostMapping("/{ticketId}/complete")
    public UserTicketResponse complete(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long ticketId,
            @Valid @RequestBody SolutionRequest request) {
        return progressService.complete(user.id(), ticketId, request.solutionUrl());
    }

    @ApiErrors({TICKET_NOT_FOUND, TICKET_NOT_COMPLETED, INVALID_REPOSITORY_URL, REPOSITORY_NOT_FOUND_OR_PRIVATE, GITHUB_UNAVAILABLE, REPOSITORY_NOT_FROM_TEMPLATE, TICKET_CONCURRENT_UPDATE})
    @PutMapping("/{ticketId}/solution")
    public UserTicketResponse updateSolution(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long ticketId,
            @Valid @RequestBody SolutionRequest request) {
        return progressService.updateSolution(user.id(), ticketId, request.solutionUrl());
    }

    @ApiErrors({TICKET_NOT_FOUND, TICKET_NOT_COMPLETED, CI_REFRESH_TOO_SOON, TICKET_CONCURRENT_UPDATE})
    @PostMapping("/{ticketId}/ci/refresh")
    public UserTicketResponse refreshCi(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long ticketId) {
        return progressService.refreshCi(user.id(), ticketId);
    }
}
