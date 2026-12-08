package org.pario.npv.api.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;
import lombok.Value;

/** Administrator note recorded when processing or rejecting a refund. */
@Value
public class RefundDecisionRequest {

    @Size(max = 1000)
    String note;

    @JsonCreator
    public RefundDecisionRequest(@JsonProperty("note") String note) {
        this.note = note;
    }
}
