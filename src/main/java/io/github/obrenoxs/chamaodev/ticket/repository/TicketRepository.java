package io.github.obrenoxs.chamaodev.ticket.repository;

import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Page<Ticket> findByActiveTrueAndDifficultyOrderById(Difficulty difficulty, Pageable pageable);

    Page<Ticket> findByActiveTrueAndDifficultyAndTypeOrderById(
            Difficulty difficulty, TicketType type, Pageable pageable);

    Optional<Ticket> findByIdAndActiveTrue(Long id);
}
