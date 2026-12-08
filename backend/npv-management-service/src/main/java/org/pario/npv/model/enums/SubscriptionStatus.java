package org.pario.npv.model.enums;

/**
 * Lifecycle state of a {@link org.pario.npv.model.UserSubscription}.
 *
 * <p>{@code active} on the entity remains the single authority on whether access is
 * granted right now. This enum records <em>why</em>, so a cancellation that is still
 * serving out its paid term is distinguishable from one that ended immediately.
 */
public enum SubscriptionStatus {
    /** Paid and serving. */
    ACTIVE,
    /**
     * Cancelled after part of the allowance was consumed. Board rule: the cancellation
     * becomes final on the last day of the plan, so access continues until
     * {@code subscriptionEndDate} and no refund is due.
     */
    CANCELLED_AT_TERM_END,
    /**
     * Cancelled with nothing consumed, inside the refund window. Access ended
     * immediately and a refund request awaits administrator processing.
     */
    CANCELLED_PENDING_REFUND,
    /** Cancellation refunded. */
    CANCELLED_REFUNDED,
    /** Reached the end of its term. */
    EXPIRED,
    /** Superseded by an upgrade to a higher plan. */
    UPGRADED
}
