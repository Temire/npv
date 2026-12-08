package org.pario.cdn.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ResourceWebConfig implements WebMvcConfigurer {
  @Value("${app.cdn.allowed-origins:http://localhost:5174,http://localhost:5175}")
  private String[] allowedOrigins;

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/cdn/**").allowedOrigins(allowedOrigins)
        .allowedMethods("GET", "HEAD").exposedHeaders("Content-Length", "Content-Range");
  }
  // Downloads still require a valid, unexpired signature; never expose a static handler.
}
