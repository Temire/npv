package org.pario.npv.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.request.AdminRefundRequest;
import org.pario.npv.api.response.CancellationResponse;
import org.pario.npv.api.response.RefundView;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.exception.PaymentFailedException;
import org.pario.npv.model.UserSubscription;
import org.pario.npv.model.enums.SubscriptionStatus;
import org.pario.npv.payment.*;
import org.pario.npv.payment.enums.CurrencyCode;
import org.pario.npv.payment.enums.RefundOrigin;
import org.pario.npv.payment.enums.RefundStatus;
import org.pario.npv.repo.UserSubscriptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cancellation and refund rules for subscriptions.
 *
 * <p>Board rules this implements:
 * <ul>
 *   <li>A customer who has used any part of the plan keeps access until the last day of
 *       the term; the cancellation becomes final then and no refund is due.</li>
 *   <li>A customer who has used none of it may be refunded in full, but only if the
 *       cancellation is made on or before a week from purchase. After that window the
 *       normal end-of-term rule applies.</li>
 *   <li>Money never moves on its own. A qualifying cancellation raises a refund request
 *       that an administrator sees on the pending-refundable-cancellations list and
 *       processes explicitly, because the provider side may need manual work.</li>
 *   <li>An administrator may also raise a refund against any customer's plan for a case
 *       approved through a manual offline channel.</li>
 * </ul>
 */
@Slf4j
@Service
public class SubscriptionCancellationService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /** Refund states that mean "do not raise another one for this term". */
    private static final List<RefundStatus> OPEN_OR_SETTLED =
            List.of(RefundStatus.PENDING_REVIEW, RefundStatus.QUEUED, RefundStatus.PROCESSED, RefundStatus.FAILED);

    private static final List<RefundStatus> ADMIN_HISTORY = List.of(
            RefundStatus.PENDING_REVIEW, RefundStatus.QUEUED, RefundStatus.PROCESSED,
            RefundStatus.FAILED, RefundStatus.REJECTED);

    private final UserSubscriptions userSubscriptions;
    private final PaymentLogs paymentLogs;
    private final SubscriptionRefunds refunds;
    private final PaystackRefundClient refundClient;
    private final RefundDispatchService dispatch;
    private final int refundWindowDays;

    public SubscriptionCancellationService(
            UserSubscriptions userSubscriptions,
            PaymentLogs paymentLogs,
            SubscriptionRefunds refunds,
            PaystackRefundClient refundClient,
            RefundDispatchService dispatch,
            @Value("${payment.refund.unused-cancellation-window-days:7}") int refundWindowDays) {
        this.userSubscriptions = userSubscriptions;
        this.paymentLogs = paymentLogs;
        this.refunds = refunds;
        this.refundClient = refundClient;
        this.dispatch = dispatch;
        this.refundWindowDays = refundWindowDays;
    }

    // ---------------------------------------------------------------- cancellation

    /** Cancels the caller's active subscription and applies the Board's refund rules. */
    @Transactional
    public CancellationResponse cancel(long userId, String reason) {
        UserSubscription current = userSubscriptions.findLockedActiveByUserId(userId)
                .orElseThrow(() -> new ApplicationException(
                        "No active subscription to cancel for user id " + userId, "42", HttpStatus.NOT_FOUND.value()));

        // Cancelling twice is not an error: report the standing cancellation instead.
        if (current.getStatus() == SubscriptionStatus.CANCELLED_AT_TERM_END) {
            return CancellationResponse.builder()
                    .userSubscriptionId(current.getId())
                    .status(current.getStatus())
                    .accessRetainedUntilTermEnd(true)
                    .accessEndsAt(current.getAccessEndsAt() == null
                            ? current.getSubscriptionEndDate() : current.getAccessEndsAt())
                    .refundRequested(false)
                    .message("This subscription is already cancelled and runs until the last day of the paid term.")
                    .build();
        }

        Instant now = Instant.now();
        current.setCancellationRequestedAt(now);

        boolean consumed = current.hasConsumedAllowance();
        boolean withinWindow = withinRefundWindow(current, now);

        if (!consumed && withinWindow) {
            // Nothing was used and we are inside the window: full refund, access stops now
            // because the customer is being put back exactly where they started.
            current.setActive(false);
            current.setStatus(SubscriptionStatus.CANCELLED_PENDING_REFUND);
            current.setAccessEndsAt(now);
            userSubscriptions.save(current);

            SubscriptionRefund refund = raiseRefund(current, refundableAmount(current), RefundOrigin.CANCELLATION,
                    reasonOrDefault(reason, "Cancelled unused within %d days of purchase".formatted(refundWindowDays)),
                    null);
            return CancellationResponse.builder()
                    .userSubscriptionId(current.getId())
                    .status(current.getStatus())
                    .accessRetainedUntilTermEnd(false)
                    .accessEndsAt(now)
                    .refundRequested(true)
                    .refundId(refund.getId())
                    .refundAmount(refund.getAmount())
                    .message(("Cancelled with no part of the plan used, inside the %d-day window, so the full amount "
                            + "is queued for refund. Access has ended and an administrator will process the refund.")
                            .formatted(refundWindowDays))
                    .build();
        }

        // Normal rule: the cancellation becomes final on the last day of the plan.
        current.setStatus(SubscriptionStatus.CANCELLED_AT_TERM_END);
        current.setAccessEndsAt(current.getSubscriptionEndDate());
        userSubscriptions.save(current);

        String why = consumed
                ? "Part of the plan has been used, so the cancellation becomes final on the last day of the paid term."
                : "The %d-day refund window has passed, so the cancellation becomes final on the last day of the paid term."
                        .formatted(refundWindowDays);
        return CancellationResponse.builder()
                .userSubscriptionId(current.getId())
                .status(current.getStatus())
                .accessRetainedUntilTermEnd(true)
                .accessEndsAt(current.getSubscriptionEndDate())
                .refundRequested(false)
                .message(why + " No refund is due; access continues until then.")
                .build();
    }

    /**
     * True when the cancellation is made on or before {@code refundWindowDays} from
     * purchase. A term with no recorded start date cannot be shown to be inside the
     * window, so it is treated as outside it.
     */
    private boolean withinRefundWindow(UserSubscription subscription, Instant now) {
        Instant start = subscription.getSubscriptionStartDate();
        if (start == null) {
            return false;
        }
        return !now.isAfter(start.plus(refundWindowDays, ChronoUnit.DAYS));
    }

    /**
     * Makes term-end cancellations and finished terms final. Returns how many rows changed.
     *
     * <p>Allowance-based terms (a one-time purchase, whose end date is not after its start)
     * are skipped: they end when the allowance is exhausted, not on the clock.
     */
    @Transactional
    public int expireDueSubscriptions() {
        Instant now = Instant.now();
        List<UserSubscription> due = userSubscriptions.findByActiveTrueAndSubscriptionEndDateLessThanEqual(now);
        int changed = 0;
        for (UserSubscription subscription : due) {
            Instant start = subscription.getSubscriptionStartDate();
            Instant end = subscription.getSubscriptionEndDate();
            if (start == null || end == null || !end.isAfter(start)) {
                continue;
            }
            subscription.setActive(false);
            if (subscription.getStatus() != SubscriptionStatus.CANCELLED_AT_TERM_END) {
                subscription.setStatus(SubscriptionStatus.EXPIRED);
            }
            subscription.setAccessEndsAt(end);
            userSubscriptions.save(subscription);
            changed++;
        }
        if (changed > 0) {
            log.info("Closed {} subscription term(s) that reached their end date", changed);
        }
        return changed;
    }

    // ---------------------------------------------------------------- refunds

    /** The pending-refundable-cancellations queue the administrator works from. */
    public Page<RefundView> pendingRefunds(Pageable pageable) {
        return refunds.findByStatusOrderByCreatedAtAsc(RefundStatus.PENDING_REVIEW, pageable).map(RefundView::of);
    }

    /** Every refund an administrator has seen, newest first. */
    public Page<RefundView> refundHistory(Pageable pageable) {
        return refunds.findByStatusInOrderByCreatedAtDesc(ADMIN_HISTORY, pageable).map(RefundView::of);
    }

    public long pendingRefundCount() {
        return refunds.countByStatus(RefundStatus.PENDING_REVIEW);
    }

    public RefundView refund(long refundId) {
        return RefundView.of(requireRefund(refundId));
    }

    public List<RefundView> customerRefunds(long userId) {
        return refunds.findByUserIdOrderByCreatedAtDesc(userId).stream().map(RefundView::of).toList();
    }

    /**
     * Raises a refund against any customer's plan for a case approved offline.
     *
     * <p>It lands as PENDING_REVIEW rather than going straight to the provider, so that
     * every refund reaches the provider through the one audited processing path.
     */
    @Transactional
    public RefundView raiseSpecialCaseRefund(AdminRefundRequest request, String adminIdentity) {
        UserSubscription subscription = userSubscriptions.findLockedById(request.getUserSubscriptionId())
                .orElseThrow(() -> new ApplicationException("No subscription with id " + request.getUserSubscriptionId(),
                        "42", HttpStatus.NOT_FOUND.value()));

        long paid = refundableAmount(subscription);
        long requested = request.getAmount() == null || request.getAmount() == 0 ? paid : request.getAmount();
        if (requested > paid) {
            throw new ApplicationException(
                    "Refund of %d exceeds the %d paid for this subscription".formatted(requested, paid));
        }
        return RefundView.of(raiseRefund(subscription, requested, RefundOrigin.ADMIN_SPECIAL_CASE,
                request.getReason(), adminIdentity));
    }

    /**
     * Sends a reviewed refund to the payment provider.
     *
     * <p>The provider queues refunds rather than completing them inline, so acceptance here
     * means QUEUED; {@link #syncRefund(long)} reports the eventual outcome. A queued request without a provider ID requires reconciliation.
     */
    @Transactional(noRollbackFor = PaymentFailedException.class)
    public RefundView processRefund(long refundId, String adminIdentity, String note) {
        dispatch.claim(refundId, adminIdentity, note);
        // Serialize status refresh with the provider call and its local outcome write.
        // The independently committed claim still survives rollback of this transaction.
        SubscriptionRefund refund = refunds.findLockedById(refundId)
                .orElseThrow(() -> new ApplicationException("Refund not found"));
        if (refund.getStatus() != RefundStatus.QUEUED || refund.getProviderRefundId() != null) {
            throw new ApplicationException("This refund was already reconciled; do not dispatch it again.");
        }

        RefundResponse response;
        try {
            response = refundClient.create(CreateRefund.builder()
                    .transaction(providerReference(refund))
                    .reference(refund.getDispatchReference())
                    .amount(refund.getAmount())
                    .currency(refund.getCurrency() == null ? null : refund.getCurrency().name())
                    .customerNote("Refund for your cancelled NPV subscription")
                    .merchantNote(note == null || note.isBlank() ? refund.getReason() : note)
                    .build());
        } catch (RuntimeException failure) {
            log.error("Refund {} was rejected by the payment provider", refundId, failure);
            markFailed(refund, adminIdentity, note, failure.getMessage());
            throw new PaymentFailedException(
                    "The provider outcome could not be confirmed. Reconcile this refund before creating another request.");
        }

        if (response == null || !response.isStatus() || response.getData() == null) {
            markFailed(refund, adminIdentity, note, serialize(response));
            throw new PaymentFailedException("The payment provider did not accept the refund.");
        }

        refund.setStatus(providerStatus(response.getData().getStatus()));
        refund.setProviderRefundId(response.getData().getId() == null ? null : String.valueOf(response.getData().getId()));
        refund.setProviderResponse(serialize(response));
        refund.setDecidedBy(adminIdentity);
        refund.setDecidedAt(Instant.now());
        if (note != null && !note.isBlank()) {
            refund.setAdminNote(note);
        }
        refunds.save(refund);
        applyToSubscription(refund);
        return RefundView.of(refund);
    }

    /** Re-reads an uncertain refund's outcome without ever resubmitting it. */
    @Transactional
    public RefundView syncRefund(long refundId) {
        SubscriptionRefund refund = refunds.findLockedById(refundId)
                .orElseThrow(() -> new ApplicationException("Refund not found"));
        if (refund.getStatus() != RefundStatus.QUEUED && refund.getStatus() != RefundStatus.FAILED) {
            return RefundView.of(refund);
        }
        RefundData data;
        if (refund.getProviderRefundId() == null) {
            if (refund.getDispatchReference() == null) {
                throw new ApplicationException("This legacy refund has no recovery reference. Reconcile it with the provider; do not submit a replacement.");
            }
            RefundListResponse response = refundClient.findByReference(refund.getDispatchReference());
            if (response == null || !response.isStatus() || response.getData() == null
                    || response.getData().size() != 1) {
                throw new ApplicationException("No unique provider refund was found. The outcome remains unknown; do not submit a replacement.");
            }
            data = response.getData().get(0);
            if (data == null || !refund.getDispatchReference().equals(data.getReference())) {
                throw new ApplicationException("The provider refund reference does not match this request.");
            }
        } else {
            RefundResponse response = refundClient.fetch(refund.getProviderRefundId());
            if (response == null || !response.isStatus() || response.getData() == null) {
                throw new ApplicationException("The provider refund status could not be confirmed.");
            }
            data = response.getData();
            if (data.getId() == null || !refund.getProviderRefundId().equals(data.getId().toString())) {
                throw new ApplicationException("The provider refund ID does not match this request.");
            }
        }
        if (data.getId() == null || data.getAmount() == null || data.getAmount() != refund.getAmount()
                || refund.getCurrency() == null || !refund.getCurrency().name().equals(data.getCurrency())) {
            throw new ApplicationException("The provider refund amount or currency does not match this request.");
        }
        refund.setProviderRefundId(data.getId().toString());
        refund.setStatus(providerStatus(data.getStatus()));
        refund.setProviderResponse(serialize(data));
        refunds.save(refund);
        applyToSubscription(refund);
        return RefundView.of(refund);
    }

    /**
     * Declines a refund. The cancellation itself stands, so access is not restored; an
     * administrator who intends the customer to keep serving the term must re-grant it.
     */
    @Transactional
    public RefundView rejectRefund(long refundId, String adminIdentity, String note) {
        SubscriptionRefund refund = refunds.findLockedById(refundId)
                .orElseThrow(() -> new ApplicationException("Refund not found"));
        if (refund.getStatus() != RefundStatus.PENDING_REVIEW) {
            throw new ApplicationException(
                    "Only a refund awaiting review can be rejected. This one is " + refund.getStatus());
        }
        refund.setStatus(RefundStatus.REJECTED);
        refund.setDecidedBy(adminIdentity);
        refund.setDecidedAt(Instant.now());
        refund.setAdminNote(note);
        refunds.save(refund);
        return RefundView.of(refund);
    }

    // ---------------------------------------------------------------- internals

    private SubscriptionRefund raiseRefund(UserSubscription subscription, long amount, RefundOrigin origin,
                                           String reason, String raisedBy) {
        if (amount <= 0) {
            throw new ApplicationException(
                    "The amount paid for this subscription is not recorded, so a refund cannot be raised automatically.");
        }
        if (refunds.existsByUserSubscriptionIdAndStatusIn(subscription.getId(), OPEN_OR_SETTLED)) {
            throw new ApplicationException("A refund already exists on this subscription. Failed provider attempts must be reconciled before another refund.");
        }

        Optional<PaymentLog> payment = paymentFor(subscription);
        SubscriptionRefund refund = new SubscriptionRefund();
        refund.setUserSubscriptionId(subscription.getId());
        refund.setUserId(subscription.getUserId());
        refund.setUserEmail(payment.map(PaymentLog::getUserEmail).orElse(null));
        refund.setTransactionRef(subscription.getTransactionRef() == null
                ? payment.map(log -> String.valueOf(log.getTransactionRef())).orElse(null)
                : subscription.getTransactionRef());
        refund.setProviderTransactionRef(payment.map(PaymentLog::getPaystackTransactionRef).orElse(null));
        refund.setAmount(amount);
        refund.setCurrency(payment.map(PaymentLog::getCurrency).orElse(CurrencyCode.NGN));
        refund.setStatus(RefundStatus.PENDING_REVIEW);
        refund.setOrigin(origin);
        refund.setReason(reason);
        refund.setDecidedBy(raisedBy);

        if (refund.getTransactionRef() == null) {
            throw new ApplicationException(
                    "This subscription has no payment reference on record, so it cannot be refunded through the provider.");
        }
        return refunds.save(refund);
    }

    /** Full amount charged for a term, surcharge included. */
    private long refundableAmount(UserSubscription subscription) {
        if (subscription.getAmountPaid() > 0) {
            return subscription.getAmountPaid();
        }
        return paymentFor(subscription)
                .map(log -> Math.addExact(log.getAmount(), log.getSurcharge()))
                .orElse(0L);
    }

    private Optional<PaymentLog> paymentFor(UserSubscription subscription) {
        String reference = subscription.getTransactionRef();
        if (reference == null || reference.isBlank()) {
            return Optional.empty();
        }
        try {
            return paymentLogs.findByTransactionRef(UUID.fromString(reference));
        } catch (IllegalArgumentException notAUuid) {
            log.warn("Subscription {} has a transaction reference that is not a UUID", subscription.getId());
            return Optional.empty();
        }
    }

    private String providerReference(SubscriptionRefund refund) {
        String providerRef = refund.getProviderTransactionRef();
        return providerRef == null || providerRef.isBlank() ? refund.getTransactionRef() : providerRef;
    }

    private void markFailed(SubscriptionRefund refund, String adminIdentity, String note, String detail) {
        refund.setStatus(RefundStatus.FAILED);
        refund.setProviderResponse(detail);
        refund.setDecidedBy(adminIdentity);
        refund.setDecidedAt(Instant.now());
        if (note != null && !note.isBlank()) {
            refund.setAdminNote(note);
        }
        refunds.save(refund);
    }

    /** Reflects a completed refund on the subscription it belongs to. */
    private void applyToSubscription(SubscriptionRefund refund) {
        if (refund.getStatus() != RefundStatus.PROCESSED || refund.getOrigin() != RefundOrigin.CANCELLATION) {
            return;
        }
        userSubscriptions.findById(refund.getUserSubscriptionId()).ifPresent(subscription -> {
            subscription.setStatus(SubscriptionStatus.CANCELLED_REFUNDED);
            subscription.setActive(false);
            userSubscriptions.save(subscription);
        });
    }

    private SubscriptionRefund requireRefund(long refundId) {
        return refunds.findById(refundId).orElseThrow(() -> new ApplicationException(
                "No refund with id " + refundId, "42", HttpStatus.NOT_FOUND.value()));
    }

    /** Maps the provider's own refund progress onto our states. */
    private static RefundStatus providerStatus(String status) {
        if (status == null) {
            return RefundStatus.QUEUED;
        }
        return switch (status.toLowerCase()) {
            case "processed", "success", "successful", "reversed" -> RefundStatus.PROCESSED;
            case "failed" -> RefundStatus.FAILED;
            default -> RefundStatus.QUEUED;
        };
    }

    private static String reasonOrDefault(String reason, String fallback) {
        return reason == null || reason.isBlank() ? fallback : reason;
    }

    private static String serialize(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(value);
        } catch (Exception failure) {
            return String.valueOf(value);
        }
    }

    /** Exposed for the scheduled sweep's logging. */
    Duration refundWindow() {
        return Duration.ofDays(refundWindowDays);
    }
}
