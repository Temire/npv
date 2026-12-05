package org.pario.cdn.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ResourceWebConfig implements WebMvcConfigurer {
  // Do not register a static resource handler: every download must pass signature and expiry checks.
}
