package io.github.obrenoxs.chamaodev.user.repository;

import io.github.obrenoxs.chamaodev.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByGithubId(Long githubId);

    @Query("""
            select u from User u
            where lower(u.username) = lower(:username)
            order by u.lastLoginAt desc, u.id desc
            limit 1
            """)
    Optional<User> findFirstByUsernameIgnoreCaseOrderByLastLoginAtDesc(@Param("username") String username);
}
