package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.pario.npv.exception.PaymentFailedException;
import org.pario.npv.model.*;
import org.pario.npv.model.enums.SubscriptionStatus;
import org.pario.npv.payment.PaystackClient;
import org.pario.npv.payment.PaymentLogs;
import org.pario.npv.repo.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SubscriptionUpgradeTest {
    private final UserSubscriptions users = mock(UserSubscriptions.class);
    private final Subscriptions plans = mock(Subscriptions.class);
    private final SubscriptionCycleMappings cycles = mock(SubscriptionCycleMappings.class);
    private final PaystackClient provider = mock(PaystackClient.class);
    private final SubscriptionService service = new SubscriptionService(users, plans,
            mock(PaymentLogs.class), provider, mock(SubscriptionTypes.class), cycles);

    private UserSubscription currentPlan() {
        var current = new UserSubscription();
        current.setId(7L);
        current.setSubscriptionCycleId(3L);
        current.setPlanAmountPaid(1000);
        current.setAmountPaid(1200);
        current.setSearchAllowance(10);
        current.setReportAllowance(10);
        current.setSearchesUsed(5);
        current.setReportsUsed(5);
        when(users.findByUserIdAndActive(1L, true)).thenReturn(Optional.of(current));
        var oldCycle = new SubscriptionCycleMapping();
        oldCycle.setId(3L);
        oldCycle.setAmount(1000);
        when(cycles.findById(3L)).thenReturn(Optional.of(oldCycle));
        when(plans.existsById(4L)).thenReturn(true);
        var target = new SubscriptionCycleMapping();
        target.setId(5L);
        target.setSubscriptionId(4L);
        target.setAmount(2000);
        target.setSearchAllowance(20);
        target.setReportAllowance(20);
        when(cycles.findById(5L)).thenReturn(Optional.of(target));
        return current;
    }

    @Test void quoteCreditsUnusedPlanValueWithoutChargingOrChangingAccess() {
        var current = currentPlan();
        var quote = service.upgradeQuote(1, 4, 5);
        assertEquals(500, quote.getCreditApplied());
        assertEquals(1500, quote.getPlanAmountPayable());
        assertEquals(1500 + quote.getSurcharge(), quote.getTotalPayable());
        assertEquals(20, quote.getTargetSearchAllowance());
        assertEquals(20, quote.getTargetReportAllowance());
        assertEquals(SubscriptionStatus.ACTIVE, current.getStatus());
        verify(users, never()).save(any());
        verifyNoInteractions(provider);
    }

    @Test void exhaustedAllowanceReceivesNoCredit() {
        var current = currentPlan();
        current.setSearchesUsed(10);
        current.setReportsUsed(10);
        assertEquals(0, service.upgradeQuote(1, 4, 5).getCreditApplied());
    }

    @Test void cancelledPlanCannotStartUpgrade() {
        currentPlan().setStatus(SubscriptionStatus.CANCELLED_AT_TERM_END);
        assertThrows(PaymentFailedException.class, () -> service.upgradeQuote(1, 4, 5));
        verifyNoInteractions(provider);
    }

    @Test void downgradeIsRejectedBeforeProviderContact() {
        currentPlan();
        cycles.findById(5L).orElseThrow().setAmount(900);
        assertThrows(PaymentFailedException.class, () -> service.upgradeQuote(1, 4, 5));
        verifyNoInteractions(provider);
    }
}
