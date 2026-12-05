package org.pario.npv.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Value;

/**
 * Administrator-raised refund against any customer's plan, for a special case approved
 * through a manual offline channel.
 */
@Value
public class AdminRefundRequest {

    /** The subscription term to refund. */
    @NotNull
    @Positive
    Long userSubscriptionId;

    /**
     * Amount to refund in the currency minor unit. Zero or null refunds the full amount
     * paid for the term.
     */
    @PositiveOrZero
    Long amount;

    /** Why the refund was approved offline. Required: this is the audit trail. */
    @NotBlank
    @Size(max = 1000)
    String reason;
}
