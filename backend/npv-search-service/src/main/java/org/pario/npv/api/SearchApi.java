package org.pario.npv.api;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.config.security.JwtService;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.dto.PublicSearchResult;
import org.pario.npv.dto.DetailedSearchReport;
import org.pario.npv.dto.EntitlementView;
import org.pario.npv.dto.PaidSearchResponse;
import org.pario.npv.model.UserMonthlySearchTracking;
import org.pario.npv.service.SearchService;
import org.pario.npv.service.UserSearchTrackingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/*
 * Created by Temire - 10/08/2024 (13:45)
 */
@Slf4j
@RequestMapping("/api/v1/search")
@RestController
@RequiredArgsConstructor
public class SearchApi {

    private final SearchService propertySearchService;

    private final UserSearchTrackingService trackingService;

    private final JwtService jwtService;

    private final org.pario.npv.service.PaidSearchService paidSearchService;

    /** Header the document service presents when it maintains the index. */
    static final String INDEX_TOKEN_HEADER = "X-NPV-Index-Token";

    /** Shared service token the document service is configured with. Blank disables it. */
    @org.springframework.beans.factory.annotation.Value("${search.index.service-token:}")
    private String indexServiceToken;

    @PostMapping("/index")
    public String indexProperty(@RequestParam String id, @RequestBody Map<String, Object> propertyData,
                                HttpServletRequest request) throws IOException {
        requireIndexWriter(request);
        propertySearchService.indexProperty(id, propertyData);
        return "Property indexed successfully";
    }

    /**
     * Takes one property out of the index, so a deleted record stops being findable.
     *
     * <p>Admin-only, like indexing. Removing a property that is not in the index is not an
     * error: the caller's intent — "this must not be searchable" — is satisfied either way.
     */
    @DeleteMapping("/index/{id}")
    public ResponseEntity<Void> removeIndexedProperty(@PathVariable String id, HttpServletRequest request) {
        requireIndexWriter(request);
        propertySearchService.deleteProperty(id).join();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/properties")
    public ResponseEntity<List<PublicSearchResult>> searchProperties(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String certificateNumber,
            HttpServletRequest request
    ) throws IOException {
        if (!isTokenValid(request)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        String username = extractUsername(request);

        log.debug("Search request from username={}", username);

        // Perform search (this will automatically track the search)
        List<PropertyAsset> results;
        try {
            results = propertySearchService.searchProperties(keyword, certificateNumber, username);
        } catch (IllegalArgumentException missing) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, missing.getMessage());
        }

        return ResponseEntity.ok(results.stream().map(asset -> PublicSearchResult.builder()
                .city(asset.getCity()).lgaOrProvince(asset.getLgaOrProvince()).build()).toList());
    }

    /**
     * What the customer has paid for: the plan allowance or one-time purchase that a paid
     * search would draw on. Spends nothing.
     */
    @GetMapping("/entitlement")
    public ResponseEntity<EntitlementView> myEntitlement(HttpServletRequest request) {
        return ResponseEntity.ok(paidSearchService.entitlement(requireBearer(request)));
    }

    /**
     * Runs one paid search: up to the purchased number of results, charged once.
     *
     * <p>{@code requestKey} identifies the customer's attempt. Sending the same key again
     * finishes or re-reads that same search rather than buying another, which is what makes
     * a retry after a dropped connection safe.
     */
    @PostMapping("/paid")
    public ResponseEntity<PaidSearchResponse> runPaidSearch(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String certificateNumber,
            @RequestParam(required = false) String requestKey,
            HttpServletRequest request
    ) {
        String authorization = requireBearer(request);
        return ResponseEntity.ok(paidSearchService.search(
                keyword, certificateNumber, requestKey, extractUsername(request), authorization));
    }

    /**
     * The single report of a paid search's results. Bound to that search and its owner, so it
     * cannot be pointed at another search, another keyword or another customer.
     */
    @GetMapping("/report")
    public ResponseEntity<DetailedSearchReport> getPaidReport(
            @RequestParam String searchId,
            HttpServletRequest request
    ) {
        String authorization = requireBearer(request);
        return ResponseEntity.ok(paidSearchService.report(searchId, extractUsername(request), authorization));
    }

    @PostMapping("/track/{propertyId}")
    public String trackSearch(@PathVariable String propertyId, HttpServletRequest request) throws IOException {
        if (!isTokenValid(request)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        propertySearchService.trackSearch(propertyId);
        return "Search tracked successfully";
    }

    /**
     * Get user's overall search histroy
     */
    @GetMapping("/statistics/user")
    public ResponseEntity<List<UserMonthlySearchTracking>> getMySearchStatistics(HttpServletRequest request) {
        String username = extractUsername(request);
        if (username == null || username.isBlank() || !isTokenValid(request)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        List<UserMonthlySearchTracking> history = trackingService.getUserSearchHistory(username);
        return ResponseEntity.ok(history);
    }

    /**
     * Get user's search history for a specific year.
     */
    @GetMapping("/statistics/me/{year}")
    public ResponseEntity<List<UserMonthlySearchTracking>> getMySearchStatisticsForYear(
            @PathVariable Integer year,
            HttpServletRequest request
    ) {
        String username = extractUsername(request);
        if (username == null || username.isBlank() || !isTokenValid(request)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        List<UserMonthlySearchTracking> history = trackingService.getUserSearchHistoryForYear(username, year);
        return ResponseEntity.ok(history);
    }

    /**
     * Get top searchers for a specific month (admin endpoint).
     */
    @GetMapping("/statistics/top/{year}/{month}")
    public ResponseEntity<List<UserMonthlySearchTracking>> getTopSearchers(
            @PathVariable Integer year,
            @PathVariable Integer month,
            HttpServletRequest request
    ) {
        requirePlatformAdmin(request);
        List<UserMonthlySearchTracking> topSearchers = trackingService.getTopSearchersForMonth(year, month);
        return ResponseEntity.ok(topSearchers);
    }

    // HELPER METHODS

    /**
     * The caller's own bearer header, checked. It is forwarded to the management service so
     * entitlements are always spent as the authenticated customer.
     */
    private String requireBearer(HttpServletRequest request) {
        String token = extractJwtFromRequest(request);
        String username = extractUsername(request);
        if (token == null || username == null || username.isBlank() || !isTokenValid(request)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        return "Bearer " + token;
    }

    /**
     * Who may change what is searchable.
     *
     * <p>Two callers legitimately write to the index, and neither is a customer:
     * <ul>
     *   <li>a platform admin, by hand;</li>
     *   <li>the document service, when a property is approved, when its owner changes public
     *       search consent, and when it is deleted. Those last two are the owner's decision but
     *       not the owner's privilege, so the document service presents a configured service
     *       token of its own rather than the customer's bearer.</li>
     * </ul>
     *
     * <p>The service token is only accepted when one is configured. An empty setting means the
     * header is ignored entirely, so a missing configuration cannot leave the index writable.
     */
    private void requireIndexWriter(HttpServletRequest request) {
        String presented = request.getHeader(INDEX_TOKEN_HEADER);
        if (indexServiceToken != null && !indexServiceToken.isBlank()
                && presented != null && !presented.isBlank()
                && java.security.MessageDigest.isEqual(
                        presented.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        indexServiceToken.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            return;
        }
        requirePlatformAdmin(request);
    }

    private void requirePlatformAdmin(HttpServletRequest request) {
        String token = extractJwtFromRequest(request);
        if (token == null || token.isBlank() || !isTokenValid(request)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        if (!jwtService.hasAnyRole(token, "ROLE_ADMIN", "ROLE_SUPER_ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Platform admin access is required");
        }
    }

    private String extractUsername(HttpServletRequest request) {
        String token = extractJwtFromRequest(request);
        if (token != null) {
            return jwtService.extractUsername(token);
        }
        return null;
    }

    private String extractJwtFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    private boolean isTokenValid(HttpServletRequest request) {
        String token = extractJwtFromRequest(request);
        return token != null && jwtService.isTokenValid(token);
    }
}
