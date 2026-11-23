package org.pario.npv.config;

import jakarta.servlet.Filter;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.instrumentation.filter.LoggingFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*
 * Created by Temire - 01/04/2024 (22:30)
 */
@Configuration
@Slf4j
public class AppConfig {

    @Bean
    public Filter loggingFilter() {
        return new LoggingFilter();
    }
}
