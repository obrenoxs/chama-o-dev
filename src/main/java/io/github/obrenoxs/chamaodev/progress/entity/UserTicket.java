package io.github.obrenoxs.chamaodev.progress.entity;

import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.user.entity.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "user_ticket")
public class UserTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", updatable = false, nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", updatable = false, nullable = false)
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status;

    @Column(updatable = false, nullable = false)
    private Instant startedAt;

    private Instant completedAt;
    private String solutionUrl;

    @Enumerated(EnumType.STRING)
    private CiStatus ciStatus;

    private Instant ciCheckedAt;

    protected UserTicket() {
    }

    public static UserTicket start(User user, Ticket ticket, Instant now) {
        if (user == null || ticket == null || now == null) {
            throw new IllegalArgumentException("user, ticket and now are required");
        }
        UserTicket userTicket = new UserTicket();
        userTicket.user = user;
        userTicket.ticket = ticket;
        userTicket.status = TicketStatus.IN_PROGRESS;
        userTicket.startedAt = now;
        return userTicket;
    }

    public void complete(String solutionUrl, CiStatus ci, Instant now) {
        requireStatus(TicketStatus.IN_PROGRESS, "complete");
        requireCompletionData(solutionUrl, ci, now);
        this.status = TicketStatus.COMPLETED;
        this.solutionUrl = solutionUrl;
        this.completedAt = now;
        this.ciStatus = ci;
        this.ciCheckedAt = now;
    }

    public void updateSolution(String solutionUrl, CiStatus ci, Instant now) {
        requireStatus(TicketStatus.COMPLETED, "update the solution of");
        requireCompletionData(solutionUrl, ci, now);
        this.solutionUrl = solutionUrl;
        this.completedAt = now;
        this.ciStatus = ci;
        this.ciCheckedAt = now;
    }

    public void updateCi(CiStatus ci, Instant now) {
        requireStatus(TicketStatus.COMPLETED, "update the CI of");
        if (ci == null || now == null) {
            throw new IllegalArgumentException("ci and now are required");
        }
        this.ciStatus = ci;
        this.ciCheckedAt = now;
    }

    private void requireStatus(TicketStatus expected, String action) {
        if (status != expected) {
            throw new IllegalStateException("Cannot " + action + " a user ticket that is " + status);
        }
    }

    private void requireCompletionData(String solutionUrl, CiStatus ci, Instant now) {
        if (solutionUrl == null || solutionUrl.isBlank() || ci == null || now == null) {
            throw new IllegalArgumentException("solutionUrl, ci and now are required");
        }
        if (now.isBefore(startedAt)) {
            throw new IllegalStateException("A user ticket cannot be completed before it was started");
        }
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public User getUser() {
        return user;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public String getSolutionUrl() {
        return solutionUrl;
    }

    public CiStatus getCiStatus() {
        return ciStatus;
    }

    public Instant getCiCheckedAt() {
        return ciCheckedAt;
    }
}
