package org.pario.npv.payment;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/*
 * Created by Temire - 27/07/2024 (12:19)
 */
@Value
@Builder
@Jacksonized
public class PaystackResponse {
    boolean status;
    String message;
}
