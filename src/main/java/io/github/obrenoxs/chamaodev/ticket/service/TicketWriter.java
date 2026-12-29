package io.github.obrenoxs.chamaodev.ticket.service;

import io.github.obrenoxs.chamaodev.ticket.dto.AdminTicketResponse;
import io.github.obrenoxs.chamaodev.ticket.dto.CreateTicketRequest;
import io.github.obrenoxs.chamaodev.ticket.entity.Tag;
import io.github.obrenoxs.chamaodev.ticket.entity.Ticket;
import io.github.obrenoxs.chamaodev.ticket.repository.TagRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Component
class TicketWriter {

    private final EntityManager entityManager;
    private final TagRepository tagRepository;

    TicketWriter(EntityManager entityManager, TagRepository tagRepository) {
        this.entityManager = entityManager;
        this.tagRepository = tagRepository;
    }

    @Transactional
    AdminTicketResponse create(CreateTicketRequest request) {
        try {
            Ticket ticket = new Ticket(request.id(), request.title().strip(), request.shortDescription().strip(),
                    request.type(), request.difficulty(), request.templateRepositoryUrl(), true);
            ticket.getTags().addAll(resolveTags(request.tags()));
            entityManager.persist(ticket);
            entityManager.flush();
            return AdminTicketResponse.from(ticket);
        } catch (PersistenceException e) {
            throw new TicketWriteConflictException(e);
        }
    }

    private List<Tag> resolveTags(List<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }
        Set<String> wanted = new TreeSet<>(names);
        Map<String, Tag> byName = new LinkedHashMap<>();
        tagRepository.findByNameIn(wanted).forEach(tag -> byName.put(tag.getName(), tag));
        for (String name : wanted) {
            if (!byName.containsKey(name)) {
                Tag created = new Tag(name);
                entityManager.persist(created);
                byName.put(name, created);
            }
        }
        return List.copyOf(byName.values());
    }
}
