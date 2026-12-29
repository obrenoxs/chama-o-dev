package io.github.obrenoxs.chamaodev.ticket.entity;

import io.github.obrenoxs.chamaodev.ticket.enums.Difficulty;
import io.github.obrenoxs.chamaodev.ticket.enums.TicketType;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
public class Ticket {

    @Id
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String shortDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Column(nullable = false)
    private String templateRepositoryUrl;

    @Column(nullable = false)
    private boolean active;

    @Column(updatable = false, nullable = false)
    private Instant createdAt;

    @ManyToMany
    @JoinTable(
            name = "ticket_tag",
            joinColumns = @JoinColumn(name = "ticket_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    private Set<Tag> tags = new HashSet<>();

    protected Ticket() {
    }

    public Ticket(
            Long id,
            String title,
            String shortDescription,
            TicketType type,
            Difficulty difficulty,
            String templateRepositoryUrl,
            boolean active
    ) {
        this.id = id;
        this.title = title;
        this.shortDescription = shortDescription;
        this.type = type;
        this.difficulty = difficulty;
        this.templateRepositoryUrl = templateRepositoryUrl;
        this.active = active;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    public void setShortDescription(String shortDescription) {
        this.shortDescription = shortDescription;
    }

    public TicketType getType() {
        return type;
    }

    public void setType(TicketType type) {
        this.type = type;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public String getTemplateRepositoryUrl() {
        return templateRepositoryUrl;
    }

    public void setTemplateRepositoryUrl(String templateRepositoryUrl) {
        this.templateRepositoryUrl = templateRepositoryUrl;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Set<Tag> getTags() {
        return tags;
    }
}
