package io.github.obrenoxs.chamaodev.progress.repository;

import io.github.obrenoxs.chamaodev.progress.entity.UserTicket;
import io.github.obrenoxs.chamaodev.progress.enums.TicketStatus;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserTicketRepository extends JpaRepository<UserTicket, Long> {

    Optional<UserTicket> findByUserIdAndTicketId(Long userId, Long ticketId);

    boolean existsByUserIdAndTicketId(Long userId, Long ticketId);

    @Query("""
            select ut from UserTicket ut
            join fetch ut.ticket t
            left join fetch t.tags
            where ut.user.id = :userId
            order by ut.startedAt desc
            """)
    List<UserTicket> findAllByUser(@Param("userId") Long userId);

    @Query("""
            select ut from UserTicket ut
            join fetch ut.ticket t
            left join fetch t.tags
            where ut.user.id = :userId and ut.status = :status
            order by ut.startedAt desc
            """)
    List<UserTicket> findByUserAndStatusOrderByStartedAt(
            @Param("userId") Long userId, @Param("status") TicketStatus status);

    @Query("""
            select ut from UserTicket ut
            join fetch ut.ticket t
            left join fetch t.tags
            where ut.user.id = :userId and ut.status = :status
            order by ut.completedAt desc
            """)
    List<UserTicket> findByUserAndStatusOrderByCompletedAt(
            @Param("userId") Long userId, @Param("status") TicketStatus status);

    @Query(value = """
            select t from Ticket t
            where t.active = true and t.difficulty = :difficulty
              and not exists (select 1 from UserTicket ut where ut.ticket = t and ut.user.id = :userId)
            order by t.id
            """,
            countQuery = """
                    select count(t) from Ticket t
                    where t.active = true and t.difficulty = :difficulty
                      and not exists (select 1 from UserTicket ut where ut.ticket = t and ut.user.id = :userId)
                    """)
    Page<Ticket> findAvailable(@Param("userId") Long userId, @Param("difficulty") Difficulty difficulty,
                               Pageable pageable);

    @Query(value = """
            select t from Ticket t
            where t.active = true and t.difficulty = :difficulty and t.type = :type
              and not exists (select 1 from UserTicket ut where ut.ticket = t and ut.user.id = :userId)
            order by t.id
            """,
            countQuery = """
                    select count(t) from Ticket t
                    where t.active = true and t.difficulty = :difficulty and t.type = :type
                      and not exists (select 1 from UserTicket ut where ut.ticket = t and ut.user.id = :userId)
                    """)
    Page<Ticket> findAvailableByType(@Param("userId") Long userId, @Param("difficulty") Difficulty difficulty,
                                     @Param("type") TicketType type, Pageable pageable);
}
