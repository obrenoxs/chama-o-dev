package io.github.obrenoxs.chamaodev.authentication.config;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppFrontendPropertiesTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldAcceptHttpAndHttpsUrls() {
        for (String url : new String[]{"http://localhost:5173/auth/callback", "https://app.exemplo.com/auth/callback",
                "https://app.exemplo.com/auth/callback?from=login"}) {
            assertThat(validator.validate(new AppFrontendProperties(url))).as(url).isEmpty();
        }
    }

    @Test
    void shouldRejectAnUnresolvedPlaceholderLeftByAMissingEnvironmentVariable() {
        assertThat(validator.validate(new AppFrontendProperties("${FRONTEND_REDIRECT_URL}"))).isNotEmpty();
    }

    @Test
    void shouldRejectBlankNullAndNonHttpValues() {
        for (String bad : new String[]{null, "", "  ", "ftp://x.com/cb", "javascript:alert(1)", "/auth/callback",
                "app.exemplo.com", "https://", "https://a.com/ b"}) {
            assertThat(validator.validate(new AppFrontendProperties(bad))).as("[" + bad + "]").isNotEmpty();
        }
    }
}
