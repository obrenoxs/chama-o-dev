package io.github.obrenoxs.chamaodev.user.repository;

import io.github.obrenoxs.chamaodev.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    public Optional<User> findByGithubId(Long githubId);
}
