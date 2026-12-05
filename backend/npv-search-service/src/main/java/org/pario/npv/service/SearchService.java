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

    /** Where a free-text search term is looked for. Party details are never searchable. */
    private static final List<String> SEARCHABLE_FIELDS = List.of(
            "title", "propertyAddress", "city", "lgaOrProvince", "state", "country", "closestLandmark");

    private final ElasticsearchClient client;
    private final ElasticsearchAsyncClient asyncClient;
    private final UserSearchTrackingService trackingService;

    /** Search history is a side record: a failure there must not fail the paid search. */
    private void track(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        try {
            trackingService.trackSearchAtomic(username);
        } catch (Exception e) {
            log.error("Failed to track search for username={}", username, e);
        }
    }

    /**
     * Runs one paid search for a free-text term and returns at most {@code size} matches.
     *
     * <p>The term is matched against the fields a property actually carries — its title,
     * address and location — rather than against a field named after the parameter. A paid
     * search is sold as "up to N results", so the cap is applied in the query: the customer
     * is not charged for building a larger set than they bought.
     */
    /**
     * Runs one paid search and returns at most {@code size} matches.
     *
     * <p>Two criteria, either or both: a free-text {@code term}, and a
     * {@code certificateNumber}. The term is matched against the fields a property actually
     * carries — its title, address and location — rather than against a field named after the
     * parameter. The certificate number is matched exactly, because it identifies one approved
     * submission; a fuzzy match there would return other people's property.
     *
     * <p>A paid search is sold as "up to N results", so the cap is applied in the query: the
     * customer is not charged for building a larger set than they bought.
     */
    public List<PropertyAsset> searchPaidProperties(String term, String certificateNumber, String username, int size)
            throws IOException {
        String text = term == null ? "" : term.trim();
        String certificate = certificateNumber == null ? "" : certificateNumber.trim();
        if (text.isEmpty() && certificate.isEmpty()) {
            throw new IllegalArgumentException("A search term or a certificate number is required");
        }
        SearchResponse<PropertyAsset> response = client.search(request -> request
                        .index("properties")
                        .size(Math.max(1, size))
                        .query(q -> q.bool(b -> {
                            b.filter(f -> f.term(t -> t.field("publicSearchConsent").value(true)));
                            if (!certificate.isEmpty()) {
                                b.filter(certificateFilter(certificate));
                            }
                            if (!text.isEmpty()) {
                                b.must(m -> m.multiMatch(match -> match
                                        .query(text)
                                        .fields(SEARCHABLE_FIELDS)));
                            }
                            return b;
                        })),
                PropertyAsset.class);
        track(username);
        return response.hits().hits().stream()
                .map(Hit::source)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Exact, case-insensitive match on a certificate of submission number.
     *
     * <p>Matched on the untouched keyword sub-field rather than the analysed text field: a
     * number like {@code NPV-20261203-AB12CD34} would otherwise be split into parts, and a
     * search for one certificate would return every certificate issued the same day.
     */
    private co.elastic.clients.elasticsearch._types.query_dsl.Query certificateFilter(String certificateNumber) {
        return co.elastic.clients.elasticsearch._types.query_dsl.Query.of(q -> q
                .term(t -> t.field("certificateNo.keyword")
                        .value(certificateNumber)
                        .caseInsensitive(true)));
    }

    /**
     * The free teaser search: the same criteria as a paid search, but the caller only sees how
     * many properties match and roughly where they are.
     *
     * <p>This used to match the term against a field literally named "keyword", which no
     * property record carries, so it could never match anything. It now uses the same searchable
     * fields and the same exact certificate-number filter as the paid search, so the free count
     * and the paid results agree with each other.
     */
    public List<PropertyAsset> searchProperties(String term, String certificateNumber, String username)
            throws IOException {
        String text = term == null ? "" : term.trim();
        String certificate = certificateNumber == null ? "" : certificateNumber.trim();
        if (text.isEmpty() && certificate.isEmpty()) {
            throw new IllegalArgumentException("A search term or a certificate number is required");
        }
        SearchRequest.Builder builder = new SearchRequest.Builder();
        builder.query(q -> q.bool(b -> {
            b.filter(f -> f.term(t -> t.field("publicSearchConsent").value(true)));
            if (!certificate.isEmpty()) {
                b.filter(certificateFilter(certificate));
            }
            if (!text.isEmpty()) {
                b.must(m -> m.multiMatch(match -> match.query(text).fields(SEARCHABLE_FIELDS)));
            }
            return b;
        }));

        SearchResponse<PropertyAsset> response = client.search(builder.index("properties").build(), PropertyAsset.class);

        track(username);

        return response.hits().hits().stream()
                .map(Hit::source)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Re-reads exactly the properties a paid search returned, by id.
     *
     * <p>The paid report is built from this rather than from a fresh search, so it describes
     * the results that were bought even if the index has moved on since.
     */
    public List<PropertyAsset> findPropertiesByIds(List<Long> ids) throws IOException {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<co.elastic.clients.elasticsearch._types.FieldValue> values = ids.stream()
                .map(co.elastic.clients.elasticsearch._types.FieldValue::of)
                .toList();
        SearchResponse<PropertyAsset> response = client.search(request -> request
                        .index("properties")
                        .size(ids.size())
                        .query(q -> q.terms(t -> t.field("id").terms(terms -> terms.value(values)))),
                PropertyAsset.class);
        return response.hits().hits().stream()
                .map(Hit::source)
                .filter(java.util.Objects::nonNull)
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

    /**
     * Puts one property into the searchable index under its own id.
     *
     * <p>This previously did nothing while the endpoint above it reported success, so an
     * indexing call was silently lost. It now writes the document and refreshes, because a
     * property that has just been approved should be findable immediately.
     *
     * <p>Note for the Board: no service currently calls this. Until something does — most
     * naturally property approval in the document service — the index stays empty and a paid
     * search returns no results. That pipeline is a separate decision, flagged, not assumed.
     */
    public void indexProperty(String id, Map<String, Object> propertyData) {
        if (id == null || id.isBlank() || propertyData == null || propertyData.isEmpty()) {
            throw new IllegalArgumentException("A property id and document are required to index a property");
        }
        try {
            client.index(request -> request
                    .index("properties")
                    .id(id)
                    .document(propertyData)
                    .refresh(co.elastic.clients.elasticsearch._types.Refresh.True));
        } catch (IOException failure) {
            log.error("Could not index property {}", id, failure);
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "Property could not be indexed");
        }
    }
}
