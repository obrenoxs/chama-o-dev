package io.github.obrenoxs.chamaodev.shared.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * The PostgreSQL driver reads "user:password@host" as a host name and prints it when the connection fails.
 * Refusing the URL before any bean connects keeps the password out of the logs.
 */
@Configuration
public class DatabaseUrlGuard {

    @Bean
    static BeanFactoryPostProcessor databaseUrlWithoutCredentials(Environment environment) {
        return beanFactory -> {
            String url = environment.getProperty("spring.datasource.url");
            if (url != null && url.contains("@")) {
                throw new IllegalStateException("spring.datasource.url (DB_URL) must not carry credentials "
                        + "(no \"@\"); put them in DB_USER and DB_PASSWORD");
            }
        };
    }
}
