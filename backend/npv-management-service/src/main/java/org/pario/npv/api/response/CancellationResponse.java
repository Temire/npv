package org.pario.npv.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.enums.SubscriptionStatus;

import java.time.Instant;

/** Outcome of a cancellation request, including whether a refund is owed. */
@Value
@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CancellationResponse {

    long userSubscriptionId;

    SubscriptionStatus status;

    /** True while the plan keeps serving until its last day. */
    boolean accessRetainedUntilTermEnd;

    /** The moment access stops. */
    Instant accessEndsAt;

    /** True when the cancellation qualified for a full refund. */
    boolean refundRequested;

    /** Refund request id, present only when a refund was raised. */
    Long refundId;

    /** Amount queued for refund, in the currency minor unit. */
    long refundAmount;

    /** Plain explanation of which rule was applied, suitable for display. */
    String message;
}
