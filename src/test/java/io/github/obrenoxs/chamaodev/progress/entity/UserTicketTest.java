package io.github.obrenoxs.chamaodev.progress.entity;

import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTicketTest {

    private static final String URL = "https://github.com/breno/solucao";
    private static final Instant START = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant LATER = Instant.parse("2026-01-01T12:00:00Z");
    private static final Instant EVEN_LATER = Instant.parse("2026-01-02T09:00:00Z");

    private final User user = new User(1L, "breno", "Breno", null);
    private final Ticket ticket = new Ticket(1L, "Estorno", "desc", TicketType.BUG, Difficulty.EASY,
            "https://github.com/exemplo/chamado-1", true);

    @Test
    void start_shouldCreateAnInProgressRecordWithoutCompletionData() {
        UserTicket userTicket = UserTicket.start(user, ticket, START);

        assertThat(userTicket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(userTicket.getStartedAt()).isEqualTo(START);
        assertThat(userTicket.getUser()).isSameAs(user);
        assertThat(userTicket.getTicket()).isSameAs(ticket);
        assertThat(userTicket.getCompletedAt()).isNull();
        assertThat(userTicket.getSolutionUrl()).isNull();
        assertThat(userTicket.getCiStatus()).isNull();
        assertThat(userTicket.getCiCheckedAt()).isNull();
    }

    @Test
    void start_shouldRejectNullArguments() {
        assertThatThrownBy(() -> UserTicket.start(null, ticket, START)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UserTicket.start(user, null, START)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UserTicket.start(user, ticket, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void complete_shouldFillAllCompletionFields() {
        UserTicket userTicket = UserTicket.start(user, ticket, START);

        userTicket.complete(URL, CiStatus.PASSING, LATER);

        assertThat(userTicket.getStatus()).isEqualTo(TicketStatus.COMPLETED);
        assertThat(userTicket.getSolutionUrl()).isEqualTo(URL);
        assertThat(userTicket.getCompletedAt()).isEqualTo(LATER);
        assertThat(userTicket.getCiStatus()).isEqualTo(CiStatus.PASSING);
        assertThat(userTicket.getCiCheckedAt()).isEqualTo(LATER);
        assertThat(userTicket.getStartedAt()).isEqualTo(START);
    }

    @Test
    void complete_shouldAcceptUnavailableCiAndCompletionAtTheExactStartInstant() {
        UserTicket userTicket = UserTicket.start(user, ticket, START);

        userTicket.complete(URL, CiStatus.UNAVAILABLE, START);

        assertThat(userTicket.getCiStatus()).isEqualTo(CiStatus.UNAVAILABLE);
        assertThat(userTicket.getCompletedAt()).isEqualTo(START);
    }

    @Test
    void complete_shouldRejectCompletingTwice() {
        UserTicket userTicket = completed();

        assertThatThrownBy(() -> userTicket.complete(URL, CiStatus.PASSING, EVEN_LATER))
                .isInstanceOf(IllegalStateException.class);
        assertThat(userTicket.getCompletedAt()).isEqualTo(LATER);
    }

    @Test
    void complete_shouldRejectATimeBeforeTheStart() {
        UserTicket userTicket = UserTicket.start(user, ticket, START);

        assertThatThrownBy(() -> userTicket.complete(URL, CiStatus.PASSING, START.minusSeconds(1)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(userTicket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void complete_shouldRejectNullOrBlankLinkWithoutChangingState(String url) {
        UserTicket userTicket = UserTicket.start(user, ticket, START);

        assertThatThrownBy(() -> userTicket.complete(url, CiStatus.PASSING, LATER))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(userTicket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(userTicket.getSolutionUrl()).isNull();
    }

    @Test
    void complete_shouldRejectNullCiOrTime() {
        UserTicket userTicket = UserTicket.start(user, ticket, START);

        assertThatThrownBy(() -> userTicket.complete(URL, null, LATER)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> userTicket.complete(URL, CiStatus.PASSING, null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(userTicket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void updateSolution_shouldReplaceTheLinkAndRefreshCompletionAndCiTimes() {
        UserTicket userTicket = completed();

        userTicket.updateSolution("https://github.com/breno/outra-solucao", CiStatus.FAILING, EVEN_LATER);

        assertThat(userTicket.getSolutionUrl()).isEqualTo("https://github.com/breno/outra-solucao");
        assertThat(userTicket.getCompletedAt()).isEqualTo(EVEN_LATER);
        assertThat(userTicket.getCiCheckedAt()).isEqualTo(EVEN_LATER);
        assertThat(userTicket.getCiStatus()).isEqualTo(CiStatus.FAILING);
        assertThat(userTicket.getStartedAt()).isEqualTo(START);
        assertThat(userTicket.getStatus()).isEqualTo(TicketStatus.COMPLETED);
    }

    @Test
    void updateSolution_shouldRejectInProgressRecords() {
        UserTicket userTicket = UserTicket.start(user, ticket, START);

        assertThatThrownBy(() -> userTicket.updateSolution(URL, CiStatus.PASSING, LATER))
                .isInstanceOf(IllegalStateException.class);
        assertThat(userTicket.getSolutionUrl()).isNull();
    }

    @Test
    void updateSolution_shouldRejectTimeBeforeTheStartAndBlankLink() {
        UserTicket userTicket = completed();

        assertThatThrownBy(() -> userTicket.updateSolution(URL, CiStatus.PASSING, START.minusSeconds(1)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> userTicket.updateSolution(" ", CiStatus.PASSING, EVEN_LATER))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(userTicket.getCompletedAt()).isEqualTo(LATER);
        assertThat(userTicket.getSolutionUrl()).isEqualTo(URL);
    }

    @Test
    void updateCi_shouldChangeOnlyTheCiFields() {
        UserTicket userTicket = completed();

        userTicket.updateCi(CiStatus.FAILING, EVEN_LATER);

        assertThat(userTicket.getCiStatus()).isEqualTo(CiStatus.FAILING);
        assertThat(userTicket.getCiCheckedAt()).isEqualTo(EVEN_LATER);
        assertThat(userTicket.getCompletedAt()).isEqualTo(LATER);
        assertThat(userTicket.getSolutionUrl()).isEqualTo(URL);
    }

    @Test
    void updateCi_shouldRejectInProgressRecordsAndNullArguments() {
        UserTicket inProgress = UserTicket.start(user, ticket, START);
        UserTicket completed = completed();

        assertThatThrownBy(() -> inProgress.updateCi(CiStatus.PASSING, LATER)).isInstanceOf(IllegalStateException.class);
        assertThat(inProgress.getCiStatus()).isNull();
        assertThatThrownBy(() -> completed.updateCi(null, EVEN_LATER)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> completed.updateCi(CiStatus.PASSING, null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(completed.getCiStatus()).isEqualTo(CiStatus.PASSING);
    }

    private UserTicket completed() {
        UserTicket userTicket = UserTicket.start(user, ticket, START);
        userTicket.complete(URL, CiStatus.PASSING, LATER);
        return userTicket;
    }
}
