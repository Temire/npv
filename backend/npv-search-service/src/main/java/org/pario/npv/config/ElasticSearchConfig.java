package org.pario.npv.config;


import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Arrays;

/*
 * Created by Temire - 10/08/2024 (13:30)
 *
 * Connection settings use the standard Spring Boot names (spring.elasticsearch.uris,
 * .username, .password), which is what the deployed configuration tree supplies. Without
 * them the client falls back to the legacy es.host/es.port over plain HTTP, which is the
 * local development setup. A deployed cluster with a private certificate is trusted through
 * npv.elasticsearch.ca-certificate (a PEM file); host name verification stays on.
 */
@Configuration
public class ElasticSearchConfig {

    @Value("${spring.elasticsearch.uris:http://${es.host:localhost}:${es.port:9200}}")
    String uris;

    @Value("${spring.elasticsearch.username:}")
    String username;

    @Value("${spring.elasticsearch.password:}")
    String password;

    @Value("${npv.elasticsearch.ca-certificate:}")
    String caCertificate;


    /**
     * A property carries a transaction date, so the Elasticsearch mapper has to understand
     * {@code java.time}. Without this module every document with a date fails to read and the
     * search returns a server error instead of results. Unknown fields are tolerated so an
     * index written by an older or newer version of the model still reads.
     */
    private JacksonJsonpMapper mapper() {
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return new JacksonJsonpMapper(objectMapper);
    }

    /** Declared as a bean so Spring Boot's own client (and its health check) backs off and uses this one. */
    @Bean(destroyMethod = "close")
    public RestClient elasticsearchRestClient() {
        HttpHost[] hosts = Arrays.stream(uris.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(URI::create)
                .map(u -> new HttpHost(u.getHost(), u.getPort() == -1 ? 9200 : u.getPort(), u.getScheme()))
                .toArray(HttpHost[]::new);
        if (hosts.length == 0) {
            throw new IllegalStateException("spring.elasticsearch.uris is empty");
        }
        RestClientBuilder builder = RestClient.builder(hosts);
        SSLContext sslContext = caCertificate.isBlank() ? null : trusting(Path.of(caCertificate));
        BasicCredentialsProvider credentials = null;
        if (!username.isBlank()) {
            credentials = new BasicCredentialsProvider();
            credentials.setCredentials(AuthScope.ANY, new UsernamePasswordCredentials(username, password));
        }
        if (sslContext != null || credentials != null) {
            BasicCredentialsProvider provider = credentials;
            builder.setHttpClientConfigCallback(http -> {
                if (sslContext != null) {
                    http.setSSLContext(sslContext);
                }
                if (provider != null) {
                    http.setDefaultCredentialsProvider(provider);
                }
                return http;
            });
        }
        return builder.build();
    }

    @Bean
    public ElasticsearchTransport elasticsearchTransport(RestClient elasticsearchRestClient) {
        return new RestClientTransport(elasticsearchRestClient, mapper());
    }

    @Bean
    public ElasticsearchClient elasticsearchClient(ElasticsearchTransport transport) {
        return new ElasticsearchClient(transport);
    }

    @Bean
    public ElasticsearchAsyncClient elasticsearchAsyncClient(ElasticsearchTransport transport) {
        return new ElasticsearchAsyncClient(transport);
    }

    private static SSLContext trusting(Path pem) {
        try (InputStream in = Files.newInputStream(pem)) {
            KeyStore trust = KeyStore.getInstance(KeyStore.getDefaultType());
            trust.load(null, null);
            int i = 0;
            for (Certificate certificate : CertificateFactory.getInstance("X.509").generateCertificates(in)) {
                trust.setCertificateEntry("npv-es-" + i++, certificate);
            }
            if (i == 0) {
                throw new IllegalStateException("No certificate found in " + pem);
            }
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(trust);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, tmf.getTrustManagers(), null);
            return context;
        } catch (IOException | GeneralSecurityException e) {
            throw new IllegalStateException("Cannot load Elasticsearch CA certificate " + pem, e);
        }
    }
}
