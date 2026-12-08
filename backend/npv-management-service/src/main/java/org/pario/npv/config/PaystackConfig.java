package org.pario.npv.config;

import lombok.extern.slf4j.Slf4j;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.instrumentation.interceptor.RestClientLoggingInterceptor;
import org.pario.npv.payment.PaystackClient;
import org.pario.npv.payment.PaystackRefundClient;
import org.pario.npv.payment.PaystackResponse;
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
import java.util.Objects;

/*
 * Created by Temire - 27/07/2024 (11:24)
 */
@Configuration
@Slf4j
public class PaystackConfig {
    @Value("${payment.base-url}")
    private String baseUrl;
    @Value("${payment.api-key}")
    private String apiKey;

    @Bean
    public PaystackClient paystackClient(List<HttpMessageConverter<?>> messageConverters) {
        return proxyFactory(messageConverters).createClient(PaystackClient.class);
    }

    /**
     * Refunds sit under a different base path from transactions, so they need their own
     * declarative client over the same configured provider connection.
     */
    @Bean
    public PaystackRefundClient paystackRefundClient(List<HttpMessageConverter<?>> messageConverters) {
        return proxyFactory(messageConverters).createClient(PaystackRefundClient.class);
    }

    private HttpServiceProxyFactory proxyFactory(List<HttpMessageConverter<?>> messageConverters) {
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
                .defaultHeader("Authorization", "Bearer %s".formatted(apiKey))
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    log.error("Error while calling endpoint with status code {}", response.getStatusCode());
                    var mediaType = response.getHeaders().getContentType();
                    var httpStatus = response.getStatusCode().value();
                    assert mediaType != null;
                    if (mediaType.equals(MediaType.TEXT_HTML) || mediaType.equals(MediaType.APPLICATION_OCTET_STREAM)) {
                        throw new ApplicationException("BEDC is down", httpStatus);
                    }
                    if ("text/plain;charset=utf-8".equalsIgnoreCase(mediaType.toString())) {
                        log.error("Response is text/plain {}", response);
                        HttpMessageConverterExtractor<String> extractor =
                                new HttpMessageConverterExtractor<>(String.class, messageConverters);
                        var err = extractor.extractData(response);
                        assert err != null;
                        throw new ApplicationException(err, httpStatus);
                    }
                    HttpMessageConverterExtractor<PaystackResponse> extractor =
                            new HttpMessageConverterExtractor<>(PaystackResponse.class, messageConverters);
                    var err = extractor.extractData(response);
                    if(Objects.nonNull(err)) {
                        throw new ApplicationException(err.getMessage(), httpStatus);
                    }
                    else{
                        throw new ApplicationException(response.getStatusCode().toString(), response.getStatusCode().toString(), httpStatus);
                    }
                }).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder)).build();
    }
}