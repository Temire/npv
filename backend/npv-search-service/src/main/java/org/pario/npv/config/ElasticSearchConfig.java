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
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*
 * Created by Temire - 10/08/2024 (13:30)
 */
@Configuration
public class ElasticSearchConfig {

    @Value("${es.host}")
    String host;

    @Value("${es.port}")
    int port;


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

    @Bean
    public ElasticsearchClient elasticsearchClient() {
        RestClientBuilder builder = RestClient.builder(
                new HttpHost(host, port, "http")
        );
        ElasticsearchTransport transport = new RestClientTransport(
                builder.build(),
                mapper()
        );
        return new ElasticsearchClient(transport);
    }
    @Bean
    public ElasticsearchAsyncClient elasticsearchAsyncClient() {
        RestClientBuilder builder = RestClient.builder(
                new HttpHost(host, port, "http")
        );
        ElasticsearchTransport transport = new RestClientTransport(
                builder.build(),
                mapper()
        );
        return new ElasticsearchAsyncClient(transport);
    }

}
