package org.pario.npv.service;


import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.search.Hit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.model.PropertyAsset;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/*
 * Created by Temire - 10/08/2024 (13:42)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {
    private final ElasticsearchClient client;
    private final ElasticsearchAsyncClient asyncClient;
    private final UserSearchTrackingService trackingService;

    public List<PropertyAsset> searchProperties(Map<String, String> searchParams, String username) throws IOException {
        // Build the query based on searchParams
        // Synchronous npv operation
        SearchRequest.Builder builder = new SearchRequest.Builder();
        builder.query(q -> q.bool(b -> {
            b.filter(f -> f.term(t -> t.field("publicSearchConsent").value(true)));
            searchParams.forEach((key, value) -> b.must(m -> m.match(mm -> mm.field(key).query(value))));
            return b;
        }));

        SearchResponse<PropertyAsset> response = client.search(builder.index("properties").build(), PropertyAsset.class);

        if (username != null && !username.isBlank()) {
            try {
                trackingService.trackSearchAtomic(username);
            } catch (Exception e) {
                log.error("Failed to track search for username={}", username, e);
            }
        }

        return response.hits().hits().stream()
                .map(Hit::source)
                .collect(Collectors.toList());
    }

    public CompletableFuture<UpdateResponse<PropertyAsset>> trackSearch(String propertyId) {
        // Asynchronous update operation to track npv
        return asyncClient.update(u -> u
                .index("properties")
                .id(propertyId)
                .script(script -> script.inline(s -> s.source("ctx._source.searchCount += 1"))),
                PropertyAsset.class
        ).thenApply(response -> {
            log.info("Search count updated for property ID: {}", propertyId);
            return response;
        }).exceptionally(ex -> {
            log.error("Failed to update npv count for property ID: {}", propertyId, ex);
            return null;
        });
    }

    public CompletableFuture<IndexResponse> saveProperty(PropertyAsset propertyAsset) {
        // Asynchronous save operation
        return asyncClient.index(i -> i
                .index("properties")
                .id(String.valueOf(propertyAsset.getId()))
                .document(propertyAsset)
        ).thenApply(response -> {
            log.info("Property asset saved with ID: {}", propertyAsset.getId());
            return response;
        }).exceptionally(ex -> {
            log.error("Failed to save property asset with ID: {}", propertyAsset.getId(), ex);
            return null;
        });
    }

    public CompletableFuture<DeleteResponse> deleteProperty(String propertyId) {
        // Asynchronous delete operation
        return asyncClient.delete(d -> d
                .index("properties")
                .id(propertyId)
        ).thenApply(response -> {
            log.info("Property asset deleted with ID: {}", propertyId);
            return response;
        }).exceptionally(ex -> {
            log.error("Failed to delete property asset with ID: {}", propertyId, ex);
            return null;
        });
    }

    public void indexProperty(String id, Map<String, Object> propertyData) {

    }
}
