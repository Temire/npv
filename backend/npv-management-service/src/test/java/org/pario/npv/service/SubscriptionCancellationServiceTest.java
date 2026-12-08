package org.pario.npv.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pario.npv.model.UserSubscription;
import org.pario.npv.model.enums.SubscriptionStatus;
import org.pario.npv.payment.*;
import org.pario.npv.payment.enums.RefundStatus;
import org.pario.npv.repo.UserSubscriptions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SubscriptionCancellationServiceTest {
    private final UserSubscriptions users = mock(UserSubscriptions.class);
    private final PaymentLogs payments = mock(PaymentLogs.class);
    private final SubscriptionRefunds refunds = mock(SubscriptionRefunds.class);
    private final PaystackRefundClient provider = mock(PaystackRefundClient.class);
    private final SubscriptionCancellationService service =
            new SubscriptionCancellationService(users, payments, refunds, provider, new RefundDispatchService(refunds), 7);
    private UserSubscription plan;

    @BeforeEach void setUp() {
        plan = new UserSubscription();
        plan.setId(10L);
        plan.setUserId(20L);
        plan.setActive(true);
        plan.setSubscriptionStartDate(Instant.now().minus(2, ChronoUnit.DAYS));
        plan.setSubscriptionEndDate(Instant.now().plus(28, ChronoUnit.DAYS));
        plan.setAmountPaid(10500);
        plan.setTransactionRef(UUID.randomUUID().toString());
        when(users.findLockedActiveByUserId(20L)).thenReturn(Optional.of(plan));
        when(refunds.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test void unusedRecentPlanRequestsFullRefundWithoutMovingMoney() {
        var result = service.cancel(20L, "No longer needed");
        assertTrue(result.isRefundRequested());
        assertEquals(10500, result.getRefundAmount());
        assertFalse(plan.isActive());
        assertEquals(SubscriptionStatus.CANCELLED_PENDING_REFUND, plan.getStatus());
        verify(refunds).save(argThat(refund -> refund.getAmount() == 10500
                && refund.getStatus() == RefundStatus.PENDING_REVIEW));
        verifyNoInteractions(provider);
    }

    @Test void searchUsageKeepsAccessUntilTermEndWithoutRefund() {
        plan.setSearchesUsed(1);
        assertTermEndCancellation();
    }

    @Test void reportUsageAlsoPreventsUnusedPlanRefund() {
        plan.setReportsUsed(1);
        assertTermEndCancellation();
    }

    @Test void unusedPlanOutsideOneWeekKeepsAccessUntilTermEnd() {
        plan.setSubscriptionStartDate(Instant.now().minus(8, ChronoUnit.DAYS));
        assertTermEndCancellation();
    }

    @Test void repeatedTermEndCancellationDoesNotCreateRefund() {
        plan.setStatus(SubscriptionStatus.CANCELLED_AT_TERM_END);
        var result = service.cancel(20L, "Again");
        assertTrue(result.isAccessRetainedUntilTermEnd());
        verify(users, never()).save(any());
        verifyNoInteractions(refunds, provider);
    }

    @Test void sweepEndsExpiredTermsButPreservesAllowanceBasedPurchase() {
        plan.setStatus(SubscriptionStatus.CANCELLED_AT_TERM_END);
        plan.setSubscriptionEndDate(Instant.now().minusSeconds(1));
        UserSubscription purchase = new UserSubscription();
        purchase.setActive(true);
        purchase.setSubscriptionStartDate(Instant.now().minus(1, ChronoUnit.DAYS));
        purchase.setSubscriptionEndDate(purchase.getSubscriptionStartDate());
        when(users.findByActiveTrueAndSubscriptionEndDateLessThanEqual(any()))
                .thenReturn(List.of(plan, purchase));
        assertEquals(1, service.expireDueSubscriptions());
        assertFalse(plan.isActive());
        assertTrue(purchase.isActive());
        verify(users).save(plan);
        verify(users, never()).save(purchase);
    }

    private void assertTermEndCancellation() {
        var result = service.cancel(20L, "Cancel");
        assertFalse(result.isRefundRequested());
        assertTrue(result.isAccessRetainedUntilTermEnd());
        assertTrue(plan.isActive());
        assertEquals(plan.getSubscriptionEndDate(), result.getAccessEndsAt());
        assertEquals(SubscriptionStatus.CANCELLED_AT_TERM_END, plan.getStatus());
        verifyNoInteractions(refunds, provider);
    }
    @Test void failedProviderAttemptBlocksReplacementRefund() {
        when(users.findLockedById(10L)).thenReturn(Optional.of(plan));
        when(refunds.existsByUserSubscriptionIdAndStatusIn(eq(10L),
                argThat(states -> states.contains(RefundStatus.FAILED)))).thenReturn(true);
        assertThrows(org.pario.npv.exception.ApplicationException.class, () -> service.raiseSpecialCaseRefund(
                new org.pario.npv.api.request.AdminRefundRequest(10L, null, "Approved offline"), "admin"));
        verify(refunds, never()).save(any());
        verifyNoInteractions(provider);
    }
    @Test void specialCaseCreationLocksSubscriptionBeforeCheckingExistingRefund() {
        when(users.findLockedById(10L)).thenReturn(Optional.of(plan));
        when(refunds.existsByUserSubscriptionIdAndStatusIn(eq(10L), anyList()))
                .thenReturn(false, true);
        var request = new org.pario.npv.api.request.AdminRefundRequest(10L, null, "Approved offline");
        service.raiseSpecialCaseRefund(request, "admin");
        assertThrows(org.pario.npv.exception.ApplicationException.class,
                () -> service.raiseSpecialCaseRefund(request, "another-admin"));
        var order = inOrder(users, refunds);
        order.verify(users).findLockedById(10L);
        order.verify(refunds).existsByUserSubscriptionIdAndStatusIn(eq(10L), anyList());
        order.verify(refunds).save(any());
        order.verify(users).findLockedById(10L);
        order.verify(refunds).existsByUserSubscriptionIdAndStatusIn(eq(10L), anyList());
        verify(refunds, times(1)).save(any());
        verifyNoInteractions(provider);
    }
    @Test void dispatchCommitsBeforeProviderCallAndUncertainOutcomeCannotBeRetried() {
        var refund = new SubscriptionRefund();
        refund.setId(30L);
        refund.setAmount(10500);
        refund.setTransactionRef("purchase-reference");
        refund.setStatus(RefundStatus.PENDING_REVIEW);
        when(refunds.findLockedById(30L)).thenReturn(Optional.of(refund));
        var transactions = mock(org.springframework.transaction.PlatformTransactionManager.class);
        when(transactions.getTransaction(any())).thenReturn(
                new org.springframework.transaction.support.SimpleTransactionStatus());
        var committed = new java.util.concurrent.atomic.AtomicBoolean();
        doAnswer(invocation -> {
            assertEquals(RefundStatus.QUEUED, refund.getStatus());
            committed.set(true);
            return null;
        }).when(transactions).commit(any());
        var factory = new org.springframework.aop.framework.ProxyFactory(new RefundDispatchService(refunds));
        factory.addAdvice(new org.springframework.transaction.interceptor.TransactionInterceptor(
                transactions, new org.springframework.transaction.annotation.AnnotationTransactionAttributeSource()));
        var dispatch = (RefundDispatchService) factory.getProxy();
        var tested = new SubscriptionCancellationService(users, payments, refunds, provider, dispatch, 7);
        when(provider.create(any())).thenAnswer(invocation -> {
            assertTrue(committed.get(), "Dispatch must commit before contacting the provider");
            assertNotNull(refund.getDispatchReference());
            assertEquals(refund.getDispatchReference(), ((CreateRefund) invocation.getArgument(0)).getReference());
            throw new IllegalStateException("Simulated lost response");
        });
        assertThrows(org.pario.npv.exception.PaymentFailedException.class,
                () -> tested.processRefund(30L, "admin", "Approved"));
        assertEquals(RefundStatus.FAILED, refund.getStatus());
        assertThrows(org.pario.npv.exception.ApplicationException.class,
                () -> tested.processRefund(30L, "admin", "Retry"));
        verify(provider, times(1)).create(any());
    }

    @Test void interruptedDispatchCannotBeSentAgain() {
        var refund = new SubscriptionRefund();
        refund.setId(30L);
        refund.setAmount(10500);
        refund.setStatus(RefundStatus.QUEUED);
        when(refunds.findLockedById(30L)).thenReturn(Optional.of(refund));
        assertThrows(org.pario.npv.exception.ApplicationException.class,
                () -> service.processRefund(30L, "admin", "Retry"));
        assertThrows(org.pario.npv.exception.ApplicationException.class, () -> service.syncRefund(30L));
        verifyNoInteractions(provider);
    }

    @Test void lostResponseIsRecoveredByReferenceWithoutResending() {
        var refund = recoverableRefund();
        when(provider.findByReference("npv-recovery-reference")).thenReturn(
                RefundListResponse.builder().status(true).data(List.of(recoveredData())).build());
        assertEquals(RefundStatus.PROCESSED, service.syncRefund(30L).getStatus());
        assertEquals("90", refund.getProviderRefundId());
        verify(provider, never()).create(any());
    }

    @Test void missingOrAmbiguousProviderResultKeepsUncertainRefundBlocked() {
        var refund = recoverableRefund();
        when(provider.findByReference(anyString())).thenReturn(
                RefundListResponse.builder().status(true).data(List.of()).build(),
                RefundListResponse.builder().status(true).data(List.of(recoveredData(), recoveredData())).build());
        for (int i = 0; i < 2; i++) {
            assertThrows(org.pario.npv.exception.ApplicationException.class, () -> service.syncRefund(30L));
            assertEquals(RefundStatus.FAILED, refund.getStatus());
            assertNull(refund.getProviderRefundId());
        }
        verify(refunds, never()).save(any());
        verify(provider, never()).create(any());
    }

    @Test void mismatchedRecoveryReferenceAmountOrCurrencyCannotSettleRefund() {
        var refund = recoverableRefund();
        for (var data : List.of(
                RefundData.builder().id(90L).reference("another-refund").amount(10500L).currency("NGN").build(),
                RefundData.builder().id(90L).reference("npv-recovery-reference").amount(1L).currency("NGN").build(),
                RefundData.builder().id(90L).reference("npv-recovery-reference").amount(10500L).currency("USD").build())) {
            when(provider.findByReference(anyString())).thenReturn(
                    RefundListResponse.builder().status(true).data(List.of(data)).build());
            assertThrows(org.pario.npv.exception.ApplicationException.class, () -> service.syncRefund(30L));
            assertEquals(RefundStatus.FAILED, refund.getStatus());
        }
        verify(refunds, never()).save(any());
    }

    @Test void failedRefundWithKnownProviderIdCanRefreshButWrongIdCannotSettle() {
        var refund = recoverableRefund();
        refund.setProviderRefundId("91");
        when(provider.fetch("91")).thenReturn(RefundResponse.builder().status(true).data(recoveredData()).build());
        assertThrows(org.pario.npv.exception.ApplicationException.class, () -> service.syncRefund(30L));
        refund.setProviderRefundId("90");
        when(provider.fetch("90")).thenReturn(RefundResponse.builder().status(true).data(recoveredData()).build());
        assertEquals(RefundStatus.PROCESSED, service.syncRefund(30L).getStatus());
        verify(provider, never()).create(any());
    }

    @Test void providerTransactionAcceptsNumericIdAndObject() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        assertEquals(1641, mapper.readValue("{\"transaction\":1641}", RefundData.class).getTransaction().asInt());
        assertEquals("purchase", mapper.readValue("{\"transaction\":{\"reference\":\"purchase\"}}",
                RefundData.class).getTransaction().get("reference").asText());
    }

    private SubscriptionRefund recoverableRefund() {
        var refund = new SubscriptionRefund();
        refund.setId(30L);
        refund.setAmount(10500);
        refund.setCurrency(org.pario.npv.payment.enums.CurrencyCode.NGN);
        refund.setStatus(RefundStatus.FAILED);
        refund.setDispatchReference("npv-recovery-reference");
        when(refunds.findLockedById(30L)).thenReturn(Optional.of(refund));
        return refund;
    }

    private RefundData recoveredData() {
        return RefundData.builder().id(90L).reference("npv-recovery-reference")
                .amount(10500L).currency("NGN").status("processed").build();
    }
}
