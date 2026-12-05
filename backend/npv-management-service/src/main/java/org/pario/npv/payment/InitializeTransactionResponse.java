package org.pario.npv.payment;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/*
 * Created by Temire - 27/07/2024 (11:28)
 */
@Value
@Builder
@Jacksonized
public class InitializeTransactionResponse {
    boolean status;
    String message;
    Data data;
}
