package org.pario.npv.config;


import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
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


    @Bean
    public ElasticsearchClient elasticsearchClient() {
        RestClientBuilder builder = RestClient.builder(
                new HttpHost(host, port, "http")
        );
        ElasticsearchTransport transport = new RestClientTransport(
                builder.build(),
                new JacksonJsonpMapper()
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
                new JacksonJsonpMapper()
        );
        return new ElasticsearchAsyncClient(transport);
    }

}
