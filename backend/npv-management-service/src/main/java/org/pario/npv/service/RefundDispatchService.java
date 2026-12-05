package org.pario.npv.service;

import org.pario.npv.exception.ApplicationException;
import org.pario.npv.payment.SubscriptionRefund;
import org.pario.npv.payment.SubscriptionRefunds;
import org.pario.npv.payment.enums.RefundStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Commits the dispatch claim before a non-transactional provider side effect. */
@Service
public class RefundDispatchService {
    private final SubscriptionRefunds refunds;

    public RefundDispatchService(SubscriptionRefunds refunds) {
        this.refunds = refunds;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SubscriptionRefund claim(long refundId, String adminIdentity, String note) {
        SubscriptionRefund refund = refunds.findLockedById(refundId)
                .orElseThrow(() -> new ApplicationException("Refund not found"));
        if (refund.getStatus() != RefundStatus.PENDING_REVIEW) {
            throw new ApplicationException("Only a refund awaiting review can be processed. This one is "
                    + refund.getStatus());
        }
        if (refund.getAmount() <= 0) {
            throw new ApplicationException("Refund amount must be positive");
        }
        // No provider ID means dispatch may be in flight or interrupted. Never retry blindly.
        refund.setStatus(RefundStatus.QUEUED);
        refund.setDispatchReference("npv-" + java.util.UUID.randomUUID());
        refund.setDecidedBy(adminIdentity);
        refund.setDecidedAt(Instant.now());
        refund.setAdminNote(note);
        refund.setProviderResponse("Dispatch started; reconcile with the provider if no outcome is recorded.");
        return refunds.save(refund);
    }
}
