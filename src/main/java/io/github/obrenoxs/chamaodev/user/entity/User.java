package io.github.obrenoxs.chamaodev.user.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "app_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false, nullable = false)
    private Long githubId;

    @Column(nullable = false)
    private String username;

    private String name;
    private String avatarUrl;

    @Column(updatable = false, nullable = false)
    private Instant createdAt;

    protected User() {
    }

    public User(Long githubId, String username, String name, String avatarUrl) {
        this.githubId = githubId;
        this.username = username;
        this.name = name;
        this.avatarUrl = avatarUrl;
        this.createdAt = Instant.now();
    }

    public void updateProfile(String username, String name, String avatarUrl) {
        this.username = username;
        this.name = name;
        this.avatarUrl = avatarUrl;
    }

    public Long getId() {
        return id;
    }

    public Long getGithubId() {
        return githubId;
    }

    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
