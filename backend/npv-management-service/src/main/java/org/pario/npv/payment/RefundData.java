package org.pario.npv.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import com.fasterxml.jackson.databind.JsonNode;

/** Refund payload returned by Paystack. */
@Value
@Builder
@Jacksonized
@JsonIgnoreProperties(ignoreUnknown = true)
public class RefundData {

    Long id;

    /** Provider-side progress: pending, processing, processed or failed. */
    String status;

    /** Amount the provider accepted for refund, in the currency minor unit. */
    Long amount;

    String currency;

    String reference;

    @JsonProperty("deducted_amount")
    Long deductedAmount;

    @JsonProperty("refund_reference")
    String refundReference;

    @JsonProperty("customer_note")
    String customerNote;

    @JsonProperty("merchant_note")
    String merchantNote;

    @JsonProperty("expected_at")
    String expectedAt;

    /** Paystack returns an object on creation and a numeric ID on retrieval. */
    JsonNode transaction;
}
