package io.github.obrenoxs.chamaodev.shared.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FakeController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnStatusAndCodeFromBusinessException() throws Exception {
        mockMvc.perform(get("/fake/business"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("TICKET_ALREADY_STARTED"))
                .andExpect(jsonPath("$.message").value("Chamado já iniciado."))
                .andExpect(jsonPath("$.path").value("/fake/business"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldReturnValidationErrorWithFieldMessage() throws Exception {
        mockMvc.perform(post("/fake/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(containsString("name")));
    }

    @Test
    void shouldReturnBadRequestWhenRequiredParameterIsMissing() throws Exception {
        mockMvc.perform(get("/fake/param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.path").value("/fake/param"));
    }

    @Test
    void shouldHideInternalDetailsOnUnexpectedError() throws Exception {
        mockMvc.perform(get("/fake/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("secret-table"))));
    }

    @RestController
    @RequestMapping("/fake")
    static class FakeController {

        @GetMapping("/business")
        void business() {
            throw new BusinessException(HttpStatus.CONFLICT, "TICKET_ALREADY_STARTED", "Chamado já iniciado.");
        }

        @PostMapping("/validation")
        void validation(@Valid @RequestBody FakeRequest request) {
        }

        @GetMapping("/param")
        void param(@RequestParam String difficulty) {
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("failed on table secret-table");
        }
    }

    record FakeRequest(@NotBlank String name) {
    }
}