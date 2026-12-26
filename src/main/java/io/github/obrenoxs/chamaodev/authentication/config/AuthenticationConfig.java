package io.github.obrenoxs.chamaodev.authentication.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({AppSecurityProperties.class, AppFrontendProperties.class})
public class AuthenticationConfig {
}