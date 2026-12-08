package org.pario.npv.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;

/**
 * What a customer may currently do, and how much of it is left.
 *
 * <p>Answers both halves of the Board's model in one shape: a recurring plan's monthly
 * allowances, and a one-time purchase's single search plus single report.
 */
@Value
@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EntitlementView {

    public enum Source {
        /** A recurring plan is covering the customer. */
        SUBSCRIPTION,
        /** A paid one-time purchase is covering the customer. */
        ONE_TIME_PURCHASE,
        /** Nothing paid for is available. */
        NONE
    }

    Source source;

    /** True when a search may be run right now. */
    boolean searchAvailable;

    /** True when a report of the last search may be downloaded right now. */
    boolean reportAvailable;

    /** Searches left this term, or -1 when the plan does not meter searches. */
    long searchesRemaining;

    /** Report downloads left this term, or -1 when the plan does not meter them. */
    long reportsRemaining;

    /** True when the plan grants searches without a per-term count. */
    boolean searchesUnmetered;

    /** True when the plan grants report downloads without a per-term count. */
    boolean reportsUnmetered;

    /** Maximum results a single search returns under this entitlement. */
    long resultCap;

    /** Set when {@link #source} is SUBSCRIPTION. */
    Long userSubscriptionId;

    /** Set when {@link #source} is ONE_TIME_PURCHASE: the purchase reference. */
    String purchaseReference;

    /** When the covering entitlement stops, for a recurring plan. */
    Instant accessEndsAt;

    /** Plain explanation, suitable for display when nothing is available. */
    String message;

    public static EntitlementView none(String message) {
        return EntitlementView.builder()
                .source(Source.NONE)
                .searchAvailable(false)
                .reportAvailable(false)
                .message(message)
                .build();
    }
}
