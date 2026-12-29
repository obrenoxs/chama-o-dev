package io.github.obrenoxs.chamaodev.shared.config;

import org.springframework.http.HttpStatus;

public enum ApiErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "campo: mensagem de validação"),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "Sessão expirada. Renove o token."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "Token ausente ou inválido."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Sessão inválida ou expirada. Faça login novamente."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Você não tem permissão para acessar este recurso."),
    TICKET_NOT_FOUND(HttpStatus.NOT_FOUND, "Este chamado não existe"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "Este perfil não existe"),
    TICKET_ALREADY_EXISTS(HttpStatus.CONFLICT, "Já existe um chamado com este id"),
    TICKET_ALREADY_STARTED(HttpStatus.CONFLICT, "Você já iniciou este chamado"),
    TICKET_NOT_IN_PROGRESS(HttpStatus.CONFLICT, "Este chamado não está em andamento para você"),
    TICKET_NOT_COMPLETED(HttpStatus.CONFLICT, "Este chamado ainda não foi concluído por você"),
    TICKET_CONCURRENT_UPDATE(HttpStatus.CONFLICT, "O chamado foi alterado em outra requisição. Tente novamente."),
    INVALID_REPOSITORY_URL(HttpStatus.UNPROCESSABLE_ENTITY, "O link informado não é um repositório do GitHub válido."),
    REPOSITORY_NOT_FOUND_OR_PRIVATE(HttpStatus.UNPROCESSABLE_ENTITY,
            "O repositório não existe ou é privado. Ele precisa ser público."),
    REPOSITORY_NOT_FROM_TEMPLATE(HttpStatus.UNPROCESSABLE_ENTITY,
            "O repositório não foi criado a partir do template deste chamado."),
    ACCOUNT_DELETION_NOT_CONFIRMED(HttpStatus.UNPROCESSABLE_ENTITY,
            "Para excluir a conta, digite o seu nome de usuário exatamente como ele aparece."),
    CI_REFRESH_TOO_SOON(HttpStatus.TOO_MANY_REQUESTS, "O CI foi consultado há pouco. Tente novamente em instantes."),
    GITHUB_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE,
            "Não foi possível consultar o GitHub agora. Tente novamente em instantes."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno. Tente novamente mais tarde.");

    private final HttpStatus status;
    private final String message;

    ApiErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}
