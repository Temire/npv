package org.pario.npv.dto;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.time.Instant;
import java.util.List;

/**
 * The outcome of one paid search: the results it bought, and the handle its single report is
 * downloaded with.
 */
@Value
@Builder
@Jacksonized
public class PaidSearchResponse {

    /** Pass this back to download the report of these results. */
    String searchId;

    String keyword;

    /** The certificate of submission number this search was filtered to, when one was given. */
    String certificateNumber;

    Instant issuedAt;

    /** Most results this search could return, as paid for. */
    long resultCap;

    long resultCount;

    /** SUBSCRIPTION or ONE_TIME_PURCHASE. */
    String entitlementSource;

    /** Set when a one-time purchase paid for this search. */
    String purchaseReference;

    /** False once this search's single report has been issued. */
    boolean reportAvailable;

    /** True when this response replays an earlier identical request rather than a new search. */
    boolean alreadyIssued;

    String message;

    List<PaidSearchResult> results;

    @Value
    @Builder
    @Jacksonized
    public static class PaidSearchResult {
        long id;
        String title;
        /** Certificate of submission number, so a result can be quoted back and verified. */
        String certificateNo;
        String city;
        String lgaOrProvince;
        String state;
        String country;
        String propertyTitle;
        String propertyType;
    }
}
