package org.pario.npv.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pario.npv.client.EntitlementClient;
import org.pario.npv.dto.EntitlementView;
import org.pario.npv.model.IssuedSearch;
import org.pario.npv.model.IssuedSearchReport;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.IssuedSearchStatus;
import org.pario.npv.repository.IssuedSearchReports;
import org.pario.npv.repository.IssuedSearches;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

/**
 * The Board's paid-search rules, from the search side: nothing runs unpaid, a retry is not a
 * second purchase, the result count is what was bought, and a report belongs to one search
 * and one owner.
 */
class PaidSearchServiceTest {

    private static final String EMAIL = "customer@pario.ng";
    private static final String BEARER = "Bearer token";

    private final SearchService searchService = mock(SearchService.class);
    private final IssuedSearches searches = mock(IssuedSearches.class);
    private final IssuedSearchReports reports = mock(IssuedSearchReports.class);
    private final EntitlementClient entitlements = mock(EntitlementClient.class);
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final PaidSearchService service =
            new PaidSearchService(searchService, searches, reports, entitlements, objectMapper, 10);

    private final List<IssuedSearch> stored = new ArrayList<>();

    PaidSearchServiceTest() {
        when(searches.saveAndFlush(any())).thenAnswer(call -> {
            IssuedSearch saved = call.getArgument(0);
            stored.add(saved);
            return saved;
        });
        when(searches.save(any())).thenAnswer(call -> call.getArgument(0));
        when(searches.findByRequestKey(anyString())).thenReturn(Optional.empty());
        when(reports.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    private EntitlementView paidFor(long cap) {
        EntitlementView view = new EntitlementView();
        view.setSource("ONE_TIME_PURCHASE");
        view.setPurchaseReference("ref-55");
        view.setResultCap(cap);
        view.setSearchAvailable(true);
        when(entitlements.consumeSearch(eq(BEARER), anyString())).thenReturn(view);
        when(entitlements.consumeReport(eq(BEARER), anyString())).thenReturn(view);
        return view;
    }

    private PropertyAsset asset(long id) {
        return PropertyAsset.builder().id(id).title("Deed " + id).city("Ikeja").lgaOrProvince("Ikeja")
                .state("Lagos").country("Nigeria").buyerFirstName("Ada").sellerFirstName("Obi")
                .publicSearchConsent(true).build();
    }

    private void indexHolds(int count) throws Exception {
        List<PropertyAsset> assets = LongStream.rangeClosed(1, count).mapToObj(this::asset).toList();
        when(searchService.searchPaidProperties(anyString(), any(), any(), anyInt())).thenAnswer(call -> {
            Integer size = call.getArgument(3);
            return size == null ? assets : assets.stream().limit(size).toList();
        });
    }

    private IssuedSearch issuedSearch(String id, String requestKey, String email, List<Long> results) {
        IssuedSearch search = new IssuedSearch();
        search.setId(id);
        search.setRequestKey(requestKey);
        search.setUserEmail(email);
        search.setKeyword("ikeja");
        search.setStatus(IssuedSearchStatus.ISSUED);
        search.setResultCap(10);
        search.setEntitlementSource("ONE_TIME_PURCHASE");
        search.setPurchaseReference("ref-55");
        search.setResults(results);
        search.setResultsJson("[]");
        search.setCreatedAt(Instant.now().minusSeconds(60));
        search.setIssuedAt(Instant.now().minusSeconds(30));
        return search;
    }

    // -------------------------------------------------------------------- nothing runs unpaid

    @Test void searchIsNotRunWhenNothingHasBeenPaidFor() throws Exception {
        when(entitlements.consumeSearch(eq(BEARER), anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Buy a search first"));

        var refused = assertThrows(ResponseStatusException.class,
                () -> service.search("ikeja", "req-1", EMAIL, BEARER));

        assertEquals(HttpStatus.PAYMENT_REQUIRED, refused.getStatusCode());
        verify(searchService, never()).searchPaidProperties(anyString(), any(), any(), anyInt());
        assertTrue(stored.stream().noneMatch(IssuedSearch::issued));
    }

    @Test void keywordIsRequired() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.search("  ", "req-1", EMAIL, BEARER)).getStatusCode());
        verifyNoInteractions(entitlements);
    }

    // ------------------------------------------------------------------------- result cap

    @Test void searchReturnsAtMostWhatWasPaidFor() throws Exception {
        paidFor(10);
        indexHolds(25);

        var response = service.search("ikeja", "req-cap", EMAIL, BEARER);

        assertEquals(10, response.getResultCount());
        assertEquals(10, response.getResults().size());
        assertEquals(10, response.getResultCap());
        ArgumentCaptor<Integer> size = ArgumentCaptor.forClass(Integer.class);
        verify(searchService).searchPaidProperties(eq("ikeja"), isNull(), eq(EMAIL), size.capture());
        assertEquals(10, size.getValue());
        IssuedSearch persisted = stored.get(stored.size() - 1);
        assertEquals(IssuedSearchStatus.ISSUED, persisted.getStatus());
        assertEquals(10, persisted.results().size());
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L), persisted.results());
    }

    @Test void aPlanWithASmallerCapGetsThatSmallerCap() throws Exception {
        paidFor(3);
        indexHolds(25);

        var response = service.search("ikeja", "req-small", EMAIL, BEARER);

        assertEquals(3, response.getResultCount());
        assertEquals(List.of(1L, 2L, 3L), stored.get(stored.size() - 1).results());
    }

    @Test void theSpendIsKeyedOnTheCustomersRequest() throws Exception {
        paidFor(10);
        indexHolds(2);

        service.search("ikeja", "req-key", EMAIL, BEARER);

        verify(entitlements).consumeSearch(BEARER, "search:req-key");
    }

    // ----------------------------------------------------------------------- retry safety

    @Test void repeatingAnIssuedRequestReturnsTheSameResultsWithoutSpendingAgain() throws Exception {
        IssuedSearch already = issuedSearch("s-1", "req-done", EMAIL, List.of(4L, 5L));
        when(searches.findByRequestKey("req-done")).thenReturn(Optional.of(already));

        var response = service.search("ikeja", "req-done", EMAIL, BEARER);

        assertTrue(response.isAlreadyIssued());
        assertEquals("s-1", response.getSearchId());
        verifyNoInteractions(entitlements);
        verify(searchService, never()).searchPaidProperties(anyString(), any(), any(), anyInt());
    }

    @Test void interruptedSearchFinishesOnRetryWithoutBuyingASecondSearch() throws Exception {
        IssuedSearch claimed = new IssuedSearch();
        claimed.setId("s-2");
        claimed.setRequestKey("req-interrupted");
        claimed.setUserEmail(EMAIL);
        claimed.setKeyword("ikeja");
        claimed.setStatus(IssuedSearchStatus.CLAIMED);
        claimed.setCreatedAt(Instant.now().minusSeconds(5));
        when(searches.findByRequestKey("req-interrupted")).thenReturn(Optional.of(claimed));
        paidFor(10);
        indexHolds(2);

        var response = service.search("ikeja", "req-interrupted", EMAIL, BEARER);

        assertEquals("s-2", response.getSearchId());
        assertEquals(2, response.getResultCount());
        // Same operation key as the interrupted attempt, so management charges once.
        verify(entitlements).consumeSearch(BEARER, "search:req-interrupted");
        verify(searches, never()).findByRequestKey("other");
    }

    @Test void searchThatFailsAfterChargingTellsTheCustomerToRetryTheSameRequest() throws Exception {
        paidFor(10);
        when(searchService.searchPaidProperties(anyString(), any(), any(), anyInt()))
                .thenThrow(new java.io.IOException("elasticsearch down"));

        var failed = assertThrows(ResponseStatusException.class,
                () -> service.search("ikeja", "req-broken", EMAIL, BEARER));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, failed.getStatusCode());
        assertTrue(failed.getReason().contains("not be charged twice"));
        IssuedSearch claimed = stored.get(stored.size() - 1);
        assertEquals(IssuedSearchStatus.CLAIMED, claimed.getStatus());
        assertEquals(10, claimed.getResultCap());
    }

    @Test void anotherCustomerCannotUseSomebodyElsesRequestReference() {
        when(searches.findByRequestKey("req-theirs"))
                .thenReturn(Optional.of(issuedSearch("s-3", "req-theirs", "someone@pario.ng", List.of(1L))));

        var refused = assertThrows(ResponseStatusException.class,
                () -> service.search("ikeja", "req-theirs", EMAIL, BEARER));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
        verifyNoInteractions(entitlements);
    }

    @Test void oneRequestReferenceCannotBeStretchedOverASecondKeyword() {
        when(searches.findByRequestKey("req-done"))
                .thenReturn(Optional.of(issuedSearch("s-4", "req-done", EMAIL, List.of(1L))));

        var refused = assertThrows(ResponseStatusException.class,
                () -> service.search("victoria island", "req-done", EMAIL, BEARER));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
        verifyNoInteractions(entitlements);
    }

    // ----------------------------------------------------------- certificate number filter

    @Test void aCertificateNumberOnItsOwnIsAValidPaidSearch() throws Exception {
        paidFor(10);
        indexHolds(1);

        var response = service.search(null, "NPV-20261203-AB12CD34", "req-cert", EMAIL, BEARER);

        assertEquals("NPV-20261203-AB12CD34", response.getCertificateNumber());
        assertEquals(1, response.getResultCount());
        verify(searchService).searchPaidProperties(eq(""), eq("NPV-20261203-AB12CD34"), eq(EMAIL), anyInt());
        assertEquals("NPV-20261203-AB12CD34", stored.get(stored.size() - 1).getCertificateNumber());
    }

    @Test void aCertificateNumberNarrowsAKeywordSearch() throws Exception {
        paidFor(10);
        indexHolds(1);

        service.search("ikeja", "NPV-20261203-AB12CD34", "req-both", EMAIL, BEARER);

        verify(searchService).searchPaidProperties(eq("ikeja"), eq("NPV-20261203-AB12CD34"), eq(EMAIL), anyInt());
    }

    @Test void neitherAKeywordNorACertificateNumberIsRefusedBeforeAnythingIsSpent() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.search("  ", "  ", "req-empty", EMAIL, BEARER)).getStatusCode());
        verifyNoInteractions(entitlements);
    }

    @Test void oneRequestReferenceCannotBeStretchedOverASecondCertificateNumber() {
        IssuedSearch already = issuedSearch("s-cert", "req-cert-done", EMAIL, List.of(1L));
        already.setCertificateNumber("NPV-20261203-AB12CD34");
        when(searches.findByRequestKey("req-cert-done")).thenReturn(Optional.of(already));

        var refused = assertThrows(ResponseStatusException.class,
                () -> service.search("ikeja", "NPV-20261203-ZZ99YY88", "req-cert-done", EMAIL, BEARER));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
        assertTrue(refused.getReason().contains("certificate number"));
        verifyNoInteractions(entitlements);
    }

    @Test void droppingTheCertificateFilterFromAPaidRequestIsAlsoADifferentSearch() {
        IssuedSearch already = issuedSearch("s-cert2", "req-cert-drop", EMAIL, List.of(1L));
        already.setCertificateNumber("NPV-20261203-AB12CD34");
        when(searches.findByRequestKey("req-cert-drop")).thenReturn(Optional.of(already));

        var refused = assertThrows(ResponseStatusException.class,
                () -> service.search("ikeja", null, "req-cert-drop", EMAIL, BEARER));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
        verifyNoInteractions(entitlements);
    }

    @Test void theCertificateNumberOfAResultIsReportedBackSoItCanBeVerified() throws Exception {
        IssuedSearch search = issuedSearch("s-8", "req-cert-report", EMAIL, List.of(7L));
        search.setCertificateNumber("NPV-20261203-AB12CD34");
        when(searches.findByIdAndUserEmailIgnoreCase("s-8", EMAIL)).thenReturn(Optional.of(search));
        when(reports.findBySearchIdAndUserEmailIgnoreCase("s-8", EMAIL)).thenReturn(Optional.empty());
        when(searchService.findPropertiesByIds(List.of(7L))).thenReturn(List.of(
                PropertyAsset.builder().id(7L).title("Deed 7").certificateNo("NPV-20261203-AB12CD34")
                        .publicSearchConsent(true).build()));
        paidFor(10);

        var report = service.report("s-8", EMAIL, BEARER);

        assertEquals("NPV-20261203-AB12CD34", report.getCertificateNumber());
        assertEquals("NPV-20261203-AB12CD34", report.getResults().get(0).getCertificateNo());
    }

    // --------------------------------------------------------------------- report pairing

    @Test void reportDescribesTheStoredResultsRatherThanAFreshSearch() throws Exception {
        IssuedSearch search = issuedSearch("s-5", "req-report", EMAIL, List.of(7L, 3L));
        when(searches.findByIdAndUserEmailIgnoreCase("s-5", EMAIL)).thenReturn(Optional.of(search));
        when(reports.findBySearchIdAndUserEmailIgnoreCase("s-5", EMAIL)).thenReturn(Optional.empty());
        when(searchService.findPropertiesByIds(List.of(7L, 3L))).thenReturn(List.of(asset(7), asset(3)));
        paidFor(10);

        var report = service.report("s-5", EMAIL, BEARER);

        assertEquals("s-5", report.getSearchId());
        assertEquals(List.of(7L, 3L), report.getResults().stream()
                .map(result -> result.getId()).toList());
        assertEquals("Ada", report.getResults().get(0).getBuyerFirstName());
        verify(searchService).findPropertiesByIds(List.of(7L, 3L));
        verify(searchService, never()).searchPaidProperties(anyString(), any(), any(), anyInt());
        verify(entitlements).consumeReport(BEARER, "report:s-5");
    }

    @Test void reportForSomebodyElsesSearchIsNotFoundAndCostsNothing() {
        when(searches.findByIdAndUserEmailIgnoreCase("s-6", EMAIL)).thenReturn(Optional.empty());

        var refused = assertThrows(ResponseStatusException.class, () -> service.report("s-6", EMAIL, BEARER));

        assertEquals(HttpStatus.NOT_FOUND, refused.getStatusCode());
        verifyNoInteractions(entitlements);
    }

    @Test void reportIsRefusedUntilItsSearchHasActuallyRun() {
        IssuedSearch claimed = issuedSearch("s-7", "req-claim", EMAIL, List.of());
        claimed.setStatus(IssuedSearchStatus.CLAIMED);
        when(searches.findByIdAndUserEmailIgnoreCase("s-7", EMAIL)).thenReturn(Optional.of(claimed));

        var refused = assertThrows(ResponseStatusException.class, () -> service.report("s-7", EMAIL, BEARER));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
        verifyNoInteractions(entitlements);
    }

    @Test void downloadingTheReportAgainReturnsTheIssuedSnapshotWithoutSpendingAgain() throws Exception {
        IssuedSearch search = issuedSearch("s-8", "req-again", EMAIL, List.of(7L));
        when(searches.findByIdAndUserEmailIgnoreCase("s-8", EMAIL)).thenReturn(Optional.of(search));
        when(searchService.findPropertiesByIds(List.of(7L))).thenReturn(List.of(asset(7)));
        paidFor(10);
        when(reports.findBySearchIdAndUserEmailIgnoreCase("s-8", EMAIL)).thenReturn(Optional.empty());

        var first = service.report("s-8", EMAIL, BEARER);

        ArgumentCaptor<IssuedSearchReport> snapshot = ArgumentCaptor.forClass(IssuedSearchReport.class);
        verify(reports).saveAndFlush(snapshot.capture());
        when(reports.findBySearchIdAndUserEmailIgnoreCase("s-8", EMAIL))
                .thenReturn(Optional.of(snapshot.getValue()));

        var second = service.report("s-8", EMAIL, BEARER);

        assertEquals(first.getSearchId(), second.getSearchId());
        assertEquals(first.getResults().size(), second.getResults().size());
        verify(entitlements, times(1)).consumeReport(eq(BEARER), anyString());
        verify(searchService, times(1)).findPropertiesByIds(anyList());
    }

    @Test void reportIsNotChargedWhenItsResultsCannotBeRead() throws Exception {
        IssuedSearch search = issuedSearch("s-9", "req-missing", EMAIL, List.of(7L));
        when(searches.findByIdAndUserEmailIgnoreCase("s-9", EMAIL)).thenReturn(Optional.of(search));
        when(reports.findBySearchIdAndUserEmailIgnoreCase("s-9", EMAIL)).thenReturn(Optional.empty());
        when(searchService.findPropertiesByIds(List.of(7L))).thenReturn(List.of());

        var failed = assertThrows(ResponseStatusException.class, () -> service.report("s-9", EMAIL, BEARER));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, failed.getStatusCode());
        verify(entitlements, never()).consumeReport(anyString(), anyString());
    }

    @Test void unauthenticatedCallerIsRejectedBeforeAnySpend() {
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.search("ikeja", "req-1", null, BEARER)).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.report("s-1", null, BEARER)).getStatusCode());
        verifyNoInteractions(entitlements);
        verify(searches, never()).findByIdAndUserEmailIgnoreCase(anyString(), isNull());
    }
}

