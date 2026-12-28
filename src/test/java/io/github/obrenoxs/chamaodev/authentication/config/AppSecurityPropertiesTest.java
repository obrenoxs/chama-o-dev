package io.github.obrenoxs.chamaodev.authentication.config;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class AppSecurityPropertiesTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldAcceptSecretWith32Bytes() {
        assertThat(VALIDATOR.validate(propertiesWith(secretOfSize(32)))).isEmpty();
    }

    @Test
    void shouldRejectSecretWithLessThan32Bytes() {
        assertThat(VALIDATOR.validate(propertiesWith(secretOfSize(31)))).isNotEmpty();
    }

    @Test
    void shouldRejectSecretThatIsNotBase64() {
        assertThat(VALIDATOR.validate(propertiesWith("%%%not-base64%%%"))).isNotEmpty();
    }

    @Test
    void shouldRejectBlankSecret() {
        assertThat(VALIDATOR.validate(propertiesWith(" "))).isNotEmpty();
    }

    @Test
    void toStringShouldNotExposeTheSecret() {
        String secret = secretOfSize(32);

        assertThat(propertiesWith(secret).toString()).doesNotContain(secret);
    }

    private AppSecurityProperties propertiesWith(String secret) {
        return new AppSecurityProperties("chama-o-dev", secret, Duration.ofMinutes(15), Duration.ofDays(14), true);
    }

    private String secretOfSize(int bytes) {
        return Base64.getEncoder().encodeToString(new byte[bytes]);
    }
}