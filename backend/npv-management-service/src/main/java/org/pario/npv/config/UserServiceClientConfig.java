package org.pario.npv.config;

import org.pario.npv.client.user.UserServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class UserServiceClientConfig {
    @Bean
    public UserServiceClient userServiceClient(
            RestClient.Builder restClientBuilder,
            @Value("${user-service.url:http://localhost:8592}") String baseUrl) {
        var restClient = restClientBuilder.baseUrl(baseUrl).build();
        var proxyFactory = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();
        return proxyFactory.createClient(UserServiceClient.class);
    }
}
