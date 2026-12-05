package org.pario.npv.payment.enums;

/** Why a refund request exists. */
public enum RefundOrigin {
    /**
     * Raised by the cancellation rules: the customer cancelled an entirely unused plan
     * within the refund window.
     */
    CANCELLATION,
    /**
     * Raised by an administrator for a case approved through a manual offline channel,
     * against any customer's plan.
     */
    ADMIN_SPECIAL_CASE
}
