package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.repository.UserTicketRepository;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.user.entity.User;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class UserTicketWriter {

    private final UserTicketRepository repository;
    private final EntityManager entityManager;

    public UserTicketWriter(UserTicketRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Transactional
    public UserTicket start(User user, Long ticketId, Instant now) {
        Ticket ticket = entityManager.getReference(Ticket.class, ticketId);
        return repository.saveAndFlush(UserTicket.start(user, ticket, now));
    }
}
