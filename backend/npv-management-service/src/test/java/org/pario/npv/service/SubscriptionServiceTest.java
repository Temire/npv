package org.pario.npv.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pario.npv.api.request.UserSubscriptionRequest;
import org.pario.npv.exception.PaymentFailedException;
import org.pario.npv.model.*;
import org.pario.npv.payment.*;
import org.pario.npv.payment.enums.*;
import org.pario.npv.repo.*;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SubscriptionServiceTest {
    private final UserSubscriptions users = mock(UserSubscriptions.class);
    private final Subscriptions plans = mock(Subscriptions.class);
    private final PaymentLogs logs = mock(PaymentLogs.class);
    private final PaystackClient provider = mock(PaystackClient.class);
    private final SubscriptionCycleMappings cycles = mock(SubscriptionCycleMappings.class);
    private final SubscriptionTypes types = mock(SubscriptionTypes.class);
    private final SubscriptionService service = new SubscriptionService(users, plans, logs, provider, types, cycles);
    private final UserSubscriptionRequest request = new UserSubscriptionRequest(1, "test@example.test", 2, 3, CurrencyCode.NGN, CountryCode.NG);

    @BeforeEach void setUp() { when(plans.existsById(2L)).thenReturn(true); }

    @Test void rejectsMissingBillingCycleBeforeCallingProvider() {
        assertThrows(PaymentFailedException.class, () -> service.subscribe(request));
        verifyNoInteractions(provider);
    }

    private void availableCycle(long planId) {
        when(cycles.existsById(3L)).thenReturn(true);
        Subscription plan = new Subscription();
        SubscriptionType type = new SubscriptionType(); type.setName("TEST"); plan.setSubscriptionType(type);
        when(plans.findById(2L)).thenReturn(Optional.of(plan));
        SubscriptionCycleMapping cycle = new SubscriptionCycleMapping(); cycle.setSubscriptionId(planId); cycle.setAmount(1000);
        when(cycles.findById(3L)).thenReturn(Optional.of(cycle));
    }

    @Test void rejectsCycleBelongingToAnotherPlan() {
        availableCycle(4);
        assertThrows(PaymentFailedException.class, () -> service.subscribe(request));
        verifyNoInteractions(provider);
    }

    @Test void existingCycleCreatesCheckoutWithVerificationReference() {
        availableCycle(2);
        when(provider.initializeTransaction(any())).thenReturn(InitializeTransactionResponse.builder().status(true)
            .data(Data.builder().authorizationUrl("https://checkout.example.test/test").reference("provider-ref").accessCode("test-code").build()).build());
        var response = service.subscribe(request);
        assertEquals("PAYMENT_INITIATED", response.getStatus());
        assertNotNull(UUID.fromString(response.getTransactionRef()));
        verify(logs).save(argThat(log -> log.getTransactionRef().toString().equals(response.getTransactionRef())));
    }

    @Test void repeatedVerificationDoesNotActivateTwice() {
        UUID reference = UUID.randomUUID();
        PaymentLog log = new PaymentLog(); log.setUserId(1); log.setUserEmail("test@example.test"); log.setPaymentStatus(PaymentStatus.SUCCESSFUL);
        when(logs.findByTransactionRef(reference)).thenReturn(Optional.of(log));
        UserSubscription active = new UserSubscription(); active.setActive(true);
        when(users.findByUserIdAndActive(1, true)).thenReturn(Optional.of(active));
        assertSame(active, service.finalizeSubscriptionPayment(reference.toString(), "test@example.test").getSubscription());
        verify(users, never()).save(any()); verifyNoInteractions(provider);
    }
    private UUID pendingPayment() {
        UUID reference = UUID.randomUUID();
        PaymentLog payment = new PaymentLog();
        payment.setTransactionRef(reference); payment.setUserId(1);
        payment.setUserEmail("test@example.test"); payment.setAmount(1000);
        payment.setSurcharge(100); payment.setCurrency(CurrencyCode.NGN);
        payment.setSubscriptionCycleId(3); payment.setPaymentStatus(PaymentStatus.PENDING);
        when(logs.findByTransactionRef(reference)).thenReturn(Optional.of(payment));
        SubscriptionCycleMapping cycle = new SubscriptionCycleMapping();
        cycle.setSubscriptionCycle(org.pario.npv.model.enums.SubscriptionCycle.MONTHLY);
        when(cycles.findById(3L)).thenReturn(Optional.of(cycle));
        return reference;
    }

    @Test void mismatchedSuccessfulPaymentsNeverActivateSubscription() {
        UUID ref = pendingPayment();
        for (Data data : java.util.List.of(
                Data.builder().status("success").reference(ref.toString()).amount(1000).currency("NGN").build(),
                Data.builder().status("success").reference(ref.toString()).amount(1100).currency("USD").build(),
                Data.builder().status("success").reference("another-payment").amount(1100).currency("NGN").build())) {
            when(provider.verify(ref.toString())).thenReturn(VerifyTransaction.builder().status(true).data(data).build());
            assertThrows(PaymentFailedException.class,
                    () -> service.finalizeSubscriptionPayment(ref.toString(), "test@example.test"));
        }
        verify(users, never()).save(any());
        verify(logs, never()).save(any());
    }

    @Test void missingProviderResponseNeverActivatesSubscription() {
        UUID ref = pendingPayment();
        when(provider.verify(ref.toString())).thenReturn(null,
                VerifyTransaction.builder().status(true).build());
        for (int attempt = 0; attempt < 2; attempt++) {
            assertThrows(PaymentFailedException.class,
                    () -> service.finalizeSubscriptionPayment(ref.toString(), "test@example.test"));
        }
        verify(users, never()).save(any());
        verify(logs, never()).save(any());
    }

    @Test void matchingPaymentIncludingSurchargeActivatesSubscription() {
        UUID ref = pendingPayment();
        when(provider.verify(ref.toString())).thenReturn(VerifyTransaction.builder().status(true)
                .data(Data.builder().status("success").reference(ref.toString())
                        .amount(1100).currency("NGN").build()).build());
        when(users.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.finalizeSubscriptionPayment(ref.toString(), "test@example.test");
        assertTrue(result.getSubscription().isActive());
        verify(logs).save(argThat(payment -> payment.getPaymentStatus() == PaymentStatus.SUCCESSFUL));
    }

    @Test void editingPlanPersistsSelectedCycleAmount() {
        var type = new SubscriptionType(); type.setName("GOLD");
        when(types.findByName("GOLD")).thenReturn(Optional.of(type));
        var plan = new Subscription(); plan.setId(2L);
        when(plans.findById(2L)).thenReturn(Optional.of(plan));
        var cycle = new SubscriptionCycleMapping(); cycle.setId(3L); cycle.setSubscriptionId(2L);
        cycle.setSubscriptionCycle(org.pario.npv.model.enums.SubscriptionCycle.MONTHLY);
        when(cycles.findBySubscriptionId(2L)).thenReturn(java.util.List.of(cycle));
        service.updateSubscription(2L, new org.pario.npv.api.request.CreateSubscriptionRequest(
            "Gold", "Plan", 2000, org.pario.npv.model.enums.SubscriptionCycle.YEARLY, "GOLD", 3L));
        verify(cycles).save(argThat(saved -> saved.getAmount() == 2000
            && saved.getSubscriptionCycle() == org.pario.npv.model.enums.SubscriptionCycle.YEARLY));
    }

    @Test void editingRejectsCycleFromAnotherPlan() {
        var type = new SubscriptionType(); type.setName("GOLD");
        when(types.findByName("GOLD")).thenReturn(Optional.of(type));
        when(plans.findById(2L)).thenReturn(Optional.of(new Subscription()));
        when(cycles.findBySubscriptionId(2L)).thenReturn(java.util.List.of());
        assertThrows(IllegalArgumentException.class, () -> service.updateSubscription(2L,
            new org.pario.npv.api.request.CreateSubscriptionRequest("Gold", "Plan", 2000,
                org.pario.npv.model.enums.SubscriptionCycle.YEARLY, "GOLD", 99L)));
        verify(cycles, never()).save(any());
        verify(plans, never()).save(any());
    }}
