package io.github.obrenoxs.chamaodev.ticket.controller;

import io.github.obrenoxs.chamaodev.ticket.dto.AdminTicketResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.ChangeTicketActiveRequest;
import io.github.obrenoxs.chamaodev.ticket.dto.CreateTicketRequest;
import io.github.obrenoxs.chamaodev.ticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/tickets")
public class AdminTicketController {

    private final TicketService ticketService;

    public AdminTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    public ResponseEntity<AdminTicketResponse> create(@Valid @RequestBody CreateTicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.create(request));
    }

    @PatchMapping("/{id}/active")
    public AdminTicketResponse changeActive(@PathVariable Long id,
                                            @Valid @RequestBody ChangeTicketActiveRequest request) {
        return ticketService.changeActive(id, request.active());
    }
}
