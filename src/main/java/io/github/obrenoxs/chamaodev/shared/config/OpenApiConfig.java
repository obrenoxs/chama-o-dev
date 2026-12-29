package io.github.obrenoxs.chamaodev.shared.config;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Configuration
@ConditionalOnProperty(name = "app.docs.enabled", havingValue = "true")
public class OpenApiConfig {

    static final String BEARER = "bearerAuth";
    private static final String ERROR_SCHEMA = "ApiError";

    @Bean
    OpenAPI chamaODevOpenApi() {
        Components components = new Components()
                .addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("Access token de 15 minutos, obtido em `POST /api/auth/refresh`."))
                .addSchemas(ERROR_SCHEMA, errorSchema());
        for (ApiErrorCode code : ApiErrorCode.values()) {
            components.addExamples(code.name(), errorExample(code));
        }
        return new OpenAPI()
                .info(new Info().title("Chama o Dev API")
                        .description("Chamados realistas em repositórios-template do GitHub. "
                                + "Todo erro segue o formato `timestamp, status, code, message, path`.")
                        .version("v1"))
                .components(components);
    }

    @Bean
    OperationCustomizer apiErrorsCustomizer() {
        return (operation, handlerMethod) -> {
            Set<ApiErrorCode> codes = new LinkedHashSet<>();
            addAll(codes, handlerMethod.getBeanType().getAnnotation(ApiErrors.class));
            addAll(codes, handlerMethod.getMethodAnnotation(ApiErrors.class));
            if (handlerMethod.getBeanType().isAnnotationPresent(SecurityRequirement.class)) {
                codes.add(ApiErrorCode.INVALID_TOKEN);
                codes.add(ApiErrorCode.TOKEN_EXPIRED);
            }
            if (codes.isEmpty()) {
                return operation;
            }
            if (operation.getResponses() == null) {
                operation.setResponses(new ApiResponses());
            }
            Map<String, Content> byStatus = new LinkedHashMap<>();
            for (ApiErrorCode code : codes) {
                Content content = byStatus.computeIfAbsent(String.valueOf(code.status().value()), k -> new Content()
                        .addMediaType("application/json",
                                new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + ERROR_SCHEMA))));
                content.get("application/json").addExamples(code.name(),
                        new Example().$ref("#/components/examples/" + code.name()));
            }
            byStatus.forEach((status, content) -> operation.getResponses().addApiResponse(status,
                    new ApiResponse().description(HttpStatus.valueOf(Integer.parseInt(status)).getReasonPhrase()).content(content)));
            return operation;
        };
    }

    private static void addAll(Set<ApiErrorCode> codes, ApiErrors annotation) {
        if (annotation != null) {
            codes.addAll(List.of(annotation.value()));
        }
    }

    private static Schema<?> errorSchema() {
        return new ObjectSchema()
                .addProperty("timestamp", new StringSchema().format("date-time"))
                .addProperty("status", new IntegerSchema())
                .addProperty("code", new StringSchema().description("Código estável, pensado para quem consome a API."))
                .addProperty("message", new StringSchema().description("Texto para o usuário; pode mudar."))
                .addProperty("path", new StringSchema());
    }

    private static Example errorExample(ApiErrorCode code) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("timestamp", "2026-12-08T21:40:00Z");
        value.put("status", code.status().value());
        value.put("code", code.name());
        value.put("message", code.message());
        value.put("path", "/api/...");
        return new Example().summary(code.name()).value(value);
    }
}
