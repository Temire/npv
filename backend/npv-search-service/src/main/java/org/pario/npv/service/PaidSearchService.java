package org.pario.npv.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.client.EntitlementClient;
import org.pario.npv.dto.DetailedSearchReport;
import org.pario.npv.dto.EntitlementView;
import org.pario.npv.dto.PaidSearchResponse;
import org.pario.npv.model.IssuedSearch;
import org.pario.npv.model.IssuedSearchReport;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.IssuedSearchStatus;
import org.pario.npv.repository.IssuedSearchReports;
import org.pario.npv.repository.IssuedSearches;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The paid half of search: one purchased search returning a capped set of results, and one
 * report of exactly those results.
 *
 * <p>Three things have to hold for this to be honest about money, and each is enforced here:
 * <ul>
 *   <li><strong>Nothing runs unpaid.</strong> The entitlement is spent in the management
 *       service, which owns the plans and purchases, before any result is returned.</li>
 *   <li><strong>One request spends once.</strong> The customer's request key is unique on the
 *       stored search, and the same key is the management service's idempotency key, so a
 *       retry after a lost response, or a double submit, completes the original search.</li>
 *   <li><strong>A report describes its own search.</strong> The result identity is stored and
 *       the report is built from it, bound to the search id and its owner. A report cannot be
 *       moved to another search, another keyword or another customer.</li>
 * </ul>
 */
@Slf4j
@Service
public class PaidSearchService {

    private final SearchService searchService;
    private final IssuedSearches issuedSearches;
    private final IssuedSearchReports issuedReports;
    private final EntitlementClient entitlements;
    private final ObjectMapper objectMapper;
    private final long fallbackResultCap;

    public PaidSearchService(SearchService searchService, IssuedSearches issuedSearches,
                             IssuedSearchReports issuedReports, EntitlementClient entitlements,
                             ObjectMapper objectMapper,
                             @Value("${search.paid.result-cap:10}") long fallbackResultCap) {
        this.searchService = searchService;
        this.issuedSearches = issuedSearches;
        this.issuedReports = issuedReports;
        this.entitlements = entitlements;
        this.objectMapper = objectMapper;
        this.fallbackResultCap = fallbackResultCap;
    }

    /** What the customer may do right now, straight from the service that holds the money. */
    public EntitlementView entitlement(String authorization) {
        return entitlements.entitlement(authorization);
    }

    // ------------------------------------------------------------------------ paid search

    public PaidSearchResponse search(String keyword, String requestKey, String userEmail, String authorization) {
        return search(keyword, null, requestKey, userEmail, authorization);
    }

    /**
     * Runs one paid search for a free-text term, a certificate of submission number, or both.
     *
     * <p>Either criterion on its own is a valid search: a term is how a buyer looks for a
     * property they know the location of, and a certificate number is how they check the one a
     * seller handed them.
     */
    public PaidSearchResponse search(String keyword, String certificateNumber, String requestKey,
                                     String userEmail, String authorization) {
        String term = keyword == null ? "" : keyword.trim();
        String certificate = certificateNumber == null ? "" : certificateNumber.trim();
        if (term.isEmpty() && certificate.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A search keyword or a certificate number is required");
        }
        if (userEmail == null || userEmail.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        String key = requestKey == null || requestKey.isBlank() ? UUID.randomUUID().toString() : requestKey.trim();

        IssuedSearch search = claim(key, term, certificate, userEmail);
        if (search.issued()) {
            return response(search, true,
                    "This request already bought a search; these are the results it returned.");
        }
        return complete(search, authorization);
    }

    /**
     * Finds or creates the search this request belongs to. The unique request key is what
     * makes a duplicate submit join the first search instead of buying a second one.
     */
    private IssuedSearch claim(String requestKey, String keyword, String certificateNumber, String userEmail) {
        Optional<IssuedSearch> existing = issuedSearches.findByRequestKey(requestKey);
        if (existing.isPresent()) {
            return validate(existing.get(), requestKey, keyword, certificateNumber, userEmail);
        }
        IssuedSearch search = new IssuedSearch();
        search.setId(UUID.randomUUID().toString());
        search.setRequestKey(requestKey);
        search.setUserEmail(userEmail);
        search.setKeyword(keyword);
        search.setCertificateNumber(certificateNumber.isEmpty() ? null : certificateNumber);
        search.setStatus(IssuedSearchStatus.CLAIMED);
        search.setCreatedAt(Instant.now());
        try {
            return issuedSearches.saveAndFlush(search);
        } catch (DataIntegrityViolationException raced) {
            // Two submits of the same request arrived together; the first one owns it.
            return validate(issuedSearches.findByRequestKey(requestKey)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "This search request could not be recorded. Please try again.")),
                    requestKey, keyword, certificateNumber, userEmail);
        }
    }

    private IssuedSearch validate(IssuedSearch search, String requestKey, String keyword,
                                  String certificateNumber, String userEmail) {
        if (!search.getUserEmail().equalsIgnoreCase(userEmail)) {
            // Deliberately not "belongs to someone else": that would confirm the key exists.
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This search request reference cannot be used. Start a new search.");
        }
        if (!search.getKeyword().equalsIgnoreCase(keyword)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This search request reference was already used for the search \"" + search.getKeyword()
                            + "\". Start a new search for a different keyword.");
        }
        String storedCertificate = search.getCertificateNumber() == null ? "" : search.getCertificateNumber();
        if (!storedCertificate.equalsIgnoreCase(certificateNumber)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This search request reference was already used with a different certificate number filter. "
                            + "Start a new search.");
        }
        log.debug("Reusing paid search {} for request key {}", search.getId(), requestKey);
        return search;
    }

    /** Spends the entitlement, runs the capped search, and stores what it returned. */
    private PaidSearchResponse complete(IssuedSearch search, String authorization) {
        EntitlementView paid = entitlements.consumeSearch(authorization, "search:" + search.getRequestKey());
        long cap = paid != null && paid.getResultCap() > 0 ? paid.getResultCap() : fallbackResultCap;
        search.setResultCap(cap);
        search.setEntitlementSource(paid == null ? null : paid.getSource());
        search.setPurchaseReference(paid == null ? null : paid.getPurchaseReference());
        issuedSearches.saveAndFlush(search);

        List<PropertyAsset> matches;
        try {
            matches = searchService
                    .searchPaidProperties(search.getKeyword(), search.getCertificateNumber(),
                            search.getUserEmail(), (int) cap)
                    .stream()
                    .filter(java.util.Objects::nonNull)
                    .filter(PropertyAsset::isPublicSearchConsent)
                    .limit(cap)
                    .toList();
        } catch (Exception failed) {
            log.error("Paid search {} could not be run after its allowance was spent", search.getId(), failed);
            // The allowance is already spent, so the customer must not have to pay again:
            // repeating the request with the same reference finishes this same search.
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Search is temporarily unavailable. Retry this same request to finish it; "
                            + "it will not be charged twice.");
        }

        List<PaidSearchResponse.PaidSearchResult> results = matches.stream().map(this::toResult).toList();
        search.setResults(matches.stream().map(PropertyAsset::getId).toList());
        search.setResultsJson(write(results, "search results"));
        search.setStatus(IssuedSearchStatus.ISSUED);
        search.setIssuedAt(Instant.now());
        issuedSearches.saveAndFlush(search);
        return response(search, false, null);
    }

    // ------------------------------------------------------------------------ paid report

    /**
     * Issues the one report that belongs to a paid search, or returns the one already issued.
     */
    public DetailedSearchReport report(String searchId, String userEmail, String authorization) {
        if (searchId == null || searchId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A search reference is required");
        }
        if (userEmail == null || userEmail.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        IssuedSearch search = issuedSearches.findByIdAndUserEmailIgnoreCase(searchId.trim(), userEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No paid search with that reference was found on this account"));
        if (!search.issued()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "That search did not finish, so there are no results to report on. Run the search again first.");
        }

        // An issued report stays available to its original payer, including after a seller
        // later withdraws public-search consent, and is never charged for twice.
        Optional<IssuedSearchReport> issued = issuedReports
                .findBySearchIdAndUserEmailIgnoreCase(search.getId(), userEmail);
        if (issued.isPresent()) {
            return read(issued.get());
        }

        // Built before the allowance is spent: a customer should not pay for a report that
        // could not be produced.
        List<DetailedSearchReport.PropertyDetails> details = details(search);
        entitlements.consumeReport(authorization, "report:" + search.getId());

        Instant issuedAt = Instant.now();
        DetailedSearchReport report = DetailedSearchReport.builder()
                .searchId(search.getId())
                .paymentReference(search.getPurchaseReference())
                .keyword(search.getKeyword())
                .certificateNumber(search.getCertificateNumber())
                .issuedAt(issuedAt)
                .results(details)
                .build();
        IssuedSearchReport snapshot = new IssuedSearchReport();
        snapshot.setSearchId(search.getId());
        snapshot.setUserEmail(search.getUserEmail());
        snapshot.setKeyword(search.getKeyword());
        snapshot.setPaymentReference(search.getPurchaseReference());
        snapshot.setIssuedAt(issuedAt);
        snapshot.setReportJson(write(report, "issued report"));
        try {
            issuedReports.saveAndFlush(snapshot);
        } catch (DataIntegrityViolationException raced) {
            // Two downloads at once: the report allowance was only spent once, because the
            // management service keys the spend on this search id.
            return issuedReports.findBySearchIdAndUserEmailIgnoreCase(search.getId(), userEmail)
                    .map(this::read).orElse(report);
        }
        search.setReportIssuedAt(issuedAt);
        issuedSearches.save(search);
        return report;
    }

    /** The stored results, re-read in full, in the order the paid search returned them. */
    private List<DetailedSearchReport.PropertyDetails> details(IssuedSearch search) {
        List<Long> ids = search.results();
        if (ids.isEmpty()) {
            return List.of();
        }
        List<PropertyAsset> assets;
        try {
            assets = searchService.findPropertiesByIds(ids);
        } catch (Exception failed) {
            log.error("Could not read the results of paid search {}", search.getId(), failed);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The report is temporarily unavailable. No report allowance has been used; please retry.");
        }
        if (assets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The report is temporarily unavailable. No report allowance has been used; please retry.");
        }
        Map<Long, PropertyAsset> byId = new LinkedHashMap<>();
        assets.forEach(asset -> byId.put(asset.getId(), asset));
        // Mapped in the stored order, so the report lists the results as they were bought.
        return ids.stream()
                .map(byId::get)
                .filter(java.util.Objects::nonNull)
                .map(this::toDetails)
                .toList();
    }

    // ---------------------------------------------------------------------------- mapping

    private PaidSearchResponse response(IssuedSearch search, boolean replay, String message) {
        return PaidSearchResponse.builder()
                .searchId(search.getId())
                .keyword(search.getKeyword())
                .certificateNumber(search.getCertificateNumber())
                .issuedAt(search.getIssuedAt())
                .resultCap(search.getResultCap())
                .resultCount(search.getResultCount())
                .entitlementSource(search.getEntitlementSource())
                .purchaseReference(search.getPurchaseReference())
                .reportAvailable(search.getReportIssuedAt() == null)
                .alreadyIssued(replay)
                .message(message)
                .results(storedResults(search))
                .build();
    }

    private List<PaidSearchResponse.PaidSearchResult> storedResults(IssuedSearch search) {
        if (search.getResultsJson() == null || search.getResultsJson().isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(search.getResultsJson(),
                    new TypeReference<List<PaidSearchResponse.PaidSearchResult>>() { });
        } catch (Exception unreadable) {
            throw new IllegalStateException("Could not read the stored results of search " + search.getId(),
                    unreadable);
        }
    }

    private PaidSearchResponse.PaidSearchResult toResult(PropertyAsset asset) {
        return PaidSearchResponse.PaidSearchResult.builder()
                .id(asset.getId())
                .title(asset.getTitle())
                .certificateNo(asset.getCertificateNo())
                .city(asset.getCity())
                .lgaOrProvince(asset.getLgaOrProvince())
                .state(asset.getState())
                .country(asset.getCountry())
                .propertyTitle(asset.getPropertyTitle() == null ? null : asset.getPropertyTitle().name())
                .propertyType(asset.getPropertyType() == null ? null : asset.getPropertyType().name())
                .build();
    }

    private DetailedSearchReport.PropertyDetails toDetails(PropertyAsset asset) {
        return DetailedSearchReport.PropertyDetails.builder()
                .id(asset.getId()).title(asset.getTitle()).certificateNo(asset.getCertificateNo())
                .buyerFirstName(asset.getBuyerFirstName()).buyerLastName(asset.getBuyerLastName())
                .buyerAddress(asset.getBuyerAddress())
                .sellerFirstName(asset.getSellerFirstName()).sellerLastName(asset.getSellerLastName())
                .sellerAddress(asset.getSellerAddress())
                .propertyAddress(asset.getPropertyAddress()).cost(asset.getCost()).city(asset.getCity())
                .lgaOrProvince(asset.getLgaOrProvince()).state(asset.getState()).country(asset.getCountry())
                .closestLandmark(asset.getClosestLandmark()).uploadedBy(asset.getUploadedBy())
                .uploaderName(asset.getUploaderName()).uploaderAddress(asset.getUploaderAddress())
                .relationshipToParties(asset.getRelationshipToParties())
                .dateOfTransaction(asset.getDateOfTransaction())
                .approvalStatus(asset.getApprovalStatus()).propertyTitle(asset.getPropertyTitle())
                .propertyType(asset.getPropertyType()).documentsToResubmit(asset.getDocumentsToResubmit())
                .build();
    }

    private String write(Object value, String what) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception failed) {
            throw new IllegalStateException("Could not save " + what, failed);
        }
    }

    private DetailedSearchReport read(IssuedSearchReport snapshot) {
        try {
            return objectMapper.readValue(snapshot.getReportJson(), DetailedSearchReport.class);
        } catch (Exception failed) {
            throw new IllegalStateException("Could not read issued report " + snapshot.getSearchId(), failed);
        }
    }
}
