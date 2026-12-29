package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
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

    @Transactional
    public UserTicket complete(Long userId, Long ticketId, String solutionUrl, CiStatus ci, Instant now) {
        UserTicket userTicket = load(userId, ticketId, TicketStatus.IN_PROGRESS);
        userTicket.complete(solutionUrl, ci, now);
        return repository.saveAndFlush(userTicket);
    }

    @Transactional
    public UserTicket updateSolution(Long userId, Long ticketId, String solutionUrl, CiStatus ci, Instant now) {
        UserTicket userTicket = load(userId, ticketId, TicketStatus.COMPLETED);
        userTicket.updateSolution(solutionUrl, ci, now);
        return repository.saveAndFlush(userTicket);
    }

    @Transactional
    public UserTicket refreshCi(Long userId, Long ticketId, CiStatus ci, Instant now) {
        UserTicket userTicket = load(userId, ticketId, TicketStatus.COMPLETED);
        userTicket.updateCi(ci, now);
        return repository.saveAndFlush(userTicket);
    }

    private UserTicket load(Long userId, Long ticketId, TicketStatus expected) {
        UserTicket userTicket = repository.findByUserIdAndTicketId(userId, ticketId)
                .orElseThrow(() -> new UserTicketStateChangedException("The user ticket no longer exists"));
        if (userTicket.getStatus() != expected) {
            throw new UserTicketStateChangedException("The user ticket is no longer " + expected);
        }
        return userTicket;
    }
}
