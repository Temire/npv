package org.pario.npv.client.search;

import lombok.extern.slf4j.Slf4j;
import org.pario.npv.model.Certificate;
import org.pario.npv.model.PropertyAsset;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Puts an approved property into the search index.
 *
 * <p>Approval is the moment a property becomes something a buyer may find, so approval is what
 * publishes it. Nothing else in the system did this, which meant a paid search could only ever
 * return an empty result set.
 *
 * <p>Two deliberate choices:
 * <ul>
 *   <li><strong>Only what a search may see is sent.</strong> The index carries the property's
 *       location, title and certificate number. Buyer, seller and uploader party details stay in
 *       the document service, because the search index is read by a paid-search path that must
 *       not be able to leak them.</li>
 *   <li><strong>Indexing never fails an approval.</strong> A decision an admin has made and a
 *       customer has been emailed about must not be undone because Elasticsearch was briefly
 *       unreachable. A failure is logged and left for the admin re-index endpoint to repair.</li>
 * </ul>
 */
@Slf4j
@Component
public class SearchIndexClient {

    /** Header the search service accepts from this service when no admin is involved. */
    static final String INDEX_TOKEN_HEADER = "X-NPV-Index-Token";

    private final RestClient restClient;
    private final String serviceToken;

    public SearchIndexClient(@Value("${search-service.url:http://localhost:8595}") String baseUrl,
                             @Value("${search-service.index-token:}") String serviceToken) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.serviceToken = serviceToken;
    }

    /**
     * Indexes one approved property under its own id.
     *
     * @param authorization the approving admin's bearer header; the index endpoint is admin-only
     * @return true when the index accepted the property
     */
    public boolean index(PropertyAsset asset, Certificate certificate, String authorization) {
        if (asset == null || asset.getId() == null) {
            return false;
        }
        try {
            var request = restClient.post()
                    .uri(builder -> builder.path("/api/v1/search/index")
                            .queryParam("id", asset.getId())
                            .build())
                    .contentType(MediaType.APPLICATION_JSON);
            authorize(request, authorization)
                    .body(document(asset, certificate))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Indexed approved property {} for search", asset.getId());
            return true;
        } catch (Exception failure) {
            log.error("Approved property {} could not be indexed for search; "
                    + "it will not appear in search results until it is re-indexed", asset.getId(), failure);
            return false;
        }
    }

    /**
     * Presents both credentials this service may hold: the acting admin's bearer when there is
     * one, and this service's own index token for owner-driven changes where there is not.
     */
    private RestClient.RequestBodySpec authorize(RestClient.RequestBodySpec spec, String authorization) {
        if (authorization != null && !authorization.isBlank()) {
            spec = spec.header("Authorization", authorization);
        }
        if (serviceToken != null && !serviceToken.isBlank()) {
            spec = spec.header(INDEX_TOKEN_HEADER, serviceToken);
        }
        return spec;
    }

    /** Removes a property from the index, so a deleted or withdrawn record stops being findable. */
    public boolean remove(Long propertyId, String authorization) {
        if (propertyId == null) {
            return false;
        }
        try {
            restClient.delete()
                    .uri(builder -> builder.path("/api/v1/search/index/{id}").build(propertyId))
                    .headers(headers -> {
                        if (authorization != null && !authorization.isBlank()) {
                            headers.set("Authorization", authorization);
                        }
                        if (serviceToken != null && !serviceToken.isBlank()) {
                            headers.set(INDEX_TOKEN_HEADER, serviceToken);
                        }
                    })
                    .retrieve()
                    .toBodilessEntity();
            log.info("Removed property {} from the search index", propertyId);
            return true;
        } catch (Exception failure) {
            log.error("Property {} could not be removed from the search index", propertyId, failure);
            return false;
        }
    }

    /**
     * The searchable view of an approved property.
     *
     * <p>Field names match the search service's own property document, so a search filter and
     * this document cannot drift apart silently.
     */
    public Map<String, Object> document(PropertyAsset asset, Certificate certificate) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("id", asset.getId());
        document.put("userId", asset.getUserId());
        document.put("title", asset.getTitle());
        document.put("propertyAddress", asset.getPropertyAddress());
        document.put("city", asset.getCity());
        document.put("lgaOrProvince", asset.getLgaOrProvince());
        document.put("state", asset.getState());
        document.put("country", asset.getCountry());
        document.put("closestLandmark", asset.getClosestLandmark());
        document.put("cost", asset.getCost());
        document.put("dateOfTransaction", asset.getDateOfTransaction() == null
                ? null : asset.getDateOfTransaction().toString());
        document.put("approvalStatus", asset.getApprovalStatus() == null ? null : asset.getApprovalStatus().name());
        document.put("propertyTitle", asset.getPropertyTitle() == null ? null : asset.getPropertyTitle().name());
        document.put("propertyType", asset.getPropertyType() == null ? null : asset.getPropertyType().name());
        document.put("publicSearchConsent", asset.isPublicSearchConsent());
        document.put("certificateNo", certificate == null ? null : certificate.getCertificateNo());
        // Kept present and zeroed: the index's own search-count increment script updates this
        // field in place, and would fail on a document that did not have it.
        document.put("searchCount", 0);
        return document;
    }
}
