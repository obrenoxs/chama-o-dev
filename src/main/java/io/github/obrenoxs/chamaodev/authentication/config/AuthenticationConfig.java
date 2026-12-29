package io.github.obrenoxs.chamaodev.authentication.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.scheduling.annotation.EnableScheduling;

import io.github.obrenoxs.chamaodev.authentication.service.JwtService;

import java.time.Clock;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({AppSecurityProperties.class, AppFrontendProperties.class, AppAdminProperties.class})
public class AuthenticationConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtService jwtService) {
        return jwtService.decoder();
    }

}