package org.pario.npv.api.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Value;

/** Customer request to cancel their own active subscription. */
@Value
public class CancelSubscriptionRequest {

    @NotNull
    @Positive
    Long userId;

    /** Optional customer-supplied reason, recorded with the cancellation. */
    @Size(max = 1000)
    String reason;
}
