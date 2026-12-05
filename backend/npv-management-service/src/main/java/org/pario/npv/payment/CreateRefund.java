package org.pario.npv.payment;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/**
 * Body of Paystack's create-refund call.
 *
 * <p>Only {@code transaction} is required. Omitting {@code amount} asks the provider for a
 * full refund, so the optional fields must not be serialised when unset.
 */
@Value
@Builder
@Jacksonized
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateRefund {

    /** Transaction reference or id to refund. */
    String transaction;

    String reference;

    /** Amount in the currency minor unit. Null asks for a full refund. */
    Long amount;

    String currency;

    /** Reason surfaced to the customer. */
    @JsonProperty("customer_note")
    String customerNote;

    /** Reason kept for our own records. */
    @JsonProperty("merchant_note")
    String merchantNote;
}
