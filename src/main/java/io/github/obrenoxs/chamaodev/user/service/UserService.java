package io.github.obrenoxs.chamaodev.user.service;

import io.github.obrenoxs.chamaodev.shared.exception.BusinessException;
import io.github.obrenoxs.chamaodev.user.dto.UserResponse;
import io.github.obrenoxs.chamaodev.user.dto.UserSummaryResponse;
import io.github.obrenoxs.chamaodev.user.entity.User;
import io.github.obrenoxs.chamaodev.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class UserService {

    private static final Pattern GITHUB_USERNAME = Pattern.compile("[A-Za-z0-9-]{1,39}");

    private final UserWriter userWriter;
    private final UserRepository userRepository;

    public UserService(UserWriter userWriter, UserRepository userRepository) {
        this.userWriter = userWriter;
        this.userRepository = userRepository;
    }

    public User upsert(Long githubId, String username, String name, String avatarUrl) {
        try {
            return userWriter.createOrUpdate(githubId, username, name, avatarUrl);
        } catch (DataIntegrityViolationException ex) {
            return userWriter.createOrUpdate(githubId, username, name, avatarUrl);
        }
    }

    public User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Token ausente ou inválido."));
    }

    public UserResponse findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(UserService::userNotFound);

        return entityToDto(user);
    }

    @Transactional
    public void delete(Long userId, String confirmUsername) {
        User user = userRepository.findById(userId).orElseThrow(UserService::userNotFound);
        if (confirmUsername == null || !user.getUsername().equalsIgnoreCase(confirmUsername.trim())) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "ACCOUNT_DELETION_NOT_CONFIRMED",
                    "Para excluir a conta, digite o seu nome de usuário exatamente como ele aparece.");
        }
        userRepository.delete(user);
    }

    public UserSummaryResponse findByUsername(String username) {
        if (username == null || !GITHUB_USERNAME.matcher(username).matches()) {
            throw userNotFound();
        }
        User user = userRepository.findFirstByUsernameIgnoreCaseOrderByLastLoginAtDesc(username)
                .orElseThrow(UserService::userNotFound);
        return new UserSummaryResponse(user.getId(), user.getUsername(), user.getName(), user.getAvatarUrl());
    }

    private static BusinessException userNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Este perfil não existe");
    }

    private UserResponse entityToDto(User user) {
        return new UserResponse(
                user.getGithubId(), user.getUsername(), user.getAvatarUrl(), user.getName()
        );
    }
}