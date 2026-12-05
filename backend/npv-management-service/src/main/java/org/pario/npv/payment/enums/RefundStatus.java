package org.pario.npv.payment.enums;

/**
 * State of a refund request.
 *
 * <p>A refund is never issued automatically. It is raised as PENDING_REVIEW, appears on
 * the administrator's pending-refundable-cancellations list, and only reaches the payment
 * provider when an administrator processes it.
 */
public enum RefundStatus {
    /** Awaiting an administrator decision. This is what the admin list shows. */
    PENDING_REVIEW,
    /** Accepted by the provider and queued there; the provider reports completion asynchronously. */
    QUEUED,
    /** The provider reports the refund as processed. */
    PROCESSED,
    /** The provider rejected the refund or reported a failure. */
    FAILED,
    /** An administrator declined the refund. */
    REJECTED
}
