package org.pario.npv.api.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class SearchPaymentResponse {
    String reference;
    String checkoutUrl;
    String status;
    boolean paid;
}
