package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.model.EntitlementConsumption;
import org.pario.npv.model.SubscriptionCycleMapping;
import org.pario.npv.model.UserSubscription;
import org.pario.npv.model.enums.EntitlementKind;
import org.pario.npv.payment.SearchPayment;
import org.pario.npv.payment.SearchPayments;
import org.pario.npv.payment.enums.PaymentStatus;
import org.pario.npv.repo.EntitlementConsumptions;
import org.pario.npv.repo.SubscriptionCycleMappings;
import org.pario.npv.repo.UserSubscriptions;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * The paid-search rules the Board set: one search, a capped number of results, one report of
 * those results, and no way to get two for the price of one by retrying.
 */
class EntitlementServiceTest {

    private static final String EMAIL = "customer@pario.ng";

    private final UserSubscriptions subscriptions = mock(UserSubscriptions.class);
    private final SubscriptionCycleMappings cycles = mock(SubscriptionCycleMappings.class);
    private final SearchPayments payments = mock(SearchPayments.class);
    private final EntitlementConsumptions consumptions = mock(EntitlementConsumptions.class);
    private final EntitlementService service =
            new EntitlementService(subscriptions, cycles, payments, consumptions, 10, 10);

    private UserSubscription meteredPlan(long searchesUsed, long reportsUsed) {
        UserSubscription plan = new UserSubscription();
        plan.setId(21L);
        plan.setUserId(1L);
        plan.setActive(true);
        plan.setSubscriptionCycleId(3L);
        plan.setSearchAllowance(5);
        plan.setReportAllowance(5);
        plan.setSearchesUsed(searchesUsed);
        plan.setReportsUsed(reportsUsed);
        plan.setSubscriptionStartDate(Instant.now().minusSeconds(3600));
        plan.setSubscriptionEndDate(Instant.now().plusSeconds(86_400));
        when(subscriptions.findByUserIdAndActive(1L, true)).thenReturn(Optional.of(plan));
        when(subscriptions.findLockedActiveByUserId(1L)).thenReturn(Optional.of(plan));
        when(subscriptions.save(any())).thenAnswer(call -> call.getArgument(0));
        SubscriptionCycleMapping cycle = new SubscriptionCycleMapping();
        cycle.setId(3L);
        cycle.setSearchResultCap(10);
        when(cycles.findById(3L)).thenReturn(Optional.of(cycle));
        return plan;
    }

    private SearchPayment paidPurchase() {
        SearchPayment purchase = new SearchPayment();
        purchase.setId(55L);
        purchase.setReference("ref-55");
        purchase.setUserEmail(EMAIL);
        purchase.setStatus(PaymentStatus.SUCCESSFUL);
        purchase.setVerifiedAt(Instant.now().minusSeconds(60));
        purchase.setResultCap(10);
        when(subscriptions.findByUserIdAndActive(1L, true)).thenReturn(Optional.empty());
        when(subscriptions.findLockedActiveByUserId(1L)).thenReturn(Optional.empty());
        when(payments.findByUserEmailIgnoreCaseAndStatusOrderByVerifiedAtAsc(EMAIL, PaymentStatus.SUCCESSFUL))
                .thenReturn(List.of(purchase));
        when(payments.findLockedById(55L)).thenReturn(Optional.of(purchase));
        when(payments.save(any())).thenAnswer(call -> call.getArgument(0));
        return purchase;
    }

    private EntitlementConsumption recorded(EntitlementKind kind, String key, long userId, String email) {
        EntitlementConsumption record = new EntitlementConsumption();
        record.setOperationKey(key);
        record.setKind(kind);
        record.setUserId(userId);
        record.setUserEmail(email);
        record.setSource("ONE_TIME_PURCHASE");
        record.setPurchaseReference("ref-55");
        record.setResultCap(10);
        record.setConsumedAt(Instant.now());
        return record;
    }

    // ------------------------------------------------------------------ allowance enforcement

    @Test void searchSpendsOneOfThePlansAllowanceAndRecordsIt() {
        UserSubscription plan = meteredPlan(1, 0);

        var view = service.consumeSearch(1L, EMAIL, "search:abc");

        assertEquals(2, plan.getSearchesUsed());
        assertEquals(3, view.getSearchesRemaining());
        assertEquals(10, view.getResultCap());
        var saved = org.mockito.ArgumentCaptor.forClass(EntitlementConsumption.class);
        verify(consumptions).saveAndFlush(saved.capture());
        assertEquals("search:abc", saved.getValue().getOperationKey());
        assertEquals(EntitlementKind.SEARCH, saved.getValue().getKind());
        assertEquals(10, saved.getValue().getResultCap());
    }

    @Test void exhaustedPlanSearchAllowanceIsRefusedAndNothingIsRecorded() {
        meteredPlan(5, 0);

        var refused = assertThrows(ApplicationException.class,
                () -> service.consumeSearch(1L, EMAIL, "search:abc"));

        assertTrue(refused.getMessage().contains("search allowance"));
        verify(consumptions, never()).saveAndFlush(any());
        verify(subscriptions, never()).save(any());
    }

    @Test void exhaustedPlanReportAllowanceIsRefused() {
        meteredPlan(0, 5);

        assertThrows(ApplicationException.class, () -> service.consumeReportDownload(1L, EMAIL, "report:abc"));
        verify(subscriptions, never()).save(any());
    }

    @Test void customerWithNoPlanAndNoPurchaseCannotSearch() {
        when(subscriptions.findByUserIdAndActive(1L, true)).thenReturn(Optional.empty());
        when(subscriptions.findLockedActiveByUserId(1L)).thenReturn(Optional.empty());
        when(payments.findByUserEmailIgnoreCaseAndStatusOrderByVerifiedAtAsc(EMAIL, PaymentStatus.SUCCESSFUL))
                .thenReturn(List.of());

        var refused = assertThrows(ApplicationException.class,
                () -> service.consumeSearch(1L, EMAIL, "search:abc"));

        assertTrue(refused.getMessage().contains("No active plan"));
        verify(consumptions, never()).saveAndFlush(any());
    }

    @Test void spendingTakesTheAllowanceRowForUpdateFirst() {
        meteredPlan(0, 0);

        service.consumeSearch(1L, EMAIL, "search:lock");

        verify(subscriptions).findLockedActiveByUserId(1L);
    }

    // --------------------------------------------------------------- one-time purchase pairing

    @Test void oneTimePurchaseGivesOneSearchThenOneReportOfThoseResults() {
        SearchPayment purchase = paidPurchase();

        var afterSearch = service.consumeSearch(1L, EMAIL, "search:one");
        assertTrue(purchase.isSearchUsed());
        assertEquals(10, afterSearch.getResultCap());
        assertEquals("ref-55", afterSearch.getPurchaseReference());

        var afterReport = service.consumeReportDownload(1L, EMAIL, "report:one");
        assertTrue(purchase.isReportDownloaded());
        assertFalse(afterReport.isSearchAvailable());
        assertFalse(afterReport.isReportAvailable());

        verify(payments, times(2)).findLockedById(55L);
    }

    @Test void reportCannotBeTakenBeforeTheSearchItDescribes() {
        paidPurchase();

        var refused = assertThrows(ApplicationException.class,
                () -> service.consumeReportDownload(1L, EMAIL, "report:early"));

        assertTrue(refused.getMessage().contains("Run the search before"));
    }

    @Test void secondSearchOnTheSamePurchaseIsRefused() {
        SearchPayment purchase = paidPurchase();
        purchase.setSearchUsed(true);
        purchase.setSearchUsedAt(Instant.now());

        var refused = assertThrows(ApplicationException.class,
                () -> service.consumeSearch(1L, EMAIL, "search:second"));

        assertTrue(refused.getMessage().contains("already been used"));
    }

    @Test void secondReportOnTheSamePurchaseIsRefused() {
        SearchPayment purchase = paidPurchase();
        purchase.setSearchUsed(true);
        purchase.setReportDownloaded(true);

        assertThrows(ApplicationException.class, () -> service.consumeReportDownload(1L, EMAIL, "report:second"));
    }

    // ------------------------------------------------------------------------- retry safety

    @Test void retryWithTheSameOperationKeyDoesNotSpendTwice() {
        SearchPayment purchase = paidPurchase();
        when(consumptions.findByOperationKey("search:retry"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(recorded(EntitlementKind.SEARCH, "search:retry", 1L, EMAIL)));

        service.consumeSearch(1L, EMAIL, "search:retry");
        assertTrue(purchase.isSearchUsed());

        var replayed = service.consumeSearch(1L, EMAIL, "search:retry");

        assertEquals(10, replayed.getResultCap());
        assertEquals("ref-55", replayed.getPurchaseReference());
        assertTrue(replayed.getMessage().contains("Already counted"));
        verify(payments, times(1)).save(any());
        verify(consumptions, times(1)).saveAndFlush(any());
    }

    @Test void requestThatLosesTheRaceReportsTheWinnersOutcomeWithoutSpendingAgain() {
        SearchPayment purchase = paidPurchase();
        when(consumptions.findByOperationKey("search:race"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(recorded(EntitlementKind.SEARCH, "search:race", 1L, EMAIL)));
        when(consumptions.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("duplicate operation key"));

        var view = service.consumeSearch(1L, EMAIL, "search:race");

        assertEquals("ref-55", view.getPurchaseReference());
        assertTrue(view.getMessage().contains("Already counted"));
        // The spending transaction rolled back around the violation, so the purchase is
        // only marked used by the transaction that actually recorded the key.
        assertTrue(purchase.isSearchUsed());
    }

    @Test void operationKeyBelongingToAnotherCustomerIsRefused() {
        paidPurchase();
        when(consumptions.findByOperationKey("search:borrowed"))
                .thenReturn(Optional.of(recorded(EntitlementKind.SEARCH, "search:borrowed", 9L, "other@pario.ng")));

        var refused = assertThrows(ApplicationException.class,
                () -> service.consumeSearch(1L, EMAIL, "search:borrowed"));

        assertTrue(refused.getMessage().contains("already been used for a different request"));
        verify(payments, never()).save(any());
    }

    @Test void searchKeyCannotBeReusedToClaimAReport() {
        paidPurchase();
        when(consumptions.findByOperationKey("shared-key"))
                .thenReturn(Optional.of(recorded(EntitlementKind.SEARCH, "shared-key", 1L, EMAIL)));

        assertThrows(ApplicationException.class, () -> service.consumeReportDownload(1L, EMAIL, "shared-key"));
        verify(payments, never()).save(any());
    }

    @Test void spendWithoutAnOperationKeyRecordsNothingButStillEnforcesTheAllowance() {
        UserSubscription plan = meteredPlan(4, 0);

        service.consumeSearch(1L, EMAIL);

        assertEquals(5, plan.getSearchesUsed());
        verify(consumptions, never()).saveAndFlush(any());
        assertThrows(ApplicationException.class, () -> service.consumeSearch(1L, EMAIL));
    }

    // ------------------------------------------------------------------------- read-only view

    @Test void entitlementReadDoesNotSpendAnything() {
        meteredPlan(2, 1);

        var view = service.entitlement(1L, EMAIL);

        assertEquals(3, view.getSearchesRemaining());
        assertEquals(4, view.getReportsRemaining());
        assertEquals(10, view.getResultCap());
        verify(subscriptions, never()).save(any());
        verify(consumptions, never()).saveAndFlush(any());
    }
}
