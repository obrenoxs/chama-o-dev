package io.github.obrenoxs.chamaodev.progress.service;

import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryInfo;
import io.github.obrenoxs.chamaodev.github.dto.GitHubRepositoryRef;
import io.github.obrenoxs.chamaodev.github.exception.GitHubUnavailableException;
import io.github.obrenoxs.chamaodev.github.exception.RepositoryNotFoundException;
import io.github.obrenoxs.chamaodev.github.service.GitHubService;
import io.github.obrenoxs.chamaodev.progress.dto.CompletedSummaryResponse;
import io.github.obrenoxs.chamaodev.progress.dto.CompletedTicketResponse;
import io.github.obrenoxs.chamaodev.progress.dto.UserTicketResponse;
import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.CiStatus;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.progress.service.SolutionValidator.ValidatedSolution;
import io.github.obrenoxs.chamaodev.progress.repository.UserTicketRepository;
import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.ticket.dto.PageResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketDetailResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.TicketSummaryResponse;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import io.github.obrenoxs.chamaodev.ticket.service.TicketService;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.EnumMap;
import java.util.Arrays;

@Service
public class ProgressService {

    private static final Duration CI_REFRESH_COOLDOWN = Duration.ofMinutes(1);
    private static final Logger log = LoggerFactory.getLogger(ProgressService.class);
    private static final String UNIQUE_USER_TICKET = "uq_user_ticket_user_id_ticket_id";
    private static final String FOREIGN_KEY_USER = "user_ticket_user_id_fkey";

    private final UserService userService;
    private final TicketService ticketService;
    private final UserTicketRepository userTicketRepository;
    private final UserTicketWriter userTicketWriter;
    private final SolutionValidator solutionValidator;
    private final GitHubService gitHubService;
    private final Clock clock;

    public ProgressService(UserService userService, TicketService ticketService,
                           UserTicketRepository userTicketRepository, UserTicketWriter userTicketWriter,
                           SolutionValidator solutionValidator, GitHubService gitHubService, Clock clock) {
        this.userService = userService;
        this.ticketService = ticketService;
        this.userTicketRepository = userTicketRepository;
        this.userTicketWriter = userTicketWriter;
        this.solutionValidator = solutionValidator;
        this.gitHubService = gitHubService;
        this.clock = clock;
    }

    public UserTicketResponse start(Long userId, Long ticketId) {
        User user = userService.requireUser(userId);
        TicketDetailResponse ticket = ticketService.get(ticketId);

        if (userTicketRepository.existsByUserIdAndTicketId(userId, ticketId)) {
            throw alreadyStarted();
        }

        UserTicket saved;
        try {
            saved = userTicketWriter.start(user, ticketId, clock.instant());
        } catch (DataIntegrityViolationException e) {
            if (violates(e, UNIQUE_USER_TICKET)) {
                throw alreadyStarted();
            }
            if (violates(e, FOREIGN_KEY_USER)) {
                throw new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Token ausente ou inválido.");
            }
            throw e;
        }
        return UserTicketResponse.of(summaryOf(ticket), saved);
    }

    public UserTicketResponse complete(Long userId, Long ticketId, String solutionUrl) {
        UserTicket current = findRecord(userId, ticketId);
        if (current.getStatus() != TicketStatus.IN_PROGRESS) {
            throw notInProgress();
        }

        CheckedSolution checked = checkSolution(ticketId, solutionUrl);
        try {
            UserTicket saved = userTicketWriter.complete(
                    userId, ticketId, checked.solution().normalizedUrl(), checked.ci(), clock.instant());
            return UserTicketResponse.of(summaryOf(checked.ticket()), saved);
        } catch (UserTicketStateChangedException | OptimisticLockingFailureException e) {
            throw notInProgress();
        }
    }

    public UserTicketResponse updateSolution(Long userId, Long ticketId, String solutionUrl) {
        UserTicket current = findRecord(userId, ticketId);
        if (current.getStatus() != TicketStatus.COMPLETED) {
            throw notCompleted();
        }

        CheckedSolution checked = checkSolution(ticketId, solutionUrl);
        try {
            UserTicket saved = userTicketWriter.updateSolution(
                    userId, ticketId, checked.solution().normalizedUrl(), checked.ci(), clock.instant());
            return UserTicketResponse.of(summaryOf(checked.ticket()), saved);
        } catch (UserTicketStateChangedException e) {
            throw notCompleted();
        } catch (OptimisticLockingFailureException e) {
            throw concurrentUpdate();
        }
    }

    public UserTicketResponse refreshCi(Long userId, Long ticketId) {
        UserTicket current = findRecord(userId, ticketId);
        if (current.getStatus() != TicketStatus.COMPLETED) {
            throw notCompleted();
        }
        Instant allowedAt = current.getCiCheckedAt().plus(CI_REFRESH_COOLDOWN);
        if (clock.instant().isBefore(allowedAt)) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "CI_REFRESH_TOO_SOON",
                    "O CI foi consultado há pouco. Tente novamente em instantes.");
        }

        TicketDetailResponse ticket = ticketService.getIncludingInactive(ticketId);
        CiStatus ci = fetchCurrentCi(current.getSolutionUrl());
        try {
            UserTicket saved = userTicketWriter.refreshCi(userId, ticketId, ci, clock.instant());
            return UserTicketResponse.of(summaryOf(ticket), saved);
        } catch (UserTicketStateChangedException e) {
            throw notCompleted();
        } catch (OptimisticLockingFailureException e) {
            throw concurrentUpdate();
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketSummaryResponse> listAvailable(
            Long userId, Difficulty difficulty, TicketType type, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        Page<Ticket> available = type == null
                ? userTicketRepository.findAvailable(userId, difficulty, pageable)
                : userTicketRepository.findAvailableByType(userId, difficulty, type, pageable);
        return PageResponse.from(available.map(TicketSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public List<UserTicketResponse> listMine(Long userId, TicketStatus status) {
        List<UserTicket> records = switch (status) {
            case null -> userTicketRepository.findAllByUser(userId);
            case IN_PROGRESS -> userTicketRepository.findByUserAndStatusOrderByStartedAt(userId, status);
            case COMPLETED -> userTicketRepository.findByUserAndStatusOrderByCompletedAt(userId, status);
        };
        return records.stream()
                .map(record -> UserTicketResponse.of(TicketSummaryResponse.from(record.getTicket()), record))
                .toList();
    }

    @Transactional(readOnly = true)
    public CompletedSummaryResponse getCompletedSummary(Long userId) {
        List<CompletedTicketResponse> history = userTicketRepository
                .findByUserAndStatusOrderByCompletedAt(userId, TicketStatus.COMPLETED).stream()
                .map(ProgressService::toCompleted)
                .toList();

        Map<Difficulty, Long> byDifficulty = new EnumMap<>(Difficulty.class);
        Arrays.stream(Difficulty.values()).forEach(d -> byDifficulty.put(d, 0L));
        userTicketRepository.countCompletedByDifficulty(userId).forEach(c -> byDifficulty.put(c.difficulty(), c.total()));

        Map<TicketType, Long> byType = new EnumMap<>(TicketType.class);
        Arrays.stream(TicketType.values()).forEach(t -> byType.put(t, 0L));
        userTicketRepository.countCompletedByType(userId).forEach(c -> byType.put(c.type(), c.total()));

        List<String> tags = history.stream().flatMap(h -> h.tags().stream()).distinct().sorted().toList();
        long total = byDifficulty.values().stream().mapToLong(Long::longValue).sum();
        return new CompletedSummaryResponse(total, byDifficulty, byType, tags, history);
    }

    private static CompletedTicketResponse toCompleted(UserTicket record) {
        TicketSummaryResponse ticket = TicketSummaryResponse.from(record.getTicket());
        return new CompletedTicketResponse(
                ticket.id(), ticket.title(), ticket.difficulty(), ticket.type(), ticket.tags(),
                record.getStartedAt(), record.getCompletedAt(),
                Duration.between(record.getStartedAt(), record.getCompletedAt()).getSeconds(),
                record.getSolutionUrl(), record.getCiStatus());
    }

    private UserTicket findRecord(Long userId, Long ticketId) {
        return userTicketRepository.findByUserIdAndTicketId(userId, ticketId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND",
                        "Este chamado não existe ou você ainda não o iniciou"));
    }

    private CheckedSolution checkSolution(Long ticketId, String solutionUrl) {
        TicketDetailResponse ticket = ticketService.getIncludingInactive(ticketId);
        ValidatedSolution solution = solutionValidator.validate(solutionUrl, ticket.templateRepositoryUrl());
        return new CheckedSolution(ticket, solution, readCi(solution.ref(), solution.defaultBranch()));
    }

    private CiStatus fetchCurrentCi(String solutionUrl) {
        try {
            GitHubRepositoryRef ref = GitHubRepositoryRef.parse(solutionUrl);
            GitHubRepositoryInfo info = gitHubService.getRepository(ref);
            if (info.isPrivate()) {
                return CiStatus.UNAVAILABLE;
            }
            return CiStatusMapper.map(gitHubService.getLatestCompletedRun(ref, info.defaultBranch()));
        } catch (RepositoryNotFoundException e) {
            return CiStatus.UNAVAILABLE;
        } catch (GitHubUnavailableException e) {
            throw GitHubErrorTranslator.translate(e);
        }
    }

    private CiStatus readCi(GitHubRepositoryRef ref, String defaultBranch) {
        try {
            return CiStatusMapper.map(gitHubService.getLatestCompletedRun(ref, defaultBranch));
        } catch (GitHubUnavailableException | RepositoryNotFoundException e) {
            log.warn("Could not read the CI of a solution; marking it as unavailable ({})", e.getClass().getSimpleName());
            return CiStatus.UNAVAILABLE;
        }
    }

    private static TicketSummaryResponse summaryOf(TicketDetailResponse ticket) {
        return new TicketSummaryResponse(ticket.id(), ticket.title(), ticket.shortDescription(),
                ticket.type(), ticket.difficulty(), ticket.tags());
    }

    private static boolean violates(Throwable error, String constraint) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current.getMessage() != null && current.getMessage().contains(constraint)) {
                return true;
            }
        }
        return false;
    }

    private static BusinessException alreadyStarted() {
        return new BusinessException(HttpStatus.CONFLICT, "TICKET_ALREADY_STARTED", "Você já iniciou este chamado");
    }

    private static BusinessException notInProgress() {
        return new BusinessException(HttpStatus.CONFLICT, "TICKET_NOT_IN_PROGRESS",
                "Este chamado não está em andamento para você");
    }

    private static BusinessException notCompleted() {
        return new BusinessException(HttpStatus.CONFLICT, "TICKET_NOT_COMPLETED",
                "Este chamado ainda não foi concluído por você");
    }

    private static BusinessException concurrentUpdate() {
        return new BusinessException(HttpStatus.CONFLICT, "TICKET_CONCURRENT_UPDATE",
                "O chamado foi alterado em outra requisição. Tente novamente.");
    }

    private record CheckedSolution(TicketDetailResponse ticket, ValidatedSolution solution, CiStatus ci) {
    }
}
