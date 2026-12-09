package org.pario.npv.config;

import org.pario.npv.client.auth.AccessClient;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.instrumentation.interceptor.RestClientLoggingInterceptor;
import org.pario.npv.model.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.client.HttpMessageConverterExtractor;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;


import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

/*
 * Created by Temire - 01/04/2024 (20:43)
 */
@Slf4j
@Configuration
public class AccessClientConfig {

    @Value("${auth-service.url}")
    private String baseUrl;

    @Bean
    public AccessClient accessClient(List<HttpMessageConverter<?>> messageConverters) {
        var httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(60))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(60));
        var builder = RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor(new RestClientLoggingInterceptor())
                .requestFactory(new BufferingClientHttpRequestFactory(factory))
                .defaultHeader("Content-Type", "application/json")
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    log.error("Error while calling endpoint with status code {}", response.getStatusCode());
                    var mediaType = response.getHeaders().getContentType();
                    var httpStatus = response.getStatusCode().value();
                    if (mediaType == null) {
                        // e.g. a bare 403 from method security: there is no body to parse.
                        throw new ApplicationException("The authorization server refused the request",
                                String.valueOf(httpStatus), httpStatus);
                    }
                    if (mediaType.equals(MediaType.TEXT_HTML) || mediaType.equals(MediaType.APPLICATION_OCTET_STREAM)) {
                        throw new ApplicationException("Auth Server Service is down", "91-80", httpStatus);
                    }
                    if ("text/plain;charset=utf-8".equalsIgnoreCase(mediaType.toString())) {
                        log.error("Response is text/plain {}", response);
                        HttpMessageConverterExtractor<String> extractor =
                                new HttpMessageConverterExtractor<>(String.class, messageConverters);
                        var err = extractor.extractData(response);
                        assert err != null;
                        throw new ApplicationException(err, String.valueOf(httpStatus), httpStatus);
                    }
                    HttpMessageConverterExtractor<Response> extractor =
                            new HttpMessageConverterExtractor<>(Response.class, messageConverters);
                    var err = extractor.extractData(response);
                    assert err != null;
                    String code = err.getResponseCode();
                    throw new ApplicationException(err.getResponseMessage(), code, httpStatus);
                }).build();
        HttpServiceProxyFactory proxyFactory = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder))
                .build();
        return proxyFactory.createClient(AccessClient.class);
    }
}
