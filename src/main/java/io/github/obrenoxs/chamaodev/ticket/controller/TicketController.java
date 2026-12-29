package io.github.obrenoxs.chamaodev.ticket.controller;

import io.github.obrenoxs.chamaodev.shared.config.ApiErrors;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.ticket.service.TicketService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static io.github.obrenoxs.chamaodev.shared.config.ApiErrorCode.*;

@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Catálogo", description = "Chamados ativos, públicos.")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @ApiErrors({VALIDATION_ERROR})
    @GetMapping
    public ResponseEntity<PageResponse<TicketSummaryResponse>> list(
            @RequestParam Difficulty difficulty,
            @RequestParam(required = false)TicketType type,
            @PositiveOrZero @RequestParam(defaultValue = "0") int page,
            @Max(50) @Min(1) @RequestParam(defaultValue = "10") int size) {
        PageResponse<TicketSummaryResponse> pageTicket = ticketService.list(difficulty, type, page, size);
        return ResponseEntity.ok().body(pageTicket);
    }

    @ApiErrors({TICKET_NOT_FOUND, VALIDATION_ERROR})
    @GetMapping(value = "/{id}")
    public ResponseEntity<TicketDetailResponse> get(@PathVariable Long id) {
        TicketDetailResponse ticket = ticketService.get(id);
        return ResponseEntity.ok().body(ticket);
    }
}
