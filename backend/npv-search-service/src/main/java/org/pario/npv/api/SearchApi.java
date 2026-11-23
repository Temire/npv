package org.pario.npv.api;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.config.security.JwtService;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.dto.PublicSearchResult;
import org.pario.npv.dto.DetailedSearchReport;
import org.pario.npv.model.UserMonthlySearchTracking;
import org.pario.npv.service.SearchService;
import org.pario.npv.service.UserSearchTrackingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.HashMap;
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

    private final org.pario.npv.service.PaidSearchReportService paidSearchReportService;

    @PostMapping("/index")
    public String indexProperty(@RequestParam String id, @RequestBody Map<String, Object> propertyData,
                                HttpServletRequest request) throws IOException {
        requirePlatformAdmin(request);
        propertySearchService.indexProperty(id, propertyData);
        return "Property indexed successfully";
    }

    @GetMapping("/properties")
    public ResponseEntity<List<PublicSearchResult>> searchProperties(
            @RequestParam String keyword,
            HttpServletRequest request
    ) throws IOException {
        if (!isTokenValid(request)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        String username = extractUsername(request);

        log.debug("Search request from username={}, keyword={}", username, keyword);

        Map<String, String> searchParams = new HashMap<>();
        searchParams.put("keyword", keyword);

        // Perform search (this will automatically track the search)
        List<PropertyAsset> results = propertySearchService.searchProperties(searchParams, username);

        return ResponseEntity.ok(results.stream().map(asset -> PublicSearchResult.builder()
                .city(asset.getCity()).lgaOrProvince(asset.getLgaOrProvince()).build()).toList());
    }

    /** Returns a full report only after management confirms this user's payment. */
    @GetMapping("/report")
    public ResponseEntity<DetailedSearchReport> getPaidReport(
            @RequestParam String keyword,
            @RequestParam String paymentReference,
            HttpServletRequest request
    ) {
        String token = extractJwtFromRequest(request);
        String username = extractUsername(request);
        if (token == null || username == null || username.isBlank() || !isTokenValid(request)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        return ResponseEntity.ok(paidSearchReportService.getOrIssueReport(keyword, paymentReference, username, "Bearer " + token));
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
