package io.github.obrenoxs.chamaodev.shared.config;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AppCorsPropertiesTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldBeDisabledWhenThereAreNoOrigins() {
        assertThat(new AppCorsProperties(null).enabled()).isFalse();
        assertThat(new AppCorsProperties(List.of()).enabled()).isFalse();
        assertThat(new AppCorsProperties(List.of("https://a.com")).enabled()).isTrue();
    }

    @Test
    void shouldAcceptExactOrigins() {
        assertThat(validator.validate(new AppCorsProperties(
                List.of("https://app.exemplo.com", "http://localhost:5173")))).isEmpty();
    }

    @Test
    void shouldRejectWildcardsPathsAndOtherSchemes() {
        for (String bad : Arrays.asList("*", "https://*.exemplo.com", "https://a.com/", "https://a.com/x",
                "ftp://a.com", "a.com", "", " ", "https://a.com,https://b.com")) {
            assertThat(validator.validate(new AppCorsProperties(List.of(bad)))).as("[" + bad + "]").isNotEmpty();
        }
    }
}
