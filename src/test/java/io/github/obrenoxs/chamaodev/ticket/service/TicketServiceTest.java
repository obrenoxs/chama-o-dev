package io.github.obrenoxs.chamaodev.ticket.service;

import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.dto.AdminTicketResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.CreateTicketRequest;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.entity.Tag;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.ticket.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketWriter ticketWriter;

    @InjectMocks
    private TicketService ticketService;

    private Ticket ticket(Long id, TicketType type, Difficulty difficulty, String... tagNames) {
        Ticket ticket = new Ticket(id, "Titulo " + id, "Descricao " + id, type, difficulty,
                "https://github.com/exemplo/chamado-" + id, true);
        for (String name : tagNames) {
            ticket.getTags().add(new Tag(name));
        }
        return ticket;
    }

    @Test
    void shouldListWithoutTypeFilterWhenTypeIsNull() {
        Pageable pageable = PageRequest.of(0, 10);
        when(ticketRepository.findByActiveTrueAndDifficultyOrderById(Difficulty.EASY, pageable))
                .thenReturn(new PageImpl<>(List.of(ticket(1L, TicketType.BUG, Difficulty.EASY, "jpa")), pageable, 1));

        PageResponse<TicketSummaryResponse> response = ticketService.list(Difficulty.EASY, null, 0, 10);

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).id()).isEqualTo(1L);
        verify(ticketRepository, never()).findByActiveTrueAndDifficultyAndTypeOrderById(any(), any(), any());
    }

    @Test
    void shouldListWithTypeFilterWhenTypeIsInformed() {
        Pageable pageable = PageRequest.of(0, 10);
        when(ticketRepository.findByActiveTrueAndDifficultyAndTypeOrderById(Difficulty.HARD, TicketType.BUG, pageable))
                .thenReturn(new PageImpl<>(List.of(ticket(7L, TicketType.BUG, Difficulty.HARD)), pageable, 1));

        PageResponse<TicketSummaryResponse> response = ticketService.list(Difficulty.HARD, TicketType.BUG, 0, 10);

        assertThat(response.content()).extracting(TicketSummaryResponse::id).containsExactly(7L);
        verify(ticketRepository, never()).findByActiveTrueAndDifficultyOrderById(any(), any());
    }

    @Test
    void shouldBuildPageWithoutClientSortAndCopyPaginationData() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        Pageable pageable = PageRequest.of(2, 5);
        when(ticketRepository.findByActiveTrueAndDifficultyOrderById(any(), any()))
                .thenReturn(new PageImpl<>(List.of(ticket(11L, TicketType.BUG, Difficulty.EASY)), pageable, 11));

        PageResponse<TicketSummaryResponse> response = ticketService.list(Difficulty.EASY, null, 2, 5);

        verify(ticketRepository).findByActiveTrueAndDifficultyOrderById(any(), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(5);
        assertThat(captor.getValue().getSort().isSorted()).isFalse();
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.size()).isEqualTo(5);
        assertThat(response.totalElements()).isEqualTo(11);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void shouldReturnTagNamesInAlphabeticalOrder() {
        Pageable pageable = PageRequest.of(0, 10);
        when(ticketRepository.findByActiveTrueAndDifficultyOrderById(Difficulty.EASY, pageable))
                .thenReturn(new PageImpl<>(
                        List.of(ticket(1L, TicketType.BUG, Difficulty.EASY, "transacoes", "jpa", "testes-unitarios")),
                        pageable, 1));

        PageResponse<TicketSummaryResponse> response = ticketService.list(Difficulty.EASY, null, 0, 10);

        assertThat(response.content().get(0).tags()).containsExactly("jpa", "testes-unitarios", "transacoes");
    }

    @Test
    void shouldReturnDetailOfActiveTicket() {
        when(ticketRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(ticket(1L, TicketType.BUG, Difficulty.EASY, "jpa")));

        TicketDetailResponse detail = ticketService.get(1L);

        assertThat(detail.id()).isEqualTo(1L);
        assertThat(detail.title()).isEqualTo("Titulo 1");
        assertThat(detail.templateRepositoryUrl()).isEqualTo("https://github.com/exemplo/chamado-1");
        assertThat(detail.tags()).containsExactly("jpa");
    }

    @Test
    void shouldThrowNotFoundWhenTicketDoesNotExistOrIsInactive() {
        when(ticketRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.get(99L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND");
                });
    }

    @Test
    void getIncludingInactive_shouldReturnTheDetailEvenWhenTheTicketIsInactive() {
        Ticket inactive = new Ticket(7L, "Antigo", "desc", TicketType.BUG, Difficulty.EASY,
                "https://github.com/exemplo/chamado-7", false);
        when(ticketRepository.findById(7L)).thenReturn(Optional.of(inactive));

        TicketDetailResponse response = ticketService.getIncludingInactive(7L);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.templateRepositoryUrl()).isEqualTo("https://github.com/exemplo/chamado-7");
    }

    @Test
    void getIncludingInactive_shouldThrowNotFoundWhenTheTicketDoesNotExist() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getIncludingInactive(99L))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND");
                });
    }

    private static CreateTicketRequest createRequest() {
        return new CreateTicketRequest(500L, "Titulo", "Descricao", TicketType.BUG, Difficulty.EASY,
                "https://github.com/exemplo/template", List.of("jpa"));
    }

    private static AdminTicketResponse created() {
        return new AdminTicketResponse(500L, "Titulo", "Descricao", TicketType.BUG, Difficulty.EASY,
                "https://github.com/exemplo/template", List.of("jpa"), true, Instant.parse("2026-01-01T00:00:00Z"));
    }

    private static TicketWriteConflictException conflict(String constraint) {
        return new TicketWriteConflictException(new RuntimeException("violates constraint \"" + constraint + "\""));
    }

    @Test
    void create_shouldAnswer409WithoutWritingWhenTheIdAlreadyExists() {
        when(ticketRepository.existsById(500L)).thenReturn(true);

        assertThatThrownBy(() -> ticketService.create(createRequest()))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("TICKET_ALREADY_EXISTS");
                });
        verifyNoInteractions(ticketWriter);
    }

    @Test
    void create_shouldAnswer409WhenAnotherRequestTookTheIdFirst() {
        when(ticketWriter.create(any())).thenThrow(conflict("ticket_pkey"));

        assertThatThrownBy(() -> ticketService.create(createRequest()))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("TICKET_ALREADY_EXISTS"));
        verify(ticketWriter, times(1)).create(any());
    }

    @Test
    void create_shouldRetryOnceWhenANewTagWasCreatedByAnotherRequestAtTheSameTime() {
        when(ticketWriter.create(any())).thenThrow(conflict("tag_name_key")).thenReturn(created());

        assertThat(ticketService.create(createRequest()).id()).isEqualTo(500L);
        verify(ticketWriter, times(2)).create(any());
    }

    @Test
    void create_shouldAnswer409WhenTheRetryFindsTheIdTaken() {
        when(ticketWriter.create(any())).thenThrow(conflict("tag_name_key")).thenThrow(conflict("ticket_pkey"));

        assertThatThrownBy(() -> ticketService.create(createRequest()))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("TICKET_ALREADY_EXISTS"));
    }

    @Test
    void create_shouldNotHideAConflictThatKeepsFailingForAnotherReason() {
        when(ticketWriter.create(any())).thenThrow(conflict("tag_name_key"));

        assertThatThrownBy(() -> ticketService.create(createRequest()))
                .isInstanceOf(TicketWriteConflictException.class);
        verify(ticketWriter, times(2)).create(any());
    }

    @Test
    void changeActive_shouldActivateAndDeactivateTheTicketIncludingInactiveOnes() {
        Ticket inactive = new Ticket(7L, "Antigo", "desc", TicketType.BUG, Difficulty.EASY,
                "https://github.com/exemplo/chamado-7", false);
        when(ticketRepository.findById(7L)).thenReturn(Optional.of(inactive));

        assertThat(ticketService.changeActive(7L, true).active()).isTrue();
        assertThat(inactive.isActive()).isTrue();
        assertThat(ticketService.changeActive(7L, false).active()).isFalse();
        assertThat(inactive.isActive()).isFalse();
    }

    @Test
    void changeActive_shouldAnswer404WhenTheTicketDoesNotExist() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.changeActive(99L, true))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("TICKET_NOT_FOUND"));
    }
}
